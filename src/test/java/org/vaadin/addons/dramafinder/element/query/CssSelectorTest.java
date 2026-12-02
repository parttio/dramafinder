package org.vaadin.addons.dramafinder.element.query;

import java.util.Optional;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.vaadin.addons.dramafinder.element.ButtonElement;
import org.vaadin.addons.dramafinder.element.DialogElement;
import org.vaadin.addons.dramafinder.element.TextFieldElement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.vaadin.addons.dramafinder.element.query.ElementQueries.find;

/**
 * {@link ElementQuery#cssSelector()} reports the selector the query runs, and
 * nothing once a filter is not plain CSS (issue #349).
 */
class CssSelectorTest {

    private Page page;

    @BeforeEach
    void setUp() {
        page = mock(Page.class);
        when(page.locator(anyString())).thenReturn(mock(Locator.class, RETURNS_DEEP_STUBS));
    }

    @Test
    void startsFromTheElementSelectorInTheLightDom() {
        CssQuery css = find(page, ButtonElement.class).cssSelector().orElseThrow();
        assertEquals("vaadin-button", css.css());
        assertTrue(css.lightDom());
        assertEquals("css:light=vaadin-button", css.playwrightSelector());
    }

    @Test
    void theElementSelectorIsNotAlwaysATag() {
        assertEquals("vaadin-dialog[opened]", find(page, DialogElement.class).cssSelector().orElseThrow().css());
    }

    @Test
    void addsTheCssFiltersAndIsWhatThePageIsAskedFor() {
        CssQuery css = find(page, ButtonElement.class).withId("save").withTheme("primary")
                .withClassName("big").withAttribute("role", "button").cssSelector().orElseThrow();
        assertEquals("vaadin-button[id=\"save\"][theme~=\"primary\"][class~=\"big\"][role=\"button\"]",
                css.css());
        verify(page).locator(css.playwrightSelector());
    }

    @Test
    void escapesQuotesInValues() {
        assertEquals("vaadin-button[id=\"a\\\"b\"]",
                find(page, ButtonElement.class).withId("a\"b").cssSelector().orElseThrow().css());
    }

    @Test
    void includesAHostPlaceholder() {
        assertEquals("vaadin-text-field[placeholder=\"Ada\"]",
                find(page, TextFieldElement.class).withPlaceholder("Ada").cssSelector().orElseThrow().css());
    }

    @Test
    void includingShadowDomLeavesTheLightDom() {
        CssQuery css = find(page, ButtonElement.class).includingShadowDom().withId("save")
                .cssSelector().orElseThrow();
        assertEquals("vaadin-button[id=\"save\"]", css.css());
        assertFalse(css.lightDom());
        assertEquals("vaadin-button[id=\"save\"]", css.playwrightSelector());
    }

    @Test
    void aTagQueryHasOneToo() {
        assertEquals("my-card[class~=\"x\"]",
                find(page, "My-Card").withClassName("x").cssSelector().orElseThrow().css());
    }

    @Test
    void aScopedQueryIsRelativeToItsScope() {
        Locator scope = mock(Locator.class, RETURNS_DEEP_STUBS);
        assertEquals("vaadin-button", find(scope, ButtonElement.class).cssSelector().orElseThrow().css());
    }

    @Test
    void isEmptyOnceAFilterIsNotCss() {
        assertEquals(Optional.empty(), find(page, ButtonElement.class).withText("Save").cssSelector());
        assertEquals(Optional.empty(), find(page, ButtonElement.class).withTestId("save").cssSelector());
        assertEquals(Optional.empty(), find(page, TextFieldElement.class).withLabel("Name").cssSelector());
        assertEquals(Optional.empty(),
                find(page, ButtonElement.class).withAccessibleName("Save").withId("save").cssSelector());
        assertEquals(Optional.empty(),
                find(page, ButtonElement.class).refine(l -> l).cssSelector());
    }
}
