package org.vaadin.addons.dramafinder;

import java.util.List;
import java.util.Optional;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.ParentLayout;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteAlias;
import com.vaadin.flow.router.RouteParam;
import com.vaadin.flow.router.RouteParameters;
import com.vaadin.flow.router.RoutePrefix;
import com.vaadin.flow.router.RouterLayout;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Static route resolution of {@link RouteNavigation}; no Vaadin service needed. */
class RouteNavigationTest {

    @RoutePrefix("app")
    static class AppLayout extends Div implements RouterLayout {
    }

    @RoutePrefix("admin")
    @ParentLayout(AppLayout.class)
    static class AdminLayout extends Div implements RouterLayout {
    }

    @RoutePrefix(value = "reports", absolute = true)
    @ParentLayout(AppLayout.class)
    static class ReportsLayout extends Div implements RouterLayout {
    }

    @Route("")
    static class RootView extends Div {
    }

    @Route
    static class MainView extends Div {
    }

    @Route
    static class OrderListView extends Div {
    }

    @Route(value = "users", layout = AdminLayout.class)
    static class UsersView extends Div {
    }

    @Route(value = "login", layout = AdminLayout.class, absolute = true)
    static class LoginView extends Div {
    }

    @Route(value = "daily", layout = ReportsLayout.class)
    static class DailyView extends Div {
    }

    @Route(value = "user/:userId/edit/:tab?", layout = AdminLayout.class)
    static class UserEditView extends Div {
    }

    @Route(value = "item/:id([0-9]+)")
    static class ItemView extends Div {
    }

    @Route(value = "files/:path*")
    static class FilesView extends Div {
    }

    @Route("article")
    static class ArticleView extends Div implements HasUrlParameter<Integer> {
        @Override
        public void setParameter(BeforeEvent event, Integer parameter) {
        }
    }

    static class NotARoute extends Div {
    }

    // Bakery's StorefrontView (issue #318): an optional parameter and two aliases
    @Route(value = "storefront/:orderID?", layout = AppLayout.class)
    @RouteAlias(value = "storefront/:orderID/edit", layout = AppLayout.class)
    @RouteAlias("")
    static class StorefrontView extends Div {
    }

    @Route("dashboard")
    @RouteAlias(value = "home", layout = AdminLayout.class)
    static class DashboardView extends Div {
    }

    @Route("news")
    @RouteAlias(value = "latest", layout = AdminLayout.class, absolute = true)
    static class NewsView extends Div implements HasUrlParameter<String> {
        @Override
        public void setParameter(BeforeEvent event, String parameter) {
        }
    }

    @Test
    void resolvesRouteValuesAndPrefixes() {
        assertEquals("", RouteNavigation.pathOf(RootView.class));
        assertEquals("", RouteNavigation.pathOf(MainView.class));
        assertEquals("orderlist", RouteNavigation.pathOf(OrderListView.class));
        assertEquals("app/admin/users", RouteNavigation.pathOf(UsersView.class));
        assertEquals("login", RouteNavigation.pathOf(LoginView.class));
        assertEquals("reports/daily", RouteNavigation.pathOf(DailyView.class));
    }

