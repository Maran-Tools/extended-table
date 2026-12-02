package tools.maran.extendedtable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.function.Consumer;

import javafx.css.PseudoClass;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Control;
import javafx.scene.control.IndexedCell;
import javafx.scene.control.Labeled;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableColumnBase;
import javafx.scene.control.TableSelectionModel;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import tools.maran.extendedtable.data.Row;
import tools.maran.extendedtable.data.TableType;
import tools.maran.extendedtable.table.common.ExtendedTable;
import tools.maran.extendedtable.tableview.column.CheckBoxTableColumn;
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

    @DisplayName("The checkbox is centered again when a style of the application no longer matches")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testCheckBoxIsCenteredAgainWhenAStyleNoLongerMatches(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> column = tableType.createCheckBoxColumn();
            Control table = showEditableTable(tableType, List.of(new Row("false", "A", null)), column);
            CheckBox checkBox = (CheckBox) tableType.getCell(table, 0, column).getGraphic();
            assertEquals(Pos.CENTER, checkBox.getAlignment());

            table.getScene().getStylesheets().add("data:text/css,.right { -fx-alignment: center-right; }");
            checkBox.getStyleClass().add("right");
            table.applyCss();
            assertEquals(Pos.CENTER_RIGHT, checkBox.getAlignment());

            checkBox.getStyleClass().remove("right");
            table.applyCss();
            assertEquals(Pos.CENTER, checkBox.getAlignment());
        });
    }

    @DisplayName("The checkbox is only enabled and the cell only editable, when the table, column, row and cell are")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testCheckBoxIsOnlyEnabledWhenEverythingIsEditable(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> column = tableType.createCheckBoxColumn();
            Control table = tableType.createTable(List.of(column), List.of(new Row("false", "A", null)));
            tableType.setEditable(table, true);
            showInStage(table, 400, 300);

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

    @DisplayName("An edited checkbox fills the cell and draws the ring, while its box stays in place")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testEditedCheckBoxFillsTheCell(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> stringColumn = tableType.createStringColumn();
            TableColumnBase<?, ?> column = tableType.createCheckBoxColumn();
            Control table = showEditableTable(tableType, List.of(new Row("false", "A", null)), stringColumn, column);
            // An even and an odd width, as the box is centered.
            for (double width : new double[] { 90, 91 }) {
                column.setPrefWidth(width);
                table.layout();
                IndexedCell<?> cell = tableType.getCell(table, 0, column);
                Region checkBox = (Region) cell.getGraphic();
                Region box = (Region) checkBox.lookup(".box");
                Bounds checkBoxBounds = checkBox.localToParent(checkBox.getLayoutBounds());
                Bounds boxBounds = box.localToScene(box.getLayoutBounds());

                cell.startEdit();
                table.applyCss();
                table.layout();
                assertEquals(cell.getLayoutBounds(), checkBox.localToParent(checkBox.getLayoutBounds()));
                assertEquals(2, checkBox.getBackground().getFills().size());
                assertEquals(boxBounds, box.localToScene(box.getLayoutBounds()));

                cell.cancelEdit();
                table.applyCss();
                table.layout();
                assertEquals(checkBoxBounds, checkBox.localToParent(checkBox.getLayoutBounds()));
            }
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
        Control table = tableType.createTable(List.of(tableType.createCheckBoxColumn()),
                List.of(new Row("false", "A", null), new Row("false", "B", null), lastRow));
        tableType.setEditable(table, true);
        showInStage(table, 400, 300);
        ((ExtendedTable<?>) table).getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        return table;
    }
}
