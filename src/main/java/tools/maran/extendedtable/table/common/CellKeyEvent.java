package tools.maran.extendedtable.table.common;

import javafx.scene.control.TableColumnBase;
import javafx.scene.input.KeyEvent;

/// Key event for the cell at the given row and column, which the cell consumes when it handles it. A cell with a text
/// input edits it with the text. Without a text, it is SPACE, which toggles a CheckBox and is consumed by a text input,
/// so the typed space edits it.
///
/// @param <S>
///         the item type
/// @param row
///         the row index
/// @param column
///         the column
/// @param event
///         the key event
/// @param text
///         the text, which replaces the text of the text input, or null for SPACE
/// @author Marius Hanl
public record CellKeyEvent<S>(int row, TableColumnBase<S, ?> column, KeyEvent event, String text) { }
