package org.vaadin.addons.dramafinder.tests.testuis;

import java.util.stream.Stream;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasAriaDescription;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.checkbox.CheckboxGroup;
import com.vaadin.flow.component.checkbox.Switch;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.combobox.MultiSelectComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.datetimepicker.DateTimePicker;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.slider.IntegerSlider;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.timepicker.TimePicker;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/** Every field described by the same element, plus fields with a helper or no description. */
@PageTitle("Accessible description")
@Route(value = "accessible-description", layout = MainLayout.class)
public class AccessibleDescriptionView extends Main {

    public AccessibleDescriptionView() {
        Span hint = new Span("Shared hint");
        hint.setId("hint");
        add(hint);

        CheckboxGroup<String> checkboxGroup = new CheckboxGroup<>("CheckboxGroup", "A", "B");
        RadioButtonGroup<String> radioGroup = new RadioButtonGroup<>("RadioButtonGroup", "A", "B");
        Stream.of(new TextField("TextField"), new TextArea("TextArea"), new EmailField("EmailField"),
                new PasswordField("PasswordField"), new NumberField("NumberField"), new IntegerField("IntegerField"),
                new BigDecimalField("BigDecimalField"), new ComboBox<String>("ComboBox"),
                new MultiSelectComboBox<String>("MultiSelectComboBox"), new DatePicker("DatePicker"),
                new TimePicker("TimePicker"), new Select<String>(), new Checkbox("Checkbox"), checkboxGroup,
                radioGroup, new Switch("Switch"), new IntegerSlider("Slider")).forEach(this::addDescribed);

        // Flow has no setAriaDescribedBy on DateTimePicker yet; the web component does
        DateTimePicker dateTimePicker = new DateTimePicker("DateTimePicker");
        dateTimePicker.setId("DateTimePicker");
        dateTimePicker.getElement().setProperty("accessibleDescriptionRef", "hint");
        add(dateTimePicker);

        TextField withHelper = new TextField("With helper");
        withHelper.setHelperText("Helper");
        withHelper.setAriaDescribedBy("hint");
        add(withHelper, new TextField("Plain"));
    }

    private void addDescribed(Component field) {
        // IntegerSlider renders vaadin-slider, wrapped by SliderElement
        field.setId(field.getClass().getSimpleName().replace("IntegerSlider", "Slider"));
        ((HasAriaDescription) field).setAriaDescribedBy("hint");
        add(field);
    }
}
