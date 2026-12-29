package org.vaadin.addons.dramafinder;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.stream.Stream;

import com.deque.html.axecore.args.AxeRuleOptions;
import com.deque.html.axecore.args.AxeRunOptions;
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
 * What Vaadin adds to the page itself is left out: the connection indicator
 * and, in development mode, Copilot and the dev tools. {@link #setDefaults}
 * configures every scan, for example with the rules a project skips. Results axe
 * could not decide ("incomplete") do not fail the assertion.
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
     * Vaadin adds them to every page, the last two in development mode only.
     * The indicator is outside any landmark, so the rule {@code region} would
     * fail on every view; so would {@code label}, for Copilot's toolbar.
     */
    private static final List<String> ADDED_BY_VAADIN =
            List.of("vaadin-connection-indicator", "copilot-main", "vaadin-dev-tools");

    /** Enough of an element's HTML to recognise it. */
    private static final int MAX_HTML_LENGTH = 200;

    private static volatile Consumer<AxeBuilder> defaults = axe -> { };

    private Accessibility() {
    }

    /**
     * Configure every scan from now on, in the whole JVM, for example
     * {@code axe -> axe.disableRules(List.of("region"))}. Call it once, before
     * the tests run, such as in a static initializer of the base test class.
     * <p>
     * What a single call configures comes on top: the rules it disables and
     * the parts it includes or excludes are added to these, while its
     * {@code withTags}, {@code withRules} or {@code options} replaces the one
     * set here. {@code withRules} runs exactly the rules it lists, disabled or
     * not.
     *
     * @param configure applied to each scan before the call's own
     *                  configuration; replaces the previous defaults, so
     *                  {@code axe -> { }} removes them; not {@code null}
     */
    public static void setDefaults(Consumer<AxeBuilder> configure) {
        defaults = Objects.requireNonNull(configure, "configure");
    }

    /**
     * Assert that axe finds no accessibility violation on the page, with all
     * the rules axe runs by default, or as {@link #setDefaults} configured.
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
     * configure on top of the {@linkplain #setDefaults defaults}, for example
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
        AxeBuilder axe = new Scan(page);
        ADDED_BY_VAADIN.forEach(axe::exclude);
        defaults.accept(axe);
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

    /**
     * Adds up the disabled rules. In {@code AxeBuilder} each call replaces the
     * previous one, so a test that disables one more rule would lose the defaults.
     */
    private static final class Scan extends AxeBuilder {

        private AxeRunOptions options;

        private Scan(Page page) {
            super(page);
            options(new AxeRunOptions());
        }

        @Override
        public AxeBuilder disableRules(List<String> rules) {
            Map<String, AxeRuleOptions> all = new HashMap<>();
            if (options.getRules() != null) {
                all.putAll(options.getRules());
            }
            super.disableRules(rules);
            all.putAll(options.getRules());
            options.setRules(all);
            return this;
        }

        /**
         * Works on a copy. {@code AxeBuilder} changes the object it is given, so
         * one call's rules would stay in an object that the defaults reuse.
         * Without {@code xpath}: its getter fails when it is not set, and the
         * failure message does not use it.
         */
        @Override
        public AxeBuilder options(AxeRunOptions original) {
            options = new AxeRunOptions();
            options.setRunOnly(original.getRunOnly());
            options.setRules(original.getRules());
            options.setResultTypes(original.getResultTypes());
            options.setAbsolutePaths(original.getAbsolutePaths());
            options.setIFrames(original.getIFrames());
            options.setRestoreScroll(original.getRestoreScroll());
            options.setFrameWaitTimeInMilliseconds(original.getFrameWaitTimeInMilliseconds());
            return super.options(options);
        }
    }
}
