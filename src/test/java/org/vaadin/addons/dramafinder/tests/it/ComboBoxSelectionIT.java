package org.vaadin.addons.dramafinder.tests.it;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.vaadin.addons.dramafinder.element.ComboBoxElement;
import org.vaadin.addons.dramafinder.spring.SpringPlaywrightIT;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link ComboBoxElement#selectItem} and {@link ComboBoxElement#filterAndSelectItem} fail at
 * once when the click does not select the item, and leave the overlay closed (issue #342).
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
public class ComboBoxSelectionIT extends SpringPlaywrightIT {

    @Override
    public String getView() {
        return "combo-box-selection";
    }

    @Test
    public void selectItemFailsWhenTheItemDoesNotGetSelected() {
        ComboBoxElement fruits = ComboBoxElement.getByLabel(page, "Rejecting fruits");
        fruits.selectItem("Banana");
        page.setDefaultTimeout(2000);
        AssertionError error = assertThrows(AssertionError.class, () -> fruits.selectItem("Cherry"));
        assertTrue(error.getMessage().contains("\"Cherry\""), error.getMessage());
        fruits.assertClosed();
    }

    @Test
    public void filterAndSelectItemFailsWhenTheItemDoesNotGetSelected() {
        ComboBoxElement fruits = ComboBoxElement.getByLabel(page, "Rejecting fruits");
        page.setDefaultTimeout(2000);
        AssertionError error = assertThrows(AssertionError.class,
                () -> fruits.filterAndSelectItem("Ch", "Cherry"));
        assertTrue(error.getMessage().contains("\"Cherry\""), error.getMessage());
        fruits.assertClosed();
    }

    @Test
    public void aRejectedItemFailsWithoutWaitingForTheTimeout() {
        ComboBoxElement fruits = ComboBoxElement.getByLabel(page, "Rejecting fruits");
        long start = System.nanoTime();
        assertThrows(AssertionError.class, () -> fruits.selectItem("Cherry"));
        long millis = (System.nanoTime() - start) / 1_000_000;
        assertTrue(millis < 5000, "took " + millis + " ms, with a default timeout of 15 s");
        fruits.assertClosed();
    }

    @Test
    public void selectsAnItemRenderedWithAnotherText() {
        ComboBoxElement fruits = ComboBoxElement.getByLabel(page, "Rendered fruits");
        fruits.selectItem("Banana (fruit)");
        assertThat(page.locator("#rendered-value")).hasText("Banana");
        fruits.assertClosed();
        fruits.filterAndSelectItem("Apr", "Apricot (fruit)");
        assertThat(page.locator("#rendered-value")).hasText("Apricot");
        fruits.assertClosed();
    }
}
