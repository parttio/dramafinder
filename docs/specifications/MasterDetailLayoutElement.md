# Master-Detail Layout

`MasterDetailLayoutElement` wraps `<vaadin-master-detail-layout>` (Flow:
`MasterDetailLayout`). It gives a test the master and detail areas, tells
whether the detail is open and whether it is shown as an overlay, and dismisses
the overlay as a user does.

| | |
|---|---|
| Web component | `<vaadin-master-detail-layout>` |
| Flow component | `com.vaadin.flow.component.masterdetaillayout.MasterDetailLayout` |
| Wrapper | `org.vaadin.addons.dramafinder.element.MasterDetailLayoutElement` |
| Typed query | `find(page, MasterDetailLayoutElement.class)` → `ComponentQuery` |
| API | [MasterDetailLayoutElement](../../skills/vaadin-playwright-test/api-reference.md#masterdetaillayoutelement) |

It targets the component as it is since Vaadin 25.2.

## Finding the component

The layout has no label or text of its own, so it is found by position, id or
test id:

```java
MasterDetailLayoutElement layout = MasterDetailLayoutElement.get(page);  // first on the page
MasterDetailLayoutElement people = MasterDetailLayoutElement.getById(page, "people-layout");
MasterDetailLayoutElement byTestId = MasterDetailLayoutElement.getByTestId(page, "people-layout");
```

Each has an overload that takes a `Locator` to search in.

## Opening and closing the detail

```java
// View
MasterDetailLayout layout = new MasterDetailLayout("300px", "200px");
layout.setMaster(grid);
grid.asSingleSelect().addValueChangeListener(e ->
        layout.setDetail(e.getValue() == null ? null : new PersonForm(e.getValue())));
```

```java
// Test
layout.assertDetailClosed();
new GridElement(layout.getMasterLocator()).select(0);   // the grid is the master component
layout.assertDetailOpen();
TextFieldElement.getByLabel(layout.getDetailLocator(), "Name").assertValue("Ada");
```

`hasDetail()` reads the same state once, without retrying.

`getMasterLocator()`, `getDetailLocator()` and `getDetailPlaceholderLocator()`
resolve to the component Flow put in that area. With a layout nested in another
one, they match the areas of this layout only.

The placeholder is not a detail: `assertDetailClosed()` passes while it shows.

```java
// View: layout.setDetailPlaceholder(new Span("Select a person"))
assertThat(layout.getDetailPlaceholderLocator()).isVisible();
```

## Overlay mode

When the detail does not fit next to the master area, or the view calls
`setForceOverlay(true)`, the detail covers the master area:

```java
page.setViewportSize(400, 800);
layout.assertOverlayMode();

page.setViewportSize(1400, 800);
layout.assertNotOverlayMode();
```

A backdrop click or `Escape` does not close the detail: it notifies the view,
which closes it.

```java
// View
layout.addBackdropClickListener(e -> layout.setDetail(null));
layout.addDetailEscapePressListener(e -> layout.setDetail(null));
```

```java
// Test
layout.clickBackdrop();      // or layout.pressEscape()
layout.assertDetailClosed();
```

`assertOverlayContainment(…)` checks what the overlay covers:

```java
// View: layout.setOverlayContainment(MasterDetailLayout.OverlayContainment.PAGE)
layout.assertOverlayContainment(MasterDetailLayoutElement.OVERLAY_CONTAINMENT_PAGE);
```

## Orientation and expanding areas

```java
layout.assertOrientation(MasterDetailLayoutElement.ORIENTATION_VERTICAL);
```

`setExpandMaster(true)` and `setExpandDetail(true)` have no method of their own.
Assert the attribute:

```java
assertThat(layout.getLocator()).hasAttribute("expand-master", "");
```

## Pitfalls

- A closing detail is animated: `hasDetail()` can still return `true` and the
  detail can stay in the DOM until the animation ends. Use `assertDetailClosed()`.
- With neither a detail nor a placeholder, the layout is never in overlay mode,
  however small it is. Open the detail before asserting it.
- `pressEscape()` needs the focus in the detail. The component moves it there
  only when the detail opens in overlay mode and holds something focusable.
  Otherwise, focus a component of the detail first. With the focus in a layout
  nested in the detail, only the nested layout reacts.
- `clickBackdrop()` fails when there is no backdrop to click: no open detail, no
  overlay mode, or a detail as large as the layout.

## See also

- [Split Layout](SplitLayoutElement.md), [App Layout](AppLayoutElement.md)
- [Finding components](../guide/finding-components.md),
  [Actions and waiting](../guide/actions-and-waiting.md),
  [Assertions](../guide/assertions.md), [Core concepts](../guide/core-concepts.md)
- Full example: [MasterDetailLayoutViewIT](../../src/test/java/org/vaadin/addons/dramafinder/tests/it/MasterDetailLayoutViewIT.java)
