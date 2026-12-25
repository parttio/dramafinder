package org.vaadin.addons.dramafinder.tests.testuis;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.masterdetaillayout.MasterDetailLayout;
import com.vaadin.flow.component.masterdetaillayout.MasterDetailLayout.Orientation;
import com.vaadin.flow.component.masterdetaillayout.MasterDetailLayout.OverlayContainment;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

@PageTitle("Master-Detail Layout Demo")
@Route(value = "master-detail-layout", layout = MainLayout.class)
public class MasterDetailLayoutView extends Main {

    public MasterDetailLayoutView() {
        // Both areas fit next to each other; the master holds a layout of its own
        MasterDetailLayout nested = new MasterDetailLayout("100px", "100px");
        nested.setId("nested-layout");
        nested.setMaster(new Div("Nested master"));
        nested.setDetail(new Div("Nested detail"));
        MasterDetailLayout split = new MasterDetailLayout("300px", "200px");
        split.setId("split-layout");
        split.setDetailPlaceholder(new Span("Select a person"));
        addLayout(split, "split", nested);

        // Not enough room for both areas
        MasterDetailLayout overlay = new MasterDetailLayout("300px", "200px");
        overlay.setId("overlay-layout");
        overlay.setWidth("400px");
        overlay.getElement().setAttribute("theme", "demo-theme");
        overlay.getElement().getClassList().add("custom-layout");
        addLayout(overlay, "overlay", new Div("Master overlay"));

        MasterDetailLayout vertical = new MasterDetailLayout("200px", "100px");
        vertical.setId("vertical-layout");
        vertical.setOrientation(Orientation.VERTICAL);
        vertical.setForceOverlay(true);
        addLayout(vertical, "vertical", new Div("Master vertical"));

        MasterDetailLayout page = new MasterDetailLayout("300px", "200px");
        page.setId("page-layout");
        page.setForceOverlay(true);
        page.setOverlayContainment(OverlayContainment.PAGE);
        addLayout(page, "page", new Div("Master page"));

        // Right-to-left, so the detail is on the left
        MasterDetailLayout rtl = new MasterDetailLayout("300px", "200px");
        rtl.setId("rtl-layout");
        rtl.setForceOverlay(true);
        addLayout(rtl, "rtl", new Div("Master rtl"));
        Div rtlContainer = new Div(rtl); // the direction is inherited
        rtlContainer.getElement().setAttribute("dir", "rtl");
        add(rtlContainer);
    }

    /** Adds the layout, with a button that opens its detail and the listeners that close it. */
    private void addLayout(MasterDetailLayout layout, String name, Component master) {
        layout.setMaster(master);
        layout.setHeight("250px");
        layout.addBackdropClickListener(e -> layout.setDetail(null));
        layout.addDetailEscapePressListener(e -> layout.setDetail(null));
        Button open = new Button("Open " + name, e -> layout.setDetail(
                new Div(new TextField("Name " + name), new Button("Close " + name, c -> layout.setDetail(null)))));
        add(open, layout);
    }
}
