package tools.maran.extendedtable.table.common;

import java.util.Objects;

import javafx.css.StyleableProperty;
import javafx.geometry.Pos;
import javafx.scene.control.Cell;
import javafx.scene.control.CheckBox;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

/// [CheckBox] of a cell, which commits every toggle to the cell. A key toggle while editing keeps the edit, so TAB moves
/// it on. ENTER toggles like SPACE.
///
/// @author Marius Hanl
public class CellCheckBox extends CheckBox {

    private final Cell<Boolean> cell;

    /// Creates a new [CellCheckBox] instance.
    ///
    /// @param cell
    ///         the cell to commit to
    public CellCheckBox(Cell<Boolean> cell) {
        this.cell = cell;

        // Removes the USER origin, as the CheckBox sets it in code, so our stylesheet can center the box.
        ((StyleableProperty<Pos>) alignmentProperty()).applyStyle(null, Pos.CENTER_LEFT);

        getStyleClass().add("cell-check-box");
        setFocusTraversable(false);
        selectedProperty().addListener(_ -> commitToCell());
        // SPACE fires the focused CheckBox already.
        addEventHandler(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ENTER) {
                fire();
                event.consume();
            }
        });
    }

    private void commitToCell() {
        // startEdit() calls updateItem(), which updates this CheckBox again.
        boolean isSelected = isSelected();
        // Also skips updateItem() selecting the cell item.
        if (Objects.equals(cell.getItem(), isSelected)) {
            return;
        }

        // A key toggle while editing keeps the edit, so TAB moves it on, as the commit ends it.
        // A click (armed) ends it, also when the click on a selected cell started the edit right before the toggle.
        boolean wasEditing = !isArmed() && cell.isEditing();

        cell.startEdit();
        cell.commitEdit(isSelected);

        if (wasEditing) {
            cell.startEdit();
        }
    }
}
