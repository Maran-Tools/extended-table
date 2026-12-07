package tools.maran.extendedtable.tableview.cell;

import javafx.collections.ObservableList;
import javafx.scene.control.ComboBox;
import javafx.util.StringConverter;

import tools.maran.extendedtable.table.common.CellComboBox;

/// [ExtendedTableCell] which shows a [ComboBox] on edit.
///
/// @param <S>
///         the source type
/// @param <T>
///         the target type
public class ComboBoxTableCell<S, T> extends ExtendedTableCell<S, T> {

    private final ObservableList<T> items;

    private ComboBox<T> comboBox;

    private boolean isCancelEdit;

    /// Creates a new [ComboBoxTableCell] instance.
    ///
    /// @param items
    ///         all items which should be displayed in the [ComboBox]
    public ComboBoxTableCell(ObservableList<T> items) {
        this.items = items;
        getStyleClass().addAll("combo-box-table-cell", "combo-box-cell");
    }

    @Override
    public void cancelEdit() {
        if (!isEditing()) {
            return;
        }

        // Commits the selected item instead of canceling.
        if (!isCancelEdit) {
            commitEdit(comboBox.getSelectionModel().getSelectedItem());
            return;
        }

        isCancelEdit = false;
        super.cancelEdit();
    }

    @Override
    public void commitEdit(T newValue) {
        super.commitEdit(newValue);
        comboBox.hide();
    }

    @Override
    protected void layoutChildren() {
        super.layoutChildren();

        // Over the whole cell, so the arrow is at its right and the popup starts at it.
        if (getGraphic() != null) {
            getGraphic().resizeRelocate(0, 0, getWidth(), getHeight());
        }
    }

    @Override
    public void startEdit() {
        // Showing the popup starts the edit as well.
        if (isEditing()) {
            return;
        }

        super.startEdit();

        if (isEditing()) {
            comboBox.requestFocus();
            comboBox.show();
        }
    }

    /// Cancels the current edit and discards the selected item.
    protected void cancelComboBox() {
        isCancelEdit = true;

        cancelEdit();
    }

    /// Creates the [ComboBox] which is shown when this cell is edited. The default is a [CellComboBox], so ESCAPE
    /// cancels the edit, while hiding the popup otherwise commits the selected item.
    ///
    /// @return the newly created [ComboBox]
    protected ComboBox<T> createComboBox() {
        CellComboBox<T> cbx = new CellComboBox<>(items);
        cbx.setOnEscape(this::cancelComboBox);
        cbx.setConverter(new StringConverter<>() {

            @Override
            public T fromString(String string) {
                return null;
            }

            @Override
            public String toString(T object) {
                return readValue(object);
            }
        });

        cbx.valueProperty().addListener(_ -> setText(readValue(cbx.getValue())));
        cbx.setOnShowing(_ -> startEdit());
        cbx.setOnHidden(_ -> cancelEdit());

        passClicksToCell(cbx);

        return cbx;
    }

    @Override
    protected void updateItem(T item, boolean empty) {
        super.updateItem(item, empty);

        if (empty) {
            setText(null);
            setGraphic(null);
        } else {
            if (comboBox == null) {
                comboBox = createComboBox();
                comboBox.disableProperty().bind(effectivelyEditableProperty().not());
            }
            // While editing, the selection is the value picked by the user, which a reuse of this cell must not replace.
            if (!isEditing()) {
                comboBox.getSelectionModel().select(item);
            }
            setText(readValue(comboBox.getValue()));

            setGraphic(comboBox);
        }
    }

}
