package tools.maran.extendedtable.table.common;

import java.util.function.DoubleSupplier;

import javafx.css.PseudoClass;

/// Keys of the table properties and pseudo classes, which the extended table skins handle.
///
/// @author Marius Hanl
public interface ExtendedTableSkin {
    /// Key for refreshing the table. That is every row with its cells.
    String REFRESH = "refresh";
    /// Key for autosizing columns. That is every column is sized to match the header width and/or the first 15 cells.
    String AUTOSIZE_COLUMNS = "autosizeColumns";
    /// Key for refreshing a column. That is every cell that belongs to the column.
    String REFRESH_COLUMN = "refreshColumn";
    /// Key for adding, removing or redrawing the tree lines of every row, as they are shown or the tree changed.
    String REFRESH_TREE_LINES = "refreshTreeLines";
    /// Key for scrolling as little as possible, so that the cell at the [CellPosition] value is fully visible and exists.
    String SCROLL_INTO_VIEW = "scrollIntoView";
    /// Key for passing the [CellKeyEvent] value to its cell, which consumes the event when it handles it.
    String CELL_KEY = "cellKey";
    /// Key for the [DoubleSupplier], which returns the current horizontal scroll bar value. Set by the skin.
    String HBAR_VALUE = "hbarValue";
    /// Key for the [DoubleSupplier] of a tree table row, which returns the indent per level. Set by the row skin.
    String INDENT = "indent";

    /// Pseudo class of the table while its header is shown.
    PseudoClass PSEUDO_CLASS_SHOW_HEADER = PseudoClass.getPseudoClass("show-header");
}
