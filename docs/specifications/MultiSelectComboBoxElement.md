# Multi-Select Combo Box

`MultiSelectComboBoxElement` wraps `<vaadin-multi-select-combo-box>` (Flow:
`MultiSelectComboBox`). It lets a test select and deselect several items by
label, filter the drop-down, assert the selection, reach components rendered
inside items, and check the usual field state.

| | |
|---|---|
| Web component | `<vaadin-multi-select-combo-box>` |
| Flow component | `com.vaadin.flow.component.combobox.MultiSelectComboBox` |
| Wrapper | `org.vaadin.addons.dramafinder.element.MultiSelectComboBoxElement` |
| Typed query | `find(page, MultiSelectComboBoxElement.class)` → `InputFieldQuery` |
| API | [MultiSelectComboBoxElement](../../skills/vaadin-playwright-test/api-reference.md#multiselectcomboboxelement) |

Most of the API mirrors [Combo Box](ComboBoxElement.md); this page focuses on
what differs.

## Finding the component

```java
// By the visible label (exact, case-sensitive) or part of it
MultiSelectComboBoxElement fruits = find(page, MultiSelectComboBoxElement.class).withLabel("Fruits").single();
MultiSelectComboBoxElement lazy = find(page, MultiSelectComboBoxElement.class).withLabelContaining("lazy").single();

// Scoped to a container
MultiSelectComboBoxElement inForm = find(page.locator("#container"), MultiSelectComboBoxElement.class).withLabel("Fruits").single();

// Fallbacks for a field without a visible label
MultiSelectComboBoxElement byId = MultiSelectComboBoxElement.getById(page, "fruits");
MultiSelectComboBoxElement byTestId = MultiSelectComboBoxElement.getByTestId(page, "fruits");

// Typed query: label, placeholder or accessible name
MultiSelectComboBoxElement byPlaceholder =
        find(page, MultiSelectComboBoxElement.class).withPlaceholder("Select items").single();
MultiSelectComboBoxElement unlabelled =
        find(page, MultiSelectComboBoxElement.class).withAccessibleName("Invisible label").single();
```

`withLabel` matches the whole visible label; `withLabelContaining` a
case-insensitive substring. Neither applies `.first()`, and an `aria-label` or a
placeholder is not a label.

## Selecting and deselecting items

```java
// View
MultiSelectComboBox<String> comboBox = new MultiSelectComboBox<>();
comboBox.setItems("Apple", "Banana", "Cherry", "Date", "Elderberry");
comboBox.setLabel("Fruits");
```

```java
// Test
MultiSelectComboBoxElement fruits = find(page, MultiSelectComboBoxElement.class).withLabel("Fruits").single();
fruits.selectItems("Apple", "Cherry");
fruits.assertSelectedItems("Cherry", "Apple");   // any order
fruits.assertSelectedCount(2);
fruits.assertValue("Apple, Cherry");

fruits.deselectItem("Apple");
fruits.assertSelectedItems("Cherry");
```

- `selectItem(label)` / `selectItems(..)` leave each item selected: an item
  already selected is skipped, the others are clicked in the open overlay.
  `deselectItem(label)` / `deselectItems(..)` leave each item unselected the
  same way. `toggleItem(label)` clicks the item whatever its state, as a user
  click does.
- These calls leave the overlay as they found it: closed if it was closed,
  so it does not cover the next action, and open if the test opened it
  (`open()` first, to assert on the overlay between picks). A field the
  application replaced as it took the value is gone by then, so there is
  nothing to close.
- Items match on their whole label: `"Item 1"` does not pick `"Item 10"`.
- `assertSelectedItems(..)` passes when the selection holds exactly these
  labels, in any order. `assertSelectedCount(n)` checks only the number.
- `assertValue(..)` compares the selected labels joined with `", "`;
  `assertValue("")` (or `null`) asserts an empty selection.

## Filtering

`setFilter` types into the input with real key presses and replaces any previous
filter. `filterAndSelectItem(filter, label)` filters, then clicks the item; it
does nothing, not even filter, when the item is already selected.

```java
MultiSelectComboBoxElement fruits = find(page, MultiSelectComboBoxElement.class).withLabel("Filterable MultiSelect").single();
fruits.filterAndSelectItem("Apr", "Apricot");
fruits.assertSelectedItems("Apricot");

fruits.setFilter("Ch");
fruits.assertItemCount(1);   // Cherry
fruits.close();
```

Lazy data providers behave identically: the filter and the selection go
through the server, and every action waits for the round-trip. Selecting or
deselecting an item that is not rendered yet scrolls the overlay to it first.

```java
MultiSelectComboBoxElement lazy = find(page, MultiSelectComboBoxElement.class).withLabel("Lazy MultiSelect").single();
lazy.filterAndSelectItem("Item 250", "Item 250");
lazy.close();
lazy.assertSelectedItems("Item 250");

lazy.setFilter("Item 49");   // Item 49, Item 490 … Item 499
lazy.assertItemCount(11);
lazy.close();
```

`getFilter()` returns the current filter (`""` when there is none). There is no
`filterAndSelectFirstItem` on the multi-select combo box.

## Reading the items and the selection

```java
MultiSelectComboBoxElement fruits = find(page, MultiSelectComboBoxElement.class).withLabel("Fruits").single();
assertEquals(List.of("Apple", "Banana", "Cherry", "Date", "Elderberry"), fruits.getItemLabels());
fruits.assertClosed();       // left as it was

fruits.selectItems("Apple", "Cherry");
List<String> selected = fruits.getSelectedItems();   // read from selectedItems
int count = fruits.getSelectedItemCount();
boolean apple = fruits.isSelected("Apple");          // true
fruits.assertItemSelected("Cherry");
fruits.assertItemNotSelected("Banana");
```

`isSelected(label)`, `assertItemSelected(label)` and
`assertItemNotSelected(label)` read `selectedItems` too, matching the whole
label, so they work with the overlay closed and for an item it has not rendered.

`getItemLabels()` returns every item the drop-down offers for the current
filter, selected or not, loading every page of a lazy data provider; it throws
`IllegalStateException` when the items don't load (for example on a read-only or
disabled field). `assertItemCount(n)` and `getOverlayItemCount()` count the
items **rendered** in the open overlay of this field only.

