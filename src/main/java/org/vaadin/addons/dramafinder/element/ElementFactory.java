package org.vaadin.addons.dramafinder.element;

import java.lang.reflect.InvocationTargetException;

import com.microsoft.playwright.Locator;

/**
 * Creates the element wrappers a container hands out by class, such as a component
 * rendered in an item or a field wrapped by a custom field.
 */
final class ElementFactory {

    private ElementFactory() {
    }

    /**
     * The tag of an element class.
     *
     * @param type the element class
     * @return the value of its {@link PlaywrightElement} annotation
     * @throws IllegalArgumentException if {@code type} lacks the annotation
     */
    static String tagOf(Class<? extends VaadinElement> type) {
        PlaywrightElement annotation = type.getAnnotation(PlaywrightElement.class);
        if (annotation == null) {
            throw new IllegalArgumentException(
                    type.getSimpleName() + " is not annotated with @PlaywrightElement");
        }
        return annotation.value();
    }

    /**
     * Wrap the first component of the given type inside a parent.
     *
     * @param parent the locator to search in
     * @param type   the element class, annotated with {@link PlaywrightElement}
     * @param <T>    the element type
     * @return the wrapper of the first matching component
     * @throws IllegalArgumentException if {@code type} lacks the annotation or cannot be created
     */
    static <T extends VaadinElement> T firstIn(Locator parent, Class<T> type) {
        return create(type, parent.locator(tagOf(type)).first());
    }

    /**
     * Wrap a locator in the given element class.
     *
     * @param type    the element class, with a public {@code (Locator)} constructor
     * @param locator the locator of the component
     * @param <T>     the element type
     * @return the wrapper
     * @throws IllegalArgumentException if {@code type} cannot be created
     */
    static <T extends VaadinElement> T create(Class<T> type, Locator locator) {
        try {
            return type.getConstructor(Locator.class).newInstance(locator);
        } catch (InvocationTargetException e) {
            throw new IllegalArgumentException(
                    "Cannot instantiate " + type.getSimpleName(), e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException(
                    "Cannot instantiate " + type.getSimpleName(), e);
        }
    }
}
