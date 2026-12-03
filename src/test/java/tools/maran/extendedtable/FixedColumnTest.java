package tools.maran.extendedtable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import javafx.geometry.Bounds;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.control.Control;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.TableColumnBase;
import javafx.scene.shape.Rectangle;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import tools.maran.extendedtable.data.Row;
import tools.maran.extendedtable.data.TableType;
import tools.maran.extendedtable.tableview.ExtendedTableView;
import tools.maran.extendedtable.tableview.ExtendedTableViewSkin;
import tools.maran.extendedtable.treetableview.ExtendedTreeTableView;
import tools.maran.extendedtable.treetableview.ExtendedTreeTableViewSkin;

/// Tests the fixed columns of the [ExtendedTableView] and [ExtendedTreeTableView].
///
/// @author Marius Hanl
class FixedColumnTest extends ControlTest {

    @DisplayName("A fixed cell stays at the left edge when scrolled and is no longer styled as fixed when unfixed")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testFixedCellStaysAtTheLeftEdgeWhenScrolled(TableType tableType) {
        runOnFxThread(() -> {
            List<TableColumnBase<?, ?>> columns = tableType.createColumns(5, 100);
            Control table = tableType.createTable(columns, List.of(new Row("1", "1", "1")));
            tableType.setFixedColumnCount(table, 1);
            showInStage(table, 300, 200);
            Node fixedCell = tableType.getCell(table, 0, columns.getFirst());
            double minX = cellBounds(fixedCell).getMinX();
            String fixedStyleClass = "fixed-" + tableType.getCellSelector().substring(1);

            ScrollBar hbar = lookupScrollBar(table, Orientation.HORIZONTAL);
            hbar.setValue(hbar.getMax());
            table.layout();
            assertEquals(minX, cellBounds(fixedCell).getMinX());
            assertTrue(fixedCell.getStyleClass().contains(fixedStyleClass));

            tableType.setFixedColumnCount(table, 0);
            table.layout();
            assertFalse(fixedCell.getStyleClass().contains(fixedStyleClass));
        });
    }

    @DisplayName("The fixed columns stay at the left edge when the skin was replaced")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testFixedColumnsStayAtTheLeftEdgeWhenTheSkinWasReplaced(TableType tableType) {
        runOnFxThread(() -> {
            List<TableColumnBase<?, ?>> columns = tableType.createColumns(5, 100);
            Control table = tableType.createTable(columns, List.of(new Row("1", "1", "1")));
            tableType.setFixedColumnCount(table, 1);
            showInStage(table, 300, 200);
            double minX = cellBounds(tableType.getCell(table, 0, columns.getFirst())).getMinX();

            table.setSkin(table instanceof ExtendedTableView<?> tableView ? new ExtendedTableViewSkin<>(tableView)
                    : new ExtendedTreeTableViewSkin<>((ExtendedTreeTableView<?>) table));
            table.applyCss();
            table.layout();
            lookupScrollBar(table, Orientation.HORIZONTAL).setValue(130);
            table.layout();

            assertEquals(minX, cellBounds(tableType.getCell(table, 0, columns.getFirst())).getMinX());
            assertEquals(minX, cellBounds(lookupColumnHeader(table, columns.getFirst())).getMinX());
        });
    }

    @DisplayName("The header of a fixed column stays above its cells when all children of a nested column are hidden")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testFixedHeaderStaysAboveItsCellsNextToAHiddenNestedColumn(TableType tableType) {
        runOnFxThread(() -> {
            List<TableColumnBase<?, ?>> columns = new ArrayList<>(tableType.createColumns(5, 100));
            TableColumnBase<?, ?> child = tableType.createStringColumn();
            columns.add(1, tableType.createNestedColumn("Nested", child));
            Control table = tableType.createTable(columns, List.of(new Row("1", "1", "1")));
            tableType.setFixedColumnCount(table, 2);
            showInStage(table, 300, 200);

            child.setVisible(false);
            table.layout();
            lookupScrollBar(table, Orientation.HORIZONTAL).setValue(120);
            table.layout();

            assertEquals(cellBounds(tableType.getCell(table, 0, columns.get(2))).getMinX(),
                    cellBounds(lookupColumnHeader(table, columns.get(2))).getMinX());
        });
    }

