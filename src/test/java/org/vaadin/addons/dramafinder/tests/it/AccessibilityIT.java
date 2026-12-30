package org.vaadin.addons.dramafinder.tests.it;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.vaadin.addons.dramafinder.Accessibility;
import org.vaadin.addons.dramafinder.element.ButtonElement;
import org.vaadin.addons.dramafinder.spring.SpringPlaywrightIT;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
public class AccessibilityIT extends SpringPlaywrightIT {

    @Override
    public String getView() {
        return "accessibility";
    }

    @Test
    public void accessibleViewPasses() {
        Accessibility.assertNoViolations(page);
    }

    @Test
    public void whatVaadinAddsInDevelopmentModeIsLeftOut() {
        // Production mode (-Pit) has neither tag. In development mode the real
        // dev tools element is registered and brings its own shadow root.
        page.evaluate("['copilot-main', 'vaadin-dev-tools'].forEach(tag => {"
                + "const host = document.body.appendChild(document.createElement(tag));"
                + "const root = host.shadowRoot ?? host.attachShadow({mode: 'open'});"
                + "root.append(document.createElement('input'));"
                + "})");

        Accessibility.assertNoViolations(page);
    }

    @Test
    public void violationNamesTheRuleAndTheElement() {
        ButtonElement.getByText(page, "Add unnamed button").click();

        AssertionError failure = assertThrows(AssertionError.class,
                () -> Accessibility.assertNoViolations(page));

        assertTrue(failure.getMessage().contains("aria-command-name"), failure.getMessage());
        assertTrue(failure.getMessage().contains("#unnamed"), failure.getMessage());
    }

    @Test
    public void configurationNarrowsTheScan() {
        ButtonElement.getByText(page, "Add unnamed button").click();

        Accessibility.assertNoViolations(page, axe -> axe.exclude("#unnamed"));
        Accessibility.assertNoViolations(page, axe -> axe.disableRules(List.of("aria-command-name")));
    }

    @Test
    public void scanThatCannotRunFails() {
        AssertionError failure = assertThrows(AssertionError.class,
                () -> Accessibility.assertNoViolations(page, axe -> axe.include("#missing")));

        assertTrue(failure.getMessage().contains("could not scan"), failure.getMessage());
    }

    @Test
    public void waitsForAnimationsToEnd() {
        ButtonElement.getByText(page, "Fade in text").click();

        Accessibility.assertNoViolations(page);
    }

    @Test
    public void waitsForAnimationsInShadowDom() {
        ButtonElement.getByText(page, "Fade in shadow text").click();

        Accessibility.assertNoViolations(page);
    }

    @Test
    public void scanWithoutAnyRuleFails() {
        AssertionError failure = assertThrows(AssertionError.class,
                () -> Accessibility.assertNoViolations(page, axe -> axe.withTags(List.of("wcag2-a"))));

        assertTrue(failure.getMessage().contains("ran no rule"), failure.getMessage());
    }
}
