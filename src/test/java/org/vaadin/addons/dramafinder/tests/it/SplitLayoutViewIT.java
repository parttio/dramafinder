package org.vaadin.addons.dramafinder.tests.it;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.BoundingBox;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.vaadin.addons.dramafinder.HasTestView;
import org.vaadin.addons.dramafinder.element.SplitLayoutElement;
import org.vaadin.addons.dramafinder.spring.SpringPlaywrightIT;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
public class SplitLayoutViewIT extends SpringPlaywrightIT implements HasTestView {

    @Override
    public String getView() {
        return "splitlayout";
    }

    @Test
    public void testGetScopedToALocator() {
        SplitLayoutElement split = SplitLayoutElement.get(page.locator("main"));
        split.assertHorizontal();
        assertThat(split.getPrimaryLocator().getByText("Primary 1")).isVisible();
    }

    @Test
    public void testDefaultHorizontal() {
        SplitLayoutElement split = SplitLayoutElement.get(page);
        assertThat(split.getLocator()).isVisible();
        split.assertHorizontal();

        assertThat(split.getPrimaryLocator().getByText("Primary 1")).isVisible();
        assertThat(split.getSecondaryLocator().getByText("Secondary 1")).isVisible();

    }

    @Test
    public void testVertical() {
        Locator verticalHost = page.locator(SplitLayoutElement.FIELD_TAG_NAME + "[orientation='vertical']").first();
        SplitLayoutElement vertical = new SplitLayoutElement(verticalHost);
        vertical.assertVertical();
        assertThat(vertical.getPrimaryLocator().getByText("Primary V")).isVisible();
        assertThat(vertical.getSecondaryLocator().getByText("Secondary V")).isVisible();
    }

    @Test
    public void testSplitterPositionSet() {
        page.setViewportSize(1600, 1400);
        page.waitForTimeout(200);
        Locator positionedHost = page.locator(SplitLayoutElement.FIELD_TAG_NAME).nth(2);
        SplitLayoutElement splitLayoutElement = new SplitLayoutElement(positionedHost);
        assertThat(splitLayoutElement.getLocator()).isVisible();
        double initialWidth = splitLayoutElement.getPrimaryLocator().boundingBox().width;
        assertWidth(splitLayoutElement.getPrimaryLocator(), initialWidth, 2);
        splitLayoutElement.dragSplitterBy(-100, 0);
        assertWidth(splitLayoutElement.getPrimaryLocator(), initialWidth - 100, 5);
        splitLayoutElement.dragSplitterBy(-100, 0);
        assertWidth(splitLayoutElement.getPrimaryLocator(), initialWidth - 200, 5);
    }

    @Test
    public void testSplitterPositionSet2() {
        page.setViewportSize(1600, 1400);
        page.waitForTimeout(200);
        Locator positionedHost = page.locator(SplitLayoutElement.FIELD_TAG_NAME).nth(2);
        SplitLayoutElement splitLayoutElement = new SplitLayoutElement(positionedHost);
        assertThat(splitLayoutElement.getLocator()).isVisible();
        double initialWidth = splitLayoutElement.getPrimaryLocator().boundingBox().width;
        assertWidth(splitLayoutElement.getPrimaryLocator(), initialWidth, 2);
        splitLayoutElement.dragSplitterBy(100, 0);
        assertWidth(splitLayoutElement.getPrimaryLocator(), initialWidth + 100, 5);
        splitLayoutElement.dragSplitterBy(100, 0);
        assertWidth(splitLayoutElement.getPrimaryLocator(), initialWidth + 200, 5);
    }

    private static void assertWidth(Locator locator, double expectedWidth, double tolerance) {
        var box = locator.boundingBox();
        if (box == null) {
            throw new AssertionError("Element not found or not visible — cannot read width.");
        }

        double actual = box.width;

        if (Math.abs(actual - expectedWidth) > tolerance) {
            throw new AssertionError(
                    "Expected width: " + expectedWidth + "px but was: " + actual + "px"
            );
        }
    }

    @Test
    public void testResizeWithKeyboard() {
        // Leaves out the splitter of the layout nested in the primary area
        SplitLayoutElement split = SplitLayoutElement.getById(page, "outer-split");
        split.assertIsNotFocused();
        double initialWidth = primarySize(split).width;

        split.resizeWithKeyboard(3);
        split.assertIsFocused();
        double wider = primarySize(split).width;
        assertTrue(wider > initialWidth, "3 steps right: " + initialWidth + " -> " + wider);

        split.resizeWithKeyboard(-3);
        assertEquals(initialWidth, primarySize(split).width, 2);
        assertThat(page.locator("#splitter-moves")).not().hasText("0");
    }

    @Test
    public void testResizeVerticalWithKeyboard() {
        SplitLayoutElement split = SplitLayoutElement.getById(page, "tall-split");
        double initialHeight = primarySize(split).height;

        split.resizeWithKeyboard(-2);
        assertTrue(primarySize(split).height < initialHeight);
        split.resizeWithKeyboard(2);
        assertEquals(initialHeight, primarySize(split).height, 2);
    }

    @Test
    public void testFocusSplitter() {
        SplitLayoutElement split = SplitLayoutElement.getById(page, "outer-split");
        split.focus();
        split.assertIsFocused();
        split.blur();
        split.assertIsNotFocused();
    }

    private static BoundingBox primarySize(SplitLayoutElement split) {
        return split.getLocator().locator("css:light=:scope > [slot='primary']").boundingBox();
    }
}
