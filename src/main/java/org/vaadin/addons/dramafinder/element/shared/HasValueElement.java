package org.vaadin.addons.dramafinder.element.shared;

import com.microsoft.playwright.Locator;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

/**
 * Mixin for components that expose a textual {@code value} through an input slot.
 */
public interface HasValueElement extends HasLocatorElement {

    /** Locator for the native input element inside the component. */
    default Locator getInputLocator() {
        return getLocator().locator("*[slot=\"input\"]").first(); // slot="helper"
    }

    /** Get the current string value. */
    default String getValue() {
        return getLocator().evaluate("el => el.value").toString();
    }

    /**
     * Set the field value as a user does: fill the input, then leave it. Leaving the field fires
     * the native {@code change} and {@code blur} events, so the value reaches the server whatever
     * the field's {@code ValueChangeMode} ({@code ON_CHANGE} or {@code ON_BLUR}) and the
     * component runs its own validation. Waits for the server round-trip afterwards.
     * <p>
     * The input is no longer focused afterwards. With {@code LAZY} or {@code TIMEOUT} the value
     * reaches the server only after the field's debounce, so check its effect with a retrying
     * assertion.
     */
    default void setValue(String value) {
        // Strict on the host: an ambiguous lookup fails before anything is typed. The input
        // locator ends in first(), so on its own it would quietly pick the first match.
        getLocator().waitFor();
        getInputLocator().fill(value);
        getInputLocator().blur();
        waitAfterAction();
    }

    /** Clear the input value. */
    default void clear() {
        setValue("");
    }

    /** Assert that the input value matches the expected string. */
    default void assertValue(String value) {
        assertThat(getInputLocator()).hasValue(value);
    }
}
