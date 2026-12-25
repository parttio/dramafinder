package org.vaadin.addons.dramafinder.element;

import java.util.regex.Pattern;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.BoundingBox;
import org.vaadin.addons.dramafinder.element.query.ComponentQuery;
import org.vaadin.addons.dramafinder.element.query.Findable;
import org.vaadin.addons.dramafinder.element.shared.HasStyleElement;
import org.vaadin.addons.dramafinder.element.shared.HasThemeElement;
import org.vaadin.addons.dramafinder.element.utils.IdLocator;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

/**
 * PlaywrightElement for {@code vaadin-master-detail-layout}.
 * <p>
 * Gives access to the master, detail and detail placeholder areas, and tells
 * whether the detail is open and whether the areas fit next to each other or
 * the layout is in overlay mode. The component never closes the detail by
 * itself: a backdrop click or {@code Escape} only notifies the application,
 * which decides what to do.
 */
@PlaywrightElement(MasterDetailLayoutElement.FIELD_TAG_NAME)
public class MasterDetailLayoutElement extends VaadinElement implements HasStyleElement, HasThemeElement,
        Findable<ComponentQuery<MasterDetailLayoutElement>> {

    public static final String FIELD_TAG_NAME = "vaadin-master-detail-layout";

    /** Detail area beside the master area, the default {@code orientation}. */
    public static final String ORIENTATION_HORIZONTAL = "horizontal";
    /** Detail area below the master area. */
    public static final String ORIENTATION_VERTICAL = "vertical";

    /** Overlay confined to the layout, the default {@code overlay-containment}. */
    public static final String OVERLAY_CONTAINMENT_LAYOUT = "layout";
    /** Overlay covering the whole page. */
    public static final String OVERLAY_CONTAINMENT_PAGE = "page";

    private static final String ORIENTATION_ATTRIBUTE = "orientation";
    private static final String HAS_DETAIL_ATTRIBUTE = "has-detail";
    private static final String OVERLAY_ATTRIBUTE = "overlay";
    private static final String OVERLAY_CONTAINMENT_ATTRIBUTE = "overlay-containment";

    /**
     * Create a new {@code MasterDetailLayoutElement}.
     *
     * @param locator the locator for the {@code <vaadin-master-detail-layout>} element
     */
    public MasterDetailLayoutElement(Locator locator) {
        super(locator);
    }

    /**
     * Get the first {@code <vaadin-master-detail-layout>} on the page.
     *
     * @param page the Playwright page
     * @return the first {@code MasterDetailLayoutElement}
     */
    public static MasterDetailLayoutElement get(Page page) {
        return new MasterDetailLayoutElement(page.locator(FIELD_TAG_NAME).first());
    }

    /**
     * Get the first {@code <vaadin-master-detail-layout>} within a locator scope.
     *
     * @param locator the scope to search within
     * @return the first {@code MasterDetailLayoutElement} inside the scope
     */
    public static MasterDetailLayoutElement get(Locator locator) {
        return new MasterDetailLayoutElement(locator.locator(FIELD_TAG_NAME).first());
    }

    // ── Areas ─────────────────────────────────────────────────────────

    /**
     * Locator for the component in the master area.
     *
     * @return the locator for this layout's own master content, never that of a
     *         nested layout
     */
    public Locator getMasterLocator() {
        // Flow sets slot="" on the master component.
        return getLocator().locator("css:light=:scope > :is([slot=''], :not([slot]))");
    }

    /**
     * Locator for the component in the detail area. It resolves to nothing while
     * no detail is set.
     *
     * @return the locator for this layout's own detail content, never that of a
     *         nested layout
     */
    public Locator getDetailLocator() {
        return getLocator().locator("css:light=:scope > [slot='detail']");
    }

    /**
     * Locator for the component in the detail placeholder area. It stays in the
     * DOM, hidden, while a detail is open or the layout is in overlay mode.
     *
     * @return the locator for this layout's own detail placeholder
     */
    public Locator getDetailPlaceholderLocator() {
        return getLocator().locator("css:light=:scope > [slot='detail-placeholder']");
    }

    /**
     * Locator for the backdrop shown behind the detail in overlay mode.
     *
     * @return the locator for this layout's own {@code backdrop} part
     */
    public Locator getBackdropLocator() {
        // A host's shadow children count as its children: a nested layout is left out.
        return getLocator().locator(":scope > [part='backdrop']");
    }

    // ── Detail state ──────────────────────────────────────────────────

    /**
     * Whether the detail is open, read once. A detail being closed may count as
     * open until its animation ends; prefer {@link #assertDetailClosed()} in a test.
     *
     * @return {@code true} when the detail area has visible content; a placeholder
     *         does not count
     */
    public boolean hasDetail() {
        return getLocator().getAttribute(HAS_DETAIL_ATTRIBUTE) != null;
    }

    /**
     * Assert that the detail is open. A detail placeholder does not count.
     */
    public void assertDetailOpen() {
        assertThat(getLocator()).hasAttribute(HAS_DETAIL_ATTRIBUTE, "");
    }

    /**
     * Assert that the detail is closed, waiting for the closing animation.
     */
    public void assertDetailClosed() {
        assertThat(getLocator()).not().hasAttribute(HAS_DETAIL_ATTRIBUTE, "");
    }

    // ── Overlay mode ──────────────────────────────────────────────────

    /**
     * Whether the layout is in overlay mode, read once: the detail does not fit
     * next to the master area, or the application forces the overlay.
     * <p>
     * The component evaluates it only while there is a detail or a placeholder;
     * with neither, the layout is not in overlay mode, however small it is.
     *
     * @return {@code true} when the {@code overlay} attribute is present
     */
    public boolean isOverlayMode() {
        return getLocator().getAttribute(OVERLAY_ATTRIBUTE) != null;
    }

    /**
     * Assert that the layout is in overlay mode. See {@link #isOverlayMode()}.
     */
    public void assertOverlayMode() {
        assertThat(getLocator()).hasAttribute(OVERLAY_ATTRIBUTE, "");
    }

    /**
     * Assert that the layout is not in overlay mode. See {@link #isOverlayMode()}.
     */
    public void assertNotOverlayMode() {
        assertThat(getLocator()).not().hasAttribute(OVERLAY_ATTRIBUTE, "");
    }

    /**
     * Get what the detail covers in overlay mode.
     *
     * @return {@value #OVERLAY_CONTAINMENT_LAYOUT} or {@value #OVERLAY_CONTAINMENT_PAGE}
     */
    public String getOverlayContainment() {
        return getLocator().getAttribute(OVERLAY_CONTAINMENT_ATTRIBUTE);
    }

    /**
     * Assert what the detail covers in overlay mode.
     *
     * @param overlayContainment the expected value, {@value #OVERLAY_CONTAINMENT_LAYOUT}
     *                           or {@value #OVERLAY_CONTAINMENT_PAGE};
     *                           {@code null} asserts that the attribute is not set
     */
    public void assertOverlayContainment(String overlayContainment) {
        assertAttribute(OVERLAY_CONTAINMENT_ATTRIBUTE, overlayContainment);
    }

    /**
     * Click the backdrop, beside the detail. The detail closes only if the
     * application does so in a backdrop click listener.
     * <p>
     * Fails when the backdrop cannot be clicked: no detail is open, the layout is
     * not in overlay mode, or the detail covers the whole backdrop.
     */
    public void clickBackdrop() {
        Locator backdrop = getBackdropLocator();
        Locator.ClickOptions options = new Locator.ClickOptions();
        BoundingBox box = backdrop.boundingBox();
        if (box != null) {
            // The detail is at the end of the layout, over the backdrop: aim at the start.
            if (ORIENTATION_VERTICAL.equals(getOrientation())) {
                options.setPosition(box.width / 2, 1);
            } else {
                // The computed direction, as it can come from any ancestor.
                boolean rtl = (Boolean) getLocator().evaluate("el => getComputedStyle(el).direction === 'rtl'");
                options.setPosition(rtl ? box.width - 1 : 1, box.height / 2);
            }
        }
        backdrop.click(options);
        waitAfterAction();
    }

    /**
     * Press {@code Escape} on the focused element. The detail closes only if the
     * application does so in a detail escape press listener.
     * <p>
     * The component ignores the key unless the focus is in the detail. It moves
     * the focus there when the detail opens in overlay mode and holds something
     * focusable; otherwise focus a component of the detail first. With the focus in a layout
     * nested in the detail, only the nested layout reacts.
     */
    public void pressEscape() {
        getLocator().page().keyboard().press("Escape");
        waitAfterAction();
    }

    // ── Orientation ───────────────────────────────────────────────────

    /**
     * Get the current orientation.
     *
     * @return {@value #ORIENTATION_HORIZONTAL} or {@value #ORIENTATION_VERTICAL}
     */
    public String getOrientation() {
        return getLocator().getAttribute(ORIENTATION_ATTRIBUTE);
    }

    /**
     * Assert the orientation of the layout.
     *
     * @param orientation the expected value, {@value #ORIENTATION_HORIZONTAL} or
     *                    {@value #ORIENTATION_VERTICAL}; {@code null} asserts that
     *                    the attribute is not set
     */
    public void assertOrientation(String orientation) {
        assertAttribute(ORIENTATION_ATTRIBUTE, orientation);
    }

    private void assertAttribute(String name, String value) {
        if (value == null) {
            assertThat(getLocator()).not().hasAttribute(name, Pattern.compile(".*"));
        } else {
            assertThat(getLocator()).hasAttribute(name, value);
        }
    }

    // ── Lookup by id or test id ────────────────────────────────────────

    /**
     * Get a {@code MasterDetailLayoutElement} by its {@code id}, searching the entire page.
     * <p>
     * A fallback for a component without a user-visible name: prefer the label or
     * text lookups when there is one. The id must match in full; two components
     * with that id fail with a strict-mode error.
     *
     * @param page the Playwright page
     * @param id   the full {@code id}
     * @return the matching {@code MasterDetailLayoutElement}
     */
    public static MasterDetailLayoutElement getById(Page page, String id) {
        return new MasterDetailLayoutElement(IdLocator.byId(page, FIELD_TAG_NAME, id));
    }

    /**
     * Get a {@code MasterDetailLayoutElement} by its {@code id}, scoped to the given locator.
     * <p>
     * A fallback for a component without a user-visible name. The id must match in
     * full; two components with that id inside the scope fail with a strict-mode
     * error.
     *
     * @param locator the locator whose subtree is searched
     * @param id      the full {@code id}
     * @return the matching {@code MasterDetailLayoutElement}
     */
    public static MasterDetailLayoutElement getById(Locator locator, String id) {
        return new MasterDetailLayoutElement(IdLocator.byId(locator, FIELD_TAG_NAME, id));
    }

    /**
     * Get a {@code MasterDetailLayoutElement} by its test id, searching the entire page.
     * <p>
     * The test id is Playwright's test id attribute, {@code data-testid} unless
     * reconfigured — the attribute Flow's {@code Component.setTestId(String)} sets.
     * A fallback for a component without a user-visible name; it must match in
     * full, and two components with that test id fail with a strict-mode error.
     *
     * @param page   the Playwright page
     * @param testId the full test id
     * @return the matching {@code MasterDetailLayoutElement}
     */
    public static MasterDetailLayoutElement getByTestId(Page page, String testId) {
        return new MasterDetailLayoutElement(IdLocator.byTestId(page, FIELD_TAG_NAME, testId));
    }

    /**
     * Get a {@code MasterDetailLayoutElement} by its test id, scoped to the given locator.
     * <p>
     * See {@link #getByTestId(Page, String)}; only components inside the scope are
     * considered.
     *
     * @param locator the locator whose subtree is searched
     * @param testId  the full test id
     * @return the matching {@code MasterDetailLayoutElement}
     */
    public static MasterDetailLayoutElement getByTestId(Locator locator, String testId) {
        return new MasterDetailLayoutElement(IdLocator.byTestId(locator, FIELD_TAG_NAME, testId));
    }
}
