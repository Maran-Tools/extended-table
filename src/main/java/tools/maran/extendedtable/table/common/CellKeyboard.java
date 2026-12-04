package tools.maran.extendedtable.table.common;

import java.util.List;
import java.util.Objects;
import java.util.StringJoiner;
import java.util.function.IntSupplier;

import javafx.scene.control.TableColumnBase;
import javafx.scene.control.TablePositionBase;
import javafx.scene.control.TableSelectionModel;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;

import tools.maran.extendedtable.filter.FilterableColumn;

/// Handles the keys of a table to traverse and edit its cells:
///
/// - TAB while editing moves the edit to the next editable cell, SHIFT + TAB to the previous one, like spreadsheets do.
/// Without editing, TAB is left to the focus traversal, so the focus leaves the table like for any other control.
///
/// - SHORTCUT + C copies the text of the selected cells, with columns separated by a tab and rows by a line break, like
/// spreadsheets do. Unselected cells between selected ones are copied empty. A text with a tab, line break or quote is
/// quoted, unless it is the only copied cell.
///
/// - SHORTCUT + V or typing a character, also a space, edits the focused cell, when it has a text input, and replaces
/// its text with the pasted text or the character, without a commit.
///
/// - SPACE toggles and commits the CheckBox of the focused cell, when it has one. ENTER starts the edit of any cell,
/// which focuses the CheckBox.
///
/// @param <T>
///         the item type
/// @author Marius Hanl
public final class CellKeyboard<T> {

    private static final KeyCombination TAB = new KeyCodeCombination(KeyCode.TAB, KeyCombination.SHIFT_ANY);
    private static final KeyCombination COPY = new KeyCodeCombination(KeyCode.C, KeyCombination.SHORTCUT_DOWN);
    private static final KeyCombination PASTE = new KeyCodeCombination(KeyCode.V, KeyCombination.SHORTCUT_DOWN);
    private static final KeyCombination SPACE = new KeyCodeCombination(KeyCode.SPACE);

    private final ExtendedTable<T> table;
    private final IntSupplier rowCount;

    /// Creates a new [CellKeyboard] instance.
    ///
    /// @param table
    ///         the table to handle the keys for
    /// @param rowCount
    ///         returns the number of rows
    public CellKeyboard(ExtendedTable<T> table, IntSupplier rowCount) {
        this.table = table;
        this.rowCount = rowCount;
    }

    /// Handles TAB while editing as event filter, as the editor of the cell consumes it otherwise, and consumes it.
    ///
    /// @param event
    ///         the pressed key
    public void onEditKeyPressed(KeyEvent event) {
        if (table.isEditing() && TAB.match(event)) {
            editNextCell(event);
        }
    }

    /// Handles the given pressed key as event handler and consumes it, if it was handled.
    ///
    /// @param event
    ///         the pressed key
    public void onKeyPressed(KeyEvent event) {
        // Only the keys of the table itself, as the ones of e.g. a header button pass the table as well.
        if (table.isEditing() || event.getTarget() != table) {
            return;
        }

        if (COPY.match(event)) {
            copy();
            event.consume();
        } else if (PASTE.match(event)) {
            String text = Clipboard.getSystemClipboard().getString();
            if (text != null) {
                passToCell(event, text);
            }
        } else if (SPACE.match(event)) {
            passToCell(event, null);
        }
    }

    /// Handles the given typed key as event handler, which edits the focused cell with the typed character, and
    /// consumes it, if it was handled.
    ///
    /// @param event
    ///         the typed key
    public void onKeyTyped(KeyEvent event) {
        if (table.isEditing() || event.getTarget() != table || !isTypedText(event)) {
            return;
        }

        passToCell(event, event.getCharacter());
    }

    /// Returns the text of the given cells, with columns separated by a tab and rows by a line break.
    private String buildText(List<Integer> rows, List<? extends TableColumnBase<T, ?>> columns) {
        TableSelectionModel<T> selectionModel = table.getSelectionModel();
        // A single cell is copied as it is, so it can be pasted into a text input again.
        boolean quote = rows.size() > 1 || columns.size() > 1;
        StringJoiner text = new StringJoiner("\n");
        for (int row : rows) {
            StringJoiner line = new StringJoiner("\t");
            for (TableColumnBase<T, ?> column : columns) {
                String cellText = selectionModel.isSelected(row, column) ? getCellText(column, row) : "";

                if (quote) {
                    line.add(quote(cellText));
                } else {
                    line.add(cellText);
                }
            }
            text.add(line.toString());
        }
        return text.toString();
    }

