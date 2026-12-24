package org.vaadin.addons.dramafinder.tests.testuis;

import java.util.function.Function;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;

/**
 * Grids whose cells hold links that navigate away, so clicking such a link
 * removes the grid from the DOM, and one whose selection navigates away.
 */
@PageTitle("Grid Navigation Demo")
@Route(value = "grid-navigation", layout = MainLayout.class)
public class GridNavigationView extends Main {

    public GridNavigationView() {
        add(new H2("Router Link Grid"), createGrid("router-link-grid", person -> {
            RouterLink link = new RouterLink(person.firstName(), GridNavigationTargetView.class);
            return fillCell(link);
        }));
        add(new H2("Reload Link Grid"), createGrid("reload-link-grid", person -> {
            Anchor link = new Anchor(GridNavigationTargetView.ROUTE, person.firstName());
            // Full page load instead of client-side navigation
            link.getElement().setAttribute("router-ignore", true);
            return fillCell(link);
        }));
        Grid<GridPerson> coveredGrid = createGrid("covered-link-grid", person -> coverCell(
                new RouterLink(person.firstName(), GridNavigationTargetView.class)));
        coveredGrid.getColumns().get(1).setRenderer(new ComponentRenderer<>(person -> coverCell(
                new RouterLink(person.lastName(), GridNavigationTargetView.class))));
        add(new H2("Covered Link Grid"), coveredGrid);
        Grid<GridPerson> allLinksGrid = createGrid("all-links-grid", person -> fillCell(
                new RouterLink(person.firstName(), GridNavigationTargetView.class)));
        allLinksGrid.getColumns().get(1).setRenderer(new ComponentRenderer<>(person -> fillCell(
                new RouterLink(person.lastName(), GridNavigationTargetView.class))));
        add(new H2("All Links Grid"), allLinksGrid);
        add(new H2("First Cell Covered Grid"), createGrid("first-covered-grid", person -> coverCell(
                new RouterLink(person.firstName(), GridNavigationTargetView.class))));
        add(new H2("Selection Navigates Grid"), createSelectionNavigatesGrid());
    }

    // A master list: selecting a row leaves the view, taking the grid with it
    private static Grid<GridPerson> createSelectionNavigatesGrid() {
        Grid<GridPerson> grid = new Grid<>();
        grid.setId("select-navigates-grid");
        grid.setHeight("300px");
        grid.addColumn(GridPerson::firstName).setHeader("First Name");
        grid.addColumn(GridPerson::lastName).setHeader("Last Name");
        grid.setItems(GridBasicView.generatePersons(10));
        grid.asSingleSelect().addValueChangeListener(e -> {
            if (e.getValue() != null) {
                UI.getCurrent().navigate(GridNavigationTargetView.class);
            }
        });
        return grid;
    }

    private Grid<GridPerson> createGrid(String id, Function<GridPerson, Component> linkFactory) {
        Grid<GridPerson> grid = new Grid<>();
        grid.setId(id);
        grid.setHeight("300px");
        grid.addColumn(new ComponentRenderer<>(linkFactory::apply)).setHeader("First Name");
        grid.addColumn(GridPerson::lastName).setHeader("Last Name");
        grid.setItems(GridBasicView.generatePersons(10));
        return grid;
    }

    // Make the link cover the whole cell, so a click on the cell lands on it
    private static Component fillCell(Component link) {
        link.getElement().getStyle().set("display", "block").set("width", "100%");
        return link;
    }

    // Make the link also cover the padding of the cell, leaving no spot to click for selection
    private static Component coverCell(Component link) {
        link.getElement().getStyle().set("display", "block").set("margin", "-50px").set("padding", "50px");
        return link;
    }
}
