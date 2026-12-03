package tools.maran.extendedtable.treetableview.cell;

import javafx.beans.binding.BooleanBinding;
import javafx.beans.binding.BooleanExpression;
import javafx.beans.value.ObservableValue;
import javafx.css.PseudoClass;
import javafx.css.StyleOrigin;
import javafx.css.StyleableProperty;
import javafx.event.Event;
import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Skin;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeTableCell;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.util.Callback;

import tools.maran.extendedtable.treetableview.ExtendedTreeTableView;
import tools.maran.extendedtable.treetableview.line.TreeLineDrawer;
import tools.maran.extendedtable.treetableview.line.TreeLineOwner;

/// [TreeTableCell] with extended functionality.
/// This cell improves and streamlines the default JavaFX editing workflow,
/// as well as having the opportunity to [#refresh()] the cell content
/// without further propagation to e.g. the VirtualFlow.
///
/// @param <S>
///         the source type
/// @param <T>
///         the target type
public class ExtendedTreeTableCell<S, T> extends TreeTableCell<S, T> implements TreeLineOwner {

    private static final PseudoClass INVALID_PSEUDOCLASS = PseudoClass.getPseudoClass("invalid");

    private BooleanBinding effectivelyEditable;

    private Callback<T, String> readFunction;

    private TreeItem<S> editedItem;
    private int editedRow = -1;

    /// Creates a new [ExtendedTreeTableCell] instance.
    public ExtendedTreeTableCell() {
        // To work around the JavaFX 'bug' that this might be changed during layout, we will set here first.
        ((StyleableProperty<Pos>) alignmentProperty()).applyStyle(StyleOrigin.USER_AGENT, Pos.CENTER_LEFT);

        // We don't want the cell to expand/collapse if the user double click this cell when editable.
        // Therefore, we may consume this event and send a normal edit event instead.
        addEventHandler(MouseEvent.MOUSE_PRESSED, this::onMousePressed);
    }

    @Override
    public final void addTreeLines(TreeLineDrawer treeLineDrawer) {
        // The skin replaces the children when the text or graphic changes.
        if (!getChildren().contains(treeLineDrawer)) {
            getChildren().add(treeLineDrawer);
        }
    }

    @Override
    public void cancelEdit() {
        if (!isEditing()) {
            return;
        }

        Node focusOwner = getFocusOwner();

        super.cancelEdit();

        // A commitEdit(..) refreshes its cell (updateItem(..)), but a cancel does not, we therefore call it manually.
        updateItem(getItem(), isEmpty());

        requestFocusBackToTable(focusOwner);

        editEnded();
    }

    @Override
    public void commitEdit(T newValue) {
        if (!isEditing()) {
            return;
        }

        Node focusOwner = getFocusOwner();

        if (isEditedItemInPlace()) {
            // Will also call updateItem(..)
            super.commitEdit(newValue);
        } else {
            // Like JavaFX, as the commit would write into the item which is now at the edited row.
            super.cancelEdit();
            updateItem(getItem(), isEmpty());
        }

        requestFocusBackToTable(focusOwner);

        editEnded();
    }

    /// Whether this cell, its row, column and table are editable.
    ///
    /// @return the effectively editable property
    public final BooleanExpression effectivelyEditableProperty() {
        if (effectivelyEditable == null) {
            effectivelyEditable = editableProperty().and(getTableColumn().editableProperty())
                    .and(getTableRow().editableProperty()).and(getTreeTableView().editableProperty());
        }
        return effectivelyEditable;
    }

    /// Returns whether this cell, its row, column and table are editable.
    ///
    /// @return true, when everything is editable, false otherwise
    public final boolean isEffectivelyEditable() {
        return effectivelyEditableProperty().get();
    }

    /// Refreshes this cell by calling [#updateItem(Object, boolean)] with the newest value.
    /// Note that unused rows (index = -1) or empty rows (index >= count) are not updated.
    public void refresh() {
        int index = getIndex();
        if (index < 0 || index >= getTreeTableView().getExpandedItemCount()) {
            return;
        }

        ObservableValue<T> currentObservableValue = getTableColumn().getCellObservableValue(index);
        final T newValue = currentObservableValue == null ? null : currentObservableValue.getValue();

        updateItem(newValue, false);
    }

    @Override
    public final void removeTreeLines(TreeLineDrawer treeLineDrawer) {
        getChildren().remove(treeLineDrawer);
    }

    /// Sets the read function which transforms the cell value into the text shown by the cell.
    ///
    /// @param readFunction
    ///         the read function, the value can be null
    public final void setReadFunction(Callback<T, String> readFunction) {
        this.readFunction = readFunction;
    }

