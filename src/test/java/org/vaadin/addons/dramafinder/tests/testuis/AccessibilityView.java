package org.vaadin.addons.dramafinder.tests.testuis;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Main;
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

    private static final String FADE = "text.animate([{opacity: 0.1}, {opacity: 0.1}], 4000)";

    public AccessibilityView() {
        Button addUnnamed = new Button("Add unnamed button", e -> {
            Button unnamed = new Button(VaadinIcon.TRASH.create());
            unnamed.setId("unnamed");
            add(unnamed);
        });
        Button fadeIn = new Button("Fade in text", e -> addOnWhite().getElement().executeJs(
                "const text = document.createElement('p');"
                        + "text.textContent = 'Readable once it has faded in';"
                        + "this.append(text);"
                        + FADE));
        Button fadeInShadow = new Button("Fade in shadow text", e -> addOnWhite().getElement().executeJs(
                "const text = document.createElement('p');"
                        + "text.textContent = 'Readable once it has faded in';"
                        + "this.attachShadow({mode: 'open'}).append(text);"
                        + FADE));
        add(new H1("Accessibility"), new TextField("Name"), addUnnamed, fadeIn, fadeInShadow);
    }

    /** axe can't read the contrast on the theme's gradient background. */
    private Div addOnWhite() {
        Div white = new Div();
        white.getStyle().set("background", "white").set("color", "black");
        add(white);
        return white;
    }
}
