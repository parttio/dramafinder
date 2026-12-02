package org.vaadin.addons.dramafinder.tests.testuis;

import java.util.List;

import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/**
 * Combo boxes for checking that a selection really happened (issue #342): one whose server
 * rejects an item, one whose items are rendered with a text other than their label.
 */
@PageTitle("ComboBox Selection Demo")
@Route(value = "combo-box-selection", layout = MainLayout.class)
public class ComboBoxSelectionView extends Main {

    public ComboBoxSelectionView() {
        List<String> fruits = List.of("Apple", "Apricot", "Banana", "Cherry");

        ComboBox<String> rejecting = new ComboBox<>("Rejecting fruits");
        rejecting.setItems(fruits);
        rejecting.addValueChangeListener(e -> {
            if ("Cherry".equals(e.getValue())) {
                rejecting.setValue(e.getOldValue());
            }
        });

        ComboBox<String> rendered = new ComboBox<>("Rendered fruits");
        rendered.setItems(fruits);
        rendered.setRenderer(new ComponentRenderer<>(item -> new Span(item + " (fruit)")));
        Span renderedValue = new Span("empty");
        renderedValue.setId("rendered-value");
        rendered.addValueChangeListener(e -> renderedValue.setText(e.getValue() == null ? "empty" : e.getValue()));

        add(rejecting, rendered, renderedValue);
    }
}
