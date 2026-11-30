package tools.maran.extendedtable.treetableview.cell;

import javafx.scene.control.CheckBox;

import tools.maran.extendedtable.table.common.CellCheckBox;
import tools.maran.extendedtable.table.common.KeyHandlingCell;

/// [ExtendedTreeTableCell] which shows a [CheckBox].
///
/// @param <S>
///         the source type
public class CheckBoxTreeTableCell<S> extends ExtendedTreeTableCell<S, Boolean> implements KeyHandlingCell {

    private CheckBox checkBox;

    /// Creates a new [CheckBoxTreeTableCell] instance.
    public CheckBoxTreeTableCell() {
        getStyleClass().add("check-box-tree-table-cell");
    }

    /// Toggles the [CheckBox] on SPACE, when it can be edited.
    @Override
    public boolean handleKey(String text) {
        if (text != null || checkBox == null || checkBox.isDisabled()) {
            return false;
        }

        checkBox.fire();
        return true;
    }

    @Override
    public void startEdit() {
        super.startEdit();

        if (isEditing()) {
            checkBox.requestFocus();
        }
    }

    /// Creates the [CheckBox] which is shown in this cell. The default is a [CellCheckBox], which commits every toggle.
    ///
    /// @return the newly created [CheckBox]
    protected CheckBox createCheckBox() {
        CellCheckBox checkBoxNode = new CellCheckBox(this);
        passClicksToCell(checkBoxNode);
        return checkBoxNode;
    }

    @Override
    protected void updateItem(Boolean item, boolean empty) {
        super.updateItem(item, empty);

        if (empty || item == null) {
            setGraphic(null);
            setEditable(false);
        } else {
            setEditable(true);

            if (checkBox == null) {
                checkBox = createCheckBox();
                checkBox.disableProperty().bind(effectivelyEditableProperty().not());
            }

            checkBox.setSelected(item);
            setGraphic(checkBox);
        }
    }
}
