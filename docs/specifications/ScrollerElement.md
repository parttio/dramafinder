# Scroller

`ScrollerElement` wraps `<vaadin-scroller>` (Flow: `Scroller`), a container with
scrollbars. It lets a test scroll, check the scroll position and direction, and
reach the content.

| | |
|---|---|
| Web component | `<vaadin-scroller>` |
| Flow component | `com.vaadin.flow.component.orderedlayout.Scroller` |
| Wrapper | `org.vaadin.addons.dramafinder.element.ScrollerElement` |
| Typed query | `find(page, ScrollerElement.class)` → `ComponentQuery` |
| API | [ScrollerElement](../../skills/vaadin-playwright-test/api-reference.md#scrollerelement) |

## Finding the component

A scroller has no label or text of its own, so it is usually found by id, test id
or position:

```java
ScrollerElement terms = ScrollerElement.getById(page, "terms");
ScrollerElement byTestId = ScrollerElement.getByTestId(page, "terms");
ScrollerElement inDialog = ScrollerElement.get(dialog.getLocator());   // first in the dialog
ScrollerElement first = ScrollerElement.get(page);                     // first on the page
```

The typed query has the filters every component has:

```java
import static org.vaadin.addons.dramafinder.element.query.ElementQueries.find;

ScrollerElement styled = find(page, ScrollerElement.class).withClassName("terms").single();
```

## Scrolling

```java
// View
Scroller scroller = new Scroller(longText);
scroller.setId("terms");
scroller.setHeight("200px");
```

```java
// Test
ScrollerElement terms = ScrollerElement.getById(page, "terms");
terms.assertScrollTop(0);

terms.scrollTo(0, 120);          // x, y in pixels
terms.assertScrollTop(120);

terms.scrollToBottom();
terms.assertScrolledToBottom();
terms.scrollToTop();
terms.assertNotScrolledToBottom();
terms.assertScrollTop(0);
```

The three scroll methods jump without animation, even with
`scroll-behavior: smooth`, and wait for the server round trip a scroll listener
triggers. A debounced listener answers later: check its effect with a retrying
assertion. `scrollToTop()` and `scrollToBottom()` keep the horizontal position.

The assertions retry, so they also work after the application scrolls, for
example with Flow's `scroller.scrollToBottom()`. The getters `getScrollTop()`,
`getScrollLeft()` and `isScrolledToBottom()` read the position once.

## Scroll direction

```java
// View
scroller.setScrollDirection(Scroller.ScrollDirection.VERTICAL);
```

```java
// Test
terms.assertScrollDirection(ScrollerElement.ScrollDirection.VERTICAL);
```

`ScrollerElement.ScrollDirection` has the values of Flow's enum: `VERTICAL`,
`HORIZONTAL`, `BOTH` (the default) and `NONE`. `getScrollDirection()` returns the
current one.

## Content

`getContentLocator()` is the component passed to `setContent(..)`:

```java
assertThat(terms.getContentLocator()).containsText("Terms of service");
```

## Focus, theme variants and CSS classes

A scroller takes the focus, so that a keyboard user can scroll it:

```java
terms.focus();
page.keyboard().press("End");
terms.assertScrolledToBottom();

terms.assertHasThemeVariant("overflow-indicators");
terms.assertCssClass("terms");
```

## Pitfalls

- `get(page)` often finds the wrong scroller: an application layout usually has
  one in its drawer, before the view's. Use an id or a scope.
- `scrollTo` also scrolls in a direction the user cannot, such as with
  `ScrollDirection.NONE`. Check the direction with `assertScrollDirection`.
- The browser limits `scrollTo` to the scrollable range, so a position past the
  end is not the one `assertScrollTop` sees. Use `assertScrolledToBottom()` for
  the end: its position depends on the size of the scroller and its content.
- In a right-to-left layout the horizontal position is zero or negative:
  `scrollTo(-50, 0)` scrolls 50 pixels to the left.
- `assertScrolledToBottom()` passes when the content fits without scrolling.
- An action on a component inside the scroller needs no scrolling first:
  Playwright scrolls to it.

## See also

- [Virtual List](VirtualListElement.md) and [Grid](GridElement.md), which scroll
  by row
- [App Layout](AppLayoutElement.md), [Split Layout](SplitLayoutElement.md)
- [Finding components](../guide/finding-components.md),
  [Actions and waiting](../guide/actions-and-waiting.md),
  [Assertions](../guide/assertions.md)
- Full example: [ScrollerViewIT](../../src/test/java/org/vaadin/addons/dramafinder/tests/it/ScrollerViewIT.java)
