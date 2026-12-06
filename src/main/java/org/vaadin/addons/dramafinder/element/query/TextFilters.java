package org.vaadin.addons.dramafinder.element.query;

/**
 * Filters for components identified by the text they show, such as
 * {@code vaadin-button} or {@code vaadin-tab}.
 * <p>
 * The text is the component's own text: its light-DOM content without the
 * children assigned to a named slot. A prefix or suffix component, a tooltip
 * or a badge's shadow-rendered number is therefore not part of it. The
 * elements bound to these filters read the same text with {@code getText()},
 * so a component found by {@code withText(text)} reports {@code text} again,
 * and the text it reports finds it.
 * <p>
 * One case stays out of reach of an exact match: when a named-slot child holds
 * text and the own text is split over several chunks (text nodes or child
 * elements), {@code withText} compares each chunk on its own; use
 * {@code withTextContaining} there.
 *
 * @param <Q> the query type returned by each filter
 */
public interface TextFilters<Q> extends Refinable<Q> {

    /**
     * Keep components whose own text is exactly {@code text}.
     * <p>
     * The match is case-sensitive and whitespace-normalized: surrounding
     * whitespace is ignored and inner whitespace runs match any whitespace run.
     *
     * @param text the full text
     * @return a new, narrowed query
     */
    default Q withText(String text) {
        return refine(QueryText.quote("with text", text),
                candidates -> candidates.locator(QueryText.ownTextIs(text)));
    }

    /**
     * Keep components whose own text contains {@code text}, ignoring the case
     * of ASCII letters.
     *
     * @param text part of the text
     * @return a new, narrowed query
     */
    default Q withTextContaining(String text) {
        return refine(QueryText.quote("with text containing", text),
                candidates -> candidates.locator(QueryText.ownTextContains(text)));
    }
}
