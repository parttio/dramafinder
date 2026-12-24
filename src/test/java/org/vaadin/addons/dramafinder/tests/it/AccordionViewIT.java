package org.vaadin.addons.dramafinder.tests.it;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.vaadin.addons.dramafinder.HasTestView;
import org.vaadin.addons.dramafinder.element.AccordionElement;
import org.vaadin.addons.dramafinder.element.AccordionPanelElement;
import org.vaadin.addons.dramafinder.spring.SpringPlaywrightIT;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
public class AccordionViewIT extends SpringPlaywrightIT implements HasTestView {

    @Override
    public String getView() {
        return "accordion";
    }

    @Test
    public void testGetFactories() {
        AccordionElement first = AccordionElement.get(page);
        first.assertCssClass("custom-css");
        AccordionElement scoped = AccordionElement.get(page.locator("main"));
        scoped.assertPanelCount(4);
    }

    @Test
    public void testAccordion() {
        AccordionElement accordion = new AccordionElement(page.locator(".custom-css"));
        accordion.assertPanelCount(4);

        AccordionPanelElement panel1 = accordion.getPanel("Panel 1");
        panel1.assertOpened();
        panel1.assertContentVisible();

        AccordionPanelElement panel2 = accordion.getPanel("Panel 2");
        panel2.assertClosed();
        panel2.assertEnabled();
        assertTrue(panel2.isEnabled());
        accordion.openPanel("Panel 2");
        panel1.assertClosed();
        panel2.assertOpened();

        AccordionPanelElement disabledPanel = accordion.getPanel("Disabled Panel");
        disabledPanel.assertDisabled();
        assertFalse(disabledPanel.isEnabled());
        assertTrue(disabledPanel.isEnabled(false));
        disabledPanel.assertClosed();
        disabledPanel.getSummaryLocator().click();
        disabledPanel.assertClosed();

        AccordionPanelElement openedPanel = accordion.getOpenedPanel();
        assertEquals("Panel 2", openedPanel.getSummaryText());
    }

    @Test
    public void testHasClass() {
        AccordionElement accordion = new AccordionElement(page.locator(".custom-css"));
        accordion.assertCssClass("custom-css");
    }


    @Test
    public void testContent() {
        AccordionElement accordion = new AccordionElement(page.locator(".custom-css"));

        AccordionPanelElement panel1 = accordion.getPanel("Panel 1");
        panel1.assertOpened();
        panel1.assertContentVisible();
        assertThat(panel1.getContentLocator()).hasText("Content 1");
    }

    @Test
    public void testHeadingLevel() {
        AccordionElement accordion = new AccordionElement(page.locator(".custom-accordion"));
        accordion.assertHeadingLevel(3);
        assertEquals(3, accordion.getHeadingLevel());
        accordion.getPanel("Component 1").assertHeadingLevel(3);
        assertEquals(3, accordion.getPanel("Panel 2").getHeadingLevel());

        AccordionElement withoutLevel = new AccordionElement(page.locator(".custom-css"));
        withoutLevel.assertHeadingLevel(null);
        assertNull(withoutLevel.getHeadingLevel());
        withoutLevel.getPanel("Panel 1").assertHeadingLevel(null);
        assertNull(withoutLevel.getPanel("Panel 1").getHeadingLevel());
    }
}
