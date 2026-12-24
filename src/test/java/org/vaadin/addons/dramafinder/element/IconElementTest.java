package org.vaadin.addons.dramafinder.element;

import java.util.concurrent.TimeUnit;

import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.theme.lumo.LumoIcon;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** {@link IconElement} names every icon constant as Flow does. */
class IconElementTest {

    @Test
    void everyVaadinIconHasTheNameFlowRenders() {
        for (VaadinIcon icon : VaadinIcon.values()) {
            assertEquals(icon.create().getElement().getAttribute("icon"), IconElement.toIconName(icon));
        }
    }

    @Test
    void everyLumoIconHasTheNameFlowRenders() {
        for (LumoIcon icon : LumoIcon.values()) {
            assertEquals(icon.create().getElement().getAttribute("icon"), IconElement.toIconName(icon));
        }
    }

    @Test
    void anotherEnumIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> IconElement.toIconName(TimeUnit.DAYS));
    }
}
