package org.vaadin.addons.dramafinder.tests.it;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.vaadin.addons.dramafinder.HasTestView;
import org.vaadin.addons.dramafinder.element.ScrollerElement;
import org.vaadin.addons.dramafinder.element.ScrollerElement.ScrollDirection;
import org.vaadin.addons.dramafinder.spring.SpringPlaywrightIT;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.vaadin.addons.dramafinder.element.query.ElementQueries.find;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
public class ScrollerViewIT extends SpringPlaywrightIT implements HasTestView {

    @Override
    public String getView() {
        return "scroller";
    }

    @Test
    public void testLookups() {
        // The first scroller of the page is the one in the layout's drawer
        assertThat(ScrollerElement.get(page).getContentLocator()).hasJSProperty("localName", "vaadin-side-nav");
        assertThat(ScrollerElement.get(page.locator("main")).getContentLocator()).hasText("Both ways");
        assertThat(find(page, ScrollerElement.class).withClassName("custom-scroller").single().getContentLocator())
                .hasText("Both ways");
    }

    @Test
    public void testScrollTo() {
        ScrollerElement scroller = ScrollerElement.getById(page, "both-scroller");
        scroller.assertScrollTop(0);
        scroller.assertScrollLeft(0);

        scroller.scrollTo(50, 120);
        assertEquals(120, scroller.getScrollTop());
        assertEquals(50, scroller.getScrollLeft());

        // limited to the scrollable range
        scroller.scrollTo(50, 100_000);
        scroller.assertScrolledToBottom();
        assertTrue(scroller.getScrollTop() < 1000);
    }

    @Test
    public void testScrollToBottomAndTop() {
        ScrollerElement scroller = ScrollerElement.getById(page, "both-scroller");
        assertFalse(scroller.isScrolledToBottom());
        scroller.assertNotScrolledToBottom();
        scroller.scrollTo(50, 0);

        scroller.scrollToBottom();
        assertTrue(scroller.isScrolledToBottom());
        scroller.assertScrolledToBottom();
        scroller.assertScrollLeft(50);

        scroller.scrollToTop();
        scroller.assertNotScrolledToBottom();
        scroller.assertScrollTop(0);
        scroller.assertScrollLeft(50);
    }

    @Test
    public void testContentThatFitsIsAtTheBottom() {
        ScrollerElement.getById(page, "fitting-scroller").assertScrolledToBottom();
    }

    @Test
    public void testAssertionsWaitForAnAnimatedScroll() {
        ScrollerElement scroller = ScrollerElement.getById(page, "smooth-scroller");
        page.getByText("To bottom").click();
        scroller.assertScrolledToBottom();

        // the helpers don't animate
        scroller.scrollToTop();
        assertEquals(0, scroller.getScrollTop());
    }

    @Test
    public void testScrollToStopsARunningAnimation() {
        ScrollerElement scroller = ScrollerElement.getById(page, "smooth-scroller");
        page.getByText("To bottom").click();
        page.waitForCondition(() -> scroller.getScrollTop() > 0);
        scroller.scrollTo(0, 300);
        assertEquals(300, scroller.getScrollTop());
    }

    @Test
    public void testScrollWaitsForTheServer() {
        ScrollerElement scroller = ScrollerElement.getById(page, "loading-scroller");
        assertEquals(20, scroller.getContentLocator().locator("> div").count());
        scroller.scrollToBottom();
        assertEquals(40, scroller.getContentLocator().locator("> div").count());
        scroller.scrollToBottom();
        assertEquals(60, scroller.getContentLocator().locator("> div").count());
    }

    @Test
    public void testScrollDirection() {
        assertDirection("both-scroller", ScrollDirection.BOTH);
        assertDirection("vertical-scroller", ScrollDirection.VERTICAL);
        assertDirection("horizontal-scroller", ScrollDirection.HORIZONTAL);
        assertDirection("none-scroller", ScrollDirection.NONE);

        page.getByText("Both directions").click();
        assertDirection("vertical-scroller", ScrollDirection.BOTH);
    }

    @Test
    public void testFailuresNameThePosition() {
        ScrollerElement scroller = ScrollerElement.getById(page, "both-scroller");
        page.setDefaultTimeout(500);
        AssertionError error = assertThrows(AssertionError.class, () -> scroller.assertScrollTop(10));
        assertEquals("Scroller scroll top mismatch. Expected: <10>, actual: <0>", error.getMessage());
        assertThrows(AssertionError.class, scroller::assertScrolledToBottom);
    }

    @Test
    public void testThemeAndStyle() {
        ScrollerElement scroller = ScrollerElement.getById(page, "both-scroller");
        scroller.assertTheme("overflow-indicators");
        scroller.assertCssClass("custom-scroller");
    }

    @Test
    public void testScrollWithTheKeyboard() {
        ScrollerElement scroller = ScrollerElement.getById(page, "both-scroller");
        scroller.focus();
        scroller.assertIsFocused();
        page.keyboard().press("End");
        scroller.assertScrolledToBottom();
    }

    private void assertDirection(String id, ScrollDirection expected) {
        ScrollerElement scroller = ScrollerElement.getById(page, id);
        scroller.assertScrollDirection(expected);
        assertEquals(expected, scroller.getScrollDirection());
    }
}
