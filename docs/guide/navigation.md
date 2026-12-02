# Navigation

Each test starts on the view `getView()` returns. To move to another view, or to
check where the application took the user, navigate **by route class** rather
than by a hand-built URL: renaming a route or a `@RoutePrefix` then cannot break
a test silently.

## The starting view

```java
public class OrdersViewIT extends SpringPlaywrightIT {

    @Override
    public String getView() {
        return "orders"; // appended to getUrl() before each test
    }
}
```

`getUrl()` is the application root (`http://localhost:54321/`, including the
servlet context path); `getView()` defaults to the root view when you don't
override it.

## Navigating by route class

```java
// Views
@Route(value = "profile", layout = MainLayout.class)
public class ProfileView extends VerticalLayout { }

@Route("article")
public class ArticleView extends Div implements HasUrlParameter<String> { }

@Route("user/:userId/edit")
public class UserEditView extends Div implements BeforeEnterObserver { }
```

```java
navigate(ProfileView.class);                                         // /profile
navigate(ArticleView.class, "42");                                   // /article/42
navigate(UserEditView.class, new RouteParameters("userId", "42"));   // /user/42/edit
```

The path is resolved from `@Route`, the `@RoutePrefix` of the parent layouts
and Vaadin's naming convention for a `@Route` without a value
(`GreetingView` → `greeting`). `navigate` waits until Vaadin has finished
loading the view.

## Asserting where the browser is

```java
find(page, ButtonElement.class).withAccessibleName("Open profile").single().click();
assertAt(ProfileView.class);
```

`assertAt` retries until the timeout, so it follows redirects, forwards and
navigation guards:

```java
navigate(AdminView.class);
assertAt(LoginView.class);             // not signed in: the access checker reroutes

navigate(LegacyProfileView.class);     // forwards in beforeEnter
assertAt(ProfileView.class);
```

A parameterized route matches any parameter value. A view is also matched at
each of its `@RouteAlias` paths, with the same template rules as its `@Route`
(`:p` one segment, `:p?` zero or one, `:p*` the rest) and the `@RoutePrefix`
of the alias's own `layout`:

```java
@Route(value = "storefront/:orderID?", layout = MainLayout.class)
@RouteAlias(value = "storefront/:orderID/edit", layout = MainLayout.class)
@RouteAlias(value = "", layout = MainLayout.class)
public class StorefrontView extends Main { }

page.navigate(getUrl());               // the root alias
assertAt(StorefrontView.class);        // passes; so does isAt(StorefrontView.class)
```

`navigate` and `pathOf` always use the `@Route`. To check the exact path or
the query string:

```java
assertPath("article/42");              // path under getUrl(), query ignored
assertQueryParameter("tab", "2");      // ?tab=2
assertQueryParameter("note", "a b");   // compared decoded
assertQueryParameter("tab", null);     // no "tab" parameter
```

### Reading where the browser is

To branch on the location rather than assert it, read it. These read once,
without waiting, from `location.href`, so they already see a client-side
navigation (`RouterLink`, `history.pushState`) that `page.url()` reports only
after the next call to the browser:

```java
String path = currentPath();                     // "nav/user/42/edit": no slashes, no query
boolean onProfile = isAt(ProfileView.class);     // the non-asserting assertAt
Optional<String> tab = queryParameter("tab");    // decoded; empty when absent
```

`currentPath()` is `null` when the browser has left the application (another
host, or a path above the context path).

Don't replace these reads with `page.url()`. Playwright's Java client learns of
a navigation only during its next call to the browser, so a navigation that
lands after the last call — a server push, a timer, an action run with
`AutoWait` off — leaves `page.url()` on the old URL, and a loop that only polls
`page.url()` never sees it change.

A tool that already reads the page in a script of its own can add
`location.href` to that script and parse it without another round trip:

```java
String path = RouteNavigation.relativePath(href, getUrl());       // as currentPath()
boolean onProfile = RouteNavigation.isAt(href, getUrl(), ProfileView.class);
Optional<String> tab = RouteNavigation.queryParameter(href, "tab");
```

## Without the base class

The same helpers are static methods on `RouteNavigation`, for tests that manage
their own `Page`:

```java
import org.vaadin.addons.dramafinder.RouteNavigation;

String base = "http://localhost:" + port + "/";
RouteNavigation.navigate(page, base, ProfileView.class);
RouteNavigation.assertAt(page, base, ProfileView.class);
RouteNavigation.open(page, base, "orders?status=open");
String current = RouteNavigation.currentPath(page, base);
Optional<String> status = RouteNavigation.queryParameter(page, "status");
String path = RouteNavigation.pathOf(UserEditView.class, new RouteParameters("userId", "42"));
```

`RouteNavigation` needs `com.vaadin:flow-server` on the test classpath, which a
Vaadin application already has.

## A grid row that navigates

```java
// View: grid.addItemClickListener(e -> UI.getCurrent().navigate(OrderView.class, e.getItem().getId()))
GridElement.get(page).findRow(0).get().click();
assertAt(OrderView.class);
assertPath("order/1001");
```
