package org.vaadin.addons.dramafinder.tests.it;

import java.util.List;
import java.util.Map;

import com.deque.html.axecore.args.AxeRuleOptions;
import com.deque.html.axecore.args.AxeRunOptions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Isolated;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.vaadin.addons.dramafinder.Accessibility;
import org.vaadin.addons.dramafinder.element.ButtonElement;
import org.vaadin.addons.dramafinder.spring.SpringPlaywrightIT;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link Accessibility#setDefaults} applies to the whole JVM, so this class is
 * isolated from the ones that run in parallel.
 */
@Isolated
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
public class AccessibilityDefaultsIT extends SpringPlaywrightIT {

    private static final String UNNAMED_BUTTON = "aria-command-name";
    private static final String MISSING_ALT = "image-alt";

    @Override
    public String getView() {
        return "accessibility";
    }

    @BeforeEach
    public void addTwoViolations() {
        ButtonElement.getByText(page, "Add unnamed button").click();
        page.evaluate("() => { const image = document.createElement('img'); image.id = 'no-alt';"
                + "image.src = 'data:,'; document.querySelector('main').append(image); }");
    }

    @AfterEach
    public void removeDefaults() {
        Accessibility.setDefaults(axe -> { });
    }

    @Test
    public void defaultsApplyToEveryScan() {
        Accessibility.setDefaults(axe -> axe.disableRules(List.of(UNNAMED_BUTTON, MISSING_ALT)));

        Accessibility.assertNoViolations(page);
        Accessibility.assertNoViolations(page, axe -> axe.include("main"));
    }

    @Test
    public void rulesDisabledInOneCallAddToTheDefaults() {
        Accessibility.setDefaults(axe -> axe.disableRules(List.of(UNNAMED_BUTTON)));

        Accessibility.assertNoViolations(page, axe -> axe.disableRules(List.of(MISSING_ALT)));

        // Only for that call.
        assertViolation(MISSING_ALT, UNNAMED_BUTTON,
                assertThrows(AssertionError.class, () -> Accessibility.assertNoViolations(page)));
    }

    @Test
    public void partsExcludedInOneCallAddToTheDefaults() {
        Accessibility.setDefaults(axe -> axe.exclude("#unnamed"));

        Accessibility.assertNoViolations(page, axe -> axe.exclude("#no-alt"));
    }

    @Test
    public void oneCallCanRunARuleTheDefaultsDisable() {
        Accessibility.setDefaults(axe -> axe.disableRules(List.of(UNNAMED_BUTTON)));

        assertViolation(UNNAMED_BUTTON, MISSING_ALT, assertThrows(AssertionError.class,
                () -> Accessibility.assertNoViolations(page, axe -> axe.withRules(List.of(UNNAMED_BUTTON)))));
    }

    @Test
    public void optionsInOneCallReplaceTheDisabledRules() {
        Accessibility.setDefaults(axe -> axe.disableRules(List.of(UNNAMED_BUTTON)));

        assertViolation(UNNAMED_BUTTON, MISSING_ALT, assertThrows(AssertionError.class,
                () -> Accessibility.assertNoViolations(page,
                        axe -> axe.options(new AxeRunOptions()).disableRules(List.of(MISSING_ALT)))));
    }

    @Test
    public void defaultsCanReuseAnOptionsObject() {
        AxeRuleOptions disabled = new AxeRuleOptions();
        disabled.setEnabled(false);
        AxeRunOptions shared = new AxeRunOptions();
        shared.setRules(Map.of(UNNAMED_BUTTON, disabled));
        Accessibility.setDefaults(axe -> axe.options(shared));

        Accessibility.assertNoViolations(page, axe -> axe.disableRules(List.of(MISSING_ALT)));

        // The rule of that call is not left in the shared object.
        assertViolation(MISSING_ALT, UNNAMED_BUTTON,
                assertThrows(AssertionError.class, () -> Accessibility.assertNoViolations(page)));
    }

    @Test
    public void settingDefaultsAgainReplacesThem() {
        Accessibility.setDefaults(axe -> axe.disableRules(List.of(UNNAMED_BUTTON)));
        Accessibility.setDefaults(axe -> axe.disableRules(List.of(MISSING_ALT)));

        assertViolation(UNNAMED_BUTTON, MISSING_ALT,
                assertThrows(AssertionError.class, () -> Accessibility.assertNoViolations(page)));
    }

    private static void assertViolation(String expected, String notExpected, AssertionError failure) {
        assertTrue(failure.getMessage().contains(expected), failure.getMessage());
        assertFalse(failure.getMessage().contains(notExpected), failure.getMessage());
    }
}
