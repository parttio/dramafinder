package org.vaadin.addons.dramafinder.element;

import com.microsoft.playwright.Locator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class ElementFactoryTest {

    static class NoTagElement extends VaadinElement {
        public NoTagElement(Locator locator) {
            super(locator);
        }
    }

    @PlaywrightElement("my-tag")
    static class NoLocatorConstructorElement extends VaadinElement {
        public NoLocatorConstructorElement() {
            super(null);
        }
    }

    @PlaywrightElement("my-tag")
    public static class FailingElement extends VaadinElement {
        static final RuntimeException FAILURE = new IllegalStateException("failure");

        public FailingElement(Locator locator) {
            super(locator);
            throw FAILURE;
        }
    }

    @Test
    void readsTheTagOfAnElementClass() {
        assertEquals("vaadin-button", ElementFactory.tagOf(ButtonElement.class));
    }

    @Test
    void refusesAClassWithoutTheAnnotation() {
        var e = assertThrows(IllegalArgumentException.class,
                () -> ElementFactory.tagOf(NoTagElement.class));
        assertEquals("NoTagElement is not annotated with @PlaywrightElement", e.getMessage());
    }

    @Test
    void refusesAClassWithoutALocatorConstructor() {
        var e = assertThrows(IllegalArgumentException.class,
                () -> ElementFactory.create(NoLocatorConstructorElement.class, null));
        assertEquals("Cannot instantiate NoLocatorConstructorElement", e.getMessage());
    }

    @Test
    void keepsTheConstructorFailureAsTheCause() {
        var e = assertThrows(IllegalArgumentException.class,
                () -> ElementFactory.create(FailingElement.class, null));
        assertSame(FailingElement.FAILURE, e.getCause());
    }
}
