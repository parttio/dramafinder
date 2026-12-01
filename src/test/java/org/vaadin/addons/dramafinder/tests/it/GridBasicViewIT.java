package org.vaadin.addons.dramafinder.tests.it;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.vaadin.addons.dramafinder.element.GridElement;
import org.vaadin.addons.dramafinder.spring.SpringPlaywrightIT;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
public class GridBasicViewIT extends SpringPlaywrightIT {

    @Override
    public String getView() {
        return "grid-basic";
    }

    @Test
    public void testTitle() {
        assertThat(page).hasTitle("Grid Basic Demo");
    }

    // ── Factory Methods ────────────────────────────────────────────────

    @Test
    public void testGetByPage() {
        GridElement grid = GridElement.get(page);
        grid.assertVisible();
        assertEquals(100, grid.getTotalRowCount());
    }

    @Test
    public void testGetSummary() {
        GridElement.Summary summary = GridElement.getById(page, "basic-grid").getSummary();
        assertEquals(100, summary.totalRowCount());
        assertEquals(List.of("First Name", "Last Name", "Email"), summary.columnCaptions());
    }

    @Test
    public void testGetById() {
        GridElement grid = GridElement.getById(page, "basic-grid");
        grid.assertVisible();
        assertEquals(100, grid.getTotalRowCount());
    }

    @Test
    public void testGetByLocator() {
        GridElement grid = GridElement.get(page.locator("#basic-grid").locator(".."));
        grid.assertVisible();
        assertEquals(100, grid.getTotalRowCount());
    }

    // ── Row Count ──────────────────────────────────────────────────────

    @Test
    public void testRowCount() {
        GridElement grid = GridElement.getById(page, "basic-grid");
        assertEquals(100, grid.getTotalRowCount());
    }

    @Test
    public void testEmptyGrid() {
        GridElement grid = GridElement.getById(page, "empty-grid");
        assertEquals(0, grid.getTotalRowCount());
    }

    // ── Column Count ───────────────────────────────────────────────────

    @Test
    public void testColumnCount() {
        GridElement grid = GridElement.getById(page, "basic-grid");
        assertEquals(3, grid.getColumnCount());
    }

    // ── Headers ────────────────────────────────────────────────────────

    @Test
    public void testHeaderCellContent() {
        GridElement grid = GridElement.getById(page, "basic-grid");
        assertThat(grid.findHeaderCell(0).get().getCellContentLocator()).hasText("First Name");
        assertThat(grid.findHeaderCell(1).get().getCellContentLocator()).hasText("Last Name");
        assertThat(grid.findHeaderCell(2).get().getCellContentLocator()).hasText("Email");
    }

    @Test
    public void testHeaderCellContents() {
        GridElement grid = GridElement.getById(page, "basic-grid");
        List<String> headers = grid.getHeaderCellContents();
        assertEquals(List.of("First Name", "Last Name", "Email"), headers);
    }

    // ── Cell Content ───────────────────────────────────────────────────

    @Test
    public void testCellContentByIndex() {
        GridElement grid = GridElement.getById(page, "basic-grid");

        var firstCell = grid.findCell(0, 0);
        var secondCell = grid.findCell(0, 1);
        var thirdCell = grid.findCell(0, 2);

        assertTrue(firstCell.isPresent());
        assertTrue(secondCell.isPresent());
        assertTrue(thirdCell.isPresent());

        assertThat(firstCell.get().getCellContentLocator()).hasText("First1");
        assertThat(secondCell.get().getCellContentLocator()).hasText("Last1");
        assertThat(thirdCell.get().getCellContentLocator()).hasText("person1@example.com");
    }

    @Test
    public void testCellGetText() {
        GridElement grid = GridElement.getById(page, "basic-grid");

        var cell = grid.findCell(0, 1);

        assertTrue(cell.isPresent());
        assertEquals("Last1", cell.get().getText());
    }

    @Test
    public void testCellAssertText() {
        GridElement grid = GridElement.getById(page, "basic-grid");

        var cell = grid.findCell(0, 1);

        assertTrue(cell.isPresent());
        cell.get().assertText("Last1");
    }

    @Test
    public void testCellContentByHeaderText() {
        GridElement grid = GridElement.getById(page, "basic-grid");

        var firstCell = grid.findCell(0, "First Name");
        var secondCell = grid.findCell(0, "Last Name");
        var thirdCell = grid.findCell(0, "Email");

        assertTrue(firstCell.isPresent());
        assertTrue(secondCell.isPresent());
        assertTrue(thirdCell.isPresent());

        assertThat(firstCell.get().getCellContentLocator()).hasText("First1");
        assertThat(secondCell.get().getCellContentLocator()).hasText("Last1");
        assertThat(thirdCell.get().getCellContentLocator()).hasText("person1@example.com");
    }

