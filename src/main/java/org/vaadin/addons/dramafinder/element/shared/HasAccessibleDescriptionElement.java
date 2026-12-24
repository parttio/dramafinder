package org.vaadin.addons.dramafinder.element.shared;

import java.util.Objects;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.TimeoutError;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

/**
 * Mixin for field components with an accessible description: the text a screen
 * reader announces after the name, taken from the elements listed in
 * {@code aria-describedby}.
 * <p>
 * A field lists its own helper, error message and tooltip there, plus the
 * elements named by its {@code accessibleDescriptionRef} property
 * (Vaadin 25.3+), which Flow sets with {@code setAriaDescribedBy(..)}.
 */
public interface HasAccessibleDescriptionElement extends HasLocatorElement {

    /**
     * Locator carrying {@code aria-describedby}. Defaults to the root, as for a
     * field group; fields with an input of their own return that input.
     */
    default Locator getAccessibleDescriptionLocator() {
        return getLocator();
    }

    /**
     * Get the {@code accessibleDescriptionRef} property: the ids set with
     * {@code setAriaDescribedBy(..)}, without those of the helper, error message
     * or tooltip. Read without waiting.
     *
     * @return the id, or space-separated ids, or {@code null} when unset
     */
    default String getAccessibleDescriptionRef() {
        return (String) getLocator().evaluate("el => el.accessibleDescriptionRef || null");
    }

    /**
     * Assert the {@code accessibleDescriptionRef} property, retrying until the
     * timeout.
     *
     * @param ref the expected id or space-separated ids, or {@code null} to
     *            assert that none is set
     */
    default void assertAccessibleDescriptionRef(String ref) {
        if (ref != null) {
            assertThat(getLocator()).hasJSProperty("accessibleDescriptionRef", ref);
        } else {
            try {
                getLocator().page().waitForCondition(() -> getAccessibleDescriptionRef() == null);
            } catch (TimeoutError e) {
                throw new AssertionError("accessibleDescriptionRef mismatch. Expected: <unset>, actual: <"
                        + getAccessibleDescriptionRef() + ">", e);
            }
        }
    }

    /**
     * Get the whole accessible description: the texts of all the elements listed
     * in {@code aria-describedby}, the helper, error message and tooltip
     * included, joined with a space. Read without waiting.
     *
     * @return the whitespace-normalized description, or {@code null} when there
     *         is none
     */
    default String getAccessibleDescription() {
        return (String) getAccessibleDescriptionLocator().evaluate("""
                el => (el.getAttribute('aria-describedby') ?? '').split(/\\s+/).filter(Boolean)
                    .map(id => el.getRootNode().getElementById(id)?.textContent ?? '')
                    .join(' ').replace(/\\s+/g, ' ').trim() || null
                """);
    }

    /**
     * Assert the whole accessible description as the browser exposes it, the
     * helper, error message and tooltip included, retrying until the timeout.
     *
     * @param description the expected description, or {@code null} to assert that
     *                    there is none
     */
    default void assertAccessibleDescription(String description) {
        assertThat(getAccessibleDescriptionLocator())
                .hasAccessibleDescription(Objects.requireNonNullElse(description, ""));
    }
}
