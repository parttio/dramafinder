# Assertions

Every state an element exposes comes with **retrying assertions**. Use them for
every check: they wait for the browser to catch up, and their failure message
says what was expected and what the page showed.

## Assert, don't get

```java
GridElement grid = GridElement.get(page);
find(page, TextFieldElement.class).withLabel("Filter").single().setValue("ada");

grid.assertRowCount(1);                    // ✅ polls until the grid shows 1 row
assertEquals(1, grid.getTotalRowCount());  // ❌ reads once: flaky on a lazy grid
```

The action waited for the server, but the browser may still be rendering the
response — a grid fetching its rows, an overlay opening, a debounced field. An
`assertX` call polls until the state matches or the timeout expires; a getter
reads a single snapshot.

Getters are still useful when you need the value itself, e.g. to reuse it:

```java
String orderNumber = find(page, TextFieldElement.class).withLabel("Order number").single().getValue();
find(page, NotificationElement.class).withTextContaining(orderNumber).single().assertOpen();
```

## Failure messages

Assertions report the state they checked, the expected value and the last
value they saw:

```text
Grid row count mismatch. Expected: <1>, actual: <42>
```

```text
Locator expected to have value: ada
Received: Ada
```

## Naming conventions

Assertions come in symmetric pairs, often with a boolean variant for
parameterised tests:

```java
checkbox.assertChecked();
checkbox.assertNotChecked();
checkbox.assertChecked(expected);

field.assertEnabled();
field.assertDisabled();
field.assertEnabled(false);

dialog.assertOpen();
dialog.assertClosed();

field.assertReadOnly();
field.assertNotReadOnly();
```

## Visibility

Every element has `assertVisible()` and `assertHidden()`:

```java
// View: vatNumber.setVisible(country.getValue() == Country.FINLAND)
find(page, ComboBoxElement.class).withLabel("Country").single().selectItem("Finland");
find(page, TextFieldElement.class).withLabel("VAT number").single().assertVisible();
```

Some components refine them. `DialogElement.assertHidden()` checks the overlay,
`ConfirmDialogElement.assertHidden()` also passes when the dialog is gone from
the DOM.

## Values

Fields assert the value **as the user sees it** in the input:

```java
TextFieldElement name = find(page, TextFieldElement.class).withLabel("Name").single();
name.setValue("Ada");
name.assertValue("Ada");

find(page, ComboBoxElement.class).withLabel("Country").single().assertValue("Finland");      // item label
find(page, SelectElement.class).withLabel("Size").single().assertValue("Large");             // item label
find(page, CheckboxGroupElement.class).withLabel("Toppings").single().assertSelected("Cheese", "Ham"); // exactly these
```

Typed fields add overloads with Java types:

```java
find(page, DatePickerElement.class).withLabel("Birthday").single().assertValue(LocalDate.of(1815, 12, 10));
find(page, TimePickerElement.class).withLabel("Alarm").single().assertValue(LocalTime.of(7, 30));
find(page, DateTimePickerElement.class).withLabel("Meeting").single().assertValue(LocalDateTime.of(2026, 1, 15, 9, 0));
```

## Validation

```java
// View
TextField email = new TextField("Email");
binder.forField(email).asRequired("Email is required").bind(...);
```

```java
TextFieldElement email = find(page, TextFieldElement.class).withLabel("Email").single();
find(page, ButtonElement.class).withAccessibleName("Save").single().click();

email.assertInvalid();
email.assertErrorMessage("Email is required");

email.setValue("ada@example.com");
email.assertValid();
```

Constraints set on the component have their own assertions:

```java
TextFieldElement code = find(page, TextFieldElement.class).withLabel("Code").single();
code.assertMinLength(6);
code.assertMaxLength(8);
code.assertPattern("[A-Z0-9]+");
code.assertAllowedCharPattern("[A-Z0-9]");

IntegerFieldElement quantity = find(page, IntegerFieldElement.class).withLabel("Quantity").single();
quantity.assertMin(1);
quantity.assertMax(99);
```

