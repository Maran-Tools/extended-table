package tools.maran.extendedtable.table.common;

import java.util.Objects;

import javafx.scene.control.Cell;
import javafx.scene.control.CheckBox;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

/// [CheckBox] of a cell, which commits every toggle to the cell. A toggle while editing keeps the edit, so TAB moves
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
        boolean isSelected = isSelected();
        // Also skips updateItem() selecting the cell item.
        if (Objects.equals(cell.getItem(), isSelected)) {
            return;
        }

        boolean wasEditing = cell.isEditing();

        // startEdit() will call updateItem(), which will update this CheckBox again,
        // so we save the previous selected flag.
        cell.startEdit();
        cell.commitEdit(isSelected);

        if (wasEditing) {
            cell.startEdit();
        }
    }
}
