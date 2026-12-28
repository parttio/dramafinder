package org.vaadin.addons.dramafinder.element;

import java.util.Map;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import org.vaadin.addons.dramafinder.element.query.ComponentQuery;
import org.vaadin.addons.dramafinder.element.query.Findable;
import org.vaadin.addons.dramafinder.element.shared.HasStyleElement;
import org.vaadin.addons.dramafinder.element.shared.HasThemeElement;
import org.vaadin.addons.dramafinder.element.utils.IdLocator;
import org.vaadin.addons.dramafinder.element.utils.ItemLocator;

import static org.vaadin.addons.dramafinder.element.utils.AssertionWaits.assertEventually;


/**
 * PlaywrightElement for {@code <vaadin-form-layout>}.
 * <p>
 * The component is purely structural, so the surface is deliberately small: it
 * exposes the laid out fields and the two things a responsive form is worth
 * asserting on — how many columns the layout currently renders and where the
 * labels sit. Both are resolved for the layout's <em>current</em> width, so a
 * test can resize the viewport and assert the effect of the responsive steps.
 * <p>
 * Both layout modes are supported. With responsive steps (the default) the
 * step matching the layout's width decides the column count and the label
 * position; in auto-responsive mode the columns actually rendered by the CSS
 * grid are counted, and labels are aside only while they fit.
 */