    @Test
    void fillsTemplateParameters() {
        assertEquals("app/admin/user/:userId/edit/:tab?", RouteNavigation.templateOf(UserEditView.class));
        assertEquals("app/admin/user/42/edit",
                RouteNavigation.pathOf(UserEditView.class, new RouteParameters("userId", "42")));
        assertEquals("app/admin/user/42/edit/roles", RouteNavigation.pathOf(UserEditView.class,
                new RouteParameters(new RouteParam("userId", "42"), new RouteParam("tab", "roles"))));
        assertEquals("item/7", RouteNavigation.pathOf(ItemView.class, new RouteParameters("id", "7")));
        assertEquals("files/a/b%20c",
                RouteNavigation.pathOf(FilesView.class, new RouteParameters("path", "a/b c")));
        assertEquals("files", RouteNavigation.pathOf(FilesView.class));
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> RouteNavigation.pathOf(UserEditView.class));
        assertTrue(e.getMessage().contains(":userId"), e.getMessage());
    }

    @Test
    void appendsUrlParameter() {
        assertEquals("article/42", RouteNavigation.pathOf(ArticleView.class, 42));
        assertEquals("article", RouteNavigation.pathOf(ArticleView.class, (Object) null));
        assertThrows(IllegalArgumentException.class, () -> RouteNavigation.pathOf(UsersView.class, 1));
    }

    @Test
    void rejectsANonRoute() {
        assertThrows(IllegalArgumentException.class, () -> RouteNavigation.pathOf(NotARoute.class));
    }

    @Test
    void urlPatternMatchesTheViewOnly() {
        String base = "http://host/ctx/";
        for (String url : List.of("http://host/ctx/app/admin/user/42/edit",
                "http://host/ctx/app/admin/user/42/edit/roles?x=1",
                "http://host/ctx/app/admin/user/42/edit/#top")) {
            assertTrue(RouteNavigation.urlPattern(base, UserEditView.class).matcher(url).find(), url);
        }
        assertFalse(RouteNavigation.urlPattern(base, UserEditView.class)
                .matcher("http://host/ctx/app/admin/user/42").find());
        assertTrue(RouteNavigation.urlPattern(base, ItemView.class).matcher("http://host/ctx/item/7").find());
        assertFalse(RouteNavigation.urlPattern(base, ItemView.class).matcher("http://host/ctx/item/x").find());
        assertTrue(RouteNavigation.urlPattern(base, ArticleView.class).matcher("http://host/ctx/article/9").find());
        assertTrue(RouteNavigation.urlPattern(base, RootView.class).matcher("http://host/ctx/").find());
        assertTrue(RouteNavigation.urlPattern(base, RootView.class).matcher("http://host/ctx").find());
        assertFalse(RouteNavigation.urlPattern(base, RootView.class).matcher("http://host/ctx/other").find());
    }

    private static boolean at(Class<?> view, String path) {
        return RouteNavigation.urlPattern("http://host/ctx/", view).matcher("http://host/ctx/" + path).find();
    }

    @Test
    void urlPatternMatchesTheRouteAndEveryAlias() {
        for (String path : List.of("app/storefront", "app/storefront/", "app/storefront/42",
                "app/storefront/42?x=1", "app/storefront/42/edit", "app/storefront/42/edit/#top",
                "", "?x=1")) {
            assertTrue(at(StorefrontView.class, path), path);
        }
        for (String path : List.of("storefront", "app/storefront/42/view",
                "app/storefront/42/edit/more", "app", "other")) {
            assertFalse(at(StorefrontView.class, path), path);
        }
    }

    @Test
    void anAliasIsResolvedWithItsOwnLayout() {
        // a single @RouteAlias (no container) under a prefixed layout chain
        assertTrue(at(DashboardView.class, "dashboard"));
        assertTrue(at(DashboardView.class, "app/admin/home"));
        assertFalse(at(DashboardView.class, "home"));
        // absolute alias skips the prefixes; a HasUrlParameter view takes its parameter on aliases too
        assertTrue(at(NewsView.class, "latest"));
        assertTrue(at(NewsView.class, "latest/7"));
        assertTrue(at(NewsView.class, "news/7"));
        assertFalse(at(NewsView.class, "app/admin/latest"));
    }

    @Test
    void aliasesDoNotChangeTheRoutePath() {
        assertEquals("app/storefront/:orderID?", RouteNavigation.templateOf(StorefrontView.class));
        assertEquals("app/storefront", RouteNavigation.pathOf(StorefrontView.class));
        assertEquals("dashboard", RouteNavigation.pathOf(DashboardView.class));
    }

    @Test
    void patternsAreJavaScriptCompatible() {
        // Playwright runs the pattern in the browser: no \\Q...\\E quoting
        String pattern = RouteNavigation.urlPattern("http://host:8080/ctx/", UsersView.class).pattern();
        assertFalse(pattern.contains("\\Q"), pattern);
        assertEquals("http:\\/\\/host\\.a\\?b", RouteNavigation.quote("http://host.a?b"));
    }

    @Test
    void baseClassSignaturesStayFreeOfVaadinTypes() {
        // JUnit reflects over AbstractBasePlaywrightIT's methods: a Vaadin type in a
        // signature would break test classpaths without flow-server
        for (java.lang.reflect.Method m : AbstractBasePlaywrightIT.class.getDeclaredMethods()) {
            List<Class<?>> types = new java.util.ArrayList<>(List.of(m.getParameterTypes()));
            types.add(m.getReturnType());
            for (Class<?> type : types) {
                assertFalse(type.getName().startsWith("com.vaadin."), m + " uses " + type.getName());
            }
        }
    }

    @Test
    void readsDecodedQueryParameters() {
        assertEquals(Optional.of("2"), RouteNavigation.queryParameter("http://h/p?tab=2&x=1", "tab"));
        assertEquals(Optional.of("a b"), RouteNavigation.queryParameter("http://h/p?note=a+b", "note"));
        assertEquals(Optional.of("a b"), RouteNavigation.queryParameter("http://h/p?note=a%20b#f", "note"));
        assertEquals(Optional.of(""), RouteNavigation.queryParameter("http://h/p?flag", "flag"));
        assertEquals(Optional.empty(), RouteNavigation.queryParameter("http://h/p", "tab"));
    }

    @Test
    void readsThePathOfAUrl() {
        String base = "http://host/ctx/";
        assertEquals("orders/42", RouteNavigation.relativePath("http://host/ctx/orders/42/?x=1#top", base));
        assertEquals("café", RouteNavigation.relativePath("http://host/ctx/caf%C3%A9", base));
        assertEquals("", RouteNavigation.relativePath("http://host/ctx", base));
        assertEquals("", RouteNavigation.relativePath("http://host/ctx/?x=1", base));
        assertEquals("a", RouteNavigation.relativePath("http://host/a", "http://host"));
        assertNull(RouteNavigation.relativePath("http://host/other/a", base));
        assertNull(RouteNavigation.relativePath("http://host/ctxa", base));
        assertNull(RouteNavigation.relativePath("http://other/ctx/a", base));
        assertNull(RouteNavigation.relativePath("https://host/ctx/a", base));
    }

    @Test
    void tellsWhetherAUrlIsAView() {
        assertTrue(RouteNavigation.isAt("http://host/ctx/item/7", "http://host/ctx/", ItemView.class));
        assertTrue(RouteNavigation.isAt("http://host/ctx/latest", "http://host/ctx/", NewsView.class));
        assertFalse(RouteNavigation.isAt("http://host/ctx/item/x", "http://host/ctx/", ItemView.class));
    }

    @Test
    void joinsBaseUrlAndPath() {
        assertEquals("http://h/ctx/a/b", RouteNavigation.url("http://h/ctx/", "a/b"));
        assertEquals("http://h/ctx/a/b", RouteNavigation.url("http://h/ctx", "/a/b"));
        assertEquals("http://h/", RouteNavigation.url("http://h/", ""));
    }
}
