package tools.maran.extendedtable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.event.Event;
import javafx.geometry.Bounds;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableColumnBase;
import javafx.scene.control.TableSelectionModel;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import tools.maran.extendedtable.data.Row;
import tools.maran.extendedtable.data.TableType;
import tools.maran.extendedtable.table.common.ExtendedTable;
import tools.maran.extendedtable.tableview.ExtendedTableView;
import tools.maran.extendedtable.treetableview.ExtendedTreeTableView;

/// Tests the keyboard handling of the cells, such as the navigation, the copy of their text and editing by typing.
///
/// @author Marius Hanl
class CellKeyboardTest extends ControlTest {

    private static final Color MODENA_FOCUS_COLOR = Color.web("#039ed3");

    /// Fills the clipboard, so a copy that does nothing can not pass by a text left from another test.
    @BeforeEach
    void fillClipboard() {
        runOnFxThread(() -> putInClipboard("before"));
    }

    @DisplayName("The cell of the CheckBox focused by TAB shows the focus ring, not its box")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testCellOfTheFocusedCheckBoxShowsTheFocusRing(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> stringColumn = tableType.createStringColumn();
            TableColumnBase<?, ?> checkBoxColumn = tableType.createCheckBoxColumn();
            Control table = showEditableTable(tableType, List.of(new Row("false", "A", null)), stringColumn,
                    checkBoxColumn);
            CheckBox checkBox = lookupInRow(table, ".check-box", 0);
            Region box = (Region) checkBox.lookup(".box");
            Region cell = (Region) checkBox.getParent();

            tableType.edit(table, 0, stringColumn);
            pressKey(table.getScene().getFocusOwner(), KeyCode.TAB, false);
            table.applyCss();
            table.layout();

            assertSame(checkBox, table.getScene().getFocusOwner());
            assertEquals(MODENA_FOCUS_COLOR, cell.getBackground().getFills().getFirst().getFill());
            assertNotEquals(MODENA_FOCUS_COLOR, box.getBackground().getFills().getFirst().getFill());
        });
    }

    @DisplayName("SHORTCUT + C on a focused header button does not copy the cells")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testCopyOnAHeaderButtonIsNotHandled(TableType tableType) {
        runOnFxThread(() -> {
            Control table = createShownTable(tableType, tableType.createStringColumn());
            selectRows(table, 0);
            Button headerButton = new Button();
            ExtendedTable<?> extendedTable = (ExtendedTable<?>) table;
            extendedTable.setShowHeader(true);
            extendedTable.getHeaderButtons().add(headerButton);
            table.layout();
            headerButton.requestFocus();

            pressShortcut(headerButton, KeyCode.C);

            assertEquals("before", Clipboard.getSystemClipboard().getString());
        });
    }

    @DisplayName("SHORTCUT + C quotes the text of multiple cells which contains a tab, line break or quote")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testCopyQuotesTheTextOfMultipleCells(TableType tableType) {
        runOnFxThread(() -> {
            Control table = showEditableTable(tableType,
                    List.of(new Row("a\tb", "A", null), new Row("c\nd", "B", null), new Row("say \"e\"", "A", null)),
                    tableType.createStringColumn());
            selectRows(table, 0, 1, 2);

            pressShortcut(table, KeyCode.C);

            assertEquals("\"a\tb\"\n\"c\nd\"\n\"say \"\"e\"\"\"", Clipboard.getSystemClipboard().getString());
        });
    }

    @DisplayName("SHORTCUT + C copies the selected cells and still reaches a key handler of the table")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testCopyReachesAKeyHandlerOfTheTable(TableType tableType) {
        runOnFxThread(() -> {
            Control table = createShownTable(tableType, tableType.createStringColumn());
            selectRows(table, 0);
            AtomicInteger handled = new AtomicInteger();
            table.addEventHandler(KeyEvent.KEY_PRESSED, _ -> handled.incrementAndGet());

            pressShortcut(table, KeyCode.C);

            assertEquals("1", Clipboard.getSystemClipboard().getString());
            assertEquals(1, handled.get());
        });
    }

    @DisplayName("SHORTCUT + C copies unselected cells between the selected cells empty")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testCopySelectedCellsKeepsTheColumns(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> stringColumn = tableType.createStringColumn();
            TableColumnBase<?, ?> valueColumn = tableType.createColumn("Column", "V");
            Control table = createShownTable(tableType, stringColumn, valueColumn);
            ExtendedTable<?> extendedTable = (ExtendedTable<?>) table;
            extendedTable.getSelectionModel().setCellSelectionEnabled(true);
            extendedTable.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
            tableType.select(table, 0, stringColumn);
            tableType.select(table, 1, valueColumn);

            pressShortcut(table, KeyCode.C);

            assertEquals("1\t\n\tV", Clipboard.getSystemClipboard().getString());
        });
    }

    @DisplayName("SHORTCUT + C copies the selected rows with tab separated columns")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testCopySelectedRows(TableType tableType) {
        runOnFxThread(() -> {
            Control table = createShownTable(tableType, tableType.createStringColumn(),
                    tableType.createColumn("Column", "V"));
            selectRows(table, 0, 1);

            pressShortcut(table, KeyCode.C);

            assertEquals("1\tV\n2\tV", Clipboard.getSystemClipboard().getString());
        });
    }

    @DisplayName("SHORTCUT + C copies a single cell as it is, even when its text is empty")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testCopySingleCellAsItIs(TableType tableType) {
        runOnFxThread(() -> {
            Control table = showEditableTable(tableType, List.of(new Row("c\nd", "A", null), new Row("", "B", null)),
                    tableType.createStringColumn());

            selectRows(table, 0);
            pressShortcut(table, KeyCode.C);
            assertEquals("c\nd", Clipboard.getSystemClipboard().getString());

            selectRows(table, 1);
            pressShortcut(table, KeyCode.C);
            assertEquals("", Clipboard.getSystemClipboard().getString());
        });
    }

    @DisplayName("SHORTCUT + C copies while a JavaFX cell is edited, which shows no editor")
    @Test
    void testCopyWhileAJavaFxCellIsEdited() {
        runOnFxThread(() -> {
            TableColumn<Row, String> column = new TableColumn<>();
            column.setCellValueFactory(features -> new SimpleStringProperty(features.getValue().first()));
            ExtendedTableView<Row> table = new ExtendedTableView<>(
                    FXCollections.observableArrayList(new Row("1", "A", null)));
            table.getColumns().setAll(List.of(column));
            table.setEditable(true);
            showInStage(table, 400, 300);
            table.getSelectionModel().select(0);
            table.edit(0, column);

            pressShortcut(table, KeyCode.C);

            assertEquals("1", Clipboard.getSystemClipboard().getString());
        });
    }

    @DisplayName("Typing or pasting does not edit a cell with an unknown editor")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testKeysDoNotEditACellWithAnUnknownEditor(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> column = tableType.createColumn("Column", "value");
            Control table = createShownTable(tableType, column);
            AtomicInteger editStarts = new AtomicInteger();
            tableType.onEditStart(column, editStarts::incrementAndGet);
            tableType.select(table, 0, column);

            typeKey(table, "x", false);
            pressShortcut(table, KeyCode.V);

            assertEquals(0, editStarts.get());
            assertFalse(((ExtendedTable<?>) table).isEditing());
            assertSame(table, table.getScene().getFocusOwner());
        });
    }

    @DisplayName("The keys do not fail without a selection and focus model")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testKeysWithoutSelectionAndFocusModel(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> firstColumn = tableType.createStringColumn();
            TableColumnBase<?, ?> secondColumn = tableType.createStringColumn();
            Control table = createShownTable(tableType, firstColumn, secondColumn);
            ExtendedTable<?> extendedTable = (ExtendedTable<?>) table;

            tableType.edit(table, 0, firstColumn);
            removeSelectionAndFocusModel(table);
            pressKey(table, KeyCode.TAB, false);

            assertSame(secondColumn, extendedTable.getEditingCell().getTableColumn());

            extendedTable.edit(-1, null);

            pressShortcut(table, KeyCode.C);
            pressShortcut(table, KeyCode.V);
            typeKey(table, "a", false);

            assertEquals("before", Clipboard.getSystemClipboard().getString());
            assertFalse(extendedTable.isEditing());
        });
    }

    @DisplayName("SHORTCUT + V does not edit a cell without a text input")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testPasteDoesNotEditACellWithoutTextInput(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> checkBoxColumn = tableType.createCheckBoxColumn();
            Control table = createShownTable(tableType, checkBoxColumn);
            tableType.select(table, 0, checkBoxColumn);

            pressShortcut(table, KeyCode.V);

            assertFalse(((ExtendedTable<?>) table).isEditing());
        });
    }

    @DisplayName("SHORTCUT + V edits the focused cell, pastes into its text input, without a commit, and still reaches a key handler of the table")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testPasteEditsTheFocusedCell(TableType tableType) {
        runOnFxThread(() -> {
            Row row = new Row("1", "A", null);
            TableColumnBase<?, ?> stringColumn = tableType.createStringColumn();
            Control table = showEditableTable(tableType, List.of(row), stringColumn);
            tableType.select(table, 0, stringColumn);
            putInClipboard("x");
            AtomicInteger handled = new AtomicInteger();
            table.addEventHandler(KeyEvent.KEY_PRESSED, _ -> handled.incrementAndGet());

            pressShortcut(table, KeyCode.V);

            TextField textField = (TextField) table.getScene().getFocusOwner();
            assertEquals("x", textField.getText());
            assertEquals("1", row.first());
            assertEquals(1, handled.get());
        });
    }

    @DisplayName("Scrolling the last row into view creates its cell, regardless of the height of the table")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testScrollIntoViewCreatesTheCellOfTheLastRow(TableType tableType) {
        runOnFxThread(() -> {
            // JavaFX stops one row before the last row for some of these heights.
            for (int height = 290; height <= 310; height++) {
                TableColumnBase<?, ?> column = tableType.createStringColumn();
                Control table = tableType.createTable(List.of(column), createRows());
                tableType.setEditable(table, true);
                showInStage(table, 400, height);
                ExtendedTable<?> extendedTable = (ExtendedTable<?>) table;

                extendedTable.scrollIntoView(99, null);
                tableType.edit(table, 99, column);

                assertTrue(extendedTable.isEditing(), "height " + height);
            }
        });
    }

    @DisplayName("SHIFT + SPACE selects up to the focused cell and does not edit it")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testShiftSpaceDoesNotEditTheFocusedCell(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> stringColumn = tableType.createStringColumn();
            Control table = showEditableTable(tableType, List.of(new Row("1", "A", null), new Row("2", "A", null)),
                    stringColumn);
            ExtendedTable<?> extendedTable = (ExtendedTable<?>) table;
            extendedTable.getSelectionModel().setCellSelectionEnabled(true);
            extendedTable.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
            tableType.select(table, 0, stringColumn);
            tableType.focus(table, 1, stringColumn);

            pressKey(table, KeyCode.SPACE, true);
            typeKey(table, " ", true);

            assertEquals(List.of(0, 1), extendedTable.getSelectionModel().getSelectedIndices());
            assertFalse(extendedTable.isEditing());
        });
    }

    @DisplayName("SHIFT + TAB while editing a column, which is not editable anymore, edits the last cell of the row before")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testShiftTabWhileEditingAColumnWhichIsNotEditableAnymore(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> firstColumn = tableType.createStringColumn();
            TableColumnBase<?, ?> lastColumn = tableType.createStringColumn();
            Control table = createShownTable(tableType, firstColumn, tableType.createStringColumn(), lastColumn);
            ExtendedTable<?> extendedTable = (ExtendedTable<?>) table;

            tableType.edit(table, 1, firstColumn);
            firstColumn.setEditable(false);
            pressKey(table.getScene().getFocusOwner(), KeyCode.TAB, true);

            assertTrue(extendedTable.isEditing());
            assertEquals(0, extendedTable.getEditingCell().getRow());
            assertSame(lastColumn, extendedTable.getEditingCell().getTableColumn());
        });
    }

    @DisplayName("SHIFT + TAB while editing the last row edits the new last row, when the commit removes the last row")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testShiftTabWhileEditingEditsTheNewLastRowWhenTheCommitRemovesTheLastRow(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> firstColumn = tableType.createStringColumn();
            TableColumnBase<?, ?> lastColumn = tableType.createStringColumn();
            Control table = showEditableTable(tableType, createRows(), firstColumn, lastColumn);
            ExtendedTable<?> extendedTable = (ExtendedTable<?>) table;
            extendedTable.setOnCommit(_ -> extendedTable.getBackingItems().removeLast());

            extendedTable.scrollIntoView(99, null);
            tableType.edit(table, 99, firstColumn);
            TextField textField = (TextField) table.getScene().getFocusOwner();
            textField.setText("x");
            pressKey(textField, KeyCode.TAB, true);

            assertEquals(99, extendedTable.getItems().size());
            assertTrue(extendedTable.isEditing());
            assertEquals(98, extendedTable.getEditingCell().getRow());
            assertSame(lastColumn, extendedTable.getEditingCell().getTableColumn());
        });
    }

    @DisplayName("SHIFT + TAB while editing the first cell edits the last cell, which is scrolled into view")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testShiftTabWhileEditingWrapsToTheLastRow(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> firstColumn = tableType.createStringColumn();
            TableColumnBase<?, ?> lastColumn = tableType.createStringColumn();
            Control table = showEditableTable(tableType, createRows(), firstColumn, lastColumn);
            ExtendedTable<?> extendedTable = (ExtendedTable<?>) table;

            tableType.edit(table, 0, firstColumn);
            pressKey(table.getScene().getFocusOwner(), KeyCode.TAB, true);

            assertEquals(99, extendedTable.getFocusModel().getFocusedIndex());
            assertSame(lastColumn, extendedTable.getFocusedColumn());
            assertTrue(extendedTable.isEditing());
            assertInstanceOf(TextField.class, table.getScene().getFocusOwner());
        });
    }

    @DisplayName("SPACE edits the focused cell like a typed character and replaces its text with a space")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testSpaceEditsTheFocusedCellWithASpace(TableType tableType) {
        runOnFxThread(() -> {
            Row row = new Row("1", "A", null);
            TableColumnBase<?, ?> stringColumn = tableType.createStringColumn();
            Control table = showEditableTable(tableType, List.of(row), stringColumn);
            tableType.select(table, 0, stringColumn);

            pressKey(table, KeyCode.SPACE, false);
            assertFalse(((ExtendedTable<?>) table).isEditing());

            typeKey(table, " ", false);
            assertEquals(" ", ((TextField) table.getScene().getFocusOwner()).getText());
        });
    }

    @DisplayName("SPACE on a cell which can not be edited is left to JavaFX, which selects the focused cell")
    @ParameterizedTest
    @EnumSource(TableType.class)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    void testSpaceOnANonEditableCellSelectsIt(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> stringColumn = tableType.createStringColumn();
            Control table = createShownTable(tableType, stringColumn);
            tableType.setEditable(table, false);
            ExtendedTable<?> extendedTable = (ExtendedTable<?>) table;
            TableSelectionModel selectionModel = extendedTable.getSelectionModel();
            selectionModel.setCellSelectionEnabled(true);
            selectionModel.setSelectionMode(SelectionMode.MULTIPLE);
            tableType.select(table, 0, stringColumn);
            tableType.focus(table, 1, stringColumn);

            pressKey(table, KeyCode.SPACE, false);

            assertTrue(selectionModel.isSelected(1, stringColumn));
        });
    }

    @DisplayName("SPACE toggles and commits the CheckBox of the focused cell, ENTER edits it and focuses the CheckBox")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testSpaceTogglesAndEnterEditsTheCheckBox(TableType tableType) {
        runOnFxThread(() -> {
            Row row = new Row("false", "A", null);
            TableColumnBase<?, ?> checkBoxColumn = tableType.createCheckBoxColumn();
            Control table = showEditableTable(tableType, List.of(row), checkBoxColumn);
            tableType.select(table, 0, checkBoxColumn);

            pressKey(table, KeyCode.SPACE, false);
            assertEquals("true", row.first());
            assertFalse(((ExtendedTable<?>) table).isEditing());
            assertSame(table, table.getScene().getFocusOwner());

            pressKey(table, KeyCode.ENTER, false);
            assertEquals("true", row.first());
            assertTrue(((ExtendedTable<?>) table).isEditing());
            assertInstanceOf(CheckBox.class, table.getScene().getFocusOwner());
        });
    }

    @DisplayName("TAB into a ComboBox cell shows its popup, TAB out of it hides the popup again")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testTabIntoAComboBoxCellShowsItsPopup(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> stringColumn = tableType.createStringColumn();
            Control table = createShownTable(tableType, stringColumn,
                    tableType.createComboBoxColumn(List.of("A", "B")));
            ComboBox<?> comboBox = lookupInRow(table, ".cell-combo-box", 0);

            tableType.edit(table, 0, stringColumn);
            pressKey(table.getScene().getFocusOwner(), KeyCode.TAB, false);

            assertTrue(comboBox.isShowing());
            assertSame(comboBox, table.getScene().getFocusOwner());

            pressKey(comboBox, KeyCode.TAB, false);

            assertFalse(comboBox.isShowing());
            assertInstanceOf(TextField.class, table.getScene().getFocusOwner());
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

    @DisplayName("TAB while editing a cell, whose edit was started without focusing it, edits the next cell of the editing one")
    @ParameterizedTest
    @EnumSource(TableType.class)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    void testTabWhileEditingAnUnfocusedCellEditsTheNextCell(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> firstColumn = tableType.createStringColumn();
            TableColumnBase<?, ?> secondColumn = tableType.createStringColumn();
            Control table = showEditableTable(tableType, List.of(new Row("1", "A", null), new Row("2", "B", null)),
                    firstColumn, secondColumn);
            ExtendedTable extendedTable = (ExtendedTable) table;
            tableType.select(table, 0, secondColumn);

            extendedTable.edit(1, firstColumn);
            pressKey(table.getScene().getFocusOwner(), KeyCode.TAB, false);

            assertEquals(1, extendedTable.getEditingCell().getRow());
            assertSame(secondColumn, extendedTable.getEditingCell().getTableColumn());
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
            Control table = showEditableTable(tableType, List.of(row), firstColumn, secondColumn);

            tableType.edit(table, 0, firstColumn);
            TextField textField = (TextField) table.getScene().getFocusOwner();
            textField.setText("x");
            pressKey(textField, KeyCode.TAB, false);

            assertEquals("x", row.first());
            assertSame(secondColumn, ((ExtendedTable<?>) table).getFocusedColumn());
            assertTrue(((ExtendedTable<?>) table).isEditing());
            assertInstanceOf(TextField.class, table.getScene().getFocusOwner());
        });
    }

    @DisplayName("TAB while editing edits the next cell, also when its column was out of view with a fixed cell size")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testTabWhileEditingEditsTheNextCellOutOfView(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> firstColumn = tableType.createStringColumn();
            TableColumnBase<?, ?> secondColumn = tableType.createStringColumn();
            firstColumn.setPrefWidth(500);
            secondColumn.setPrefWidth(300);
            Control table = createShownTable(tableType, firstColumn, secondColumn);
            // With a fixed cell size, a row only has the cells of the visible columns.
            table.setStyle("-fx-fixed-cell-size: 24;");
            table.applyCss();
            table.layout();

            tableType.edit(table, 0, firstColumn);
            pressKey(table.getScene().getFocusOwner(), KeyCode.TAB, false);

            assertSame(secondColumn, ((ExtendedTable<?>) table).getFocusedColumn());
            assertEquals(0, ((ExtendedTable<?>) table).getFocusModel().getFocusedIndex());
            assertInstanceOf(TextField.class, table.getScene().getFocusOwner());
        });
    }

    @DisplayName("TAB while editing ends the edit, when the commit removes all items")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testTabWhileEditingEndsTheEditWhenTheCommitRemovesAllItems(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> column = tableType.createStringColumn();
            Control table = showEditableTable(tableType, List.of(new Row("1", "A", null)), column);
            ExtendedTable<?> extendedTable = (ExtendedTable<?>) table;
            extendedTable.setOnCommit(_ -> extendedTable.getBackingItems().clear());

            tableType.edit(table, 0, column);
            TextField textField = (TextField) table.getScene().getFocusOwner();
            textField.setText("x");
            pressKey(textField, KeyCode.TAB, false);

            assertTrue(extendedTable.getItems().isEmpty());
            assertFalse(extendedTable.isEditing());
        });
    }

    @DisplayName("TAB while editing only focuses the CheckBox, which ENTER toggles while staying in edit for the next TAB")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testTabWhileEditingFocusesTheCheckBox(TableType tableType) {
        runOnFxThread(() -> {
            Row row = new Row("false", "A", null);
            TableColumnBase<?, ?> stringColumn = tableType.createStringColumn();
            TableColumnBase<?, ?> checkBoxColumn = tableType.createCheckBoxColumn();
            Control table = showEditableTable(tableType, List.of(row), stringColumn, checkBoxColumn);

            tableType.edit(table, 0, stringColumn);
            pressKey(table.getScene().getFocusOwner(), KeyCode.TAB, false);

            assertEquals("false", row.first());
            assertInstanceOf(CheckBox.class, table.getScene().getFocusOwner());

            pressKey(table.getScene().getFocusOwner(), KeyCode.ENTER, false);

            assertEquals("true", row.first());
            assertTrue(((ExtendedTable<?>) table).isEditing());

            pressKey(table.getScene().getFocusOwner(), KeyCode.TAB, false);

            assertSame(stringColumn, ((ExtendedTable<?>) table).getFocusedColumn());
            assertInstanceOf(TextField.class, table.getScene().getFocusOwner());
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
            assertInstanceOf(TextField.class, textField);
            assertTrue(textFieldBounds.getMaxX() <= tableBounds.getMaxX(), "The text field should be fully visible");
            assertTrue(textFieldBounds.getMinX() > tableBounds.getMinX(),
                    "The table should only scroll as much as needed");
        });
    }

    @DisplayName("TAB while editing skips a cell which can not be edited")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testTabWhileEditingSkipsACellWhichCanNotBeEdited(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> firstColumn = tableType.createStringColumn();
            TableColumnBase<?, ?> secondColumn = tableType.createStringColumn();
            TableColumnBase<?, ?> thirdColumn = tableType.createStringColumn();
            Control table = showEditableTable(tableType, List.of(new Row("1", "A", null)), firstColumn, secondColumn,
                    thirdColumn);
            tableType.getCell(table, 0, secondColumn).setEditable(false);

            tableType.edit(table, 0, firstColumn);
            pressKey(table.getScene().getFocusOwner(), KeyCode.TAB, false);

            ExtendedTable<?> extendedTable = (ExtendedTable<?>) table;
            assertSame(thirdColumn, extendedTable.getFocusedColumn());
            assertSame(thirdColumn, extendedTable.getEditingCell().getTableColumn());
        });
    }

    @DisplayName("TAB while editing the only cell commits the text and ends the edit")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testTabWhileEditingTheOnlyCellEndsTheEdit(TableType tableType) {
        runOnFxThread(() -> {
            Row row = new Row("1", "A", null);
            TableColumnBase<?, ?> column = tableType.createStringColumn();
            Control table = showEditableTable(tableType, List.of(row), column);

            tableType.edit(table, 0, column);
            TextField textField = (TextField) table.getScene().getFocusOwner();
            textField.setText("x");
            pressKey(textField, KeyCode.TAB, false);

            assertEquals("x", row.first());
            assertFalse(((ExtendedTable<?>) table).isEditing());
            assertTrue(table.isFocused());
        });
    }

    @DisplayName("TAB while editing the last cell edits the first cell, which is scrolled into view")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testTabWhileEditingWrapsToTheFirstRow(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> firstColumn = tableType.createStringColumn();
            TableColumnBase<?, ?> lastColumn = tableType.createStringColumn();
            Control table = showEditableTable(tableType, createRows(), firstColumn, lastColumn);
            ExtendedTable<?> extendedTable = (ExtendedTable<?>) table;

            extendedTable.scrollIntoView(99, null);
            tableType.edit(table, 99, lastColumn);
            pressKey(table.getScene().getFocusOwner(), KeyCode.TAB, false);

            assertEquals(0, extendedTable.getFocusModel().getFocusedIndex());
            assertSame(firstColumn, extendedTable.getFocusedColumn());
            assertTrue(extendedTable.isEditing());
            assertInstanceOf(TextField.class, table.getScene().getFocusOwner());
        });
    }

    @DisplayName("TAB while editing the last cell edits the first cell, when the commit removes the last row")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testTabWhileEditingWrapsToTheFirstRowWhenTheCommitRemovesTheLastRow(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> firstColumn = tableType.createStringColumn();
            TableColumnBase<?, ?> lastColumn = tableType.createStringColumn();
            Control table = showEditableTable(tableType, createRows(), firstColumn, lastColumn);
            ExtendedTable<?> extendedTable = (ExtendedTable<?>) table;
            extendedTable.setOnCommit(_ -> extendedTable.getBackingItems().removeLast());

            extendedTable.scrollIntoView(99, null);
            tableType.edit(table, 99, lastColumn);
            TextField textField = (TextField) table.getScene().getFocusOwner();
            textField.setText("x");
            pressKey(textField, KeyCode.TAB, false);

            assertEquals(99, extendedTable.getItems().size());
            assertTrue(extendedTable.isEditing());
            assertEquals(0, extendedTable.getEditingCell().getRow());
            assertSame(firstColumn, extendedTable.getEditingCell().getTableColumn());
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
            pressControl(table.getScene().getFocusOwner(), KeyCode.TAB);

            assertSame(firstColumn, ((ExtendedTable<?>) table).getFocusedColumn());
        });
    }

    @DisplayName("TAB does not move the focus into the cells when nothing is edited")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testTabWithoutEditingDoesNotFocusTheCells(TableType tableType) {
        runOnFxThread(() -> {
            Control table = showEditableTable(tableType, List.of(new Row("1", "A", null), new Row("2", "A", null)),
                    tableType.createStringColumn(), tableType.createComboBoxColumn(List.of("A", "B")));

            pressKey(table, KeyCode.TAB, false);

            assertSame(table, table.getScene().getFocusOwner());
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

    @DisplayName("Typing does not edit or commit a cell without a text input")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testTypingDoesNotEditACellWithoutTextInput(TableType tableType) {
        runOnFxThread(() -> {
            Row row = new Row("false", "A", null);
            TableColumnBase<?, ?> checkBoxColumn = tableType.createCheckBoxColumn();
            Control table = showEditableTable(tableType, List.of(row), checkBoxColumn);
            AtomicInteger commits = new AtomicInteger();
            table.addEventHandler(ExtendedTable.commitEvent(), _ -> commits.incrementAndGet());
            tableType.select(table, 0, checkBoxColumn);

            typeKey(table, "x", false);

            assertFalse(((ExtendedTable<?>) table).isEditing());
            assertEquals(0, commits.get());
            assertEquals("false", row.first());
        });
    }

    @DisplayName("Typing a character edits the focused cell and replaces its text, without a commit")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testTypingEditsTheFocusedCell(TableType tableType) {
        runOnFxThread(() -> {
            Row row = new Row("1", "A", null);
            TableColumnBase<?, ?> stringColumn = tableType.createStringColumn();
            Control table = showEditableTable(tableType, List.of(row), stringColumn);
            tableType.select(table, 0, stringColumn);

            typeKey(table, "x", false);

            TextField textField = (TextField) table.getScene().getFocusOwner();
            assertEquals("x", textField.getText());
            assertEquals(1, textField.getCaretPosition());
            assertEquals("1", row.first());
        });
    }

    @DisplayName("Typing edits the focused cell, which is scrolled into view, also when it was scrolled away")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testTypingEditsTheFocusedCellScrolledAway(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> firstColumn = tableType.createStringColumn();
            TableColumnBase<?, ?> secondColumn = tableType.createStringColumn();
            firstColumn.setPrefWidth(500);
            secondColumn.setPrefWidth(300);
            Control table = showEditableTable(tableType, createRows(), firstColumn, secondColumn);
            // With a fixed cell size, a row only has the cells of the visible columns.
            table.setStyle("-fx-fixed-cell-size: 24;");
            table.applyCss();
            table.layout();
            ExtendedTable<?> extendedTable = (ExtendedTable<?>) table;
            extendedTable.getSelectionModel().setCellSelectionEnabled(true);
            tableType.select(table, 99, secondColumn);
            tableType.scrollIntoView(table, 0, firstColumn);
            table.layout();

            typeKey(table, "x", false);

            assertTrue(extendedTable.isEditing());
            assertEquals("x", ((TextField) table.getScene().getFocusOwner()).getText());
        });
    }

    @DisplayName("Typing in a table, which is not editable, does not scroll to the focused cell")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testTypingInANonEditableTableDoesNotScroll(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> stringColumn = tableType.createStringColumn();
            Control table = showEditableTable(tableType, createRows(), stringColumn);
            tableType.setEditable(table, false);
            tableType.select(table, 0, stringColumn);
            tableType.scrollIntoView(table, 99, stringColumn);
            table.layout();
            ScrollBar vbar = lookupScrollBar(table, Orientation.VERTICAL);
            double value = vbar.getValue();

            typeKey(table, "x", false);
            table.layout();

            assertEquals(value, vbar.getValue());
        });
    }

    @DisplayName("Typing a character with ALT GR, which is CONTROL + ALT on Windows, edits the focused cell")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testTypingWithAltGrEditsTheFocusedCell(TableType tableType) {
        runOnFxThread(() -> {
            TableColumnBase<?, ?> column = tableType.createStringColumn();
            Control table = createShownTable(tableType, column);
            tableType.select(table, 0, column);

            Event.fireEvent(table,
                    new KeyEvent(KeyEvent.KEY_TYPED, "@", "", KeyCode.UNDEFINED, false, true, true, false));

            assertEquals("@", ((TextField) table.getScene().getFocusOwner()).getText());
        });
    }

    private static List<Row> createRows() {
        return IntStream.range(0, 100).mapToObj(i -> new Row(String.valueOf(i), "A", null)).toList();
    }

    private static Control createShownTable(TableType tableType, TableColumnBase<?, ?>... columns) {
        return showEditableTable(tableType, List.of(new Row("1", "A", null), new Row("2", "A", null)), columns);
    }

    private static void putInClipboard(String text) {
        ClipboardContent content = new ClipboardContent();
        content.putString(text);
        Clipboard.getSystemClipboard().setContent(content);
    }

    private static void removeSelectionAndFocusModel(Control table) {
        if (table instanceof ExtendedTableView<?> tableView) {
            tableView.setSelectionModel(null);
            tableView.setFocusModel(null);
        } else if (table instanceof ExtendedTreeTableView<?> treeTableView) {
            treeTableView.setSelectionModel(null);
            treeTableView.setFocusModel(null);
        }
    }

    private static void selectRows(Control table, int... rows) {
        TableSelectionModel<?> selectionModel = ((ExtendedTable<?>) table).getSelectionModel();
        selectionModel.setSelectionMode(SelectionMode.MULTIPLE);
        selectionModel.clearSelection();
        selectionModel.selectIndices(-1, rows);
    }
}
