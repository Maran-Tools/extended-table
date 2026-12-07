package tools.maran.extendedtable.tableview.cell;

import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

/// [GenericTextInputTableCell] which shows a [TextField] on edit.
///
/// @param <S>
///         the source type
/// @param <T>
///         the target type
public class GenericTextFieldTableCell<S, T> extends GenericTextInputTableCell<S, T> {

    /// Creates a new [GenericTextFieldTableCell] instance.
    public GenericTextFieldTableCell() {
        getStyleClass().addAll("text-field-table-cell", "text-field-cell");
    }

    @Override
    protected TextField createTextInput() {
        TextField textFieldNode = new TextField();
        textFieldNode.getStyleClass().addAll("cell-text-input", "cell-text-field");

        textFieldNode.setOnAction(event -> {
            commitText(textFieldNode.getText());
            event.consume();
        });

        textFieldNode.focusedProperty().addListener(_ -> {
            if (!textFieldNode.isFocused()) {
                commitText(textFieldNode.getText());
            }
        });

        textFieldNode.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                cancelText();
                event.consume();
            }
        });

        return textFieldNode;
    }

}
