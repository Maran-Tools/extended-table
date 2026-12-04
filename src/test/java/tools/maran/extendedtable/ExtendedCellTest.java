package tools.maran.extendedtable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.geometry.Pos;
import javafx.scene.control.Cell;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.IndexedCell;
import javafx.scene.control.Labeled;
import javafx.scene.control.TableColumnBase;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.Region;
import javafx.util.Callback;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import tools.maran.extendedtable.data.Row;
import tools.maran.extendedtable.data.TableType;
import tools.maran.extendedtable.data.ValueRow;
import tools.maran.extendedtable.table.common.ExtendedTable;
import tools.maran.extendedtable.tableview.cell.ExtendedTableCell;
import tools.maran.extendedtable.tableview.cell.GenericTextInputTableCell;
import tools.maran.extendedtable.treetableview.cell.ExtendedTreeTableCell;
import tools.maran.extendedtable.treetableview.cell.GenericTextInputTreeTableCell;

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

    @DisplayName("A checkbox cell shows the text of its read function next to the checkbox")
    @ParameterizedTest
    @EnumSource(TableType.class)
    @SuppressWarnings("unchecked")
    void testCheckBoxCellShowsTheTextOfItsReadFunction(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> column = tableType.createCheckBoxColumn();
            Control table = showEditableTable(tableType, List.of(new Row("true", "A", null)), column);
            IndexedCell<?> cell = tableType.getCell(table, 0, column);
            assertNull(cell.getText());

            Callback<Boolean, String> readFunction = value -> value ? "Yes" : "No";
            if (cell instanceof ExtendedTableCell<?, ?> tableCell) {
                ((ExtendedTableCell<?, Boolean>) tableCell).setReadFunction(readFunction);
            } else {
                ((ExtendedTreeTableCell<?, Boolean>) cell).setReadFunction(readFunction);
            }
            CheckBox checkBox = (CheckBox) cell.getGraphic();

            checkBox.fire();
            assertEquals("No", cell.getText());

            checkBox.fire();
            assertEquals("Yes", cell.getText());

            cell.updateIndex(-1);
            assertNull(cell.getText());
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

    @DisplayName("Committing the text of a text cell without a write function cancels the edit")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testCommittingTheTextWithoutAWriteFunctionCancelsTheEdit(TableType tableType) {
        runOnFxThread(() -> {
            Row row = new Row("1", "A", null);
            TableColumnBase<?, ?> column = tableType.createStringColumn();
            Control table = showEditableTable(tableType, List.of(row), column);
            IndexedCell<?> cell = tableType.getCell(table, 0, column);
            setWriteFunction(cell, null);

            for (Runnable endEdit : List.<Runnable>of(() -> cell.getGraphic().fireEvent(new ActionEvent()),
                    cell::cancelEdit, table::requestFocus)) {
                cell.startEdit();
                ((TextInputControl) cell.getGraphic()).setText("X");
                endEdit.run();

                assertEquals("1", row.first());
                assertFalse(cell.isEditing());
            }

            setWriteFunction(cell, text -> text);
            cell.startEdit();
            ((TextInputControl) cell.getGraphic()).setText("X");
            cell.cancelEdit();

            assertEquals("X", row.first());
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

            pressControl(textInput, KeyCode.ENTER);
            assertEquals("X", row.first());
            assertFalse(cell.isEditing());
        });
    }

    @DisplayName("ESC discards the typed text of a text cell")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testEscapeDiscardsTheTypedTextOfATextCell(TableType tableType) {
        runOnFxThread(() -> {
            for (TableColumnBase<?, ?> column : createTextColumns(tableType)) {
                Row row = new Row("1", "A", null);
                Control table = showEditableTable(tableType, List.of(row), column);
                IndexedCell<?> cell = tableType.getCell(table, 0, column);

                cell.startEdit();
                TextInputControl textInput = (TextInputControl) cell.getGraphic();
                textInput.setText("X");
                pressKey(textInput, KeyCode.ESCAPE, false);

                assertEquals("1", row.first());
                assertFalse(cell.isEditing());
            }
        });
    }

    @DisplayName("Losing the focus commits the typed text of a text cell")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testFocusLossCommitsTheTypedTextOfATextCell(TableType tableType) {
        runOnFxThread(() -> {
            for (TableColumnBase<?, ?> column : createTextColumns(tableType)) {
                Row row = new Row("1", "A", null);
                Control table = showEditableTable(tableType, List.of(row), column);
                IndexedCell<?> cell = tableType.getCell(table, 0, column);

                cell.startEdit();
                ((TextInputControl) cell.getGraphic()).setText("X");
                table.requestFocus();

                assertEquals("X", row.first());
                assertFalse(cell.isEditing());
            }
        });
    }

    @DisplayName("A number column writes the typed number, and null for a text which is not a number")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testNumberColumnWritesNullForATextWhichIsNotANumber(TableType tableType) {
        runOnFxThread(() -> {
            for (TableColumnBase<?, ?> column : tableType.createNumberColumns()) {
                Row row = new Row("1", null, null);
                Control table = showEditableTable(tableType, List.of(row), column);
                IndexedCell<?> cell = tableType.getCell(table, 0, column);

                cell.startEdit();
                ((TextInputControl) cell.getGraphic()).setText("5");
                cell.cancelEdit();
                assertEquals(5, Double.parseDouble(row.first()));

                cell.startEdit();
                ((TextInputControl) cell.getGraphic()).setText("x");
                cell.cancelEdit();
                assertNull(row.first());
            }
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

    @DisplayName("Removing the column of an editing text cell discards the typed text")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testRemovingTheColumnOfAnEditingTextCellDiscardsTheTypedText(TableType tableType) {
        runOnFxThread(() -> {
            Row row = new Row("1", "A", null);
            TableColumnBase<?, ?> column = tableType.createStringColumn();
            Control table = showEditableTable(tableType, List.of(row), column, tableType.createStringColumn());
            IndexedCell<?> cell = tableType.getCell(table, 0, column);

            cell.startEdit();
            ((TextInputControl) cell.getGraphic()).setText("X");
            ((ExtendedTable<?>) table).getColumns().remove(column);
            table.layout();

            assertEquals("1", row.first());
            assertFalse(((ExtendedTable<?>) table).isEditing());
        });
    }

    @DisplayName("A row and its cells take over an equal, but not same item")
    @ParameterizedTest
    @EnumSource(TableType.class)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    void testRowAndCellsTakeOverAnEqualItem(TableType tableType) {
        runOnFxThread(() -> {
            // Not literals, so the values are equal as well.
            Row equalRow = new ValueRow(new String("1"), "A", null);
            TableColumnBase<?, ?> column = tableType.createStringColumn();
            Control table = showEditableTable(tableType, List.of(new ValueRow("1", "A", null)), column);
            Control otherTable = tableType.createTable(List.of(), List.of(equalRow));

            List equalItems = List.copyOf(((ExtendedTable<?>) otherTable).getBackingItems());
            ((ExtendedTable) table).getBackingItems().setAll(equalItems);
            table.layout();

            IndexedCell<?> cell = tableType.getCell(table, 0, column);
            assertSame(equalRow, ((Cell<?>) cell.getParent()).getItem());
            assertSame(equalRow.first(), cell.getItem());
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

    @DisplayName("The ComboBox selection is discarded and not written into another item, when the edited row moves")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testSelectionIsDiscardedWhenTheEditedRowMoves(TableType tableType) {
        runOnFxThread(() -> {
            Row row = new Row("2", "A", null);
            Row otherRow = new Row("3", "A", null);
            TableColumnBase<?, ?> column = tableType.createComboBoxColumn(List.of("A", "B"));
            Control table = showEditableTable(tableType, List.of(new Row("1", "A", null), row, otherRow), column);

            IndexedCell<?> cell = tableType.getCell(table, 1, column);
            cell.startEdit();
            ((ComboBox<?>) cell.getGraphic()).getSelectionModel().select(1);
            ((ExtendedTable<?>) table).getBackingItems().removeFirst();
            table.layout();

            assertFalse(((ExtendedTable<?>) table).isEditing());
            assertEquals("A", row.second());
            assertEquals("A", otherRow.second());
        });
    }

    @DisplayName("Starting the edit of a text cell selects its text")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testStartingTheEditOfATextCellSelectsItsText(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> column = tableType.createStringColumn();
            Control table = showEditableTable(tableType, List.of(new Row("Text", "A", null)), column);
            IndexedCell<?> cell = tableType.getCell(table, 0, column);

            cell.startEdit();

            assertEquals("Text", ((TextInputControl) cell.getGraphic()).getSelectedText());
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

    @DisplayName("The typed text is committed, when the edit starts right after a row was removed")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testTextIsCommittedWhenTheEditStartsRightAfterARowWasRemoved(TableType tableType) {
        runOnFxThread(() -> {
            Row row = new Row("1", "A", null);
            TableColumnBase<?, ?> column = tableType.createStringColumn();
            Control table = showEditableTable(tableType, List.of(new Row("2", "A", null), row), column);
            ((ExtendedTable<?>) table).getBackingItems().removeFirst();

            tableType.edit(table, 0, column);
            TextInputControl textInput = (TextInputControl) table.getScene().getFocusOwner();
            textInput.setText("X");
            textInput.fireEvent(new ActionEvent());

            assertEquals("X", row.first());
        });
    }

    @DisplayName("The typed text is discarded and not written into another item, when the edited row moves")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testTextIsDiscardedWhenTheEditedRowMoves(TableType tableType) {
        runOnFxThread(() -> {
            Row row = new Row("2", "A", null);
            Row otherRow = new Row("3", "A", null);
            TableColumnBase<?, ?> column = tableType.createStringColumn();
            Control table = showEditableTable(tableType, List.of(new Row("1", "A", null), row, otherRow), column);

            IndexedCell<?> cell = tableType.getCell(table, 1, column);
            cell.startEdit();
            ((TextInputControl) cell.getGraphic()).setText("X");
            ((ExtendedTable<?>) table).getBackingItems().removeFirst();
            table.layout();

            assertFalse(((ExtendedTable<?>) table).isEditing());
            assertEquals("2", row.first());
            assertEquals("3", otherRow.first());
        });
    }

    @DisplayName("A value committed by an edit start handler is written, also when the cell was edited before")
    @ParameterizedTest
    @EnumSource(TableType.class)
    @SuppressWarnings("unchecked")
    void testValueCommittedByAnEditStartHandlerIsWritten(TableType tableType) {
        runOnFxThread(() -> {
            Row row = new Row("1", "A", null);
            TableColumnBase<?, ?> column = tableType.createStringColumn();
            Control table = showEditableTable(tableType, List.of(row), column);
            IndexedCell<String> cell = (IndexedCell<String>) tableType.getCell(table, 0, column);
            cell.startEdit();
            pressKey(cell.getGraphic(), KeyCode.ESCAPE, false);
            tableType.onEditStart(column, () -> cell.commitEdit("X"));

            cell.startEdit();

            assertEquals("X", row.first());
            assertFalse(((ExtendedTable<?>) table).isEditing());
        });
    }

    private static List<TableColumnBase<?, ?>> createTextColumns(TableType tableType) {
        return List.of(tableType.createStringColumn(), tableType.createTextAreaColumn());
    }

    private IndexedCell<?> getLastRowCell(TableType tableType, Control table) {
        return table.lookupAll(tableType.getCellSelector()).stream().map(node -> (IndexedCell<?>) node)
                .filter(cell -> cell.getIndex() == 1).findFirst().orElseThrow();
    }

    @SuppressWarnings("unchecked")
    private static void setWriteFunction(IndexedCell<?> cell, Callback<String, String> writeFunction) {
        if (cell instanceof GenericTextInputTableCell<?, ?> tableCell) {
            ((GenericTextInputTableCell<?, String>) tableCell).setWriteFunction(writeFunction);
        } else {
            ((GenericTextInputTreeTableCell<?, String>) cell).setWriteFunction(writeFunction);
        }
    }

}
