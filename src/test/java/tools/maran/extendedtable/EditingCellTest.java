package tools.maran.extendedtable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import javafx.css.CssMetaData;
import javafx.css.PseudoClass;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.IndexedCell;
import javafx.scene.control.TableColumnBase;
import javafx.scene.control.TableSelectionModel;
import javafx.scene.layout.Background;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import tools.maran.extendedtable.data.Row;
import tools.maran.extendedtable.data.TableType;
import tools.maran.extendedtable.table.common.ExtendedTable;

/// Tests the layout and style of an editing cell with every editor.
///
/// @author Marius Hanl
class EditingCellTest extends ControlTest {

    private static final PseudoClass EDITING = PseudoClass.getPseudoClass("editing");

    @DisplayName("The content of an editing cell stays in place and the row keeps its height, with any cell style")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testContentOfAnEditingCellStaysInPlace(TableType tableType) {
        runOnFxThread(() -> {
            for (String style : List.of("", "-fx-padding: 8 4 2 12;", "-fx-border-color: null;", "-fx-font-size: 16;")) {
                for (TableColumnBase<?, ?> column : createColumns(tableType)) {
                    Control table = createTable(tableType, column);
                    table.getScene().getStylesheets()
                            .add("data:text/css,.table-cell, .tree-table-cell {" + style + "}");
                    IndexedCell<?> cell = tableType.getCell(table, 0, column);
                    layout(table, cell);
                    double height = cell.getHeight();
                    Bounds content = contentBounds(cell);

                    cell.startEdit();
                    layout(table, cell);
                    assertEquals(height, cell.getHeight(), style);
                    assertEquals(content.getMinY(), contentBounds(cell).getMinY(), style);
                    assertEquals(content.getMinX(), contentBounds(cell).getMinX(), style);
                }
            }
        });
    }

    @DisplayName("An editing cell draws the ring, also when its row or it is selected, and no longer afterwards")
    @ParameterizedTest
    @EnumSource(TableType.class)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    void testEditingCellDrawsTheRing(TableType tableType) {
        runOnFxThread(() -> {
            for (TableColumnBase<?, ?> column : createColumns(tableType)) {
                Control table = createTable(tableType, column);
                IndexedCell<?> cell = tableType.getCell(table, 0, column);
                TableSelectionModel selectionModel = ((ExtendedTable<?>) table).getSelectionModel();
                for (boolean cellSelection : new boolean[] { false, true }) {
                    selectionModel.setCellSelectionEnabled(cellSelection);
                    selectionModel.select(0, column);

                    cell.startEdit();
                    table.applyCss();
                    Background ring = cell.getBackground();
                    assertTrue(cell.getPseudoClassStates().contains(EDITING));
                    assertEquals(2, ring.getFills().size());
                    assertEquals(new Insets(2), ring.getFills().getLast().getInsets());

                    cell.cancelEdit();
                    table.applyCss();
                    assertFalse(cell.getPseudoClassStates().contains(EDITING));
                    assertNotEquals(ring, cell.getBackground());
                }
            }
        });
    }

    @DisplayName("The editor fills the cell up to its right inset, a ComboBox lies over the whole cell")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testEditorFillsTheCell(TableType tableType) {
        runOnFxThread(() -> {
            for (TableColumnBase<?, ?> column : createColumns(tableType)) {
                Control table = createTable(tableType, column);
                IndexedCell<?> cell = tableType.getCell(table, 0, column);
                cell.startEdit();
                layout(table, cell);

                Region editor = (Region) cell.getGraphic();
                if (!(editor instanceof CheckBox || editor instanceof ComboBox)) {
                    assertEquals(cell.getWidth() - cell.snappedRightInset(), editor.getLayoutX() + editor.getWidth());
                }
            }
        });
    }

    @DisplayName("The focused editors are transparent")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testEditorsAreTransparent(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> textColumn = tableType.createStringColumn();
            TableColumnBase<?, ?> textAreaColumn = tableType.createTextAreaColumn();
            TableColumnBase<?, ?> comboBoxColumn = tableType.createComboBoxColumn(List.of("A"));
            Control table = showEditableTable(tableType, List.of(new Row("1", "A", null)), textColumn, textAreaColumn,
                    comboBoxColumn);

            assertTransparentEditor(tableType, table, textColumn);
            assertTransparentEditor(tableType, table, textAreaColumn);
            assertTransparentEditor(tableType, table, comboBoxColumn);
        });
    }

    @DisplayName("The selected text of a text cell is readable on the selection color")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testSelectedTextIsReadable(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> column = tableType.createStringColumn();
            Control table = createTable(tableType, column);
            IndexedCell<?> cell = tableType.getCell(table, 0, column);
            cell.startEdit();
            layout(table, cell);

            assertEquals(Color.WHITE, styleValue(cell.getGraphic(), "-fx-highlight-text-fill"));
        });
    }

    private static void assertTransparentEditor(TableType tableType, Control table, TableColumnBase<?, ?> column) {
        tableType.edit(table, 0, column);
        Region editor = (Region) tableType.getCell(table, 0, column).getGraphic();
        table.applyCss();

        assertTrue(editor.isFocused());
        assertNull(editor.getBackground());
    }

    private static Bounds contentBounds(IndexedCell<?> cell) {
        Node content = cell.getGraphic() instanceof CheckBox ? cell.lookup(".box")
                : cell.lookupAll(".text").stream().filter(node -> node instanceof Text text && !text.getText().isEmpty())
                        .findFirst().orElseThrow();
        return content.localToScene(content.getLayoutBounds());
    }

    private static List<TableColumnBase<?, ?>> createColumns(TableType tableType) {
        return List.of(tableType.createStringColumn(), tableType.createCheckBoxColumn(),
                tableType.createComboBoxColumn(List.of("A", "B")));
    }

    private static Control createTable(TableType tableType, TableColumnBase<?, ?> column) {
        column.setPrefWidth(90);
        return showEditableTable(tableType, List.of(new Row("true", "A", null), new Row("true", "A", null)), column);
    }

    private static void layout(Control table, IndexedCell<?> cell) {
        table.applyCss();
        cell.requestLayout();
        table.layout();
    }

    @SuppressWarnings("unchecked")
    private static Object styleValue(Node node, String property) {
        return node.getCssMetaData().stream().filter(metaData -> metaData.getProperty().equals(property))
                .map(metaData -> ((CssMetaData<Node, ?>) metaData).getStyleableProperty(node).getValue()).findFirst()
                .orElseThrow();
    }
}
