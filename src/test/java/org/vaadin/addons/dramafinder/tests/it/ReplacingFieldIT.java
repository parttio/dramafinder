package org.vaadin.addons.dramafinder.tests.it;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.vaadin.addons.dramafinder.element.ComboBoxElement;
import org.vaadin.addons.dramafinder.element.MultiSelectComboBoxElement;
import org.vaadin.addons.dramafinder.spring.SpringPlaywrightIT;

import static org.vaadin.addons.dramafinder.element.query.ElementQueries.find;

/**
 * Selecting in a combo box that the application replaces as it takes the value: the selection
 * goes through, and the call returns without waiting for the field that is gone.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
public class ReplacingFieldIT extends SpringPlaywrightIT {

    @Override
    public String getView() {
        return "replacing-field";
    }

    private ComboBoxElement product(int generation) {
        return find(page, ComboBoxElement.class).withAttribute("data-generation", String.valueOf(generation)).single();
    }

    private MultiSelectComboBoxElement extras(int generation) {
        return find(page, MultiSelectComboBoxElement.class)
                .withAttribute("data-generation", String.valueOf(generation)).single();
    }

    @Test
    public void selectItemInAComboBoxTheApplicationReplaces() {
        page.setDefaultTimeout(2000);
        product(0).selectItem("Bun");
        product(2).assertValue("Bun");
        product(2).assertClosed();
    }

    @Test
    public void filterAndSelectItemInAComboBoxTheApplicationReplaces() {
        page.setDefaultTimeout(2000);
        product(0).filterAndSelectItem("Ca", "Cake");
        product(2).assertValue("Cake");
    }

    @Test
    public void deselectAndSelectItemInAMultiSelectComboBoxTheApplicationReplaces() {
        page.setDefaultTimeout(2000);
        extras(1).deselectItem("Bun");
        extras(2).assertSelectedItems("Cake");
        extras(2).assertClosed();
        extras(2).selectItem("Bun");
        extras(3).assertSelectedItems("Bun", "Cake");
        extras(3).assertClosed();
    }
}
