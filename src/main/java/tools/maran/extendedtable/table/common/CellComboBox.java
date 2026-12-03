package tools.maran.extendedtable.table.common;

import javafx.collections.ObservableList;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListCell;
import javafx.scene.control.Skin;
import javafx.scene.control.skin.ComboBoxListViewSkin;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Region;

/// [ComboBox] of a cell, which tells the cell when ESCAPE is pressed in its popup, so the cell can cancel the edit
/// instead of committing the selected item.
///
/// @param <T>
///         the item type
/// @author Marius Hanl
public class CellComboBox<T> extends ComboBox<T> {

    private Runnable onEscape;

    /// Creates a new [CellComboBox] instance.
    ///
    /// @param items
    ///         the items to show in the popup
    public CellComboBox(ObservableList<T> items) {
        super(items);
        getStyleClass().setAll("cell-combo-box");
        setFocusTraversable(false);
        getProperties().put("comboBoxRowsToMeasureWidth", 30);

        ListCell<T> buttonCell = new ListCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : getConverter().toString(item));
            }
        };
        buttonCell.getStyleClass().setAll("cell-combo-box-text");
        setButtonCell(buttonCell);
    }

    /// Sets the action, which runs when ESCAPE is pressed in the popup, before the popup hides.
    ///
    /// @param onEscape
    ///         the action
    public void setOnEscape(Runnable onEscape) {
        this.onEscape = onEscape;
    }

    @Override
    protected Skin<?> createDefaultSkin() {
        return new CellComboBoxSkin<>(this);
    }

    /// [ComboBoxListViewSkin] for the [CellComboBox], which tells it when ESCAPE hides the popup.
    /// The popup starts at the cell and is at least as wide.
    private static final class CellComboBoxSkin<T> extends ComboBoxListViewSkin<T> {

        CellComboBoxSkin(CellComboBox<T> comboBox) {
            super(comboBox);

            getPopupContent().addEventFilter(KeyEvent.KEY_PRESSED, event -> {
                if (event.getCode() == KeyCode.ESCAPE && comboBox.onEscape != null) {
                    comboBox.onEscape.run();
                }
            });
        }

        @Override
        public void show() {
            Region cell = (Region) getSkinnable().getParent();
            Region popupContent = (Region) getPopupContent();
            popupContent.setMinWidth(cell.getWidth());
            // JavaFX positions the popup at the ComboBox.
            popupContent.setTranslateX(-getSkinnable().getLayoutX());

            super.show();
        }
    }
}