    @Test
    public void testVisibleRowCount() {
        GridElement grid = GridElement.getById(page, "basic-grid");
        int visibleCount = grid.getRenderedRowCount();
        assertTrue(visibleCount > 0, "Should have at least one visible row");
        assertTrue(visibleCount < 100, "Should not show all 100 rows");
    }

    // ── All Rows Visible ───────────────────────────────────────────────

    @Test
    public void testAllRowsVisible() {
        GridElement grid = GridElement.getById(page, "all-rows-visible-grid");
        assertTrue(grid.isAllRowsVisible());
        var visibleCount = grid.getRenderedRowCount();
        assertEquals(5, visibleCount, "Should have 5 visible rows");
    }

    @Test
    public void testNotAllRowsVisible() {
        GridElement grid = GridElement.getById(page, "basic-grid");
        assertFalse(grid.isAllRowsVisible());
    }

    // ── Lazy Grid ──────────────────────────────────────────────────────

    @Test
    public void testLazyGridRowCount() {
        GridElement grid = GridElement.getById(page, "lazy-grid");
        assertEquals(10000, grid.getTotalRowCount(), "Should have 10000 visible rows");
    }

    @Test
    public void testLazyGridScrollToDistantRow() {
        GridElement grid = GridElement.getById(page, "lazy-grid");
        var row = grid.findRow(9000);
        assertTrue(row.isPresent());
        assertThat(row.get().getCell(0).getCellContentLocator()).hasText("First9001");
    }

    // ── Column Texts (page at a time) ──────────────────────────────────

    @Test
    public void testGetColumnTexts() {
        GridElement grid = GridElement.getById(page, "basic-grid");
        List<String> texts = grid.getColumnTexts(1);
        assertEquals(100, texts.size());
        for (int i = 0; i < texts.size(); i++) {
            assertEquals("Last" + (i + 1), texts.get(i));
        }
    }

    @Test
    public void testGetColumnTextsOnLazyGrid() {
        GridElement grid = GridElement.getById(page, "small-lazy-grid");
        List<String> texts = grid.getColumnTexts(0);
        assertEquals(300, texts.size());
        for (int i = 0; i < texts.size(); i++) {
            assertEquals("First" + (i + 1), texts.get(i));
        }
    }

    @Test
    public void testFindRowIndexesWithColumnTextOnLazyGrid() {
        GridElement grid = GridElement.getById(page, "small-lazy-grid");
        assertEquals(List.of(249), grid.findRowIndexesWithColumnText(1, "Last250"));
        assertEquals(List.of(), grid.findRowIndexesWithColumnText(1, "Last2500"));
    }

    @Test
    public void testGetColumnTextsOnEmptyGrid() {
        GridElement grid = GridElement.getById(page, "empty-grid");
        assertEquals(List.of(), grid.getColumnTexts(0));
    }

    @Test
    public void testGetColumnTextsRejectsNegativeColumn() {
        GridElement grid = GridElement.getById(page, "basic-grid");
        assertThrows(IllegalArgumentException.class, () -> grid.getColumnTexts(-1));
    }

    // ── CSS Class ──────────────────────────────────────────────────────

    @Test
    public void testCssClass() {
        GridElement grid = GridElement.getById(page, "basic-grid");
        grid.assertCssClass("styled-grid");
    }

    // ── Resolve Column Index ───────────────────────────────────────────

    @Test
    public void testResolveColumnIndex() {
        GridElement grid = GridElement.getById(page, "basic-grid");

        var firstHeaderCell = grid.findHeaderCellByText("First Name");
        var secondHeaderCell = grid.findHeaderCellByText("Last Name");
        var thirdHeaderCell = grid.findHeaderCellByText("Email");

        assertTrue(firstHeaderCell.isPresent());
        assertTrue(secondHeaderCell.isPresent());
        assertTrue(thirdHeaderCell.isPresent());

        assertEquals(0, firstHeaderCell.get().getColumnIndex());
        assertEquals(1, secondHeaderCell.get().getColumnIndex());
        assertEquals(2, thirdHeaderCell.get().getColumnIndex());
    }

    // ── Assertions ─────────────────────────────────────────────────────

    @Test
    public void testAssertRowCount() {
        GridElement grid = GridElement.getById(page, "basic-grid");
        grid.assertRowCount(100);
    }

    @Test
    public void testAssertEmpty() {
        GridElement grid = GridElement.getById(page, "empty-grid");
        grid.assertEmpty();
    }

    @Test
    public void testAssertColumnCount() {
        GridElement grid = GridElement.getById(page, "basic-grid");
        grid.assertColumnCount(3);
    }

    @Test
    public void testAssertAllRowsVisible() {
        GridElement grid = GridElement.getById(page, "all-rows-visible-grid");
        grid.assertAllRowsVisible();
    }

