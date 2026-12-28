package org.vaadin.addons.dramafinder;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import com.deque.html.axecore.playwright.AxeBuilder;
import com.deque.html.axecore.results.AxeResults;
import com.deque.html.axecore.results.CheckedNode;
import com.deque.html.axecore.results.Rule;
import com.microsoft.playwright.Page;

/**
 * Checks a page against the accessibility rules of
 * <a href="https://github.com/dequelabs/axe-core">axe-core</a>.
 * <p>
 * Before it scans, it waits for the server round-trip (unless
 * {@link AutoWait} is off) and for running animations to end, so a dialog that
 * is still fading in is not reported for its colour contrast. It then scans
 * once: assert that the content you want checked is visible first.
 * <p>
 * It leaves out Vaadin's own connection indicator, which is on every page and
 * not in the application's hands. Otherwise a scan covers what the page shows at that moment, and automated rules find
 * only part of the accessibility problems. Results axe could not decide
 * ("incomplete") do not fail the assertion.
 * <p>
 * Requires {@code com.deque.html.axe-core:playwright} on the test classpath;
 * DramaFinder does not bring it.
 */
public final class Accessibility {

    /**
     * Waits for the animations that end on their own, for five seconds at
     * most. Leaves out the ones that never finish: endless, paused, or driven
     * by scrolling.
     */
    private static final String FINISH_ANIMATIONS_SCRIPT =
            // @formatter:off
            "() => Promise.race(["
            + "  new Promise(resolve => setTimeout(resolve, 5000)),"
            + "  Promise.allSettled(document.getAnimations()"
            + "    .filter(a => a.playState === 'running' && a.timeline === document.timeline"
            + "      && a.effect && a.effect.getComputedTiming().endTime !== Infinity)"
            + "    .map(a => a.finished))"
            + "]).then(() => null)";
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
     *                        concerns, or when axe could not scan the page, for
     *                        example because {@code include} matches nothing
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
