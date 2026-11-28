package tools.maran.extendedtable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.IntStream;

import javafx.event.Event;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Control;
import javafx.scene.control.TableColumnBase;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import tools.maran.extendedtable.data.Row;
import tools.maran.extendedtable.data.TableType;
import tools.maran.extendedtable.table.common.ExtendedTable;

/// Tests the keyboard navigation between the cells.
///
/// @author Marius Hanl
class CellNavigationTest extends JavaFxTest {

    @DisplayName("SHIFT + TAB while editing the first cell edits the last cell, which is scrolled into view")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testShiftTabWhileEditingWrapsToTheLastRow(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> firstColumn = tableType.createStringColumn();
            TableColumnBase<?, ?> lastColumn = tableType.createStringColumn();
            Control table = createShownTable(tableType, createRows(), firstColumn, lastColumn);
            ExtendedTable<?> extendedTable = (ExtendedTable<?>) table;

            tableType.edit(table, 0, firstColumn);
            pressKey(table.getScene().getFocusOwner(), KeyCode.TAB, true);

            assertEquals(99, extendedTable.getFocusModel().getFocusedIndex());
            assertSame(lastColumn, extendedTable.getFocusedColumn());
            assertTrue(extendedTable.isEditing());
            assertTrue(table.getScene().getFocusOwner() instanceof TextField);
        });
    }

    @DisplayName("TAB on a focused header button is not handled by the table")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testTabOnAHeaderButtonIsNotHandled(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> firstColumn = tableType.createStringColumn();
            Control table = createShownTable(tableType, firstColumn, tableType.createStringColumn());
            ExtendedTable<?> extendedTable = (ExtendedTable<?>) table;
            extendedTable.getSelectionModel().setCellSelectionEnabled(true);
            tableType.select(table, 0, firstColumn);
            Button headerButton = new Button();
            extendedTable.setShowHeader(true);
            extendedTable.getHeaderButtons().add(headerButton);
            table.layout();
            headerButton.requestFocus();

            pressKey(headerButton, KeyCode.TAB, false);

            assertSame(firstColumn, extendedTable.getFocusedColumn());
            assertFalse(extendedTable.isEditing());
        });
    }

    @DisplayName("TAB while editing commits the text and edits the next cell")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testTabWhileEditingEditsTheNextCell(TableType tableType) {
        runOnFxThread(() -> {
            Row row = new Row("1", "A", null);
            TableColumnBase<?, ?> firstColumn = tableType.createStringColumn();
            TableColumnBase<?, ?> secondColumn = tableType.createStringColumn();
            Control table = createShownTable(tableType, List.of(row), firstColumn, secondColumn);

            tableType.edit(table, 0, firstColumn);
            TextField textField = (TextField) table.getScene().getFocusOwner();
            textField.setText("x");
            pressKey(textField, KeyCode.TAB, false);

            assertEquals("x", row.first());
            assertSame(secondColumn, ((ExtendedTable<?>) table).getFocusedColumn());
            assertTrue(((ExtendedTable<?>) table).isEditing());
            assertTrue(table.getScene().getFocusOwner() instanceof TextField);
        });
    }

    @DisplayName("TAB while editing scrolls as little as possible, so the next cell is fully visible")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testTabWhileEditingScrollsTheNextCellFullyIntoView(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> firstColumn = tableType.createStringColumn();
            TableColumnBase<?, ?> secondColumn = tableType.createStringColumn();
            firstColumn.setPrefWidth(300);
            secondColumn.setPrefWidth(300);
            Control table = createShownTable(tableType, firstColumn, secondColumn);

            tableType.edit(table, 0, firstColumn);
            pressKey(table.getScene().getFocusOwner(), KeyCode.TAB, false);
            table.layout();

            Node textField = table.getScene().getFocusOwner();
            Bounds textFieldBounds = textField.localToScene(textField.getLayoutBounds());
            Bounds tableBounds = table.localToScene(table.getLayoutBounds());
            assertTrue(textField instanceof TextField);
            assertTrue(textFieldBounds.getMaxX() <= tableBounds.getMaxX(), "The text field should be fully visible");
            assertTrue(textFieldBounds.getMinX() > tableBounds.getMinX(),
                    "The table should only scroll as much as needed");
        });
    }

    @DisplayName("TAB while editing the last cell edits the first cell, which is scrolled into view")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testTabWhileEditingWrapsToTheFirstRow(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> firstColumn = tableType.createStringColumn();
            TableColumnBase<?, ?> lastColumn = tableType.createStringColumn();
            Control table = createShownTable(tableType, createRows(), firstColumn, lastColumn);
            ExtendedTable<?> extendedTable = (ExtendedTable<?>) table;

            extendedTable.scrollIntoView(99);
            tableType.edit(table, 99, lastColumn);
            pressKey(table.getScene().getFocusOwner(), KeyCode.TAB, false);

            assertEquals(0, extendedTable.getFocusModel().getFocusedIndex());
            assertSame(firstColumn, extendedTable.getFocusedColumn());
            assertTrue(extendedTable.isEditing());
            assertTrue(table.getScene().getFocusOwner() instanceof TextField);
        });
    }

    @DisplayName("CTRL + TAB while editing is not handled, so the focus traversal can leave the table")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testTabWithModifierWhileEditingIsNotHandled(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> firstColumn = tableType.createStringColumn();
            Control table = createShownTable(tableType, firstColumn, tableType.createStringColumn());

            tableType.edit(table, 0, firstColumn);
            Event.fireEvent(table.getScene().getFocusOwner(),
                    new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.TAB, false, true, false, false));

            assertSame(firstColumn, ((ExtendedTable<?>) table).getFocusedColumn());
        });
    }

    @DisplayName("TAB without editing is not handled, so the focus traversal can leave the table")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testTabWithoutEditingIsNotHandled(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> firstColumn = tableType.createStringColumn();
            Control table = createShownTable(tableType, firstColumn, tableType.createStringColumn());
            ExtendedTable<?> extendedTable = (ExtendedTable<?>) table;
            extendedTable.getSelectionModel().setCellSelectionEnabled(true);
            tableType.select(table, 0, firstColumn);

            pressKey(table, KeyCode.TAB, false);

            assertEquals(0, extendedTable.getFocusModel().getFocusedIndex());
            assertSame(firstColumn, extendedTable.getFocusedColumn());
        });
    }

    private static List<Row> createRows() {
        return IntStream.range(0, 100).mapToObj(i -> new Row(String.valueOf(i), "A", null)).toList();
    }

    private static Control createShownTable(TableType tableType, TableColumnBase<?, ?>... columns) {
        return createShownTable(tableType, List.of(new Row("1", "A", null), new Row("2", "A", null)), columns);
    }

    private static Control createShownTable(TableType tableType, List<Row> rows, TableColumnBase<?, ?>... columns) {
        Control table = tableType.createTable(List.of(columns), rows);
        tableType.setEditable(table, true);
        showInStage(table, 400, 300);
        table.requestFocus();
        return table;
    }

    private static void pressKey(Node target, KeyCode code, boolean shift) {
        Event.fireEvent(target, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, shift, false, false, false));
    }
}