    @Test
    public void testAssertNotAllRowsVisible() {
        GridElement grid = GridElement.getById(page, "basic-grid");
        grid.assertNotAllRowsVisible();
    }

    @Test
    public void testAssertNotMultiSort() {
        GridElement grid = GridElement.getById(page, "basic-grid");
        grid.assertNotMultiSort();
    }

    @Test
    public void testAssertColumnReorderingAllowed() {
        GridElement grid = GridElement.getById(page, "all-rows-visible-grid");
        grid.assertColumnReorderingAllowed();
    }

    @Test
    public void testAssertColumnReorderingNotAllowed() {
        GridElement grid = GridElement.getById(page, "basic-grid");
        grid.assertColumnReorderingNotAllowed();
    }

    @Test
    public void testAssertCellContentByIndex() {
        GridElement grid = GridElement.getById(page, "basic-grid");
        grid.assertCellContent(0, 0, "First1");
        grid.assertCellContent(0, 1, "Last1");
        grid.assertCellContent(0, 2, "person1@example.com");
    }

    @Test
    public void testAssertCellContentByHeaderText() {
        GridElement grid = GridElement.getById(page, "basic-grid");
        grid.assertCellContent(0, "First Name", "First1");
        grid.assertCellContent(0, "Last Name", "Last1");
        grid.assertCellContent(0, "Email", "person1@example.com");
    }

    @Test
    public void testAssertCellPresent() {
        GridElement grid = GridElement.getById(page, "basic-grid");
        grid.assertCellPresent(0, 0);
        grid.assertCellNotPresent(0, 3);
    }

    @Test
    public void testAssertHeaderCellContents() {
        GridElement grid = GridElement.getById(page, "basic-grid");
        grid.assertHeaderCellContents("First Name", "Last Name", "Email");
    }

    @Test
    public void testAssertHeaderCell() {
        GridElement grid = GridElement.getById(page, "basic-grid");
        grid.assertHeaderCell(0, "First Name");
        grid.assertHeaderCell(2, "Email");
    }

    @Test
    public void testAssertColumnPresent() {
        GridElement grid = GridElement.getById(page, "basic-grid");
        grid.assertColumnPresent("Email");
        grid.assertColumnNotPresent("Phone");
    }

    @Test
    public void testAssertHeaderNotSortable() {
        GridElement grid = GridElement.getById(page, "basic-grid");
        grid.findHeaderCell(0).get().assertNotSortable();
    }

    @Test
    public void testAssertRowPresent() {
        GridElement grid = GridElement.getById(page, "basic-grid");
        grid.assertRowPresent(0);
        grid.assertRowPresent(99);
        grid.assertRowNotPresent(100);
    }

    @Test
    public void testAssertRowInView() {
        GridElement grid = GridElement.getById(page, "basic-grid");
        grid.assertRowInView(0);
        grid.assertRowNotInView(99);
    }

    @Test
    public void testVisibleRowIndexes() {
        GridElement grid = GridElement.getById(page, "basic-grid");
        assertEquals(0, grid.getFirstVisibleRowIndex());
        int last = grid.getLastVisibleRowIndex();
        assertTrue(last > 0 && last < 99, "last visible row: " + last);
        assertTrue(grid.isRowInView(last));
        assertFalse(grid.isRowInView(last + 1));

        grid.scrollToEnd();
        grid.assertLastVisibleRow(99);
        assertTrue(grid.getFirstVisibleRowIndex() > 0);
        assertTrue(grid.isRowInView(grid.getFirstVisibleRowIndex()));
        grid.scrollToStart();
        grid.assertFirstVisibleRow(0);
    }

    @Test
    public void testAssertRowIndexesWithColumnText() {
        GridElement grid = GridElement.getById(page, "basic-grid");
        grid.assertRowIndexesWithColumnText(0, "First1", 0);
    }

    @Test
    public void testRowCountMismatchReportsExpectedAndActual() {
        page.setDefaultTimeout(1000);
        GridElement grid = GridElement.getById(page, "basic-grid");
        AssertionError error = assertThrows(AssertionError.class, () -> grid.assertRowCount(12));
        assertEquals("Grid row count mismatch. Expected: <12>, actual: <100>", error.getMessage());
    }

    @Test
    public void testHeaderMismatchReportsActualHeaders() {
        page.setDefaultTimeout(1000);
        GridElement grid = GridElement.getById(page, "basic-grid");
        AssertionError error = assertThrows(AssertionError.class,
                () -> grid.assertColumnPresent("Phone"));
        assertTrue(error.getMessage().contains("Phone"), error.getMessage());
        assertTrue(error.getMessage().contains("[First Name, Last Name, Email]"), error.getMessage());
    }
}
