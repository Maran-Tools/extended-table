package tools.maran.extendedtable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import javafx.event.Event;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.IndexedCell;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableColumnBase;
import javafx.scene.control.TableSelectionModel;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import tools.maran.extendedtable.data.Row;
import tools.maran.extendedtable.data.TableType;
import tools.maran.extendedtable.table.common.ExtendedTable;

/// Tests the ComboBox columns.
///
/// @author Marius Hanl
class ComboBoxColumnTest extends JavaFxTest {

    @DisplayName("Clicking the ComboBox of a cell selects only its row, like a click on the cell")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testClickingTheComboBoxSelectsOnlyItsRow(TableType tableType) {
        runOnFxThread(() -> {
            Control table = tableType.createTable(List.of(tableType.createComboBoxColumn(List.of("A", "B"))),
                    List.of(new Row("1", "A", null), new Row("2", "A", null), new Row("3", "A", null)));
            tableType.setEditable(table, true);
            showInStage(table, 400, 300);
            TableSelectionModel<?> selectionModel = ((ExtendedTable<?>) table).getSelectionModel();
            selectionModel.setSelectionMode(SelectionMode.MULTIPLE);
            selectionModel.select(0);

            click(getComboBox(table, 2));

            assertEquals(List.of(2), selectionModel.getSelectedIndices());
        });
    }

    @DisplayName("ESCAPE in the popup of a ComboBox cell cancels the edit")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testEscapeInThePopupCancelsTheEdit(TableType tableType) {
        runOnFxThread(() -> {
            Row row = new Row("1", "A", null);
            TableColumnBase<?, ?> comboBoxColumn = tableType.createComboBoxColumn(List.of("A", "B"));
            Control table = showEditableTable(tableType, List.of(row), comboBoxColumn);
            tableType.edit(table, 0, comboBoxColumn);
            ComboBox<String> comboBox = getComboBox(table, 0);
            comboBox.getSelectionModel().select("B");

            pressKey(table, KeyCode.ESCAPE);

            assertEquals("A", row.second());
            assertEquals("A", comboBox.getSelectionModel().getSelectedItem());
            assertFalse(comboBox.isShowing());
            assertFalse(((ExtendedTable<?>) table).isEditing());
            assertSame(table, table.getScene().getFocusOwner());
        });
    }

    @DisplayName("TAB in the popup of a ComboBox cell commits the chosen value and moves the edit to the next cell")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testTabInThePopupCommitsAndMovesTheEdit(TableType tableType) {
        runOnFxThread(() -> {
            Row row = new Row("1", "A", null);
            TableColumnBase<?, ?> comboBoxColumn = tableType.createComboBoxColumn(List.of("A", "B"));
            Control table = showEditableTable(tableType, List.of(row, new Row("2", "A", null)),
                    tableType.createStringColumn(), comboBoxColumn);
            tableType.edit(table, 0, comboBoxColumn);
            ComboBox<String> comboBox = getComboBox(table, 0);
            comboBox.getSelectionModel().select("B");

            pressKey(table, KeyCode.TAB);

            assertEquals("B", row.second());
            assertFalse(comboBox.isShowing());
            assertTrue(table.getScene().getFocusOwner() instanceof TextField);
        });
    }

    @SuppressWarnings("unchecked")
    private static ComboBox<String> getComboBox(Control table, int index) {
        return (ComboBox<String>) table.lookupAll(".combo-box").stream()
                .filter(node -> node.getParent() instanceof IndexedCell<?> cell && cell.getIndex() == index)
                .findFirst().orElseThrow();
    }

    /// Presses the given key on the focused node, which the showing popup gets redirected like a real key press.
    private static void pressKey(Control table, KeyCode code) {
        Event.fireEvent(table.getScene().getFocusOwner(),
                new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, false, false, false));
    }

    private static Control showEditableTable(TableType tableType, List<Row> rows, TableColumnBase<?, ?>... columns) {
        Control table = tableType.createTable(List.of(columns), rows);
        tableType.setEditable(table, true);
        showInStage(table, 400, 300);
        return table;
    }
}
