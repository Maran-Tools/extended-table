package tools.maran.extendedtable;

import static org.junit.jupiter.api.Assertions.assertNull;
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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import tools.maran.extendedtable.data.Row;
import tools.maran.extendedtable.data.TableType;
import tools.maran.extendedtable.tableview.ExtendedTableView;
import tools.maran.extendedtable.treetableview.ExtendedTreeTableView;

/// Tests the fixed columns of the [ExtendedTableView] and [ExtendedTreeTableView].
///
/// @author Marius Hanl
class FixedColumnTest extends JavaFxTest {

    @DisplayName("Scrolling to a column shows it fully, between the fixed columns and the vertical scroll bar")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testScrollingToAColumnShowsItFully(TableType tableType) {
        runOnFxThread(() -> {
            List<TableColumnBase<?, ?>> columns = IntStream.range(0, 5)
                    .<TableColumnBase<?, ?>>mapToObj(i -> tableType.createColumn("Column " + i, "Value"))
                    .peek(column -> column.setPrefWidth(100)).toList();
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