    @Override
    public void startEdit() {
        if (isEditing()) {
            return;
        }

        // Shift focus to the table now, so other cells can cancel or commit their value.
        // Subclasses can request focus on their node, which will then override the table focus.
        getTreeTableView().requestFocus();

        super.startEdit();

        if (!isEditing()) {
            return;
        }

        // The item of the row is only updated on layout.
        editedRow = getIndex();
        editedItem = getTreeTableView().getTreeItem(editedRow);

        if (getTreeTableView() instanceof ExtendedTreeTableView<S> tableView) {
            tableView.setEditing(true);
        }
    }

    /// Updates the valid state of this cell. A cell that can not be edited is never marked as invalid.
    /// Will call [#updateInvalidPseudoclass(boolean)] with the valid result.
    public final void updateValidState() {
        boolean isValid = true;
        if (getTreeTableView() instanceof ExtendedTreeTableView<S> treeTableView) {
            if (treeTableView.isValidationEnabled() && !isEmpty() && isEffectivelyEditable()) {
                isValid = treeTableView.isValid(getTableRow().getTreeItem(), getTableColumn());
            }
        }

        updateInvalidPseudoclass(isValid);
    }

    /// Calls the read function of the cell to get the text.
    ///
    /// @param item
    ///         the content of the cell
    /// @return the text, or null when no read function is set
    protected String readValue(T item) {
        if (readFunction == null) {
            return null;
        }
        return readFunction.call(item);
    }

    @Override
    protected Skin<?> createDefaultSkin() {
        return new ExtendedTreeTableCellSkin<>(this);
    }

    @Override
    protected boolean isItemChanged(T oldItem, T newItem) {
        // JavaFX does not mark a cell as changed when the item was empty but is not anymore (table row != null)
        if (isEmpty() && getTableRow().getItem() != null) {
            return true;
        }

        return oldItem != newItem;
    }

    /// Returns whether this cell is considered valid currently.
    /// An invalid cell has the `:invalid` pseudo class.
    ///
    /// @return the valid flag
    protected final boolean isValid() {
        return !getPseudoClassStates().contains(INVALID_PSEUDOCLASS);
    }

    /// Passes mouse presses and releases on the given control, which consumes them, to this cell, so a click on the
    /// control selects and focuses like a click elsewhere on the cell.
    ///
    /// @param control
    ///         the control shown in this cell
    protected final void passClicksToCell(Node control) {
        control.addEventFilter(MouseEvent.MOUSE_PRESSED, this::passToCell);
        control.addEventFilter(MouseEvent.MOUSE_RELEASED, this::passToCell);
    }

    /// Updates the [#INVALID_PSEUDOCLASS] state with the provided valid flag.
    ///
    /// @param isValid
    ///         the valid flag
    protected void updateInvalidPseudoclass(boolean isValid) {
        pseudoClassStateChanged(INVALID_PSEUDOCLASS, !isValid);
    }

    @Override
    protected void updateItem(T item, boolean empty) {
        super.updateItem(item, empty);

        updateValidState();
    }

    private void editEnded() {
        // A commit handler may have started the next edit already.
        if (isEditing()) {
            return;
        }

        editedRow = -1;
        editedItem = null;
        if (getTreeTableView() instanceof ExtendedTreeTableView<S> tableView) {
            tableView.setEditing(false);
        }
    }

    private Node getFocusOwner() {
        return getScene() != null ? getScene().getFocusOwner() : null;
    }

    private boolean isDisclosureNode(MouseEvent event) {
        Node disclosureNode = getTableRow().getDisclosureNode();
        if (disclosureNode == null || !disclosureNode.isVisible()) {
            return false;
        }

        Bounds disclosureBounds = disclosureNode.getBoundsInParent();
        Bounds cellBounds = getBoundsInParent();
        return cellBounds.intersects(disclosureBounds)
                && cellBounds.getMinX() + event.getX() < disclosureBounds.getMaxX();
    }

    private boolean isEditedItemInPlace() {
        if (editedRow == -1) {
            return true;
        }

        return getTreeTableView().getTreeItem(editedRow) == editedItem;
    }

    private void onMousePressed(MouseEvent event) {
        if (!isEffectivelyEditable()) {
            return;
        }

        if (event.getButton() != MouseButton.PRIMARY || event.getClickCount() % 2 != 0) {
            return;
        }

        if (isDisclosureNode(event)) {
            return;
        }

        getTreeTableView().edit(getIndex(), getTableColumn());
        if (isEditing()) {
            event.consume();
        }
    }

    private void passToCell(MouseEvent event) {
        Event.fireEvent(this, event.copyFor(this, this));
    }

    private void requestFocusBackToTable(Node focusOwner) {
        // Request focus back to the table when the current focus owner has no parent anymore,
        // which happens if subclasses remove their graphic, or when it is the graphic that stays (e.g. a CheckBox).
        // Otherwise, we may steal focus from another node the user just clicked.
        if (focusOwner == null || focusOwner.getScene() == null || focusOwner == getGraphic()) {
            getTreeTableView().requestFocus();
        }
    }
}
