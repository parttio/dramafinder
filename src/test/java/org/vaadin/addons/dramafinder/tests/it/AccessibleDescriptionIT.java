package org.vaadin.addons.dramafinder.tests.it;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.vaadin.addons.dramafinder.HasTestView;
import org.vaadin.addons.dramafinder.element.BigDecimalFieldElement;
import org.vaadin.addons.dramafinder.element.CheckboxElement;
import org.vaadin.addons.dramafinder.element.CheckboxGroupElement;
import org.vaadin.addons.dramafinder.element.ComboBoxElement;
import org.vaadin.addons.dramafinder.element.DatePickerElement;
import org.vaadin.addons.dramafinder.element.DateTimePickerElement;
import org.vaadin.addons.dramafinder.element.EmailFieldElement;
import org.vaadin.addons.dramafinder.element.IntegerFieldElement;
import org.vaadin.addons.dramafinder.element.MultiSelectComboBoxElement;
import org.vaadin.addons.dramafinder.element.NumberFieldElement;
import org.vaadin.addons.dramafinder.element.PasswordFieldElement;
import org.vaadin.addons.dramafinder.element.RadioButtonGroupElement;
import org.vaadin.addons.dramafinder.element.SelectElement;
import org.vaadin.addons.dramafinder.element.SliderElement;
import org.vaadin.addons.dramafinder.element.SwitchElement;
import org.vaadin.addons.dramafinder.element.TextAreaElement;
import org.vaadin.addons.dramafinder.element.TextFieldElement;
import org.vaadin.addons.dramafinder.element.TimePickerElement;
import org.vaadin.addons.dramafinder.element.shared.HasAccessibleDescriptionElement;
import org.vaadin.addons.dramafinder.spring.SpringPlaywrightIT;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
public class AccessibleDescriptionIT extends SpringPlaywrightIT implements HasTestView {

    @Override
    public String getView() {
        return "accessible-description";
    }

    @Test
    public void everyFieldReadsItsDescription() {
        Map<String, HasAccessibleDescriptionElement> fields = Map.ofEntries(
                Map.entry("TextField", TextFieldElement.getById(page, "TextField")),
                Map.entry("TextArea", TextAreaElement.getById(page, "TextArea")),
                Map.entry("EmailField", EmailFieldElement.getById(page, "EmailField")),
                Map.entry("PasswordField", PasswordFieldElement.getById(page, "PasswordField")),
                Map.entry("NumberField", NumberFieldElement.getById(page, "NumberField")),
                Map.entry("IntegerField", IntegerFieldElement.getById(page, "IntegerField")),
                Map.entry("BigDecimalField", BigDecimalFieldElement.getById(page, "BigDecimalField")),
                Map.entry("ComboBox", ComboBoxElement.getById(page, "ComboBox")),
                Map.entry("MultiSelectComboBox", MultiSelectComboBoxElement.getById(page, "MultiSelectComboBox")),
                Map.entry("DatePicker", DatePickerElement.getById(page, "DatePicker")),
                Map.entry("TimePicker", TimePickerElement.getById(page, "TimePicker")),
                Map.entry("DateTimePicker", DateTimePickerElement.getById(page, "DateTimePicker")),
                Map.entry("Select", SelectElement.getById(page, "Select")),
                Map.entry("Checkbox", CheckboxElement.getById(page, "Checkbox")),
                Map.entry("CheckboxGroup", CheckboxGroupElement.getById(page, "CheckboxGroup")),
                Map.entry("RadioButtonGroup", RadioButtonGroupElement.getById(page, "RadioButtonGroup")),
                Map.entry("Switch", SwitchElement.getById(page, "Switch")),
                Map.entry("Slider", SliderElement.getById(page, "Slider")));
        fields.forEach((name, field) -> {
            field.assertAccessibleDescriptionRef("hint");
            assertEquals("hint", field.getAccessibleDescriptionRef(), name);
            field.assertAccessibleDescription("Shared hint");
            assertEquals("Shared hint", field.getAccessibleDescription(), name);
        });
    }

    @Test
    public void theDescriptionIncludesTheHelper() {
        TextFieldElement field = TextFieldElement.getByLabel(page, "With helper");
        field.assertAccessibleDescriptionRef("hint");
        String description = field.getAccessibleDescription();
        assertTrue(description.contains("Shared hint") && description.contains("Helper"), description);
        field.assertAccessibleDescription(description);
    }

    @Test
    public void aFieldWithoutDescription() {
        TextFieldElement field = TextFieldElement.getByLabel(page, "Plain");
        field.assertAccessibleDescriptionRef(null);
        assertNull(field.getAccessibleDescriptionRef());
        field.assertAccessibleDescription(null);
        assertNull(field.getAccessibleDescription());
    }
}