    @DisplayName("The header of a fixed column stays above its cells when scrolled, until it is unfixed")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testFixedHeaderStaysAboveItsCellsWhenScrolled(TableType tableType) {
        runOnFxThread(() -> {
            List<TableColumnBase<?, ?>> columns = tableType.createColumns(5, 100);
            Control table = tableType.createTable(columns, List.of(new Row("1", "1", "1")));
            showInStage(table, 300, 200);
            Node header = lookupColumnHeader(table, columns.getFirst());
            double minX = cellBounds(header).getMinX();

            tableType.setFixedColumnCount(table, 1);
            table.layout();
            lookupScrollBar(table, Orientation.HORIZONTAL).setValue(130);
            table.layout();
            assertEquals(minX, cellBounds(header).getMinX());

            tableType.setFixedColumnCount(table, 0);
            table.layout();
            assertEquals(minX - 130, cellBounds(header).getMinX());

            tableType.setFixedColumnCount(table, 1);
            table.layout();
            assertEquals(minX, cellBounds(header).getMinX());
        });
    }

    @DisplayName("A fixed nested column stays at the left edge with all its children when scrolled")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testFixedNestedColumnStaysAtTheLeftEdgeWithAllItsChildren(TableType tableType) {
        runOnFxThread(() -> {
            List<TableColumnBase<?, ?>> leafColumns = tableType.createColumns(8, 100);
            List<TableColumnBase<?, ?>> columns = new ArrayList<>(leafColumns);
            columns.set(1, tableType.createNestedColumn("Nested", leafColumns.get(1), leafColumns.get(2)));
            columns.remove(2);
            Control table = tableType.createTable(columns, List.of(new Row("1", "1", "1")));
            tableType.setFixedColumnCount(table, 2);
            showInStage(table, 500, 200);
            Node lastNestedCell = tableType.getCell(table, 0, leafColumns.get(2));
            double minX = cellBounds(lastNestedCell).getMinX();
            String fixedStyleClass = "fixed-" + tableType.getCellSelector().substring(1);

            ScrollBar hbar = lookupScrollBar(table, Orientation.HORIZONTAL);
            hbar.setValue(hbar.getMax());
            table.layout();

            assertEquals(minX, cellBounds(lastNestedCell).getMinX());
            assertTrue(lastNestedCell.getStyleClass().contains(fixedStyleClass));
            assertFalse(tableType.getCell(table, 0, leafColumns.getLast()).getStyleClass().contains(fixedStyleClass));
        });
    }

    @DisplayName("A removed column is not kept by the rows")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testRemovedColumnIsNotKept(TableType tableType) throws InterruptedException {
        List<WeakReference<TableColumnBase<?, ?>>> removedColumns = new ArrayList<>();
        runOnFxThread(() -> {
            TableColumnBase<?, ?> column = tableType.createStringColumn();
            Control table = tableType.createTable(List.of(column), List.of(new Row("1", "A", null)));
            showInStage(table, 300, 200);
            tableType.setFixedColumnCount(table, 1);

            for (int i = 0; i < 3; i++) {
                removedColumns.add(new WeakReference<>(column));
                column = tableType.createStringColumn();
                tableType.setColumns(table, column);
                table.layout();
            }
        });

        for (int i = 0; i < 20 && removedColumns.stream().anyMatch(reference -> reference.get() != null); i++) {
            System.gc();
            Thread.sleep(50);
        }

        for (WeakReference<TableColumnBase<?, ?>> removedColumn : removedColumns) {
            assertNull(removedColumn.get());
        }
    }

    @DisplayName("The resize area of a fixed column stays at the right edge of its header when scrolled")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testResizeAreaOfFixedColumnStaysAtItsHeaderWhenScrolled(TableType tableType) {
        runOnFxThread(() -> {
            List<TableColumnBase<?, ?>> columns = tableType.createColumns(5, 100);
            Control table = tableType.createTable(columns, List.of(new Row("1", "1", "1")));
            tableType.setFixedColumnCount(table, 1);
            showInStage(table, 300, 200);

            lookupScrollBar(table, Orientation.HORIZONTAL).setValue(130);
            table.layout();

            Node header = lookupColumnHeader(table, columns.getFirst());
            Node resizeArea = header.getParent().getChildrenUnmodifiable().stream()
                    .filter(node -> node instanceof Rectangle && node.getProperties().containsValue(columns.getFirst()))
                    .findFirst().orElseThrow();
            assertEquals(cellBounds(header).getMaxX(), cellBounds(resizeArea).getCenterX(), 1);
        });
    }