## Label, helper, placeholder, prefix and suffix

```java
TextFieldElement price = find(page, TextFieldElement.class).withLabel("Price").single();
price.assertLabel("Price");
price.assertHelperHasText("Including VAT");
price.assertPlaceholder("0.00");
price.assertPrefixHasText("€");
price.assertSuffixHasText("/ month");
price.assertTooltipHasText("Monthly price shown to customers");
```

## Enabled and read-only

```java
ButtonElement save = find(page, ButtonElement.class).withAccessibleName("Save").single();
save.assertDisabled();
find(page, TextFieldElement.class).withLabel("Name").single().setValue("Ada");
save.assertEnabled();

find(page, TextFieldElement.class).withLabel("Customer number").single().assertReadOnly();
```

## Theme variants and CSS classes

Vaadin writes every theme variant into one space-separated `theme` attribute.
`assertTheme` compares the **whole** attribute, in any order; use
`assertHasThemeVariant` to check one variant among several:

```java
// View: save.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SMALL)
ButtonElement save = find(page, ButtonElement.class).withAccessibleName("Save").single();
save.assertTheme("small primary");          // every variant, any order
save.assertHasThemeVariant("primary");      // one variant
save.assertHasNoThemeVariant("error");

save.assertCssClass("save-button");         // exactly these classes
```

## Focus

```java
TextFieldElement name = find(page, TextFieldElement.class).withLabel("Name").single();
name.assertIsFocused();       // e.g. after the dialog opened with setAutofocus(true)
page.keyboard().press("Tab");
name.assertIsNotFocused();
```

## `null` means "absent"

Assertions that take the expected text treat `null` as "there is none", so a
test can assert the absence of a label, an attribute or a slot:

```java
field.assertLabel(null);           // no visible label
field.assertTooltipHasText(null);  // no tooltip content
field.assertPrefixHasText(null);   // empty prefix slot
field.assertMinLength(null);       // no minLength attribute
field.assertAriaLabel(null);       // no aria-label
button.assertTheme(null);          // no theme attribute
button.assertCssClass((String[]) null); // no class
card.assertTitle(null);            // no title
```

Each method's Javadoc says whether it accepts `null`; the
[API reference](../../skills/vaadin-playwright-test/api-reference.md) carries
the one-liner.

## Text is compared exactly

Text assertions compare the component's whole text, case-sensitively (most
after collapsing whitespace). An element's own text never includes slotted
children or text rendered in its shadow DOM: a button's `getText()` leaves out
its tooltip, a badge's `assertText` leaves out its number.

```java
// new Badge("unread messages", 5)
BadgeElement badge = find(page, BadgeElement.class).withText("unread messages").single();
badge.assertText("unread messages");
badge.assertNumber(5);
```

## Playwright assertions

Element assertions cover the component's state; Playwright's own assertions
cover the rest — a page title, a URL, a plain HTML element, or a locator an
element hands you:

```java
import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

assertThat(page).hasTitle("Orders | Acme");
assertThat(page.getByText("No orders yet")).isVisible();

DialogElement dialog = find(page, DialogElement.class).withAccessibleName("Order 42").single();
assertThat(dialog.getContentLocator()).containsText("Shipped");

var cells = GridElement.get(page).getHeaderCells(0);
assertThat(cells.get(0).getCellContentLocator()).hasText("Name");
```

To assert that something is **not** there, use an assertion that retries until
it disappears, not a one-shot check:

```java
find(page, NotificationElement.class).withTextContaining("Saving").single().assertClosed();
GridElement.get(page).assertColumnNotPresent("Internal id");
assertThat(find(page, ButtonElement.class).withText("Delete").getLocator()).hasCount(0);
// not: assertFalse(find(page, ButtonElement.class).withText("Delete").exists());
```

## Accessibility

