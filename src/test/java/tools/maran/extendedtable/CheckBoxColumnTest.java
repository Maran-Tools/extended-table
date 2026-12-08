package tools.maran.extendedtable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.css.PseudoClass;
import javafx.event.Event;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Control;
import javafx.scene.control.IndexedCell;
import javafx.scene.control.Labeled;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableColumnBase;
import javafx.scene.control.TablePosition;
import javafx.scene.control.TableSelectionModel;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeTableColumn;
import javafx.scene.control.TreeTablePosition;
import javafx.scene.control.TreeTableView;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.VBox;
import javafx.util.Callback;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import tools.maran.extendedtable.data.Row;
import tools.maran.extendedtable.data.TableType;
import tools.maran.extendedtable.table.common.ExtendedTable;
import tools.maran.extendedtable.table.common.KeyHandlingCell;
import tools.maran.extendedtable.tableview.cell.ExtendedTableCell;
import tools.maran.extendedtable.tableview.column.CheckBoxTableColumn;
import tools.maran.extendedtable.treetableview.ExtendedTreeTableView;
import tools.maran.extendedtable.treetableview.cell.ExtendedTreeTableCell;
import tools.maran.extendedtable.treetableview.column.CheckBoxTreeTableColumn;

/// Tests the [CheckBoxTableColumn] and [CheckBoxTreeTableColumn].
///
/// @author Marius Hanl
class CheckBoxColumnTest extends ControlTest {

    @DisplayName("A checkbox cell is styled like the one of JavaFX, centered without padding")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testCheckBoxCellIsStyledLikeTheOneOfJavaFx(TableType tableType) {
        runOnFxThread(() -> {
            Control table = tableType.createTable(List.of(tableType.createCheckBoxColumn()));

            showInStage(table, 400, 300);

            Labeled checkBoxCell = (Labeled) table.lookup(tableType.getCellSelector());
            assertEquals(Pos.CENTER, checkBoxCell.getAlignment());
            assertEquals(Insets.EMPTY, checkBoxCell.getPadding());
        });
    }

