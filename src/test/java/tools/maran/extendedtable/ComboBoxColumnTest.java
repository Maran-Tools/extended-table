package tools.maran.extendedtable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.IndexedCell;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableColumnBase;
import javafx.scene.control.TableSelectionModel;
import javafx.scene.control.TextField;
import javafx.scene.control.skin.ComboBoxListViewSkin;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.Region;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import tools.maran.extendedtable.data.Row;
import tools.maran.extendedtable.data.TableType;
import tools.maran.extendedtable.table.common.ExtendedTable;

/// Tests the ComboBox columns.
///
/// @author Marius Hanl
class ComboBoxColumnTest extends ControlTest {

    @DisplayName("Clicking the arrow of a ComboBox cell opens the popup, also when the cell is not selected, and another click hides it")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testClickingTheArrowOpensThenHidesThePopup(TableType tableType) {
        runOnFxThread(() -> {
            Control table = showEditableTable(tableType, List.of(new Row("1", "A", null), new Row("2", "A", null)),
                    tableType.createComboBoxColumn(List.of("A", "B")));
            ComboBox<String> comboBox = lookupInRow(table, ".cell-combo-box", 1);

            Region arrow = (Region) comboBox.lookup(".arrow-button");
            clickAt(arrow, arrow.getWidth() / 2, arrow.getHeight() / 2);

            assertTrue(comboBox.isShowing());
            assertEquals(1, ((ExtendedTable<?>) table).getSelectionModel().getSelectedIndex());

            clickAt(arrow, arrow.getWidth() / 2, arrow.getHeight() / 2);

            assertFalse(comboBox.isShowing());
            assertFalse(((ExtendedTable<?>) table).isEditing());
        });
    }

    @DisplayName("Clicking the ComboBox of a cell selects only its row, like a click on the cell")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testClickingTheComboBoxSelectsOnlyItsRow(TableType tableType) {
        runOnFxThread(() -> {
            Control table = showEditableTable(tableType,
                    List.of(new Row("1", "A", null), new Row("2", "A", null), new Row("3", "A", null)),
                    tableType.createComboBoxColumn(List.of("A", "B")));
            TableSelectionModel<?> selectionModel = ((ExtendedTable<?>) table).getSelectionModel();
            selectionModel.setSelectionMode(SelectionMode.MULTIPLE);
            selectionModel.select(0);

            click(lookupInRow(table, ".cell-combo-box", 2));

            assertEquals(List.of(2), selectionModel.getSelectedIndices());
        });
    }

    @DisplayName("Clicking the text of a ComboBox cell selects it, the next click opens the popup and another hides it")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testClickingTheTextSelectsThenOpensThenHides(TableType tableType) {
        runOnFxThread(() -> {
            Control table = showEditableTable(tableType, List.of(new Row("1", "A", null), new Row("2", "A", null)),
                    tableType.createComboBoxColumn(List.of("A", "B")));
            ComboBox<String> comboBox = lookupInRow(table, ".cell-combo-box", 1);
            double y = comboBox.getHeight() / 2;

            clickAt(comboBox, 2, y);
            assertFalse(comboBox.isShowing());
            assertEquals(1, ((ExtendedTable<?>) table).getSelectionModel().getSelectedIndex());

            clickAt(comboBox, 2, y);
            assertTrue(comboBox.isShowing());

            clickAt(comboBox, 2, y);
            assertFalse(comboBox.isShowing());
            assertFalse(((ExtendedTable<?>) table).isEditing());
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
            ComboBox<String> comboBox = lookupInRow(table, ".cell-combo-box", 0);
            comboBox.getSelectionModel().select("B");

            // The showing popup gets the key redirected from the focus owner, like a real key press.
            pressKey(table.getScene().getFocusOwner(), KeyCode.ESCAPE, false);

            assertEquals("A", row.second());
            assertEquals("A", comboBox.getSelectionModel().getSelectedItem());
            assertFalse(comboBox.isShowing());
            assertFalse(((ExtendedTable<?>) table).isEditing());
            assertSame(table, table.getScene().getFocusOwner());
        });
    }

    @DisplayName("The popup of a ComboBox cell starts at the cell and is as wide, or wider for long items")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testPopupIsAlignedWithTheCell(TableType tableType) {
        runOnFxThread(() -> {
            for (String item : List.of("A", "A very long item ".repeat(3))) {
                TableColumnBase<?, ?> comboBoxColumn = tableType.createComboBoxColumn(List.of(item));
                comboBoxColumn.setPrefWidth(200);
                Control table = showEditableTable(tableType, List.of(new Row("1", "A", null)), comboBoxColumn);

                tableType.edit(table, 0, comboBoxColumn);
                table.layout();

                ComboBox<String> comboBox = lookupInRow(table, ".cell-combo-box", 0);
                Region cell = (Region) comboBox.getParent();
                Region popupContent = (Region) ((ComboBoxListViewSkin<?>) comboBox.getSkin()).getPopupContent();
                assertEquals(cell.localToScreen(0, 0).getX(), popupContent.localToScreen(0, 0).getX(), 0.01);
                if ("A".equals(item)) {
                    assertEquals(cell.getWidth(), popupContent.getWidth(), 0.01);
                } else {
                    assertTrue(popupContent.getWidth() > cell.getWidth());
                }
                comboBox.hide();
            }
        });
    }

    @DisplayName("TAB in the popup of a ComboBox cell commits the chosen value and moves the edit to the next cell")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testTabInThePopupCommitsAndMovesTheEdit(TableType tableType) {
        runOnFxThread(() -> {
            Row row = new Row("1", "A", null);
            TableColumnBase<?, ?> comboBoxColumn = tableType.createComboBoxColumn(List.of("A", "B"));
            TableColumnBase<?, ?> stringColumn = tableType.createStringColumn();
            Control table = showEditableTable(tableType, List.of(row, new Row("2", "A", null)), stringColumn,
                    comboBoxColumn);
            tableType.edit(table, 0, comboBoxColumn);
            ComboBox<String> comboBox = lookupInRow(table, ".cell-combo-box", 0);
            comboBox.getSelectionModel().select("B");

            // The showing popup gets the key redirected from the focus owner, like a real key press.
            pressKey(table.getScene().getFocusOwner(), KeyCode.TAB, false);

            assertEquals("B", row.second());
            ExtendedTable<?> extendedTable = (ExtendedTable<?>) table;
            assertFalse(comboBox.isShowing());
            assertEquals(1, extendedTable.getEditingCell().getRow());
            assertSame(stringColumn, extendedTable.getEditingCell().getTableColumn());
            assertInstanceOf(TextField.class, table.getScene().getFocusOwner());
        });
    }

    @DisplayName("The text of a ComboBox cell shows the item chosen in the popup")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testTextShowsTheChosenItem(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> comboBoxColumn = tableType.createComboBoxColumn(List.of("A", "B"));
            Control table = showEditableTable(tableType, List.of(new Row("1", "A", null)), comboBoxColumn);
            IndexedCell<?> cell = tableType.getCell(table, 0, comboBoxColumn);
            assertEquals("A", cell.getText());

            tableType.edit(table, 0, comboBoxColumn);
            ComboBox<String> comboBox = lookupInRow(table, ".cell-combo-box", 0);
            comboBox.getSelectionModel().select("B");

            assertEquals("B", cell.getText());
        });
    }

}
