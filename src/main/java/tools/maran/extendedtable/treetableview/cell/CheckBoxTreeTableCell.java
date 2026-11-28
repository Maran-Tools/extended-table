package tools.maran.extendedtable.treetableview.cell;

import javafx.beans.binding.Bindings;
import javafx.scene.control.CheckBox;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

/// [ExtendedTreeTableCell] which shows a [CheckBox].
///
/// @param <S>
///         the source type
public class CheckBoxTreeTableCell<S> extends ExtendedTreeTableCell<S, Boolean> {

    private CheckBox checkBox;

    private boolean isInUpdate;

    /// Creates a new [CheckBoxTreeTableCell] instance.
    public CheckBoxTreeTableCell() {
        getStyleClass().add("check-box-tree-table-cell");
    }

    /// Creates the [CheckBox] which is shown in this cell.
    ///
    /// @return the newly created [CheckBox]
    protected CheckBox createCheckBox() {
        CheckBox checkBoxNode = new CheckBox();
        checkBoxNode.setFocusTraversable(false);
        passClicksToCell(checkBoxNode);
        checkBoxNode.selectedProperty().addListener(_ -> startAndCommitEdit(checkBoxNode));
        // SPACE fires the focused CheckBox already.
        checkBoxNode.addEventHandler(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ENTER) {
                checkBoxNode.fire();
                event.consume();
            }
        });

        return checkBoxNode;
    }

    /// Focuses the [CheckBox], so it can be toggled with ENTER or SPACE.
    @Override
    public void startEdit() {
        super.startEdit();

        if (isEditing()) {
            checkBox.requestFocus();
        }
    }

    /// Toggles the [CheckBox] and commits it, when it can be edited.
    ///
    /// @return true, when the CheckBox was toggled, false otherwise
    public boolean toggle() {
        if (checkBox == null || checkBox.isDisabled()) {
            return false;
        }

        checkBox.fire();
        return true;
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
                checkBox.disableProperty().bind(Bindings.not(
                        getTreeTableView().editableProperty().and(getTableColumn().editableProperty())
                                .and(getTableRow().editableProperty()).and(editableProperty())));
            }

            isInUpdate = true;
            checkBox.setSelected(item);
            isInUpdate = false;

            setGraphic(checkBox);
        }
    }

    private void startAndCommitEdit(CheckBox checkBoxNode) {
        if (isInUpdate) {
            return;
        }

        boolean isSelected = checkBoxNode.isSelected();

        // startEdit() will call updateItem(), which will update the checkbox again,
        // so we save the previous selected flag.
        startEdit();
        commitEdit(isSelected);
    }
}
