package org.vaadin.addons.dramafinder.tests.testuis;

import java.util.stream.IntStream;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.Scroller;
import com.vaadin.flow.component.orderedlayout.Scroller.ScrollDirection;
import com.vaadin.flow.component.orderedlayout.ScrollerVariant;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

@PageTitle("Scroller Demo")
@Route(value = "scroller", layout = MainLayout.class)
public class ScrollerView extends Main {

    public ScrollerView() {
        Scroller both = scroller("both-scroller", content("Both ways"));
        both.addThemeVariants(ScrollerVariant.OVERFLOW_INDICATORS);
        both.addClassName("custom-scroller");

        Scroller vertical = scroller("vertical-scroller", content("Up and down"));
        vertical.setScrollDirection(ScrollDirection.VERTICAL);
        Scroller horizontal = scroller("horizontal-scroller", content("Left and right"));
        horizontal.setScrollDirection(ScrollDirection.HORIZONTAL);
        Scroller none = scroller("none-scroller", content("Not at all"));
        none.setScrollDirection(ScrollDirection.NONE);
        Scroller fitting = scroller("fitting-scroller", new Span("Short"));
        add(both, vertical, horizontal, none, fitting);

        // Scrolls from the server, with an animation
        Scroller smooth = scroller("smooth-scroller", content("Smooth"));
        smooth.getStyle().set("scroll-behavior", "smooth");
        NativeButton toBottom = new NativeButton("To bottom", e -> smooth.scrollToBottom());
        NativeButton bothDirections = new NativeButton("Both directions",
                e -> vertical.setScrollDirection(ScrollDirection.BOTH));
        add(smooth, toBottom, bothDirections);

        // Loads more rows on the server each time the user scrolls
        Div rows = new Div();
        addRows(rows);
        Scroller loading = scroller("loading-scroller", rows);
        loading.getElement().addEventListener("scroll", e -> addRows(rows));
        add(loading);
    }

    private static void addRows(Div rows) {
        int count = (int) rows.getChildren().count();
        IntStream.rangeClosed(count + 1, count + 20).forEach(i -> rows.add(new Div("Row " + i)));
    }

    private static Scroller scroller(String id, Component content) {
        Scroller scroller = new Scroller(content);
        scroller.setId(id);
        scroller.setWidth("300px");
        scroller.setHeight("200px");
        return scroller;
    }

    // 1000 x 1000 pixels in a scroller of 300 x 200
    private static Div content(String text) {
        Div content = new Div(text);
        content.setWidth("1000px");
        content.setHeight("1000px");
        return content;
    }
}