    private void copy() {
        TableSelectionModel<T> selectionModel = table.getSelectionModel();
        if (selectionModel == null) {
            return;
        }

        List<Integer> rows = selectionModel.getSelectedIndices().stream().sorted().distinct().toList();
        if (rows.isEmpty()) {
            return;
        }

        List<? extends TableColumnBase<T, ?>> columns = table.getVisibleLeafColumns().stream()
                .filter(column -> rows.stream().anyMatch(row -> selectionModel.isSelected(row, column))).toList();
        if (columns.isEmpty()) {
            return;
        }

        ClipboardContent content = new ClipboardContent();
        content.putString(buildText(rows, columns));
        Clipboard.getSystemClipboard().setContent(content);
    }

    /// Selects, scrolls to and edits the given cell, and returns true, when it is editing.
    private boolean edit(int row, TableColumnBase<T, ?> column) {
        TableSelectionModel<T> selectionModel = table.getSelectionModel();
        if (selectionModel != null) {
            selectionModel.clearAndSelect(row, column);
        }
        table.scrollIntoView(row, column);
        table.edit(row, column);
        return table.isEditing();
    }

    private void editNextCell(KeyEvent event) {
        List<? extends TableColumnBase<T, ?>> columns = table.getVisibleLeafColumns().stream()
                .filter(TableColumnBase::isEditable).toList();
        // The editing column may have become hidden or not editable while editing.
        if (columns.isEmpty()) {
            return;
        }

        int step = event.isShiftDown() ? -1 : 1;
        // Not the focused cell, as an edit started from code does not move the focus.
        TablePositionBase<?> editingCell = table.getEditingCell();
        int row = editingCell.getRow();
        int column = columns.indexOf(editingCell.getTableColumn());
        // A non-editable column is treated as being right before the first editable column.
        if (column == -1 && step == -1) {
            column = 0;
        }

        // Ends the edit first, as the cell canceling later would end the next edit.
        table.edit(-1, null);
        editNextEditableCell(row, column, step, columns);

        event.consume();
    }

    /// Edits the next cell after the given one, which can be edited. Cells which refuse to edit are skipped, but at
    /// most one row. Ends when the next cell is the given one again.
    private void editNextEditableCell(int row, int column, int step, List<? extends TableColumnBase<T, ?>> columns) {
        int count = rowCount.getAsInt();
        if (count == 0) {
            return;
        }

        int startRow = row;
        int startColumn = column;
        for (int i = 0; i < columns.size(); i++) {
            column += step;
            if (column == -1 || column == columns.size()) {
                column = Math.floorMod(column, columns.size());
                row += step;
                if (row < 0 || row >= count) {
                    row = step == 1 ? 0 : count - 1;
                }
            }

            if (row == startRow && column == startColumn) {
                return;
            }

            if (edit(row, columns.get(column))) {
                return;
            }
        }
    }

    private static String getCellText(TableColumnBase<?, ?> column, int row) {
        String text = column instanceof FilterableColumn<?> filterableColumn ? filterableColumn.getCellText(row) : null;
        return text != null ? text : Objects.toString(column.getCellData(row), "");
    }

    private static boolean isTypedText(KeyEvent event) {
        if ((event.isControlDown() || event.isMetaDown()) && !event.isAltDown()) {
            return false;
        }

        String character = event.getCharacter();
        // SHIFT + SPACE selects up to the focused cell.
        if (event.isShiftDown() && character.equals(" ")) {
            return false;
        }

        return !character.isEmpty() && !Character.isISOControl(character.charAt(0));
    }

    private void passToCell(KeyEvent event, String text) {
        if (!table.isEditable()) {
            return;
        }

        TableColumnBase<T, ?> column = table.getFocusedColumn();
        if (column == null || !column.isEditable()) {
            return;
        }

        int row = table.getFocusModel().getFocusedIndex();
        if (row == -1) {
            return;
        }

        table.scrollIntoView(row, column);
        table.getProperties().put(ExtendedTableSkin.CELL_KEY, new CellKeyEvent<>(row, column, event, text));
    }

    private static String quote(String text) {
        if (!text.contains("\t") && !text.contains("\n") && !text.contains("\r") && !text.contains("\"")) {
            return text;
        }
        return '"' + text.replace("\"", "\"\"") + '"';
    }
}