`Accessibility.assertNoViolations(page)` scans the page with
[axe-core](https://github.com/dequelabs/axe-core) and fails when it finds a
violation. DramaFinder does not bring axe, so add it to your project:

```xml
<dependency>
    <groupId>com.deque.html.axe-core</groupId>
    <artifactId>playwright</artifactId>
    <version>4.14.1</version>
    <scope>test</scope>
</dependency>
```

```java
import org.vaadin.addons.dramafinder.Accessibility;

@Test
void ordersViewIsAccessible() {
    GridElement.get(page).assertRowCount(3);   // the content to check is there
    Accessibility.assertNoViolations(page);
}
```

The failure names each rule and the elements that break it:

```text
Expected no accessibility violations on http://localhost:8080/orders, but axe found 1:
  [serious] aria-command-name: ARIA commands must have an accessible name
    https://dequeuniversity.com/rules/axe/4.14/aria-command-name?application=PlaywrightJava
    - [#delete] <vaadin-button id="delete" theme="icon" tabindex="0" role="button">
```

To check a part of the page, or fewer rules, configure the scan. The parameter
is axe's own `AxeBuilder`:

```java
Accessibility.assertNoViolations(page, axe -> axe
        .include("#order-form")
        .withTags(List.of("wcag2a", "wcag2aa")));

Accessibility.assertNoViolations(page, axe -> axe
        .disableRules(List.of("region")));
```

To configure every scan, for example to skip a rule in the whole project, set the
defaults once, before the tests run:

```java
abstract class BaseIT extends SpringPlaywrightIT {
    static {
        Accessibility.setDefaults(axe -> axe.disableRules(List.of("region")));
    }
}
```

A single call comes on top of the defaults:

| In a single call | With the defaults |
|---|---|
| `disableRules`, `include`, `exclude` | added to them |
| `withTags`, `withRules` | replaces their `withTags` or `withRules` |
| `options` | replaces their rules and tags |

`withRules` runs exactly the rules it lists, also the ones that are disabled. The
defaults apply to the whole JVM, also to test classes that run in parallel.

What to know about a scan:

- Unlike the other assertions it does **not** retry. It waits for the server and
  for running animations (five seconds at most), then scans once. Assert that a dialog or a grid row is
  visible before you scan it.
- It leaves out what Vaadin adds to every page, which breaks rules on its own: the
  connection indicator and, in development mode, Copilot and the dev tools.
- A scan that checks nothing fails the test: `include` matches nothing, or axe
  has no rule for the tags. With `AxeBuilder` alone it returns an empty list of
  violations. When only one of several tags or `include` selectors is wrong, axe
  ignores that one.
- What axe can't decide does not fail the test. That includes the contrast of
  text on a gradient, such as the page background of the Aura theme.
- Automated rules find only part of the accessibility problems. A passing scan
  does not replace a test with a keyboard and a screen reader.

## Timeouts

Assertions poll until a timeout expires:

| Assertion kind | Timeout | Change it with |
|---|---|---|
| Mixin assertions built on Playwright (`assertValue`, `assertEnabled`, `assertLabel`...) and your own `assertThat` | 5 s | `PlaywrightAssertions.setDefaultAssertionTimeout(ms)` |
| Component assertions that compute a value (`assertRowCount`, `assertCellContent`, `assertSelected`...) | the page's default timeout, 15 s in the base classes | `page.setDefaultTimeout(ms)` |

Raise them for a slow environment rather than adding sleeps.

## Keep tests focused

A test that checks one behaviour fails for one reason. Prefer several short
tests over one long scenario, and name each after the behaviour:

```java
@Test
void saveIsDisabledUntilTheFormIsValid() {
    find(page, ButtonElement.class).withAccessibleName("Save").single().assertDisabled();
}

@Test
void emailIsRequired() {
    find(page, ButtonElement.class).withAccessibleName("Validate").single().click();
    find(page, TextFieldElement.class).withLabel("Email").single().assertErrorMessage("Email is required");
}
```

See also the [testing guidelines](../../skills/vaadin-playwright-test/TESTING.md).
