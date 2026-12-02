package tools.maran.extendedtable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Cell;
import javafx.scene.control.Control;
import javafx.scene.control.IndexedCell;
import javafx.scene.control.Labeled;
import javafx.scene.control.TableColumnBase;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.Region;
import javafx.scene.text.Text;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import tools.maran.extendedtable.data.Row;
import tools.maran.extendedtable.data.TableType;
import tools.maran.extendedtable.table.common.ExtendedTable;
import tools.maran.extendedtable.tableview.cell.ExtendedTableCell;
import tools.maran.extendedtable.treetableview.cell.ExtendedTreeTableCell;

/// Tests the [ExtendedTableCell] and [ExtendedTreeTableCell].
///
/// @author Marius Hanl
class ExtendedCellTest extends ControlTest {

    @DisplayName("Cancelling the edit of a text cell, e.g. by a focus loss, commits the typed text")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testCancellingTheEditOfATextCellCommitsTheTypedText(TableType tableType) {
        runOnFxThread(() -> {
            Row row = new Row("1", "A", null);
            TableColumnBase<?, ?> column = tableType.createStringColumn();
            Control table = showEditableTable(tableType, List.of(row), column);
            IndexedCell<?> cell = tableType.getCell(table, 0, column);

            cell.startEdit();
            ((TextInputControl) cell.getGraphic()).setText("X");
            cell.cancelEdit();

            assertEquals("X", row.first());
            assertFalse(cell.isEditing());
        });
    }

    @DisplayName("A cell stays aligned center left in a row higher than 24 pixels")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testCellStaysAlignedCenterLeftInAHighRow(TableType tableType) {
        runOnFxThread(() -> {
            Control table = tableType.createTable(List.of(tableType.createColumn("Column", "Value", () -> {
                Region graphic = new Region();
                graphic.setPrefHeight(40);
                return graphic;
            })));

            showInStage(table, 400, 300);

            assertEquals(Pos.CENTER_LEFT, ((Labeled) getLastRowCell(tableType, table)).getAlignment());
        });
    }

    @DisplayName("A cell with a null value is not empty when its row item is added again")
    @ParameterizedTest
    @EnumSource(TableType.class)
    @SuppressWarnings("unchecked")
    void testCellWithNullValueIsNotEmptyWhenItsRowItemIsAddedAgain(TableType tableType) {
        runOnFxThread(() -> {
            Control table = tableType.createTable(List.of(tableType.createColumn("Column", null)));
            ObservableList<Object> items = (ObservableList<Object>) ((ExtendedTable<?>) table).getBackingItems();

            showInStage(table, 400, 300);

            IndexedCell<?> cell = getLastRowCell(tableType, table);
            assertFalse(cell.isEmpty());

            Object lastRow = items.removeLast();
            table.layout();
            cell = getLastRowCell(tableType, table);
            assertTrue(cell.isEmpty());

            items.add(lastRow);
            table.layout();
            cell = getLastRowCell(tableType, table);
            assertFalse(cell.isEmpty());
        });
    }

    @DisplayName("A commit fires the pre commit before and the commit after writing, but not for an unchanged value")
    @ParameterizedTest
    @EnumSource(TableType.class)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    void testCommitFiresThePreCommitBeforeAndTheCommitAfterWriting(TableType tableType) {
        runOnFxThread(() -> {
            Row row = new Row("1", "A", null);
            TableColumnBase<?, ?> column = tableType.createStringColumn();
            Control table = showEditableTable(tableType, List.of(row), column);
            ExtendedTable extendedTable = (ExtendedTable) table;
            List<String> events = new ArrayList<>();
            extendedTable.setOnPreCommit(_ -> events.add("pre commit " + row.first()));
            extendedTable.setOnCommit(_ -> events.add("commit " + row.first()));
            Cell<String> cell = (Cell<String>) tableType.getCell(table, 0, column);

            cell.startEdit();
            cell.commitEdit("X");
            assertEquals(List.of("pre commit 1", "commit X"), events);

            cell.startEdit();
            cell.commitEdit("X");
            assertEquals(List.of("pre commit 1", "commit X"), events);
        });
    }

