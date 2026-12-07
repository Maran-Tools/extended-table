package tools.maran.extendedtable.treetableview.cell;

import javafx.scene.control.TextInputControl;
import javafx.util.Callback;

import tools.maran.extendedtable.table.common.KeyHandlingCell;

/// [ExtendedTreeTableCell] which shows a [TextInputControl] on edit.
/// Cancelling the edit, e.g. when the focus is lost, commits the typed text.
/// Only ESC, or the edited item moved, discards it.
///
/// @param <S>
///         the source type
/// @param <T>
///         the target type
public abstract class GenericTextInputTreeTableCell<S, T> extends ExtendedTreeTableCell<S, T>
        implements KeyHandlingCell {

    private TextInputControl textInputControl;

    private Callback<String, T> writeFunction;

    private boolean isCancelEdit;

    /// Creates a new [GenericTextInputTreeTableCell] instance.
    protected GenericTextInputTreeTableCell() {
        getStyleClass().add("text-input-cell");
    }

    @Override
    public void cancelEdit() {
        if (!isEditing()) {
            return;
        }

        // Instead of cancelling, we commit the text instead.
        if (!isCancelEdit) {
            commitText(textInputControl.getText());
            return;
        }

        isCancelEdit = false;

        // Reset graphic before cancelling, so if updateItem(..) is called, the state is already reset.
        resetGraphic();

        super.cancelEdit();
    }

    @Override
    public void commitEdit(T newValue) {
        if (!isEditing()) {
            return;
        }

        // Reset graphic before committing, so if updateItem(..) is called, the state is already reset.
        resetGraphic();

        super.commitEdit(newValue);
    }

    /// Edits with the given text, which replaces the text of the [TextInputControl]. SPACE is consumed only, when this
    /// cell can be edited, as the typed space edits this cell then.
    @Override
    public boolean handleKey(String text) {
        // Otherwise SPACE starts the edit, and the typed space then reaches the text input only once it has a skin.
        if (text == null) {
            return isEffectivelyEditable();
        }

        startEdit();
        if (isEditing()) {
            textInputControl.setText(text);
            textInputControl.end();
        }
        return isEditing();
    }

    /// Sets the write function which transforms the committed text back into the cell value.
    ///
    /// @param writeFunction
    ///         the write function
    public final void setWriteFunction(Callback<String, T> writeFunction) {
        this.writeFunction = writeFunction;
    }

    @Override
    public void startEdit() {
        if (isEditing()) {
            return;
        }

        super.startEdit();

        if (!isEditing()) {
            return;
        }

        if (textInputControl == null) {
            textInputControl = createTextInput();
        }

        textInputControl.setText(getText());
        textInputControl.selectAll();

        setText(null);
        setGraphic(textInputControl);

        textInputControl.requestFocus();
    }

    /// Cancels the current edit and discards the text of the [TextInputControl].
    protected void cancelText() {
        isCancelEdit = true;

        cancelEdit();
    }

    /// Commits the given text by converting it with the write function and committing the result.
    /// Cancels the edit when no write function is set.
    ///
    /// @param text
    ///         the text to commit
    protected void commitText(String text) {
        if (writeFunction == null) {
            cancelText();
            return;
        }

        commitEdit(writeValue(text));
    }

    /// Creates the [TextInputControl] which is shown when this cell is edited.
    ///
    /// @return the newly created [TextInputControl]
    protected abstract TextInputControl createTextInput();

    @Override
    protected void updateItem(T item, boolean empty) {
        super.updateItem(item, empty);

        if (empty) {
            setText(null);
        } else if (!isEditing()) {
            setText(readValue(item));
        }
    }

    /// Calls the write function of the cell to set the value.
    ///
    /// @param text
    ///         the content of the cell
    /// @return the cell value
    protected T writeValue(String text) {
        return writeFunction.call(text);
    }

    private void resetGraphic() {
        if (getGraphic() == textInputControl) {
            setGraphic(null);
        }
    }

}
