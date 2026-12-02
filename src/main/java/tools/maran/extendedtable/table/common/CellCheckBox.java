package tools.maran.extendedtable.table.common;

import javafx.scene.control.CheckBox;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

/// [CheckBox] of a cell, which is not focus traversable. ENTER toggles like SPACE.
///
/// @author Marius Hanl
public class CellCheckBox extends CheckBox {

    /// Creates a new [CellCheckBox] instance.
    public CellCheckBox() {
        getStyleClass().add("cell-check-box");
        setFocusTraversable(false);
        // SPACE fires the focused CheckBox already.
        addEventHandler(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ENTER) {
                fire();
                event.consume();
            }
        });
    }
}
