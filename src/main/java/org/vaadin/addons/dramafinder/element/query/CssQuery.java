package org.vaadin.addons.dramafinder.element.query;

import java.util.Objects;

/**
 * The CSS selector an {@link ElementQuery} runs, as returned by
 * {@link ElementQuery#cssSelector()}: what the query finds, written so that a
 * script running in the page can find the same elements without asking
 * Playwright.
 * <p>
 * With {@code lightDom} set (the default for a query), the query leaves out
 * elements inside shadow roots, exactly like {@code querySelectorAll}: in the
 * page, {@code root.querySelectorAll(css)} finds what the query finds, where
 * {@code root} is the {@code document} for {@code find(page, ..)} and the scope
 * element for {@code find(locator, ..)} or {@code element.find(..)}. Without it
 * ({@link ElementQuery#includingShadowDom()}), the query also enters every
 * open shadow root, as Playwright's default CSS engine does, which
 * {@code querySelectorAll} alone does not.
 *
 * @param css      the plain CSS selector, e.g. {@code vaadin-button[id="save"]};
 *                 relative to the query's scope
 * @param lightDom {@code true} when the query searches the light DOM only
 */
public record CssQuery(String css, boolean lightDom) {

    /**
     * Create the selector.
     *
     * @param css      the plain CSS selector, not {@code null}
     * @param lightDom {@code true} when the query searches the light DOM only
     */
    public CssQuery {
        Objects.requireNonNull(css, "css");
    }

    /**
     * The selector as a Playwright locator takes it: the CSS behind
     * {@code css:light=} when the query searches the light DOM only, the plain
     * CSS otherwise.
     *
     * @return the Playwright selector, e.g. {@code css:light=vaadin-button[id="save"]}
     */
    public String playwrightSelector() {
        return lightDom ? ElementQueries.LIGHT_DOM + css : css;
    }
}