## Chips

Selected items show as chips in the field. `getChipLocators()` returns the chips
that fit; `getOverflowChipLocator()` the chip that stands for the rest when they
don't.

```java
fruits.selectItems("Apple", "Cherry");
fruits.close();
assertThat(fruits.getChipLocators()).hasCount(2);   // both fit in the field
```

Assert the selection itself with `assertSelectedItems(..)`: which items get a
chip depends on the field's width.

## Components inside items

With a `ComponentRenderer`, `getOverlayItemComponent` returns a typed element for
a component rendered in an item, found by the item's label or its visible index.
The element class must carry `@PlaywrightElement` and have a `Locator`
constructor, which every DramaFinder element has.

```java
// View
comboBox.setRenderer(new ComponentRenderer<>(item -> {
    Button button = new Button("Info " + item);
    button.addClickListener(e -> output.setText("Clicked: " + item));
    return new HorizontalLayout(new Span(item), button);
}));
```

```java
// Test
MultiSelectComboBoxElement custom = find(page, MultiSelectComboBoxElement.class).withLabel("Custom renderer").single();
custom.open();
ButtonElement info = custom.getOverlayItemComponent("Banana", ButtonElement.class);
info.click();
assertThat(page.locator("#custom-renderer-output")).hasText("Clicked: Banana");

ButtonElement first = custom.getOverlayItemComponent(0, ButtonElement.class);
assertThat(first.getLocator()).hasText("Info Apple");
```

Both overloads throw `IllegalArgumentException` when the class has no
`@PlaywrightElement` annotation or cannot be instantiated.

## Clearing the selection

`clear()` clears as a user does: it clicks the clear button when the app shows
it; otherwise it deselects every selected item in the overlay and closes it.
Either way the server value becomes an empty set.

```java
// View
MultiSelectComboBox<String> comboBox = new MultiSelectComboBox<>("Clearable MultiSelect");
comboBox.setItems("Apple", "Banana", "Cherry", "Date");
comboBox.setValue(Set.of("Banana", "Date"));
```

```java
// Test
MultiSelectComboBoxElement clearable = find(page, MultiSelectComboBoxElement.class).withLabel("Clearable MultiSelect").single();
clearable.assertSelectedItems("Banana", "Date");
clearable.clear();
clearable.assertSelectedCount(0);
clearable.assertClosed();

// With setClearButtonVisible(true)
MultiSelectComboBoxElement withButton =
        find(page, MultiSelectComboBoxElement.class).withLabel("MultiSelect with placeholder and clear button").single();
withButton.selectItems("Apple", "Banana");
withButton.close();
withButton.clickClearButton();
withButton.assertSelectedCount(0);
```

