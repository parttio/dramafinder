# DramaFinder API Reference

> **Auto-generated from source — do not edit by hand.** Regenerate with `jbang tools/generate-api-reference.java`.
> DramaFinder 2.4.1-SNAPSHOT — 64 element wrappers.

Complete public API of every DramaFinder element wrapper. Each element lists the shared mixin interfaces it implements; those interfaces' methods are documented once under **Shared mixins** at the end (not repeated per element) — except where an element overrides one to change its behaviour, in which case the element lists it again with the behaviour that applies there. Method one-liners come from Javadoc.

**Do not decompile the DramaFinder jar to discover its API — it is all here.** This same file ships *inside* the jar, so it is readable with no network:

```
unzip -p ~/.m2/repository/org/vaadin/addons/dramafinder/*/dramafinder-*.jar \
  META-INF/dramafinder/api-reference.md
```

## Test setup

A DramaFinder test extends `AbstractBasePlaywrightIT`, which opens a Playwright `Page`, navigates it to `getUrl() + getView()`, waits for Vaadin to go idle, and closes it again. The `page` field is what every element factory below takes.

A Spring Boot app extends `spring.SpringPlaywrightIT`, which starts it on a random port and builds `getUrl()`; without Spring Boot, extend `AbstractBasePlaywrightIT` and override `getUrl()`.

```java
public class MyViewIT extends SpringPlaywrightIT {

    @Override
    public String getView() {
        return "my-view"; // appended to getUrl() before each test
    }

    @Test
    public void filtersTheGrid() {
        TextFieldElement.getByLabel(page, "Name").setValue("ada");
        GridElement.get(page).assertRowCount(1);
    }
}
```

Notes:

- `SpringPlaywrightIT` needs `spring-boot-starter-test` (test scope), which a Spring Boot project already has; DramaFinder declares Spring `provided` and never adds it.
- The browser runs headless unless the `headless` system property or the `HEADLESS` environment variable says otherwise.
- `setup()` / `cleanup()` are `@BeforeAll` / `@AfterAll` and `setupTest()` / `cleanupTest()` are `@BeforeEach` / `@AfterEach`. Overriding one means calling `super` — the `page` field is null otherwise.
- Element actions (`click`, `setValue`, `selectItem`, ...) return only once the Vaadin server round-trip they trigger has finished; see `AutoWait` below to observe an in-flight state.
- To open another view, use `navigate(ProfileView.class)` and check it with `assertAt(ProfileView.class)` (see `RouteNavigation` below) rather than `page.navigate(...)` with a hand-built URL.
- Playwright's own browser binaries must already be installed.

### AbstractBasePlaywrightIT

Base class for Playwright integration tests of a Vaadin view.

*abstract* **Implements:** HasTestView, AgentReportProvider  

**Constants:** `String WAIT_FOR_VAADIN_SCRIPT = …`

**Inherited fields:** `Page page`

**Static methods:**

- `void cleanup()`
- `void setup()`
- `protected LaunchOptions launchOptions()` — Build the launch options of each test class's browser from the `headless`, `playwright.executable` and `playwright.channel` settings.
- `protected boolean isHeadless()` — Whether the browser runs headless: the `headless` system property, else the `HEADLESS` environment variable, else `true`.

**Methods:**

- `void setupTest()`
- `protected void prepareBrowserContext(BrowserContext context)` — Called before each test opens its view, with the fresh browser context of `page`: the place to add cookies or sign in.
- `void cleanupTest()`
- `protected Page getPage()`
- `protected void navigate(Class<?> view)` — Open `view` — its path resolved from `@Route` and the layouts' `@RoutePrefix` — under `getUrl()`, and wait for Vaadin to finish loading.
- `protected void navigate(Class<?> view, Object parameter)` — Open a parameterized view under `getUrl()` and wait for Vaadin to finish loading.
- `protected void assertAt(Class<?> view)` — Assert, retrying until the timeout, that the browser is on `view`, e.g. after a login redirect or a navigation guard.
- `protected void assertPath(String path)` — Assert, retrying until the timeout, that the browser's path under `getUrl()` is exactly `path`, whatever the query string.
- `protected void assertQueryParameter(String name, String value)` — Assert, retrying until the timeout, that the URL holds the query parameter `name` with `value`, or no such parameter when `value` is `null`.
- `protected String currentPath()` — Get the path the browser is on under `getUrl()`, without leading or trailing slash or query string; reads once, without waiting.
- `protected boolean isAt(Class<?> view)` — Whether the browser is on `view` right now, without waiting; the non-asserting form of `assertAt(Class)`.
- `protected Optional<String> queryParameter(String name)` — Get the decoded value of a query parameter of the current URL, without waiting.
- `Page agentPage()` — Returns the test's `page`, so a failing test is captured in the state it failed in.
- `protected Browser getBrowser()`
- `protected Playwright getPlaywright()`

### SpringPlaywrightIT

Base class for Playwright integration tests of a Spring Boot Vaadin app.

*abstract* **Extends:** AbstractBasePlaywrightIT  

**Methods:**

- `String getUrl()` — The URL of the running application, e.g. `http://localhost:54321/` or `http://localhost:54321/ctx/` with a servlet context path.
- `protected void prepareBrowserContext(BrowserContext context)` — Signs the browser context in as the test's Spring Security user (`@WithMockUser`, `@WithUserDetails`, …), if it has one and Spring Security is on the classpath.
- `protected void loginAs(String username, String... roles)` — Sign the test's `page` in as `username`, replacing its session, and reload it.
- `protected void loginAs(BrowserContext context, String username, String... roles)` — Sign `context` in as `username`, e.g. a context from `getBrowser().newContext(...)`, before a page of it opens a view; a page already open must reload to see the user.
- `protected Page newPageAs(String username, String... roles)` — Open the view in a new browser context — its own cookies and session — signed in as `username`, e.g. to drive a second user alongside the test's `page`.
- `void closeExtraContexts()` — Closes the browser contexts `newPageAs(String, String...)` opened.

### SpringTestLogin

Signs a browser in as a Spring Security user without going through the login view, for code that manages its own Playwright `BrowserContext` instead of extending `SpringPlaywrightIT` — a JUnit extension, or a framework on top of DramaFinder.

**Static methods:**

