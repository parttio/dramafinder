package org.vaadin.addons.dramafinder.tests.testuis;

import java.util.Set;

import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.combobox.MultiSelectComboBox;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/**
 * Combo boxes that the application replaces on each change with a new one holding the value,
 * as an editor that rebuilds its rows does: the field a test picked in is gone afterwards.
 */
@PageTitle("Replacing Field Demo")
@Route(value = "replacing-field", layout = MainLayout.class)
public class ReplacingFieldView extends Main {

    private final Div productSlot = new Div();
    private final Div extrasSlot = new Div();
    private int generation;

    public ReplacingFieldView() {
        productSlot.add(product(null));
        extrasSlot.add(extras(Set.of("Bun", "Cake")));
        add(productSlot, extrasSlot);
    }

    private ComboBox<String> product(String value) {
        ComboBox<String> box = new ComboBox<>("Product", "Bun", "Cake");
        box.getElement().setAttribute("data-generation", String.valueOf(generation++));
        box.setValue(value);
        box.addValueChangeListener(e -> {
            productSlot.removeAll();
            productSlot.add(product(e.getValue()));
        });
        return box;
    }

    private MultiSelectComboBox<String> extras(Set<String> value) {
        MultiSelectComboBox<String> box = new MultiSelectComboBox<>("Extras", "Bun", "Cake");
        box.getElement().setAttribute("data-generation", String.valueOf(generation++));
        box.setValue(value);
        box.addValueChangeListener(e -> {
            extrasSlot.removeAll();
            extrasSlot.add(extras(e.getValue()));
        });
        return box;
    }
}
