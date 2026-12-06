package org.vaadin.addons.dramafinder.element;

import com.microsoft.playwright.Locator;
import org.vaadin.addons.dramafinder.element.shared.FocusableElement;
import org.vaadin.addons.dramafinder.element.shared.HasDisabledAttributeElement;
import org.vaadin.addons.dramafinder.element.shared.HasStyleElement;
import org.vaadin.addons.dramafinder.element.shared.HasThemeElement;

/**
 * Element for a component of any tag that has no element class of its own:
 * an add-on, a custom component, a layout or a plain HTML element.
 * <p>
 * It offers the {@link VaadinElement} API (text, DOM properties, tag name,
 * click, visibility) plus CSS classes, inline and computed style
 * ({@link HasStyleElement}), theme variants ({@link HasThemeElement}), focus
 * on the host ({@link FocusableElement}) and enabled state read from the
 * host's {@code disabled} attribute ({@link HasDisabledAttributeElement}),
 * which Flow sets on any component disabled with {@code setEnabled(false)}.
 * Get one with {@link VaadinElement#of(Locator)}, or find components by tag
 * with {@code ElementQueries.find(page, "my-component")}. Prefer the
 * component's own element class when there is one.
 */
public class GenericElement extends VaadinElement
        implements FocusableElement, HasDisabledAttributeElement, HasStyleElement, HasThemeElement {

    /**
     * Create a new {@code GenericElement}.
     *
     * @param locator the locator for the element
     */
    public GenericElement(Locator locator) {
        super(locator);
    }

    /**
     * Get the component's own text, the text {@code withText(..)} finds it
     * by: children assigned to a named slot are left out. See {@link VaadinElement#getOwnText()}.
     *
     * @return the own text, or an empty string when the component has none
     */
    @Override
    public String getText() {
        return getOwnText();
    }
}