@PlaywrightElement(FormLayoutElement.FIELD_TAG_NAME)
public class FormLayoutElement extends VaadinElement implements HasThemeElement, HasStyleElement,
        Findable<ComponentQuery<FormLayoutElement>> {

    public static final String FIELD_TAG_NAME = "vaadin-form-layout";

    /** Tag name of a form item, the label + field wrapper. */
    public static final String FORM_ITEM_TAG_NAME = "vaadin-form-item";

    /** Tag name of a form row, the explicit row grouping used in auto-responsive mode. */
    public static final String FORM_ROW_TAG_NAME = "vaadin-form-row";

    /** Label position placing labels next to their field. */
    public static final String LABEL_POSITION_ASIDE = "aside";

    /** Label position placing labels above their field. */
    public static final String LABEL_POSITION_TOP = "top";

    /**
     * Resolves the column count and the label position for the layout's current
     * width, mirroring the component's own layout algorithm.
     * <p>
     * In auto-responsive mode the rendered CSS grid tracks are counted, skipping
     * the {@code 0px} auto columns the component uses as padding; labels are
     * aside exactly when the component decided they fit. Otherwise the
     * responsive steps are walked in order and the last one whose
     * {@code minWidth} still fits the layout wins — {@code minWidth} is resolved
     * to pixels by parking it in an unrelated length property, which is how the
     * component converts {@code em} thresholds itself.
     */
    private static final String LAYOUT_STATE_SCRIPT = """
            el => {
              const layout = el.shadowRoot.querySelector('#layout');
              if (el.hasAttribute('auto-responsive')) {
                return {
                  columns: getComputedStyle(layout).gridTemplateColumns
                      .split(' ').filter(track => track !== '0px' && track !== 'none').length,
                  // 25.4+ reflects has-labels-aside on the host; earlier
                  // versions set fits-labels-aside on the internal #layout.
                  labelsPosition: el.hasAttribute('has-labels-aside')
                      || layout.hasAttribute('fits-labels-aside') ? 'aside' : 'top'
                };
              }
              const probe = 'background-position';
              let selected = null;
              (el.responsiveSteps || []).forEach(step => {
                layout.style.setProperty(probe, String(step.minWidth === undefined ? 0 : step.minWidth));
                const minWidth = parseFloat(getComputedStyle(layout).getPropertyValue(probe));
                if (!Number.isNaN(minWidth) && minWidth <= el.offsetWidth) {
                  selected = step;
                }
              });
              layout.style.removeProperty(probe);
              return {
                columns: selected ? selected.columns : 1,
                labelsPosition: selected && selected.labelsPosition === 'top' ? 'top' : 'aside'
              };
            }
            """;

    /**
     * Create a new {@code FormLayoutElement}.
     *
     * @param locator the locator for the {@code <vaadin-form-layout>} element
     */
    public FormLayoutElement(Locator locator) {
        super(locator);
    }

    /**
     * Get the first {@code FormLayoutElement} on the page.
     *
     * @param page the Playwright page
     * @return the first matching {@code FormLayoutElement}
     */
    public static FormLayoutElement get(Page page) {
        return new FormLayoutElement(page.locator(FIELD_TAG_NAME).first());
    }

    /**
     * Get the first {@code FormLayoutElement} within a parent locator.
     *
     * @param parent the parent locator to search within
     * @return the first matching {@code FormLayoutElement}
     */
    public static FormLayoutElement get(Locator parent) {
        return new FormLayoutElement(parent.locator(FIELD_TAG_NAME).first());
    }

    // ── Fields ─────────────────────────────────────────────────────────

    /**
     * Locator matching every field the layout positions, in DOM order.
     * <p>
     * A field is whatever the layout treats as one item of the grid: a plain
     * component, or a {@code <vaadin-form-item>} wrapping a label and a field.
     * {@code <vaadin-form-row>} groups are flattened to the fields they contain,
     * and the {@code <br>} elements used to force a row break are skipped, so
     * the count matches what the user sees rather than the raw child list.
     * <p>
     * The lookup uses the {@code css:light} engine because a plain CSS child
     * selector would pierce the shadow DOM and pick up the layout's internal
     * wrapper as a child too.
     *
     * @return a locator resolving to all fields of this layout
     */
    public Locator getFields() {
        return getLocator().locator("css:light=:scope > :not(br):not(" + FORM_ROW_TAG_NAME + "),"
                + " :scope > " + FORM_ROW_TAG_NAME + " > :not(br)");
    }

    /**
     * Get a field by its zero-based position in the layout.
     *
     * @param index the zero-based field index
     * @return a locator for that field
     */
    public Locator getField(int index) {
        return getFields().nth(index);
    }

    /**
     * Get the number of fields the layout positions.
     *
     * @return the field count, as counted by {@link #getFields()}
     */
    public int getFieldCount() {
        return getFields().count();
    }

    /**
     * Locator matching every {@code <vaadin-form-item>} of this layout, in DOM
     * order. Empty for a layout built from plain fields.
     *
     * @return a locator resolving to all form items of this layout
     */
    public Locator getFormItems() {
        return getLocator().locator(FORM_ITEM_TAG_NAME);
    }

    /**
     * Get the field of the {@code <vaadin-form-item>} whose label is exactly
     * {@code label} (case-sensitive, whitespace-normalized; no {@code .first()},
     * so two items with that label fail in strict mode).
     * <p>
     * The locator resolves to the field itself, not to the form item, so it can
     * be wrapped in the field's element, e.g.
     * {@code new TextFieldElement(layout.getFieldByItemLabel("Name"))}. The
     * field's own lookups find it by that label too:
     * {@code TextFieldElement.getByLabel(layout.getLocator(), "Name")}.
     *
     * @param label the form item's full label
     * @return a locator for the field the matching form item wraps; empty when
     *         no form item of this layout has that label
     */
    public Locator getFieldByItemLabel(String label) {
        Page page = getLocator().page();
        return getFormItems()
                .filter(new Locator.FilterOptions().setHas(page.locator(":scope > [slot='label']")
                        .and(ItemLocator.exactText(page, label))))
                .locator("css:light=:scope > :not([slot])");
    }

    // ── Layout ─────────────────────────────────────────────────────────

    /**
     * Get the number of columns the layout renders at its current width.
     * <p>
     * With responsive steps this is the {@code columns} value of the step that
     * matches the layout's width; in auto-responsive mode it is the number of
     * columns the layout actually created for the available space.
     *
     * @return the current column count, at least {@code 1}
     */
    public int getColumnCount() {
        return ((Number) getLayoutState().get("columns")).intValue();
    }

    /**
     * Get where the layout places the labels of its form items at its current
     * width.
     * <p>
     * With responsive steps this is the {@code labelsPosition} of the matching
     * step; in auto-responsive mode labels are {@code aside} only when the
     * layout enabled aside labels and is wide enough for them.
     *
     * @return {@link #LABEL_POSITION_ASIDE} or {@link #LABEL_POSITION_TOP},
     *         never {@code null}
     */
    public String getLabelPosition() {
        return (String) getLayoutState().get("labelsPosition");
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> getLayoutState() {
        return (Map<String, Object>) locator.evaluate(LAYOUT_STATE_SCRIPT);
    }

    // ── Assertions ─────────────────────────────────────────────────────

    /**
     * Assert that the layout renders the given number of columns. Retries until
     * the layout settles, so it is safe to call right after a viewport resize.
     *
     * @param expected the expected column count
     */
    public void assertColumnCount(int expected) {
        assertEventually(locator.page(), "Form layout column count", this::getColumnCount, expected);
    }

    /**
     * Assert where the layout places the labels of its form items. Retries until
     * the layout settles, so it is safe to call right after a viewport resize.
     *
     * @param expected {@link #LABEL_POSITION_ASIDE} or {@link #LABEL_POSITION_TOP}
     */
    public void assertLabelPosition(String expected) {
        assertEventually(locator.page(), "Form layout label position", this::getLabelPosition, expected);
    }

    /**
     * Assert that the layout positions the given number of fields.
     *
     * @param expected the expected field count
     */
    public void assertFieldCount(int expected) {
        assertEventually(locator.page(), "Form layout field count", this::getFieldCount, expected);
    }

    // ── Lookup by id or test id ────────────────────────────────────────

    /**
     * Get a {@code FormLayoutElement} by its {@code id}, searching the entire page.
     * <p>
     * A fallback for a component without a user-visible name: prefer the label or
     * text lookups when there is one. The id must match in full; two components
     * with that id fail with a strict-mode error.
     *
     * @param page the Playwright page
     * @param id   the full {@code id}
     * @return the matching {@code FormLayoutElement}
     */
    public static FormLayoutElement getById(Page page, String id) {
        return new FormLayoutElement(IdLocator.byId(page, FIELD_TAG_NAME, id));
    }

    /**
     * Get a {@code FormLayoutElement} by its {@code id}, scoped to the given locator.
     * <p>
     * A fallback for a component without a user-visible name. The id must match in
     * full; two components with that id inside the scope fail with a strict-mode
     * error.
     *
     * @param locator the locator whose subtree is searched
     * @param id      the full {@code id}
     * @return the matching {@code FormLayoutElement}
     */
    public static FormLayoutElement getById(Locator locator, String id) {
        return new FormLayoutElement(IdLocator.byId(locator, FIELD_TAG_NAME, id));
    }

    /**
     * Get a {@code FormLayoutElement} by its test id, searching the entire page.
     * <p>
     * The test id is Playwright's test id attribute, {@code data-testid} unless
     * reconfigured — the attribute Flow's {@code Component.setTestId(String)} sets.
     * A fallback for a component without a user-visible name; it must match in
     * full, and two components with that test id fail with a strict-mode error.
     *
     * @param page   the Playwright page
     * @param testId the full test id
     * @return the matching {@code FormLayoutElement}
     */
    public static FormLayoutElement getByTestId(Page page, String testId) {
        return new FormLayoutElement(IdLocator.byTestId(page, FIELD_TAG_NAME, testId));
    }

    /**
     * Get a {@code FormLayoutElement} by its test id, scoped to the given locator.
     * <p>
     * See {@link #getByTestId(Page, String)}; only components inside the scope are
     * considered.
     *
     * @param locator the locator whose subtree is searched
     * @param testId  the full test id
     * @return the matching {@code FormLayoutElement}
     */
    public static FormLayoutElement getByTestId(Locator locator, String testId) {
        return new FormLayoutElement(IdLocator.byTestId(locator, FIELD_TAG_NAME, testId));
    }
}
