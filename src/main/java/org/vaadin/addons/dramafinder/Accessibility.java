package org.vaadin.addons.dramafinder;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.stream.Stream;

import com.deque.html.axecore.playwright.AxeBuilder;
import com.deque.html.axecore.results.AxeResults;
import com.deque.html.axecore.results.CheckedNode;
import com.deque.html.axecore.results.Rule;
import com.microsoft.playwright.Page;

/**
 * Checks a page against the accessibility rules of axe-core; needs
 * {@code com.deque.html.axe-core:playwright} on the test classpath, which
 * DramaFinder does not bring.
 * <p>
 * It scans once, without retrying: assert that the content to check is visible
 * first. Before the scan it waits for the server round-trip (unless
 * {@link AutoWait} is off) and, for up to five seconds, for running animations,
 * so a dialog that is still fading in is not reported for its colour contrast.
 * <p>
 * Vaadin's own connection indicator is left out. Results axe could not decide
 * ("incomplete") do not fail the assertion.
 */
public final class Accessibility {

    /**
     * Waits for the animations that end on their own, for five seconds at
     * most. Leaves out the ones that never finish: endless, paused, or driven
     * by scrolling. {@code getAnimations()} does not see into shadow roots,
     * where Vaadin animates its overlays, so each root is asked.
     */
    private static final String FINISH_ANIMATIONS_SCRIPT =
            // @formatter:off
            "() => {"
            + "const animationsIn = root => [...root.getAnimations(),"
            + "  ...[...root.querySelectorAll('*')].filter(e => e.shadowRoot)"
            + "    .flatMap(e => animationsIn(e.shadowRoot))];"
            + "return Promise.race(["
            + "  new Promise(resolve => setTimeout(resolve, 5000)),"
            + "  Promise.allSettled(animationsIn(document)"
            + "    .filter(a => a.playState === 'running' && a.timeline === document.timeline"
            + "      && a.effect && a.effect.getComputedTiming().endTime !== Infinity)"
            + "    .map(a => a.finished))"
            + "]).then(() => null);"
            + "}";
    // @formatter:on

    /**
     * Vaadin adds it to every page, outside any landmark, so the rule
     * {@code region} would fail on every view.
     */
    private static final String CONNECTION_INDICATOR = "vaadin-connection-indicator";

    /** Enough of an element's HTML to recognise it. */
    private static final int MAX_HTML_LENGTH = 200;

    private Accessibility() {
    }

    /**
     * Assert that axe finds no accessibility violation on the page, with all
     * the rules axe runs by default.
     *
     * @param page the page to scan
     * @throws AssertionError listing each violation with the elements it
     *                        concerns, or when axe could not scan the page
     */
    public static void assertNoViolations(Page page) {
        assertNoViolations(page, axe -> { });
    }

    /**
     * Assert that axe finds no accessibility violation, with a scan you
     * configure, for example
     * {@code axe -> axe.include("#order-form").disableRules(List.of("region"))}.
     *
     * @param page      the page to scan
     * @param configure narrows the scan: the parts of the page, the rules or
     *                  the standards ({@code withTags}) to check
     * @throws AssertionError listing each violation with the elements it
     *                        concerns, or when axe could not scan the page or
     *                        ran no rule, for example because {@code include}
     *                        matches nothing or axe has no rule for the tags
     */
    public static void assertNoViolations(Page page, Consumer<AxeBuilder> configure) {
        Objects.requireNonNull(configure, "configure");
        AxeBuilder axe = new AxeBuilder(page).exclude(CONNECTION_INDICATOR);
        configure.accept(axe);

        AutoWait.afterAction(page);
        page.evaluate(FINISH_ANIMATIONS_SCRIPT);

        AxeResults results = axe.analyze();
        // A failed scan comes back with an empty list of violations.
        if (results.isErrored()) {
            throw new AssertionError("axe could not scan " + page.url() + ": "
                    + results.getErrorMessage(), results.getError());
        }
        // A mistyped tag, or one without any rule, is no error for axe.
        if (Stream.of(results.getViolations(), results.getPasses(), results.getIncomplete(),
                results.getInapplicable()).allMatch(List::isEmpty)) {
            throw new AssertionError("axe ran no rule on " + page.url()
                    + ": check the tags or rules the scan is limited to");
        }
        List<Rule> violations = results.getViolations();
        if (!violations.isEmpty()) {
            throw new AssertionError(describe(page, violations));
        }
    }

    private static String describe(Page page, List<Rule> violations) {
        StringBuilder message = new StringBuilder("Expected no accessibility violations on ")
                .append(page.url()).append(", but axe found ").append(violations.size()).append(':');
        for (Rule rule : violations) {
            message.append("\n  [").append(rule.getImpact()).append("] ").append(rule.getId())
                    .append(": ").append(rule.getHelp())
                    .append("\n    ").append(rule.getHelpUrl());
            for (CheckedNode node : rule.getNodes()) {
                message.append("\n    - ").append(node.getTarget()).append(' ').append(shorten(node.getHtml()));
            }
        }
        return message.toString();
    }

    private static String shorten(String html) {
        String line = html.replaceAll("\\s+", " ");
        return line.length() <= MAX_HTML_LENGTH ? line : line.substring(0, MAX_HTML_LENGTH) + "...";
    }
}