    @DisplayName("The part of a scrolled cell overlapped by the fixed cells is clipped, until it is unfixed")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testScrolledCellIsClippedWhereOverlappedByTheFixedCells(TableType tableType) {
        runOnFxThread(() -> {
            List<TableColumnBase<?, ?>> columns = tableType.createColumns(5, 100);
            Control table = tableType.createTable(columns, List.of(new Row("1", "1", "1")));
            tableType.setFixedColumnCount(table, 1);
            showInStage(table, 300, 200);
            Node scrolledCell = tableType.getCell(table, 0, columns.get(1));
            Node skinClip = scrolledCell.getClip();

            lookupScrollBar(table, Orientation.HORIZONTAL).setValue(30);
            table.layout();
            Rectangle clip = assertInstanceOf(Rectangle.class, scrolledCell.getClip());
            assertEquals(30, clip.getX());
            assertEquals(70, clip.getWidth());
            assertEquals(0, assertInstanceOf(Rectangle.class,
                    tableType.getCell(table, 0, columns.getFirst()).getClip()).getX());

            tableType.setFixedColumnCount(table, 0);
            table.layout();
            assertSame(skinClip, scrolledCell.getClip());
        });
    }

    @DisplayName("Scrolling to a column shows it fully, between the fixed columns and the vertical scroll bar")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testScrollingToAColumnShowsItFully(TableType tableType) {
        runOnFxThread(() -> {
            List<TableColumnBase<?, ?>> columns = tableType.createColumns(5, 100);
            List<Row> rows = IntStream.range(0, 50).mapToObj(i -> new Row("" + i, "" + i, "" + i)).toList();
            Control table = tableType.createTable(columns, rows);
            tableType.setFixedColumnCount(table, 1);
            showInStage(table, 300, 200);

            tableType.scrollIntoView(table, -1, columns.get(2));
            table.layout();
            assertFullyVisible(tableType, table, columns.getFirst(), columns.get(2));

            tableType.scrollIntoView(table, -1, columns.get(4));
            table.layout();
            assertFullyVisible(tableType, table, columns.getFirst(), columns.get(4));

            tableType.scrollIntoView(table, -1, columns.get(1));
            table.layout();
            assertFullyVisible(tableType, table, columns.getFirst(), columns.get(1));
        });
    }

    @DisplayName("Scrolling to a column shows it fully next to a fixed nested column with all its children")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testScrollingToAColumnShowsItFullyNextToAFixedNestedColumn(TableType tableType) {
        runOnFxThread(() -> {
            List<TableColumnBase<?, ?>> leafColumns = tableType.createColumns(8, 100);
            List<TableColumnBase<?, ?>> columns = new ArrayList<>(leafColumns);
            columns.set(1, tableType.createNestedColumn("Nested", leafColumns.get(1), leafColumns.get(2)));
            columns.remove(2);
            List<Row> rows = IntStream.range(0, 50).mapToObj(i -> new Row("" + i, "" + i, "" + i)).toList();
            Control table = tableType.createTable(columns, rows);
            tableType.setFixedColumnCount(table, 2);
            showInStage(table, 500, 200);

            tableType.scrollIntoView(table, -1, leafColumns.getLast());
            table.layout();
            tableType.scrollIntoView(table, -1, leafColumns.get(3));
            table.layout();

            assertFullyVisible(tableType, table, leafColumns.get(2), leafColumns.get(3));
        });
    }

    @DisplayName("Scrolling to a column shows it fully when the cells are wider than the columns, as they are snapped")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testScrollingToAColumnShowsItFullyWhenTheCellsAreSnapped(TableType tableType) {
        runOnFxThread(() -> {
            List<TableColumnBase<?, ?>> columns = tableType.createColumns(10, 100.1);
            List<Row> rows = IntStream.range(0, 50).mapToObj(i -> new Row("" + i, "" + i, "" + i)).toList();
            Control table = tableType.createTable(columns, rows);
            tableType.setFixedColumnCount(table, 1);
            showInStage(table, 300, 200);

            tableType.scrollIntoView(table, -1, columns.getLast());
            table.layout();

            assertFullyVisible(tableType, table, columns.getFirst(), columns.getLast());
        });
    }

    private static void assertFullyVisible(TableType tableType, Control table, TableColumnBase<?, ?> fixedColumn,
            TableColumnBase<?, ?> column) {
        Bounds fixedCell = cellBounds(tableType.getCell(table, 0, fixedColumn));
        ScrollBar vbar = lookupScrollBar(table, Orientation.VERTICAL);
        assertTrue(vbar.isVisible());

        Bounds cell = cellBounds(tableType.getCell(table, 0, column));
        assertTrue(cell.getMinX() >= fixedCell.getMaxX() - 0.5, () -> cell + " behind " + fixedCell);
        assertTrue(cell.getMaxX() <= vbar.localToScene(vbar.getLayoutBounds()).getMinX() + 0.5,
                () -> cell + " behind the vertical scroll bar");
    }

    private static Bounds cellBounds(Node cell) {
        return cell.localToScene(cell.getLayoutBounds());
    }
}
