package tools.maran.extendedtable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.control.Cell;
import javafx.scene.control.Control;
import javafx.scene.control.IndexedCell;
import javafx.scene.control.Labeled;
import javafx.scene.control.TableColumnBase;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.Region;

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

    @DisplayName("CTRL + ENTER commits the text of a text area cell, ENTER alone does not")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testControlEnterCommitsTheTextOfATextAreaCell(TableType tableType) {
        runOnFxThread(() -> {
            Row row = new Row("1", "A", null);
            TableColumnBase<?, ?> column = tableType.createTextAreaColumn();
            Control table = showEditableTable(tableType, List.of(row), column);
            IndexedCell<?> cell = tableType.getCell(table, 0, column);

            cell.startEdit();
            TextInputControl textInput = (TextInputControl) cell.getGraphic();
            textInput.setText("X");
            pressKey(textInput, KeyCode.ENTER, false);
            assertTrue(cell.isEditing());

            pressShortcut(textInput, KeyCode.ENTER);
            assertEquals("X", row.first());
            assertFalse(cell.isEditing());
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

    @DisplayName("Refreshing an editing text cell shows only its editor, and the new text after the edit")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testRefreshingAnEditingTextCellShowsOnlyItsEditor(TableType tableType) {
        runOnFxThread(() -> {
            Row row = new Row("1", "A", null);
            TableColumnBase<?, ?> column = tableType.createStringColumn();
            Control table = showEditableTable(tableType, List.of(row), column);
            IndexedCell<?> cell = tableType.getCell(table, 0, column);

            cell.startEdit();
            row.setFirst("2");
            ((ExtendedTable<?>) table).refreshCells();
            table.layout();
            assertTrue(cell.isEditing());
            assertNull(cell.getText());

            pressKey(cell.getGraphic(), KeyCode.ESCAPE, false);
            assertEquals("2", cell.getText());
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

    @DisplayName("A text cell without a from string converter can not be edited")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testTextCellWithoutFromStringConverterCanNotBeEdited(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> column = tableType.createColumnWithoutFromStringConverter();
            Control table = showEditableTable(tableType, List.of(new Row("1", "A", null)), column);
            IndexedCell<?> cell = tableType.getCell(table, 0, column);

            cell.startEdit();

            assertFalse(cell.isEditing());
        });
    }

    private IndexedCell<?> getLastRowCell(TableType tableType, Control table) {
        return table.lookupAll(tableType.getCellSelector()).stream().map(node -> (IndexedCell<?>) node)
                .filter(cell -> cell.getIndex() == 1).findFirst().orElseThrow();
    }
}