- `boolean signInTestUser(ApplicationContext applicationContext, BrowserContext browserContext, String baseUrl)` — Sign `browserContext` in as the user Spring Security Test set up for the running test (`@WithMockUser`, `@WithUserDetails` or any other `@WithSecurityContext` annotation).
- `void signIn(ApplicationContext applicationContext, BrowserContext browserContext, String baseUrl, String username, String... roles)` — Sign `browserContext` in as the user `@WithMockUser(username = ..., roles = ...)` creates: password `"password"`, each role given without and granted with the `ROLE_` prefix, and `USER` when no role is given.
- `void signIn(ApplicationContext applicationContext, BrowserContext browserContext, String baseUrl, Authentication authentication)` — Sign `browserContext` in as `authentication`, e.g. a token holding the application's own `UserDetails` or authorities that are not roles.
- `String signInUrl(ApplicationContext applicationContext, String baseUrl, Authentication authentication)` — A one-time URL that signs in, as `authentication`, the browser that requests it, for a browser DramaFinder does not drive (e.g. Selenium's `driver.get(url)`).
- `String signInUrl(ApplicationContext applicationContext, String baseUrl, String username, String... roles)` — A one-time URL that signs in the browser requesting it as the user `signIn(ApplicationContext, BrowserContext, String, String, String...)` creates; see `signInUrl(ApplicationContext, String, Authentication)`.

### TestLoginConfiguration

Adds the test-only sign-in endpoint behind `SpringTestLogin` to the test's Spring context when Spring Security is on the classpath; without it, the import adds nothing.

**Static methods:**

- `boolean isAvailable()` — Whether Spring Security's web support and the servlet API are on the classpath, so `SpringTestLogin` can sign a browser in.

### HasTestView

**Methods:**

- `String getUrl()`
- `String getView()`

### AutoWait

Waits for the Vaadin server round-trip that an element action triggers.

**Constants:** `String PROPERTY = "dramafinder.autoWait"`

**Static methods:**

- `boolean isEnabled()` — Whether element actions currently wait for the server round-trip: not switched off with `-Ddramafinder.autoWait=false`, and not inside `withoutWaiting(Runnable)` on this thread.
- `void withoutWaiting(Runnable actions)` — Run `actions` without waiting for the server round-trip after each element action, so the test can observe the state while a request is in flight.
- `<T> T withoutWaiting(Supplier<T> actions)` — Run `actions` without waiting for the server round-trip after each element action, and return their result.
- `void afterAction(Page page)` — Wait for the round-trip an element action just triggered, unless automatic waiting is off (see `isEnabled()`).
- `void waitForVaadinIdle(Page page)` — Block until Vaadin Flow has no client-server exchange in flight, regardless of `isEnabled()`.

### RouteNavigation

Navigates by Vaadin route class and asserts which view the browser is on.

**Static methods:**

- `String templateOf(Class<?> view)` — The route template of `view`, relative to the application root and without leading slash, e.g. `"admin/user/:userId/edit"`.
- `String pathOf(Class<?> view)` — The path that opens `view`, for a route without parameters.
- `String pathOf(Class<?> view, Object parameter)` — The path that opens a `HasUrlParameter` view with `parameter` appended as the last segment.
- `String pathOf(Class<?> view, RouteParameters parameters)` — The path that opens a template route, e.g. `"user/:userId/edit"` with `new RouteParameters("userId", "42")`.
- `void navigate(Page page, String baseUrl, Class<?> view)` — Open `view` and wait for Vaadin to finish loading it.
- `void navigate(Page page, String baseUrl, Class<?> view, Object parameter)` — Open a parameterized view and wait for Vaadin to finish loading it.
- `void open(Page page, String baseUrl, String path)` — Open `path` under the base URL and wait for Vaadin to finish loading.
- `void assertAt(Page page, String baseUrl, Class<?> view)` — Assert, retrying until the timeout, that the browser is on `view`: its path matches the view's route template or one of its `@RouteAlias` templates (each resolved with its own `layout` prefixes), any parameter value accepted, whatever the query string.
- `void assertPath(Page page, String baseUrl, String path)` — Assert, retrying until the timeout, that the browser's path is exactly `path`, whatever the query string.
- `void assertQueryParameter(Page page, String name, String value)` — Assert, retrying until the timeout, that the URL's query string holds `name` with `value` (compared decoded), or no `name` at all when `value` is `null`.
- `String currentPath(Page page, String baseUrl)` — Get the path the browser is on, relative to the application root, with no leading or trailing slash and without the query string, e.g. `"orders/42"`; `""` for the root.
- `String relativePath(String url, String baseUrl)` — Get the path of `url` relative to the application root, the way `currentPath(Page, String)` reads it from the browser: with no leading or trailing slash, without the query string and with percent escapes decoded, e.g. `"orders/42"`; `""` for the root.
- `boolean isAt(Page page, String baseUrl, Class<?> view)` — Whether the browser is on `view` right now: the non-asserting form of `assertAt(Page, String, Class)`, reading the URL the way `currentPath(Page, String)` does.
- `boolean isAt(String url, String baseUrl, Class<?> view)` — Whether `url` is a URL of `view`: the check `isAt(Page, String, Class)` makes, on a URL the caller already holds (see `relativePath(String, String)`).
- `Optional<String> queryParameter(Page page, String name)` — Get the value of a query parameter of the URL the browser is on, decoded; reads the URL the way `currentPath(Page, String)` does, once, without waiting.
- `Optional<String> queryParameter(String url, String name)` — Get the value of a query parameter of `url`, decoded, the way `queryParameter(Page, String)` reads it from the browser, on a URL the caller already holds (see `relativePath(String, String)`).

### VaadinClient

Reads the state of the Vaadin Flow client running in a page.

**Static methods:**

- `Optional<Integer> uiId(Page page)` — Get the id of the Vaadin `UI` the page shows, the value of `UI.getUIId()` on the server, e.g. to let a test-only endpoint find the matching `UI` (fetch it with `page.request()`, which shares the browser context's session cookie).

### ClientSideErrors

Collects the errors the browser reports while a test drives a page: messages logged with `console.error` and uncaught exceptions (Playwright's `pageerror`).

**Static methods:**

- `ClientSideErrors track(Page page)` — Start recording the client-side errors of `page`.

**Methods:**

- `List<String> getErrors()` — Get the errors recorded so far, oldest first: the text of each `console.error` message and the message of each uncaught exception.
- `void clear()` — Forget the errors recorded so far, e.g. after asserting an expected one; recording continues.
- `void assertNone()` — Assert that no client-side error has been recorded.
- `void stop()` — Stop recording.

### Accessibility

Checks a page against the accessibility rules of axe-core; needs `com.deque.html.axe-core:playwright` on the test classpath, which DramaFinder does not bring.

**Static methods:**

- `void setDefaults(Consumer<AxeBuilder> configure)` — Configure every scan from now on, in the whole JVM, for example `axe -> axe.disableRules(List.of("region"))`.
- `void assertNoViolations(Page page)` — Assert that axe finds no accessibility violation on the page, with all the rules axe runs by default, or as `setDefaults` configured.
- `void assertNoViolations(Page page, Consumer<AxeBuilder> configure)` — Assert that axe finds no accessibility violation, with a scan you configure on top of the defaults, for example `axe -> axe.include("#order-form").disableRules(List.of("region"))`.

## Element index

Wrapped web-component tag, its wrapper class, and the wrapper's actual static factory methods. **Factory methods are not uniform** — an element only has the factories listed here (e.g. most fields use `getByLabel`, containers use `get`). Do not assume a factory that isn't listed. "+ id, test id" marks a wrapper that also has `getById` and `getByTestId` (each with a `Page` and a `Locator` overload) — fallbacks for a component without a user-visible name. Every wrapper is also constructible via `new <Name>(Locator)`. The last column is the query that `find(page, <Name>.class)` returns (see **Typed queries**); a wrapper without one cannot be used with `find`.

| Web-component tag | Element wrapper | Static factory methods | `find` query |
|---|---|---|---|
| `<vaadin-accordion>` | [AccordionElement](#accordionelement) | `get(Locator)`, `get(Page)` + id, test id | `ComponentQuery` |
| `<vaadin-accordion-panel>` | [AccordionPanelElement](#accordionpanelelement) | `getAccordionPanelBySummary(Locator, String)`, `getOpenedAccordionPanel(Locator)` + id, test id | `ComponentQuery` |
| `<vaadin-app-layout>` | [AppLayoutElement](#applayoutelement) | `get(Locator)`, `get(Page)` + id, test id | `ComponentQuery` |
| `<vaadin-avatar>` | [AvatarElement](#avatarelement) | `get(Locator)`, `get(Page)`, `getByName(Locator, String)`, `getByName(Page, String)` + id, test id | `ComponentQuery` |
| `<vaadin-avatar-group>` | [AvatarGroupElement](#avatargroupelement) | `get(Locator)`, `get(Page)` + id, test id | `ComponentQuery` |
| `<vaadin-badge>` | [BadgeElement](#badgeelement) | `get(Locator)`, `get(Page)`, `getByText(Locator, String)`, `getByText(Page, String)` + id, test id | `TextQuery` |
| `<vaadin-big-decimal-field>` | [BigDecimalFieldElement](#bigdecimalfieldelement) | `getByLabel(Locator, String)`, `getByLabel(Page, String)`, `getByLabelContaining(Locator, String)`, `getByLabelContaining(Page, String)` + id, test id | `InputFieldQuery` |
| `<vaadin-breadcrumbs>` | [BreadcrumbsElement](#breadcrumbselement) | `get(Locator)`, `get(Page)`, `getByLabel(Page, String)`, `getByLabelContaining(Page, String)` + id, test id | `ComponentQuery` |
| `<vaadin-breadcrumbs-item>` | [BreadcrumbsItemElement](#breadcrumbsitemelement) | `getByText(Locator, String)`, `getByText(Page, String)` + id, test id | `TextQuery` |
| `<vaadin-button>` | [ButtonElement](#buttonelement) | `getByLabel(Page, String)`, `getByLabelContaining(Page, String)`, `getByText(Locator, Locator.GetByRoleOptions)`, `getByText(Locator, String)`, `getByText(Page, Page.GetByRoleOptions)`, `getByText(Page, String)`, `getByTextContaining(Locator, String)`, `getByTextContaining(Page, String)` + id, test id | `ButtonQuery` |
| `<vaadin-card>` | [CardElement](#cardelement) | `getByTitle(Locator, String)`, `getByTitle(Page, String)` + id, test id | `ComponentQuery` |
| `<vaadin-checkbox>` | [CheckboxElement](#checkboxelement) | `getByLabel(Locator, String)`, `getByLabel(Page, String)`, `getByLabelContaining(Locator, String)`, `getByLabelContaining(Page, String)` + id, test id | `FieldQuery` |
| `<vaadin-checkbox-group>` | [CheckboxGroupElement](#checkboxgroupelement) | `getByLabel(Locator, String)`, `getByLabel(Page, String)`, `getByLabelContaining(Locator, String)`, `getByLabelContaining(Page, String)` + id, test id | `FieldQuery` |
| `<vaadin-combo-box>` | [ComboBoxElement](#comboboxelement) | `getByLabel(Locator, String)`, `getByLabel(Page, String)`, `getByLabelContaining(Locator, String)`, `getByLabelContaining(Page, String)` + id, test id | `InputFieldQuery` |
| `<vaadin-confirm-dialog>` | [ConfirmDialogElement](#confirmdialogelement) | `get(Page)`, `getByHeaderText(Page, String)` + id, test id | `ComponentQuery` |
| `<vaadin-custom-field>` | [CustomFieldElement](#customfieldelement) | `getByLabel(Locator, String)`, `getByLabel(Page, String)`, `getByLabelContaining(Locator, String)`, `getByLabelContaining(Page, String)` + id, test id | `FieldQuery` |
| `<vaadin-date-picker>` | [DatePickerElement](#datepickerelement) | `getByLabel(Locator, String)`, `getByLabel(Page, String)`, `getByLabelContaining(Locator, String)`, `getByLabelContaining(Page, String)` + id, test id | `InputFieldQuery` |
| `<vaadin-date-time-picker>` | [DateTimePickerElement](#datetimepickerelement) | `getByLabel(Locator, String)`, `getByLabel(Page, String)`, `getByLabelContaining(Locator, String)`, `getByLabelContaining(Page, String)` + id, test id | `DateTimePickerQuery` |
| `<vaadin-details>` | [DetailsElement](#detailselement) | `getBySummaryText(Locator, String)`, `getBySummaryText(Page, String)` + id, test id | `ComponentQuery` |
| `<vaadin-dialog[opened]>` | [DialogElement](#dialogelement) | `getByHeaderText(Page, String)` + id, test id | `ComponentQuery` |
| `<vaadin-email-field>` | [EmailFieldElement](#emailfieldelement) | `getByLabel(Locator, String)`, `getByLabel(Page, String)`, `getByLabelContaining(Locator, String)`, `getByLabelContaining(Page, String)` + id, test id | `InputFieldQuery` |
| `<vaadin-form-layout>` | [FormLayoutElement](#formlayoutelement) | `get(Locator)`, `get(Page)` + id, test id | `ComponentQuery` |
| `<vaadin-grid>` | [GridElement](#gridelement) | `get(Locator)`, `get(Page)` + id, test id | `ComponentQuery` |
| `<vaadin-icon>` | [IconElement](#iconelement) | + id, test id | `ComponentQuery` |
| `<vaadin-integer-field>` | [IntegerFieldElement](#integerfieldelement) | `getByLabel(Locator, String)`, `getByLabel(Page, String)`, `getByLabelContaining(Locator, String)`, `getByLabelContaining(Page, String)` + id, test id | `InputFieldQuery` |
| `<vaadin-list-box>` | [ListBoxElement](#listboxelement) | `getByLabel(Page, String)`, `getByLabelContaining(Page, String)` + id, test id | `ComponentQuery` |
| `<vaadin-login-form>` | [LoginFormElement](#loginformelement) | `get(Locator)`, `get(Page)` + id, test id | `ComponentQuery` |
| `<vaadin-login-overlay>` | [LoginOverlayElement](#loginoverlayelement) | `get(Page)`, `getByTitle(Page, String)` + id, test id | `ComponentQuery` |
| `<vaadin-markdown>` | [MarkdownElement](#markdownelement) | `get(Locator)`, `get(Page)` + id, test id | `ComponentQuery` |
| `<vaadin-master-detail-layout>` | [MasterDetailLayoutElement](#masterdetaillayoutelement) | `get(Locator)`, `get(Page)` + id, test id | `ComponentQuery` |
| `<vaadin-menu-bar>` | [MenuBarElement](#menubarelement) | `getByLabel(Page, String)`, `getByLabelContaining(Page, String)` + id, test id | `ComponentQuery` |
| `<vaadin-menu-bar-list-box>` | [MenuElement](#menuelement) | `getByLabel(Page, String)`, `getByLabelContaining(Page, String)` | `ComponentQuery` |
| `<vaadin-message-input>` | [MessageInputElement](#messageinputelement) | `get(Locator)`, `get(Page)` + id, test id | `ComponentQuery` |
| `<vaadin-message-list>` | [MessageListElement](#messagelistelement) | `get(Locator)`, `get(Page)` + id, test id | `ComponentQuery` |
| `<vaadin-multi-select-combo-box>` | [MultiSelectComboBoxElement](#multiselectcomboboxelement) | `getByLabel(Locator, String)`, `getByLabel(Page, String)`, `getByLabelContaining(Locator, String)`, `getByLabelContaining(Page, String)` + id, test id | `InputFieldQuery` |
| `<vaadin-notification-card[slot]>` | [NotificationElement](#notificationelement) | `getByText(Page, String)` | `TextQuery` |
| `<vaadin-number-field>` | [NumberFieldElement](#numberfieldelement) | `getByLabel(Locator, String)`, `getByLabel(Page, String)`, `getByLabelContaining(Locator, String)`, `getByLabelContaining(Page, String)` + id, test id | `InputFieldQuery` |
| `<vaadin-password-field>` | [PasswordFieldElement](#passwordfieldelement) | `getByLabel(Locator, String)`, `getByLabel(Page, String)`, `getByLabelContaining(Locator, String)`, `getByLabelContaining(Page, String)` + id, test id | `InputFieldQuery` |
| `<vaadin-popover>` | [PopoverElement](#popoverelement) | `getByLabel(Page, String)`, `getByLabelContaining(Page, String)` + id, test id | `ComponentQuery` |
| `<vaadin-progress-bar>` | [ProgressBarElement](#progressbarelement) | + id, test id | `ComponentQuery` |
| `<vaadin-radio-button>` | [RadioButtonElement](#radiobuttonelement) | `getByLabel(Locator, String)`, `getByLabel(Page, String)`, `getByLabelContaining(Locator, String)`, `getByLabelContaining(Page, String)` + id, test id | `FieldQuery` |
| `<vaadin-radio-group>` | [RadioButtonGroupElement](#radiobuttongroupelement) | `getByLabel(Locator, String)`, `getByLabel(Page, String)`, `getByLabelContaining(Locator, String)`, `getByLabelContaining(Page, String)` + id, test id | `FieldQuery` |
| `<vaadin-scroller>` | [ScrollerElement](#scrollerelement) | `get(Locator)`, `get(Page)` + id, test id | `ComponentQuery` |
| `<vaadin-select>` | [SelectElement](#selectelement) | `getByLabel(Locator, String)`, `getByLabel(Page, String)`, `getByLabelContaining(Locator, String)`, `getByLabelContaining(Page, String)` + id, test id | `SelectQuery` |
| `<vaadin-side-nav>` | [SideNavigationElement](#sidenavigationelement) | `getByLabel(Locator, String)`, `getByLabel(Page, String)`, `getByLabelContaining(Locator, String)`, `getByLabelContaining(Page, String)` + id, test id | `FieldQuery` |
| `<vaadin-side-nav-item>` | [SideNavigationItemElement](#sidenavigationitemelement) | `getByLabel(Locator, String)`, `getByLabel(Page, String)`, `getByLabelContaining(Locator, String)`, `getByLabelContaining(Page, String)` + id, test id | `SideNavItemQuery` |
| `<vaadin-slider>` | [SliderElement](#sliderelement) | `getByLabel(Locator, String)`, `getByLabel(Page, String)`, `getByLabelContaining(Locator, String)`, `getByLabelContaining(Page, String)` + id, test id | `FieldQuery` |
| `<vaadin-split-layout>` | [SplitLayoutElement](#splitlayoutelement) | `get(Locator)`, `get(Page)` + id, test id | `ComponentQuery` |
| `<vaadin-switch>` | [SwitchElement](#switchelement) | `getByLabel(Locator, String)`, `getByLabel(Page, String)`, `getByLabelContaining(Locator, String)`, `getByLabelContaining(Page, String)` + id, test id | `FieldQuery` |
| `<vaadin-tab>` | [TabElement](#tabelement) | `getSelectedTab(Locator)`, `getTabByText(Locator, String)` + id, test id | `TextQuery` |
| `<vaadin-tabs>` | [TabsElement](#tabselement) | `get(Locator)`, `get(Page)` + id, test id | `ComponentQuery` |
| `<vaadin-tabsheet>` | [TabSheetElement](#tabsheetelement) | `get(Locator)`, `get(Page)` + id, test id | `ComponentQuery` |
| `<vaadin-text-area>` | [TextAreaElement](#textareaelement) | `getByLabel(Locator, String)`, `getByLabel(Page, String)`, `getByLabelContaining(Locator, String)`, `getByLabelContaining(Page, String)` + id, test id | `InputFieldQuery` |
| `<vaadin-text-field>` | [TextFieldElement](#textfieldelement) | `getByLabel(Locator, String)`, `getByLabel(Page, String)`, `getByLabelContaining(Locator, String)`, `getByLabelContaining(Page, String)` + id, test id | `InputFieldQuery` |
| `<vaadin-time-picker>` | [TimePickerElement](#timepickerelement) | `getByLabel(Locator, String)`, `getByLabel(Page, String)`, `getByLabelContaining(Locator, String)`, `getByLabelContaining(Page, String)` + id, test id | `InputFieldQuery` |
| `<vaadin-tooltip>` | [TooltipElement](#tooltipelement) | `get(Locator)`, `get(Page)`, `getByText(Page, String)` | `TooltipQuery` |
| `<vaadin-upload>` | [UploadElement](#uploadelement) | `getByButtonText(Page, String)` + id, test id | `ComponentQuery` |
| `<vaadin-virtual-list>` | [VirtualListElement](#virtuallistelement) | `get(Page)` + id, test id | `ComponentQuery` |
| — | [AbstractLoginElement](#abstractloginelement) | *constructor only* | — |
| — | [AbstractNumberFieldElement](#abstractnumberfieldelement) | *constructor only* | — |
| — | [ContextMenuElement](#contextmenuelement) | *constructor only* | — |
| — | [GenericElement](#genericelement) | *constructor only* | — |
| — | [MenuItemElement](#menuitemelement) | `getByLabel(Locator, String)` | `TextQuery` |
| — | [TreeGridElement](#treegridelement) | `get(Locator)`, `get(Page)` + id, test id | `ComponentQuery` |

## Typed queries

An alternative to the static factories with one grammar for every element: `ElementQueries.find(page, X.class)` (or `element.find(X.class)` to search inside a component) returns the query listed for `X` in the element index, filters narrow it, and a terminal returns the element. Only the filters that fit the component compile — `withLabel` on a field, `withText` on a button. Every query has `withId`, `withTestId`, `withAttribute`, `withClassName`, `withTheme` and `withAccessibleName` (read on the component or its own input, never a nested one); filters return new queries, and the result stays a lazy Playwright locator. Queries search the light DOM: elements inside a shadow root (a Vaadin component's internals) are left out unless `includingShadowDom()` follows `find`. A component without an element class is queried by tag, `find(page, "my-tag")`, which returns `GenericElement`s and offers the label, text and placeholder filters.

```java
import static org.vaadin.addons.dramafinder.element.query.ElementQueries.find;

TextFieldElement name = find(page, TextFieldElement.class).withLabel("Name").single();
DialogElement dialog = find(page, DialogElement.class).withAccessibleName("Delete account?").single();
dialog.find(ButtonElement.class).withText("Delete").single().click();
```

`withLabel` / `withText` / `withAccessibleName` / `withPlaceholder` match the **whole** value, case-sensitively; `withLabelContaining` / `withTextContaining` match a case-insensitive substring, as does `withPlaceholderContaining`. Text filters read the component's own text: slotted children (icons, tooltips) and shadow-rendered content are left out. `single()` fails with a strict-mode error when several components match; `first()`, `get(int)`, `all()`, `count()` and `exists()` do not.

### AccessibleNameFilters

Filter by accessible name, available on every query.

**Extends:** Refinable  

**Methods:**

- `Q withAccessibleName(String name)` — Keep components whose accessible name is exactly `name` (case-sensitive, whitespace-normalized).
- `Q withAccessibleNameContaining(String text)` — Keep components whose accessible name — as read by `withAccessibleName(String)` — contains `text`, matched case-insensitively as a substring.

### AccessibleNames

Reads a component's accessible name the way the withAccessibleName filters match it; behind `VaadinElement.getAccessibleName()`.

**Static methods:**

- `String labelled(Locator component)` — Read the accessible name of a component named by its label: the name given by `aria-labelledby`, `aria-label` or a native `<label>` on the host, or else on its own input (the `input`, `textarea` or `value` slotted directly into it) or, for a `vaadin-grid` or `vaadin-grid-pro`, on the internal table the grid forwards its `accessibleName` to.
- `String labelledOrOwnText(Locator component)` — Read the accessible name of a component named by its content, such as a button or a tab: the name given by `aria-labelledby` or `aria-label` on the host when either attribute is set, otherwise the component's own text — its light-DOM text without the children assigned to a named slot, so neither an icon nor a slotted tooltip is part of it.

### ButtonQuery

Query for `vaadin-button`: adds text filters, and reads the accessible name from the button's text when no `aria-label` or `aria-labelledby` is set.

**Extends:** ElementQuery  
**Implements:** TextFilters  

**Constructors:**

- `ButtonQuery(Class<T> type, Locator candidates)` — Create a query over the given candidates; called by find.

**Methods:**

- `ButtonQuery<T> withAccessibleName(String name)` — Keep buttons whose accessible name is exactly `name` (case-sensitive, whitespace-normalized): the `aria-label` or `aria-labelledby` text when set — so it finds icon-only buttons — otherwise the button's own text.
- `ButtonQuery<T> withAccessibleNameContaining(String text)` — Keep buttons whose accessible name — as read by `withAccessibleName(String)` — contains `text`, ignoring the case of ASCII letters.

### ComponentQuery

Query offering only the filters every component supports: id, test id, attributes, class name and accessible name.

**Extends:** ElementQuery  

**Constructors:**

- `ComponentQuery(Class<T> type, Locator candidates)` — Create a query over the given candidates; called by find.

### CssQuery

The CSS selector an `ElementQuery` runs, as returned by `ElementQuery.cssSelector()`: what the query finds, written so that a script running in the page can find the same elements without asking Playwright.

**Methods:**

- `String playwrightSelector()` — The selector as a Playwright locator takes it: the CSS behind `css:light=` when the query searches the light DOM only, the plain CSS otherwise.

### DateTimePickerQuery

Query for `vaadin-date-time-picker`: adds the label filters, and a placeholder filter that reads the date picker's placeholder.

**Extends:** ElementQuery  
**Implements:** LabelFilters, PlaceholderFilters  

**Constructors:**

- `DateTimePickerQuery(Class<T> type, Locator candidates)` — Create a query over the given candidates; called by find.

**Methods:**

- `DateTimePickerQuery<T> withPlaceholder(String placeholder)` — Keep pickers whose date placeholder is exactly `placeholder` (case-sensitive).
- `DateTimePickerQuery<T> withPlaceholderContaining(String text)` — Keep pickers whose date placeholder contains `text`, matched case-insensitively as a substring; read where `withPlaceholder(String)` reads it.

### ElementQueries

Entry point of the typed query builder: `find(page, TextFieldElement.class).withLabel("Name").single()`.

**Static methods:**

- `<T extends VaadinElement & Findable<Q>, Q extends ElementQuery<? super T, Q>> Q find(Page page, Class<T> type)` — Start a query for every `type` component on the page.
- `<T extends VaadinElement & Findable<Q>, Q extends ElementQuery<? super T, Q>> Q find(Locator scope, Class<T> type)` — Start a query for every `type` component inside `scope`.
- `TagQuery<GenericElement> find(Page page, String tag)` — Start a query for every component with the tag `tag` on the page, for components that have no element class: an add-on, a custom component, a layout or a plain HTML element.
- `TagQuery<GenericElement> find(Locator scope, String tag)` — Start a query for every component with the tag `tag` inside `scope`; see `find(Page, String)`.

### ElementQuery

Base class of the typed queries returned by find.

*abstract* **Implements:** Refinable, AccessibleNameFilters  

**Methods:**

- `Q includingShadowDom()` — Also consider components inside shadow roots.
- `Q withId(String id)` — Keep components whose `id` is `id`.
- `Q withTestId(String testId)` — Keep components whose test id is `testId`.
- `Q withAttribute(String name)` — Keep components that carry the attribute `name`, whatever its value.
- `Q withAttribute(String name, String value)` — Keep components whose attribute `name` is exactly `value`.
- `Q withClassName(String className)` — Keep components that have `className` among their CSS classes.
- `Q withTheme(String variant)` — Keep components that have the theme variant `variant`, i.e. whose space-separated `theme` attribute holds it as a whole word.
- `Optional<CssQuery> cssSelector()` — The CSS selector this query runs, for code that finds the same components in a script of its own (one `evaluate` over the whole page) instead of running the query.
- `T single()` — The element matched by this query, which must match exactly one component.
- `T first()` — The first matching element in DOM order, without checking for others.
- `T get(int index)` — The matching element at `index` in DOM order.
- `List<T> all()` — Every element matching right now, in DOM order.
- `boolean exists()` — Whether at least one component matches right now.
- `int count()` — The number of components matching right now, read without waiting.
- `Locator getLocator()` — The locator over every component matching this query, e.g. for `assertThat(query.getLocator()).hasCount(2)`.

### FieldQuery

Query for components with a visible label and no placeholder, such as `vaadin-checkbox`, `vaadin-radio-group` or `vaadin-side-nav`: adds the label filters.

**Extends:** ElementQuery  
**Implements:** LabelFilters  

**Constructors:**

- `FieldQuery(Class<T> type, Locator candidates)` — Create a query over the given candidates; called by find.

### Findable

Marker that ties an element class to the query type returned by find.

*Marker interface — composes the mixins listed above; no own methods.*

### InputFieldQuery

Query for input fields, such as `vaadin-text-field` or `vaadin-combo-box`: adds label and placeholder filters.

**Extends:** ElementQuery  
**Implements:** LabelFilters, PlaceholderFilters  

**Constructors:**

- `InputFieldQuery(Class<T> type, Locator candidates)` — Create a query over the given candidates; called by find.

### LabelFilters

Filters for components that render a visible label in their `slot="label"` child, such as `vaadin-text-field` or `vaadin-checkbox`.

**Extends:** Refinable  

**Methods:**

- `Q withLabel(String label)` — Keep components whose visible label is exactly `label`.
- `Q withLabelContaining(String text)` — Keep components whose visible label contains `text`, matched case-insensitively as a substring; like `withLabel(String)`, a component without a label of its own is read by its form item's label.

### PlaceholderFilters

Filter for components with a `placeholder` attribute on their host, such as `vaadin-text-field` or `vaadin-combo-box`.

**Extends:** Refinable  

**Methods:**

- `Q withPlaceholder(String placeholder)` — Keep components whose `placeholder` is exactly `placeholder` (case-sensitive).
- `Q withPlaceholderContaining(String text)` — Keep components whose `placeholder` contains `text`, matched case-insensitively as a substring.

### Refinable

Base contract of the query filter mixins: a query that can be narrowed by transforming its candidate locator.

**Methods:**

- `Q refine(UnaryOperator<Locator> refinement)` — Return a query whose candidates are narrowed by `refinement`.
- `Q refine(String description, UnaryOperator<Locator> refinement)` — Like `refine(UnaryOperator)`, and also add `description` to the query's readable description, e.g. `with text "Save"`.

### SelectQuery

Query for `vaadin-select`: adds the label filters, and a placeholder filter that reads the placeholder where the select renders it.

**Extends:** ElementQuery  
**Implements:** LabelFilters, PlaceholderFilters  

**Constructors:**

- `SelectQuery(Class<T> type, Locator candidates)` — Create a query over the given candidates; called by find.

**Methods:**

- `SelectQuery<T> withPlaceholder(String placeholder)` — Keep selects showing exactly `placeholder` (case-sensitive, whitespace-normalized).
- `SelectQuery<T> withPlaceholderContaining(String text)` — Keep selects showing a placeholder that contains `text`, matched case-insensitively as a substring; like `withPlaceholder(String)`, only while nothing is selected.

### SideNavItemQuery

Query for `vaadin-side-nav-item`: the label filters read the item's own text, without its prefix, suffix or nested child items.

**Extends:** ElementQuery  
**Implements:** LabelFilters  

**Constructors:**

- `SideNavItemQuery(Class<T> type, Locator candidates)` — Create a query over the given candidates; called by find.

**Methods:**

- `SideNavItemQuery<T> withLabel(String label)` — Keep items whose own label text is exactly `label` (case-sensitive, whitespace-normalized); a parent item does not match its children's labels.
- `SideNavItemQuery<T> withLabelContaining(String text)` — Keep items whose own label text contains `text`, ignoring the case of ASCII letters.

### TagQuery

Query for components found by tag rather than by element class, returned by `ElementQueries.find(com.microsoft.playwright.Page, String)`: a component with no element class of its own may have a label, text or a placeholder, so all of those filters are offered, next to the ones every query has.

**Extends:** ElementQuery  
**Implements:** LabelFilters, TextFilters, PlaceholderFilters  

**Constructors:**

- `TagQuery(Class<T> type, Locator candidates)` — Create a query over the given candidates; called by find.

### TextFilters

Filters for components identified by the text they show, such as `vaadin-button` or `vaadin-tab`.

**Extends:** Refinable  

**Methods:**

- `Q withText(String text)` — Keep components whose own text is exactly `text`.
- `Q withTextContaining(String text)` — Keep components whose own text contains `text`, ignoring the case of ASCII letters.

### TextQuery

Query for components identified by the text they show, such as `vaadin-badge` or `vaadin-tab`: adds text filters, and reads the accessible name from the text when no `aria-label` or `aria-labelledby` is set.

**Extends:** ElementQuery  
**Implements:** TextFilters  

**Constructors:**

- `TextQuery(Class<T> type, Locator candidates)` — Create a query over the given candidates; called by find.

**Methods:**

- `TextQuery<T> withAccessibleName(String name)` — Keep components whose accessible name is exactly `name` (case-sensitive, whitespace-normalized): the `aria-label` or `aria-labelledby` text when set, otherwise the component's own text.
- `TextQuery<T> withAccessibleNameContaining(String text)` — Keep components whose accessible name — as read by `withAccessibleName(String)` — contains `text`, ignoring the case of ASCII letters.

### TooltipQuery

Query for `vaadin-tooltip`: the text filters read the tooltip text, which lives in the `role="tooltip"` overlay child rather than in the host; it is also the tooltip's accessible name.

**Extends:** ElementQuery  
**Implements:** TextFilters  

**Constructors:**

- `TooltipQuery(Class<T> type, Locator candidates)` — Create a query over the given candidates; called by find.

**Methods:**

- `TooltipQuery<T> withText(String text)` — Keep tooltips whose text is exactly `text` (case-sensitive, whitespace-normalized), whether or not the tooltip is showing.
- `TooltipQuery<T> withTextContaining(String text)` — Keep tooltips whose text contains `text`, ignoring the case of ASCII letters.
- `TooltipQuery<T> withAccessibleName(String name)` — Keep tooltips whose accessible name — their text — is exactly `name`; same as `withText(String)`.

## Elements

[AbstractLoginElement](#abstractloginelement) · [AbstractNumberFieldElement](#abstractnumberfieldelement) · [AccordionElement](#accordionelement) · [AccordionPanelElement](#accordionpanelelement) · [AppLayoutElement](#applayoutelement) · [AvatarElement](#avatarelement) · [AvatarGroupElement](#avatargroupelement) · [BadgeElement](#badgeelement) · [BigDecimalFieldElement](#bigdecimalfieldelement) · [BreadcrumbsElement](#breadcrumbselement) · [BreadcrumbsItemElement](#breadcrumbsitemelement) · [ButtonElement](#buttonelement) · [CardElement](#cardelement) · [CheckboxElement](#checkboxelement) · [CheckboxGroupElement](#checkboxgroupelement) · [ComboBoxElement](#comboboxelement) · [ConfirmDialogElement](#confirmdialogelement) · [ContextMenuElement](#contextmenuelement) · [CustomFieldElement](#customfieldelement) · [DatePickerElement](#datepickerelement) · [DateTimePickerElement](#datetimepickerelement) · [DetailsElement](#detailselement) · [DialogElement](#dialogelement) · [EmailFieldElement](#emailfieldelement) · [FormLayoutElement](#formlayoutelement) · [GenericElement](#genericelement) · [GridElement](#gridelement) · [IconElement](#iconelement) · [IntegerFieldElement](#integerfieldelement) · [ListBoxElement](#listboxelement) · [LoginFormElement](#loginformelement) · [LoginOverlayElement](#loginoverlayelement) · [MarkdownElement](#markdownelement) · [MasterDetailLayoutElement](#masterdetaillayoutelement) · [MenuBarElement](#menubarelement) · [MenuElement](#menuelement) · [MenuItemElement](#menuitemelement) · [MessageInputElement](#messageinputelement) · [MessageListElement](#messagelistelement) · [MultiSelectComboBoxElement](#multiselectcomboboxelement) · [NotificationElement](#notificationelement) · [NumberFieldElement](#numberfieldelement) · [PasswordFieldElement](#passwordfieldelement) · [PopoverElement](#popoverelement) · [ProgressBarElement](#progressbarelement) · [RadioButtonElement](#radiobuttonelement) · [RadioButtonGroupElement](#radiobuttongroupelement) · [ScrollerElement](#scrollerelement) · [SelectElement](#selectelement) · [SideNavigationElement](#sidenavigationelement) · [SideNavigationItemElement](#sidenavigationitemelement) · [SliderElement](#sliderelement) · [SplitLayoutElement](#splitlayoutelement) · [SwitchElement](#switchelement) · [TabElement](#tabelement) · [TabSheetElement](#tabsheetelement) · [TabsElement](#tabselement) · [TextAreaElement](#textareaelement) · [TextFieldElement](#textfieldelement) · [TimePickerElement](#timepickerelement) · [TooltipElement](#tooltipelement) · [TreeGridElement](#treegridelement) · [UploadElement](#uploadelement) · [VirtualListElement](#virtuallistelement)

### AbstractLoginElement

Base abstraction shared by `<vaadin-login-form>` and `<vaadin-login-overlay>`.

*abstract* **Extends:** VaadinElement  
**Implements:** HasEnabledElement, HasStyleElement, HasThemeElement  

**Constants:** `String USERNAME_FIELD_ID = "vaadinLoginUsername"`, `String PASSWORD_FIELD_ID = "vaadinLoginPassword"`, `String FORM_WRAPPER_TAG_NAME = "vaadin-login-form-wrapper"`

**Constructors:**

- `AbstractLoginElement(Locator locator)` — Creates a new `AbstractLoginElement`.

**Methods:**

- `TextFieldElement getUsernameField()` — Get the username field of the login form.
- `PasswordFieldElement getPasswordField()` — Get the password field of the login form.
- `ButtonElement getSubmitButton()` — Get the submit button of the login form.
- `ButtonElement getForgotPasswordButton()` — Get the forgot password button of the login form.
- `void login(String username, String password)` — Fill in the credentials and submit the form.
- `Locator getTitleLocator()` — Locator for the login form title.
- `void assertTitle(String title)` — Assert that the login form title matches the expected text.
- `Locator getErrorLocator()` — Locator for the error message container.
- `Locator getErrorTitleLocator()` — Locator for the error message title.
- `Locator getErrorMessageLocator()` — Locator for the error message description.
- `boolean isErrorVisible()` — Whether the error message is currently shown.
- `void assertErrorVisible()` — Assert that the error message is shown.
- `void assertNoError()` — Assert that no error message is shown.
- `void assertErrorTitle(String title)` — Assert that the error message title matches the expected text.
- `void assertErrorMessage(String message)` — Assert that the error message description matches the expected text.
- `Locator getFooterLocator()` — Locator for the footer, holding the additional information text.
- `void assertAdditionalInformation(String additionalInformation)` — Assert that the footer contains the expected additional information.
- `boolean isDisabled()` — Whether the login form is disabled.
- `Locator getEnabledLocator()` — The `disabled` property is not reflected to an attribute on the host, so the enabled state is asserted on the submit button, which mirrors it.

### AbstractNumberFieldElement

Base abstraction for Vaadin number-like fields.

*abstract* **Extends:** VaadinElement  
**Implements:** HasValidationPropertiesElement, HasInputFieldElement, HasPrefixElement, HasSuffixElement, HasClearButtonElement, HasPlaceholderElement, HasAllowedCharPatternElement, HasThemeElement, FocusableElement, HasAriaLabelElement, HasAccessibleDescriptionElement, HasEnabledElement, HasTooltipElement  

**Constructors:**

- `AbstractNumberFieldElement(Locator locator)` — Creates a new `AbstractNumberFieldElement`.

**Methods:**

- `boolean getHasControls()` — Whether the step controls (increase/decrease buttons) are visible.
- `void assertHasControls(boolean hasControls)` — Assert the visibility of step controls.
- `void clickIncreaseButton()` — Click the increase button.
- `void clickDecreaseButton()` — Click the decrease button.

### AccordionElement  `<vaadin-accordion>`

PlaywrightElement for `<vaadin-accordion>`.

**Extends:** VaadinElement  
**Implements:** HasStyleElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-accordion"`

**Constructors:**

- `AccordionElement(Locator locator)` — Create a new `AccordionElement`.

**Static factory methods:**

- `AccordionElement get(Page page)` — Get the first `<vaadin-accordion>` on the page.
- `AccordionElement get(Locator locator)` — Get the first `<vaadin-accordion>` within a locator scope.
- `AccordionElement getById(Page page, String id)` — Get an `AccordionElement` by its `id`, searching the entire page.
- `AccordionElement getById(Locator locator, String id)` — Get an `AccordionElement` by its `id`, scoped to the given locator.
- `AccordionElement getByTestId(Page page, String testId)` — Get an `AccordionElement` by its test id, searching the entire page.
- `AccordionElement getByTestId(Locator locator, String testId)` — Get an `AccordionElement` by its test id, scoped to the given locator.

**Methods:**

- `void assertPanelCount(int count)` — Assert the number of panels present in the accordion.
- `AccordionPanelElement getPanel(String summary)` — Get a panel by its summary text.
- `void openPanel(String summary)` — Open a panel by its summary text.
- `void closePanel(String summary)` — Close a panel by its summary text.
- `boolean isPanelOpened(String summary)` — Whether the panel with the given summary is open.
- `void assertPanelOpened(String summary)` — Assert that the panel with the given summary is open.
- `void assertPanelClosed(String summary)` — Assert that the panel with the given summary is closed.
- `AccordionPanelElement getOpenedPanel()` — Get the currently opened panel.
- `Integer getHeadingLevel()` — Get the heading level set on the accordion (Vaadin 25.3+), which its panels expose to assistive technology as `aria-level`.
- `void assertHeadingLevel(Integer level)` — Assert the heading level set on the accordion, retrying until the timeout.

### AccordionPanelElement  `<vaadin-accordion-panel>`

PlaywrightElement for `<vaadin-accordion-panel>`.

**Extends:** VaadinElement  
**Implements:** HasDisabledAttributeElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-accordion-panel"`, `String FIELD_HEADING_TAG_NAME = "vaadin-accordion-heading"`

**Constructors:**

- `AccordionPanelElement(Locator locator)` — Create a new `AccordionPanelElement`.

**Static factory methods:**

- `AccordionPanelElement getAccordionPanelBySummary(Locator locator, String summary)` — Get an accordion panel by its full summary text within a scope.
- `AccordionPanelElement getOpenedAccordionPanel(Locator locator)` — Get the currently opened accordion panel within a scope.
- `AccordionPanelElement getById(Page page, String id)` — Get an `AccordionPanelElement` by its `id`, searching the entire page.
- `AccordionPanelElement getById(Locator locator, String id)` — Get an `AccordionPanelElement` by its `id`, scoped to the given locator.
- `AccordionPanelElement getByTestId(Page page, String testId)` — Get an `AccordionPanelElement` by its test id, searching the entire page.
- `AccordionPanelElement getByTestId(Locator locator, String testId)` — Get an `AccordionPanelElement` by its test id, scoped to the given locator.

**Methods:**

- `void assertOpened()` — Assert that the panel is opened.
- `void assertClosed()` — Assert that the panel is closed.
- `boolean isOpen()` — Whether the panel is open.
- `void setOpen(boolean open)` — Set the open state by clicking the summary when needed.
- `Locator getSummaryLocator()` — Locator pointing to the summary heading.
- `String getSummaryText()` — Text content of the summary heading.
- `Locator getContentLocator()` — Locator pointing to the first non-slotted content element.
- `void assertContentVisible()` — Assert that the content area is visible.
- `void assertContentNotVisible()` — Assert that the content area is not visible.
- `Integer getHeadingLevel()` — Get the heading level the summary exposes to assistive technology.
- `void assertHeadingLevel(Integer level)` — Assert that the summary is a heading of the given level for assistive technology: `role="heading"` with that `aria-level`.

### AppLayoutElement  `<vaadin-app-layout>`

PlaywrightElement for `<vaadin-app-layout>`.

**Extends:** VaadinElement  
**Implements:** HasStyleElement, HasThemeElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-app-layout"`, `String DRAWER_TOGGLE_TAG_NAME = "vaadin-drawer-toggle"`, `String PRIMARY_SECTION_NAVBAR = "navbar"`, `String PRIMARY_SECTION_DRAWER = "drawer"`

**Constructors:**

- `AppLayoutElement(Locator locator)` — Create a new `AppLayoutElement`.

**Static factory methods:**

- `AppLayoutElement get(Page page)` — Get the first `AppLayoutElement` on the page.
- `AppLayoutElement get(Locator parent)` — Get the first `AppLayoutElement` within a parent locator.
- `AppLayoutElement getById(Page page, String id)` — Get an `AppLayoutElement` by its `id`, searching the entire page.
- `AppLayoutElement getById(Locator locator, String id)` — Get an `AppLayoutElement` by its `id`, scoped to the given locator.
- `AppLayoutElement getByTestId(Page page, String testId)` — Get an `AppLayoutElement` by its test id, searching the entire page.
- `AppLayoutElement getByTestId(Locator locator, String testId)` — Get an `AppLayoutElement` by its test id, scoped to the given locator.

**Methods:**

- `Locator getNavbarLocator()` — Locator for the content slotted into the top navbar.
- `Locator getBottomNavbarLocator()` — Locator for the content slotted into the bottom navbar.
- `Locator getDrawerLocator()` — Locator for the content slotted into the drawer.
- `Locator getContentLocator()` — Locator for the content area, that is, the children without a slot.
- `Locator getBackdropLocator()` — Locator for the backdrop shown behind an opened drawer in overlay mode.
- `ButtonElement getDrawerToggle()` — Get the drawer toggle button of this layout.
- `void toggleDrawer()` — Click the drawer toggle, flipping the drawer state.
- `boolean isDrawerOpened()` — Whether the drawer is opened.
- `void openDrawer()` — Open the drawer by clicking the drawer toggle, unless it is already opened.
- `void closeDrawer()` — Close the drawer, unless it is already closed.
- `void setDrawerOpened(boolean opened)` — Set the drawer state, opening or closing it as needed.
- `void clickBackdrop()` — Click the backdrop, which closes the drawer in overlay mode.
- `void closeDrawerWithEscape()` — Press `Escape`, which closes the drawer in overlay mode.
- `void assertDrawerOpened()` — Assert that the drawer is opened.
- `void assertDrawerClosed()` — Assert that the drawer is closed.
- `boolean isOverlayMode()` — Whether the drawer is displayed as an overlay on top of the content, which the component enables on small viewports.
- `void assertOverlayMode()` — Assert that the layout is in overlay mode.
- `void assertNotOverlayMode()` — Assert that the layout is not in overlay mode.
- `String getPrimarySection()` — Get the primary section, that is, the area that comes first visually.
- `void assertPrimarySection(String primarySection)` — Assert the primary section of the layout.
- `void assertHasDrawer()` — Assert that the layout has content slotted into the drawer.
- `void assertHasNavbar()` — Assert that the layout has content slotted into the navbar.

### AvatarElement  `<vaadin-avatar>`

PlaywrightElement for `<vaadin-avatar>`.

**Extends:** VaadinElement  
**Implements:** FocusableElement, HasStyleElement, HasThemeElement, HasTooltipElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-avatar"`

**Constructors:**

- `AvatarElement(Locator locator)` — Create a new `AvatarElement`.

**Static factory methods:**

- `AvatarElement get(Page page)` — Get the first `AvatarElement` on the page.
- `AvatarElement get(Locator locator)` — Get the first `AvatarElement` within a scope.
- `AvatarElement getByName(Page page, String name)` — Get an `AvatarElement` by its name attribute.
- `AvatarElement getByName(Locator locator, String name)` — Get an `AvatarElement` by its name attribute within a scope.
- `AvatarElement getById(Page page, String id)` — Get an `AvatarElement` by its `id`, searching the entire page.
- `AvatarElement getById(Locator locator, String id)` — Get an `AvatarElement` by its `id`, scoped to the given locator.
- `AvatarElement getByTestId(Page page, String testId)` — Get an `AvatarElement` by its test id, searching the entire page.
- `AvatarElement getByTestId(Locator locator, String testId)` — Get an `AvatarElement` by its test id, scoped to the given locator.

**Methods:**

- `String getName()` — Get the avatar's name.
- `void setName(String name)` — Set the avatar's name.
- `String getAbbreviation()` — Get the displayed abbreviation.
- `void setAbbreviation(String abbr)` — Set the abbreviation.
- `String getImage()` — Get the image URL.
- `void setImage(String img)` — Set the image URL.
- `Integer getColorIndex()` — Get the background color index.
- `void setColorIndex(int colorIndex)` — Set the background color index.
- `void assertName(String name)` — Assert the avatar's name property value.
- `void assertAbbreviation(String abbr)` — Assert the avatar's abbreviation.
- `void assertHasImage()` — Assert that the avatar has an image set.
- `void assertHasNoImage()` — Assert that the avatar has no image set.

### AvatarGroupElement  `<vaadin-avatar-group>`

PlaywrightElement for `<vaadin-avatar-group>`.

**Extends:** VaadinElement  
**Implements:** HasStyleElement, HasThemeElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-avatar-group"`, `String FIELD_MENU_TAG_NAME = "vaadin-avatar-group-menu"`, `String FIELD_MENU_ITEM_TAG_NAME = "vaadin-avatar-group-menu-item"`

**Constructors:**

- `AvatarGroupElement(Locator locator)` — Create a new `AvatarGroupElement`.

**Static factory methods:**

- `AvatarGroupElement get(Page page)` — Get the first `AvatarGroupElement` on the page.
- `AvatarGroupElement get(Locator locator)` — Get the first `AvatarGroupElement` within a scope.
- `AvatarGroupElement getById(Page page, String id)` — Get an `AvatarGroupElement` by its `id`, searching the entire page.
- `AvatarGroupElement getById(Locator locator, String id)` — Get an `AvatarGroupElement` by its `id`, scoped to the given locator.
- `AvatarGroupElement getByTestId(Page page, String testId)` — Get an `AvatarGroupElement` by its test id, searching the entire page.
- `AvatarGroupElement getByTestId(Locator locator, String testId)` — Get an `AvatarGroupElement` by its test id, scoped to the given locator.

**Methods:**

- `Locator getAvatarsLocator()` — Locator matching every visible avatar, in rendering order.
- `List<AvatarElement> getAvatars()` — Get the visible avatars, in rendering order.
- `AvatarElement getAvatar(int index)` — Get the avatar at the given position among the visible avatars.
- `int getVisibleCount()` — Get the number of visible avatars, excluding the overflow avatar.
- `List<String> getNames()` — Get the names of the visible avatars, in rendering order.
- `Integer getMaxItemsVisible()` — Get the maximum number of avatars the group displays before overflowing.
- `void setMaxItemsVisible(int maxItemsVisible)` — Set the maximum number of avatars to display before overflowing.
- `AvatarElement getOverflowAvatar()` — Get the overflow avatar, the one summarising the hidden items as `+N`.
- `boolean hasOverflow()` — Whether some avatars are hidden behind the overflow avatar.
- `void openOverflow()` — Open the overflow overlay by clicking the overflow avatar, and wait until it is open.
- `void closeOverflow()` — Close the overflow overlay with the `Escape` key, and wait until it is closed.
- `boolean isOverflowOpen()` — Whether the overflow overlay is currently open.
- `Locator getOverflowMenuLocator()` — Locator for the overflow overlay menu, which holds one menu item per hidden avatar.
- `Locator getOverflowAvatarsLocator()` — Locator matching every avatar inside the overflow overlay, in rendering order.
- `List<AvatarElement> getOverflowAvatars()` — Get the avatars hidden behind the overflow avatar, in rendering order.
- `List<String> getOverflowNames()` — Get the names of the avatars hidden behind the overflow avatar, in rendering order.
- `void assertNames(String... names)` — Assert the names of the visible avatars, in order.
- `void assertOverflowNames(String... names)` — Assert the names of the avatars hidden behind the overflow avatar, in order.
- `void assertVisibleCount(int count)` — Assert the number of visible avatars, excluding the overflow avatar.
- `void assertHasOverflow()` — Assert that some avatars are hidden behind the overflow avatar.
- `void assertHasNoOverflow()` — Assert that no avatar is hidden behind the overflow avatar.
- `void assertOverflowOpen()` — Assert that the overflow overlay is open.
- `void assertOverflowClosed()` — Assert that the overflow overlay is closed.

### BadgeElement  `<vaadin-badge>`

PlaywrightElement for `<vaadin-badge>`.

**Extends:** VaadinElement  
**Implements:** HasThemeElement, HasStyleElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-badge"`

**Constructors:**

- `BadgeElement(Locator locator)` — Create a new `BadgeElement`.

**Static factory methods:**

- `BadgeElement get(Page page)` — Get the first `BadgeElement` on the page.
- `BadgeElement get(Locator locator)` — Get the first `BadgeElement` within a scope.
- `BadgeElement getByText(Page page, String text)` — Get a `BadgeElement` by its text content.
- `BadgeElement getByText(Locator locator, String text)` — Get a `BadgeElement` by its text content within a scope.
- `BadgeElement getById(Page page, String id)` — Get a `BadgeElement` by its `id`, searching the entire page.
- `BadgeElement getById(Locator locator, String id)` — Get a `BadgeElement` by its `id`, scoped to the given locator.
- `BadgeElement getByTestId(Page page, String testId)` — Get a `BadgeElement` by its test id, searching the entire page.
- `BadgeElement getByTestId(Locator locator, String testId)` — Get a `BadgeElement` by its test id, scoped to the given locator.

**Methods:**

- `Locator getIconLocator()` — Locator for the content of the `icon` slot.
- `String getText()` — Get the badge's own text content.
- `Integer getNumber()` — Get the number displayed by the badge.
- `void assertText(String text)` — Assert the badge's text content.
- `void assertNumber(Integer number)` — Assert the badge's number.
- `void assertHasIcon()` — Assert that the badge has content in its `icon` slot.
- `void assertHasNoIcon()` — Assert that the badge has no content in its `icon` slot.
- `String getAccessibleName()` — Get the badge's accessible name: its `aria-label` or `aria-labelledby` text when either attribute is set, otherwise its own text, without slotted children such as an icon or a tooltip — what `withAccessibleName` matches.

### BigDecimalFieldElement  `<vaadin-big-decimal-field>`

PlaywrightElement for `<vaadin-big-decimal-field>`.

**Extends:** VaadinElement  
**Implements:** HasValidationPropertiesElement, HasInputFieldElement, HasPrefixElement, HasSuffixElement, HasClearButtonElement, HasPlaceholderElement, HasAllowedCharPatternElement, HasThemeElement, FocusableElement, HasAriaLabelElement, HasAccessibleDescriptionElement, HasEnabledElement, HasTooltipElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-big-decimal-field"`

**Constructors:**

- `BigDecimalFieldElement(Locator locator)` — Create a new `BigDecimalFieldElement`.

**Static factory methods:**

- `BigDecimalFieldElement getByLabel(Page page, String label)` — Get the `BigDecimalFieldElement` whose visible label is exactly `label`, searching the entire page.
- `BigDecimalFieldElement getByLabelContaining(Page page, String text)` — Get the `BigDecimalFieldElement` whose visible label contains `text`, searching the entire page.
- `BigDecimalFieldElement getByLabel(Locator locator, String label)` — Get the `BigDecimalFieldElement` whose visible label is exactly `label`, scoped to the given locator.
- `BigDecimalFieldElement getByLabelContaining(Locator locator, String text)` — Get the `BigDecimalFieldElement` whose visible label contains `text`, scoped to the given locator.
- `BigDecimalFieldElement getById(Page page, String id)` — Get a `BigDecimalFieldElement` by its `id`, searching the entire page.
- `BigDecimalFieldElement getById(Locator locator, String id)` — Get a `BigDecimalFieldElement` by its `id`, scoped to the given locator.
- `BigDecimalFieldElement getByTestId(Page page, String testId)` — Get a `BigDecimalFieldElement` by its test id, searching the entire page.
- `BigDecimalFieldElement getByTestId(Locator locator, String testId)` — Get a `BigDecimalFieldElement` by its test id, scoped to the given locator.

### BreadcrumbsElement  `<vaadin-breadcrumbs>`

PlaywrightElement for `<vaadin-breadcrumbs>`.

**Extends:** VaadinElement  
**Implements:** HasAriaLabelElement, HasStyleElement, HasThemeElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-breadcrumbs"`

**Constructors:**

- `BreadcrumbsElement(Locator locator)` — Create a new `BreadcrumbsElement`.

**Static factory methods:**

- `BreadcrumbsElement get(Page page)` — Get the first `<vaadin-breadcrumbs>` on the page.
- `BreadcrumbsElement get(Locator locator)` — Get the first `<vaadin-breadcrumbs>` within a locator scope.
- `BreadcrumbsElement getByLabel(Page page, String label)` *(deprecated)* — Get the `BreadcrumbsElement` by its accessible name (ARIA role `navigation`), searching the entire page.
- `BreadcrumbsElement getByLabelContaining(Page page, String text)` *(deprecated)* — Get the `BreadcrumbsElement` whose accessible name (ARIA role `navigation`) contains `text`, searching the entire page.
- `BreadcrumbsElement getById(Page page, String id)` — Get a `BreadcrumbsElement` by its `id`, searching the entire page.
- `BreadcrumbsElement getById(Locator locator, String id)` — Get a `BreadcrumbsElement` by its `id`, scoped to the given locator.
- `BreadcrumbsElement getByTestId(Page page, String testId)` — Get a `BreadcrumbsElement` by its test id, searching the entire page.
- `BreadcrumbsElement getByTestId(Locator locator, String testId)` — Get a `BreadcrumbsElement` by its test id, scoped to the given locator.

**Methods:**

- `Locator getItemsLocator()` — Locator for every `<vaadin-breadcrumbs-item>` of the trail, including the items collapsed into the overflow overlay.
- `List<BreadcrumbsItemElement> getItems()` — Get every item of the trail, in trail order, including the items collapsed into the overflow overlay.
- `BreadcrumbsItemElement getItem(int index)` — Get the item at the given position in the trail.
- `BreadcrumbsItemElement getItem(String text)` — Get the item showing the given text.
- `BreadcrumbsItemElement getCurrentItem()` — Get the item marked as the current page, that is, the last item of the trail when it has no path.
- `void assertItemCount(int count)` — Assert that the trail holds exactly the expected number of items.
- `void assertItemTexts(String... texts)` — Assert that the trail shows exactly the given texts, in trail order.
- `Locator getOverflowButtonLocator()` — Locator for the button that reveals the collapsed items.
- `boolean hasOverflow()` — Whether one or more items are collapsed into the overflow overlay.
- `void assertHasOverflow()` — Assert that items are collapsed into the overflow overlay.
- `void assertHasNoOverflow()` — Assert that the whole trail fits and nothing is collapsed.
- `Locator getOverflowItemsLocator()` — Locator for the items collapsed into the overflow overlay.
- `List<BreadcrumbsItemElement> getOverflowItems()` — Get the items collapsed into the overflow overlay, in trail order.
- `boolean isOverflowOpen()` — Whether the overflow overlay is open.
- `void openOverflow()` — Open the overflow overlay, revealing the collapsed items.
- `void closeOverflow()` — Close the overflow overlay by pressing `Escape`.
- `void assertOverflowOpen()` — Assert that the overflow overlay is open.
- `void assertOverflowClosed()` — Assert that the overflow overlay is closed.
- `void assertOverflowButtonAriaLabel(String label)` — Assert the accessible name of the overflow button, which comes from `BreadcrumbsI18n.moreItems`.

### BreadcrumbsItemElement  `<vaadin-breadcrumbs-item>`

PlaywrightElement for `<vaadin-breadcrumbs-item>`, a single entry of a `BreadcrumbsElement` trail.

**Extends:** VaadinElement  
**Implements:** HasDisabledAttributeElement, HasPrefixElement, HasStyleElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-breadcrumbs-item"`

**Constructors:**

- `BreadcrumbsItemElement(Locator locator)` — Create a new `BreadcrumbsItemElement`.

**Static factory methods:**

- `BreadcrumbsItemElement getByText(Page page, String text)` — Get the `<vaadin-breadcrumbs-item>` with the given text on the page.
- `BreadcrumbsItemElement getByText(Locator locator, String text)` — Get the `<vaadin-breadcrumbs-item>` with the given text within a locator scope.
- `BreadcrumbsItemElement getById(Page page, String id)` — Get a `BreadcrumbsItemElement` by its `id`, searching the entire page.
- `BreadcrumbsItemElement getById(Locator locator, String id)` — Get a `BreadcrumbsItemElement` by its `id`, scoped to the given locator.
- `BreadcrumbsItemElement getByTestId(Page page, String testId)` — Get a `BreadcrumbsItemElement` by its test id, searching the entire page.
- `BreadcrumbsItemElement getByTestId(Locator locator, String testId)` — Get a `BreadcrumbsItemElement` by its test id, scoped to the given locator.

**Methods:**

- `String getText()` — Get the component's own text, the text `withText(..)` finds it by: a prefix component is left out.
- `void assertText(String text)` — Assert that the item shows the expected text.
- `String getPath()` — Get the path the item links to.
- `void assertPath(String path)` — Assert the path the item links to.
- `Locator getLinkLocator()` — Locator for the `<a part="link">` rendered when the item has a path.
- `boolean isLink()` — Whether the item renders as a link, which is the case when it has a path.
- `void assertLink()` — Assert that the item renders as a link.
- `void assertNotLink()` — Assert that the item renders as a non-link.
- `void click()` — Click the item.
- `boolean isCurrent()` — Whether the item represents the current page.
- `void assertCurrent()` — Assert that the item represents the current page, both through the `current` host attribute and `aria-current="page"` on its `[part='nolink']` element.
- `void assertNotCurrent()` — Assert that the item does not represent the current page.
- `boolean hasPrefix()` — Whether the item has content in its prefix slot.
- `void assertHasPrefix()` — Assert that the item has content in its prefix slot.
- `void assertHasNoPrefix()` — Assert that the item has no content in its prefix slot.
- `String getAccessibleName()` — Get the breadcrumb item's accessible name: its `aria-label` or `aria-labelledby` text when either attribute is set, otherwise its own text, without slotted children such as an icon or a tooltip — what `withAccessibleName` matches.

### ButtonElement  `<vaadin-button>`

PlaywrightElement for `<vaadin-button>`.

**Extends:** VaadinElement  
**Implements:** FocusableElement, HasAriaLabelElement, HasEnabledElement, HasPrefixElement, HasStyleElement, HasSuffixElement, HasThemeElement, HasTooltipElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-button"`

**Constructors:**

- `ButtonElement(Locator locator)` — Create a new `ButtonElement`.

**Static factory methods:**

- `ButtonElement getByText(Page page, String text)` — Get a `ButtonElement` by its accessible name or visible text.
- `ButtonElement getByTextContaining(Page page, String text)` — Get a `ButtonElement` whose accessible name or own text contains `text`, ignoring the case of ASCII letters.
- `ButtonElement getByText(Page page, Page.GetByRoleOptions options)` — Get a `ButtonElement` by its accessible name with custom role options.
- `ButtonElement getByText(Locator locator, String text)` — Get a `ButtonElement` by its accessible name or visible text within a scope.
- `ButtonElement getByTextContaining(Locator locator, String text)` — Get a `ButtonElement` within a scope whose accessible name or own text contains `text`, ignoring the case of ASCII letters.
- `ButtonElement getByText(Locator locator, Locator.GetByRoleOptions options)` — Get a `ButtonElement` by its accessible name with custom role options within a scope.
- `ButtonElement getByLabel(Page page, String text)` *(deprecated)* — Alias for `getByText(Page, String)`.
- `ButtonElement getByLabelContaining(Page page, String text)` *(deprecated)* — Alias for `getByTextContaining(Page, String)`.
- `ButtonElement getById(Page page, String id)` — Get a `ButtonElement` by its `id`, searching the entire page.
- `ButtonElement getById(Locator locator, String id)` — Get a `ButtonElement` by its `id`, scoped to the given locator.
- `ButtonElement getByTestId(Page page, String testId)` — Get a `ButtonElement` by its test id, searching the entire page.
- `ButtonElement getByTestId(Locator locator, String testId)` — Get a `ButtonElement` by its test id, scoped to the given locator.

**Methods:**

- `String getText()` — Get the component's own text, the text `withText(..)` finds it by: a prefix or suffix component and a tooltip are left out.
- `String getAccessibleName()` — Get the button's accessible name: its `aria-label` or `aria-labelledby` text when either attribute is set, otherwise its own text, without slotted children such as an icon or a tooltip — what `withAccessibleName` matches.

### CardElement  `<vaadin-card>`

PlaywrightElement for `<vaadin-card>`.

**Extends:** VaadinElement  
**Implements:** HasThemeElement, HasStyleElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-card"`

**Constructors:**

- `CardElement(Locator locator)` — Create a new `CardElement`.

**Static factory methods:**

- `CardElement getByTitle(Page page, String title)` — Get a card by its title.
- `CardElement getByTitle(Locator locator, String title)` — Get a card by its title.
- `CardElement getById(Page page, String id)` — Get a `CardElement` by its `id`, searching the entire page.
- `CardElement getById(Locator locator, String id)` — Get a `CardElement` by its `id`, scoped to the given locator.
- `CardElement getByTestId(Page page, String testId)` — Get a `CardElement` by its test id, searching the entire page.
- `CardElement getByTestId(Locator locator, String testId)` — Get a `CardElement` by its test id, scoped to the given locator.

**Methods:**

- `Locator getTitleLocator()` — Locator for the title slot.
- `Locator getSubtitleLocator()` — Locator for the subtitle slot.
- `Locator getHeaderLocator()` — Locator for the header slot.
- `Locator getHeaderPrefixLocator()` — Locator for the header prefix slot.
- `Locator getHeaderSuffixLocator()` — Locator for the header suffix slot.
- `Locator getMediaLocator()` — Locator for the media slot.
- `Locator getFooterLocator()` — Locator for the footer slot.
- `Locator getContentLocator()` — Locator for the default (content) slot.
- `void assertTitle(String title)` — Assert the card title text, or absence when `null`.
- `void assertSubtitle(String subtitle)` — Assert the card subtitle text, or absence when `null`.

### CheckboxElement  `<vaadin-checkbox>`

PlaywrightElement for `<vaadin-checkbox>`.

**Extends:** VaadinElement  
**Implements:** FocusableElement, HasAriaLabelElement, HasAccessibleDescriptionElement, HasCheckedElement, HasEnabledElement, HasHelperElement, HasStyleElement, HasLabelElement, HasValidationPropertiesElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-checkbox"`

**Constructors:**

- `CheckboxElement(Locator locator)` — Create a new `CheckboxElement`.

**Static factory methods:**

- `CheckboxElement getByLabel(Page page, String label)` — Get the `CheckboxElement` whose visible label is exactly `label`, searching the entire page.
- `CheckboxElement getByLabelContaining(Page page, String text)` — Get the `CheckboxElement` whose visible label contains `text`, searching the entire page.
- `CheckboxElement getByLabel(Locator locator, String label)` — Get the `CheckboxElement` whose visible label is exactly `label`, scoped to the given locator.
- `CheckboxElement getByLabelContaining(Locator locator, String text)` — Get the `CheckboxElement` whose visible label contains `text`, scoped to the given locator.
- `CheckboxElement getById(Page page, String id)` — Get a `CheckboxElement` by its `id`, searching the entire page.
- `CheckboxElement getById(Locator locator, String id)` — Get a `CheckboxElement` by its `id`, scoped to the given locator.
- `CheckboxElement getByTestId(Page page, String testId)` — Get a `CheckboxElement` by its test id, searching the entire page.
- `CheckboxElement getByTestId(Locator locator, String testId)` — Get a `CheckboxElement` by its test id, scoped to the given locator.

**Methods:**

- `void isChecked(boolean checked)` *(deprecated)* — Check or uncheck the checkbox.
- `boolean isIndeterminate()` — Whether the checkbox is in indeterminate state.
- `void assertIndeterminate()` — Assert that the checkbox is indeterminate.
- `void assertNotIndeterminate()` — Assert that the checkbox is not indeterminate.
- `void setIndeterminate(boolean indeterminate)` — Set the indeterminate state.

### CheckboxGroupElement  `<vaadin-checkbox-group>`

PlaywrightElement for `<vaadin-checkbox-group>`.

**Extends:** VaadinElement  
**Implements:** HasLabelElement, HasAccessibleDescriptionElement, HasHelperElement, HasValidationPropertiesElement, HasEnabledElement, HasThemeElement, HasStyleElement, HasTooltipElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-checkbox-group"`

**Constructors:**

- `CheckboxGroupElement(Locator locator)` — Create a new `CheckboxGroupElement`.

**Static factory methods:**

- `CheckboxGroupElement getByLabel(Page page, String label)` — Get the `CheckboxGroupElement` whose visible label is exactly `label`, searching the entire page.
- `CheckboxGroupElement getByLabelContaining(Page page, String text)` — Get the `CheckboxGroupElement` whose visible label contains `text`, searching the entire page.
- `CheckboxGroupElement getByLabel(Locator locator, String label)` — Get the `CheckboxGroupElement` whose visible label is exactly `label`, scoped to the given locator.
- `CheckboxGroupElement getByLabelContaining(Locator locator, String text)` — Get the `CheckboxGroupElement` whose visible label contains `text`, scoped to the given locator.
- `CheckboxGroupElement getById(Page page, String id)` — Get a `CheckboxGroupElement` by its `id`, searching the entire page.
- `CheckboxGroupElement getById(Locator locator, String id)` — Get a `CheckboxGroupElement` by its `id`, scoped to the given locator.
- `CheckboxGroupElement getByTestId(Page page, String testId)` — Get a `CheckboxGroupElement` by its test id, searching the entire page.
- `CheckboxGroupElement getByTestId(Locator locator, String testId)` — Get a `CheckboxGroupElement` by its test id, scoped to the given locator.

**Methods:**

- `List<CheckboxElement> getCheckboxes()` — Get all checkboxes of the group, in DOM order.
- `CheckboxElement getCheckbox(String label)` — Get a single checkbox of the group by its visible label.
- `int getCheckboxCount()` — Count the checkboxes of the group.
- `void assertCheckboxCount(int expected)` — Assert that the group contains exactly the expected number of checkboxes.
- `void selectByLabel(String... labels)` — Select the checkboxes matching the given labels.
- `void deselectByLabel(String... labels)` — Deselect the checkboxes matching the given labels.
- `void deselectAll()` — Deselect every checkbox of the group.
- `List<String> getSelectedValues()` — Get the labels of the currently selected checkboxes, in DOM order.
- `void assertSelected(String... labels)` — Assert that exactly the checkboxes with the given labels are selected.

### ComboBoxElement  `<vaadin-combo-box>`

PlaywrightElement for `<vaadin-combo-box>`.

**Extends:** VaadinElement  
**Implements:** FocusableElement, HasAriaLabelElement, HasAccessibleDescriptionElement, HasInputFieldElement, HasPrefixElement, HasThemeElement, HasPlaceholderElement, HasEnabledElement, HasTooltipElement, HasValidationPropertiesElement, HasClearButtonElement, HasAllowedCharPatternElement, HasReadOnlyElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-combo-box"`, `String FIELD_ITEM_TAG_NAME = "vaadin-combo-box-item"`

**Constructors:**

- `ComboBoxElement(Locator locator)` — Create a new `ComboBoxElement`.

**Static factory methods:**

- `ComboBoxElement getByLabel(Page page, String label)` — Get the `ComboBoxElement` whose visible label is exactly `label`, searching the entire page.
- `ComboBoxElement getByLabelContaining(Page page, String text)` — Get the `ComboBoxElement` whose visible label contains `text`, searching the entire page.
- `ComboBoxElement getByLabel(Locator locator, String label)` — Get the `ComboBoxElement` whose visible label is exactly `label`, scoped to the given locator.
- `ComboBoxElement getByLabelContaining(Locator locator, String text)` — Get the `ComboBoxElement` whose visible label contains `text`, scoped to the given locator.
- `ComboBoxElement getById(Page page, String id)` — Get a `ComboBoxElement` by its `id`, searching the entire page.
- `ComboBoxElement getById(Locator locator, String id)` — Get a `ComboBoxElement` by its `id`, scoped to the given locator.
- `ComboBoxElement getByTestId(Page page, String testId)` — Get a `ComboBoxElement` by its test id, searching the entire page.
- `ComboBoxElement getByTestId(Locator locator, String testId)` — Get a `ComboBoxElement` by its test id, scoped to the given locator.

**Methods:**

- `String getValue()` — Get the selected value label.
- `void assertValue(String expected)` — Assert that the displayed value equals the expected string.
- `void setValue(String value)` — Select the item whose label equals `value`, by typing it as a filter and closing the overlay once the matching item is shown.
- `void clear()` — Clear the selection as a user does: click the clear button when it is visible, otherwise empty the input and leave the field.
- `void selectItem(String item)` — Select an item by its visible label.
- `void filterAndSelectItem(String filter, String item)` — Type filter text into the input, then click the matching item, scrolling the overlay to it when the filter leaves more items than it renders.
- `void filterAndSelectFirstItem(String filter)` — Type filter text into the input, then click the first item the drop-down offers for it, whatever its label.
- `void setFilter(String filter)` — Type into the input to trigger filtering.
- `String getFilter()` — Get the current filter value from the DOM property.
- `void open()` — Open the combo box overlay.
- `void close()` — Close the combo box overlay.
- `boolean isOpened()` — Whether the overlay is currently open.
- `void assertOpened()` — Assert that the combo box overlay is open.
- `void assertClosed()` — Assert that the combo box overlay is closed.
- `Locator getToggleButtonLocator()` — Locator for the toggle button part.
- `void clickToggleButton()` — Click the dropdown toggle button.
- `int getOverlayItemCount()` — Count visible overlay items.
- `void assertItemCount(int expected)` — Assert that the overlay contains exactly the expected number of items.
- `List<String> getItemLabels()` — Get the labels of every item the drop-down offers for the current filter, in order.
- `String getSelectedItemLabel()` — Get the label of the selected item, read from the component's `selectedItem`.

### ConfirmDialogElement  `<vaadin-confirm-dialog>`

PlaywrightElement for `<vaadin-confirm-dialog>`.

**Extends:** VaadinElement  
**Implements:** HasThemeElement, HasStyleElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-confirm-dialog"`

**Constructors:**

- `ConfirmDialogElement(Locator locator)` — Create a `ConfirmDialogElement` from an existing locator.

**Static factory methods:**

- `ConfirmDialogElement get(Page page)` — Get the open confirm dialog, found by its `alertdialog` role.
- `ConfirmDialogElement getByHeaderText(Page page, String header)` — Get an open confirm dialog by its header, which is the dialog's accessible name (`alertdialog` role).
- `ConfirmDialogElement getById(Page page, String id)` — Get a `ConfirmDialogElement` by its `id`, searching the entire page.
- `ConfirmDialogElement getById(Locator locator, String id)` — Get a `ConfirmDialogElement` by its `id`, scoped to the given locator.
- `ConfirmDialogElement getByTestId(Page page, String testId)` — Get a `ConfirmDialogElement` by its test id, searching the entire page.
- `ConfirmDialogElement getByTestId(Locator locator, String testId)` — Get a `ConfirmDialogElement` by its test id, scoped to the given locator.

**Methods:**

- `Locator getOverlayLocator()` — Locator for the overlay rendered in the dialog's shadow DOM.
- `boolean isOpen()` — Whether the dialog is open.
- `void assertOpen()` — Assert that the dialog is open.
- `void assertClosed()` — Assert that the dialog is closed.
- `boolean isVisible()` — Whether the dialog overlay is visible.
- `void assertVisible()` — Assert that the dialog overlay is visible.
- `void assertHidden()` — Assert that the dialog overlay is hidden, or that the dialog is gone.
- `Locator getHeaderLocator()` — Locator for the header, the element in the `header` slot.
- `String getHeaderText()` — Get the header text.
- `void assertHeaderText(String header)` — Assert the header text.
- `Locator getMessageLocator()` — Locator for the message: the dialog's children that are not in a named slot.
- `String getMessage()` — Get the message text: the text of the dialog's unslotted children, with whitespace collapsed.
- `void assertMessage(String message)` — Assert the message text, compared with `getMessage()` after collapsing whitespace.
- `ButtonElement getConfirmButton()` — The confirm button.
- `ButtonElement getCancelButton()` — The cancel button.
- `ButtonElement getRejectButton()` — The reject button.
- `void confirm()` — Click the confirm button.
- `void cancel()` — Click the cancel button.
- `void reject()` — Click the reject button.
- `void closeWithEscape()` — Close the dialog with the Escape key, which fires the dialog's cancel event.
- `void assertConfirmText(String text)` — Assert the confirm button's text.
- `void assertCancelText(String text)` — Assert the cancel button's text.
- `void assertRejectText(String text)` — Assert the reject button's text.
- `void assertCancelable()` — Assert that the cancel button is shown.
- `void assertNotCancelable()` — Assert that the cancel button is not shown.
- `void assertRejectable()` — Assert that the reject button is shown.
- `void assertNotRejectable()` — Assert that the reject button is not shown.

### ContextMenuElement

PlaywrightElement for an open `<vaadin-context-menu>`.

**Extends:** VaadinElement  
**Implements:** HasStyleElement  

**Constants:** `String FIELD_TAG_NAME = "vaadin-context-menu"`, `String FIELD_LIST_BOX_TAG_NAME = "vaadin-context-menu-list-box"`

**Constructors:**

- `ContextMenuElement(Page page)` — Create a `ContextMenuElement` for the open context menu on the page.
- `ContextMenuElement(Locator locator)` — Create a `ContextMenuElement` from an existing locator.

**Static factory methods:**

- `void openOn(Locator target)` — Open the context menu by invoking a context-click on the provided target.

**Methods:**

- `void assertOpen()` — Assert that the context menu overlay is open.
- `void assertClosed()` — Assert that the context menu overlay is closed or hidden.
- `ContextMenuElement openSubMenu(String itemLabel)` — Open a submenu and return its overlay.
- `void selectItem(String itemLabel)` — Select a menu item by its accessible name.
- `void assertItemDisabled(String itemLabel)` — Assert that a menu item is disabled.
- `void assertItemEnabled(String itemLabel)` — Assert that a menu item is enabled.
- `Locator getListBoxLocator()` — Locator for the context menu list box.
- `void assertItemChecked(String itemLabel)` — Assert that a checkable menu item is checked.
- `void assertItemNotChecked(String itemLabel)` — Assert that a checkable menu item is not checked.
- `TooltipElement getTooltip()` — The tooltip of the context menu, which all its items share, those of sub-menus included.
- `void hoverItem(String itemLabel)` — Hover a menu item, which shows its tooltip and opens its submenu, if any.
- `String getItemTooltipText(String itemLabel)` — The tooltip text set on a menu item, whether the tooltip is shown or not.
- `void assertItemTooltipHasText(String itemLabel, String text)` — Assert the tooltip text set on a menu item, whether the tooltip is shown or not, retrying until the timeout.

### CustomFieldElement  `<vaadin-custom-field>`

PlaywrightElement for `<vaadin-custom-field>`.

**Extends:** VaadinElement  
**Implements:** HasLabelElement, HasHelperElement, HasValidationPropertiesElement, HasDisabledAttributeElement, HasThemeElement, HasStyleElement, HasTooltipElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-custom-field"`

**Constructors:**

- `CustomFieldElement(Locator locator)` — Create a `CustomFieldElement` from an existing locator.

**Static factory methods:**

- `CustomFieldElement getByLabel(Page page, String label)` — Get the `CustomFieldElement` whose visible label is exactly `label`, searching the entire page.
- `CustomFieldElement getByLabelContaining(Page page, String text)` — Get the `CustomFieldElement` whose visible label contains `text`, searching the entire page.
- `CustomFieldElement getByLabel(Locator locator, String label)` — Get the `CustomFieldElement` whose visible label is exactly `label`, scoped to the given locator.
- `CustomFieldElement getByLabelContaining(Locator locator, String text)` — Get the `CustomFieldElement` whose visible label contains `text`, scoped to the given locator.
- `CustomFieldElement getById(Page page, String id)` — Get a `CustomFieldElement` by its `id`, searching the entire page.
- `CustomFieldElement getById(Locator locator, String id)` — Get a `CustomFieldElement` by its `id`, scoped to the given locator.
- `CustomFieldElement getByTestId(Page page, String testId)` — Get a `CustomFieldElement` by its test id, searching the entire page.
- `CustomFieldElement getByTestId(Locator locator, String testId)` — Get a `CustomFieldElement` by its test id, scoped to the given locator.

**Methods:**

- `<T extends VaadinElement> T getField(Class<T> type, String name)` — Get a wrapped field by its own accessible name, searched inside this custom field.
- `<T extends VaadinElement> T getField(Class<T> type, int index)` — Get a wrapped field by its position among the wrapped fields of the same type, in DOM order.
- `Locator getHelperLocator()` — Only the custom field's own helper: a wrapped field's helper text is not matched.
- `TooltipElement getTooltip()` — Only the custom field's own tooltip: a wrapped field's tooltip is not matched.
- `void assertRequired()` — Assert that the field is marked required.
- `void assertNotRequired()` — Assert that the field is not marked required.
- `boolean isReadOnly()` — Whether the field is read-only.
- `void assertReadOnly()` — Assert that the field is read-only (see `isReadOnly()`).
- `void assertNotReadOnly()` — Assert that the field is not read-only (see `isReadOnly()`).

### DatePickerElement  `<vaadin-date-picker>`

PlaywrightElement for `<vaadin-date-picker>`.

**Extends:** VaadinElement  
**Implements:** HasInputFieldElement, HasValidationPropertiesElement, HasClearButtonElement, HasPlaceholderElement, HasThemeElement, FocusableElement, HasAriaLabelElement, HasAccessibleDescriptionElement, HasEnabledElement, HasTooltipElement, HasLabelElement, HasHelperElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-date-picker"`

**Constructors:**

- `DatePickerElement(Locator locator)` — Create a new `DatePickerElement`.

**Static factory methods:**

- `DatePickerElement getByLabel(Page page, String label)` — Get the `DatePickerElement` whose visible label is exactly `label`, searching the entire page.
- `DatePickerElement getByLabelContaining(Page page, String text)` — Get the `DatePickerElement` whose visible label contains `text`, searching the entire page.
- `DatePickerElement getByLabel(Locator locator, String label)` — Get the `DatePickerElement` whose visible label is exactly `label`, scoped to the given locator.
- `DatePickerElement getByLabelContaining(Locator locator, String text)` — Get the `DatePickerElement` whose visible label contains `text`, scoped to the given locator.
- `DatePickerElement getById(Page page, String id)` — Get a `DatePickerElement` by its `id`, searching the entire page.
- `DatePickerElement getById(Locator locator, String id)` — Get a `DatePickerElement` by its `id`, scoped to the given locator.
- `DatePickerElement getByTestId(Page page, String testId)` — Get a `DatePickerElement` by its test id, searching the entire page.
- `DatePickerElement getByTestId(Locator locator, String testId)` — Get a `DatePickerElement` by its test id, scoped to the given locator.

**Methods:**

- `void setValue(LocalDate date)` — Set the value using a `LocalDate` formatted as ISO-8601.
- `LocalDate getValueAsLocalDate()` — Get the current value as a `LocalDate`.
- `void setValue(String value)` — Type `value` into the input and press Enter there, as a user does.
- `void assertValue(String value)` — Assert that the input value equals the provided string.
- `void assertValue(LocalDate value)` — Assert that the value equals the provided date.
- `void open()` — Open the calendar.
- `void close()` — Close the calendar.
- `boolean isOpened()` — Whether the calendar is currently open.
- `void assertOpened()` — Assert that the calendar is open.
- `void assertClosed()` — Assert that the calendar is closed.
- `Locator getDialogLocator()` — Locator for the calendar, the `role="dialog"` element.
- `void assertDialogAccessibleName(String name)` — Assert the accessible name of the calendar dialog, `"Calendar"` unless `DatePickerI18n.setDialogAccessibleName(..)` changes it (Vaadin 25.3+).
- `boolean isDateDisabled(LocalDate date)` — Whether the user cannot select a date: it is outside min and max, or disabled by `setDisabledDates(..)`, `setDisabledWeekdays(..)` or a date metadata provider (Vaadin 25.3+), whose answer is waited for.
- `void assertDateDisabled(LocalDate date)` — Assert that the user cannot select a date, retrying until the timeout.
- `void assertDateEnabled(LocalDate date)` — Assert that the user can select a date, retrying until the timeout.
- `List<String> getDateParts(LocalDate date)` — Get the part names of a date's cell: the component's own (`date`, `today`, `selected`, `disabled`, `past`, ...) and those a date metadata provider adds (Vaadin 25.3+).
- `void assertDateHasPart(LocalDate date, String part)` — Assert that a date's cell has a part name, among any others, retrying until the timeout.
- `void assertDateHasNoPart(LocalDate date, String part)` — Assert that a date's cell does not have a part name, retrying until the timeout.

### DateTimePickerElement  `<vaadin-date-time-picker>`

PlaywrightElement for `<vaadin-date-time-picker>`.

**Extends:** VaadinElement  
**Implements:** HasInputFieldElement, HasValidationPropertiesElement, HasClearButtonElement, HasPlaceholderElement, HasThemeElement, FocusableElement, HasAriaLabelElement, HasAccessibleDescriptionElement, HasEnabledElement, HasTooltipElement, HasLabelElement, HasHelperElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-date-time-picker"`, `DateTimeFormatter ISO_LOCAL_DATE_TIME = …`

**Constructors:**

- `DateTimePickerElement(Locator locator)` — Create a new `DateTimePickerElement`.

**Static factory methods:**

- `DateTimePickerElement getByLabel(Page page, String label)` — Get the `DateTimePickerElement` whose visible label is exactly `label`, searching the entire page.
- `DateTimePickerElement getByLabelContaining(Page page, String text)` — Get the `DateTimePickerElement` whose visible label contains `text`, searching the entire page.
- `DateTimePickerElement getByLabel(Locator locator, String label)` — Get the `DateTimePickerElement` whose visible label is exactly `label`, scoped to the given locator.
- `DateTimePickerElement getByLabelContaining(Locator locator, String text)` — Get the `DateTimePickerElement` whose visible label contains `text`, scoped to the given locator.
- `DateTimePickerElement getById(Page page, String id)` — Get a `DateTimePickerElement` by its `id`, searching the entire page.
- `DateTimePickerElement getById(Locator locator, String id)` — Get a `DateTimePickerElement` by its `id`, scoped to the given locator.
- `DateTimePickerElement getByTestId(Page page, String testId)` — Get a `DateTimePickerElement` by its test id, searching the entire page.
- `DateTimePickerElement getByTestId(Locator locator, String testId)` — Get a `DateTimePickerElement` by its test id, scoped to the given locator.

**Methods:**

- `void setValue(LocalDateTime date)` — Set the value using a `LocalDateTime`.
- `LocalDateTime getValueAsLocalDateTime()` — Get the current value as a `LocalDateTime`.
- `void setValue(String value)` — Fill the date half's input with `value` and leave it, as the shared `setValue` does, so the date picker commits the text.
- `void assertValue(String value)` — Assert that the input value equals the provided string.
- `void assertValue(LocalDateTime value)` — Assert that the value equals the provided date-time.
- `void setDate(String date)` — Type `date` into the date half, press Enter there and leave the field, as a user does.
- `void setTime(String time)` — Type `time` into the time half, press Enter there and leave the field, as a user does.
- `void typeText(String date, String time)` — Type into both halves as a user does, then leave the field.
- `void clear()` — Empty both halves and leave the field, so the value becomes empty (`null` on the server).
- `DatePickerElement getDatePicker()` — Get the date half of this field.
- `TimePickerElement getTimePicker()` — Get the time half of this field.
- `String getDateValue()` — Get the text of the date sub-field, as the user sees it.
- `String getTimeValue()` — Get the text of the time sub-field, as the user sees it.
- `void assertDateValue(String date)` — Assert the date sub-field value equals the expected string.
- `void assertTimeValue(String time)` — Assert the time sub-field value equals the expected string.

### DetailsElement  `<vaadin-details>`

PlaywrightElement for `<vaadin-details>`.

**Extends:** VaadinElement  
**Implements:** HasStyleElement, HasThemeElement, HasTooltipElement, HasDisabledAttributeElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-details"`

**Constructors:**

- `DetailsElement(Locator locator)` — Create a new `DetailsElement`.

**Static factory methods:**

- `DetailsElement getBySummaryText(Page page, String summary)` — Get a details component by its summary text.
- `DetailsElement getBySummaryText(Locator locator, String summary)` — Get a details component by its summary text, scoped to the given locator.
- `DetailsElement getById(Page page, String id)` — Get a `DetailsElement` by its `id`, searching the entire page.
- `DetailsElement getById(Locator locator, String id)` — Get a `DetailsElement` by its `id`, scoped to the given locator.
- `DetailsElement getByTestId(Page page, String testId)` — Get a `DetailsElement` by its test id, searching the entire page.
- `DetailsElement getByTestId(Locator locator, String testId)` — Get a `DetailsElement` by its test id, scoped to the given locator.

**Methods:**

- `void assertOpened()` — Assert that the details is opened.
- `void assertClosed()` — Assert that the details is closed.
- `boolean isOpen()` — Whether the details is opened.
- `void setOpen(boolean open)` — Set the opened state by clicking the summary when necessary.
- `void toggle()` — Open closed details, or close open ones, by clicking the summary.
- `Locator getSummaryLocator()` — Locator for the summary element: this component's own `vaadin-details-summary`, not the summary of details nested in the content.
- `String getSummaryText()` — Text of the summary element.
- `Locator getContentLocator()` — Locator for the content container: the direct child that is neither the summary nor slotted (such as a tooltip).
- `void assertContentVisible()` — Assert that the content is visible.
- `void assertContentNotVisible()` — Assert that the content is not visible.

### DialogElement  `<vaadin-dialog[opened]>`

PlaywrightElement for `<vaadin-dialog>`.

**Extends:** VaadinElement  
**Implements:** HasThemeElement, HasStyleElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-dialog"`

**Constructors:**

- `DialogElement(Page page)` — Create a `DialogElement` by resolving the dialog with ARIA role.
- `DialogElement(Locator locator)` — Create a `DialogElement` from an existing locator.

**Static factory methods:**

- `DialogElement getByHeaderText(Page page, String header)` — Get a dialog by its header text, which is its accessible name.
- `DialogElement getById(Page page, String id)` — Get a `DialogElement` by its `id`, searching the entire page.
- `DialogElement getById(Locator locator, String id)` — Get a `DialogElement` by its `id`, scoped to the given locator.
- `DialogElement getByTestId(Page page, String testId)` — Get a `DialogElement` by its test id, searching the entire page.
- `DialogElement getByTestId(Locator locator, String testId)` — Get a `DialogElement` by its test id, scoped to the given locator.

**Methods:**

- `void closeWithEscape()` — Close the dialog using the Escape key.
- `Locator getOverlayLocator()` — Locator for the overlay rendered in the dialog's shadow DOM.
- `boolean isOpen()` — Whether the dialog is open: it has the `opened` attribute, the state `assertOpen()` checks.
- `void assertOpen()` — Assert that the dialog is open.
- `boolean isVisible()` — Whether the dialog (its overlay) is visible.
- `void assertVisible()` — Assert that the dialog overlay is visible.
- `void assertHidden()` — Assert that the dialog overlay is hidden.
- `boolean isModal()` — Whether the dialog is modal (i.e. not modeless).
- `void assertModal()` — Assert that the dialog is modal.
- `void assertModeless()` — Assert that the dialog is modeless.
- `void assertClosed()` — Assert that the dialog is closed: it has no `opened` attribute and its overlay is hidden (the overlay stays visible while it animates out).
- `String getHeaderText()` — Get the header text from the title slot.
- `void assertHeaderText(String headerText)` — Assert the header text matches.
- `Locator getHeaderLocator()` — Locator for the header content slot.
- `Locator getContentLocator()` — Locator for the dialog content (first non-slotted child).
- `Locator getFooterLocator()` — Locator for the footer slot.

### EmailFieldElement  `<vaadin-email-field>`

PlaywrightElement for `<vaadin-email-field>`.

**Extends:** TextFieldElement  

**Constants:** `String FIELD_TAG_NAME = "vaadin-email-field"`

**Constructors:**

- `EmailFieldElement(Locator locator)` — Create a new `EmailFieldElement`.

**Static factory methods:**

- `EmailFieldElement getByLabel(Page page, String label)` — Get the `EmailFieldElement` whose visible label is exactly `label`, searching the entire page.
- `EmailFieldElement getByLabelContaining(Page page, String text)` — Get the `EmailFieldElement` whose visible label contains `text`, searching the entire page.
- `EmailFieldElement getByLabel(Locator locator, String label)` — Get the `EmailFieldElement` whose visible label is exactly `label`, scoped to the given locator.
- `EmailFieldElement getByLabelContaining(Locator locator, String text)` — Get the `EmailFieldElement` whose visible label contains `text`, scoped to the given locator.
- `EmailFieldElement getById(Page page, String id)` — Get an `EmailFieldElement` by its `id`, searching the entire page.
- `EmailFieldElement getById(Locator locator, String id)` — Get an `EmailFieldElement` by its `id`, scoped to the given locator.
- `EmailFieldElement getByTestId(Page page, String testId)` — Get an `EmailFieldElement` by its test id, searching the entire page.
- `EmailFieldElement getByTestId(Locator locator, String testId)` — Get an `EmailFieldElement` by its test id, scoped to the given locator.

### FormLayoutElement  `<vaadin-form-layout>`

PlaywrightElement for `<vaadin-form-layout>`.

**Extends:** VaadinElement  
**Implements:** HasThemeElement, HasStyleElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-form-layout"`, `String FORM_ITEM_TAG_NAME = "vaadin-form-item"`, `String FORM_ROW_TAG_NAME = "vaadin-form-row"`, `String LABEL_POSITION_ASIDE = "aside"`, `String LABEL_POSITION_TOP = "top"`

**Constructors:**

- `FormLayoutElement(Locator locator)` — Create a new `FormLayoutElement`.

**Static factory methods:**

- `FormLayoutElement get(Page page)` — Get the first `FormLayoutElement` on the page.
- `FormLayoutElement get(Locator parent)` — Get the first `FormLayoutElement` within a parent locator.
- `FormLayoutElement getById(Page page, String id)` — Get a `FormLayoutElement` by its `id`, searching the entire page.
- `FormLayoutElement getById(Locator locator, String id)` — Get a `FormLayoutElement` by its `id`, scoped to the given locator.
- `FormLayoutElement getByTestId(Page page, String testId)` — Get a `FormLayoutElement` by its test id, searching the entire page.
- `FormLayoutElement getByTestId(Locator locator, String testId)` — Get a `FormLayoutElement` by its test id, scoped to the given locator.

**Methods:**

- `Locator getFields()` — Locator matching every field the layout positions, in DOM order.
- `Locator getField(int index)` — Get a field by its zero-based position in the layout.
- `int getFieldCount()` — Get the number of fields the layout positions.
- `Locator getFormItems()` — Locator matching every `<vaadin-form-item>` of this layout, in DOM order.
- `Locator getFieldByItemLabel(String label)` — Get the field of the `<vaadin-form-item>` whose label is exactly `label` (case-sensitive, whitespace-normalized; no `.first()`, so two items with that label fail in strict mode).
- `int getColumnCount()` — Get the number of columns the layout renders at its current width.
- `String getLabelPosition()` — Get where the layout places the labels of its form items at its current width.
- `void assertColumnCount(int expected)` — Assert that the layout renders the given number of columns.
- `void assertLabelPosition(String expected)` — Assert where the layout places the labels of its form items.
- `void assertFieldCount(int expected)` — Assert that the layout positions the given number of fields.

### GenericElement

Element for a component of any tag that has no element class of its own: an add-on, a custom component, a layout or a plain HTML element.

**Extends:** VaadinElement  
**Implements:** FocusableElement, HasDisabledAttributeElement, HasStyleElement, HasThemeElement  

**Constructors:**

- `GenericElement(Locator locator)` — Create a new `GenericElement`.

**Methods:**

- `String getText()` — Get the component's own text, the text `withText(..)` finds it by: children assigned to a named slot are left out.

### GridElement  `<vaadin-grid>`

PlaywrightElement for `<vaadin-grid>`.

**Extends:** VaadinElement  
**Implements:** FocusableElement, HasStyleElement, HasThemeElement, HasEnabledElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-grid"`

**Constructors:**

- `GridElement(Locator locator)` — Create a new `GridElement`.

**Static factory methods:**

- `GridElement get(Page page)` — Get the first `GridElement` on the page.
- `GridElement get(Locator parent)` — Get the first `GridElement` within a parent locator.
- `GridElement getById(Page page, String id)` — Get a `GridElement` by its `id`, searching the entire page.
- `GridElement getById(Locator locator, String id)` — Get a `GridElement` by its `id`, scoped to the given locator.
- `GridElement getByTestId(Page page, String testId)` — Get a `GridElement` by its test id, searching the entire page.
- `GridElement getByTestId(Locator locator, String testId)` — Get a `GridElement` by its test id, scoped to the given locator.

**Methods:**

- `int getRenderedRowCount()` — Get the number of rows currently rendered in the DOM.
- `int getTotalRowCount()` — Get the total number of rows (data items) in the grid.
- `int getColumnCount()` — Get the number of visible (non-hidden) columns.
- `OptionalInt findColumnIndexById(String id)` — Find the index of the visible column with the given id, the one set with `Column.setId(..)` in Flow.
- `int getColumnIndexById(String id)` — Get the index of the visible column with the given id, for a column that must exist.
- `List<ColumnInfo> getColumns()` — Get the visible columns in display order, the order a column index counts (see the class description), read in one script.
- `boolean isSelectionColumn(int columnIndex)` — Whether the visible column at `columnIndex` is the selection (checkbox) column of a multi-select grid.
- `String getColumnTextAlign(int columnIndex)` — Get the horizontal alignment of the visible column at `columnIndex`, its `textAlign`: `start`, `center`, `end`, `left` or `right`, as set with Flow's `Column.setTextAlign(ColumnTextAlign)`.
- `void assertColumnTextAlign(int columnIndex, String expected)` — Assert the horizontal alignment of the visible column at `columnIndex`, as read by `getColumnTextAlign(int)`, retrying until it matches or the timeout expires.
- `boolean isAllRowsVisible()` — Whether the grid has `allRowsVisible` enabled.
- `boolean isMultiSort()` — Whether the grid has multi-sort enabled.
- `boolean isColumnReorderingAllowed()` — Whether column reordering is allowed.
- `Optional<HeaderCellElement> findHeaderCell(int columnIndex)` — Find the caption cell of a column: its own header cell or, when that is blank, the nearest enclosing column group's cell that has text (see `getColumnCaptions()`).
- `Optional<HeaderCellElement> findHeaderCell(int headerRowIndex, int columnIndex)` — Find a column's header cell in a given header row: the column's own cell or that of the column group around it, resolved through the column, so a cell joined over several columns is found for each column it spans and the columns after it keep their own cells.
- `Optional<HeaderCellElement> findHeaderCellByText(String text)` — Find the column whose caption matches the given text (see `getColumnCaptions()`), also on a grid with a header group row above the captions, and return its caption cell.
- `Optional<HeaderCellElement> findHeaderCellByText(int headerRowIndex, String text)` — Find a header cell by header row index and text content.
- `List<HeaderCellElement> getHeaderCells(int columnIndex)` — Get the header cells of a column in every header row, top row first: the cell of the column itself and those of the column groups around it.
- `Locator getHeaderContentLocator(int columnIndex)` — Get one locator for the content of a column's header cells in every shown header row: the column's own cell and those of the column groups around it, e.g. a group header above and a filter field below.
- `Locator getFooterContentLocator(int columnIndex)` — Get one locator for the content of a column's footer cells in every shown footer row; the footer counterpart of `getHeaderContentLocator(int)`.
- `List<String> getHeaderCellContents()` — Get the text content of all visible header cells, one per visible column in display order, read from the first header row.
- `List<String> getColumnCaptions()` — Get the caption of every visible column in display order: the text of the column's own header cell or, when that is blank, of the nearest enclosing column group's cell that has text.
- `Summary getSummary()` — Get the total row count and the caption of every visible column together, read in one script: the same values as `getTotalRowCount()` and `getColumnCaptions()`, for a caller that wants a grid's outline without two round trips to the browser.
- `Optional<FooterCellElement> findFooterCell(int columnIndex)` — Find a footer cell by column index.
- `Optional<FooterCellElement> findFooterCell(int footerRowIndex, int columnIndex)` — Find a footer cell by footer row index and column index.
- `Optional<FooterCellElement> findFooterCellByText(String text)` — Find a footer cell by its text content.
- `Optional<FooterCellElement> findFooterCellByText(int footerRowIndex, String text)` — Find a footer cell by footer row index and text content.
- `List<String> getFooterCellContents()` — Get the text content of all visible footer cells, one per visible column in display order, read from the first footer row.
- `Optional<CellElement> findCell(int row, int column)` — Find a body cell by row index and column index.
- `Optional<CellElement> findCell(int row, String columnHeaderText)` — Find a body cell by row index and column header text.
- `List<Integer> findRowIndexesWithColumnText(int columnIndex, String text)` — Find row indexes where the cell in the given column has the given text.
- `List<String> getColumnTexts(int columnIndex)` — Read the rendered text of every body cell in the given column, from the first row to the last.
- `Optional<RowElement> findRow(int rowIndex)` — Find a row by its index.
- `void scrollToRow(int rowIndex)` — Scroll the grid so that the given row index becomes visible.
- `void scrollToStart()` — Scroll to the very beginning of the grid.
- `void scrollToEnd()` — Scroll to the very end of the grid.
- `void select(int rowIndex)` — Select a row by index, clicking it like a user would.
- `void deselect(int rowIndex)` — Deselect a row by index, clicking it like a user would.
- `int getSelectedItemCount()` — Get the number of currently selected items.
- `boolean isSelectAllChecked()` — Check if the select-all checkbox is checked.
- `boolean isSelectAllIndeterminate()` — Check if the select-all checkbox is indeterminate.
- `boolean isSelectAllUnchecked()` — Check if the select-all checkbox is unchecked.
- `void checkSelectAll()` — Check the select-all checkbox.
- `void uncheckSelectAll()` — Uncheck the select-all checkbox.
- `CheckboxElement getSelectAllCheckbox()` — Get the select-all checkbox in the header of a multi-select grid's selection column, for its state or its accessible name (`i18n.selectAll`, "Select All" by default).
- `void waitForGridToStopLoading()` — Wait for the grid to finish loading after a scroll or other action that triggers loading of new rows.
- `boolean isRowInView(int rowIndex)` — Whether the row with the given index is currently scrolled into view (at least partially visible between the header and footer), without triggering any scrolling.
- `int getFirstVisibleRowIndex()` — Get the index of the first row that is at least partially scrolled into view between the header and footer, without triggering any scrolling.
- `int getLastVisibleRowIndex()` — Get the index of the last row that is at least partially scrolled into view between the header and footer, without triggering any scrolling.
- `void assertRowCount(int expected)` — Assert that the grid has the given total number of rows (data items).
- `void assertEmpty()` — Assert that the grid has no rows.
- `void assertColumnCount(int expected)` — Assert that the grid has the given number of visible (non-hidden) columns.
- `void assertAllRowsVisible()` — Assert that `allRowsVisible` is enabled.
- `void assertNotAllRowsVisible()` — Assert that `allRowsVisible` is not enabled.
- `void assertMultiSort()` — Assert that multi-sort is enabled.
- `void assertNotMultiSort()` — Assert that multi-sort is not enabled.
- `void assertColumnReorderingAllowed()` — Assert that column reordering is allowed.
- `void assertColumnReorderingNotAllowed()` — Assert that column reordering is not allowed.
- `void assertCellContent(int row, int column, String expected)` — Assert that the body cell at the given row and column has the given text content.
- `void assertCellContent(int row, String columnHeaderText, String expected)` — Assert that the body cell at the given row and column header has the given text content.
- `void assertCellPresent(int row, int column)` — Assert that a cell exists at the given row and column.
- `void assertCellNotPresent(int row, int column)` — Assert that no cell exists at the given row and column.
- `void assertHeaderCellContents(String... expected)` — Assert that the visible header cells have exactly the given text contents, in order.
- `void assertHeaderCell(int column, String expected)` — Assert that the caption cell of the given column (see `findHeaderCell(int)`) has the given text content.
- `void assertColumnPresent(String headerText)` — Assert that a column with the given caption exists (see `getColumnCaptions()`).
- `void assertColumnNotPresent(String headerText)` — Assert that no column with the given caption exists (see `getColumnCaptions()`).
- `void assertFooterCellContents(String... expected)` — Assert that the visible footer cells have exactly the given text contents, in order.
- `void assertFooterCell(int column, String expected)` — Assert that the footer cell at the given column has the given text content.
- `void assertFooterPresent(String footerText)` — Assert that a footer cell with the given text exists.
- `void assertFooterNotPresent(String footerText)` — Assert that no footer cell with the given text exists.
- `void assertRowPresent(int rowIndex)` — Assert that a row exists at the given index (auto-scrolling if necessary).
- `void assertRowNotPresent(int rowIndex)` — Assert that no row exists at the given index.
- `void assertRowInView(int rowIndex)` — Assert that the row with the given index is currently scrolled into view.
- `void assertRowNotInView(int rowIndex)` — Assert that the row with the given index is not currently scrolled into view.
- `void assertFirstVisibleRow(int expected)` — Assert that the first row scrolled into view has the given index.
- `void assertLastVisibleRow(int expected)` — Assert that the last row scrolled into view has the given index.
- `void assertRowIndexesWithColumnText(int column, String text, Integer... expected)` — Assert that the cells in the given column with the given text appear at exactly the given row indexes.
- `void assertSelectedItemCount(int expected)` — Assert that the given number of items are currently selected.
- `void assertRowSelected(int rowIndex)` — Assert that the row at the given index is selected.
- `void assertRowNotSelected(int rowIndex)` — Assert that the row at the given index is not selected.
- `void assertSelectAllChecked()` — Assert that the select-all checkbox is checked.
- `void assertSelectAllUnchecked()` — Assert that the select-all checkbox is unchecked.
- `void assertSelectAllIndeterminate()` — Assert that the select-all checkbox is indeterminate.
- `void assertDetailsOpen(int rowIndex)` — Assert that the details panel of the row at the given index is open.
- `void assertDetailsClosed(int rowIndex)` — Assert that the details panel of the row at the given index is closed.

#### GridElement.ColumnInfo

A visible grid column, as `getColumns()` lists it.


#### GridElement.Summary

A grid's outline, as read by `getSummary()`.


#### GridElement.CellElement

Represents a cell in the grid, providing access to the table cell (td or th), the cell content (vaadin-grid-cell-content) and the column index.

- `Locator getTableCellLocator()` — Get the locator for the table cell (td or th).
- `int getColumnIndex()` — Get the column index (0-based) of this cell.
- `Locator getCellContentLocator()` — Get the locator for the cell content (vaadin-grid-cell-content) assigned to this cell.
- `String getText()` — Get the rendered text of the cell content.
- `void assertText(String expected)` — Assert that the cell content has the given text.
- `String getContentSlotName()` — Get the name of the slot used for the cell content.
- `void click()` — Click the cell content.

#### GridElement.SortDirection

The sort direction of a grid column, as its `vaadin-grid-sorter` shows it: `ASCENDING`, `DESCENDING` or `NONE`.


#### GridElement.HeaderCellElement

Represents a header cell in the grid, providing access to the table cell (th), the cell content and sorting.

- `String getAccessibleName()` — Get the accessible name of the header cell (the `columnheader`), as the browser computes it and a screen reader announces it: the sorter's name (`i18n.sorter`, "Sort by First Name" by default) for a sortable column, the select-all checkbox's name (`i18n.selectAll`) or, when that checkbox is hidden, `i18n.selectAllUnavailable` for the selection column, otherwise the header text.
- `void assertAccessibleName(String name)` — Assert the accessible name of the header cell, as read by `getAccessibleName()`, retrying until it matches or the timeout expires.
- `boolean isSortable()` — Whether the header cell supports sorting.
- `void clickSort()` — Click the header cell sorter to sort the column.
- `boolean isSortAscending()` — Whether the column is currently sorted in ascending order.
- `boolean isSortDescending()` — Whether the column is currently sorted in descending order.
- `boolean isNotSorted()` — Whether the column is currently not sorted.
- `void assertSortAscending()` — Assert that the column is sorted in ascending order.
- `void assertSortDescending()` — Assert that the column is sorted in descending order.
- `void assertNotSorted()` — Assert that the column is not sorted.
- `void assertSortDirection(SortDirection expected)` — Assert that the column is sorted in the given direction.
- `void assertSortable()` — Assert that the header cell supports sorting.
- `void assertNotSortable()` — Assert that the header cell does not support sorting.
- `void sort(SortDirection direction)` — Sort the column in the given direction by clicking its sorter until it shows that direction, waiting for the grid to load after each click.
- `SortDirection getSortDirection()` — Get the current sort direction of the column, read from its sorter.

#### GridElement.FooterCellElement

Represents a footer cell in the grid, providing access to the table cell (td) and the cell content.


#### GridElement.RowElement

Represents a row in the grid, providing access to the row locator, row index, and methods for accessing cells and interacting with the row (selection, details).

- `Locator getRowLocator()` — Get the locator for the row (tr).
- `int getRowIndex()` — Get the row index (0-based) of this row.
- `CheckboxElement getSelectionCheckbox()` — Get this row's checkbox in a multi-select grid's selection column, for its state or its accessible name (`i18n.selectRow`, "Select Row {rowHeader}" by default, with the row header text or the row number in place of `{rowHeader}`).
- `CellElement getCell(int columnIndex)` — Get the cell element for the given column index in this row.
- `CellElement getCell(String columnHeaderText)` — Get the cell element for the given column header text in this row.
- `CellElement getDetailsCell()` — Get the cell element for the details column in this row.
- `void click()` — Click this row like a user would, firing the grid's item click.
- `void doubleClick()` — Double-click this row like a user would, firing the grid's item double click.
- `boolean isSelected()` — Whether this row is selected.
- `void select()` — Select this row by clicking it like a user would; see `GridElement.select(int)`.
- `void deselect()` — Deselect this row by clicking it like a user would; see `GridElement.deselect(int)`.
- `void openDetails()` — Open the details for this row by clicking it.
- `void closeDetails()` — Close the details for this row by clicking it.
- `boolean isDetailsOpen()` — Whether the details for this row are open.
- `void assertSelected()` — Assert that this row is selected.
- `void assertNotSelected()` — Assert that this row is not selected.
- `void assertDetailsOpen()` — Assert that this row's details panel is open.
- `void assertDetailsClosed()` — Assert that this row's details panel is closed.

### IconElement  `<vaadin-icon>`

PlaywrightElement for `<vaadin-icon>`.

**Extends:** VaadinElement  
**Implements:** HasStyleElement, HasTooltipElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-icon"`, `String ICON_ATTRIBUTE = "icon"`

**Constructors:**

- `IconElement(Locator locator)` — Create an `IconElement` from an existing locator.

**Static factory methods:**

- `IconElement getById(Page page, String id)` — Get an `IconElement` by its `id`, searching the entire page.
- `IconElement getById(Locator locator, String id)` — Get an `IconElement` by its `id`, scoped to the given locator.
- `IconElement getByTestId(Page page, String testId)` — Get an `IconElement` by its test id, searching the entire page.
- `IconElement getByTestId(Locator locator, String testId)` — Get an `IconElement` by its test id, scoped to the given locator.

**Methods:**

- `String getIconName()` — Get the name of the icon, with its icon set: `vaadin:check` for `VaadinIcon.CHECK`.
- `void assertIcon(Enum<?> icon)` — Assert that the icon is the given `VaadinIcon` or `LumoIcon`, e.g. `assertIcon(VaadinIcon.CHECK)`, retrying until the timeout.
- `void assertIcon(String iconName)` — Assert the name of the icon, retrying until the timeout.
- `void assertNoIconName()` — Assert that the icon does not come from an icon set (an SVG source or a font icon), retrying until the timeout.
- `String getSrc()` — Get the source of a standalone SVG icon, as set on the component: a URL or a `data:image/svg+xml` string.
- `void assertSrc(String src)` — Assert the source of a standalone SVG icon, retrying until the timeout.

### IntegerFieldElement  `<vaadin-integer-field>`

PlaywrightElement for `<vaadin-integer-field>`.

**Extends:** AbstractNumberFieldElement  
**Implements:** Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-integer-field"`

**Constructors:**

- `IntegerFieldElement(Locator locator)` — Creates a new `IntegerFieldElement`.

**Static factory methods:**

- `IntegerFieldElement getByLabel(Page page, String label)` — Get the `IntegerFieldElement` whose visible label is exactly `label`, searching the entire page.
- `IntegerFieldElement getByLabelContaining(Page page, String text)` — Get the `IntegerFieldElement` whose visible label contains `text`, searching the entire page.
- `IntegerFieldElement getByLabel(Locator locator, String label)` — Get the `IntegerFieldElement` whose visible label is exactly `label`, scoped to the given locator.
- `IntegerFieldElement getByLabelContaining(Locator locator, String text)` — Get the `IntegerFieldElement` whose visible label contains `text`, scoped to the given locator.
- `IntegerFieldElement getById(Page page, String id)` — Get an `IntegerFieldElement` by its `id`, searching the entire page.
- `IntegerFieldElement getById(Locator locator, String id)` — Get an `IntegerFieldElement` by its `id`, scoped to the given locator.
- `IntegerFieldElement getByTestId(Page page, String testId)` — Get an `IntegerFieldElement` by its test id, searching the entire page.
- `IntegerFieldElement getByTestId(Locator locator, String testId)` — Get an `IntegerFieldElement` by its test id, scoped to the given locator.

**Methods:**

- `Integer getStep()` — Get the current `step` value.
- `void setStep(int step)` — Set the `step` value.
- `void assertStep(Integer step)` — Assert that the `step` attribute matches the expected value.
- `Integer getMin()` — Get the current `min` value.
- `void setMin(int min)` — Set the `min` value.
- `void assertMin(Integer min)` — Assert that the `min` attribute matches the expected value, retrying until the timeout.
- `Integer getMax()` — Get the current `max` value.
- `void setMax(int max)` — Set the `max` value.
- `void assertMax(Integer max)` — Assert that the `max` attribute matches the expected value, retrying until the timeout.
- `void setValue(Integer value)` — Set the value as a number, typed in its plain decimal form.
- `Integer getValueAsInteger()` — Get the current value as a number.
- `void assertValue(Integer expected)` — Assert the value as a number.

### ListBoxElement  `<vaadin-list-box>`

PlaywrightElement for `<vaadin-list-box>`.

**Extends:** VaadinElement  
**Implements:** HasAriaLabelElement, HasStyleElement, HasTooltipElement, HasDisabledAttributeElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-list-box"`, `String FIELD_ITEM_TAG_NAME = "vaadin-item"`, `String MULTIPLE_ATTRIBUTE = "multiple"`

**Constructors:**

- `ListBoxElement(Locator locator)` — Create a new `ListBoxElement`.

**Static factory methods:**

- `ListBoxElement getByLabel(Page page, String label)` *(deprecated)* — Get the `ListBoxElement` by its accessible name (ARIA role `listbox`), searching the entire page.
- `ListBoxElement getByLabelContaining(Page page, String text)` *(deprecated)* — Get the `ListBoxElement` whose accessible name (ARIA role `listbox`) contains `text`, searching the entire page.
- `ListBoxElement getById(Page page, String id)` — Get a `ListBoxElement` by its `id`, searching the entire page.
- `ListBoxElement getById(Locator locator, String id)` — Get a `ListBoxElement` by its `id`, scoped to the given locator.
- `ListBoxElement getByTestId(Page page, String testId)` — Get a `ListBoxElement` by its test id, searching the entire page.
- `ListBoxElement getByTestId(Locator locator, String testId)` — Get a `ListBoxElement` by its test id, scoped to the given locator.

**Methods:**

- `void selectItem(String item)` — Select the item based on its text.
- `void deselectItem(String item)` — Deselect the item based on its text.
- `void toggleItem(String item)` — Click the item based on its text, as a user does: in multiple mode this toggles its selection; in single mode it selects the item.
- `boolean isSelected(String item)` — Whether the item is selected, read from its `selected` attribute without waiting.
- `void assertItemSelected(String item)` — Assert that the item is selected, retrying until the timeout.
- `void assertItemNotSelected(String item)` — Assert that the item is not selected, retrying until the timeout.
- `String getSingleSelectedValue()` — Get the selected value for single-select list boxes.
- `List<String> getSelectedValue()` — Get all selected values for multi-select list boxes.
- `void assertSelectedValue(String... expected)` — Assert that the selected values match the expected labels.
- `void assertItemEnabled(String item)` — Assert that a specific item is enabled.
- `void assertItemDisabled(String item)` — Assert that a specific item is disabled.
- `boolean isMultiple()`
- `void assertMultiple()` — Assert that multiple selection is enabled.
- `void assertSingle()` — Assert that single selection mode is enabled.

### LoginFormElement  `<vaadin-login-form>`

PlaywrightElement for `<vaadin-login-form>`.

**Extends:** AbstractLoginElement  
**Implements:** Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-login-form"`

**Constructors:**

- `LoginFormElement(Locator locator)` — Creates a new `LoginFormElement`.

**Static factory methods:**

- `LoginFormElement get(Page page)` — Get the first `LoginFormElement` on the page.
- `LoginFormElement get(Locator locator)` — Get the first `LoginFormElement` within a scope.
- `LoginFormElement getById(Page page, String id)` — Get a `LoginFormElement` by its `id`, searching the entire page.
- `LoginFormElement getById(Locator locator, String id)` — Get a `LoginFormElement` by its `id`, scoped to the given locator.
- `LoginFormElement getByTestId(Page page, String testId)` — Get a `LoginFormElement` by its test id, searching the entire page.
- `LoginFormElement getByTestId(Locator locator, String testId)` — Get a `LoginFormElement` by its test id, scoped to the given locator.

### LoginOverlayElement  `<vaadin-login-overlay>`

PlaywrightElement for `<vaadin-login-overlay>`.

**Extends:** AbstractLoginElement  
**Implements:** Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-login-overlay"`, `String OVERLAY_TAG_NAME = "vaadin-login-overlay-wrapper"`

**Constructors:**

- `LoginOverlayElement(Page page)` — Create a `LoginOverlayElement` by resolving the overlay with its ARIA role.
- `LoginOverlayElement(Locator locator)` — Creates a new `LoginOverlayElement`.

**Static factory methods:**

- `LoginOverlayElement get(Page page)` — Get the first `LoginOverlayElement` on the page.
- `LoginOverlayElement getByTitle(Page page, String title)` — Get a `LoginOverlayElement` by its application title, which is the overlay's accessible name.
- `LoginOverlayElement getById(Page page, String id)` — Get a `LoginOverlayElement` by its `id`, searching the entire page.
- `LoginOverlayElement getById(Locator locator, String id)` — Get a `LoginOverlayElement` by its `id`, scoped to the given locator.
- `LoginOverlayElement getByTestId(Page page, String testId)` — Get a `LoginOverlayElement` by its test id, searching the entire page.
- `LoginOverlayElement getByTestId(Locator locator, String testId)` — Get a `LoginOverlayElement` by its test id, scoped to the given locator.

**Methods:**

- `Locator getOverlayLocator()` — Locator for the overlay rendered in the component's shadow DOM.
- `boolean isOpen()` — Whether the overlay is open (visible).
- `void assertOpen()` — Assert that the overlay is open.
- `void assertClosed()` — Assert that the overlay is closed (its content is no longer visible).
- `boolean isVisible()` — Whether the overlay (its content) is visible.
- `void assertVisible()` — Assert that the overlay content is visible.
- `void assertHidden()` — Assert that the overlay content is hidden.
- `Locator getHeaderTitleLocator()` — Locator for the application title shown in the branding area.
- `void assertHeaderTitle(String title)` — Assert that the application title matches the expected text.
- `Locator getDescriptionLocator()` — Locator for the application description shown in the branding area.
- `void assertDescription(String description)` — Assert that the application description matches the expected text.

### MarkdownElement  `<vaadin-markdown>`

PlaywrightElement for `<vaadin-markdown>`.

**Extends:** VaadinElement  
**Implements:** HasThemeElement, HasStyleElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-markdown"`

**Constructors:**

- `MarkdownElement(Locator locator)` — Create a new `MarkdownElement`.

**Static factory methods:**

- `MarkdownElement get(Page page)` — Get the first `<vaadin-markdown>` on the page.
- `MarkdownElement get(Locator locator)` — Get the first `<vaadin-markdown>` within a locator scope.
- `MarkdownElement getById(Page page, String id)` — Get a `MarkdownElement` by its `id`, searching the entire page.
- `MarkdownElement getById(Locator locator, String id)` — Get a `MarkdownElement` by its `id`, scoped to the given locator.
- `MarkdownElement getByTestId(Page page, String testId)` — Get a `MarkdownElement` by its test id, searching the entire page.
- `MarkdownElement getByTestId(Locator locator, String testId)` — Get a `MarkdownElement` by its test id, scoped to the given locator.

**Methods:**

- `Locator getRenderedLocator()` — Locator for the root of the rendered Markdown output.
- `String getText()` — Get the text of the rendered Markdown, with leading and trailing whitespace removed.
- `void assertContainsText(String expected)` — Assert that the rendered Markdown contains the given text.
- `void assertText(String expected)` — Assert the full text of the rendered Markdown.
- `Locator getHeadings()` — Locator for every rendered heading (`h1`–`h6`), in document order.
- `Locator getHeadings(int level)` — Locator for the rendered headings of a single level, in document order.
- `Locator getHeading(int index)` — Locator for the rendered heading at the given index.
- `void assertHeadingCount(int count)` — Assert that the rendered output contains exactly the expected number of headings.
- `void assertHeading(int index, String expected)` — Assert the text of the rendered heading at the given index.
- `Locator getLinks()` — Locator for every rendered link, in document order.
- `Locator getLink(String text)` — Locator for the rendered link with the given accessible name.
- `void assertLinkCount(int count)` — Assert that the rendered output contains exactly the expected number of links.
- `void assertLink(String text, String href)` — Assert that the rendered link with the given text points to the given target.
- `Locator getCodeBlocks()` — Locator for every rendered fenced or indented code block, in document order.
- `Locator getCodeBlock(int index)` — Locator for the rendered code block at the given index.
- `void assertCodeBlockCount(int count)` — Assert that the rendered output contains exactly the expected number of code blocks.
- `void assertCodeBlock(int index, String expected)` — Assert the text of the rendered code block at the given index.
- `void assertCodeBlockLanguage(int index, String language)` — Assert the language of the rendered code block at the given index.

### MasterDetailLayoutElement  `<vaadin-master-detail-layout>`

PlaywrightElement for `vaadin-master-detail-layout`.

**Extends:** VaadinElement  
**Implements:** HasStyleElement, HasThemeElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-master-detail-layout"`, `String ORIENTATION_HORIZONTAL = "horizontal"`, `String ORIENTATION_VERTICAL = "vertical"`, `String OVERLAY_CONTAINMENT_LAYOUT = "layout"`, `String OVERLAY_CONTAINMENT_PAGE = "page"`

**Constructors:**

- `MasterDetailLayoutElement(Locator locator)` — Create a new `MasterDetailLayoutElement`.

**Static factory methods:**

- `MasterDetailLayoutElement get(Page page)` — Get the first `<vaadin-master-detail-layout>` on the page.
- `MasterDetailLayoutElement get(Locator locator)` — Get the first `<vaadin-master-detail-layout>` within a locator scope.
- `MasterDetailLayoutElement getById(Page page, String id)` — Get a `MasterDetailLayoutElement` by its `id`, searching the entire page.
- `MasterDetailLayoutElement getById(Locator locator, String id)` — Get a `MasterDetailLayoutElement` by its `id`, scoped to the given locator.
- `MasterDetailLayoutElement getByTestId(Page page, String testId)` — Get a `MasterDetailLayoutElement` by its test id, searching the entire page.
- `MasterDetailLayoutElement getByTestId(Locator locator, String testId)` — Get a `MasterDetailLayoutElement` by its test id, scoped to the given locator.

**Methods:**

- `Locator getMasterLocator()` — Locator for the component in the master area.
- `Locator getDetailLocator()` — Locator for the component in the detail area.
- `Locator getDetailPlaceholderLocator()` — Locator for the component in the detail placeholder area.
- `Locator getBackdropLocator()` — Locator for the backdrop shown behind the detail in overlay mode.
- `boolean hasDetail()` — Whether the detail is open, read once.
- `void assertDetailOpen()` — Assert that the detail is open.
- `void assertDetailClosed()` — Assert that the detail is closed, waiting for the closing animation.
- `boolean isOverlayMode()` — Whether the layout is in overlay mode, read once: the detail does not fit next to the master area, or the application forces the overlay.
- `void assertOverlayMode()` — Assert that the layout is in overlay mode.
- `void assertNotOverlayMode()` — Assert that the layout is not in overlay mode.
- `String getOverlayContainment()` — Get what the detail covers in overlay mode.
- `void assertOverlayContainment(String overlayContainment)` — Assert what the detail covers in overlay mode.
- `void clickBackdrop()` — Click the backdrop, beside the detail.
- `void pressEscape()` — Press `Escape` on the focused element.
- `String getOrientation()` — Get the current orientation.
- `void assertOrientation(String orientation)` — Assert the orientation of the layout.

### MenuBarElement  `<vaadin-menu-bar>`

PlaywrightElement for `<vaadin-menu-bar>`.

**Extends:** VaadinElement  
**Implements:** HasThemeElement, HasStyleElement, HasAriaLabelElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-menu-bar"`

**Constructors:**

- `MenuBarElement(Page page)` — Create a `MenuBarElement` from the page.
- `MenuBarElement(Locator locator)` — Create a `MenuBarElement` from an existing locator.

**Static factory methods:**

- `MenuBarElement getByLabel(Page page, String label)` *(deprecated)* — Get the `MenuBarElement` by its accessible name (ARIA role `menubar`), searching the entire page.
- `MenuBarElement getByLabelContaining(Page page, String text)` *(deprecated)* — Get the `MenuBarElement` whose accessible name (ARIA role `menubar`) contains `text`, searching the entire page.
- `MenuBarElement getById(Page page, String id)` — Get a `MenuBarElement` by its `id`, searching the entire page.
- `MenuBarElement getById(Locator locator, String id)` — Get a `MenuBarElement` by its `id`, scoped to the given locator.
- `MenuBarElement getByTestId(Page page, String testId)` — Get a `MenuBarElement` by its test id, searching the entire page.
- `MenuBarElement getByTestId(Locator locator, String testId)` — Get a `MenuBarElement` by its test id, scoped to the given locator.

**Methods:**

- `MenuBarElement unfoldingOverflow()` — Get a view of this menu bar that reaches collapsed items through the overflow menu automatically.
- `MenuItemElement getMenuItemElement(String name)` — Get a top-level item of this menu bar by its label.
- `List<String> getItemLabels()` — Get the labels of the top-level items, in display order: each item's own text, or its `aria-label` when it has no text.
- `List<String> getOverflowItemLabels()` — Get the labels of the top-level items that do not fit in the menu bar and are collapsed into its overflow menu ("More options"), in display order.
- `MenuElement openOverflowMenu()` — Open the overflow menu ("More options") that holds the items the menu bar has no room for, and return it.
- `MenuElement openSubMenu(String name)` — Click a top-level item and return the sub-menu it opens.
- `void close()` — Close every open sub-menu of this menu bar and wait until they are gone.

### MenuElement  `<vaadin-menu-bar-list-box>`

PlaywrightElement for a menu bar sub-menu, the list `<vaadin-menu-bar-list-box>`.

**Extends:** VaadinElement  
**Implements:** HasThemeElement, HasStyleElement, HasAriaLabelElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-menu-bar-list-box"`

**Constructors:**

- `MenuElement(Page page)` — Create a `MenuElement` matching every menu bar list box on the page.
- `MenuElement(Locator locator)` — Create a `MenuElement` from an existing locator.

**Static factory methods:**

- `MenuElement getByLabel(Page page, String label)` *(deprecated)* — Get the `MenuElement` by its accessible name (ARIA role `menu`), searching the entire page.
- `MenuElement getByLabelContaining(Page page, String text)` *(deprecated)* — Get the `MenuElement` whose accessible name (ARIA role `menu`) contains `text`, searching the entire page.

**Methods:**

- `MenuItemElement getMenuItemElement(String name)` — Get an item of this menu by its label.
- `List<String> getItemLabels()` — Get the labels of this menu's items, in display order: each item's own text, or its `aria-label` when it has no text.
- `MenuElement openSubMenu(String name)` — Click an item of this menu and return the nested sub-menu it opens.

### MenuItemElement

PlaywrightElement for a menu bar item: a top-level `<vaadin-menu-bar-button>` or a sub-menu `<vaadin-menu-bar-item>`.

**Extends:** VaadinElement  
**Implements:** HasThemeElement, HasStyleElement, HasAriaLabelElement, HasEnabledElement, HasTooltipElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-menu-bar-button"`, `String SUB_MENU_ITEM_TAG_NAME = "vaadin-menu-bar-item"`, `String SELECTOR = …`

**Constructors:**

- `MenuItemElement(Locator locator)` — Create a `MenuItemElement` from an existing locator.

**Static factory methods:**

- `MenuItemElement getByLabel(Locator locator, String label)` *(deprecated)* — Get a menu item by its full accessible label within a scope.

**Methods:**

- `String getText()` — Get the component's own text, the text `withText(..)` finds it by: a slotted tooltip is left out.
- `void assertExpanded()` — Assert that the menu item is expanded (shows submenu).
- `void assertCollapsed()` — Assert that the menu item is collapsed.
- `void click()` — Click the item, then wait for the server round-trip it triggers; a top-level item collapsed into the overflow menu fails at once instead.
- `boolean isOverflowed()` — Whether this is a top-level item collapsed into the menu bar's overflow menu ("More options") because it does not fit: the menu bar keeps such a button in place but hides it with `visibility: hidden`.
- `void assertOverflowed()` — Assert that this top-level item is collapsed into the overflow menu, retrying until the menu bar has laid out its items.
- `void assertNotOverflowed()` — Assert that this item is shown in the menu bar itself, not collapsed into the overflow menu, retrying until the menu bar has laid out its items.
- `String getAccessibleName()` — Get the menu item's accessible name: its `aria-label` or `aria-labelledby` text when either attribute is set, otherwise its own text, without slotted children such as an icon or a tooltip — what `withAccessibleName` matches.
- `TooltipElement getTooltip()` — The tooltip of the menu bar, which all its items share.
- `String getTooltipText()` — The tooltip text set on this item, whether the tooltip is shown or not.
- `void assertTooltipHasText(String text)` — Assert the tooltip text set on this item, whether the tooltip is shown or not, retrying until the timeout.

### MessageInputElement  `<vaadin-message-input>`

PlaywrightElement for `<vaadin-message-input>`.

**Extends:** VaadinElement  
**Implements:** FocusableElement, HasEnabledElement, HasStyleElement, HasThemeElement, HasTooltipElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-message-input"`

**Constructors:**

- `MessageInputElement(Locator locator)` — Create a new `MessageInputElement`.

**Static factory methods:**

- `MessageInputElement get(Page page)` — Get the first `<vaadin-message-input>` on the page.
- `MessageInputElement get(Locator locator)` — Get the first `<vaadin-message-input>` within a locator scope.
- `MessageInputElement getById(Page page, String id)` — Get a `MessageInputElement` by its `id`, searching the entire page.
- `MessageInputElement getById(Locator locator, String id)` — Get a `MessageInputElement` by its `id`, scoped to the given locator.
- `MessageInputElement getByTestId(Page page, String testId)` — Get a `MessageInputElement` by its test id, searching the entire page.
- `MessageInputElement getByTestId(Locator locator, String testId)` — Get a `MessageInputElement` by its test id, scoped to the given locator.

**Methods:**

- `Locator getTextAreaLocator()` — Locator for the internal `<vaadin-text-area>`.
- `Locator getTextAreaInputLocator()` — Locator for the native textarea inside the text area (`slot="textarea"`).
- `Locator getSendButtonLocator()` — Locator for the internal send button (`<vaadin-message-input-button>`).
- `String getValue()` — Get the current text area value.
- `void setValue(String value)` — Set the message text by filling the internal textarea input.
- `void clear()` — Clear the text area.
- `void assertValue(String value)` — Assert that the text area input has the expected value.
- `void submit()` — Click the send button to submit the message.
- `void submitByEnter()` — Press Enter on the text area to submit the message.
- `void typeAndSubmit(String message)` — Set a message value and then click the send button.
- `void assertSendButtonVisible()` — Assert that the send button is visible.
- `void assertSendButtonHidden()` — Assert that the send button is hidden.
- `void assertSendButtonEnabled()` — Assert that the send button is enabled.
- `void assertSendButtonDisabled()` — Assert that the send button is disabled.
- `String getMessagePlaceholder()` — Get the placeholder text on the text area.
- `void assertMessagePlaceholder(String expected)` — Assert that the text area placeholder matches the expected text.
- `String getSendButtonText()` — Get the send button text content.
- `void assertSendButtonText(String expected)` — Assert that the send button text matches the expected text.

### MessageListElement  `<vaadin-message-list>`

PlaywrightElement for `<vaadin-message-list>`.

**Extends:** VaadinElement  
**Implements:** HasStyleElement, HasThemeElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-message-list"`, `String FIELD_MESSAGE_TAG_NAME = "vaadin-message"`

**Constructors:**

- `MessageListElement(Locator locator)` — Create a new `MessageListElement`.

**Static factory methods:**

- `MessageListElement get(Page page)` — Get the first `<vaadin-message-list>` on the page.
- `MessageListElement get(Locator locator)` — Get the first `<vaadin-message-list>` within a locator scope.
- `MessageListElement getById(Page page, String id)` — Get a `MessageListElement` by its `id`, searching the entire page.
- `MessageListElement getById(Locator locator, String id)` — Get a `MessageListElement` by its `id`, scoped to the given locator.
- `MessageListElement getByTestId(Page page, String testId)` — Get a `MessageListElement` by its test id, searching the entire page.
- `MessageListElement getByTestId(Locator locator, String testId)` — Get a `MessageListElement` by its test id, scoped to the given locator.

**Methods:**

- `Locator getMessages()` — Locator for all `<vaadin-message>` children.
- `Locator getMessage(int index)` — Locator for a single message by index.
- `Locator getMessageByUserName(String userName)` — Locator for the first message written by the given author.
- `String getMessageText(int index)` — Get the text content of the message at the given index.
- `String getMessageUserName(int index)` — Get the user name of the message at the given index.
- `String getMessageTime(int index)` — Get the time of the message at the given index.
- `void assertMessageCount(int count)` — Assert that the list contains exactly the expected number of messages.
- `void assertEmpty()` — Assert that the list contains no messages.
- `void assertMessageText(int index, String expected)` — Assert that the message at the given index has the expected text, retrying until the timeout (a message just added may not be rendered yet).
- `void assertMessageUserName(int index, String expected)` — Assert that the message at the given index has the expected user name, retrying until the timeout.
- `void assertMessageTime(int index, String expected)` — Assert that the message at the given index has the expected time, retrying until the timeout.

### MultiSelectComboBoxElement  `<vaadin-multi-select-combo-box>`

PlaywrightElement for `<vaadin-multi-select-combo-box>`.

**Extends:** VaadinElement  
**Implements:** FocusableElement, HasAriaLabelElement, HasAccessibleDescriptionElement, HasInputFieldElement, HasThemeElement, HasPlaceholderElement, HasEnabledElement, HasTooltipElement, HasValidationPropertiesElement, HasClearButtonElement, HasAllowedCharPatternElement, HasReadOnlyElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-multi-select-combo-box"`, `String FIELD_ITEM_TAG_NAME = "vaadin-multi-select-combo-box-item"`, `String FIELD_CHIP_TAG_NAME = "vaadin-multi-select-combo-box-chip"`

**Constructors:**

- `MultiSelectComboBoxElement(Locator locator)` — Create a new `MultiSelectComboBoxElement`.

**Static factory methods:**

- `MultiSelectComboBoxElement getByLabel(Page page, String label)` — Get the `MultiSelectComboBoxElement` whose visible label is exactly `label`, searching the entire page.
- `MultiSelectComboBoxElement getByLabelContaining(Page page, String text)` — Get the `MultiSelectComboBoxElement` whose visible label contains `text`, searching the entire page.
- `MultiSelectComboBoxElement getByLabel(Locator locator, String label)` — Get the `MultiSelectComboBoxElement` whose visible label is exactly `label`, scoped to the given locator.
- `MultiSelectComboBoxElement getByLabelContaining(Locator locator, String text)` — Get the `MultiSelectComboBoxElement` whose visible label contains `text`, scoped to the given locator.
- `MultiSelectComboBoxElement getById(Page page, String id)` — Get a `MultiSelectComboBoxElement` by its `id`, searching the entire page.
- `MultiSelectComboBoxElement getById(Locator locator, String id)` — Get a `MultiSelectComboBoxElement` by its `id`, scoped to the given locator.
- `MultiSelectComboBoxElement getByTestId(Page page, String testId)` — Get a `MultiSelectComboBoxElement` by its test id, searching the entire page.
- `MultiSelectComboBoxElement getByTestId(Locator locator, String testId)` — Get a `MultiSelectComboBoxElement` by its test id, scoped to the given locator.

**Methods:**

- `String getValue()` — Get the selected values as a comma-separated string from the `selectedItems` property.
- `void assertValue(String expected)` — Assert that the displayed value equals the expected string.
- `void selectItem(String item)` — Select an item by its visible label.
- `void deselectItem(String item)` — Deselect an item by its visible label.
- `void toggleItem(String item)` — Toggle an item by its visible label, as a user click does: a selected item becomes deselected and an unselected one selected.
- `void clear()` — Clear the selection as a user does: click the clear button when it is visible, otherwise deselect every selected item in the overlay and close it.
- `void selectItems(String... items)` — Select multiple items in sequence, leaving those already selected as they are (see `selectItem(String)`).
- `void deselectItems(String... items)` — Deselect multiple items in sequence, leaving those not selected as they are (see `deselectItem(String)`).
- `void filterAndSelectItem(String filter, String item)` — Type filter text into the input, then click the matching item, scrolling the overlay to it when the filter leaves more items than it renders.
- `void setFilter(String filter)` — Type into the input to trigger filtering.
- `String getFilter()` — Get the current filter value from the DOM property.
- `void open()` — Open the combo box overlay.
- `void close()` — Close the combo box overlay.
- `boolean isOpened()` — Whether the overlay is currently open.
- `void assertOpened()` — Assert that the combo box overlay is open.
- `void assertClosed()` — Assert that the combo box overlay is closed.
- `Locator getToggleButtonLocator()` — Locator for the toggle button part.
- `void clickToggleButton()` — Click the dropdown toggle button.
- `int getOverlayItemCount()` — Count visible overlay items.
- `void assertItemCount(int expected)` — Assert that the overlay contains exactly the expected number of items.
- `Locator getChipLocators()` — Get the locator for all non-overflow chips.
- `Locator getOverflowChipLocator()` — Get the locator for the overflow chip.
- `List<String> getSelectedItems()` — Get the labels of all currently selected items by reading the `selectedItems` property from the web component.
- `boolean isSelected(String item)` — Whether the item labelled `item` is selected, read from the `selectedItems` property: the overlay is not opened, so this works for an item the overlay has not rendered.
- `int getSelectedItemCount()` — Get the count of currently selected items from the `selectedItems` property.
- `void assertSelectedItems(String... expected)` — Assert that the selected item labels match the expected values, in any order: the selection holds exactly as many items as `expected` and contains each of them.
- `void assertItemSelected(String item)` — Assert that the item labelled `item` is selected, retrying until the timeout.
- `void assertItemNotSelected(String item)` — Assert that the item labelled `item` is not selected, retrying until the timeout.
- `void assertSelectedCount(int expected)` — Assert that the number of selected items matches.
- `List<String> getItemLabels()` — Get the labels of every item the drop-down offers for the current filter, in order, selected or not.
- `<T extends VaadinElement> T getOverlayItemComponent(String itemText, Class<T> type)` — Get a typed component element from an overlay item matching the given text.
- `<T extends VaadinElement> T getOverlayItemComponent(int index, Class<T> type)` — Get a typed component element from an overlay item at the given visible index.

### NotificationElement  `<vaadin-notification-card[slot]>`

PlaywrightElement for notification cards `<vaadin-notification-card>`.

**Extends:** VaadinElement  
**Implements:** HasThemeElement, HasStyleElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-notification-card"`

**Constructors:**

- `NotificationElement(Page page)` — Create a `NotificationElement` for the open notification on the page.
- `NotificationElement(Locator locator)` — Create a `NotificationElement` from an existing locator.

**Static factory methods:**

- `NotificationElement getByText(Page page, String text)` — Get an open notification by its text, matched case-insensitively as a substring.

**Methods:**

- `String getText()` — Get the component's own text, the text `withText(..)` finds it by: children assigned to a named slot are left out.
- `boolean isOpen()` — Whether the notification is open (visible).
- `void assertOpen()` — Assert that the notification is open.
- `void assertClosed()` — Assert that the notification is closed.
- `Locator getContentLocator()` — Locator for the notification content.
- `void assertContent(String content)` — Assert that the notification contains the given text.
- `String getAccessibleName()` — Get the notification's accessible name: its `aria-label` or `aria-labelledby` text when either attribute is set, otherwise its own text, without slotted children such as an icon or a tooltip — what `withAccessibleName` matches.

### NumberFieldElement  `<vaadin-number-field>`

PlaywrightElement for `<vaadin-number-field>`.

**Extends:** AbstractNumberFieldElement  
**Implements:** Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-number-field"`

**Constructors:**

- `NumberFieldElement(Locator locator)` — Creates a new `NumberFieldElement`.

**Static factory methods:**

- `NumberFieldElement getByLabel(Page page, String label)` — Get the `NumberFieldElement` whose visible label is exactly `label`, searching the entire page.
- `NumberFieldElement getByLabelContaining(Page page, String text)` — Get the `NumberFieldElement` whose visible label contains `text`, searching the entire page.
- `NumberFieldElement getByLabel(Locator locator, String label)` — Get the `NumberFieldElement` whose visible label is exactly `label`, scoped to the given locator.
- `NumberFieldElement getByLabelContaining(Locator locator, String text)` — Get the `NumberFieldElement` whose visible label contains `text`, scoped to the given locator.
- `NumberFieldElement getById(Page page, String id)` — Get a `NumberFieldElement` by its `id`, searching the entire page.
- `NumberFieldElement getById(Locator locator, String id)` — Get a `NumberFieldElement` by its `id`, scoped to the given locator.
- `NumberFieldElement getByTestId(Page page, String testId)` — Get a `NumberFieldElement` by its test id, searching the entire page.
- `NumberFieldElement getByTestId(Locator locator, String testId)` — Get a `NumberFieldElement` by its test id, scoped to the given locator.

**Methods:**

- `Double getStep()` — Get the current `step` value.
- `void setStep(double step)` — Set the `step` value.
- `void assertStep(Double step)` — Assert that the `step` attribute matches the expected value.
- `Double getMin()` — Get the current `min` value.
- `void setMin(double min)` — Set the `min` value.
- `void assertMin(Double min)` — Assert that the `min` attribute matches the expected value.
- `Double getMax()` — Get the current `max` value.
- `void setMax(double max)` — Set the `max` value.
- `void assertMax(Double max)` — Assert that the `max` attribute matches the expected value.
- `void setValue(Double value)` — Set the value as a number, typed the way a user would type it: a whole number without a fraction (`170`, not `170.0`) and no exponent.
- `Double getValueAsDouble()` — Get the current value as a number.
- `void assertValue(Double expected)` — Assert the value as a number, compared numerically: `2.5` matches the text `2.50`, and `0.0` matches `-0`.

### PasswordFieldElement  `<vaadin-password-field>`

PlaywrightElement for `<vaadin-password-field>`.

**Extends:** TextFieldElement  

**Constants:** `String FIELD_TAG_NAME = "vaadin-password-field"`

**Constructors:**

- `PasswordFieldElement(Locator locator)` — Create a new `PasswordFieldElement`.

**Static factory methods:**

- `PasswordFieldElement getByLabel(Page page, String label)` — Get the `PasswordFieldElement` whose visible label is exactly `label`, searching the entire page.
- `PasswordFieldElement getByLabelContaining(Page page, String text)` — Get the `PasswordFieldElement` whose visible label contains `text`, searching the entire page.
- `PasswordFieldElement getByLabel(Locator locator, String label)` — Get the `PasswordFieldElement` whose visible label is exactly `label`, scoped to the given locator.
- `PasswordFieldElement getByLabelContaining(Locator locator, String text)` — Get the `PasswordFieldElement` whose visible label contains `text`, scoped to the given locator.
- `PasswordFieldElement getById(Page page, String id)` — Get a `PasswordFieldElement` by its `id`, searching the entire page.
- `PasswordFieldElement getById(Locator locator, String id)` — Get a `PasswordFieldElement` by its `id`, scoped to the given locator.
- `PasswordFieldElement getByTestId(Page page, String testId)` — Get a `PasswordFieldElement` by its test id, searching the entire page.
- `PasswordFieldElement getByTestId(Locator locator, String testId)` — Get a `PasswordFieldElement` by its test id, scoped to the given locator.

### PopoverElement  `<vaadin-popover>`

PlaywrightElement for `<vaadin-popover>`.

**Extends:** VaadinElement  
**Implements:** HasThemeElement, HasStyleElement, HasAriaLabelElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-popover"`

**Constructors:**

- `PopoverElement(Page page)` — Create a `PopoverElement` by resolving the dialog with ARIA role.
- `PopoverElement(Locator locator)` — Create a `PopoverElement` from an existing locator.

**Static factory methods:**

- `PopoverElement getByLabel(Page page, String label)` *(deprecated)* — Get the `PopoverElement` by its accessible name (ARIA role `dialog`), searching the entire page.
- `PopoverElement getByLabelContaining(Page page, String text)` *(deprecated)* — Get the `PopoverElement` whose accessible name (ARIA role `dialog`) contains `text`, searching the entire page.
- `PopoverElement getById(Page page, String id)` — Get a `PopoverElement` by its `id`, searching the entire page.
- `PopoverElement getById(Locator locator, String id)` — Get a `PopoverElement` by its `id`, scoped to the given locator.
- `PopoverElement getByTestId(Page page, String testId)` — Get a `PopoverElement` by its test id, searching the entire page.
- `PopoverElement getByTestId(Locator locator, String testId)` — Get a `PopoverElement` by its test id, scoped to the given locator.

**Methods:**

- `boolean isOpen()` — Whether the popover is open (visible).
- `void assertOpen()` — Assert that the popover is open.
- `void assertClosed()` — Assert that the popover is closed (hidden).
- `Locator getContentLocator()` — Locator for the popover content.

### ProgressBarElement  `<vaadin-progress-bar>`

PlaywrightElement for `<vaadin-progress-bar>`.

**Extends:** VaadinElement  
**Implements:** HasThemeElement, HasStyleElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-progress-bar"`, `String INDETERMINATE_ATTRIBUTE = "indeterminate"`

**Constructors:**

- `ProgressBarElement(Locator locator)` — Create a `ProgressBarElement` from an existing locator.

**Static factory methods:**

- `ProgressBarElement getById(Page page, String id)` — Get a `ProgressBarElement` by its `id`, searching the entire page.
- `ProgressBarElement getById(Locator locator, String id)` — Get a `ProgressBarElement` by its `id`, scoped to the given locator.
- `ProgressBarElement getByTestId(Page page, String testId)` — Get a `ProgressBarElement` by its test id, searching the entire page.
- `ProgressBarElement getByTestId(Locator locator, String testId)` — Get a `ProgressBarElement` by its test id, scoped to the given locator.

**Methods:**

- `double getValue()` — Current numeric value parsed from `aria-valuenow`.
- `void setValue(double min)` — Set the progress bar `value`.
- `void assertValue(Double expected)` — Assert that the numeric value matches, retrying until the timeout.
- `Double getMin()` — Get the `min` value.
- `void setMin(double min)` — Set the `min` value.
- `void assertMin(double min)` — Assert that `min` matches the expected value.
- `Double getMax()` — Get the `max` value.
- `void setMax(double max)` — Set the `max` value.
- `void assertMax(double max)` — Assert that `max` matches the expected value.
- `boolean isIndeterminate()` — Whether the bar is indeterminate.
- `void assertIndeterminate()` — Assert indeterminate state.
- `void assertNotIndeterminate()` — Assert not indeterminate.
- `void setIndeterminate(boolean indeterminate)` — Set the indeterminate state.

### RadioButtonElement  `<vaadin-radio-button>`

PlaywrightElement for `<vaadin-radio-button>`.

**Extends:** VaadinElement  
**Implements:** FocusableElement, HasAriaLabelElement, HasCheckedElement, HasEnabledElement, HasHelperElement, HasStyleElement, HasLabelElement, HasValidationPropertiesElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-radio-button"`

**Constructors:**

- `RadioButtonElement(Locator locator)` — Create a new `RadioButtonElement`.

**Static factory methods:**

- `RadioButtonElement getByLabel(Page page, String label)` — Get the `RadioButtonElement` whose visible label is exactly `label`, searching the entire page.
- `RadioButtonElement getByLabelContaining(Page page, String text)` — Get the `RadioButtonElement` whose visible label contains `text`, searching the entire page.
- `RadioButtonElement getByLabel(Locator locator, String label)` — Get the `RadioButtonElement` whose visible label is exactly `label`, scoped to the given locator.
- `RadioButtonElement getByLabelContaining(Locator locator, String text)` — Get the `RadioButtonElement` whose visible label contains `text`, scoped to the given locator.
- `RadioButtonElement getById(Page page, String id)` — Get a `RadioButtonElement` by its `id`, searching the entire page.
- `RadioButtonElement getById(Locator locator, String id)` — Get a `RadioButtonElement` by its `id`, scoped to the given locator.
- `RadioButtonElement getByTestId(Page page, String testId)` — Get a `RadioButtonElement` by its test id, searching the entire page.
- `RadioButtonElement getByTestId(Locator locator, String testId)` — Get a `RadioButtonElement` by its test id, scoped to the given locator.

### RadioButtonGroupElement  `<vaadin-radio-group>`

PlaywrightElement for `<vaadin-radio-group>`.

**Extends:** VaadinElement  
**Implements:** HasLabelElement, HasAccessibleDescriptionElement, HasEnabledElement, HasHelperElement, HasValidationPropertiesElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-radio-group"`

**Constructors:**

- `RadioButtonGroupElement(Locator locator)` — Create a new `RadioButtonGroupElement`.

**Static factory methods:**

- `RadioButtonGroupElement getByLabel(Page page, String label)` — Get the `RadioButtonGroupElement` whose visible label is exactly `label`, searching the entire page.
- `RadioButtonGroupElement getByLabelContaining(Page page, String text)` — Get the `RadioButtonGroupElement` whose visible label contains `text`, searching the entire page.
- `RadioButtonGroupElement getByLabel(Locator locator, String label)` — Get the `RadioButtonGroupElement` whose visible label is exactly `label`, scoped to the given locator.
- `RadioButtonGroupElement getByLabelContaining(Locator locator, String text)` — Get the `RadioButtonGroupElement` whose visible label contains `text`, scoped to the given locator.
- `RadioButtonGroupElement getById(Page page, String id)` — Get a `RadioButtonGroupElement` by its `id`, searching the entire page.
- `RadioButtonGroupElement getById(Locator locator, String id)` — Get a `RadioButtonGroupElement` by its `id`, scoped to the given locator.
- `RadioButtonGroupElement getByTestId(Page page, String testId)` — Get a `RadioButtonGroupElement` by its test id, searching the entire page.
- `RadioButtonGroupElement getByTestId(Locator locator, String testId)` — Get a `RadioButtonGroupElement` by its test id, scoped to the given locator.

**Methods:**

- `void selectByLabel(String label)` — Select a radio by its label text.
- `void selectByValue(String value)` — Select a radio by its value.
- `RadioButtonElement getRadioButtonByLabel(String label)` — Get a radio button of this group by its visible label.
- `void setValue(String value)` — Set the selected value by label.
- `void assertValue(String value)` — Assert the selected value by label.
- `List<String> getItemLabels()` — Get the labels of all radio buttons in the group, in order: the text the user sees, which for Flow is the item label, not the item key held in `value`.
- `String getSelectedLabel()` — Get the label of the selected radio button.
- `void assertSelectedLabel(String label)` — Assert the label of the selected radio button.

### ScrollerElement  `<vaadin-scroller>`

PlaywrightElement for `vaadin-scroller`.

**Extends:** VaadinElement  
**Implements:** FocusableElement, HasStyleElement, HasThemeElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-scroller"`

**Constructors:**

- `ScrollerElement(Locator locator)` — Create a new `ScrollerElement`.

**Static factory methods:**

- `ScrollerElement get(Page page)` — Get the first `<vaadin-scroller>` on the page.
- `ScrollerElement get(Locator locator)` — Get the first `<vaadin-scroller>` within a locator scope.
- `ScrollerElement getById(Page page, String id)` — Get a `ScrollerElement` by its `id`, searching the entire page.
- `ScrollerElement getById(Locator locator, String id)` — Get a `ScrollerElement` by its `id`, scoped to the given locator.
- `ScrollerElement getByTestId(Page page, String testId)` — Get a `ScrollerElement` by its test id, searching the entire page.
- `ScrollerElement getByTestId(Locator locator, String testId)` — Get a `ScrollerElement` by its test id, scoped to the given locator.

**Methods:**

- `Locator getContentLocator()` — Locator for the scrolled content: the component set with Flow's `Scroller.setContent(..)`.
- `void scrollTo(int x, int y)` — Scroll to a position at once, without animation, then wait for the server round-trip a scroll listener may trigger.
- `void scrollToTop()` — Scroll to the top, keeping the horizontal position.
- `void scrollToBottom()` — Scroll to the bottom, keeping the horizontal position.
- `int getScrollTop()` — Get the vertical scroll position.
- `int getScrollLeft()` — Get the horizontal scroll position.
- `void assertScrollTop(int expected)` — Assert the vertical scroll position, retrying until it matches or the timeout expires.
- `void assertScrollLeft(int expected)` — Assert the horizontal scroll position, retrying until it matches or the timeout expires.
- `boolean isScrolledToBottom()` — Whether the end of the content is reached, to a pixel.
- `void assertScrolledToBottom()` — Assert that the end of the content is reached, retrying until it is or the timeout expires.
- `void assertNotScrolledToBottom()` — Assert that there is content left to scroll down to, retrying until there is or the timeout expires.
- `ScrollDirection getScrollDirection()` — Get the directions the user can scroll in.
- `void assertScrollDirection(ScrollDirection expected)` — Assert the directions the user can scroll in.

#### ScrollerElement.ScrollDirection

The directions a scroller lets the user scroll in, named as in Flow's `Scroller.ScrollDirection`.


### SelectElement  `<vaadin-select>`

PlaywrightElement for `<vaadin-select>`.

**Extends:** VaadinElement  
**Implements:** FocusableElement, HasAriaLabelElement, HasAccessibleDescriptionElement, HasInputFieldElement, HasPrefixElement, HasThemeElement, HasPlaceholderElement, HasEnabledElement, HasTooltipElement, HasValidationPropertiesElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-select"`, `String FIELD_ITEM_TAG_NAME = "vaadin-select-item"`, `String FIELD_OVERLAY_TAG_NAME = "vaadin-select-list-box"`

**Constructors:**

- `SelectElement(Locator locator)` — Create a new `SelectElement`.

**Static factory methods:**

- `SelectElement getByLabel(Page page, String label)` — Get the `SelectElement` whose visible label is exactly `label`, searching the entire page.
- `SelectElement getByLabelContaining(Page page, String text)` — Get the `SelectElement` whose visible label contains `text`, searching the entire page.
- `SelectElement getByLabel(Locator locator, String label)` — Get the `SelectElement` whose visible label is exactly `label`, scoped to the given locator.
- `SelectElement getByLabelContaining(Locator locator, String text)` — Get the `SelectElement` whose visible label contains `text`, scoped to the given locator.
- `SelectElement getById(Page page, String id)` — Get a `SelectElement` by its `id`, searching the entire page.
- `SelectElement getById(Locator locator, String id)` — Get a `SelectElement` by its `id`, scoped to the given locator.
- `SelectElement getByTestId(Page page, String testId)` — Get a `SelectElement` by its test id, searching the entire page.
- `SelectElement getByTestId(Locator locator, String testId)` — Get a `SelectElement` by its test id, scoped to the given locator.

**Methods:**

- `void selectItem(String item)` — Select an item by its visible label.
- `String getValue()` — Get the selected value label for single-select.
- `Locator getAriaLabelLocator()` — The value button, which carries the `aria-label` from Vaadin 25.4 on.
- `String getAriaLabel()` — Read the accessible name set with `setAriaLabel(..)`: the value button's `aria-label` (Vaadin 25.4+), else the text of the screen-reader-only `sr-label` (up to 25.3).
- `void assertAriaLabel(String ariaLabel)` — Assert the accessible name set with `setAriaLabel(..)`, read as `getAriaLabel()` does, retrying until it matches.
- `void assertPlaceholder(String placeholder)` — Assert the placeholder shown by the value button.
- `void assertValue(String expected)` — Assert the selected value label equals the expected string.

### SideNavigationElement  `<vaadin-side-nav>`

PlaywrightElement for `<vaadin-side-nav>`.

**Extends:** VaadinElement  
**Implements:** HasLabelElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-side-nav"`

**Constructors:**

- `SideNavigationElement(Locator locator)` — Create a new `SideNavigationElement`.

**Static factory methods:**

- `SideNavigationElement getByLabel(Page page, String label)` — Get the `SideNavigationElement` whose visible label is exactly `label`, searching the entire page.
- `SideNavigationElement getByLabelContaining(Page page, String text)` — Get the `SideNavigationElement` whose visible label contains `text`, searching the entire page.
- `SideNavigationElement getByLabel(Locator locator, String label)` — Get the `SideNavigationElement` whose visible label is exactly `label`, scoped to the given locator.
- `SideNavigationElement getByLabelContaining(Locator locator, String text)` — Get the `SideNavigationElement` whose visible label contains `text`, scoped to the given locator.
- `SideNavigationElement getById(Page page, String id)` — Get a `SideNavigationElement` by its `id`, searching the entire page.
- `SideNavigationElement getById(Locator locator, String id)` — Get a `SideNavigationElement` by its `id`, scoped to the given locator.
- `SideNavigationElement getByTestId(Page page, String testId)` — Get a `SideNavigationElement` by its test id, searching the entire page.
- `SideNavigationElement getByTestId(Locator locator, String testId)` — Get a `SideNavigationElement` by its test id, scoped to the given locator.

**Methods:**

- `boolean isCollapsed()` — Checks if the side nav is collapsed.
- `void assertCollapsed()` — Asserts that the side nav is collapsed.
- `void assertExpanded()` — Asserts that the side nav is expanded.
- `void assertCollapsible()` — Asserts that the side nav is collapsible.
- `void assertNotCollapsible()` — Asserts that the side nav is not collapsible.
- `SideNavigationItemElement getItem(String label)` — Gets a `SideNavigationItemElement` by its label text, at any nesting depth.
- `void clickItem(String label)` — Clicks an item by its label.
- `void toggle()` — Collapse or expand the whole side nav by clicking its label.

### SideNavigationItemElement  `<vaadin-side-nav-item>`

PlaywrightElement for `<vaadin-side-nav-item>`.

**Extends:** VaadinElement  
**Implements:** HasDisabledAttributeElement, HasPrefixElement, HasSuffixElement, HasLabelElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-side-nav-item"`

**Constructors:**

- `SideNavigationItemElement(Locator locator)` — Create a new `SideNavigationItemElement`.

**Static factory methods:**

- `SideNavigationItemElement getByLabel(Page page, String label)` — Get the `SideNavigationItemElement` whose visible label is exactly `label`, searching the entire page.
- `SideNavigationItemElement getByLabelContaining(Page page, String text)` — Get the `SideNavigationItemElement` whose visible label contains `text`, searching the entire page.
- `SideNavigationItemElement getByLabel(Locator locator, String label)` — Get the `SideNavigationItemElement` whose visible label is exactly `label`, scoped to the given locator.
- `SideNavigationItemElement getByLabelContaining(Locator locator, String text)` — Get the `SideNavigationItemElement` whose visible label contains `text`, scoped to the given locator.
- `SideNavigationItemElement getById(Page page, String id)` — Get a `SideNavigationItemElement` by its `id`, searching the entire page.
- `SideNavigationItemElement getById(Locator locator, String id)` — Get a `SideNavigationItemElement` by its `id`, scoped to the given locator.
- `SideNavigationItemElement getByTestId(Page page, String testId)` — Get a `SideNavigationItemElement` by its test id, searching the entire page.
- `SideNavigationItemElement getByTestId(Locator locator, String testId)` — Get a `SideNavigationItemElement` by its test id, scoped to the given locator.

**Methods:**

- `boolean isExpanded()` — Checks if the item is expanded.
- `void assertExpanded()` — Asserts that the item is expanded.
- `void assertCollapsed()` — Asserts that the item is collapsed.
- `void assertCurrent()` — Asserts that the item is current.
- `void assertNotCurrent()` — Asserts that the item is not current.
- `void toggle()` — Toggles the expansion state of the item.
- `void navigate()` — Navigate to the item's path by clicking its link.

### SliderElement  `<vaadin-slider>`

PlaywrightElement for `<vaadin-slider>` (the Flow `IntegerSlider` and `DecimalSlider` components).

**Extends:** VaadinElement  
**Implements:** HasLabelElement, HasAccessibleDescriptionElement, HasHelperElement, HasEnabledElement, HasReadOnlyElement, FocusableElement, HasThemeElement, HasStyleElement, HasTooltipElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-slider"`

**Constructors:**

- `SliderElement(Locator locator)` — Creates a new `SliderElement`.

**Static factory methods:**

- `SliderElement getByLabel(Page page, String label)` — Get the `SliderElement` whose visible label is exactly `label`, searching the entire page.
- `SliderElement getByLabelContaining(Page page, String text)` — Get the `SliderElement` whose visible label contains `text`, searching the entire page.
- `SliderElement getByLabel(Locator locator, String label)` — Get the `SliderElement` whose visible label is exactly `label`, scoped to the given locator.
- `SliderElement getByLabelContaining(Locator locator, String text)` — Get the `SliderElement` whose visible label contains `text`, scoped to the given locator.
- `SliderElement getById(Page page, String id)` — Get a `SliderElement` by its `id`, searching the entire page.
- `SliderElement getById(Locator locator, String id)` — Get a `SliderElement` by its `id`, scoped to the given locator.
- `SliderElement getByTestId(Page page, String testId)` — Get a `SliderElement` by its test id, searching the entire page.
- `SliderElement getByTestId(Locator locator, String testId)` — Get a `SliderElement` by its test id, scoped to the given locator.

**Methods:**

- `Locator getInputLocator()` — Locator for the native range input rendered in the slider's light DOM.
- `Locator getFocusLocator()` — Focus lives on the native range input, not on the component root.
- `Locator getEnabledLocator()` — The disabled state is carried by the native range input; the component root only mirrors it with an attribute.
- `double getValue()` — Get the current value.
- `void setValue(double value)` — Set the value.
- `void assertValue(double value)` — Assert that the value matches the expected one.
- `Double getMin()` — Get the `min` constraint.
- `void assertMin(double min)` — Assert that the `min` constraint matches the expected value.
- `Double getMax()` — Get the `max` constraint.
- `void assertMax(double max)` — Assert that the `max` constraint matches the expected value.
- `Double getStep()` — Get the `step` constraint.
- `void assertStep(double step)` — Assert that the `step` constraint matches the expected value.
- `void increment()` — Increase the value by one step, as pressing the right arrow key does.
- `void increment(int steps)` — Increase the value by the given number of steps.
- `void decrement()` — Decrease the value by one step, as pressing the left arrow key does.
- `void decrement(int steps)` — Decrease the value by the given number of steps.
- `void moveToMin()` — Move the value to `min`, as pressing the `Home` key does.
- `void moveToMax()` — Move the value to `max`, as pressing the `End` key does.

### SplitLayoutElement  `<vaadin-split-layout>`

PlaywrightElement for `vaadin-split-layout`.

**Extends:** VaadinElement  
**Implements:** FocusableElement, HasStyleElement, HasThemeElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-split-layout"`

**Constructors:**

- `SplitLayoutElement(Locator locator)` — Create a new `SplitLayoutElement`.

**Static factory methods:**

- `SplitLayoutElement get(Page page)` — Get the first `<vaadin-split-layout>` on the page.
- `SplitLayoutElement get(Locator locator)` — Get the first `<vaadin-split-layout>` within a locator scope.
- `SplitLayoutElement getById(Page page, String id)` — Get a `SplitLayoutElement` by its `id`, searching the entire page.
- `SplitLayoutElement getById(Locator locator, String id)` — Get a `SplitLayoutElement` by its `id`, scoped to the given locator.
- `SplitLayoutElement getByTestId(Page page, String testId)` — Get a `SplitLayoutElement` by its test id, searching the entire page.
- `SplitLayoutElement getByTestId(Locator locator, String testId)` — Get a `SplitLayoutElement` by its test id, scoped to the given locator.

**Methods:**

- `Locator getPrimaryLocator()` — Locator for the primary content (slot="primary").
- `Locator getSecondaryLocator()` — Locator for the secondary content (slot="secondary").
- `Locator getHandleLocator()` — Locator for the splitter handle (shadow part="handle").
- `Locator getSplitterLocator()` — Locator for this layout's own splitter (shadow part="splitter"), the element that takes the focus and the arrow keys from Vaadin 25.3 on.
- `Locator getFocusLocator()` — Focus lives on the splitter.
- `void assertVertical()` — Assert that the layout orientation is vertical.
- `void assertHorizontal()` — Assert that the layout orientation is horizontal.
- `void dragSplitterBy(double deltaX, double deltaY)` — Drag the splitter by a delta offset in pixels.
- `void resizeWithKeyboard(int steps)` — Focus the splitter and move it with the arrow keys, as a keyboard user does (Vaadin 25.3+).

### SwitchElement  `<vaadin-switch>`

PlaywrightElement for `<vaadin-switch>`.

**Extends:** VaadinElement  
**Implements:** FocusableElement, HasAriaLabelElement, HasAccessibleDescriptionElement, HasCheckedElement, HasEnabledElement, HasHelperElement, HasStyleElement, HasLabelElement, HasValidationPropertiesElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-switch"`

**Constructors:**

- `SwitchElement(Locator locator)` — Create a new `SwitchElement`.

**Static factory methods:**

- `SwitchElement getByLabel(Page page, String label)` — Get the `SwitchElement` whose visible label is exactly `label`, searching the entire page.
- `SwitchElement getByLabelContaining(Page page, String text)` — Get the `SwitchElement` whose visible label contains `text`, searching the entire page.
- `SwitchElement getByLabel(Locator locator, String label)` — Get the `SwitchElement` whose visible label is exactly `label`, scoped to the given locator.
- `SwitchElement getByLabelContaining(Locator locator, String text)` — Get the `SwitchElement` whose visible label contains `text`, scoped to the given locator.
- `SwitchElement getById(Page page, String id)` — Get a `SwitchElement` by its `id`, searching the entire page.
- `SwitchElement getById(Locator locator, String id)` — Get a `SwitchElement` by its `id`, scoped to the given locator.
- `SwitchElement getByTestId(Page page, String testId)` — Get a `SwitchElement` by its test id, searching the entire page.
- `SwitchElement getByTestId(Locator locator, String testId)` — Get a `SwitchElement` by its test id, scoped to the given locator.

### TabElement  `<vaadin-tab>`

PlaywrightElement for tabs `<vaadin-tab>`.

**Extends:** VaadinElement  
**Implements:** HasEnabledElement, Findable  

**Constants:** `String FIELD_PARENT_TAG_NAME = "vaadin-tabs"`, `String FIELD_TAG_NAME = "vaadin-tab"`

**Constructors:**

- `TabElement(Locator locator)` — Create a `TabElement` from an existing locator.

**Static factory methods:**

- `TabElement getTabByText(Locator locator, String summary)` — Get a tab by its full visible text within a scope.
- `TabElement getSelectedTab(Locator locator)` — Get the currently selected tab within a scope.
- `TabElement getById(Page page, String id)` — Get a `TabElement` by its `id`, searching the entire page.
- `TabElement getById(Locator locator, String id)` — Get a `TabElement` by its `id`, scoped to the given locator.
- `TabElement getByTestId(Page page, String testId)` — Get a `TabElement` by its test id, searching the entire page.
- `TabElement getByTestId(Locator locator, String testId)` — Get a `TabElement` by its test id, scoped to the given locator.

**Methods:**

- `String getText()` — Get the component's own text, the text `withText(..)` finds it by: a slotted tooltip is left out.
- `boolean isSelected()` — Whether the tab is currently selected.
- `void select()` — Select the tab by clicking it.
- `String getLabel()` — Get the tab label: the tab's own text, with whitespace collapsed and trimmed.
- `void assertSelected()` — Assert that the tab is selected.
- `void assertNotSelected()` — Assert that the tab is not selected.
- `String getAccessibleName()` — Get the tab's accessible name: its `aria-label` or `aria-labelledby` text when either attribute is set, otherwise its own text, without slotted children such as an icon or a tooltip — what `withAccessibleName` matches.

### TabSheetElement  `<vaadin-tabsheet>`

PlaywrightElement for `<vaadin-tabsheet>`.

**Extends:** VaadinElement  
**Implements:** Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-tabsheet"`

**Constructors:**

- `TabSheetElement(Locator locator)` — Create a `TabSheetElement` from an existing locator.

**Static factory methods:**

- `TabSheetElement get(Page page)` — Get the first `<vaadin-tabsheet>` on the page.
- `TabSheetElement get(Locator locator)` — Get the first `<vaadin-tabsheet>` within a locator scope.
- `TabSheetElement getById(Page page, String id)` — Get a `TabSheetElement` by its `id`, searching the entire page.
- `TabSheetElement getById(Locator locator, String id)` — Get a `TabSheetElement` by its `id`, scoped to the given locator.
- `TabSheetElement getByTestId(Page page, String testId)` — Get a `TabSheetElement` by its test id, searching the entire page.
- `TabSheetElement getByTestId(Locator locator, String testId)` — Get a `TabSheetElement` by its test id, scoped to the given locator.

**Methods:**

- `TabsElement getTabsElement()` — Get the embedded tab strip.
- `void assertTabsCount(int count)` — Assert the count of tabs.
- `TabElement getTab(String label)` — Get a tab by its label.
- `TabElement getSelectedTab()` — Get the currently selected tab.
- `void selectTab(String label)` — Select a tab by label text.
- `void selectTab(int index)` — Select a tab by its zero-based index.
- `void assertSelectedTab(String label)` — Assert that the tab with the given label is selected.
- `List<String> getTabLabels()` — Get the labels of all tabs, in order.
- `void assertTabLabels(String... expected)` — Assert the labels of all tabs, in order.
- `Locator getContentLocator()` — Locator for the currently visible content panel: this tabsheet's own panel, not the panels of a tabsheet nested in it.

### TabsElement  `<vaadin-tabs>`

PlaywrightElement for `<vaadin-tabs>`.

**Extends:** VaadinElement  
**Implements:** HasThemeElement, HasStyleElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-tabs"`, `String ORIENTATION_HORIZONTAL = "horizontal"`, `String ORIENTATION_VERTICAL = "vertical"`

**Constructors:**

- `TabsElement(Locator locator)` — Create a new `TabsElement`.

**Static factory methods:**

- `TabsElement get(Page page)` — Get the first `TabsElement` on the page.
- `TabsElement get(Locator parent)` — Get the first `TabsElement` within a parent locator.
- `TabsElement getById(Page page, String id)` — Get a `TabsElement` by its `id`, searching the entire page.
- `TabsElement getById(Locator locator, String id)` — Get a `TabsElement` by its `id`, scoped to the given locator.
- `TabsElement getByTestId(Page page, String testId)` — Get a `TabsElement` by its test id, searching the entire page.
- `TabsElement getByTestId(Locator locator, String testId)` — Get a `TabsElement` by its test id, scoped to the given locator.

**Methods:**

- `Locator getTabs()` — Locator matching every tab of this tab strip, in DOM order.
- `int getTabCount()` — Get the number of tabs currently in the tab strip.
- `TabElement getTab(String label)` — Get a tab by its label, the one `getTabLabels()` returns.
- `TabElement getTab(int index)` — Get a tab by its zero-based index.
- `TabElement getSelectedTab()` — Get the currently selected tab.
- `int getSelectedIndex()` — Get the zero-based index of the selected tab.
- `String getOrientation()` — Get the current orientation.
- `List<String> getTabLabels()` — Get the labels of all tabs, in DOM order, read as `TabElement.getLabel()` does: own text, whitespace collapsed and trimmed, or the `aria-label` of a tab with no text.
- `void assertTabLabels(String... expected)` — Assert the labels of all tabs, in order, as `getTabLabels()` reads them.
- `void selectTab(String label)` — Select a tab by its label.
- `void selectTab(int index)` — Select a tab by its zero-based index.
- `void assertTabCount(int count)` — Assert the number of tabs in the tab strip.
- `void assertSelectedTab(String label)` — Assert that the tab with the given label is the selected one.
- `void assertSelectedTab(int index)` — Assert that the tab at the given zero-based index is the selected one.
- `void assertOrientation(String orientation)` — Assert the orientation of the tab strip.

### TextAreaElement  `<vaadin-text-area>`

PlaywrightElement for `<vaadin-text-area>`.

**Extends:** TextFieldElement  

**Constants:** `String FIELD_TAG_NAME = "vaadin-text-area"`

**Constructors:**

- `TextAreaElement(Locator locator)` — Create a new `TextAreaElement`.

**Static factory methods:**

- `TextAreaElement getByLabel(Page page, String label)` — Get the `TextAreaElement` whose visible label is exactly `label`, searching the entire page.
- `TextAreaElement getByLabelContaining(Page page, String text)` — Get the `TextAreaElement` whose visible label contains `text`, searching the entire page.
- `TextAreaElement getByLabel(Locator locator, String label)` — Get the `TextAreaElement` whose visible label is exactly `label`, scoped to the given locator.
- `TextAreaElement getByLabelContaining(Locator locator, String text)` — Get the `TextAreaElement` whose visible label contains `text`, scoped to the given locator.
- `TextAreaElement getById(Page page, String id)` — Get a `TextAreaElement` by its `id`, searching the entire page.
- `TextAreaElement getById(Locator locator, String id)` — Get a `TextAreaElement` by its `id`, scoped to the given locator.
- `TextAreaElement getByTestId(Page page, String testId)` — Get a `TextAreaElement` by its test id, searching the entire page.
- `TextAreaElement getByTestId(Locator locator, String testId)` — Get a `TextAreaElement` by its test id, scoped to the given locator.

**Methods:**

- `Locator getInputLocator()` — Locator for the native `textarea` slotted into the component.

### TextFieldElement  `<vaadin-text-field>`

PlaywrightElement for `<vaadin-text-field>`

**Extends:** VaadinElement  
**Implements:** HasValidationPropertiesElement, HasInputFieldElement, HasPrefixElement, HasSuffixElement, HasClearButtonElement, HasPlaceholderElement, HasAllowedCharPatternElement, HasThemeElement, FocusableElement, HasAriaLabelElement, HasAccessibleDescriptionElement, HasEnabledElement, HasReadOnlyElement, HasTooltipElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-text-field"`, `String MAXLENGTH_ATTRIBUTE = "maxlength"`, `String PATTERN_ATTRIBUTE = "pattern"`, `String MIN_LENGTH_ATTRIBUTE = "minLength"`, `String INPUT_MODE_ATTRIBUTE = "inputmode"`

**Constructors:**

- `TextFieldElement(Locator locator)` — Creates a new `TextFieldElement`

**Static factory methods:**

- `TextFieldElement getByLabel(Page page, String label)` — Get the `TextFieldElement` whose visible label is exactly `label`, searching the entire page.
- `TextFieldElement getByLabelContaining(Page page, String text)` — Get the `TextFieldElement` whose visible label contains `text`, searching the entire page.
- `TextFieldElement getByLabel(Locator locator, String label)` — Get the `TextFieldElement` whose visible label is exactly `label`, scoped to the given locator.
- `TextFieldElement getByLabelContaining(Locator locator, String text)` — Get the `TextFieldElement` whose visible label contains `text`, scoped to the given locator.
- `TextFieldElement getById(Page page, String id)` — Get a `TextFieldElement` by its `id`, searching the entire page.
- `TextFieldElement getById(Locator locator, String id)` — Get a `TextFieldElement` by its `id`, scoped to the given locator.
- `TextFieldElement getByTestId(Page page, String testId)` — Get a `TextFieldElement` by its test id, searching the entire page.
- `TextFieldElement getByTestId(Locator locator, String testId)` — Get a `TextFieldElement` by its test id, scoped to the given locator.

**Methods:**

- `Integer getMinLength()` — Get the current minimum length of the text field.
- `void setMinLength(int min)` — Set the minimum length for the text field.
- `void assertMinLength(Integer min)` — Assert that the minimum length of the text field is as expected.
- `Integer getMaxLength()` — Get the current maximum length of the text field.
- `void setMaxLength(int max)` — Set the maximum length for the text field.
- `void assertMaxLength(Integer max)` — Assert that the maximum length of the text field is as expected.
- `String getPattern()` — Get the current pattern of the text field.
- `void setPattern(String pattern)` — Set the pattern for the text field.
- `void assertPattern(String pattern)` — Assert that the pattern of the text field is as expected.
- `String getInputMode()` — Get the input mode: which virtual keyboard a touch device shows (Vaadin 25.3+).
- `void assertInputMode(String inputMode)` — Assert that the input mode of the text field is as expected.

### TimePickerElement  `<vaadin-time-picker>`

PlaywrightElement for `<vaadin-time-picker>`.

**Extends:** VaadinElement  
**Implements:** HasInputFieldElement, HasValidationPropertiesElement, HasClearButtonElement, HasPlaceholderElement, HasThemeElement, FocusableElement, HasAriaLabelElement, HasAccessibleDescriptionElement, HasEnabledElement, HasTooltipElement, HasLabelElement, HasHelperElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-time-picker"`, `DateTimeFormatter LOCAL_TIME = DateTimeFormatter.ofPattern("HH:mm")`

**Constructors:**

- `TimePickerElement(Locator locator)` — Create a new `TimePickerElement`.

**Static factory methods:**

- `TimePickerElement getByLabel(Page page, String label)` — Get the `TimePickerElement` whose visible label is exactly `label`, searching the entire page.
- `TimePickerElement getByLabelContaining(Page page, String text)` — Get the `TimePickerElement` whose visible label contains `text`, searching the entire page.
- `TimePickerElement getByLabel(Locator locator, String label)` — Get the `TimePickerElement` whose visible label is exactly `label`, scoped to the given locator.
- `TimePickerElement getByLabelContaining(Locator locator, String text)` — Get the `TimePickerElement` whose visible label contains `text`, scoped to the given locator.
- `TimePickerElement getById(Page page, String id)` — Get a `TimePickerElement` by its `id`, searching the entire page.
- `TimePickerElement getById(Locator locator, String id)` — Get a `TimePickerElement` by its `id`, scoped to the given locator.
- `TimePickerElement getByTestId(Page page, String testId)` — Get a `TimePickerElement` by its test id, searching the entire page.
- `TimePickerElement getByTestId(Locator locator, String testId)` — Get a `TimePickerElement` by its test id, scoped to the given locator.

**Methods:**

- `void setValue(LocalTime time)` — Set the value using a `LocalTime` formatted as HH:mm.
- `void setValue(String value)` — Type `value` into the input and press Enter there, as a user does, so the picker parses and commits the text itself; leaving the field alone does not commit typed text.
- `LocalTime getValueAsLocalTime()` — Get the current value as a `LocalTime`.
- `void assertValue(LocalTime value)` — Assert that the value equals the provided time.

### TooltipElement  `<vaadin-tooltip>`

PlaywrightElement for `<vaadin-tooltip>`.

**Extends:** VaadinElement  
**Implements:** HasThemeElement, HasStyleElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-tooltip"`

**Constructors:**

- `TooltipElement(Locator locator)` — Create a new `TooltipElement`.

**Static factory methods:**

- `TooltipElement get(Page page)` — Get the first `TooltipElement` on the page.
- `TooltipElement get(Locator locator)` — Get the first `TooltipElement` within a scope, typically the component the tooltip is attached to.
- `TooltipElement getByText(Page page, String text)` — Get a `TooltipElement` by its text.

**Methods:**

- `Locator getContentLocator()` — Locator for the element carrying the tooltip content, i.e. the `role="tooltip"` node.
- `Locator getOverlayLocator()` — Locator for the `<vaadin-tooltip-overlay>` the tooltip renders in its shadow DOM.
- `String getText()` — Get the tooltip text.
- `String getAccessibleName()` — Get the tooltip's accessible name, which is its text — what `withAccessibleName` matches on a tooltip query.
- `void assertText(String text)` — Assert the tooltip text.
- `boolean isOpened()` — Whether the tooltip is open.
- `void assertOpened()` — Assert that the tooltip is open.
- `void assertClosed()` — Assert that the tooltip is closed.
- `String getPosition()` — Get the effective position of the tooltip relative to its target, e.g. `top-start` or `bottom`.
- `void assertPosition(String position)` — Assert the effective position of the tooltip relative to its target.
- `void hoverTarget()` — Hover the element the tooltip describes, which opens the tooltip unless it is in manual mode.
- `void closeWithEscape()` — Close the tooltip by pressing `Escape`.

### TreeGridElement

PlaywrightElement for Vaadin Tree Grid.

**Extends:** GridElement  

**Constants:** `String FIELD_TAG_NAME = GridElement.FIELD_TAG_NAME`

**Constructors:**

- `TreeGridElement(Locator locator)` — Create a new `TreeGridElement`.

**Static factory methods:**

- `TreeGridElement get(Page page)` — Get the first `TreeGridElement` on the page.
- `TreeGridElement get(Locator parent)` — Get the first `TreeGridElement` within a parent locator.
- `TreeGridElement getById(Page page, String id)` — Get a `TreeGridElement` by its `id`, searching the entire page.
- `TreeGridElement getById(Locator locator, String id)` — Get a `TreeGridElement` by its `id`, scoped to the given locator.
- `TreeGridElement getByTestId(Page page, String testId)` — Get a `TreeGridElement` by its test id, searching the entire page.
- `TreeGridElement getByTestId(Locator locator, String testId)` — Get a `TreeGridElement` by its test id, scoped to the given locator.

**Methods:**

- `Optional<TreeRowElement> findTreeRow(int rowIndex)` — Find the tree row at the given index, returning a `TreeRowElement` that exposes tree-specific state and actions.
- `boolean isRowExpanded(int rowIndex)` — Whether the row at the given index is expanded.
- `boolean isRowCollapsed(int rowIndex)` — Whether the row at the given index is collapsed (has children but is not expanded).
- `boolean isRowLeaf(int rowIndex)` — Whether the row at the given index is a leaf node (has no children).
- `int getRowLevel(int rowIndex)` — Get the hierarchy level of the row at the given index (0-based; root items are level 0).
- `int getExpandedRowCount()` — Get the number of currently visible expanded rows.
- `void expandRow(int rowIndex)` — Expand the row at the given index.
- `void collapseRow(int rowIndex)` — Collapse the row at the given index.
- `void toggleRow(int rowIndex)` — Toggle the expand/collapse state of the row at the given index.

#### TreeGridElement.TreeRowElement

Represents a row in a TreeGrid, extending `GridElement.RowElement` with tree-specific state queries and expand/collapse actions.

- `Locator getTreeToggleLocator()` — Get the locator for the `vaadin-grid-tree-toggle` element in this row.
- `boolean isExpanded()` — Whether this row is expanded.
- `boolean isLeaf()` — Whether this row is a leaf node (has no children).
- `boolean isCollapsed()` — Whether this row is collapsed (has children but is not expanded).
- `int getLevel()` — Get the hierarchy level of this row (0-based; root items are level 0).
- `void expand()` — Expand this row.
- `void collapse()` — Collapse this row.
- `void toggle()` — Toggle the expand/collapse state of this row.

### UploadElement  `<vaadin-upload>`

PlaywrightElement for `vaadin-upload`.

**Extends:** VaadinElement  
**Implements:** HasEnabledElement, HasValidationPropertiesElement, HasThemeElement, FocusableElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-upload"`, `String FILE_ITEM_TAG_NAME = "vaadin-upload-file"`

**Constructors:**

- `UploadElement(Locator locator)` — Create a new `UploadElement`.

**Static factory methods:**

- `UploadElement getByButtonText(Page page, String buttonText)` — Get the `UploadElement` by the accessible text of its upload button.
- `UploadElement getById(Page page, String id)` — Get an `UploadElement` by its `id`, searching the entire page.
- `UploadElement getById(Locator locator, String id)` — Get an `UploadElement` by its `id`, scoped to the given locator.
- `UploadElement getByTestId(Page page, String testId)` — Get an `UploadElement` by its test id, searching the entire page.
- `UploadElement getByTestId(Locator locator, String testId)` — Get an `UploadElement` by its test id, scoped to the given locator.

**Methods:**

- `Locator getFileInputLocator()` — Locator for the native `input[type=file]` element.
- `Locator getUploadButtonLocator()` — Locator for the primary upload button.
- `Locator getFileItemLocator(String fileName)` — Locator for a specific file row.
- `Locator getFileStatusLocator(String fileName)` — Locator for the status cell of a given file row.
- `void uploadFiles(Path... files)` — Upload one or more files by feeding the hidden input.
- `void uploadFiles(FilePayload... files)` — Upload one or more files built in memory, without writing them to disk first.
- `void removeFile(String fileName)` — Remove a file from the list using the remove button.
- `void assertHasFile(String fileName)` — Assert that a file is listed in the upload file list.
- `void assertNoFile(String fileName)` — Assert that a file is not present in the upload file list.
- `void assertFileComplete(String fileName)` — Assert that a file row is marked complete.
- `void assertMaxFilesReached()`

### VirtualListElement  `<vaadin-virtual-list>`

PlaywrightElement for `<vaadin-virtual-list>`.

**Extends:** VaadinElement  
**Implements:** FocusableElement, HasStyleElement, Findable  

**Constants:** `String FIELD_TAG_NAME = "vaadin-virtual-list"`

**Constructors:**

- `VirtualListElement(Locator locator)` — Create a new `VirtualListElement`.

**Static factory methods:**

- `VirtualListElement get(Page page)` — Get the first `VirtualListElement` on the page.
- `VirtualListElement getById(Page page, String id)` — Get a `VirtualListElement` by its `id`, searching the entire page.
- `VirtualListElement getById(Locator locator, String id)` — Get a `VirtualListElement` by its `id`, scoped to the given locator.
- `VirtualListElement getByTestId(Page page, String testId)` — Get a `VirtualListElement` by its test id, searching the entire page.
- `VirtualListElement getByTestId(Locator locator, String testId)` — Get a `VirtualListElement` by its test id, scoped to the given locator.

**Methods:**

- `int getRowCount()` — Get the total number of items in the list.
- `int getFirstVisibleRowIndex()` — Get the index of the first row that is at least partially visible.
- `int getLastVisibleRowIndex()` — Get the index of the last row that is at least partially visible.
- `int getVisibleRowCount()` — Get the number of currently visible rows in a single browser round-trip.
- `boolean isRowInView(int rowIndex)` — Whether the given row index is currently visible in the viewport.
- `Locator getRenderedItems()` — Get a locator matching all currently rendered child elements.
- `Locator getItemByIndex(int index)` — Get the rendered DOM element at the given virtual index.
- `Locator getItemByText(String text)` — Get a rendered item containing the given text.
- `<T extends VaadinElement> T getItemComponent(int index, Class<T> type)` — Get a typed component element from the rendered item at the given virtual index.
- `<T extends VaadinElement> T getItemComponentByText(String text, Class<T> type)` — Get a typed component element from the rendered item whose text matches.
- `<T extends VaadinElement> T getComponent(Class<T> type)` — Get the first typed component element found anywhere in the currently rendered items.
- `void scrollToRow(int rowIndex)` — Scroll the list so that the given row index becomes visible.
- `void scrollToStart()` — Scroll to the very beginning of the list.
- `void scrollToEnd()` — Scroll to the very end of the list.
- `void assertRowCount(int expected)` — Assert the total number of items matches the expected count.
- `void assertRowInView(int rowIndex)` — Assert that the given row index is currently visible.
- `void assertRowNotInView(int rowIndex)` — Assert that the given row index is NOT currently visible.
- `void assertFirstVisibleRow(int expected)` — Assert that the first visible row index equals the expected value.
- `void assertLastVisibleRow(int expected)` — Assert that the last visible row index equals the expected value.
- `void assertItemRendered(String text)` — Assert that an item containing the given text is currently rendered.
- `void assertEmpty()` — Assert the list has zero items.

## Shared mixins

Behaviours composed into elements via `implements`. An element that lists a mixin below exposes all of that mixin's methods.

### FocusableElement

Mixin for components that can receive keyboard focus.

**Extends:** HasLocatorElement  

**Methods:**

- `Locator getFocusLocator()` — The locator to focus/blur.
- `void focus()` — Focus the component.
- `void blur()` — Blur the component.
- `String getTabIndex()` — Current tab index as string (from `tabIndex` attribute).
- `void assertIsFocused()` — Assert that the component has focus.
- `void assertIsNotFocused()` — Assert that the component does not have focus.

### HasAccessibleDescriptionElement

Mixin for field components with an accessible description: the text a screen reader announces after the name, taken from the elements listed in `aria-describedby`.

**Extends:** HasLocatorElement  

**Methods:**

- `Locator getAccessibleDescriptionLocator()` — Locator carrying `aria-describedby`.
- `String getAccessibleDescriptionRef()` — Get the `accessibleDescriptionRef` property: the ids set with `setAriaDescribedBy(..)`, without those of the helper, error message or tooltip.
- `void assertAccessibleDescriptionRef(String ref)` — Assert the `accessibleDescriptionRef` property, retrying until the timeout.
- `String getAccessibleDescription()` — Get the whole accessible description: the texts of all the elements listed in `aria-describedby`, the helper, error message and tooltip included, joined with a space.
- `void assertAccessibleDescription(String description)` — Assert the whole accessible description as the browser exposes it, the helper, error message and tooltip included, retrying until the timeout.

### HasAllowedCharPatternElement

Mixin for components supporting `allowedCharPattern` to constrain input.

**Extends:** HasLocatorElement  

**Methods:**

- `String getAllowedCharPattern()` — Get the current `allowedCharPattern`.
- `void setAllowedCharPattern(String pattern)` — Set the `allowedCharPattern`.
- `void assertAllowedCharPattern(String pattern)` — Assert that the `allowedCharPattern` property matches the expected value, retrying until the timeout.

### HasAriaLabelElement

Mixin for components exposing an ARIA label.

**Extends:** HasLocatorElement  

**Methods:**

- `Locator getAriaLabelLocator()` — Locator where the `aria-label` is applied.
- `String getAriaLabel()` — Get the current `aria-label` value.
- `void assertAriaLabel(String ariaLabel)` — Assert that the `aria-label` matches the expected text, or is absent when null.

### HasCheckedElement

Mixin for components backed by a checkbox-like native input, i.e. one whose state is a boolean `checked` flag rather than a textual value (`vaadin-checkbox`, `vaadin-radio-button`, `vaadin-switch`).

**Extends:** HasEnabledElement, HasAriaLabelElement, FocusableElement  

**Methods:**

- `Locator getInputLocator()` — Locator for the native input element inside the component.
- `boolean isChecked()` — Whether the component is currently checked.
- `void assertChecked()` — Assert that the component is checked.
- `void assertNotChecked()` — Assert that the component is not checked.
- `void assertChecked(boolean checked)` — Assert the component's checked state.
- `void check()` — Check the component by clicking its visible label, or the input when it has none.
- `void uncheck()` — Uncheck the component by clicking its visible label, or the input when it has none.
- `void setChecked(boolean checked)` — Check or uncheck the component.

### HasClearButtonElement

Mixin for components with a clear button part.

**Extends:** HasLocatorElement  

**Methods:**

- `Locator getClearButtonLocator()` — Locator for the clear button (`part~=clear-button`).
- `void clickClearButton()` — Click the clear button.
- `boolean isClearButtonVisible()` — Whether the clear button is visible.
- `void assertClearButtonVisible()` — Assert that the clear button is visible.
- `void assertClearButtonNotVisible()` — Assert that the clear button is not visible.

### HasDisabledAttributeElement

Mixin for components whose enablement has to be read from the `disabled` attribute of the host element instead of Playwright's enablement check.

**Extends:** HasEnabledElement  

*Marker interface — composes the mixins listed above; no own methods.*

### HasEnabledElement

Mixin for components that expose enabled/disabled state.

**Extends:** HasLocatorElement  

**Methods:**

- `Locator getEnabledLocator()` — Locator used to check enablement.
- `boolean isEnabled()` — Whether the component is enabled.
- `boolean isEnabled(boolean enabled)` — Whether the component's enabled state matches the expected value.
- `void assertEnabled()` — Assert that the component is enabled.
- `void assertEnabled(boolean enabled)` — Assert that the component is enabled (true) or disabled (false).
- `void assertDisabled()` — Assert that the component is disabled.

### HasHelperElement

Mixin for components that provide helper text via the `helper` slot.

**Extends:** HasLocatorElement  

**Methods:**

- `Locator getHelperLocator()` — Locator for the helper slot content.
- `String getHelperText()` — Text content of the helper slot.
- `void assertHelperHasText(String helperText)` — Assert that the helper slot has the expected text.

### HasInputFieldElement

Convenience mixin grouping common capabilities of Vaadin input fields (label, value handling, helper and styling).

**Extends:** HasHelperElement, HasValueElement, HasStyleElement, HasLabelElement  

*Marker interface — composes the mixins listed above; no own methods.*

### HasLabelElement

Mixin for components that render a visible label.

**Extends:** HasLocatorElement  

**Methods:**

- `Locator getLabelLocator()` — Locator for the visible label element.
- `String getLabel()` — Get the label text.
- `void assertLabel(String label)` — Assert that the label text matches, or is hidden when null.

### HasLocatorElement

Base contract for objects that expose a Playwright `Locator`.

**Methods:**

- `Locator getLocator()` — The root locator for the component.
- `void waitForVaadinIdle()` — Block until Vaadin Flow has no active client-server exchange in flight.
- `void waitAfterAction()` — Wait for the server round-trip the action just performed may have triggered, unless automatic waiting is off (see `AutoWait`).

### HasPlaceholderElement

Mixin for components that support the `placeholder` attribute.

**Extends:** HasLocatorElement  

**Methods:**

- `void setPlaceholder(String placeholder)` — Set the `placeholder` attribute.
- `String getPlaceholder()` — Get the current `placeholder` text.
- `void assertPlaceholder(String placeholder)` — Assert that the `placeholder` matches the expected text.

### HasPrefixElement

Utilities to interact with components implementing Vaadin's HasPrefix(slot="prefix").

**Extends:** HasLocatorElement  

**Methods:**

- `Locator getPrefixLocator()` — Locator for the prefix slot content.
- `String getPrefixText()` — Text content of the prefix slot.
- `void assertPrefixHasText(String text)` — Assert that the prefix slot has the expected text, or is hidden when null.

### HasReadOnlyElement

Mixin for components that expose a read-only state through the reflected `readonly` attribute.

**Extends:** HasLocatorElement  

**Constants:** `String READONLY_ATTRIBUTE = "readonly"`

**Methods:**

- `Locator getReadOnlyLocator()` — Locator used to check the read-only state.
- `boolean isReadOnly()` — Whether the component is read-only.
- `boolean isReadOnly(boolean readOnly)` — Whether the component's read-only state matches the expected value.
- `void assertReadOnly()` — Assert that the component is read-only.
- `void assertReadOnly(boolean readOnly)` — Assert that the component is read-only (true) or not read-only (false).
- `void assertNotReadOnly()` — Assert that the component is not read-only.

### HasStyleElement

Mixin for components exposing styling: CSS classes, and the inline and computed value of a style property.

**Extends:** HasLocatorElement  

**Methods:**

- `String getCssClass()` — Get the raw `class` attribute value.
- `String getInlineStyle(String cssProperty)` — Get a property of the component's inline style, the `style` attribute that Flow's `Component.getStyle()` writes.
- `String getComputedStyle(String cssProperty)` — Get the computed value of a style property: what the browser applies after every stylesheet, theme and inline style, as `getComputedStyle` reports it.
- `void assertCssClass(String... classnames)` — Assert the component has exactly the provided class names, or no classes when null.

### HasSuffixElement

Utilities to interact with components implementing Vaadin's HasSuffix (slot="suffix").

**Extends:** HasLocatorElement  

**Methods:**

- `Locator getSuffixLocator()` — Locator for the suffix slot content.
- `String getSuffixText()` — Text content of the suffix slot.
- `void assertSuffixHasText(String text)` — Assert that the suffix slot has the expected text, or is hidden when null.

### HasThemeElement

Mixin for components that support the `theme` attribute.

**Extends:** HasLocatorElement  

**Methods:**

- `String getTheme()` — Get the current `theme` attribute value.
- `void assertTheme(String theme)` — Assert that the `theme` attribute holds exactly the given variants, in any order, or is absent when `null`.
- `void assertHasThemeVariant(String variant)` — Assert that the `theme` attribute contains the given variant, ignoring any other variants that are also applied.
- `void assertHasNoThemeVariant(String variant)` — Assert that the `theme` attribute does not contain the given variant.

### HasTooltipElement

Utilities to interact with components implementing Vaadin's `HasTooltip`, i.e. components hosting a slotted `<vaadin-tooltip>`.

**Extends:** HasLocatorElement  

**Methods:**

- `TooltipElement getTooltip()` — The component's tooltip.
- `Locator getTooltipLocator()` — Locator for the tooltip content (`role=tooltip`).
- `String getTooltipText()` — Tooltip text content.
- `void assertTooltipHasText(String text)` — Assert the tooltip text.

### HasValidationPropertiesElement

Mixin for components exposing validation state and error messages.

**Extends:** HasLocatorElement  

**Methods:**

- `Locator getErrorMessageLocator()` — Locator for the error message slot.
- `void assertValid()` — Assert that the component is valid (not `invalid`).
- `void assertInvalid()` — Assert that the component is invalid.
- `void assertErrorMessage(String errorMessage)` — Assert that the error message equals the expected text.

### HasValueElement

Mixin for components that expose a textual `value` through an input slot.

**Extends:** HasLocatorElement  

**Methods:**

- `Locator getInputLocator()` — Locator for the native input element inside the component.
- `String getValue()` — Get the current string value.
- `void setValue(String value)` — Set the field value as a user does: fill the input, then leave it.
- `void clear()` — Clear the input value.
- `void assertValue(String value)` — Assert that the input value matches the expected string.

## Base class

Every element extends `VaadinElement`; these methods are available on all of them.

### VaadinElement

Base class for typed Playwright wrappers around Vaadin components.

*abstract* **Implements:** HasLocatorElement  

**Constants:** `String ANY_TAG = "*"`

**Constructors:**

- `VaadinElement(Locator locator)` — Create a new VaadinElement wrapper.

**Static methods:**

- `GenericElement of(Locator locator)` — Wrap any element in a `GenericElement`, for a component that has no element class of its own (an add-on, a layout, a plain `div`).

**Methods:**

- `void click()` — Click the component root, then wait for the server round-trip it triggers (see `org.vaadin.addons.dramafinder.AutoWait`).
- `String getTagName()` — Get the element's tag name, in lower case as the DOM's `localName` reports it, e.g. `vaadin-button` or `input`.
- `String getText()` — Get the text of the component, as the browser renders it into the DOM.
- `String getAccessibleName()` — Get the component's accessible name, as withAccessibleName matches it.
- `void assertAccessibleName(String name)` — Assert the component's accessible name as read by `getAccessibleName()`, retrying until it matches or the timeout expires.
- `<T extends VaadinElement & Findable<Q>, Q extends ElementQuery<? super T, Q>> Q find(Class<T> type)` — Start a typed query for `type` components inside this component, e.g. `dialog.find(ButtonElement.class).withText("Delete").single()`.
- `List<VaadinElement> getLightDomChildren(String tag)` — Get this component's light-DOM children with the given tag.
- `List<VaadinElement> getLightDomDescendants(String tag)` — Get this component's light-DOM descendants with the given tag.
- `void setProperty(String name, Object value)` — Set a DOM property on the underlying element (e.g. `value`, `disabled`), then wait for the server round-trip a synchronized property triggers.
- `Object getProperty(String name)` — Get a DOM property from the underlying element.
- `boolean isVisible()` — Whether the component is visible.
- `void assertVisible()` — Assert that the component is visible.
- `void assertHidden()` — Assert that the component is hidden.
- `boolean isVisible(boolean visible)` — Whether the component's visibility matches the expected state.
- `void assertVisible(boolean visible)` — Assert the component's visibility state.
- `boolean isHidden()` — Whether the component is hidden.

