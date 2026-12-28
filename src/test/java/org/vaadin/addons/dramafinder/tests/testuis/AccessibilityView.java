package org.vaadin.addons.dramafinder.tests.testuis;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/**
 * A view without accessibility violations, and buttons that add one, for
 * {@code AccessibilityIT}. It has no layout, so a scan sees only this view.
 */
@PageTitle("Accessibility Demo")
@Route("accessibility")
public class AccessibilityView extends Main {

    public AccessibilityView() {
        Button addUnnamed = new Button("Add unnamed button", e -> {
            Button unnamed = new Button(VaadinIcon.TRASH.create());
            unnamed.setId("unnamed");
            add(unnamed);
        });
        Button fadeIn = new Button("Fade in text", e -> {
            Paragraph text = new Paragraph("Readable once it has faded in");
            // axe can't read the contrast on the theme's gradient background
            Div white = new Div(text);
            white.getStyle().set("background", "white").set("color", "black");
            add(white);
            text.getElement().executeJs("this.animate([{opacity: 0.1}, {opacity: 0.1}], 4000)");
        });
        Button animateForever = new Button("Animate forever", e -> {
            Paragraph text = new Paragraph("Always moving");
            add(text);
            text.getElement().executeJs(
                    "this.animate([{marginLeft: '0'}, {marginLeft: '9px'}], {duration: 500, iterations: Infinity})");
        });
        add(new H1("Accessibility"), new TextField("Name"), addUnnamed, fadeIn, animateForever);
    }
}
