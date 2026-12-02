package tools.maran.extendedtable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;
import java.util.stream.IntStream;

import javafx.collections.FXCollections;
import javafx.geometry.Orientation;
import javafx.scene.Parent;
import javafx.scene.control.Control;
import javafx.scene.control.TableColumnBase;
import javafx.scene.control.TreeItem;
import javafx.scene.shape.Rectangle;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import tools.maran.extendedtable.data.Row;
import tools.maran.extendedtable.data.TableType;
import tools.maran.extendedtable.treetableview.ExtendedTreeTableView;
import tools.maran.extendedtable.treetableview.column.StringTreeTableColumn;

/// Tests that a table does not request another layout by its own layout, which would never end.
///
/// @author Marius Hanl
class IdleLayoutTest extends ControlTest {

    @DisplayName("A row still lays out when a layout is requested after its layout")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testRowStillLaysOutWhenRequested(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> column = tableType.createStringColumn();
            column.setPrefWidth(100);
            Control table = tableType.createTable(List.of(column), List.of(new Row("1", "1", "1")));
            showInStage(table, 300, 200);

            column.setPrefWidth(150);
            table.layout();

            assertEquals(150, tableType.getCell(table, 0, column).getWidth());
        });
    }

    @DisplayName("A scrolled table with a fixed column needs no further layout")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testScrolledTableWithAFixedColumn(TableType tableType) {
        runOnFxThread(() -> {
            List<TableColumnBase<?, ?>> columns = IntStream.range(0, 6)
                    .<TableColumnBase<?, ?>>mapToObj(i -> tableType.createColumn("Column " + i, "Value"))
                    .peek(column -> column.setPrefWidth(100)).toList();
            Control table = tableType.createTable(columns, List.of(new Row("1", "1", "1")));
            tableType.setFixedColumnCount(table, 1);
            showInStage(table, 300, 200);
            lookupScrollBar(table, Orientation.HORIZONTAL).setValue(40);

            assertNeedsNoFurtherLayout(table);
        });
    }

    @DisplayName("A tree table with a disclosure node and graphics needs no further layout")
    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    void testTreeTableWithADisclosureNode(boolean withGraphic) {
        runOnFxThread(() -> {
            StringTreeTableColumn<Row> column = new StringTreeTableColumn<>();
            column.setReadFunction(Row::first);
            TreeItem<Row> item = createItem(withGraphic);
            item.getChildren().add(createItem(withGraphic));
            item.setExpanded(true);
            ExtendedTreeTableView<Row> table = new ExtendedTreeTableView<>();
            table.getColumns().add(column);
            table.setShowTreeLines(true);
            table.setItems(FXCollections.observableArrayList(List.of(item)));
            showInStage(table, 300, 200);

            assertNeedsNoFurtherLayout(table);
        });
    }

    /// The first layouts settle the table, e.g. the scrolling.
    private static void assertNeedsNoFurtherLayout(Control table) {
        for (int i = 0; i < 5; i++) {
            table.applyCss();
            table.layout();
        }

        assertFalse(table.isNeedsLayout());
        for (String selector : List.of(".table-row-cell", ".tree-table-row-cell")) {
            table.lookupAll(selector).forEach(row -> assertFalse(((Parent) row).isNeedsLayout()));
        }
    }

    private static TreeItem<Row> createItem(boolean withGraphic) {
        return new TreeItem<>(new Row("1", "1", "1"), withGraphic ? new Rectangle(8, 9) : null);
    }
}
