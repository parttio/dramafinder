package org.vaadin.addons.dramafinder.element;

import java.util.Locale;
import java.util.regex.Pattern;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import org.vaadin.addons.dramafinder.element.query.ComponentQuery;
import org.vaadin.addons.dramafinder.element.query.Findable;
import org.vaadin.addons.dramafinder.element.shared.FocusableElement;
import org.vaadin.addons.dramafinder.element.shared.HasStyleElement;
import org.vaadin.addons.dramafinder.element.shared.HasThemeElement;
import org.vaadin.addons.dramafinder.element.utils.IdLocator;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.vaadin.addons.dramafinder.element.utils.AssertionWaits.assertEventually;

/**
 * PlaywrightElement for {@code vaadin-scroller}.
 * <p>
 * Provides access to the scrolled content, helpers to scroll and read the scroll
 * position, and assertions on the position and the scroll direction. The host
 * itself is the scrolling and focusable element.
 */
@PlaywrightElement(ScrollerElement.FIELD_TAG_NAME)
public class ScrollerElement extends VaadinElement implements FocusableElement, HasStyleElement, HasThemeElement,
        Findable<ComponentQuery<ScrollerElement>> {

    public static final String FIELD_TAG_NAME = "vaadin-scroller";

    private static final String SCROLL_DIRECTION_ATTRIBUTE = "scroll-direction";

    // Scrolls twice: a smooth scroll still running moves the first position on for one
    // more frame. Scroll listeners run in a frame before its animation callbacks, so
    // waitAfterAction() then sees the request such a listener sends.
    private static final String SCROLL_JS = """
            async el => {
                const {left, top} = %s;
                for (let i = 0; i < 2; i++) {
                    el.scrollTo({left, top, behavior: 'instant'});
                    await new Promise(requestAnimationFrame);
                }
            }""";

    // Scroll positions can be fractional while the sizes are rounded
    private static final String AT_BOTTOM_JS = "el => el.scrollHeight - el.clientHeight - el.scrollTop <= 1";

    /**
     * The directions a scroller lets the user scroll in, named as in Flow's
     * {@code Scroller.ScrollDirection}.
     */
    public enum ScrollDirection {
        /** Only up and down. */
        VERTICAL,
        /** Only left and right. */
        HORIZONTAL,
        /** Both ways, the default. */
        BOTH,
        /** Not at all. */
        NONE
    }

    /**
     * Create a new {@code ScrollerElement}.
     *
     * @param locator the locator for the {@code <vaadin-scroller>} element
     */
    public ScrollerElement(Locator locator) {
        super(locator);
    }

    /**
     * Get the first {@code <vaadin-scroller>} on the page. An application layout
     * often has one in its drawer, which then comes first.
     *
     * @param page the Playwright page
     * @return the first {@code ScrollerElement}
     */
    public static ScrollerElement get(Page page) {
        return new ScrollerElement(page.locator(FIELD_TAG_NAME).first());
    }

    /**
     * Get the first {@code <vaadin-scroller>} within a locator scope.
     *
     * @param locator the scope to search within
     * @return the first {@code ScrollerElement} inside the scope
     */
    public static ScrollerElement get(Locator locator) {
        return new ScrollerElement(locator.locator(FIELD_TAG_NAME).first());
    }

    /**
     * Locator for the scrolled content: the component set with Flow's
     * {@code Scroller.setContent(..)}.
     *
     * @return the content locator
     */
    public Locator getContentLocator() {
        // css:light, to not pierce the shadow dom
        return getLocator().locator("css:light=:scope > :not([slot])");
    }

    // ── Scrolling ──────────────────────────────────────────────────────

    /**
     * Scroll to a position at once, without animation, then wait for the server
     * round-trip a scroll listener may trigger. A debounced listener sends its
     * request later: check its effect with a retrying assertion. The browser
     * limits the position to the scrollable range. A direction the user cannot
     * scroll in (see {@link #getScrollDirection()}) is scrolled as well.
     *
     * @param x the distance from the left edge of the content, in pixels; zero or
     *          negative in a right-to-left layout
     * @param y the distance from the top edge of the content, in pixels
     */
    public void scrollTo(int x, int y) {
        scroll("{left: %d, top: %d}".formatted(x, y));
    }

    /**
     * Scroll to the top, keeping the horizontal position.
     */
    public void scrollToTop() {
        scroll("{left: el.scrollLeft, top: 0}");
    }

    /**
     * Scroll to the bottom, keeping the horizontal position. Content that a
     * scroll listener adds at the end moves the bottom further down: scroll again
     * to reach it.
     */
    public void scrollToBottom() {
        scroll("{left: el.scrollLeft, top: el.scrollHeight}");
    }

    private void scroll(String target) {
        getLocator().evaluate(SCROLL_JS.formatted(target));
        waitAfterAction();
    }

    /**
     * Get the vertical scroll position. Read once, without waiting: check it with
     * {@link #assertScrollTop(int)}.
     *
     * @return the distance from the top edge of the content, rounded to a pixel
     */
    public int getScrollTop() {
        return ((Number) getLocator().evaluate("el => Math.round(el.scrollTop)")).intValue();
    }

    /**
     * Get the horizontal scroll position. Read once, without waiting: check it
     * with {@link #assertScrollLeft(int)}.
     *
     * @return the distance from the left edge of the content, rounded to a pixel;
     *         zero or negative in a right-to-left layout
     */
    public int getScrollLeft() {
        return ((Number) getLocator().evaluate("el => Math.round(el.scrollLeft)")).intValue();
    }

    /**
     * Assert the vertical scroll position, retrying until it matches or the
     * timeout expires.
     *
     * @param expected the expected distance from the top, in pixels
     */
    public void assertScrollTop(int expected) {
        assertEventually(getLocator().page(), "Scroller scroll top", this::getScrollTop, expected);
    }

    /**
     * Assert the horizontal scroll position, retrying until it matches or the
     * timeout expires.
     *
     * @param expected the expected distance from the left, in pixels; zero or
     *                 negative in a right-to-left layout
     */
    public void assertScrollLeft(int expected) {
        assertEventually(getLocator().page(), "Scroller scroll left", this::getScrollLeft, expected);
    }

    /**
     * Whether the end of the content is reached, to a pixel. Also {@code true}
     * when the content fits without scrolling.
     *
     * @return {@code true} when there is nothing left to scroll down to
     */
    public boolean isScrolledToBottom() {
        return (boolean) getLocator().evaluate(AT_BOTTOM_JS);
    }

    /**
     * Assert that the end of the content is reached, retrying until it is or the
     * timeout expires. Also passes when the content fits without scrolling.
     */
    public void assertScrolledToBottom() {
        assertEventually(getLocator().page(), "the scroller to be scrolled to the bottom", this::isScrolledToBottom);
    }

    /**
     * Assert that there is content left to scroll down to, retrying until there is
     * or the timeout expires.
     */
    public void assertNotScrolledToBottom() {
        assertEventually(getLocator().page(), "the scroller not to be scrolled to the bottom",
                () -> !isScrolledToBottom());
    }

    // ── Scroll direction ───────────────────────────────────────────────

    /**
     * Get the directions the user can scroll in.
     *
     * @return the scroll direction, {@link ScrollDirection#BOTH} when none is set
     */
    public ScrollDirection getScrollDirection() {
        String direction = getLocator().getAttribute(SCROLL_DIRECTION_ATTRIBUTE);
        return direction == null ? ScrollDirection.BOTH : ScrollDirection.valueOf(direction.toUpperCase(Locale.ROOT));
    }

    /**
     * Assert the directions the user can scroll in.
     *
     * @param expected the expected scroll direction, not {@code null};
     *                 {@link ScrollDirection#BOTH} is the default
     */
    public void assertScrollDirection(ScrollDirection expected) {
        if (expected == ScrollDirection.BOTH) {
            // The component has no value for both directions: the attribute is absent
            assertThat(getLocator()).not().hasAttribute(SCROLL_DIRECTION_ATTRIBUTE, Pattern.compile(".*"));
        } else {
            assertThat(getLocator()).hasAttribute(SCROLL_DIRECTION_ATTRIBUTE,
                    expected.name().toLowerCase(Locale.ROOT));
        }
    }

    // ── Lookup by id or test id ────────────────────────────────────────

    /**
     * Get a {@code ScrollerElement} by its {@code id}, searching the entire page.
     * <p>
     * A fallback for a component without a user-visible name: prefer the label or
     * text lookups when there is one. The id must match in full; two components
     * with that id fail with a strict-mode error.
     *
     * @param page the Playwright page
     * @param id   the full {@code id}
     * @return the matching {@code ScrollerElement}
     */
    public static ScrollerElement getById(Page page, String id) {
        return new ScrollerElement(IdLocator.byId(page, FIELD_TAG_NAME, id));
    }

    /**
     * Get a {@code ScrollerElement} by its {@code id}, scoped to the given locator.
     * <p>
     * A fallback for a component without a user-visible name. The id must match in
     * full; two components with that id inside the scope fail with a strict-mode
     * error.
     *
     * @param locator the locator whose subtree is searched
     * @param id      the full {@code id}
     * @return the matching {@code ScrollerElement}
     */
    public static ScrollerElement getById(Locator locator, String id) {
        return new ScrollerElement(IdLocator.byId(locator, FIELD_TAG_NAME, id));
    }

    /**
     * Get a {@code ScrollerElement} by its test id, searching the entire page.
     * <p>
     * The test id is Playwright's test id attribute, {@code data-testid} unless
     * reconfigured — the attribute Flow's {@code Component.setTestId(String)} sets.
     * A fallback for a component without a user-visible name; it must match in
     * full, and two components with that test id fail with a strict-mode error.
     *
     * @param page   the Playwright page
     * @param testId the full test id
     * @return the matching {@code ScrollerElement}
     */
    public static ScrollerElement getByTestId(Page page, String testId) {
        return new ScrollerElement(IdLocator.byTestId(page, FIELD_TAG_NAME, testId));
    }

    /**
     * Get a {@code ScrollerElement} by its test id, scoped to the given locator.
     * <p>
     * See {@link #getByTestId(Page, String)}; only components inside the scope are
     * considered.
     *
     * @param locator the locator whose subtree is searched
     * @param testId  the full test id
     * @return the matching {@code ScrollerElement}
     */
    public static ScrollerElement getByTestId(Locator locator, String testId) {
        return new ScrollerElement(IdLocator.byTestId(locator, FIELD_TAG_NAME, testId));
    }
}
