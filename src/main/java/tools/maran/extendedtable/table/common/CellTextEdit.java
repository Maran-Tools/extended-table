package tools.maran.extendedtable.table.common;

import javafx.scene.control.TableColumnBase;

/// Edit of the cell at the given row and column, which replaces the text of its editor with the given text.
///
/// @param <S>
///         the item type
/// @param row
///         the row index
/// @param column
///         the column
/// @param text
///         the text, which replaces the text of the editor
/// @author Marius Hanl
public record CellTextEdit<S>(int row, TableColumnBase<S, ?> column, String text) {
}
