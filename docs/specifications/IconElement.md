# Icon

`IconElement` wraps `<vaadin-icon>` (Flow: `Icon`, `SvgIcon` and `FontIcon`). It asserts
which icon is shown, by its name in an icon set or by its SVG source;
a font icon has neither (see [Pitfalls](#pitfalls)).

| | |
|---|---|
| Web component | `<vaadin-icon>` |
| Flow component | `com.vaadin.flow.component.icon.Icon`, `SvgIcon`, `FontIcon` |
| Wrapper | `org.vaadin.addons.dramafinder.element.IconElement` |
| Typed query | `find(page, IconElement.class)` → `ComponentQuery` |
| API | [IconElement](../../skills/vaadin-playwright-test/api-reference.md#iconelement) |

## Finding the component

An icon usually sits inside another component, so search from there:

```java
ButtonElement delete = ButtonElement.getByText(page, "Delete");
delete.find(IconElement.class).single().assertIcon(VaadinIcon.TRASH);
```

A standalone icon is found by id, test id or the typed query:

```java
import static org.vaadin.addons.dramafinder.element.query.ElementQueries.find;

IconElement status = IconElement.getById(page, "status-icon");
IconElement byTestId = IconElement.getByTestId(page, "status");
IconElement named = find(page, IconElement.class).withAccessibleName("Overdue").single(); // aria-label
IconElement trash = find(page, IconElement.class).withAttribute("icon", "vaadin:trash").single();
```

## Icon name

```java
// View
Icon status = VaadinIcon.CLOCK.create();
status.setId("status-icon");
Button finish = new Button("Finish", e -> status.setIcon(VaadinIcon.CHECK));
```

```java
// Test
IconElement status = IconElement.getById(page, "status-icon");
status.assertIcon(VaadinIcon.CLOCK);
ButtonElement.getByText(page, "Finish").click();
status.assertIcon(VaadinIcon.CHECK);   // retries until the icon changes

String name = status.getIconName();  // "vaadin:check"
```

`assertIcon` takes a `VaadinIcon` or a `LumoIcon` constant. For a custom icon
set, pass the full name instead, icon set included:

```java
status.assertIcon(LumoIcon.USER);
status.assertIcon("my-icons:logo");
```

## SVG source

```java
// View
SvgIcon logo = new SvgIcon("icons/logo.svg");
logo.setId("logo");
```

```java
// Test
IconElement logo = IconElement.getById(page, "logo");
logo.assertSrc("icons/logo.svg");
logo.assertNoIconName();      // not from an icon set
String src = logo.getSrc();
```

The source is compared as it was set, not resolved to an absolute URL.

## Tooltip

```java
status.assertTooltipHasText("Order status");   // Icon.setTooltipText(..)
```

## Style

```java
IconElement status = IconElement.getById(page, "status-icon");
status.assertCssClass("status");
status.getComputedStyle("fill");   // the color set with Icon.setColor(..)
```

## Pitfalls

- **The icon set is part of the string name.** `assertIcon("check")` fails for
  `VaadinIcon.CHECK`; pass the constant, or `"vaadin:check"`.
- **Another enum fails at run time**, with an `IllegalArgumentException`: the
  parameter is an `Enum<?>`, so that DramaFinder needs no Vaadin dependency.
- **`assertIcon` checks the requested name, not the drawing.** An unknown name
  renders an empty icon and still passes.
- **A sprite's symbol is not part of the source.** `new SvgIcon("sprite.svg", "ok")`
  has the source `sprite.svg`; assert the symbol with
  `assertThat(icon.getLocator()).hasJSProperty("symbol", "ok")`.
- **A `DownloadHandler` source is a generated URL**, different in each session,
  so `assertSrc` cannot match it.
- **A font icon has neither a name nor a source.** Assert its class names,
  `assertThat(icon.getLocator()).hasAttribute("icon-class", "fa-solid fa-user")`,
  or its glyph or ligature, which the `font-icon-content` attribute holds.
- **`ViewOutline` does not list icons**, since they decorate many components.

## See also

- [Button](ButtonElement.md)
- [Badge](BadgeElement.md)
- [Finding components](../guide/finding-components.md)
- Full example: [IconViewIT](../../src/test/java/org/vaadin/addons/dramafinder/tests/it/IconViewIT.java)