    @DisplayName("A checkbox cell stays not editable when it is updated")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testCheckBoxCellStaysNotEditable(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> column = tableType.createCheckBoxColumn();
            Control table = showEditableTable(tableType,
                    List.of(new Row("false", "A", null), new Row("true", "B", null)), column);
            IndexedCell<?> cell = tableType.getCell(table, 0, column);

            cell.setEditable(false);
            ((IndexedCell<?>) cell.getParent()).updateIndex(1);

            assertEquals(true, cell.getItem());
            assertEffectivelyEditable(table, cell, false);
        });
    }

    @DisplayName("A checkbox cell without a value shows no checkbox and can not be edited or toggled, also when it showed one before")
    @ParameterizedTest
    @EnumSource(TableType.class)
    @SuppressWarnings("unchecked")
    void testCheckBoxCellWithoutAValueShowsNoCheckBox(TableType tableType) {
        runOnFxThread(() -> {
            Row row = new Row(null, "A", null);
            TableColumnBase<?, ?> column = tableType.createCheckBoxColumn();
            Control table = showEditableTable(tableType, List.of(row, new Row("true", "B", null)), column);
            IndexedCell<?> cell = tableType.getCell(table, 0, column);

            assertNull(cell.getGraphic());

            Callback<Boolean, String> cellReadFunction = String::valueOf;
            if (cell instanceof ExtendedTableCell<?, ?> tableCell) {
                ((ExtendedTableCell<?, Boolean>) tableCell).setReadFunction(cellReadFunction);
            } else {
                ((ExtendedTreeTableCell<?, Boolean>) cell).setReadFunction(cellReadFunction);
            }

            for (int index : new int[] { 1, 0 }) {
                ((IndexedCell<?>) cell.getParent()).updateIndex(index);
                assertEquals(index == 1, cell.getGraphic() != null);
                assertEquals(index == 1 ? "true" : "null", cell.getText());
            }

            cell.startEdit();
            assertFalse(cell.isEditing());
            assertFalse(((KeyHandlingCell) cell).handleKey(null));
            assertNull(row.first());
        });
    }

    @DisplayName("The checkbox is only enabled and the cell only editable, when the table, column, row and cell are")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testCheckBoxIsOnlyEnabledWhenEverythingIsEditable(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> column = tableType.createCheckBoxColumn();
            Control table = showEditableTable(tableType, List.of(new Row("false", "A", null)), column);

            IndexedCell<?> cell = tableType.getCell(table, 0, column);
            IndexedCell<?> row = (IndexedCell<?>) cell.getParent();
            assertEffectivelyEditable(table, cell, true);

            List<Consumer<Boolean>> editableSetters = List.of(editable -> tableType.setEditable(table, editable),
                    column::setEditable, row::setEditable, cell::setEditable);
            for (Consumer<Boolean> setEditable : editableSetters) {
                setEditable.accept(false);
                assertEffectivelyEditable(table, cell, false);

                setEditable.accept(true);
                assertEffectivelyEditable(table, cell, true);
            }
        });
    }

    @DisplayName("Clicking the checkbox of a cell focuses the table, also when it is not toggled")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testClickingTheCheckBoxFocusesTheTable(TableType tableType) {
        runOnFxThread(() -> {
            Control table = tableType.createTable(List.of(tableType.createCheckBoxColumn()),
                    List.of(new Row("false", "A", null)));
            tableType.setEditable(table, true);
            TextField textField = new TextField();
            showInStage(new VBox(textField, table), 400, 300);
            textField.requestFocus();

            click(lookupInRow(table, ".check-box", 0), MouseButton.PRIMARY, true);

            assertSame(table, table.getScene().getFocusOwner());
        });
    }

    @DisplayName("Clicking the checkbox of a selected cell toggles it without starting an edit")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testClickingTheCheckBoxOfASelectedCellDoesNotEdit(TableType tableType) {
        runOnFxThread(() -> {
            Row rowC = new Row("false", "C", null);
            Control table = showCheckBoxTable(tableType, rowC);
            CheckBox checkBox = lookupInRow(table, ".check-box", 2);

            click(checkBox);
            assertEquals("true", rowC.first());
            click(checkBox);

            ExtendedTable<?> extendedTable = (ExtendedTable<?>) table;
            assertEquals("false", rowC.first());
            assertNull(extendedTable.getEditingCell());
            assertFalse(extendedTable.isEditing());
            assertSame(table, table.getScene().getFocusOwner());
        });
    }

    @DisplayName("Clicking the checkbox of a cell selects only its row, like a click on the cell")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testClickingTheCheckBoxSelectsOnlyItsRow(TableType tableType) {
        runOnFxThread(() -> {
            Row rowC = new Row("false", "C", null);
            Control table = showCheckBoxTable(tableType, rowC);
            TableSelectionModel<?> selectionModel = ((ExtendedTable<?>) table).getSelectionModel();
            // Row 2 is already selected, which JavaFX only reduces to the clicked row on the release.
            selectionModel.select(0);
            selectionModel.select(2);

            click(lookupInRow(table, ".check-box", 2));

            assertEquals(List.of(2), selectionModel.getSelectedIndices());
            assertEquals("true", rowC.first());
        });
    }

    @DisplayName("The edit of a checkbox cell ends when the checkbox loses the focus, and the focus is not taken back")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testEditEndsWhenTheCheckBoxLosesTheFocus(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> column = tableType.createCheckBoxColumn();
            Control table = tableType.createTable(List.of(column), List.of(new Row("false", "A", null)));
            tableType.setEditable(table, true);
            TextField textField = new TextField();
            showInStage(new VBox(table, textField), 400, 300);
            IndexedCell<?> cell = tableType.getCell(table, 0, column);

            cell.startEdit();
            textField.requestFocus();

            assertFalse(cell.isEditing());
            assertFalse(((ExtendedTable<?>) table).isEditing());
            assertSame(textField, table.getScene().getFocusOwner());
        });
    }

    @DisplayName("Selecting the header checkbox does not change null values")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testHeaderCheckBoxDoesNotChangeNullValues(TableType tableType) {
        runOnFxThread(() -> {
            Row rowA = new Row(null, "A", null);
            Row rowB = new Row("false", "B", null);
            TableColumnBase<?, ?> column = tableType.createCheckBoxColumn();
            showEditableTable(tableType, List.of(rowA, rowB), column);

            ((CheckBox) column.getGraphic()).fire();

            assertNull(rowA.first());
            assertEquals("true", rowB.first());
        });
    }

    @DisplayName("The header checkbox follows the checkboxes of the cells")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testHeaderCheckBoxFollowsTheCells(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> column = tableType.createCheckBoxColumn();
            Control table = showEditableTable(tableType,
                    List.of(new Row("false", "A", null), new Row("false", "B", null)), column);
            CheckBox checkBox = (CheckBox) column.getGraphic();

            click(lookupInRow(table, ".check-box", 0));
            assertTrue(checkBox.isIndeterminate());

            click(lookupInRow(table, ".check-box", 1));
            assertFalse(checkBox.isIndeterminate());
            assertTrue(checkBox.isSelected());
        });
    }

    @DisplayName("The header checkbox still follows the cells after a commit failed while selecting all items")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testHeaderCheckBoxFollowsTheCellsAfterAFailedCommit(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> column = tableType.createCheckBoxColumn();
            Control table = showEditableTable(tableType,
                    List.of(new Row("false", "A", null), new Row("false", "B", null)), column);
            CheckBox checkBox = (CheckBox) column.getGraphic();
            AtomicBoolean failing = new AtomicBoolean(true);
            table.addEventHandler(ExtendedTable.preCommitEvent(), _ -> {
                if (failing.get()) {
                    throw new IllegalStateException();
                }
            });

            assertThrows(IllegalStateException.class, checkBox::fire);

            failing.set(false);
            click(lookupInRow(table, ".check-box", 0));
            assertTrue(checkBox.isIndeterminate());
        });
    }

    @DisplayName("The header checkbox follows the remaining items, when the commit of a cell removes its row")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testHeaderCheckBoxFollowsTheItemsRemainingAfterACommit(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> column = tableType.createCheckBoxColumn();
            Control table = showEditableTable(tableType,
                    List.of(new Row("false", "A", null), new Row("false", "B", null)), column);
            CheckBox checkBox = (CheckBox) column.getGraphic();
            ObservableList<?> items = ((ExtendedTable<?>) table).getItems();
            table.addEventHandler(ExtendedTable.commitEvent(), _ -> items.removeFirst());

            click(lookupInRow(table, ".check-box", 0));
            assertFalse(checkBox.isIndeterminate());
            assertFalse(checkBox.isSelected());

            table.layout();
            click(lookupInRow(table, ".check-box", 0));
            assertTrue(checkBox.isDisabled());
            assertFalse(checkBox.isSelected());
        });
    }

    @DisplayName("The header checkbox is enabled when the only null value is committed")
    @ParameterizedTest
    @EnumSource(TableType.class)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    void testHeaderCheckBoxIsEnabledWhenANullValueIsCommitted(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> column = tableType.createCheckBoxColumn();
            Control table = showEditableTable(tableType, List.of(new Row(null, "A", null)), column);

            Event.fireEvent(column, table instanceof TableView tableView
                    ? new TableColumn.CellEditEvent<>(tableView, new TablePosition<>(tableView, 0, (TableColumn) column),
                            TableColumn.editCommitEvent(), true)
                    : new TreeTableColumn.CellEditEvent<>((TreeTableView) table,
                            new TreeTablePosition<>((TreeTableView) table, 0, (TreeTableColumn) column),
                            TreeTableColumn.editCommitEvent(), true));

            assertFalse(column.getGraphic().isDisabled());
        });
    }

    @DisplayName("The header checkbox is only shown while the column has no nested columns")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testHeaderCheckBoxIsHiddenWithNestedColumns(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> column = tableType.createCheckBoxColumn();
            Node checkBox = column.getGraphic();

            tableType.addNestedColumn(column, tableType.createStringColumn());
            assertNull(column.getGraphic());

            column.getColumns().clear();
            assertSame(checkBox, column.getGraphic());
        });
    }

    @DisplayName("The header checkbox is only enabled when there is an item with a value")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testHeaderCheckBoxIsOnlyEnabledWithAValue(TableType tableType) {
        runOnFxThread(() -> {
            Row row = new Row(null, "A", null);
            TableColumnBase<?, ?> column = tableType.createCheckBoxColumn();
            Control table = showEditableTable(tableType, List.of(row), column);
            CheckBox checkBox = (CheckBox) column.getGraphic();
            assertTrue(checkBox.isDisabled());

            row.setFirst("true");
            ((ExtendedTable<?>) table).refreshColumnFilters();
            assertFalse(checkBox.isDisabled());
            assertTrue(checkBox.isSelected());
        });
    }

    @DisplayName("Selecting the header checkbox selects all items")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testHeaderCheckBoxSelectsAllItems(TableType tableType) {
        runOnFxThread(() -> {
            Row rowA = new Row("false", "A", null);
            Row rowB = new Row("false", "B", null);
            Row rowC = new Row("false", "C", null);
            TableColumnBase<?, ?> checkBoxColumn = tableType.createCheckBoxColumn();
            Control table = tableType.createTable(List.of(checkBoxColumn), List.of(rowA, rowB, rowC));
            tableType.setEditable(table, true);

            CheckBox checkBox = (CheckBox) checkBoxColumn.getGraphic();
            rowA.setFirst("true");
            ((ExtendedTable<?>) table).refreshColumnFilters();
            assertTrue(checkBox.isIndeterminate());

            checkBox.setSelected(false);
            checkBox.fire();

            assertEquals("true", rowA.first());
            assertEquals("true", rowB.first());
            assertEquals("true", rowC.first());
            assertTrue(checkBox.isSelected());
        });
    }

    @DisplayName("Selecting the header checkbox selects all items, also when the commit removes them")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testHeaderCheckBoxSelectsItemsRemovedByTheCommit(TableType tableType) {
        runOnFxThread(() -> {
            List<Row> rows = List.of(new Row("false", "A", null), new Row("false", "B", null),
                    new Row("false", "C", null));
            TableColumnBase<?, ?> column = tableType.createCheckBoxColumn();
            Control table = showEditableTable(tableType, rows, column);
            ObservableList<?> items = ((ExtendedTable<?>) table).getItems();
            table.addEventHandler(ExtendedTable.commitEvent(), _ -> items.removeFirst());

            ((CheckBox) column.getGraphic()).fire();

            assertEquals(List.of("true", "true", "true"), rows.stream().map(Row::first).toList());
            assertTrue(items.isEmpty());
        });
    }

    @DisplayName("The header checkbox of a tree table follows and selects only the top-level items")
    @Test
    void testHeaderCheckBoxOfATreeTableCoversOnlyTheTopLevelItems() {
        runOnFxThread(() -> {
            Row parent = new Row("false", "A", null);
            Row child = new Row("false", "A1", null);
            TreeItem<Row> parentItem = new TreeItem<>(parent);
            parentItem.getChildren().add(new TreeItem<>(child));
            parentItem.setExpanded(true);
            CheckBoxTreeTableColumn<Row> column = (CheckBoxTreeTableColumn<Row>) TableType.TREE_TABLE_VIEW.createCheckBoxColumn();
            ExtendedTreeTableView<Row> table = new ExtendedTreeTableView<>();
            table.getColumns().add(column);
            table.setItems(FXCollections.observableArrayList(List.of(parentItem)));
            table.setEditable(true);
            CheckBox checkBox = (CheckBox) column.getGraphic();

            checkBox.fire();

            assertEquals("true", parent.first());
            assertEquals("false", child.first());
            assertTrue(checkBox.isSelected());
            assertFalse(checkBox.isIndeterminate());
        });
    }

    @DisplayName("The header checkbox of a tree table is disabled while the root is collapsed")
    @Test
    void testHeaderCheckBoxOfATreeTableIsDisabledWithACollapsedRoot() {
        runOnFxThread(() -> {
            CheckBoxTreeTableColumn<Row> column = (CheckBoxTreeTableColumn<Row>) TableType.TREE_TABLE_VIEW.createCheckBoxColumn();
            ExtendedTreeTableView<Row> table = new ExtendedTreeTableView<>();
            table.getColumns().add(column);
            table.setItems(FXCollections.observableArrayList(List.of(new TreeItem<>(new Row("false", "A", null)))));
            table.setEditable(true);
            CheckBox checkBox = (CheckBox) column.getGraphic();
            assertFalse(checkBox.isDisabled());

            table.getRoot().setExpanded(false);
            assertTrue(checkBox.isDisabled());

            table.getRoot().setExpanded(true);
            assertFalse(checkBox.isDisabled());

            TreeItem<Row> root = new TreeItem<>(new Row("false", "Root", null));
            root.getChildren().add(new TreeItem<>(new Row("false", "B", null)));
            table.setShowRoot(true);
            table.setRoot(root);
            assertTrue(checkBox.isDisabled());
        });
    }

    @DisplayName("Null items deselect the header checkbox")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testNullItemsDeselectTheHeaderCheckBox(TableType tableType) {
        runOnFxThread(() -> {
            Row rowA = new Row("true", "A", null);
            TableColumnBase<?, ?> checkBoxColumn = tableType.createCheckBoxColumn();
            ExtendedTable<?> table = (ExtendedTable<?>) tableType.createTable(List.of(checkBoxColumn),
                    List.of(rowA, new Row("false", "B", null)));
            table.refreshColumnFilters();

            table.setItems(null);

            CheckBox checkBox = (CheckBox) checkBoxColumn.getGraphic();
            assertFalse(checkBox.isSelected());
            assertFalse(checkBox.isIndeterminate());
        });
    }

    @DisplayName("Showing and reusing checkbox cells does not edit them, a toggle commits once")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testOnlyAToggleEditsTheCheckBoxCell(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> column = tableType.createCheckBoxColumn();
            List<String> events = new ArrayList<>();
            column.addEventHandler(Event.ANY, event -> events.add(event.getEventType().getName()));
            Control table = showEditableTable(tableType,
                    List.of(new Row("false", "A", null), new Row("true", "B", null)), column);
            IndexedCell<?> cell = tableType.getCell(table, 0, column);

            ((IndexedCell<?>) cell.getParent()).updateIndex(1);
            ((IndexedCell<?>) cell.getParent()).updateIndex(0);
            assertEquals(List.of(), events);

            ((CheckBox) cell.getGraphic()).fire();
            assertEquals(List.of("EDIT_START", "EDIT_COMMIT"), events);
        });
    }

    @DisplayName("Right clicking the checkbox of a selected cell keeps the selection")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testRightClickingTheCheckBoxKeepsTheSelection(TableType tableType) {
        runOnFxThread(() -> {
            Control table = showCheckBoxTable(tableType, new Row("false", "C", null));
            TableSelectionModel<?> selectionModel = ((ExtendedTable<?>) table).getSelectionModel();
            selectionModel.select(0);
            selectionModel.select(2);

            click(lookupInRow(table, ".check-box", 2), MouseButton.SECONDARY, false);

            assertEquals(List.of(0, 2), selectionModel.getSelectedIndices());
        });
    }

    @DisplayName("Clicking the checkbox of a cell with the shortcut adds its row to the selection without toggling it")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testShortcutClickingTheCheckBoxAddsItsRowToTheSelection(TableType tableType) {
        runOnFxThread(() -> {
            Row rowC = new Row("false", "C", null);
            Control table = showCheckBoxTable(tableType, rowC);
            TableSelectionModel<?> selectionModel = ((ExtendedTable<?>) table).getSelectionModel();
            selectionModel.select(0);

            click(lookupInRow(table, ".check-box", 2), MouseButton.PRIMARY, true);

            assertEquals(List.of(0, 2), selectionModel.getSelectedIndices());
            assertEquals("false", rowC.first());
        });
    }

    private static void assertEffectivelyEditable(Control table, IndexedCell<?> cell, boolean editable) {
        table.layout();
        CheckBox checkBox = (CheckBox) cell.getGraphic();
        assertEquals(!editable, checkBox.isDisabled());
        assertEquals(editable, cell.getPseudoClassStates().contains(PseudoClass.getPseudoClass("editable")));
    }

    private static Control showCheckBoxTable(TableType tableType, Row lastRow) {
        Control table = showEditableTable(tableType,
                List.of(new Row("false", "A", null), new Row("false", "B", null), lastRow),
                tableType.createCheckBoxColumn());
        ((ExtendedTable<?>) table).getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        return table;
    }
}
