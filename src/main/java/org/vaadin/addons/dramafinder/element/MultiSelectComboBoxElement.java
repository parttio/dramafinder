package org.vaadin.addons.dramafinder.element;

import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import org.vaadin.addons.dramafinder.element.query.ElementQueries;
import org.vaadin.addons.dramafinder.element.query.Findable;
import org.vaadin.addons.dramafinder.element.query.InputFieldQuery;
import org.vaadin.addons.dramafinder.element.utils.IdLocator;
import org.vaadin.addons.dramafinder.element.utils.ItemLocator;
import org.vaadin.addons.dramafinder.element.shared.FocusableElement;
import org.vaadin.addons.dramafinder.element.shared.HasAllowedCharPatternElement;
import org.vaadin.addons.dramafinder.element.shared.HasAriaLabelElement;
import org.vaadin.addons.dramafinder.element.shared.HasClearButtonElement;
import org.vaadin.addons.dramafinder.element.shared.HasEnabledElement;
import org.vaadin.addons.dramafinder.element.shared.HasInputFieldElement;
import org.vaadin.addons.dramafinder.element.shared.HasPlaceholderElement;
import org.vaadin.addons.dramafinder.element.shared.HasReadOnlyElement;

import org.vaadin.addons.dramafinder.element.shared.HasThemeElement;
import org.vaadin.addons.dramafinder.element.shared.HasTooltipElement;
import org.vaadin.addons.dramafinder.element.shared.HasValidationPropertiesElement;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.vaadin.addons.dramafinder.element.AssertionWaits.assertEventually;

/**
 * PlaywrightElement for {@code <vaadin-multi-select-combo-box>}.
 * <p>
 * Provides helpers to open the overlay, filter items, select/deselect
 * multiple items, and query selected chips.
 */
