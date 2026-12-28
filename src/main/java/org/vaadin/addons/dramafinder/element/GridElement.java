package org.vaadin.addons.dramafinder.element;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.PlaywrightException;
import com.microsoft.playwright.options.Position;
import org.vaadin.addons.dramafinder.element.query.ComponentQuery;
import org.vaadin.addons.dramafinder.element.query.Findable;
import org.vaadin.addons.dramafinder.element.shared.FocusableElement;
import org.vaadin.addons.dramafinder.element.shared.HasEnabledElement;
import org.vaadin.addons.dramafinder.element.shared.HasStyleElement;
import org.vaadin.addons.dramafinder.element.shared.HasThemeElement;
import org.vaadin.addons.dramafinder.element.utils.IdLocator;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.vaadin.addons.dramafinder.element.utils.AssertionWaits.assertEventually;

/**
 * PlaywrightElement for {@code <vaadin-grid>}.
 * <p>
 * Provides helpers for scrolling, querying visible rows, accessing cell
 * content, and interacting with the grid's header, body and selection.
 * Cell access uses JavaScript evaluation on the grid's internal APIs
 * since body cells live in shadow DOM and are virtualized.
 * <p>
 * A column index counts the visible (non-hidden) columns in display order,
 * from 0 on the left: hidden columns are skipped, a selection column counts,
 * and after the user drags a column to a new place the indexes follow the
 * new order. A column without header text can be found by its id
 * ({@code Column.setId(..)}) with {@link #getColumnIndexById(String)}.
 * Counting the selection column matches TestBench's {@code GridElement}; Flow's
 * {@code Grid.getColumns()} and browserless tests leave it out, so in a multi-select
 * grid their index is one less.
 */
