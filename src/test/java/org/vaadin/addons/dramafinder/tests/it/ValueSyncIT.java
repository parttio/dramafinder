package org.vaadin.addons.dramafinder.tests.it;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.vaadin.addons.dramafinder.element.IntegerFieldElement;
import org.vaadin.addons.dramafinder.element.TextFieldElement;
import org.vaadin.addons.dramafinder.element.TimePickerElement;
import org.vaadin.addons.dramafinder.spring.SpringPlaywrightIT;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

/** {@code setValue} gets the value to the server whatever the field's value change mode (issue #341). */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
public class ValueSyncIT extends SpringPlaywrightIT {

    @Override
    public String getView() {
        return "value-sync";
    }

    @Test
    public void onBlurFieldReachesTheServer() {
        TextFieldElement.getByLabel(page, "On blur").setValue("typed");
        assertThat(page.locator("#on-blur-value")).hasText("typed");
    }

    @Test
    public void serverCanRewriteTheValue() {
        TextFieldElement upper = TextFieldElement.getByLabel(page, "Upper case");
        upper.setValue("hello");
        upper.assertValue("HELLO");
    }

    @Test
    public void binderValidatesTheValue() {
        IntegerFieldElement amount = IntegerFieldElement.getByLabel(page, "Amount");
        amount.setValue("5");
        assertThat(page.locator("#amount-status")).hasText("invalid");
        amount.assertInvalid();
        amount.setValue("20");
        assertThat(page.locator("#amount-status")).hasText("valid");
        amount.assertValid();
    }

    @Test
    public void typedTimeReachesTheServer() {
        TimePickerElement.getByLabel(page, "Meeting time").setValue("10:30");
        assertThat(page.locator("#meeting-value")).hasText("10:30");
    }

    @Test
    public void onBlurNumberFieldReachesTheServer() {
        IntegerFieldElement.getByLabel(page, "Quantity").setValue(42);
        assertThat(page.locator("#quantity-value")).hasText("42");
    }
}
