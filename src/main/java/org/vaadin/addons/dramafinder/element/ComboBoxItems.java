package org.vaadin.addons.dramafinder.element;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.TimeoutError;
import org.vaadin.addons.dramafinder.element.utils.ItemLocator;

/**
 * Finds the items a combo box offers in its overlay and reads their labels, for
 * {@link ComboBoxElement} and {@link MultiSelectComboBoxElement}.
 * <p>
 * A Flow combo box loads its items a page at a time, and the web component keeps a
 * placeholder for every item it has not loaded yet. The labels are read from the
 * component's {@code filteredItems}; while a placeholder remains, the overlay's
 * scroller is moved to it so the component requests that page, and the read waits
 * until the page has arrived. Labels are kept as they are seen, because the component
 * drops pages it has scrolled away from.
 * <p>
 * Depends on the web component's private {@code _scroller} (the overlay's
 * {@code vaadin-combo-box-scroller}), as {@link GridElement} depends on the grid's
 * private scrolling API: both {@code vaadin-combo-box} and
 * {@code vaadin-multi-select-combo-box} hold the items and the scroller themselves.
 */
final class ComboBoxItems {

    // One read of the component: whether it is loading, and the label of each item in
    // filteredItems. A placeholder for an item not loaded yet is an object with no own field
    // and reads as null; a loaded item without a label reads as "".
    private static final String STATE_JS = """
            el => {
                const path = el.itemLabelPath || 'label';
                const label = i => {
                    if (i === undefined || i === null) return null;
                    if (typeof i !== 'object') return String(i);
                    if (Object.keys(i).length === 0) return null;
                    const l = i[path];
                    return l === undefined || l === null ? '' : String(l);
                };
                return { loading: !!el.loading, labels: (el.filteredItems || []).map(label) };
            }""";

    // Scroll the overlay to an item, which makes the component request the page holding it
    private static final String SCROLL_JS = "(el, index) => el._scroller.scrollIntoView(index)";

    private record State(boolean loading, List<String> labels) {
    }

    private final Locator locator;
    private final String itemSelector;

    /**
     * The items of one combo box.
     *
     * @param locator the combo box host
     * @param itemTag the tag of its items
     */
    ComboBoxItems(Locator locator, String itemTag) {
        this.locator = locator;
        // The virtual list keeps the item elements it does not use in the DOM, hidden
        this.itemSelector = itemTag + ":not([hidden])";
    }

    /**
     * Locator for the items the overlay shows.
     *
     * @return a locator of every visible item
     */
    Locator visible() {
        return locator.locator(itemSelector);
    }

    /**
     * Locator for a dropdown item, matched on its full label. {@code "Option 1"}
     * does not resolve to {@code "Option 10"}, and two visible items sharing the
     * label fail with a Playwright strict-mode error.
     *
     * @param label the item's full label
     * @return the locator of the item
     */
    Locator byLabel(String label) {
        return ItemLocator.byExactText(locator, itemSelector, label);
    }

    /**
     * The item labelled {@code label}, scrolled into the open overlay first when the virtual
     * list has not rendered it: with many items, or a lazy data provider, only the items around
     * the scroll position exist in the DOM.
     *
     * @param label the item's full label
     * @return the locator of the item
     * @throws IllegalStateException if the items do not load before the timeout
     */
    Locator reveal(String label) {
        Locator item = byLabel(label);
        if (item.count() == 0) {
            scrollTo(label);
        }
        return item;
    }

    /**
     * Read every item label of a combo box, opening its overlay for the read if it is closed and
     * closing it again afterwards.
     *
     * @param isOpened whether the overlay is open
     * @param open     opens the overlay
     * @param close    closes the overlay
     * @return the labels, in overlay order
     * @throws IllegalStateException if the items do not load before the timeout, or change while
     *                               they are read
     */
    List<String> read(BooleanSupplier isOpened, Runnable open, Runnable close) {
        boolean wasOpened = isOpened.getAsBoolean();
        if (!wasOpened) {
            open.run();
        }
        try {
            return readAll();
        } finally {
            if (!wasOpened) {
                close.run();
            }
        }
    }

    /**
     * Scroll the open overlay to the first item whose label is exactly {@code label}, so the
     * virtual list renders it and it can be clicked. Pages are loaded in order until the label
     * is found; nothing is scrolled when no item has it, or when the items change while they are
     * searched, which leaves the caller's click to fail or succeed on its own.
     *
     * @param label the item's full label
     * @throws IllegalStateException if the items do not load before the timeout
     */
    private void scrollTo(String label) {
        var seen = new ArrayList<>(awaitState(-1, "the combo box items did not load").labels());
        int found;
        while ((found = seen.indexOf(label)) < 0) {
            int missing = seen.indexOf(null);
            if (missing < 0 || loadPage(seen, missing) != seen.size()) {
                return;
            }
        }
        locator.evaluate(SCROLL_JS, found);
    }

    private List<String> readAll() {
        var seen = new ArrayList<>(awaitState(-1, "the combo box items did not load").labels());
        for (int missing = seen.indexOf(null); missing >= 0; missing = seen.indexOf(null)) {
            int size = loadPage(seen, missing);
            if (size != seen.size()) {
                throw new IllegalStateException("The combo box items changed while they were read: "
                        + seen.size() + " items, then " + size);
            }
        }
        return seen;
    }

    // Scroll to an item not loaded yet, wait for its page and add the page's labels to seen.
    // Returns the number of items now; if it changed, seen no longer fits and is left as it was.
    private int loadPage(List<String> seen, int missing) {
        locator.evaluate(SCROLL_JS, missing);
        var current = awaitState(missing, "combo box item " + missing + " did not load").labels();
        if (current.size() == seen.size()) {
            for (int i = 0; i < current.size(); i++) {
                if (current.get(i) != null) {
                    seen.set(i, current.get(i));
                }
            }
        }
        return current.size();
    }

    // Wait until the component is not loading and, for index >= 0, the item at index has loaded
    private State awaitState(int index, String failure) {
        var last = new State[1];
        try {
            locator.page().waitForCondition(() -> {
                var state = state();
                last[0] = state;
                return !state.loading()
                        && (index < 0 || (index < state.labels().size() && state.labels().get(index) != null));
            });
        } catch (TimeoutError e) {
            throw new IllegalStateException(failure + " before the timeout", e);
        }
        return last[0];
    }

    private State state() {
        var result = (Map<?, ?>) locator.evaluate(STATE_JS);
        var labels = new ArrayList<String>();
        for (Object label : (List<?>) result.get("labels")) {
            labels.add(label == null ? null : label.toString());
        }
        return new State(Boolean.TRUE.equals(result.get("loading")), labels);
    }
}