Don't clear with `setValue("")`: the `setValue(String)` inherited from the
field mixins only fills the input text and leaves the selection in place.

## Opening and closing

```java
MultiSelectComboBoxElement fruits = find(page, MultiSelectComboBoxElement.class).withLabel("Filterable MultiSelect").single();
fruits.open();               // sets the opened property
fruits.assertOpened();
fruits.assertItemCount(9);
fruits.close();
fruits.assertClosed();
fruits.clickToggleButton();  // clicks the toggle like a user
```

`isOpened()` reads the state without waiting; `getToggleButtonLocator()` returns
the toggle button.

## Field state

```java
MultiSelectComboBoxElement fruits = find(page, MultiSelectComboBoxElement.class).withLabel("Fruits").single();
fruits.assertLabel("Fruits");
fruits.assertHelperHasText("Helper text");
fruits.assertTooltipHasText("Tooltip for multi-select");
fruits.assertCssClass("custom-multi-select");

find(page, MultiSelectComboBoxElement.class).withLabel("MultiSelect with placeholder and clear button").single()
        .assertPlaceholder("Select items");

MultiSelectComboBoxElement readOnly = find(page, MultiSelectComboBoxElement.class).withLabel("Read-only MultiSelect").single();
readOnly.assertReadOnly();
readOnly.assertSelectedItems("Apple", "Cherry");

MultiSelectComboBoxElement toggled = find(page, MultiSelectComboBoxElement.class).withLabel("Enabled/Disabled Field").single();
toggled.assertDisabled();
find(page, ButtonElement.class).withAccessibleName("Enable/Disable").single().click();
toggled.assertEnabled();

// aria-label on the input; null when the name comes from aria-labelledby
find(page, MultiSelectComboBoxElement.class).withAccessibleName("Labelled by").single()
        .assertAriaLabel(null);
```

Validation and theme variants work as on any field:

```java
// View: binder.forField(comboBox).asRequired("Required field").bind("names");
//       comboBox.addThemeVariants(MultiSelectComboBoxVariant.LUMO_SMALL);
MultiSelectComboBoxElement required = find(page, MultiSelectComboBoxElement.class).withLabel("MultiSelect with theme").single();
required.assertTheme("small");
required.assertValid();
find(page, ButtonElement.class).withAccessibleName("Validate").single().click();
required.assertInvalid();
required.assertErrorMessage("Required field");
```

The multi-select combo box also has `assertAllowedCharPattern(..)` and
`focus()` / `assertIsFocused()` (on the input). It has no prefix helpers.

## Pitfalls

- **Only `toggleItem` toggles.** Since 2.2.3, `selectItem(s)`, `deselectItem(s)`
  and `filterAndSelectItem` skip items already in the requested state (issue
  #321); before, each was a plain click. A test that relied on
  `selectItem` deselecting a selected item should call `toggleItem`.
- **The overlay is closed again after a selection** (issue #344). Since
  2.2.5, `selectItem(s)`, `deselectItem(s)`, `toggleItem` and
  `filterAndSelectItem` close the overlay they opened; before, it stayed open
  and covered whatever lay below the field. Calling `close()` afterwards is
  harmless. To keep it open between picks, call `open()` first: an overlay
  that was open before the call stays open.
- **`setValue(..)` does not select.** It is the generic text-field action. Use
  `selectItem(s)` to select and `clear()` to empty the selection.
- **`getValue()` is not the input text.** Unlike the single combo box, it joins
  the selected labels from `selectedItems` with `", "`.
- **Chips depend on the width.** Assert the selection, not the chips.

## See also

- [Combo Box](ComboBoxElement.md), [List Box](ListBoxElement.md),
  [Checkbox Group](CheckboxGroupElement.md)
- [Finding components](../guide/finding-components.md),
  [Assertions](../guide/assertions.md),
  [Actions and waiting](../guide/actions-and-waiting.md),
  [Core concepts](../guide/core-concepts.md)
- Full example: [MultiSelectComboBoxViewIT](../../src/test/java/org/vaadin/addons/dramafinder/tests/it/MultiSelectComboBoxViewIT.java)