    @DisplayName("The editor of a text cell fills the cell with its side insets as padding, so the text stays in place")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testEditorOfATextCellFillsTheCell(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> column = tableType.createStringColumn();
            Control table = showEditableTable(tableType, List.of(new Row("1", "A", null)), column);
            IndexedCell<?> cell = tableType.getCell(table, 0, column);

            cell.startEdit();
            table.layout();

            Region editor = (Region) cell.getGraphic();
            assertEquals(cell.getWidth(), editor.getLayoutX() + editor.getWidth());
            assertEquals(cell.getHeight(), editor.getHeight());
            assertEquals(editorPadding(cell), editor.getPadding());
        });
    }

    @DisplayName("The text of an edited cell stays at its y and the row keeps its height, with any cell padding")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testTextOfAnEditedCellStaysAtItsY(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> stringColumn = tableType.createStringColumn();
            TableColumnBase<?, ?> comboBoxColumn = tableType.createComboBoxColumn(List.of("A", "B"));
            Control table = showEditableTable(tableType, List.of(new Row("A", "A", null)), stringColumn,
                    comboBoxColumn);

            for (String padding : List.of("", "-fx-padding: 8 4 2 4;", "-fx-padding: 2 4 8 4;")) {
                table.getScene().getStylesheets()
                        .setAll("data:text/css,.table-cell, .tree-table-cell {" + padding + "}");
                for (TableColumnBase<?, ?> column : List.of(stringColumn, comboBoxColumn)) {
                    IndexedCell<?> cell = tableType.getCell(table, 0, column);
                    layout(table, cell);
                    double height = cell.getHeight();
                    double y = textY(cell);

                    cell.startEdit();
                    layout(table, cell);
                    assertEquals(height, cell.getHeight(), padding);
                    assertEquals(y, textY(cell), padding);
                    cell.cancelEdit();
                }
            }
        });
    }

    @DisplayName("The padding of an editor can be styled by the application")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testPaddingOfAnEditorCanBeStyled(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> stringColumn = tableType.createStringColumn();
            TableColumnBase<?, ?> comboBoxColumn = tableType.createComboBoxColumn(List.of("A", "B"));
            Control table = showEditableTable(tableType, List.of(new Row("1", "A", null)), stringColumn,
                    comboBoxColumn);
            List<String> stylesheets = table.getScene().getStylesheets();

            for (TableColumnBase<?, ?> column : List.of(stringColumn, comboBoxColumn)) {
                IndexedCell<?> cell = tableType.getCell(table, 0, column);
                Insets cellInsets = editorPadding(cell);
                stylesheets.add("data:text/css,.cell-text-input, .cell-combo-box { -fx-padding: 1 2 3 4; }");
                cell.startEdit();
                Region editor = (Region) cell.getGraphic();
                assertPadding(table, cell, new Insets(1, 2, 3, 4), editor);

                stylesheets.clear();
                assertPadding(table, cell, cellInsets, editor);
                cell.cancelEdit();
            }
        });
    }

    @DisplayName("ESC discards the typed text of a text cell")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testEscapeDiscardsTheTypedTextOfATextCell(TableType tableType) {
        runOnFxThread(() -> {
            Row row = new Row("1", "A", null);
            TableColumnBase<?, ?> column = tableType.createStringColumn();
            Control table = showEditableTable(tableType, List.of(row), column);
            IndexedCell<?> cell = tableType.getCell(table, 0, column);

            cell.startEdit();
            TextInputControl textInput = (TextInputControl) cell.getGraphic();
            textInput.setText("X");
            pressKey(textInput, KeyCode.ESCAPE, false);

            assertEquals("1", row.first());
            assertFalse(cell.isEditing());
        });
    }

    @DisplayName("A row is snapped to whole pixels when its cells are not")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testRowIsSnappedToWholePixelsWhenItsCellsAreNot(TableType tableType) {
        runOnFxThread(() -> {
            Control table = tableType.createTable(List.of(tableType.createColumn("Column", "Value", () -> {
                Region graphic = new Region();
                graphic.setPrefHeight(30.5);
                return graphic;
            })));

            showInStage(table, 400, 300);

            Region row = (Region) getLastRowCell(tableType, table).getParent();
            assertEquals(Math.ceil(row.getHeight()), row.getHeight());
        });
    }

    private IndexedCell<?> getLastRowCell(TableType tableType, Control table) {
        return table.lookupAll(tableType.getCellSelector()).stream().map(node -> (IndexedCell<?>) node)
                .filter(cell -> cell.getIndex() == 1).findFirst().orElseThrow();
    }

    private static void assertPadding(Control table, IndexedCell<?> cell, Insets padding, Region editor) {
        for (int i = 0; i < 2; i++) {
            layout(table, cell);
            assertEquals(padding, editor.getPadding());
        }
    }

    private static Insets editorPadding(IndexedCell<?> cell) {
        double shift = cell.snapSpaceY((cell.snappedTopInset() - cell.snappedBottomInset()) / 2);
        return new Insets(shift, cell.snappedRightInset(), -shift, cell.snappedLeftInset());
    }

    private static void layout(Control table, IndexedCell<?> cell) {
        table.applyCss();
        cell.requestLayout();
        table.layout();
    }

    private static double textY(IndexedCell<?> cell) {
        Node text = cell.lookupAll(".text").stream().filter(node -> node instanceof Text t && "A".equals(t.getText()))
                .findFirst().orElseThrow();
        return text.localToScene(text.getLayoutBounds()).getMinY();
    }
}
