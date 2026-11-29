package tools.maran.extendedtable.treetableview.cell;

import javafx.beans.binding.Bindings;
import javafx.scene.control.CheckBox;

import tools.maran.extendedtable.table.common.CellCheckBox;
import tools.maran.extendedtable.table.common.KeyHandlingCell;

/// [ExtendedTreeTableCell] which shows a [CheckBox].
///
/// @param <S>
///         the source type
public class CheckBoxTreeTableCell<S> extends ExtendedTreeTableCell<S, Boolean> implements KeyHandlingCell {

    private CellCheckBox checkBox;

    /// Creates a new [CheckBoxTreeTableCell] instance.
    public CheckBoxTreeTableCell() {
        getStyleClass().add("check-box-tree-table-cell");
    }

    @Override
    public void startEdit() {
        super.startEdit();

        if (isEditing()) {
            checkBox.requestFocus();
        }
    }

    /// Toggles the [CheckBox] and commits it on SPACE, when it can be edited.
    @Override
    public boolean handleKey(String text) {
        return text == null && checkBox != null && checkBox.toggle();
    }

    /// Creates the [CellCheckBox] which is shown in this cell.
    ///
    /// @return the newly created [CellCheckBox]
    protected CellCheckBox createCheckBox() {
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
                checkBox.disableProperty().bind(Bindings.not(
                        getTreeTableView().editableProperty().and(getTableColumn().editableProperty())
                                .and(getTableRow().editableProperty()).and(editableProperty())));
            }

            checkBox.updateSelected(item);
            setGraphic(checkBox);
        }
    }
}
