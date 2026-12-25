package org.vaadin.addons.dramafinder.tests.testuis;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.icon.FontIcon;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.SvgIcon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

@PageTitle("Icon Demo")
@Route(value = "icon", layout = MainLayout.class)
public class IconView extends Main {

    public static final String SVG_SRC = "data:image/svg+xml,"
            + "%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 16 16'%3E"
            + "%3Ccircle cx='8' cy='8' r='8'/%3E%3C/svg%3E";

    public IconView() {
        Icon status = VaadinIcon.CLOCK.create();
        status.setId("status-icon");
        status.setTestId("status");
        status.addClassName("status");
        status.setTooltipText("Order status");
        status.setColor("rgb(255, 0, 0)");

        Button finish = new Button("Finish", e -> status.setIcon(VaadinIcon.CHECK));

        Icon lumo = new Icon("lumo", "user");
        lumo.setId("lumo-icon");

        Icon named = VaadinIcon.WARNING.create();
        named.getElement().setAttribute("role", "img");
        named.getElement().setAttribute("aria-label", "Overdue");

        SvgIcon svg = new SvgIcon(SVG_SRC);
        svg.setId("svg-icon");
        Button clearSource = new Button("Clear source", e -> svg.setSrc(""));

        FontIcon font = new FontIcon("fa-solid", "fa-user");
        font.setId("font-icon");

        Button delete = new Button("Delete", VaadinIcon.TRASH.create());

        add(status, finish, lumo, named, svg, clearSource, font, delete);
    }
}
