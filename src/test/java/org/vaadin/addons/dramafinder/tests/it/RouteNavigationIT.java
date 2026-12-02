package org.vaadin.addons.dramafinder.tests.it;

import java.util.Optional;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.assertions.PlaywrightAssertions;
import com.vaadin.flow.router.RouteParameters;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Isolated;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.vaadin.addons.dramafinder.RouteNavigation;
import org.vaadin.addons.dramafinder.element.ButtonElement;
import org.vaadin.addons.dramafinder.spring.SpringPlaywrightIT;
import org.vaadin.addons.dramafinder.tests.testuis.navigation.ArticleView;
import org.vaadin.addons.dramafinder.tests.testuis.navigation.GreetingView;
import org.vaadin.addons.dramafinder.tests.testuis.navigation.LegacyProfileView;
import org.vaadin.addons.dramafinder.tests.testuis.navigation.ProfileView;
import org.vaadin.addons.dramafinder.tests.testuis.navigation.StorefrontView;
import org.vaadin.addons.dramafinder.tests.testuis.navigation.TopLevelView;
import org.vaadin.addons.dramafinder.tests.testuis.navigation.UserEditView;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Navigation by route class and location assertions (issue #204).
 * <p>
 * Isolated from the other test classes, which run in parallel: two tests
 * shorten the assertion timeout, which is JVM-wide, so the retrying assertions
 * of the other classes would give up after a second too.
 */
@Isolated
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
public class RouteNavigationIT extends SpringPlaywrightIT {

    private Locator text(String text) {
        return page.getByText(text, new Page.GetByTextOptions().setExact(true));
    }

    @Test
    public void navigatesToAPrefixedRoute() {
        navigate(ProfileView.class);
        assertPath("nav/profile");
        assertAt(ProfileView.class);
        assertThat(text("Profile")).isVisible();
    }

    @Test
    public void navigatesByNamingConvention() {
        navigate(GreetingView.class);
        assertPath("nav/greeting");
        assertThat(text("Greeting")).isVisible();
    }

    @Test
    public void absoluteRouteSkipsThePrefix() {
        navigate(TopLevelView.class);
        assertPath("top-level");
        assertThat(text("Top level")).isVisible();
    }

    @Test
    public void navigatesWithAUrlParameter() {
        navigate(ArticleView.class, "42");
        assertPath("nav/article/42");
        assertAt(ArticleView.class);
        assertThat(page.locator("#article")).hasText("Article 42");
    }

    @Test
    public void navigatesWithRouteParameters() {
        navigate(UserEditView.class, new RouteParameters("userId", "42"));
        assertPath("nav/user/42/edit");
        assertAt(UserEditView.class);
        assertThat(page.locator("#user")).hasText("Editing 42");
    }

    @Test
    public void assertAtFollowsAForward() {
        navigate(LegacyProfileView.class);
        assertAt(ProfileView.class);
    }

    @Test
    public void assertAtFailsOnAnotherView() {
        navigate(GreetingView.class);
        PlaywrightAssertions.setDefaultAssertionTimeout(1000);
        try {
            AssertionError e = assertThrows(AssertionError.class, () -> assertAt(ProfileView.class));
            assertTrue(e.getMessage().contains("nav/greeting"), e.getMessage());
        } finally {
            PlaywrightAssertions.setDefaultAssertionTimeout(5000);
        }
    }

    @Test
    public void matchesTheRouteWithAndWithoutItsOptionalParameter() {
        navigate(StorefrontView.class);
        assertPath("nav/storefront");
        assertAt(StorefrontView.class);
        assertTrue(isAt(StorefrontView.class));

        navigate(StorefrontView.class, new RouteParameters("orderID", "42"));
        assertPath("nav/storefront/42");
        assertAt(StorefrontView.class);
        assertTrue(isAt(StorefrontView.class));
        assertThat(page.locator("#order")).hasText("Order 42");
    }

    @Test
    public void matchesEveryRouteAlias() {
        RouteNavigation.open(page, getUrl(), "nav/storefront/42/edit");
        assertThat(page.locator("#order")).hasText("Order 42");
        assertAt(StorefrontView.class);
        assertTrue(isAt(StorefrontView.class));

        RouteNavigation.open(page, getUrl(), "nav");
        assertThat(page.locator("#order")).hasText("Order -");
        assertAt(StorefrontView.class);
        assertTrue(isAt(StorefrontView.class));
        assertFalse(isAt(ProfileView.class));
    }

    @Test
    public void anAliasDoesNotMatchAnotherView() {
        navigate(ProfileView.class);
        assertFalse(isAt(StorefrontView.class));
        PlaywrightAssertions.setDefaultAssertionTimeout(1000);
        try {
            assertThrows(AssertionError.class, () -> assertAt(StorefrontView.class));
        } finally {
            PlaywrightAssertions.setDefaultAssertionTimeout(5000);
        }
    }

    @Test
    public void assertsQueryParameters() {
        navigate(ProfileView.class);
        assertQueryParameter("tab", null);
        ButtonElement.getByText(page, "Open tab 2").click();
        assertAt(ProfileView.class);
        assertQueryParameter("tab", "2");
        assertQueryParameter("note", "a b");
    }

    @Test
    public void readsTheCurrentLocation() {
        navigate(UserEditView.class, new RouteParameters("userId", "42"));
        assertEquals("nav/user/42/edit", currentPath());
        assertTrue(isAt(UserEditView.class));
        assertFalse(isAt(ProfileView.class));
        assertEquals(Optional.empty(), queryParameter("tab"));

        navigate(ProfileView.class);
        ButtonElement.getByText(page, "Open tab 2").click();
        assertEquals(Optional.of("2"), queryParameter("tab"));
        assertEquals(Optional.of("a b"), queryParameter("note"));
        assertEquals("nav/profile", currentPath());
    }

    @Test
    public void readsAPushStateNavigationAtOnce() throws InterruptedException {
        navigate(GreetingView.class);
        // The navigation lands after the last browser call returned, as a Push- or timer-driven
        // one does. Playwright's Java client handles browser events only inside a call, so
        // page.url() stays on the old URL; a pushState inside the evaluate itself would already
        // be reported by the time the call returns, and prove nothing.
        page.evaluate("url => setTimeout(() => history.pushState({}, '', url))",
                getUrl() + "top-level/?q=caf%C3%A9");
        // Deliberately not a Playwright wait: any browser call would let page.url() catch up,
        // and that is what this test must exclude.
        Thread.sleep(500);
        assertEquals("top-level", currentPath());
        assertTrue(isAt(TopLevelView.class));
        assertEquals(Optional.of("café"), queryParameter("q"));
    }

    @Test
    public void thePathIsNullOutsideTheApplication() {
        navigate(GreetingView.class);
        assertNull(RouteNavigation.currentPath(page, getUrl() + "other-context/"));
        assertEquals("", RouteNavigation.currentPath(page, getUrl() + "nav/greeting"));
    }
}
