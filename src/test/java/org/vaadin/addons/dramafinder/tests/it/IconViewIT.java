package org.vaadin.addons.dramafinder.tests.it;

import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.theme.lumo.LumoIcon;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.vaadin.addons.dramafinder.element.ButtonElement;
import org.vaadin.addons.dramafinder.element.IconElement;
import org.vaadin.addons.dramafinder.spring.SpringPlaywrightIT;
import org.vaadin.addons.dramafinder.tests.testuis.IconView;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.vaadin.addons.dramafinder.element.query.ElementQueries.find;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
public class IconViewIT extends SpringPlaywrightIT {

    @Override
    public String getView() {
        return "icon";
    }

    @Test
    public void testTitle() {
        assertThat(page).hasTitle("Icon Demo");
    }

    @Test
    public void testIconFromIconSet() {
        IconElement status = IconElement.getById(page, "status-icon");
        status.assertVisible();
        status.assertIcon(VaadinIcon.CLOCK);
        status.assertIcon("vaadin:clock");
        assertEquals("vaadin:clock", status.getIconName());
        status.assertSrc(null);
        assertNull(status.getSrc());

        IconElement.getById(page, "lumo-icon").assertIcon(LumoIcon.USER);
    }

    @Test
    public void testAssertIconFollowsServerChange() {
        IconElement status = IconElement.getByTestId(page, "status");
        status.assertIcon(VaadinIcon.CLOCK);
        ButtonElement.getByText(page, "Finish").click();
        status.assertIcon(VaadinIcon.CHECK);
    }

    @Test
    public void testAssertIconReportsBothNames() {
        AssertionError error = assertThrows(AssertionError.class,
                () -> IconElement.getById(page, "status-icon").assertIcon(VaadinIcon.CHECK));
        assertTrue(error.getMessage().contains("vaadin:check")
                && error.getMessage().contains("vaadin:clock"), error.getMessage());
    }

    @Test
    public void testSvgIcon() {
        IconElement svg = IconElement.getById(page, "svg-icon");
        svg.assertSrc(IconView.SVG_SRC);
        assertEquals(IconView.SVG_SRC, svg.getSrc());
        svg.assertNoIconName();
        assertNull(svg.getIconName());

        ButtonElement.getByText(page, "Clear source").click();
        svg.assertSrc(null);
    }

    @Test
    public void testFontIconHasNeitherNameNorSource() {
        IconElement font = IconElement.getById(page, "font-icon");
        assertThat(font.getLocator()).hasAttribute("icon-class", "fa-solid fa-user");
        font.assertNoIconName();
        font.assertSrc(null);
    }

    @Test
    public void testIconInsideComponent() {
        ButtonElement.getByText(page, "Delete").find(IconElement.class).single()
                .assertIcon(VaadinIcon.TRASH);
    }

    @Test
    public void testTypedQuery() {
        find(page, IconElement.class).withAttribute("icon", "vaadin:trash").single().assertVisible();
        find(page, IconElement.class).withAccessibleName("Overdue").single()
                .assertIcon(VaadinIcon.WARNING);
        find(page, IconElement.class).withClassName("status").single().assertIcon(VaadinIcon.CLOCK);
    }

    @Test
    public void testTooltip() {
        IconElement.getById(page, "status-icon").assertTooltipHasText("Order status");
    }

    @Test
    public void testStyle() {
        IconElement status = IconElement.getById(page, "status-icon");
        status.assertCssClass("status");
        assertEquals("rgb(255, 0, 0)", status.getComputedStyle("fill"));
    }
}
