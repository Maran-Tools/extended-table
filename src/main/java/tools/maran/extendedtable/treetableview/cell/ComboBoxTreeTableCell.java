package tools.maran.extendedtable.treetableview.cell;

import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContentDisplay;
import javafx.util.Callback;
import javafx.util.StringConverter;

import tools.maran.extendedtable.table.common.CellComboBox;

/// [ExtendedTreeTableCell] which shows a [ComboBox] on edit.
///
/// @param <S>
///         the source type
/// @param <T>
///         the target type
public class ComboBoxTreeTableCell<S, T> extends ExtendedTreeTableCell<S, T> {

    private final ObservableList<T> items;

    private Callback<T, String> readFunction;

    private ComboBox<T> comboBox;

    private boolean isCancelEdit;

    /// Creates a new [ComboBoxTreeTableCell] instance.
    ///
    /// @param items
    ///         all items which should be displayed in the [ComboBox]
    public ComboBoxTreeTableCell(ObservableList<T> items) {
        this.items = items;
        setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        setAlignment(Pos.CENTER);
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

    /// Sets the read function which transforms the cell value into the text shown in the [ComboBox].
    ///
    /// @param readFunction
    ///         the read function
    public final void setReadFunction(Callback<T, String> readFunction) {
        this.readFunction = readFunction;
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

        cbx.setOnShowing(_ -> startEdit());

        // Commits, unless ESCAPE canceled the edit already.
        cbx.setOnHidden(_ -> cancelEdit());

        passClicksToCell(cbx);

        return cbx;
    }

    /// Calls the read function of the cell to get the value.
    ///
    /// @param item
    ///         the content of the cell
    /// @return the cell value
    protected String readValue(T item) {
        if (readFunction == null) {
            return null;
        }
        return readFunction.call(item);
    }

    @Override
    protected void updateItem(T item, boolean empty) {
        super.updateItem(item, empty);

        if (empty) {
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

            setGraphic(comboBox);
        }
    }

}
