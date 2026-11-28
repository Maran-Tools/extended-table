package tools.maran.extendedtable.table.common;

import java.util.List;
import java.util.function.IntSupplier;

import javafx.scene.control.TableColumnBase;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;

/// Handles the keys of a table to traverse and edit its cells:
///
/// TAB while editing moves the edit to the next editable cell, SHIFT + TAB to the previous one, like spreadsheets do.
/// Without editing, TAB is left to the focus traversal, so the focus leaves the table like for any other control
///
/// @param <T>
///         the item type
/// @author Marius Hanl
public final class CellKeyboard<T> {

    private static final KeyCombination TAB = new KeyCodeCombination(KeyCode.TAB, KeyCombination.SHIFT_ANY);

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

    /// Handles the given key event and consumes it, if it was handled.
    ///
    /// @param event
    ///         the key event
    public void handle(KeyEvent event) {
        if (TAB.match(event) && table.isEditing()) {
            editNextCell(event);
        }
    }

    private void editNextCell(KeyEvent event) {
        List<? extends TableColumnBase<T, ?>> columns = table.getVisibleLeafColumns().stream()
                .filter(TableColumnBase::isEditable).toList();
        // The editing column may have become hidden or not editable while editing.
        if (columns.isEmpty()) {
            return;
        }

        int rows = rowCount.getAsInt();
        int step = event.isShiftDown() ? -1 : 1;
        int row = Math.max(0, table.getFocusModel().getFocusedIndex());
        int column = columns.indexOf(table.getFocusedColumn());
        // A focused row or non-editable column is treated as being right before the first editable column.
        if (column == -1 && step == -1) {
            column = 0;
        }

        // Cells which refuse to edit are skipped, but at most one row.
        for (int i = 0; i < columns.size(); i++) {
            column += step;
            if (column == -1 || column == columns.size()) {
                column = Math.floorMod(column, columns.size());
                row = Math.floorMod(row + step, rows);
            }

            table.getSelectionModel().clearAndSelect(row, columns.get(column));
            table.scrollIntoView(row);
            table.edit(row, columns.get(column));

            if (table.isEditing()) {
                break;
            }
        }

        table.scrollToColumn(columns.get(column));
        event.consume();
    }
}
