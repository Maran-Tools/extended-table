package tools.maran.extendedtable.treetableview.cell;

import java.util.Objects;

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

    /// Creates the [CheckBox] which is shown in this cell. The default is a [CellCheckBox], every toggle of it is
    /// committed. An own [CheckBox] needs to commit its toggles itself.
    ///
    /// @return the newly created [CheckBox]
    protected CheckBox createCheckBox() {
        CellCheckBox checkBoxNode = new CellCheckBox();
        checkBoxNode.selectedProperty().addListener(_ -> commitToggle(checkBoxNode));
        checkBoxNode.focusedProperty().addListener(_ -> cancelWhenUnfocused(checkBoxNode));
        passClicksToCell(checkBoxNode);
        return checkBoxNode;
    }

    private void cancelWhenUnfocused(CellCheckBox checkBoxNode) {
        if (!checkBoxNode.isFocused()) {
            cancelEdit();
        }
    }

    @Override
    protected void updateItem(Boolean item, boolean empty) {
        super.updateItem(item, empty);

        if (empty || item == null) {
            setText(null);
            setGraphic(null);
            setEditable(false);
        } else {
            setEditable(true);

            if (checkBox == null) {
                checkBox = createCheckBox();
                checkBox.disableProperty().bind(effectivelyEditableProperty().not());
            }

            checkBox.setSelected(item);
            setText(readValue(item));
            setGraphic(checkBox);
        }
    }

    /// A key toggle while editing keeps the edit, so TAB moves it on, as the commit ends it.
    /// A click (armed) ends it, also when the click on a selected cell started the edit right before the toggle.
    private void commitToggle(CheckBox checkBoxNode) {
        // startEdit() calls updateItem(), which updates the CheckBox again.
        boolean isSelected = checkBoxNode.isSelected();
        // Also skips updateItem() selecting the cell item.
        if (Objects.equals(getItem(), isSelected)) {
            return;
        }

        boolean wasEditing = !checkBoxNode.isArmed() && isEditing();

        startEdit();
        commitEdit(isSelected);

        if (wasEditing) {
            startEdit();
        }
    }
}
