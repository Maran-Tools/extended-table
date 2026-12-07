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
        getStyleClass().addAll("check-box-tree-table-cell", "check-box-cell");
    }

    /// Toggles the [CheckBox] on SPACE, when it can be edited.
    @Override
    public boolean handleKey(String text) {
        if (text != null || !isCheckBoxShown() || checkBox.isDisabled()) {
            return false;
        }

        checkBox.fire();
        return true;
    }

    @Override
    public void startEdit() {
        if (isEditing()) {
            return;
        }

        if (!isCheckBoxShown()) {
            return;
        }

        super.startEdit();

        if (isEditing()) {
            checkBox.requestFocus();
        }
    }

    /// Creates the [CheckBox] which is shown in this cell. The default is a [CellCheckBox], every toggle of it is
    /// committed. An own [CheckBox] needs to commit its toggles itself.
    ///
    /// @return the newly created [CheckBox]
    protected CheckBox createCheckBox() {
        CellCheckBox checkBoxNode = new CellCheckBox();
        checkBoxNode.setOnAction(_ -> commitToggle(checkBoxNode));
        checkBoxNode.focusedProperty().addListener(_ -> cancelWhenUnfocused(checkBoxNode));
        passClicksToCell(checkBoxNode);
        return checkBoxNode;
    }

    @Override
    protected void updateItem(Boolean item, boolean empty) {
        super.updateItem(item, empty);

        if (empty) {
            setGraphic(null);
            setText(null);
        } else {
            setText(readValue(item));

            if (item == null) {
                setGraphic(null);
                return;
            }

            if (checkBox == null) {
                checkBox = createCheckBox();
                checkBox.disableProperty().bind(effectivelyEditableProperty().not());
            }

            checkBox.setSelected(item);
            setGraphic(checkBox);
        }
    }

    private void cancelWhenUnfocused(CellCheckBox checkBoxNode) {
        if (!checkBoxNode.isFocused()) {
            cancelEdit();
        }
    }

    /// A key toggle while editing keeps the edit, so TAB moves it on, as the commit ends it.
    /// A click (armed) ends it, also when the click on a selected cell started the edit right before the toggle.
    private void commitToggle(CheckBox checkBoxNode) {
        // startEdit() calls updateItem(), which updates the CheckBox again.
        boolean isSelected = checkBoxNode.isSelected();
        boolean wasEditing = !checkBoxNode.isArmed() && isEditing();

        startEdit();
        commitEdit(isSelected);

        if (wasEditing) {
            startEdit();
        }
    }

    private boolean isCheckBoxShown() {
        return checkBox != null && getGraphic() == checkBox;
    }
}
