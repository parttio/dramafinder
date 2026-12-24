package org.vaadin.addons.dramafinder.tests.it;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.PlaywrightException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.vaadin.addons.dramafinder.HasTestView;
import org.vaadin.addons.dramafinder.element.ButtonElement;
import org.vaadin.addons.dramafinder.element.MasterDetailLayoutElement;
import org.vaadin.addons.dramafinder.element.TextFieldElement;
import org.vaadin.addons.dramafinder.spring.SpringPlaywrightIT;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
public class MasterDetailLayoutViewIT extends SpringPlaywrightIT implements HasTestView {

    @Override
    public String getView() {
        return "master-detail-layout";
    }

    @Test
    public void testGet() {
        assertThat(MasterDetailLayoutElement.get(page).getLocator()).hasId("split-layout");
        Locator nestedOnly = page.locator("#split-layout");
        assertThat(MasterDetailLayoutElement.get(nestedOnly).getLocator()).hasId("nested-layout");
    }

    @Test
    public void testOpenAndCloseDetail() {
        MasterDetailLayoutElement layout = layout("split");
        layout.assertDetailClosed();
        assertFalse(layout.hasDetail());
        assertThat(layout.getDetailLocator()).hasCount(0);

        open("split");
        layout.assertDetailOpen();
        assertTrue(layout.hasDetail());
        assertThat(TextFieldElement.getByLabel(layout.getDetailLocator(), "Name split").getLocator()).isVisible();

        ButtonElement.getByText(layout.getDetailLocator(), "Close split").click();
        layout.assertDetailClosed();
        assertFalse(layout.hasDetail());
        assertThat(layout.getDetailLocator()).hasCount(0);
    }

    @Test
    public void testAreasLeaveOutANestedLayout() {
        MasterDetailLayoutElement layout = layout("split");
        MasterDetailLayoutElement nested = layout("nested");
        nested.assertDetailOpen();
        layout.assertDetailClosed();

        assertThat(layout.getMasterLocator()).hasId("nested-layout");
        assertThat(layout.getBackdropLocator()).hasCount(1);
        assertThat(nested.getMasterLocator()).hasText("Nested master");
        assertThat(nested.getDetailLocator()).hasText("Nested detail");
    }

    @Test
    public void testDetailPlaceholder() {
        MasterDetailLayoutElement layout = layout("split");
        assertThat(layout.getDetailPlaceholderLocator()).hasText("Select a person");
        assertThat(layout.getDetailPlaceholderLocator()).isVisible();

        open("split");
        layout.assertDetailOpen();
        assertThat(layout.getDetailPlaceholderLocator()).isHidden();
        assertThat(layout("overlay").getDetailPlaceholderLocator()).hasCount(0);
    }

    @Test
    public void testOverlayMode() {
        open("split");
        layout("split").assertDetailOpen();
        layout("split").assertNotOverlayMode();
        assertFalse(layout("split").isOverlayMode());

        MasterDetailLayoutElement layout = layout("overlay");
        layout.assertNotOverlayMode(); // nothing to overlay yet
        open("overlay");
        layout.assertOverlayMode();
        assertTrue(layout.isOverlayMode());
    }

    @ParameterizedTest
    @ValueSource(strings = {"overlay", "vertical", "page", "rtl"})
    public void testClickBackdrop(String name) {
        MasterDetailLayoutElement layout = layout(name);
        open(name);
        layout.assertDetailOpen();
        layout.clickBackdrop();
        layout.assertDetailClosed();
    }

    @Test
    public void testClickBackdropFailsWithoutOverlay() {
        page.setDefaultTimeout(1000);
        MasterDetailLayoutElement layout = layout("split");
        assertThrows(PlaywrightException.class, layout::clickBackdrop);
        open("split");
        layout.assertDetailOpen();
        assertThrows(PlaywrightException.class, layout::clickBackdrop);
        layout.assertDetailOpen();
    }

    @Test
    public void testPressEscapeInOverlayMode() {
        MasterDetailLayoutElement layout = layout("overlay");
        open("overlay");
        layout.assertDetailOpen();
        TextFieldElement.getByLabel(layout.getDetailLocator(), "Name overlay").assertIsFocused();
        layout.pressEscape();
        layout.assertDetailClosed();
    }

    @Test
    public void testPressEscapeNeedsTheFocusInTheDetail() {
        MasterDetailLayoutElement layout = layout("split");
        open("split");
        layout.assertDetailOpen();
        layout.pressEscape(); // the focus is still on the button outside the layout
        layout.assertDetailOpen();

        TextFieldElement.getByLabel(layout.getDetailLocator(), "Name split").focus();
        layout.pressEscape();
        layout.assertDetailClosed();
    }

    @Test
    public void testOrientation() {
        layout("split").assertOrientation(MasterDetailLayoutElement.ORIENTATION_HORIZONTAL);
        layout("vertical").assertOrientation(MasterDetailLayoutElement.ORIENTATION_VERTICAL);
        assertEquals("horizontal", layout("split").getOrientation());
        assertEquals("vertical", layout("vertical").getOrientation());
    }

    @Test
    public void testOverlayContainment() {
        layout("split").assertOverlayContainment(MasterDetailLayoutElement.OVERLAY_CONTAINMENT_LAYOUT);
        layout("page").assertOverlayContainment(MasterDetailLayoutElement.OVERLAY_CONTAINMENT_PAGE);
        assertEquals("layout", layout("split").getOverlayContainment());
        assertEquals("page", layout("page").getOverlayContainment());
    }

    @Test
    public void testThemeAndCssClass() {
        layout("overlay").assertTheme("demo-theme");
        layout("overlay").assertCssClass("custom-layout");
        layout("split").assertTheme(null);
    }

    private MasterDetailLayoutElement layout(String name) {
        return MasterDetailLayoutElement.getById(page, name + "-layout");
    }

    private void open(String name) {
        ButtonElement.getByText(page, "Open " + name).click();
    }
}