@PlaywrightElement(MultiSelectComboBoxElement.FIELD_TAG_NAME)
public class MultiSelectComboBoxElement extends VaadinElement
        implements FocusableElement, HasAriaLabelElement, HasInputFieldElement,
        HasThemeElement, HasPlaceholderElement,
        HasEnabledElement, HasTooltipElement, HasValidationPropertiesElement,
        HasClearButtonElement, HasAllowedCharPatternElement, HasReadOnlyElement,
        Findable<InputFieldQuery<MultiSelectComboBoxElement>> {

    public static final String FIELD_TAG_NAME = "vaadin-multi-select-combo-box";
    public static final String FIELD_ITEM_TAG_NAME = "vaadin-multi-select-combo-box-item";
    public static final String FIELD_CHIP_TAG_NAME = "vaadin-multi-select-combo-box-chip";

    /**
     * Create a new {@code MultiSelectComboBoxElement}.
     *
     * @param locator the locator for the {@code <vaadin-multi-select-combo-box>} element
     */
    public MultiSelectComboBoxElement(Locator locator) {
        super(locator);
    }

    @Override
    public Locator getFocusLocator() {
        return getInputLocator();
    }

    @Override
    public Locator getAriaLabelLocator() {
        return getInputLocator();
    }

    @Override
    public Locator getEnabledLocator() {
        return getInputLocator();
    }

    /**
     * Get the selected values as a comma-separated string from the
     * {@code selectedItems} property.
     *
     * @return comma-separated selected values, or empty string when nothing is selected
     */
    @Override
    public String getValue() {
        List<String> items = getSelectedItems();
        return String.join(", ", items);
    }

    /**
     * Assert that the displayed value equals the expected string.
     *
     * @param expected expected comma-separated value or empty string for no selection
     */
    @Override
    public void assertValue(String expected) {
        if (expected == null || expected.isEmpty()) {
            assertEventually(getLocator().page(), "Multi-select combo box selected items", this::getSelectedItems,
                    List::isEmpty, "[]");
        } else {
            assertEventually(getLocator().page(), "Multi-select combo box value", this::getValue, expected);
        }
    }

    // ── Selection ──────────────────────────────────────────────────────

    /**
     * Select an item by its visible label. Does nothing when the item is
     * already selected; otherwise clicks the item as {@link #toggleItem(String)}
     * does, leaving the overlay open or closed as it was before the call.
     *
     * @param item label of the item to select
     */
    public void selectItem(String item) {
        if (!isSelected(item)) {
            toggleItem(item);
        }
    }

    /**
     * Deselect an item by its visible label. Does nothing when the item is not
     * selected; otherwise clicks the item as {@link #toggleItem(String)} does,
     * leaving the overlay open or closed as it was before the call.
     *
     * @param item label of the item to deselect
     */
    public void deselectItem(String item) {
        if (isSelected(item)) {
            toggleItem(item);
        }
    }

    /**
     * Toggle an item by its visible label, as a user click does: a selected
     * item becomes deselected and an unselected one selected. Opens the
     * overlay; an item the overlay has not rendered yet is scrolled into view
     * first. After the server round-trip the overlay is closed again if it was
     * closed before the call, so it does not cover the next action; an overlay
     * the test opened stays open. A field that has left the page by then,
     * because the application replaced it as it took the value, is not closed. Use {@link #selectItem(String)} or {@link #deselectItem(String)}
     * to reach a given state whatever the current one.
     *
     * @param item label of the item to toggle
     */
    public void toggleItem(String item) {
        boolean wasOpened = openReturningWasOpened();
        revealItem(item).click();
        waitAfterAction();
        if (!wasOpened) {
            closeIfPresent();
        }
    }

    /** Open the overlay and tell whether it was open already, in one browser call (issue #355). */
    private boolean openReturningWasOpened() {
        Object wasOpened = getLocator().evaluate("el => { const was = !!el.opened; el.opened = true; return was; }");
        waitAfterAction();
        return Boolean.TRUE.equals(wasOpened);
    }

    /**
     * Close the overlay unless the field has left the page, e.g. because the application
     * replaced it as it took the value; one browser call instead of a count and a close.
     */
    private void closeIfPresent() {
        getLocator().evaluateAll("els => els.forEach(el => el.opened = false)");
        waitAfterAction();
    }

    /**
     * Clear the selection as a user does: click the clear button when it is
     * visible, otherwise deselect every selected item in the overlay and close
     * it.
     * <p>
     * Either way nothing is selected afterwards (an empty set on the server).
     * Unlike the inherited {@code setValue("")}, this does not leave the
     * selection in place. Waits for the server round-trip after each click.
     */
    @Override
    public void clear() {
        if (isClearButtonVisible()) {
            clickClearButton();
            return;
        }
        List<String> selected = getSelectedItems();
        if (!selected.isEmpty()) {
            deselectItems(selected.toArray(String[]::new));
            close();
        }
    }

    /**
     * Select multiple items in sequence, leaving those already selected
     * as they are (see {@link #selectItem(String)}).
     *
     * @param items labels of the items to select
     */
    public void selectItems(String... items) {
        for (String item : items) {
            selectItem(item);
        }
    }

    /**
     * Deselect multiple items in sequence, leaving those not selected as they
     * are (see {@link #deselectItem(String)}).
     *
     * @param items labels of the items to deselect
     */
    public void deselectItems(String... items) {
        for (String item : items) {
            deselectItem(item);
        }
    }

    /**
     * Type filter text into the input, then click the matching item, scrolling
     * the overlay to it when the filter leaves more items than it renders.
     * Does nothing, not even filtering, when the item is already selected.
     * Like {@link #toggleItem(String)}, closes the overlay afterwards if it was
     * closed before the call.
     *
     * @param filter text to type for filtering
     * @param item   label of the item to select
     */
    public void filterAndSelectItem(String filter, String item) {
        if (isSelected(item)) {
            return;
        }
        boolean wasOpened = isOpened();
        setFilter(filter);
        revealItem(item).click();
        waitAfterAction();
        if (!wasOpened) {
            closeIfPresent();
        }
    }

    /**
     * Type into the input to trigger filtering.
     * Uses {@code pressSequentially} to fire keyboard events that the
     * component listens to for filtering.
     *
     * @param filter the filter text
     */
    public void setFilter(String filter) {
        // Clear input directly to avoid clear() triggering a server roundtrip
        // that may restore a non-empty default value.
        getInputLocator().clear();
        open();
        getInputLocator().pressSequentially(filter);
        waitAfterAction();
    }

    /**
     * Get the current filter value from the DOM property.
     *
     * @return the current filter string
     */
    public String getFilter() {
        Object value = getProperty("filter");
        return value == null ? "" : value.toString();
    }

    // ── Open / Close ───────────────────────────────────────────────────

    /**
     * Open the combo box overlay.
     */
    public void open() {
        setProperty("opened", true);
    }

    /**
     * Close the combo box overlay.
     */
    public void close() {
        setProperty("opened", false);
    }

    /**
     * Whether the overlay is currently open.
     *
     * @return {@code true} when the overlay is open
     */
    public boolean isOpened() {
        return Boolean.TRUE.equals(getProperty("opened"));
    }

    /**
     * Assert that the combo box overlay is open.
     */
    public void assertOpened() {
        assertThat(getLocator()).hasAttribute("opened", "");
    }

    /**
     * Assert that the combo box overlay is closed.
     */
    public void assertClosed() {
        assertThat(getLocator()).not().hasAttribute("opened", "");
    }

    // ── Toggle button ──────────────────────────────────────────────────

    /**
     * Locator for the toggle button part.
     *
     * @return locator for the toggle button
     */
    public Locator getToggleButtonLocator() {
        return getLocator().locator("[part~=\"toggle-button\"]");
    }

    /**
     * Click the dropdown toggle button.
     */
    public void clickToggleButton() {
        getToggleButtonLocator().click();
        waitAfterAction();
    }

    // ── Overlay items ──────────────────────────────────────────────────

    /**
     * Count visible overlay items.
     *
     * @return the number of visible items
     */
    public int getOverlayItemCount() {
        return getLocator().locator(FIELD_ITEM_TAG_NAME + ":not([hidden])").count();
    }

    /**
     * Assert that the overlay contains exactly the expected number of items.
     *
     * @param expected expected item count
     */
    public void assertItemCount(int expected) {
        assertThat(getLocator().locator(FIELD_ITEM_TAG_NAME + ":not([hidden])")).hasCount(expected);
    }

    // ── Chips ──────────────────────────────────────────────────────────

    /**
     * Get the locator for all non-overflow chips.
     *
     * @return locator for selected-value chips
     */
    public Locator getChipLocators() {
        return getLocator().locator(FIELD_CHIP_TAG_NAME + ":not([slot=\"overflow\"])");
    }

    /**
     * Get the locator for the overflow chip.
     *
     * @return locator for the overflow chip
     */
    public Locator getOverflowChipLocator() {
        return getLocator().locator(FIELD_CHIP_TAG_NAME + "[slot=\"overflow\"]");
    }

    /**
     * Get the labels of all currently selected items by reading the
     * {@code selectedItems} property from the web component.
     *
     * @return list of selected item labels
     */
    @SuppressWarnings("unchecked")
    public List<String> getSelectedItems() {
        Object result = getLocator().evaluate(
                "el => (el.selectedItems || []).map(i => typeof i === 'string' ? i : i[el.itemLabelPath || 'label'] || String(i))");
        if (result instanceof List<?> list) {
            List<String> items = new ArrayList<>();
            for (Object item : list) {
                items.add(String.valueOf(item));
            }
            return items;
        }
        return Collections.emptyList();
    }

    /**
     * Whether the item labelled {@code item} is selected, read from the
     * {@code selectedItems} property: the overlay is not opened, so this works
     * for an item the overlay has not rendered.
     *
     * @param item the full label of the item, matched exactly
     * @return {@code true} when the item is selected
     */
    public boolean isSelected(String item) {
        return getSelectedItems().contains(item);
    }

    /**
     * Get the count of currently selected items from the
     * {@code selectedItems} property.
     *
     * @return number of selected items
     */
    public int getSelectedItemCount() {
        return ((Number) getLocator().evaluate(
                "el => (el.selectedItems || []).length")).intValue();
    }

    /**
     * Assert that the selected item labels match the expected values, in any
     * order: the selection holds exactly as many items as {@code expected} and
     * contains each of them.
     *
     * @param expected expected item labels
     */
    public void assertSelectedItems(String... expected) {
        List<String> expectedItems = List.of(expected);
        assertEventually(getLocator().page(), "Multi-select combo box selected items",
                this::getSelectedItems,
                actual -> actual.size() == expectedItems.size() && actual.containsAll(expectedItems),
                expectedItems + " (in any order)");
    }

    /**
     * Assert that the item labelled {@code item} is selected, retrying until
     * the timeout. Reads the {@code selectedItems} property, so the overlay
     * does not need to be open.
     *
     * @param item the full label of the item, matched exactly
     */
    public void assertItemSelected(String item) {
        assertEventually(getLocator().page(), "Multi-select combo box selected items",
                this::getSelectedItems, actual -> actual.contains(item),
                "a selection containing " + item);
    }

    /**
     * Assert that the item labelled {@code item} is not selected, retrying
     * until the timeout. Reads the {@code selectedItems} property, so the
     * overlay does not need to be open.
     *
     * @param item the full label of the item, matched exactly
     */
    public void assertItemNotSelected(String item) {
        assertEventually(getLocator().page(), "Multi-select combo box selected items",
                this::getSelectedItems, actual -> !actual.contains(item),
                "a selection without " + item);
    }

    /**
     * Assert that the number of selected items matches.
     *
     * @param expected expected number of selected items
     */
    public void assertSelectedCount(int expected) {
        assertEventually(getLocator().page(), "Multi-select combo box selected item count",
                this::getSelectedItemCount, expected);
    }

    /**
     * Get the labels of every item the drop-down offers for the current filter, in order,
     * selected or not. Opens the overlay if needed and waits for the items to load; with a lazy
     * data provider the pages not loaded yet are requested one after the other, so all items are
     * returned, not only the rendered ones. Closes the overlay again if it was closed.
     *
     * @return the item labels; empty when the combo box offers no item
     * @throws IllegalStateException if the items do not load before the timeout, for example on a
     *                               read-only or disabled combo box whose overlay does not open
     */
    public List<String> getItemLabels() {
        return ComboBoxItemLabels.read(getLocator(), this::isOpened, this::open, this::close);
    }

    // ── Overlay item component queries ─────────────────────────────────

    /**
     * Get a typed component element from an overlay item matching the given
     * text. The component class must be annotated with
     * {@link PlaywrightElement} and have a public constructor accepting a
     * single {@link Locator} parameter.
     *
     * @param itemText text of the overlay item to search in
     * @param type     the element class (e.g. {@code ButtonElement.class})
     * @param <T>      the element type
     * @return the first matching component inside the item
     */
    public <T extends VaadinElement> T getOverlayItemComponent(String itemText, Class<T> type) {
        return createComponent(getOverlayItem(itemText), type);
    }

    /**
     * Get a typed component element from an overlay item at the given
     * visible index. The component class must be annotated with
     * {@link PlaywrightElement} and have a public constructor accepting a
     * single {@link Locator} parameter.
     *
     * @param index 0-based visible item index
     * @param type  the element class (e.g. {@code ButtonElement.class})
     * @param <T>   the element type
     * @return the first matching component inside the item
     */
    public <T extends VaadinElement> T getOverlayItemComponent(int index, Class<T> type) {
        Locator item = getLocator().locator(FIELD_ITEM_TAG_NAME + ":not([hidden])").nth(index);
        return createComponent(item, type);
    }

    // ── Static factories ───────────────────────────────────────────────

    /**
     * Get the {@code MultiSelectComboBoxElement} whose visible label is exactly {@code label}, searching the entire page.
     * <p>
     * The label is the text of the component's own {@code label} slot, matched in
     * full and case-sensitively. An {@code aria-label} or a placeholder is not a
     * label: use {@code find(page, MultiSelectComboBoxElement.class).withAccessibleName(..)} or
     * {@code .withPlaceholder(..)}. No {@code .first()} is applied: two components
     * with that label fail with a strict-mode error. Same as
     * {@code find(page, MultiSelectComboBoxElement.class).withLabel(label)}; use
     * {@link #getByLabelContaining(Page, String)} to match part of the label.
     *
     * @param page  the Playwright page
     * @param label the full visible label
     * @return the matching {@code MultiSelectComboBoxElement}
     */
    public static MultiSelectComboBoxElement getByLabel(Page page, String label) {
        return new MultiSelectComboBoxElement(ElementQueries.find(page, MultiSelectComboBoxElement.class).withLabel(label).getLocator());
    }

    /**
     * Get the {@code MultiSelectComboBoxElement} whose visible label contains {@code text}, searching the entire page.
     * <p>
     * The label is matched case-insensitively as a substring; an {@code aria-label}
     * or a placeholder is not a label. No {@code .first()} is applied: several
     * matching components fail with a strict-mode error. Same as
     * {@code find(page, MultiSelectComboBoxElement.class).withLabelContaining(text)}.
     *
     * @param page  the Playwright page
     * @param text  part of the visible label
     * @return the matching {@code MultiSelectComboBoxElement}
     */
    public static MultiSelectComboBoxElement getByLabelContaining(Page page, String text) {
        return new MultiSelectComboBoxElement(ElementQueries.find(page, MultiSelectComboBoxElement.class).withLabelContaining(text).getLocator());
    }

    /**
     * Get the {@code MultiSelectComboBoxElement} whose visible label is exactly {@code label}, scoped to the given locator.
     * <p>
     * The label is the text of the component's own {@code label} slot, matched in
     * full and case-sensitively. An {@code aria-label} or a placeholder is not a
     * label: use {@code find(locator, MultiSelectComboBoxElement.class).withAccessibleName(..)} or
     * {@code .withPlaceholder(..)}. No {@code .first()} is applied: two components
     * with that label fail with a strict-mode error. Same as
     * {@code find(locator, MultiSelectComboBoxElement.class).withLabel(label)}; use
     * {@link #getByLabelContaining(Locator, String)} to match part of the label.
     *
     * @param locator the locator whose subtree is searched
     * @param label   the full visible label
     * @return the matching {@code MultiSelectComboBoxElement}
     */
    public static MultiSelectComboBoxElement getByLabel(Locator locator, String label) {
        return new MultiSelectComboBoxElement(ElementQueries.find(locator, MultiSelectComboBoxElement.class).withLabel(label).getLocator());
    }

    /**
     * Get the {@code MultiSelectComboBoxElement} whose visible label contains {@code text}, scoped to the given locator.
     * <p>
     * The label is matched case-insensitively as a substring; an {@code aria-label}
     * or a placeholder is not a label. No {@code .first()} is applied: several
     * matching components fail with a strict-mode error. Same as
     * {@code find(locator, MultiSelectComboBoxElement.class).withLabelContaining(text)}.
     *
     * @param locator the locator whose subtree is searched
     * @param text    part of the visible label
     * @return the matching {@code MultiSelectComboBoxElement}
     */
    public static MultiSelectComboBoxElement getByLabelContaining(Locator locator, String text) {
        return new MultiSelectComboBoxElement(ElementQueries.find(locator, MultiSelectComboBoxElement.class).withLabelContaining(text).getLocator());
    }

    // ── Internal ───────────────────────────────────────────────────────

    /**
     * Locator for a dropdown item, matched on its full label. {@code "Option 1"}
     * does not resolve to {@code "Option 10"}, and two visible items sharing the
     * label fail with a Playwright strict-mode error.
     */
    /**
     * The overlay item labelled {@code label}, scrolled into the overlay first when the virtual
     * list has not rendered it: with many items, or a lazy data provider, only the items around
     * the scroll position exist in the DOM.
     */
    private Locator revealItem(String label) {
        Locator item = getOverlayItem(label);
        if (item.count() == 0) {
            ComboBoxItemLabels.scrollTo(getLocator(), label);
        }
        return item;
    }

    private Locator getOverlayItem(String label) {
        return ItemLocator.byExactText(getLocator(),
                FIELD_ITEM_TAG_NAME + ":not([hidden])", label);
    }

    private <T extends VaadinElement> T createComponent(Locator parent, Class<T> type) {
        PlaywrightElement annotation = type.getAnnotation(PlaywrightElement.class);
        if (annotation == null) {
            throw new IllegalArgumentException(
                    type.getSimpleName() + " is not annotated with @PlaywrightElement");
        }
        Locator componentLocator = parent.locator(annotation.value()).first();
        try {
            return type.getConstructor(Locator.class).newInstance(componentLocator);
        } catch (InvocationTargetException e) {
            throw new IllegalArgumentException(
                    "Cannot instantiate " + type.getSimpleName(), e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException(
                    "Cannot instantiate " + type.getSimpleName(), e);
        }
    }

    // ── Lookup by id or test id ────────────────────────────────────────

    /**
     * Get a {@code MultiSelectComboBoxElement} by its {@code id}, searching the entire page.
     * <p>
     * A fallback for a component without a user-visible name: prefer the label or
     * text lookups when there is one. The id must match in full; two components
     * with that id fail with a strict-mode error.
     *
     * @param page the Playwright page
     * @param id   the full {@code id}
     * @return the matching {@code MultiSelectComboBoxElement}
     */
    public static MultiSelectComboBoxElement getById(Page page, String id) {
        return new MultiSelectComboBoxElement(IdLocator.byId(page, FIELD_TAG_NAME, id));
    }

    /**
     * Get a {@code MultiSelectComboBoxElement} by its {@code id}, scoped to the given locator.
     * <p>
     * A fallback for a component without a user-visible name. The id must match in
     * full; two components with that id inside the scope fail with a strict-mode
     * error.
     *
     * @param locator the locator whose subtree is searched
     * @param id      the full {@code id}
     * @return the matching {@code MultiSelectComboBoxElement}
     */
    public static MultiSelectComboBoxElement getById(Locator locator, String id) {
        return new MultiSelectComboBoxElement(IdLocator.byId(locator, FIELD_TAG_NAME, id));
    }

    /**
     * Get a {@code MultiSelectComboBoxElement} by its test id, searching the entire page.
     * <p>
     * The test id is Playwright's test id attribute, {@code data-testid} unless
     * reconfigured — the attribute Flow's {@code Component.setTestId(String)} sets.
     * A fallback for a component without a user-visible name; it must match in
     * full, and two components with that test id fail with a strict-mode error.
     *
     * @param page   the Playwright page
     * @param testId the full test id
     * @return the matching {@code MultiSelectComboBoxElement}
     */
    public static MultiSelectComboBoxElement getByTestId(Page page, String testId) {
        return new MultiSelectComboBoxElement(IdLocator.byTestId(page, FIELD_TAG_NAME, testId));
    }

    /**
     * Get a {@code MultiSelectComboBoxElement} by its test id, scoped to the given locator.
     * <p>
     * See {@link #getByTestId(Page, String)}; only components inside the scope are
     * considered.
     *
     * @param locator the locator whose subtree is searched
     * @param testId  the full test id
     * @return the matching {@code MultiSelectComboBoxElement}
     */
    public static MultiSelectComboBoxElement getByTestId(Locator locator, String testId) {
        return new MultiSelectComboBoxElement(IdLocator.byTestId(locator, FIELD_TAG_NAME, testId));
    }
}