@PlaywrightElement(GridElement.FIELD_TAG_NAME)
public class GridElement extends VaadinElement
        implements FocusableElement, HasStyleElement, HasThemeElement, HasEnabledElement,
        Findable<ComponentQuery<GridElement>> {

    public static final String FIELD_TAG_NAME = "vaadin-grid";

    // Waits in the browser until grid `gs[0]` stops loading, then for its update and two frames so
    // the rows are rendered. True when done, or when the grid is gone; false when it is still
    // loading after 1 s, so the caller can keep waiting with Playwright's timeout. Holds no handle.
    private static final String WAIT_FOR_GRID_JS = """
            async gs => {
                const g = gs[0];
                const frame = () => new Promise(r => requestAnimationFrame(r));
                const until = performance.now() + 1000;
                while (g && g.isConnected && g.hasAttribute('loading')) {
                    if (performance.now() > until) return false;
                    await frame();
                }
                if (!g || !g.isConnected) return true;
                await g.updateComplete;
                await frame();
                await frame();
                return true;
            }
            """;

    // JS expression for the visible leaf columns of grid `g` in display order: what a column index counts
    private static final String VISIBLE_COLUMNS_JS =
            "g._getColumns().filter(c => !c.hidden).sort((a, b) => a._order - b._order)";

    // Per visible column, in display order: the innerText of its cell in the first row of the
    // section (the column's own cell or that of an enclosing group), "" when it has none there,
    // or [row index, cell index] when the cell has no rendered content yet. Null without rows.
    private static final String FIRST_ROW_CELL_TEXTS_JS = """
            (g, [section, cellProperty]) => {
                const rows = [...g.shadowRoot.querySelectorAll(section + ' tr')];
                if (rows.length === 0) return null;
                return %s.map(column => {
                    for (let c = column; c && c.localName.startsWith('vaadin-grid-column'); c = c.parentElement) {
                        const cell = c[cellProperty];
                        if (!cell || cell.parentElement !== rows[0]) continue;
                        const slot = cell.querySelector('slot');
                        const content = slot && g.querySelector(
                                ':scope > vaadin-grid-cell-content[slot="' + CSS.escape(slot.name) + '"]');
                        return content ? content.innerText
                                : [0, [...rows[0].children].indexOf(cell)];
                    }
                    return '';
                });
            }
            """.formatted(VISIBLE_COLUMNS_JS);

    // Per visible column, in display order: its caption cell, i.e. the first cell with non-blank
    // text going from the column's own header cell up through those of its enclosing groups,
    // skipping hidden header rows. Each entry is [text, header row index, th index], with the
    // column's own shown cell (or [-1, -1]) when no cell has text, or ["scroll", row, th] for a
    // cell whose content is not rendered yet.
    private static final String CAPTION_CELLS_JS = """
            g => {
                const rows = [...g.shadowRoot.querySelectorAll('thead tr')];
                const position = cell => [rows.indexOf(cell.parentElement),
                        [...cell.parentElement.querySelectorAll(':scope > th')].indexOf(cell)];
                return %s.map(column => {
                    let own = null;
                    // The column itself (also a selection column, vaadin-grid-flow-selection-column),
                    // then its enclosing groups.
                    for (let c = column; c && (c === column || c.localName.startsWith('vaadin-grid-column'));
                            c = c.parentElement) {
                        const cell = c._headerCell;
                        if (!cell || !rows.includes(cell.parentElement) || cell.parentElement.hidden) continue;
                        const slot = cell.querySelector('slot');
                        const content = slot && g.querySelector(
                                ':scope > vaadin-grid-cell-content[slot="' + CSS.escape(slot.name) + '"]');
                        if (!content) return ['scroll', ...position(cell)];
                        own = own || cell;
                        if (content.innerText.trim()) return [content.innerText, ...position(cell)];
                    }
                    return own ? ['', ...position(own)] : ['', -1, -1];
                });
            }
            """.formatted(VISIBLE_COLUMNS_JS);

    // [whether grid `g` is loading, its total row count, CAPTION_CELLS_JS's entries]
    private static final String SUMMARY_JS = "g => [g.hasAttribute('loading'), g._flatSize, ("
            + CAPTION_CELLS_JS + ")(g)]";

    // Shared by the cell scripts: the light-DOM content assigned to body cell `td` of grid `g`,
    // whether `el` lies fully inside the grid's visible body area and the browser viewport, and a spot of cell content `c`
    // where a click reaches the grid rather than interactive content rendered in the cell (its
    // centre if free, as a user clicks, else the free spot nearest it, the padding last), or null.
    private static final String CELL_HELPERS_JS = """
            const contentOf = (g, td) => {
                const slot = td.querySelector('slot');
                return slot ? g.querySelector(
                        ':scope > vaadin-grid-cell-content[slot="' + CSS.escape(slot.name) + '"]') : null;
            };
            const fullyInView = (g, el) => {
                const r = el.getBoundingClientRect();
                const t = g.$.table.getBoundingClientRect();
                const top = g.$.header.getBoundingClientRect().bottom;
                const bottom = g.$.footer.getBoundingClientRect().top;
                // Also inside the browser viewport, where elementFromPoint can hit it
                return r.left >= Math.max(t.left, 0) - 1 && r.right <= Math.min(t.right, innerWidth) + 1
                        && r.top >= Math.max(top, 0) - 1 && r.bottom <= Math.min(bottom, innerHeight) + 1;
            };
            // An app's own element, a Lit template's say, whose open shadow root a click may be judged
            // by; a Vaadin component's shadow root is its own, any of it may take the click
            const appShadow = e => e.shadowRoot && !e.localName.startsWith('vaadin-') ? e.shadowRoot : null;
            const freePoint = c => {
                const r = c.getBoundingClientRect();
                const w = r.width, h = r.height;
                if (!w || !h) return null;
                const s = getComputedStyle(c);
                const pad = side => Math.max(1, (parseFloat(s['padding' + side]) || 0) / 2);
                // The centre first, as a user clicks, then spots out to the padding and the edges,
                // nearest the centre first
                const xs = [w / 2, w / 4, 3 * w / 4, pad('Left'), w - pad('Right'), 1, w - 1];
                const ys = [h / 2, h / 4, 3 * h / 4, pad('Top'), h - pad('Bottom'), 1, h - 1];
                const off = ([x, y]) => ((x - w / 2) / w) ** 2 + ((y - h / 2) / h) ** 2;
                const points = xs.flatMap(x => ys.map(y => [x, y])).sort((a, b) => off(a) - off(b));
                const interactive = 'a[href], button, input, select, textarea, label, [tabindex], [contenteditable]';
                for (const [x, y] of points) {
                    // From the cell's own root: document's would answer the host of a shadow root
                    // the grid is in, as a template's
                    let hit = c.getRootNode().elementFromPoint(r.left + x, r.top + y);
                    if (!hit || !c.contains(hit)) continue;
                    // What the click lands on inside an app's element, through its nested ones
                    for (let inner; appShadow(hit); hit = inner) {
                        inner = appShadow(hit).elementFromPoint(r.left + x, r.top + y);
                        if (!inner || inner === hit) break;
                    }
                    let safe = true;
                    for (let e = hit; e !== c; e = e.parentElement ?? e.getRootNode().host) {
                        // Other custom elements may be interactive inside their shadow root
                        if (!e || e.matches(interactive) || (e.localName.includes('-') && !appShadow(e))) {
                            safe = false;
                            break;
                        }
                    }
                    if (safe) return { x, y };
                }
                return null;
            };
            """;

    // On a body row `tr`: the content slot name of its cell `index` (-1 for the details cell) and
    // whether the cell is fully in view; null when the row has no such cell.
    private static final String ROW_CELL_JS = """
            (tr, index) => {
                %s
                const g = tr.getRootNode().host;
                const td = index < 0 ? tr.querySelector(':scope > td.details-cell')
                        : tr.querySelectorAll(':scope > td')[index];
                if (!td) return null;
                const slot = td.querySelector('slot');
                return { slot: slot ? slot.name : null, inView: fullyInView(g, td) };
            }
            """.formatted(CELL_HELPERS_JS);

    // On a body row `tr`, from cell `from` on: where to click it. With `checkbox`, the first cell's
    // selection checkbox when it has one ({column: 0, checkbox: true}); else the first data cell,
    // skipping the selection column when `skipSelection`, with a free spot ({column, slot, x, y}).
    // A candidate cell not fully in view gives {scroll: column} unless it is `scrolled`, the cell
    // the caller just scrolled to. Null when no cell has a free spot.
    private static final String ROW_CLICK_TARGET_JS = """
            (tr, [from, checkbox, skipSelection, scrolled]) => {
                %s
                const g = tr.getRootNode().host;
                const cells = [...tr.querySelectorAll(':scope > td:not(.details-cell)')];
                if (checkbox && from === 0 && cells.length) {
                    const first = contentOf(g, cells[0]);
                    if (first && first.querySelector('vaadin-checkbox')) return { column: 0, checkbox: true };
                }
                for (let i = from; i < cells.length; i++) {
                    const td = cells[i];
                    if (skipSelection && td._column && td._column.localName.endsWith('selection-column')) continue;
                    const content = contentOf(g, td);
                    if (!content) continue;
                    if (i !== scrolled && !fullyInView(g, td)) return { scroll: i };
                    const point = freePoint(content);
                    if (point) return { column: i, slot: td.querySelector('slot').name, x: point.x, y: point.y };
                }
                return null;
            }
            """.formatted(CELL_HELPERS_JS);

    // On a cell content element: {checkbox: true} when it holds a selection checkbox, else a free
    // spot {x, y} to click, or null when interactive content covers it all.
    private static final String CELL_CLICK_TARGET_JS = """
            c => {
                %s
                if (c.querySelector('vaadin-checkbox')) return { checkbox: true };
                return freePoint(c);
            }
            """.formatted(CELL_HELPERS_JS);

    // The rendered body row showing flat index `index`, as {aria: its aria-rowindex, ready: fully
    // in view between header and footer with its data loaded, partlyInView}; null when none does.
    // Rows are matched on the index the grid assigns them, so the header row count is not needed.
    private static final String FIND_RENDERED_ROW_JS = """
            (g, index) => {
                const tr = [...g.shadowRoot.querySelectorAll('tbody tr[aria-rowindex]')]
                        .find(r => r.index === index && !r.hidden);
                if (!tr) return null;
                const r = tr.getBoundingClientRect();
                const top = g.$.header.getBoundingClientRect().bottom;
                const bottom = g.$.footer.getBoundingClientRect().top;
                const fullyInView = r.top >= top - 1 && r.bottom <= bottom + 1;
                return {
                    aria: tr.getAttribute('aria-rowindex'),
                    ready: fullyInView && !tr.hasAttribute('loading') && !g.hasAttribute('loading'),
                    partlyInView: r.bottom > top && r.top < bottom
                };
            }
            """;

    // Reads column `column` of every body row from flat index `start` on, a rendered page at a
    // time: read the rendered rows, jump to the first row not read, wait for it to load, repeat.
    // Returns {total, texts: [[row, text]], missing: rows still unrendered after their jump,
    // next: the row to resume from when the grid was still loading after a 1 s wait, else -1}.
    private static final String READ_COLUMN_TEXTS_JS = """
            async (g, [column, start, knownTotal]) => {
                const total = knownTotal >= 0 ? knownTotal : g._flatSize;
                const lastHeaderRow = g.shadowRoot.querySelector('thead tr.last-header-row');
                const headerRows = (lastHeaderRow && parseInt(lastHeaderRow.getAttribute('aria-rowindex'))) || 0;
                const texts = new Map();
                const missing = [];
                const readRendered = () => {
                    for (const tr of g.shadowRoot.querySelectorAll('tbody tr[aria-rowindex]')) {
                        if (tr.hidden || tr.hasAttribute('loading')) continue;
                        const row = parseInt(tr.getAttribute('aria-rowindex')) - 1 - headerRows;
                        const cell = tr.querySelectorAll('td')[column];
                        const slot = cell && cell.querySelector('slot');
                        const content = slot && g.querySelector(
                                ':scope > vaadin-grid-cell-content[slot="' + CSS.escape(slot.name) + '"]');
                        if (content && row >= 0 && row < total) texts.set(row, content.innerText);
                    }
                };
                const frame = () => new Promise(r => requestAnimationFrame(r));
                // Wait until row i is rendered: at once when its data is cached, else after the grid
                // has loaded its page. False when still loading after 1 s.
                const renderRow = async i => {
                    await g.updateComplete;
                    readRendered();
                    if (texts.has(i)) return true;
                    // A page request starts within a frame or two of the scroll
                    await frame();
                    await frame();
                    const until = performance.now() + 1000;
                    while (g.isConnected && g.hasAttribute('loading')) {
                        if (performance.now() > until) return false;
                        await frame();
                    }
                    await g.updateComplete;
                    readRendered();
                    if (texts.has(i)) return true;
                    await frame();
                    await frame();
                    readRendered();
                    return true;
                };
                const result = next => ({ total, texts: [...texts], missing, next });
                readRendered();
                for (let i = start; i < total; i++) {
                    if (texts.has(i)) continue;
                    if (g.isConnected && i < g._flatSize) {
                        g._scrollToFlatIndex(i);
                        if (!(await renderRow(i))) return result(i);
                    }
                    if (!texts.has(i)) missing.push(i);
                }
                return result(-1);
            }
            """;

    /**
     * Create a new {@code GridElement}.
     *
     * @param locator the locator for the {@code <vaadin-grid>} element
     */
    public GridElement(Locator locator) {
        super(locator);
    }

    // ── Static Factory Methods ─────────────────────────────────────────

    /**
     * Get the first {@code GridElement} on the page.
     *
     * @param page the Playwright page
     * @return the first matching {@code GridElement}
     */
    public static GridElement get(Page page) {
        return new GridElement(page.locator(FIELD_TAG_NAME).first());
    }

    /**
     * Get the first {@code GridElement} within a parent locator.
     *
     * @param parent the parent locator to search within
     * @return the first matching {@code GridElement}
     */
    public static GridElement get(Locator parent) {
        return new GridElement(parent.locator(FIELD_TAG_NAME).first());
    }

    // ── Properties / Getters ───────────────────────────────────────────

    /**
     * Get the number of rows currently rendered in the DOM.
     * This may be less than the total row count due to virtualization.
     *
     * @return count of rows currently rendered in the DOM
     */
    public int getRenderedRowCount() {
        return ((Number) locator.evaluate("e => e._getRenderedRows().length")).intValue();
    }

    /**
     * Get the total number of rows (data items) in the grid.
     *
     * @return total item count
     */
    public int getTotalRowCount() {
        return ((Number) locator.evaluate("e => e._flatSize")).intValue();
    }

    /**
     * Get the number of visible (non-hidden) columns.
     *
     * @return visible column count
     */
    public int getColumnCount() {
        return ((Number) locator.evaluate(
                "el => el._getColumns().filter(c => !c.hidden).length")).intValue();
    }

    /**
     * Find the index of the visible column with the given id, the one set with
     * {@code Column.setId(..)} in Flow. The index counts visible columns in display
     * order (see the class description), so it can be passed to
     * {@link #findCell(int, int)} or {@link #findHeaderCell(int)}. A column key
     * ({@code Column.setKey(..)}) stays on the server and cannot be found this way.
     *
     * @param id the column id, matched exactly
     * @return the 0-based column index; empty if no visible column has that id
     *         (the column does not exist or is hidden)
     */
    public OptionalInt findColumnIndexById(String id) {
        if (id == null || id.isEmpty()) {
            throw new IllegalArgumentException("Column id must not be null or empty");
        }
        int index = ((Number) locator.evaluate(
                "(g, id) => " + VISIBLE_COLUMNS_JS + ".findIndex(c => c.id === id)",
                id)).intValue();
        return index < 0 ? OptionalInt.empty() : OptionalInt.of(index);
    }

    /**
     * Get the index of the visible column with the given id, for a column that must
     * exist. {@link #findColumnIndexById(String)} is the variant that may find none.
     *
     * @param id the column id, matched exactly
     * @return the 0-based column index, in display order
     * @throws IllegalArgumentException if no visible column has that id
     */
    public int getColumnIndexById(String id) {
        return findColumnIndexById(id).orElseThrow(() ->
                new IllegalArgumentException("No visible column with id '" + id + "'"));
    }

    /**
     * Get the visible columns in display order, the order a column index counts
     * (see the class description), read in one script.
     * <p>
     * Use it to convert between this class's column indexes, which count a
     * multi-select grid's selection column, and Flow's {@code Grid.getColumns()},
     * which does not: the {@code n}-th Flow column is
     * {@code getColumns().stream().filter(c -> !c.selectionColumn()).toList().get(n)}.
     *
     * @return the visible columns, leftmost first
     */
    @SuppressWarnings("unchecked")
    public List<ColumnInfo> getColumns() {
        var columns = (List<List<Object>>) locator.evaluate("g => " + VISIBLE_COLUMNS_JS
                + ".map(c => [c.id || null, c.localName.endsWith('selection-column')])");
        var result = new ArrayList<ColumnInfo>(columns.size());
        for (int i = 0; i < columns.size(); i++) {
            result.add(new ColumnInfo(i, (String) columns.get(i).get(0),
                    Boolean.TRUE.equals(columns.get(i).get(1))));
        }
        return List.copyOf(result);
    }

    /**
     * Whether the visible column at {@code columnIndex} is the selection
     * (checkbox) column of a multi-select grid.
     *
     * @param columnIndex 0-based visible column index, in display order
     * @return {@code true} for the selection column
     * @throws IllegalArgumentException if no visible column has that index
     */
    public boolean isSelectionColumn(int columnIndex) {
        Object selection = locator.evaluate("(g, i) => { const c = " + VISIBLE_COLUMNS_JS + "[i];"
                + " return c ? c.localName.endsWith('selection-column') : null; }", columnIndex);
        if (selection == null) {
            throw new IllegalArgumentException("No visible column at index " + columnIndex
                    + ": the grid has " + getColumnCount() + " visible columns");
        }
        return Boolean.TRUE.equals(selection);
    }

    /**
     * Get the horizontal alignment of the visible column at {@code columnIndex},
     * its {@code textAlign}: {@code start}, {@code center}, {@code end},
     * {@code left} or {@code right}, as set with Flow's
     * {@code Column.setTextAlign(ColumnTextAlign)}. Read without waiting.
     *
     * @param columnIndex 0-based visible column index, in display order
     * @return the alignment; {@code start} when the column sets none, as that
     *         is how its cells are laid out
     * @throws IllegalArgumentException if no visible column has that index
     */
    public String getColumnTextAlign(int columnIndex) {
        Object align = locator.evaluate("(g, i) => { const c = " + VISIBLE_COLUMNS_JS + "[i];"
                + " return c ? (c.textAlign || 'start') : null; }", columnIndex);
        if (align == null) {
            throw new IllegalArgumentException("No visible column at index " + columnIndex
                    + ": the grid has " + getColumnCount() + " visible columns");
        }
        return (String) align;
    }

    /**
     * Assert the horizontal alignment of the visible column at
     * {@code columnIndex}, as read by {@link #getColumnTextAlign(int)},
     * retrying until it matches or the timeout expires.
     *
     * @param columnIndex 0-based visible column index, in display order
     * @param expected    {@code start}, {@code center}, {@code end},
     *                    {@code left} or {@code right}
     */
    public void assertColumnTextAlign(int columnIndex, String expected) {
        assertEventually(locator.page(), "Column " + columnIndex + " text align",
                () -> getColumnTextAlign(columnIndex), expected);
    }

    /**
     * A visible grid column, as {@link #getColumns()} lists it.
     *
     * @param index           the 0-based column index this class uses, in display
     *                        order, counting the selection column
     * @param id              the column id set with Flow's {@code Column.setId(..)},
     *                        or {@code null} when it has none
     * @param selectionColumn whether it is a multi-select grid's selection column
     */
    public record ColumnInfo(int index, String id, boolean selectionColumn) {
    }

    /**
     * Whether the grid has {@code allRowsVisible} enabled.
     *
     * @return {@code true} if all rows are visible (no vertical scroll)
     */
    public boolean isAllRowsVisible() {
        return Boolean.TRUE.equals(getProperty("allRowsVisible"));
    }

    /**
     * Whether the grid has multi-sort enabled.
     *
     * @return {@code true} if multi-sort is enabled
     */
    public boolean isMultiSort() {
        return Boolean.TRUE.equals(getProperty("multiSort"));
    }

    /**
     * Whether column reordering is allowed.
     *
     * @return {@code true} if column reordering is allowed
     */
    public boolean isColumnReorderingAllowed() {
        return Boolean.TRUE.equals(getProperty("columnReorderingAllowed"));
    }

    // ── Header Access ──────────────────────────────────────────────────


    /**
     * Get the number of header rows. Usually 1, but can be more if there are column groups.
     *
     * @return header row count
     */
    protected int getHeaderRowCount() {
        int rowCount = 0;
        var lastHeaderRow = locator.locator("thead tr.last-header-row").first();
        if (lastHeaderRow.count() > 0) {
            var headerRowIndex = lastHeaderRow.getAttribute("aria-rowIndex");
            if (headerRowIndex != null) {
                rowCount = Integer.parseInt(headerRowIndex);
            }
        }
        return rowCount;
    }

    /**
     * Find the caption cell of a column: its own header cell or, when that is blank, the nearest
     * enclosing column group's cell that has text (see {@link #getColumnCaptions()}). This is the
     * cell holding the column's sorter, also on a grid with a header group row above the captions.
     * A column with no header text gets its own header cell.
     *
     * @param columnIndex 0-based visible column index
     * @return optional header cell element. Empty if no visible column has the given index or the
     *         column has no shown header cell.
     */
    public Optional<HeaderCellElement> findHeaderCell(int columnIndex) {
        if (columnIndex < 0) {
            throw new IllegalArgumentException("Column index must be non-negative");
        }
        var captions = readCaptionCells();
        if (columnIndex >= captions.size() || captions.get(columnIndex).row() < 0) {
            return Optional.empty();
        }
        var caption = captions.get(columnIndex);
        var headerCell = headerCellLocator(caption.row(), caption.th());
        headerCell.scrollIntoViewIfNeeded(); // Scroll into view, to make sure its rendered
        return Optional.of(new HeaderCellElement(headerCell, columnIndex));
    }

    /**
     * Find a column's header cell in a given header row: the column's own cell or that of the
     * column group around it, resolved through the column, so a cell joined over several columns
     * is found for each column it spans and the columns after it keep their own cells.
     *
     * @param headerRowIndex 0-based header row index. Use 0 for the first header row, 1 for the second, etc.
     * @param columnIndex    0-based visible column index.
     * @return optional header cell element, reporting {@code columnIndex} as its column index. Empty
     *         if no visible column has the given index, the row does not exist or is hidden, or the
     *         column has no cell in it.
     */
    public Optional<HeaderCellElement> findHeaderCell(int headerRowIndex, int columnIndex) {
        if (columnIndex < 0) {
            throw new IllegalArgumentException("Column index must be non-negative");
        } else if (headerRowIndex < 0) {
            throw new IllegalArgumentException("Header row index must be non-negative");
        }
        var positions = headerCellPositions(columnIndex);
        if (positions == null) {
            return Optional.empty();
        }
        for (var position : positions) {
            if (position.get(0).intValue() == headerRowIndex) {
                var headerCell = headerCellLocator(headerRowIndex, position.get(1).intValue());
                headerCell.scrollIntoViewIfNeeded(); // Scroll into view, to make sure its rendered
                return Optional.of(new HeaderCellElement(headerCell, columnIndex));
            }
        }
        return Optional.empty();
    }

    /**
     * Find the column whose caption matches the given text (see {@link #getColumnCaptions()}),
     * also on a grid with a header group row above the captions, and return its caption cell.
     * The text of a column group alone does not match; use {@link #findHeaderCellByText(int, String)}
     * with the group's row for that.
     *
     * @param text the caption to find
     * @return optional header cell element, reporting the column's index. Empty if no column has
     *         the given caption.
     */
    public Optional<HeaderCellElement> findHeaderCellByText(String text) {
        if (text == null || text.isEmpty()) {
            throw new IllegalArgumentException("Text must not be null or empty");
        }
        var captions = readCaptionCells();
        for (int i = 0; i < captions.size(); i++) {
            var caption = captions.get(i);
            if (caption.row() < 0) {
                continue;
            }
            var cell = new HeaderCellElement(headerCellLocator(caption.row(), caption.th()), i);
            if (matchesHeaderCell(cell, text)) {
                cell.getTableCellLocator().scrollIntoViewIfNeeded(); // Scroll into view, to make sure its rendered
                return Optional.of(cell);
            }
        }
        return Optional.empty();
    }

    /**
     * Find a header cell by header row index and text content. The cell reports the index of the
     * column it belongs to; a cell joined over several columns reports the first one it spans.
     *
     * @param headerRowIndex 0-based header row index. Use 0 for the first header row, 1 for the second, etc.
     * @param text           the header text to find
     * @return optional header cell element. Empty if no header cell with the given text is found
     *         in the given header row, or the row does not exist or is hidden.
     */
    @SuppressWarnings("unchecked")
    public Optional<HeaderCellElement> findHeaderCellByText(int headerRowIndex, String text) {
        if (text == null || text.isEmpty()) {
            throw new IllegalArgumentException("Text must not be null or empty");
        } else if (headerRowIndex < 0) {
            throw new IllegalArgumentException("Header row index must be non-negative");
        }
        // [index of the th within the row, first visible column it belongs to] for each th of the row
        var cells = (List<List<Number>>) locator.evaluate("""
                (g, rowIndex) => {
                    const row = g.shadowRoot.querySelectorAll('thead tr')[rowIndex];
                    if (!row || row.hidden) return [];
                    const ths = [...row.querySelectorAll(':scope > th')];
                    const columnOf = new Map();
                    %s.forEach((column, index) => {
                        for (let c = column; c && c.localName.startsWith('vaadin-grid-column'); c = c.parentElement) {
                            if (c._headerCell && !columnOf.has(c._headerCell)) columnOf.set(c._headerCell, index);
                        }
                    });
                    return ths.filter(th => columnOf.has(th)).map(th => [ths.indexOf(th), columnOf.get(th)]);
                }
                """.formatted(VISIBLE_COLUMNS_JS), headerRowIndex);
        for (var position : cells) {
            var th = headerCellLocator(headerRowIndex, position.get(0).intValue());
            th.scrollIntoViewIfNeeded(); // Scroll into view, to make sure its rendered
            var cell = new HeaderCellElement(th, position.get(1).intValue());
            if (matchesHeaderCell(cell, text)) {
                return Optional.of(cell);
            }
        }
        return Optional.empty();
    }

    /**
     * Get the header cells of a column in every header row, top row first: the cell of the column
     * itself and those of the column groups around it. In Flow these are the column's cells in
     * every {@code HeaderRow}, e.g. a joined group header above and a filter field in an appended
     * row below; a cell joined over several columns is returned for each column it spans. Scope a
     * lookup to {@link CellElement#getCellContentLocator()} to reach a component in a cell.
     * Every returned cell reports {@code columnIndex} as its column index.
     *
     * @param columnIndex 0-based visible column index, in display order (see the class description)
     * @return the header cells, top row first, leaving out header rows the grid hides because all
     *         their cells are empty; empty if the column has no shown header cell
     * @throws IllegalArgumentException if the column index is negative or no visible column has it
     */
    public List<HeaderCellElement> getHeaderCells(int columnIndex) {
        if (columnIndex < 0) {
            throw new IllegalArgumentException("Column index must be non-negative");
        }
        var positions = headerCellPositions(columnIndex);
        if (positions == null) {
            throw new IllegalArgumentException("No visible column at index " + columnIndex
                    + ": the grid has " + getColumnCount() + " visible columns");
        }
        var cells = new ArrayList<HeaderCellElement>(positions.size());
        for (var position : positions) {
            var th = headerCellLocator(position.get(0).intValue(), position.get(1).intValue());
            th.scrollIntoViewIfNeeded(); // Scroll into view, to make sure its rendered
            cells.add(new HeaderCellElement(th, columnIndex));
        }
        return cells;
    }

    /**
     * [header row index, index of the th within its row] of the column's cell and each enclosing
     * group's cell in shown header rows, top row first; null when no visible column has the index.
     */
    @SuppressWarnings("unchecked")
    private List<List<Number>> headerCellPositions(int columnIndex) {
        return (List<List<Number>>) locator.evaluate("""
                (g, index) => {
                    const column = %s[index];
                    if (!column) return null;
                    const rows = [...g.shadowRoot.querySelectorAll('thead tr')];
                    const positions = [];
                    for (let c = column; c && c.localName.startsWith('vaadin-grid-column'); c = c.parentElement) {
                        const th = c._headerCell;
                        if (!th || !th.parentElement) continue;
                        const row = rows.indexOf(th.parentElement);
                        // The grid hides a header row whose cells are all empty
                        if (row < 0 || th.parentElement.hidden) continue;
                        positions.push([row, [...th.parentElement.querySelectorAll(':scope > th')].indexOf(th)]);
                    }
                    return positions.sort((a, b) => a[0] - b[0]);
                }
                """.formatted(VISIBLE_COLUMNS_JS), columnIndex);
    }

    /**
     * Get one locator for the content of a column's header cells in every shown
     * header row: the column's own cell and those of the column groups around it,
     * e.g. a group header above and a filter field below. Use it to search inside
     * "the column's header", for instance
     * {@code grid.getHeaderContentLocator(1).locator("vaadin-text-field")}.
     * <p>
     * The cells are those {@link #getHeaderCells(int)} returns, read in one
     * script when this is called; the locator matches nothing when the column has
     * no shown header cell.
     *
     * @param columnIndex 0-based visible column index, in display order (see the class description)
     * @return a locator for the {@code vaadin-grid-cell-content} of every header cell of the column
     * @throws IllegalArgumentException if the column index is negative or no visible column has it
     */
    public Locator getHeaderContentLocator(int columnIndex) {
        return sectionContentLocator(columnIndex, "thead", "_headerCell");
    }

    /**
     * Get one locator for the content of a column's footer cells in every shown
     * footer row; the footer counterpart of {@link #getHeaderContentLocator(int)}.
     *
     * @param columnIndex 0-based visible column index, in display order (see the class description)
     * @return a locator for the {@code vaadin-grid-cell-content} of every footer cell of the
     *         column; it matches nothing when the column has no shown footer cell
     * @throws IllegalArgumentException if the column index is negative or no visible column has it
     */
    public Locator getFooterContentLocator(int columnIndex) {
        return sectionContentLocator(columnIndex, "tfoot", "_footerCell");
    }

    @SuppressWarnings("unchecked")
    private Locator sectionContentLocator(int columnIndex, String section, String cellProperty) {
        if (columnIndex < 0) {
            throw new IllegalArgumentException("Column index must be non-negative");
        }
        // Slot names of the column's cell and each enclosing group's cell in shown rows of the section
        var slots = (List<String>) locator.evaluate("""
                (g, [index, section, cellProperty]) => {
                    const column = %s[index];
                    if (!column) return null;
                    const rows = [...g.shadowRoot.querySelectorAll(section + ' tr')];
                    const slots = [];
                    for (let c = column; c && c.localName.startsWith('vaadin-grid-column'); c = c.parentElement) {
                        const cell = c[cellProperty];
                        if (!cell || !rows.includes(cell.parentElement) || cell.parentElement.hidden) continue;
                        const slot = cell.querySelector('slot');
                        if (slot && slot.name) slots.push(slot.name);
                    }
                    return slots;
                }
                """.formatted(VISIBLE_COLUMNS_JS), List.of(columnIndex, section, cellProperty));
        if (slots == null) {
            throw new IllegalArgumentException("No visible column at index " + columnIndex
                    + ": the grid has " + getColumnCount() + " visible columns");
        }
        if (slots.isEmpty()) {
            // A slot attribute that is both present and absent: matches nothing
            return locator.locator(":scope > vaadin-grid-cell-content[slot]:not([slot])");
        }
        var selector = new StringBuilder(":scope > vaadin-grid-cell-content:is(");
        for (int i = 0; i < slots.size(); i++) {
            selector.append(i == 0 ? "" : ", ").append("[slot=\"").append(cssEscape(slots.get(i))).append("\"]");
        }
        return locator.locator(selector.append(")").toString());
    }

    private static String cssEscape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    /**
     * Get the text content of all visible header cells, one per visible column in display
     * order, read from the first header row. A cell joined over several columns (a column group
     * header) is repeated for each column it spans; a column with no cell in that row gets an
     * empty string. The texts are read in one script; a column is scrolled into view only if its
     * cell content is not rendered. On a grid with a header group row above the captions this
     * returns the group texts; use {@link #getColumnCaptions()} for each column's caption.
     *
     * @return list of header cell text contents
     * @throws IllegalStateException if the grid has no header row
     */
    public List<String> getHeaderCellContents() {
        return readFirstRowCellTexts("thead", "_headerCell");
    }

    /**
     * Get the caption of every visible column in display order: the text of the column's own
     * header cell or, when that is blank, of the nearest enclosing column group's cell that has
     * text. Unlike {@link #getHeaderCellContents()}, this reads past a header group row above
     * the captions and a blank row below them (e.g. one holding filter fields), so a grouped grid
     * reports {@code [Id, First Name, Last Name]} rather than the group texts. A column with no
     * header text at all, such as the selection column, gets an empty string. The captions are
     * read in one script; a column is scrolled into view only if its header content is not
     * rendered.
     *
     * @return the caption of each visible column, never {@code null}
     */
    public List<String> getColumnCaptions() {
        return readCaptionCells().stream().map(CaptionCell::text).toList();
    }

    /**
     * Get the total row count and the caption of every visible column together, read in one
     * script: the same values as {@link #getTotalRowCount()} and {@link #getColumnCaptions()},
     * for a caller that wants a grid's outline without two round trips to the browser. Waits
     * for the grid to stop loading (see {@link #waitForGridToStopLoading()}) only when it is
     * loading at the time of the read, and scrolls a column into view only if its header
     * content is not rendered.
     *
     * @return the grid's total row count and column captions, never {@code null}
     */
    @SuppressWarnings("unchecked")
    public Summary getSummary() {
        var value = (List<Object>) locator.evaluate(SUMMARY_JS);
        if (Boolean.TRUE.equals(value.get(0))) {
            waitForGridToStopLoading();
            value = (List<Object>) locator.evaluate(SUMMARY_JS);
        }
        int totalRowCount = ((Number) value.get(1)).intValue();
        var captions = new ArrayList<String>();
        for (var cell : (List<List<Object>>) value.get(2)) {
            if ("scroll".equals(cell.get(0))) {
                // A header cell whose content is not rendered: read the captions the slow way
                return new Summary(totalRowCount, getColumnCaptions());
            }
            captions.add((String) cell.get(0));
        }
        return new Summary(totalRowCount, List.copyOf(captions));
    }

    /**
     * A grid's outline, as read by {@link #getSummary()}.
     *
     * @param totalRowCount  the total number of data items, as {@link #getTotalRowCount()}
     * @param columnCaptions the caption of each visible column in display order, as
     *                       {@link #getColumnCaptions()}
     */
    public record Summary(int totalRowCount, List<String> columnCaptions) {
    }

    /** A column's caption and where its cell is: {@code row} and {@code th} are -1 when it has no shown header cell. */
    private record CaptionCell(String text, int row, int th) {
    }

    @SuppressWarnings("unchecked")
    private List<CaptionCell> readCaptionCells() {
        var values = (List<List<Object>>) locator.evaluate(CAPTION_CELLS_JS);
        boolean scrolled = false;
        for (var value : values) {
            if ("scroll".equals(value.get(0))) {
                headerCellLocator(((Number) value.get(1)).intValue(), ((Number) value.get(2)).intValue())
                        .scrollIntoViewIfNeeded();
                scrolled = true;
            }
        }
        if (scrolled) {
            values = (List<List<Object>>) locator.evaluate(CAPTION_CELLS_JS);
        }
        var cells = new ArrayList<CaptionCell>(values.size());
        for (int i = 0; i < values.size(); i++) {
            var value = values.get(i);
            if ("scroll".equals(value.get(0))) {
                throw new IllegalStateException("The header cell of column " + i + " is not rendered");
            }
            cells.add(new CaptionCell((String) value.get(0), ((Number) value.get(1)).intValue(),
                    ((Number) value.get(2)).intValue()));
        }
        return cells;
    }

    private Locator headerCellLocator(int row, int th) {
        return locator.locator("thead tr").nth(row).locator(":scope > th").nth(th);
    }

    /**
     * Read the text of every visible column's cell in the first header or footer row with one
     * script, scrolling only the cells whose content is not rendered and reading again.
     */
    @SuppressWarnings("unchecked")
    private List<String> readFirstRowCellTexts(String section, String cellProperty) {
        var args = List.of(section, cellProperty);
        var values = (List<Object>) locator.evaluate(FIRST_ROW_CELL_TEXTS_JS, args);
        if (values == null) {
            throw new IllegalStateException("The grid has no " + section + " row");
        }
        boolean scrolled = false;
        for (var value : values) {
            if (value instanceof List<?> position) {
                locator.locator(section + " tr").nth(((Number) position.get(0)).intValue())
                        .locator(":scope > *").nth(((Number) position.get(1)).intValue())
                        .scrollIntoViewIfNeeded();
                scrolled = true;
            }
        }
        if (scrolled) {
            values = (List<Object>) locator.evaluate(FIRST_ROW_CELL_TEXTS_JS, args);
        }
        var texts = new ArrayList<String>(values.size());
        for (int i = 0; i < values.size(); i++) {
            if (!(values.get(i) instanceof String text)) {
                throw new IllegalStateException("The " + section + " cell of column " + i + " is not rendered");
            }
            texts.add(text);
        }
        return texts;
    }

    /**
     * Determine if a header cell matches the given text. By default, compares the trimmed innerText of the cell content.
     * Can be overridden for custom matching logic (e.g. ignoring case, or matching only a part of the text).
     *
     * @param cell the header cell to check
     * @param text the header text to match
     * @return {@code true} if the cell matches the text, {@code false} otherwise
     */
    protected boolean matchesHeaderCell(CellElement cell, String text) {
        return Objects.equals(cell.getCellContentLocator().innerText(), text);
    }

    // ── Footer Access ──────────────────────────────────────────────────

    /**
     * Get the number of footer rows. Usually 0 (no footer) or 1, but can be more if there are column groups.
     *
     * @return footer row count
     */
    protected int getFooterRowCount() {
        return locator.locator("tfoot tr").count();
    }

    /**
     * Find a footer cell by column index.
     * Uses the first footer row.
     *
     * @param columnIndex 0-based visible column index
     * @return optional footer cell element. Empty if no footer cell exists at the given column index.
     */
    public Optional<FooterCellElement> findFooterCell(int columnIndex) {
        return findFooterCell(0, columnIndex);
    }

    /**
     * Find a footer cell by footer row index and column index.
     *
     * @param footerRowIndex 0-based footer row index. Use 0 for the first footer row, 1 for the second, etc.
     * @param columnIndex    0-based visible column index.
     * @return optional footer cell element. Empty if no footer cell exists at the given footer row and column index.
     */
    public Optional<FooterCellElement> findFooterCell(int footerRowIndex, int columnIndex) {
        if (columnIndex < 0) {
            throw new IllegalArgumentException("Column index must be non-negative");
        } else if (footerRowIndex < 0) {
            throw new IllegalArgumentException("Footer row index must be non-negative");
        }

        var footerRow = locator.locator("tfoot tr").nth(footerRowIndex);
        if (footerRow.count() == 0) {
            return Optional.empty();
        }

        var footerCell = footerRow.locator("td").nth(columnIndex);
        if (footerCell.count() > 0) {
            footerCell.scrollIntoViewIfNeeded(); // Scroll into view, to make sure its rendered
            return Optional.of(new FooterCellElement(footerCell, columnIndex));
        }

        return Optional.empty();
    }

    /**
     * Find a footer cell by its text content.
     * Uses the first footer row.
     *
     * @param text the footer text to find
     * @return optional footer cell element. Empty if no footer cell with the given text is found.
     */
    public Optional<FooterCellElement> findFooterCellByText(String text) {
        return findFooterCellByText(0, text);
    }

    /**
     * Find a footer cell by footer row index and text content.
     *
     * @param footerRowIndex 0-based footer row index. Use 0 for the first footer row, 1 for the second, etc.
     * @param text           the footer text to find
     * @return optional footer cell element. Empty if no footer cell with the given text is found in the given footer row.
     */
    public Optional<FooterCellElement> findFooterCellByText(int footerRowIndex, String text) {
        if (text == null || text.isEmpty()) {
            throw new IllegalArgumentException("Text must not be null or empty");
        }
        var footerRow = locator.locator("tfoot tr").nth(footerRowIndex);
        if (footerRow.count() == 0) {
            return Optional.empty();
        }

        var allFooterCells = footerRow.locator("td").all();
        for (int i = 0; i < allFooterCells.size(); i++) {
            var cell = new FooterCellElement(allFooterCells.get(i), i);
            cell.getTableCellLocator().scrollIntoViewIfNeeded(); // Scroll into view, to make sure its rendered
            if (matchesFooterCell(cell, text)) {
                return Optional.of(cell);
            }
        }

        return Optional.empty();
    }

    /**
     * Get the text content of all visible footer cells, one per visible column in display
     * order, read from the first footer row. A cell joined over several columns is repeated for
     * each column it spans; a column with no cell in that row gets an empty string. The texts are
     * read in one script; a column is scrolled into view only if its cell content is not rendered.
     *
     * @return list of footer cell text contents
     * @throws IllegalStateException if the grid has no footer row
     */
    public List<String> getFooterCellContents() {
        return readFirstRowCellTexts("tfoot", "_footerCell");
    }

    /**
     * Determine if a footer cell matches the given text. By default, compares the trimmed innerText of the cell content.
     * Can be overridden for custom matching logic (e.g. ignoring case, or matching only a part of the text).
     *
     * @param cell the footer cell to check
     * @param text the footer text to match
     * @return {@code true} if the cell matches the text, {@code false} otherwise
     */
    protected boolean matchesFooterCell(CellElement cell, String text) {
        return Objects.equals(cell.getCellContentLocator().innerText(), text);
    }

    // ── Cell Content Access ────────────────────────────────────────────

    /**
     * Find a body cell by row index and column index.
     *
     * @param row    row index, starting from 0.
     * @param column column index, starting from 0.
     * @return optional cell element. Empty if no cell exists at the given row and column index.
     */
    public Optional<CellElement> findCell(int row, int column) {
        if (row < 0 || column < 0) {
            throw new IllegalArgumentException("Row and column must be non-negative");
        }

        var rowLocatorOptional = findRow(row);
        if (!rowLocatorOptional.isPresent()) {
            return Optional.empty();
        }

        return Optional.of(rowLocatorOptional.get().getCell(column));
    }

    /**
     * Find a body cell by row index and column header text.
     *
     * @param row              row index, starting from 0.
     * @param columnHeaderText the header text of the column to find.
     * @return optional cell element. Empty if no cell exists at the given row and column header text.
     */
    public Optional<CellElement> findCell(int row, String columnHeaderText) {
        if (row < 0) {
            throw new IllegalArgumentException("Row and column must be non-negative");
        }
        var foundHeaderCell = findHeaderCellByText(columnHeaderText);
        if (!foundHeaderCell.isPresent()) {
            return Optional.empty();
        }

        var rowLocatorOptional = findRow(row);
        if (!rowLocatorOptional.isPresent()) {
            return Optional.empty();
        }

        return findCell(row, foundHeaderCell.get().getColumnIndex());
    }

    /**
     * Find row indexes where the cell in the given column has the given text.
     * Reads the column a rendered page of rows at a time (see {@link #getColumnTexts(int)}), so a
     * lazy grid is scrolled once per page rather than once per row; each cell is compared with
     * {@link #matchesCellText(String, String)}.
     *
     * @param columnIndex the column index to check the cell content in, starting from 0.
     * @param text        the text to match in the cell content.
     * @return list of row indexes where the cell in the given column matches the given text. Empty list if no match is found.
     */
    public List<Integer> findRowIndexesWithColumnText(int columnIndex, String text) {
        if (text == null) {
            throw new IllegalArgumentException("Text must not be null");
        }

        var texts = getColumnTexts(columnIndex);
        var matchingRows = new ArrayList<Integer>();
        for (int i = 0; i < texts.size(); i++) {
            var cellText = texts.get(i);
            if (cellText != null && matchesCellText(cellText, text)) {
                matchingRows.add(i);
            }
        }

        return matchingRows;
    }

    /**
     * Read the rendered text of every body cell in the given column, from the first row to the
     * last. The grid is read a page at a time inside one script: it reads all rows rendered at
     * once, jumps to the first row not read yet, waits in the browser for that page to load and
     * reads again, so a whole column usually costs a single round trip. If the grid is still
     * loading after a short wait, the method waits with Playwright's timeout and resumes. A row
     * that is still not rendered after the jump is looked up on its own, as {@link #findRow(int)}
     * does. Leaves the grid scrolled to wherever the last page was.
     *
     * @param columnIndex the column index, starting from 0.
     * @return the cell texts (the {@code innerText} of the cell content), indexed by row; an
     *         entry is {@code null} when that row could not be rendered. Empty for an empty grid.
     * @throws IllegalArgumentException if the column index is negative, or the grid has rows and the
     *                                  column does not exist
     */
    @SuppressWarnings("unchecked")
    public List<String> getColumnTexts(int columnIndex) {
        if (columnIndex < 0) {
            throw new IllegalArgumentException("Column index must be non-negative");
        }
        List<String> texts = null;
        boolean[] read = null;
        var missing = new ArrayList<Integer>();
        int start = 0;
        int total = -1;
        while (true) {
            var result = (Map<String, Object>) locator.evaluate(READ_COLUMN_TEXTS_JS,
                    List.of(columnIndex, start, total));
            if (texts == null) {
                total = ((Number) result.get("total")).intValue();
                texts = new ArrayList<>(Collections.nCopies(total, null));
                read = new boolean[total];
            }
            for (var pair : (List<List<Object>>) result.get("texts")) {
                int rowIndex = ((Number) pair.get(0)).intValue();
                texts.set(rowIndex, (String) pair.get(1));
                read[rowIndex] = true;
            }
            for (var rowIndex : (List<Number>) result.get("missing")) {
                missing.add(rowIndex.intValue());
            }
            int next = ((Number) result.get("next")).intValue();
            if (next < 0) {
                break;
            }
            // Still loading after the script's own short wait: wait with Playwright's timeout, then resume
            waitForGridToStopLoading();
            start = next;
        }
        if (!missing.isEmpty()) {
            for (int rowIndex : missing) {
                if (read[rowIndex]) {
                    continue;
                }
                // Still not rendered (or its cell has no content yet): fall back to the row path
                var row = findRow(rowIndex);
                if (row.isPresent()) {
                    texts.set(rowIndex, row.get().getCell(columnIndex).getText());
                }
                read[rowIndex] = true;
            }
        }
        return texts;
    }

    /**
     * Find a row by its index.
     * Scrolls the grid only when the row is not rendered or not fully in view, and then waits for
     * the grid to stop loading; a row already in view is returned at once.
     *
     * @param rowIndex row index, starting from 0.
     * @return optional row element. Empty if no row exists at the given index.
     */
    public Optional<RowElement> findRow(int rowIndex) {
        if (rowIndex < 0) {
            throw new IllegalArgumentException("Row index must be non-negative");
        }

        var rendered = findRenderedRow(rowIndex);
        if (rendered == null) {
            // Row not rendered: jump straight to it instead of paging through the
            // rows in between, which could give up on a slow render
            if (!scrollToFlatIndex(rowIndex)) {
                return Optional.empty();
            }
            waitForGridToStopLoading();
            rendered = findRenderedRow(rowIndex);
            if (rendered == null) {
                return Optional.empty();
            }
        }
        var foundRow = locator.locator("tbody tr[aria-rowIndex=\"" + rendered.get("aria") + "\"]").first();
        if (!Boolean.TRUE.equals(rendered.get("ready"))) {
            foundRow.scrollIntoViewIfNeeded();
            waitForGridToStopLoading();
        }

        return Optional.of(new RowElement(foundRow, rowIndex));
    }

    /**
     * Find a row by its index, given the number of header rows.
     *
     * @param rowIndex       row index, starting from 0.
     * @param headerRowCount ignored: the row is found by its index, not by its {@code aria-rowindex}
     * @return optional row element. Empty if no row exists at the given index.
     * @deprecated the header row count is no longer needed; use {@link #findRow(int)}. Will be
     *             removed in 3.0.
     */
    @Deprecated(since = "2.1.0", forRemoval = true)
    protected Optional<RowElement> findRow(int rowIndex, int headerRowCount) {
        return findRow(rowIndex);
    }

    /**
     * Look up, in one script, the rendered body row that shows the given row.
     *
     * @return {@code aria} (the row's {@code aria-rowindex}) and {@code ready} (fully in view with
     *         its data loaded), or {@code null} when no rendered row shows that index
     */
    @SuppressWarnings("unchecked")
    private Map<String, Object> findRenderedRow(int rowIndex) {
        return (Map<String, Object>) locator.evaluate(FIND_RENDERED_ROW_JS, rowIndex);
    }

    /**
     * Scroll the grid so that the row at the given flat index gets rendered.
     *
     * @param flatIndex 0-based index among all rows, counting expanded children in a tree grid
     * @return {@code false} if the index is beyond the last row, {@code true} otherwise
     */
    private boolean scrollToFlatIndex(int flatIndex) {
        return (boolean) locator.evaluate(
                "(g, i) => { if (i >= g._flatSize) return false; g._scrollToFlatIndex(i); return true; }",
                flatIndex);
    }

    /**
     * Determine if a body cell matches the given text, by comparing its rendered text with
     * {@link #matchesCellText(String, String)}.
     *
     * @param cell the body cell to check
     * @param text the text to match in the cell content
     * @return {@code true} if the cell matches the text, {@code false} otherwise
     * @deprecated {@link #findRowIndexesWithColumnText(int, String)} reads a whole column at once
     *             and no longer calls this method; override {@link #matchesCellText(String, String)}
     *             to customise matching.
     */
    @Deprecated(since = "2.0.1", forRemoval = true)
    protected boolean matchesCellContent(CellElement cell, String text) {
        cell.getCellContentLocator().scrollIntoViewIfNeeded(); // Scroll into view, to make sure its rendered
        return matchesCellText(cell.getCellContentLocator().innerText(), text);
    }

    /**
     * Determine if a body cell's rendered text matches the given text. By default, the two must
     * be equal. Override for custom matching logic (e.g. ignoring case, or matching only a part of
     * the text).
     *
     * @param cellText the {@code innerText} of the cell content, never {@code null}
     * @param text     the text to match
     * @return {@code true} if the cell text matches, {@code false} otherwise
     */
    protected boolean matchesCellText(String cellText, String text) {
        return Objects.equals(cellText, text);
    }

    // ── Scroll Actions ─────────────────────────────────────────────────

    /**
     * Scroll the grid so that the given row index becomes visible.
     * Waits for the row to be rendered in the DOM before returning.
     *
     * @param rowIndex the 0-based row index to scroll to
     */
    public void scrollToRow(int rowIndex) {
        var row = findRow(rowIndex);
        if (row.isPresent()) {
            row.get().getRowLocator().scrollIntoViewIfNeeded();
            waitForGridToStopLoading();
        }
    }

    /**
     * Scroll to the very beginning of the grid.
     */
    public void scrollToStart() {
        scrollToRow(0);
    }

    /**
     * Scroll to the very end of the grid.
     */
    public void scrollToEnd() {
        var row = findRow(getTotalRowCount() - 1);
        if (row.isPresent()) {
            row.get().getRowLocator().scrollIntoViewIfNeeded();
            waitForGridToStopLoading();
        }
    }

    /**
     * Select a row by index, clicking it like a user would.
     * Does nothing if the row is already selected.
     * <p>
     * Checks that the row is selected afterwards, so it fails when the selection navigates to
     * another view and the grid is gone: click such a row with {@link RowElement#click()}.
     *
     * @param rowIndex index of the row to select, starting from 0.
     * @throws IllegalArgumentException if no row exists at the given index
     * @throws AssertionError           if the row is not selected after the click, e.g. because the
     *                                  grid has no selection, the server rejected it or the
     *                                  selection navigated away
     */
    public void select(int rowIndex) {
        select(requireRow(rowIndex));
    }

    /**
     * Select the row.
     * You can override this method to implement custom selection logic,
     * for example if you want to select by clicking some other cell than the first one,
     * or if you want to use some modifier keys for selection.
     * <p>
     * Checks that the row is selected afterwards; click a row whose selection navigates away with
     * {@link RowElement#click()} instead.
     *
     * @param row row to select.
     * @throws AssertionError if the row is not selected after the click
     */
    protected void select(RowElement row) {
        if (!row.isSelected()) {
            int rowIndex = row.getRowIndex();
            clickRowForSelection(row);
            try {
                assertEventually(locator.page(), "grid row " + rowIndex
                        + " to be selected after clicking it", row::isSelected);
            } catch (AssertionError e) {
                if (locator.count() == 0) {
                    throw new AssertionError("Expected grid row " + rowIndex + " to be selected after clicking "
                            + "it, but the grid is no longer on the page. If selecting the row navigates to "
                            + "another view, click it with RowElement.click() instead, which does not check "
                            + "the selection", e);
                }
                throw e;
            }
        }
    }

    /**
     * Deselect a row by index, clicking it like a user would.
     * Does nothing if the row is not selected.
     *
     * @param rowIndex index of the row to deselect, starting from 0.
     * @throws IllegalArgumentException if no row exists at the given index
     * @throws AssertionError           if the row is still selected after the click, e.g. because
     *                                  the grid does not allow deselecting
     */
    public void deselect(int rowIndex) {
        deselect(requireRow(rowIndex));
    }

    private RowElement requireRow(int rowIndex) {
        return findRow(rowIndex).orElseThrow(() -> new IllegalArgumentException(
                "No row at index " + rowIndex + ": the grid has " + getTotalRowCount() + " rows"));
    }

    /**
     * Deselect the row.
     * You can override this method to implement custom selection logic,
     * for example if you want to deselect by clicking some other cell than the first one,
     * or if you want to use some modifier keys for deselection.
     *
     * @param row row to deselect.
     * @throws AssertionError if the row is still selected after the click
     */
    protected void deselect(RowElement row) {
        if (row.isSelected()) {
            clickRowForSelection(row);
            assertEventually(locator.page(), "grid row " + row.getRowIndex()
                    + " not to be selected after clicking it", () -> !row.isSelected());
        }
    }

    /**
     * Toggle the selection of a row by clicking it like a user would.
     * Clicks the selection checkbox of the first cell when there is one. Otherwise clicks the first
     * cell that has a spot where a click reaches the grid rather than a component rendered in the
     * cell, its centre if free, else the free spot nearest it, so a cell holding a link or a button
     * still selects the row: the grid ignores clicks on links, buttons and other focusable content,
     * which would only trigger that component.
     * You can override this method to choose the cell to click yourself.
     *
     * @param row row to select or deselect
     * @throws IllegalStateException if interactive content covers every cell of the row, padding included
     */
    protected void clickRowForSelection(RowElement row) {
        var target = findRowClickTarget(row, true, false);
        if (target != null) {
            clickCellForSelection(row.getCell(((Number) target.get("column")).intValue()));
            return;
        }
        throw new IllegalStateException("Cannot select row " + row.getRowIndex() + ": interactive content "
                + "covers every cell, padding included, so any click would hit a component rendered in it; "
                + "override clickRowForSelection or clickCellForSelection to select it another way");
    }

    /**
     * Click the given cell to toggle the selection of its row.
     * Clicks the selection checkbox when the cell holds one, otherwise a spot of the cell that is
     * not covered by interactive content: its centre if free, else the free spot nearest it.
     * You can override this method to implement custom selection logic for given cell.
     *
     * @param cell the body cell to click
     * @throws IllegalStateException if interactive content covers the whole cell, padding included
     */
    protected void clickCellForSelection(CellElement cell) {
        var target = cell.getCellContentLocator().evaluate(CELL_CLICK_TARGET_JS);
        if (target instanceof Map<?, ?> map && Boolean.TRUE.equals(map.get("checkbox"))) {
            cell.getCellContentLocator().locator("vaadin-checkbox").click();
            waitAfterAction();
        } else if (target instanceof Map<?, ?> map) {
            cell.getCellContentLocator().click(new Locator.ClickOptions().setPosition(toPosition(map)));
            waitAfterAction();
        } else {
            throw new IllegalStateException("Cannot click cell " + cell.getColumnIndex() + " for selection: "
                    + "interactive content covers the whole cell, padding included");
        }
        waitForGridToStopLoading();
    }

    /**
     * Find, in one pass over the row's cells in the browser, the cell to click: the first cell's
     * selection checkbox when {@code checkbox} is set and it has one, otherwise the first data cell
     * with a spot free of interactive content. A candidate cell that is not fully in view is
     * scrolled into view first, and the search resumes there.
     *
     * @param row           the row to click
     * @param checkbox      whether to prefer the first cell's selection checkbox
     * @param skipSelection whether to skip the selection column
     * @return {@code column} and either {@code checkbox} or {@code slot}, {@code x} and {@code y};
     *         {@code null} when no cell has a free spot
     */
    @SuppressWarnings("unchecked")
    private Map<String, Object> findRowClickTarget(RowElement row, boolean checkbox, boolean skipSelection) {
        int from = 0;
        int scrolled = -1;
        while (true) {
            var target = (Map<String, Object>) row.getRowLocator().evaluate(ROW_CLICK_TARGET_JS,
                    List.of(from, checkbox, skipSelection, scrolled));
            if (target == null || !target.containsKey("scroll")) {
                return target;
            }
            from = ((Number) target.get("scroll")).intValue();
            scrolled = from;
            row.getCell(from); // scrolls the cell into view
        }
    }

    /**
     * Find where to click a row so the grid sees a click on the row: a free spot of the first data
     * cell, skipping the selection column and cells that interactive content covers entirely.
     *
     * @param row    the row to click
     * @param action what the click is for, used in the failure message
     * @return the cell content to click and the position within it
     * @throws IllegalStateException if no data cell of the row has a free spot
     */
    private RowClickTarget findRowClickTarget(RowElement row, String action) {
        var target = findRowClickTarget(row, false, true);
        if (target == null) {
            throw new IllegalStateException("Cannot " + action + " row " + row.getRowIndex()
                    + ": the row has no data cell with a spot free of interactive content, padding included");
        }
        var cellContent = locator.locator("vaadin-grid-cell-content[slot=\"" + target.get("slot") + "\"]").first();
        return new RowClickTarget(cellContent, toPosition(target));
    }

    private static Position toPosition(Map<?, ?> point) {
        return new Position(((Number) point.get("x")).doubleValue(), ((Number) point.get("y")).doubleValue());
    }

    private record RowClickTarget(Locator cellContent, Position position) {
    }

    /**
     * Get the number of currently selected items.
     *
     * @return selected item count
     */
    public int getSelectedItemCount() {
        return ((Number) getLocator().evaluate(
                "el => el.selectedItems ? el.selectedItems.length : 0")).intValue();
    }

    /**
     * Check if the select-all checkbox is checked.
     *
     * @return {@code true} if the select-all checkbox is checked (and not indeterminate), {@code false} otherwise
     */
    public boolean isSelectAllChecked() {
        var checkbox = getSelectAllCheckboxLocator();
        return checkbox.getAttribute("checked") != null
                && checkbox.getAttribute("indeterminate") == null;
    }

    /**
     * Check if the select-all checkbox is indeterminate.
     *
     * @return {@code true} if the select-all checkbox is indeterminate, {@code false} otherwise
     */
    public boolean isSelectAllIndeterminate() {
        return getSelectAllCheckboxLocator().getAttribute("indeterminate") != null;
    }

    /**
     * Check if the select-all checkbox is unchecked.
     *
     * @return {@code true} if the select-all checkbox is unchecked, {@code false} otherwise
     */
    public boolean isSelectAllUnchecked() {
        return getSelectAllCheckboxLocator().getAttribute("checked") == null;
    }

    /**
     * Check the select-all checkbox.
     * Does nothing if the select-all checkbox is already checked.
     */
    public void checkSelectAll() {
        if (isSelectAllChecked()) {
            return;
        }
        getSelectAllCheckboxLocator().click();
        waitAfterAction();
        waitForGridToStopLoading();
    }

    /**
     * Uncheck the select-all checkbox.
     * Does nothing if the select-all checkbox is already unchecked.
     */
    public void uncheckSelectAll() {
        if (isSelectAllUnchecked()) {
            return;
        }
        getSelectAllCheckboxLocator().click();
        waitAfterAction();
        waitForGridToStopLoading();
    }

    /**
     * Get the select-all checkbox in the header of a multi-select grid's
     * selection column, for its state or its accessible name
     * ({@code i18n.selectAll}, "Select All" by default). Over a lazy data
     * provider the grid keeps the checkbox but hides it; the header cell is then
     * named by {@code i18n.selectAllUnavailable}, see
     * {@link HeaderCellElement#getAccessibleName()}.
     *
     * @return the select-all checkbox
     * @throws IllegalStateException if the grid has no select-all checkbox
     */
    public CheckboxElement getSelectAllCheckbox() {
        return new CheckboxElement(getSelectAllCheckboxLocator());
    }

    /**
     * Get the select-all checkbox element.
     *
     * @return the select-all checkbox element
     */
    private Locator getSelectAllCheckboxLocator() {
        var checkboxLocator = getLocator().locator("vaadin-checkbox.vaadin-grid-select-all-checkbox");
        if (checkboxLocator.count() == 0) {
            throw new IllegalStateException("Select-all checkbox not found in the grid header");
        }
        return checkboxLocator.first();
    }


    /**
     * Open the details of a row by clicking it (see {@link RowElement#click()}), which relies on the
     * grid toggling details on click: Flow's {@code Grid.setDetailsVisibleOnClick(true)}, the default.
     * Does nothing if the details are already open. In a single-select grid the click also selects
     * the row.
     * Override this method if the details are opened another way, for example by a button.
     *
     * @param row row for which to open details
     * @throws AssertionError if the details are not open after the click
     */
    protected void openDetails(RowElement row) {
        if (row.isDetailsOpen()) {
            return;
        }

        row.click();
        assertEventually(locator.page(), "grid row " + row.getRowIndex() + " to have its details open"
                + " after clicking it (details open on click only with setDetailsVisibleOnClick(true);"
                + " override openDetails to open them another way)", row::isDetailsOpen);
    }

    /**
     * Close the details of a row by clicking it (see {@link RowElement#click()}), which relies on the
     * grid toggling details on click: Flow's {@code Grid.setDetailsVisibleOnClick(true)}, the default.
     * Does nothing if the details are already closed.
     * Override this method if the details are closed another way, for example by a button.
     *
     * @param row row for which to close details
     * @throws AssertionError if the details are still open after the click
     */
    protected void closeDetails(RowElement row) {
        if (!row.isDetailsOpen()) {
            return;
        }

        row.click();
        assertEventually(locator.page(), "grid row " + row.getRowIndex() + " to have its details closed"
                + " after clicking it (details toggle on click only with setDetailsVisibleOnClick(true);"
                + " override closeDetails to close them another way)", () -> !row.isDetailsOpen());
    }

    /**
     * Wait for the grid to finish loading after a scroll or other action that triggers loading of new rows.
     * Returns without waiting when the grid is no longer in the DOM, e.g. because a click on a cell
     * navigated to another view.
     */
    public void waitForGridToStopLoading() {
        try {
            // evaluateAll does not wait for the grid, so a grid that is gone returns at once
            if (!Boolean.TRUE.equals(locator.evaluateAll(WAIT_FOR_GRID_JS))) {
                // Still loading after the script's own short wait: poll with Playwright's timeout
                locator.page().waitForCondition(() -> Boolean.TRUE.equals(locator.evaluateAll(
                        "gs => !gs[0] || !gs[0].isConnected || !gs[0].hasAttribute('loading')")));
                locator.evaluateAll(WAIT_FOR_GRID_JS);
            }
        } catch (PlaywrightException e) {
            // The grid was removed, or the page navigated, while waiting
            if (locator.count() > 0) {
                throw e;
            }
        }
    }


    /**
     * Whether the row with the given index is currently scrolled into view
     * (at least partially visible between the header and footer), without
     * triggering any scrolling.
     *
     * @param rowIndex row index, starting from 0.
     * @return {@code true} if the row is rendered and at least partially visible, {@code false} otherwise
     */
    public boolean isRowInView(int rowIndex) {
        if (rowIndex < 0) {
            throw new IllegalArgumentException("Row index must be non-negative");
        }
        var rendered = findRenderedRow(rowIndex);
        return rendered != null && Boolean.TRUE.equals(rendered.get("partlyInView"));
    }

    /**
     * Get the index of the first row that is at least partially scrolled into
     * view between the header and footer, without triggering any scrolling.
     *
     * @return the row index, starting from 0, or {@code -1} when no row is in view
     *         (e.g. an empty grid)
     */
    public int getFirstVisibleRowIndex() {
        return visibleRowIndex("_firstVisibleIndex");
    }

    /**
     * Get the index of the last row that is at least partially scrolled into
     * view between the header and footer, without triggering any scrolling.
     *
     * @return the row index, starting from 0, or {@code -1} when no row is in view
     *         (e.g. an empty grid)
     */
    public int getLastVisibleRowIndex() {
        return visibleRowIndex("_lastVisibleIndex");
    }

    private int visibleRowIndex(String property) {
        Object index = locator.evaluate("(g, p) => { const i = g[p];"
                + " return typeof i === 'number' && i >= 0 ? i : -1; }", property);
        return ((Number) index).intValue();
    }

    // ── Assertions ─────────────────────────────────────────────────────

    /**
     * Assert that the grid has the given total number of rows (data items).
     *
     * @param expected the expected total row count
     */
    public void assertRowCount(int expected) {
        assertEventually(locator.page(), "Grid row count", this::getTotalRowCount, expected);
    }

    /**
     * Assert that the grid has no rows.
     */
    public void assertEmpty() {
        assertRowCount(0);
    }

    /**
     * Assert that the grid has the given number of visible (non-hidden) columns.
     *
     * @param expected the expected visible column count
     */
    public void assertColumnCount(int expected) {
        assertEventually(locator.page(), "Grid column count", this::getColumnCount, expected);
    }

    /**
     * Assert that {@code allRowsVisible} is enabled.
     */
    public void assertAllRowsVisible() {
        assertEventually(locator.page(), "grid to have all rows visible", this::isAllRowsVisible);
    }

    /**
     * Assert that {@code allRowsVisible} is not enabled.
     */
    public void assertNotAllRowsVisible() {
        assertEventually(locator.page(), "grid not to have all rows visible", () -> !isAllRowsVisible());
    }

    /**
     * Assert that multi-sort is enabled.
     */
    public void assertMultiSort() {
        assertEventually(locator.page(), "grid to be multi-sort", this::isMultiSort);
    }

    /**
     * Assert that multi-sort is not enabled.
     */
    public void assertNotMultiSort() {
        assertEventually(locator.page(), "grid not to be multi-sort", () -> !isMultiSort());
    }

    /**
     * Assert that column reordering is allowed.
     */
    public void assertColumnReorderingAllowed() {
        assertEventually(locator.page(), "grid to allow column reordering", this::isColumnReorderingAllowed);
    }

    /**
     * Assert that column reordering is not allowed.
     */
    public void assertColumnReorderingNotAllowed() {
        assertEventually(locator.page(), "grid not to allow column reordering", () -> !isColumnReorderingAllowed());
    }

    /**
     * Assert that the body cell at the given row and column has the given text content.
     * Auto-scrolls the grid if necessary to bring the row into view.
     *
     * @param row      row index, starting from 0.
     * @param column   column index, starting from 0.
     * @param expected the expected cell text content
     */
    public void assertCellContent(int row, int column, String expected) {
        var cell = findCell(row, column);
        if (!cell.isPresent()) {
            throw new AssertionError("No cell found at row " + row + ", column " + column);
        }
        assertThat(cell.get().getCellContentLocator()).hasText(expected);
    }

    /**
     * Assert that the body cell at the given row and column header has the given text content.
     * Auto-scrolls the grid if necessary to bring the row into view.
     *
     * @param row              row index, starting from 0.
     * @param columnHeaderText the header text of the column.
     * @param expected         the expected cell text content
     */
    public void assertCellContent(int row, String columnHeaderText, String expected) {
        var cell = findCell(row, columnHeaderText);
        if (!cell.isPresent()) {
            throw new AssertionError("No cell found at row " + row + ", column '" + columnHeaderText + "'");
        }
        assertThat(cell.get().getCellContentLocator()).hasText(expected);
    }

    /**
     * Assert that a cell exists at the given row and column.
     *
     * @param row    row index, starting from 0.
     * @param column column index, starting from 0.
     */
    public void assertCellPresent(int row, int column) {
        assertEventually(locator.page(), "grid cell at row " + row + ", column " + column + " to be present",
                () -> cellExists(row, column));
    }

    /**
     * Assert that no cell exists at the given row and column.
     *
     * @param row    row index, starting from 0.
     * @param column column index, starting from 0.
     */
    public void assertCellNotPresent(int row, int column) {
        assertEventually(locator.page(), "grid cell at row " + row + ", column " + column + " not to be present",
                () -> !cellExists(row, column));
    }

    /**
     * Whether a cell exists at the given row and column. Unlike {@link #findCell(int, int)},
     * this treats an out-of-range column (which {@code findCell} reports by throwing) as "not present".
     */
    private boolean cellExists(int row, int column) {
        try {
            return findCell(row, column).isPresent();
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * Assert that the visible header cells have exactly the given text contents, in order.
     *
     * @param expected the expected header cell text contents
     */
    public void assertHeaderCellContents(String... expected) {
        assertEventually(locator.page(), "Grid header cell contents", this::getHeaderCellContents,
                List.of(expected));
    }

    /**
     * Assert that the caption cell of the given column (see {@link #findHeaderCell(int)}) has the
     * given text content.
     *
     * @param column   column index, starting from 0.
     * @param expected the expected header cell text content
     */
    public void assertHeaderCell(int column, String expected) {
        var headerCell = findHeaderCell(column);
        if (!headerCell.isPresent()) {
            throw new AssertionError("No header cell found at column " + column);
        }
        assertThat(headerCell.get().getCellContentLocator()).hasText(expected);
    }

    /**
     * Assert that a column with the given caption exists (see {@link #getColumnCaptions()}).
     *
     * @param headerText the caption to look for
     */
    public void assertColumnPresent(String headerText) {
        assertEventually(locator.page(), "Grid column captions", this::getColumnCaptions,
                contents -> findHeaderCellByText(headerText).isPresent(),
                "a header cell with text \"" + headerText + "\"");
    }

    /**
     * Assert that no column with the given caption exists (see {@link #getColumnCaptions()}).
     *
     * @param headerText the caption to look for
     */
    public void assertColumnNotPresent(String headerText) {
        assertEventually(locator.page(), "Grid column captions", this::getColumnCaptions,
                contents -> findHeaderCellByText(headerText).isEmpty(),
                "no header cell with text \"" + headerText + "\"");
    }

    /**
     * Assert that the visible footer cells have exactly the given text contents, in order.
     *
     * @param expected the expected footer cell text contents
     */
    public void assertFooterCellContents(String... expected) {
        assertEventually(locator.page(), "Grid footer cell contents", this::getFooterCellContents,
                List.of(expected));
    }

    /**
     * Assert that the footer cell at the given column has the given text content.
     *
     * @param column   column index, starting from 0.
     * @param expected the expected footer cell text content
     */
    public void assertFooterCell(int column, String expected) {
        var footerCell = findFooterCell(column);
        if (!footerCell.isPresent()) {
            throw new AssertionError("No footer cell found at column " + column);
        }
        assertThat(footerCell.get().getCellContentLocator()).hasText(expected);
    }

    /**
     * Assert that a footer cell with the given text exists.
     *
     * @param footerText the footer text to look for
     */
    public void assertFooterPresent(String footerText) {
        assertEventually(locator.page(), "Grid footer texts", this::getFooterCellContents,
                contents -> findFooterCellByText(footerText).isPresent(),
                "a footer cell with text \"" + footerText + "\"");
    }

    /**
     * Assert that no footer cell with the given text exists.
     *
     * @param footerText the footer text to look for
     */
    public void assertFooterNotPresent(String footerText) {
        assertEventually(locator.page(), "Grid footer texts", this::getFooterCellContents,
                contents -> findFooterCellByText(footerText).isEmpty(),
                "no footer cell with text \"" + footerText + "\"");
    }

    /**
     * Assert that a row exists at the given index (auto-scrolling if necessary).
     *
     * @param rowIndex row index, starting from 0.
     */
    public void assertRowPresent(int rowIndex) {
        assertEventually(locator.page(), "Grid row count", this::getTotalRowCount,
                count -> findRow(rowIndex).isPresent(), "a row at index " + rowIndex);
    }

    /**
     * Assert that no row exists at the given index.
     *
     * @param rowIndex row index, starting from 0.
     */
    public void assertRowNotPresent(int rowIndex) {
        assertEventually(locator.page(), "Grid row count", this::getTotalRowCount,
                count -> findRow(rowIndex).isEmpty(), "no row at index " + rowIndex);
    }

    /**
     * Assert that the row with the given index is currently scrolled into view.
     *
     * @param rowIndex row index, starting from 0.
     */
    public void assertRowInView(int rowIndex) {
        assertEventually(locator.page(), "grid row " + rowIndex + " to be in view", () -> isRowInView(rowIndex));
    }

    /**
     * Assert that the row with the given index is not currently scrolled into view.
     *
     * @param rowIndex row index, starting from 0.
     */
    public void assertRowNotInView(int rowIndex) {
        assertEventually(locator.page(), "grid row " + rowIndex + " not to be in view", () -> !isRowInView(rowIndex));
    }

    /**
     * Assert that the first row scrolled into view has the given index.
     *
     * @param expected the expected row index, starting from 0, or {@code -1} for no row in view
     */
    public void assertFirstVisibleRow(int expected) {
        assertEventually(locator.page(), "Grid first visible row", this::getFirstVisibleRowIndex, expected);
    }

    /**
     * Assert that the last row scrolled into view has the given index.
     *
     * @param expected the expected row index, starting from 0, or {@code -1} for no row in view
     */
    public void assertLastVisibleRow(int expected) {
        assertEventually(locator.page(), "Grid last visible row", this::getLastVisibleRowIndex, expected);
    }

    /**
     * Assert that the cells in the given column with the given text appear at exactly the given row indexes.
     *
     * @param column   column index, starting from 0.
     * @param text     the text to match in the cell content.
     * @param expected the expected row indexes (in order)
     */
    public void assertRowIndexesWithColumnText(int column, String text, Integer... expected) {
        assertEventually(locator.page(),
                "Grid row indexes with text \"" + text + "\" in column " + column,
                () -> findRowIndexesWithColumnText(column, text), List.of(expected));
    }

    /**
     * Assert that the given number of items are currently selected.
     *
     * @param expected the expected selected item count
     */
    public void assertSelectedItemCount(int expected) {
        assertEventually(locator.page(), "Grid selected item count", this::getSelectedItemCount, expected);
    }

    /**
     * Assert that the row at the given index is selected.
     *
     * @param rowIndex row index, starting from 0.
     */
    public void assertRowSelected(int rowIndex) {
        assertEventually(locator.page(), "grid row " + rowIndex + " to be selected",
                () -> findRow(rowIndex).map(RowElement::isSelected).orElse(false));
    }

    /**
     * Assert that the row at the given index is not selected.
     *
     * @param rowIndex row index, starting from 0.
     */
    public void assertRowNotSelected(int rowIndex) {
        assertEventually(locator.page(), "grid row " + rowIndex + " to be present and not selected",
                () -> findRow(rowIndex).map(row -> !row.isSelected()).orElse(false));
    }

    /**
     * Assert that the select-all checkbox is checked.
     */
    public void assertSelectAllChecked() {
        assertEventually(locator.page(), "grid select-all checkbox to be checked", this::isSelectAllChecked);
    }

    /**
     * Assert that the select-all checkbox is unchecked.
     */
    public void assertSelectAllUnchecked() {
        assertEventually(locator.page(), "grid select-all checkbox to be unchecked", this::isSelectAllUnchecked);
    }

    /**
     * Assert that the select-all checkbox is indeterminate.
     */
    public void assertSelectAllIndeterminate() {
        assertEventually(locator.page(), "grid select-all checkbox to be indeterminate", this::isSelectAllIndeterminate);
    }

    /**
     * Assert that the details panel of the row at the given index is open.
     *
     * @param rowIndex row index, starting from 0.
     */
    public void assertDetailsOpen(int rowIndex) {
        assertEventually(locator.page(), "grid row " + rowIndex + " to have its details open",
                () -> findRow(rowIndex).map(RowElement::isDetailsOpen).orElse(false));
    }

    /**
     * Assert that the details panel of the row at the given index is closed.
     *
     * @param rowIndex row index, starting from 0.
     */
    public void assertDetailsClosed(int rowIndex) {
        assertEventually(locator.page(), "grid row " + rowIndex + " to be present with its details closed",
                () -> findRow(rowIndex).map(row -> !row.isDetailsOpen()).orElse(false));
    }

    /**
     * Represents a cell in the grid, providing access to the table cell (td or th),
     * the cell content (vaadin-grid-cell-content) and the column index.
     */
    public class CellElement {
        private final Locator tableCell;
        private final int columnIndex;
        private final Locator cellContent;
        private final String contentSlotName;

        public CellElement(Locator tableCell, int columnIndex) {
            this.tableCell = tableCell;
            this.columnIndex = columnIndex;

            if (tableCell.count() == 0) {
                throw new IllegalArgumentException("Table cell locator is empty");
            }

            this.contentSlotName = tableCell.locator("slot").first().getAttribute("name");
            this.cellContent = locator.locator("vaadin-grid-cell-content[slot=\"" + contentSlotName + "\"]").first();
        }

        // For a cell whose slot name was already read in the browser
        private CellElement(Locator tableCell, int columnIndex, String contentSlotName) {
            this.tableCell = tableCell;
            this.columnIndex = columnIndex;
            this.contentSlotName = contentSlotName;
            this.cellContent = locator.locator("vaadin-grid-cell-content[slot=\"" + contentSlotName + "\"]").first();
        }

        /**
         * Get the locator for the table cell (td or th).
         *
         * @return the locator for the table cell
         */
        public Locator getTableCellLocator() {
            return tableCell;
        }

        /**
         * Get the column index (0-based) of this cell.
         * Returns -1 for details cells.
         *
         * @return the column index
         */
        public int getColumnIndex() {
            return columnIndex;
        }

        /**
         * Get the locator for the cell content (vaadin-grid-cell-content) assigned to this cell.
         *
         * @return the locator for the cell content
         */
        public Locator getCellContentLocator() {
            return cellContent;
        }

        /**
         * Get the rendered text of the cell content.
         *
         * @return the text of the cell content
         */
        public String getText() {
            return cellContent.innerText();
        }

        /**
         * Assert that the cell content has the given text.
         *
         * @param expected the expected cell text content
         */
        public void assertText(String expected) {
            assertThat(cellContent).hasText(expected);
        }

        /**
         * Get the name of the slot used for the cell content. This is used for accessing the cell content in the grid's shadow DOM.
         *
         * @return the slot name
         */
        public String getContentSlotName() {
            return contentSlotName;
        }

        /**
         * Click the cell content.
         */
        public void click() {
            cellContent.click();
            waitAfterAction();
        }
    }

    /**
     * The sort direction of a grid column, as its {@code vaadin-grid-sorter} shows it:
     * {@code ASCENDING}, {@code DESCENDING} or {@code NONE}.
     */
    public enum SortDirection {
        /** Sorted in ascending order. */
        ASCENDING,
        /** Sorted in descending order. */
        DESCENDING,
        /** Not sorted. */
        NONE
    }

    /**
     * Represents a header cell in the grid, providing access to the table cell (th),
     * the cell content and sorting.
     */
    public class HeaderCellElement extends CellElement {
        // A sorter cycles none, ascending, descending: two clicks reach any direction
        private static final int MAX_SORT_CLICKS = 2;

        public HeaderCellElement(Locator tableCell, int columnIndex) {
            super(tableCell, columnIndex);
        }

        /**
         * Get the accessible name of the header cell (the {@code columnheader}),
         * as the browser computes it and a screen reader announces it: the
         * sorter's name ({@code i18n.sorter}, "Sort by First Name" by default)
         * for a sortable column, the select-all checkbox's name
         * ({@code i18n.selectAll}) or, when that checkbox is hidden,
         * {@code i18n.selectAllUnavailable} for the selection column, otherwise
         * the header text. Read from Playwright's ARIA snapshot of the cell,
         * without waiting.
         *
         * @return the whitespace-normalized name, or {@code null} when the cell
         *         has none
         */
        public String getAccessibleName() {
            return AriaSnapshots.name(getTableCellLocator().ariaSnapshot());
        }

        /**
         * Assert the accessible name of the header cell, as read by
         * {@link #getAccessibleName()}, retrying until it matches or the
         * timeout expires. The comparison is exact and case-sensitive, with
         * whitespace normalized.
         *
         * @param name the expected full name, or {@code null} to assert that
         *             the cell has no accessible name
         */
        public void assertAccessibleName(String name) {
            String expected = name == null ? null : name.strip().replaceAll("\\s+", " ");
            assertEventually(locator.page(), "Header cell accessible name", this::getAccessibleName, expected);
        }

        /**
         * Whether the header cell supports sorting.
         *
         * @return {@code true} if the header cell supports sorting, {@code false} otherwise
         */
        public boolean isSortable() {
            var sorterLocator = getCellContentLocator().locator("vaadin-grid-sorter");
            return sorterLocator.count() > 0;
        }

        /**
         * Click the header cell sorter to sort the column.
         * If the column is not currently sorted, it will be sorted in ascending order.
         */
        public void clickSort() {
            var sorterLocator = getSorterLocator();
            if (sorterLocator.count() == 0) {
                throw new IllegalStateException("Header cell at column index " + getColumnIndex() + " is not sortable");
            }
            sorterLocator.first().click();
            waitAfterAction();
            waitForGridToStopLoading();
        }

        /**
         * Whether the column is currently sorted in ascending order.
         *
         * @return {@code true} if the column is sorted in ascending order, {@code false} otherwise
         */
        public boolean isSortAscending() {
            return getSortDirection() == SortDirection.ASCENDING;
        }

        /**
         * Whether the column is currently sorted in descending order.
         *
         * @return {@code true} if the column is sorted in descending order, {@code false} otherwise
         */
        public boolean isSortDescending() {
            return getSortDirection() == SortDirection.DESCENDING;
        }

        /**
         * Whether the column is currently not sorted.
         *
         * @return {@code true} if the column is not sorted, {@code false} otherwise
         */
        public boolean isNotSorted() {
            return getSortDirection() == SortDirection.NONE;
        }

        /**
         * Assert that the column is sorted in ascending order.
         */
        public void assertSortAscending() {
            assertEventually(locator.page(), "Sort direction of column " + getColumnIndex(),
                    this::sortDirectionForMessage, "asc"::equals, "asc");
        }

        /**
         * Assert that the column is sorted in descending order.
         */
        public void assertSortDescending() {
            assertEventually(locator.page(), "Sort direction of column " + getColumnIndex(),
                    this::sortDirectionForMessage, "desc"::equals, "desc");
        }

        /**
         * Assert that the column is not sorted.
         */
        public void assertNotSorted() {
            assertEventually(locator.page(), "Sort direction of column " + getColumnIndex(),
                    this::sortDirectionForMessage, "none"::equals, "none");
        }

        /**
         * Assert that the column is sorted in the given direction.
         *
         * @param expected the expected direction; {@link SortDirection#NONE} asserts the column is not sorted
         */
        public void assertSortDirection(SortDirection expected) {
            Objects.requireNonNull(expected, "Sort direction must not be null");
            assertEventually(locator.page(), "Sort direction of column " + getColumnIndex(),
                    this::getSortDirection, expected);
        }

        /**
         * Assert that the header cell supports sorting.
         */
        public void assertSortable() {
            assertEventually(locator.page(), "column " + getColumnIndex() + " to be sortable", this::isSortable);
        }

        /**
         * Assert that the header cell does not support sorting.
         */
        public void assertNotSortable() {
            assertEventually(locator.page(), "column " + getColumnIndex() + " not to be sortable",
                    () -> !isSortable());
        }

        /**
         * Sort the column in the given direction by clicking its sorter until it shows that
         * direction, waiting for the grid to load after each click. A sorter cycles
         * none, ascending, descending, so this takes at most two clicks. Does nothing if the
         * column
         * is already sorted that way.
         *
         * @param direction the direction to sort in; {@link SortDirection#NONE} clears the sort
         * @throws IllegalStateException if the header cell has no sorter, or the sorter did not
         *                               reach the direction within two clicks
         */
        public void sort(SortDirection direction) {
            Objects.requireNonNull(direction, "Sort direction must not be null");
            for (int clicks = 0; getSortDirection() != direction; clicks++) {
                if (clicks == MAX_SORT_CLICKS) {
                    throw new IllegalStateException("Column " + getColumnIndex() + " did not reach sort direction "
                            + direction + " after " + MAX_SORT_CLICKS + " sorter clicks; it shows " + getSortDirection());
                }
                clickSort();
            }
        }

        /**
         * Get the current sort direction of the column, read from its sorter.
         *
         * @return the sort direction; {@link SortDirection#NONE} when the column is not sorted
         * @throws IllegalStateException if the header cell has no sorter
         */
        public SortDirection getSortDirection() {
            var direction = getSortDirectionAttribute();
            if ("asc".equals(direction)) {
                return SortDirection.ASCENDING;
            } else if ("desc".equals(direction)) {
                return SortDirection.DESCENDING;
            }
            return SortDirection.NONE;
        }

        // The sort direction as shown in an assertion message: "none" when unsorted.
        private String sortDirectionForMessage() {
            return switch (getSortDirection()) {
                case ASCENDING -> "asc";
                case DESCENDING -> "desc";
                case NONE -> "none";
            };
        }

        // The sorter's direction attribute: "asc", "desc", or null/empty when not sorted
        private String getSortDirectionAttribute() {
            var sorterLocator = getSorterLocator();
            if (sorterLocator.count() == 0) {
                throw new IllegalStateException("Header cell at column index " + getColumnIndex() + " is not sortable");
            }
            return sorterLocator.first().getAttribute("direction");
        }

        /**
         * Get the locator for the vaadin-grid-sorter element in this header cell, if it exists.
         *
         * @return the locator for the vaadin-grid-sorter element, or an empty locator if it doesn't exist
         */
        private Locator getSorterLocator() {
            return getCellContentLocator().locator("vaadin-grid-sorter");
        }
    }

    /**
     * Represents a footer cell in the grid, providing access to the table cell (td)
     * and the cell content.
     */
    public class FooterCellElement extends CellElement {
        public FooterCellElement(Locator tableCell, int columnIndex) {
            super(tableCell, columnIndex);
        }
    }

    /**
     * Represents a row in the grid, providing access to the row locator,
     * row index, and methods for accessing cells and interacting with the row (selection, details).
     */
    public class RowElement {
        private final Locator row;
        private final int rowIndex;

        public RowElement(Locator rowLocator, int rowIndex) {
            if (rowIndex < 0) {
                throw new IllegalArgumentException("Row index must be non-negative");
            }

            this.row = rowLocator;
            this.rowIndex = rowIndex;
        }

        /**
         * Get the locator for the row (tr).
         *
         * @return the locator for the row
         */
        public Locator getRowLocator() {
            return row;
        }

        /**
         * Get the row index (0-based) of this row.
         *
         * @return the row index
         */
        public int getRowIndex() {
            return rowIndex;
        }

        /**
         * Get this row's checkbox in a multi-select grid's selection column,
         * for its state or its accessible name ({@code i18n.selectRow},
         * "Select Row {rowHeader}" by default, with the row header text or the
         * row number in place of {@code {rowHeader}}).
         *
         * @return the row's selection checkbox
         * @throws IllegalStateException if the grid has no visible selection column
         */
        public CheckboxElement getSelectionCheckbox() {
            int selectionColumn = getColumns().stream().filter(ColumnInfo::selectionColumn).findFirst()
                    .orElseThrow(() -> new IllegalStateException("The grid has no visible selection column"))
                    .index();
            return new CheckboxElement(getCell(selectionColumn).getCellContentLocator().locator("vaadin-checkbox"));
        }

        /**
         * Get the cell element for the given column index in this row.
         *
         * @param columnIndex the column index (0-based) of the cell to get
         * @return the cell element for the given column index
         */
        public CellElement getCell(int columnIndex) {
            if (columnIndex < 0) {
                throw new IllegalArgumentException("Column index must be non-negative");
            }

            var cell = resolveCell(row.locator("td").nth(columnIndex), columnIndex);
            if (cell == null) {
                throw new IllegalArgumentException("Column with index " + columnIndex + " does not exist in the row " + rowIndex);
            }
            return cell;
        }

        /**
         * Read the cell's content slot in one script, scrolling the cell into view only when it is
         * not fully in view (it may not be rendered otherwise).
         *
         * @param tableCell   the cell's locator
         * @param columnIndex the column index, -1 for the details cell
         * @return the cell, or {@code null} when the row has no such cell
         */
        @SuppressWarnings("unchecked")
        private CellElement resolveCell(Locator tableCell, int columnIndex) {
            var found = (Map<String, Object>) row.evaluate(ROW_CELL_JS, columnIndex);
            if (found == null) {
                return null;
            }
            if (!Boolean.TRUE.equals(found.get("inView"))) {
                tableCell.scrollIntoViewIfNeeded();
            }
            return new CellElement(tableCell, columnIndex, (String) found.get("slot"));
        }

        /**
         * Get the cell element for the given column header text in this row.
         *
         * @param columnHeaderText the text of the column header
         * @return the cell element for the given column header text
         */
        public CellElement getCell(String columnHeaderText) {
            if (columnHeaderText == null || columnHeaderText.isEmpty()) {
                throw new IllegalArgumentException("Column header text must not be null or empty");
            }
            var foundHeaderCell = findHeaderCellByText(columnHeaderText);
            if (!foundHeaderCell.isPresent()) {
                throw new IllegalArgumentException("Column with header text '" + columnHeaderText + "' does not exist");
            }

            return getCell(foundHeaderCell.get().getColumnIndex());
        }

        /**
         * Get the cell element for the details column in this row.
         *
         * @return the cell element for the details column.
         */
        public CellElement getDetailsCell() {
            var cell = resolveCell(row.locator("td.details-cell").first(), -1);
            if (cell == null) {
                throw new IllegalArgumentException("Details cell does not exist in the row " + rowIndex);
            }
            return cell;
        }

        /**
         * Click this row like a user would, firing the grid's item click.
         * Clicks the first data cell, skipping the selection column, at a spot free of interactive
         * content: its centre if free, as a user clicks, else the free spot nearest it, so a button
         * or link rendered in the cell is not triggered; falls back to the next data cell when
         * interactive content covers a cell entirely. As for a user, the click also toggles the
         * row's selection in a single-select grid, and reaches what the cell's content does on a
         * click, a card opening its item say.
         *
         * @throws IllegalStateException if interactive content covers every data cell of the row
         */
        public void click() {
            var target = findRowClickTarget(this, "click");
            target.cellContent().click(new Locator.ClickOptions().setPosition(target.position()));
            waitAfterAction();
            waitForGridToStopLoading();
        }

        /**
         * Double-click this row like a user would, firing the grid's item double click.
         * Picks the spot to click the same way as {@link #click()}.
         *
         * @throws IllegalStateException if interactive content covers every data cell of the row
         */
        public void doubleClick() {
            var target = findRowClickTarget(this, "double-click");
            target.cellContent().dblclick(new Locator.DblclickOptions().setPosition(target.position()));
            waitAfterAction();
            waitForGridToStopLoading();
        }

        /**
         * Whether this row is selected.
         *
         * @return true if the row is selected, false otherwise
         */
        public boolean isSelected() {
            return row.getAttribute("selected") != null;
        }

        /**
         * Select this row by clicking it like a user would; see {@link GridElement#select(int)}.
         *
         * @throws AssertionError if the row is not selected after the click
         */
        public void select() {
            GridElement.this.select(this);
        }

        /**
         * Deselect this row by clicking it like a user would; see {@link GridElement#deselect(int)}.
         *
         * @throws AssertionError if the row is still selected after the click
         */
        public void deselect() {
            GridElement.this.deselect(this);
        }

        /**
         * Open the details for this row by clicking it.
         * If you need to use a custom way to open the details,
         * override the {@link GridElement#openDetails(RowElement)} method.
         *
         * @throws AssertionError if the details are not open after the click
         */
        public void openDetails() {
            GridElement.this.openDetails(this);
        }

        /**
         * Close the details for this row by clicking it.
         * If you need to use a custom way to close the details,
         * override the {@link GridElement#closeDetails(RowElement)} method.
         *
         * @throws AssertionError if the details are still open after the click
         */
        public void closeDetails() {
            GridElement.this.closeDetails(this);
        }

        /**
         * Whether the details for this row are open.
         *
         * @return true if the details are open, false otherwise
         */
        public boolean isDetailsOpen() {
            return getRowLocator().getAttribute("details-opened") != null;
        }

        /**
         * Assert that this row is selected.
         */
        public void assertSelected() {
            assertEventually(locator.page(), "grid row " + rowIndex + " to be selected", this::isSelected);
        }

        /**
         * Assert that this row is not selected.
         */
        public void assertNotSelected() {
            assertEventually(locator.page(), "grid row " + rowIndex + " not to be selected", () -> !isSelected());
        }

        /**
         * Assert that this row's details panel is open.
         */
        public void assertDetailsOpen() {
            assertEventually(locator.page(), "grid row " + rowIndex + " to have its details open", this::isDetailsOpen);
        }

        /**
         * Assert that this row's details panel is closed.
         */
        public void assertDetailsClosed() {
            assertEventually(locator.page(), "grid row " + rowIndex + " to have its details closed", () -> !isDetailsOpen());
        }
    }

    // ── Lookup by id or test id ────────────────────────────────────────

    /**
     * Get a {@code GridElement} by its {@code id}, searching the entire page.
     * <p>
     * A fallback for a component without a user-visible name: prefer the label or
     * text lookups when there is one. The id must match in full; two components
     * with that id fail with a strict-mode error.
     *
     * @param page the Playwright page
     * @param id   the full {@code id}
     * @return the matching {@code GridElement}
     */
    public static GridElement getById(Page page, String id) {
        return new GridElement(IdLocator.byId(page, FIELD_TAG_NAME, id));
    }

    /**
     * Get a {@code GridElement} by its {@code id}, scoped to the given locator.
     * <p>
     * A fallback for a component without a user-visible name. The id must match in
     * full; two components with that id inside the scope fail with a strict-mode
     * error.
     *
     * @param locator the locator whose subtree is searched
     * @param id      the full {@code id}
     * @return the matching {@code GridElement}
     */
    public static GridElement getById(Locator locator, String id) {
        return new GridElement(IdLocator.byId(locator, FIELD_TAG_NAME, id));
    }

    /**
     * Get a {@code GridElement} by its test id, searching the entire page.
     * <p>
     * The test id is Playwright's test id attribute, {@code data-testid} unless
     * reconfigured — the attribute Flow's {@code Component.setTestId(String)} sets.
     * A fallback for a component without a user-visible name; it must match in
     * full, and two components with that test id fail with a strict-mode error.
     *
     * @param page   the Playwright page
     * @param testId the full test id
     * @return the matching {@code GridElement}
     */
    public static GridElement getByTestId(Page page, String testId) {
        return new GridElement(IdLocator.byTestId(page, FIELD_TAG_NAME, testId));
    }

    /**
     * Get a {@code GridElement} by its test id, scoped to the given locator.
     * <p>
     * See {@link #getByTestId(Page, String)}; only components inside the scope are
     * considered.
     *
     * @param locator the locator whose subtree is searched
     * @param testId  the full test id
     * @return the matching {@code GridElement}
     */
    public static GridElement getByTestId(Locator locator, String testId) {
        return new GridElement(IdLocator.byTestId(locator, FIELD_TAG_NAME, testId));
    }
}
