package tools.maran.extendedtable.table.common;

import javafx.scene.control.TableColumnBase;

/// Position of a cell, where a row of -1 or a column of null means any row or column.
///
/// @param <S>
///         the item type
/// @param row
///         the row index, or -1 for any row
/// @param column
///         the column, or null for any column
/// @author Marius Hanl
public record CellPosition<S>(int row, TableColumnBase<S, ?> column) {
}
