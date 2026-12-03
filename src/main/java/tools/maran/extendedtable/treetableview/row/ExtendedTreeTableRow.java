package tools.maran.extendedtable.treetableview.row;

import javafx.scene.control.Skin;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeTableRow;

/// Implementation of the [TreeTableRow] which uses the [ExtendedTreeTableRowSkin] to support fixed cells.
/// This row also has the opportunity to [#refresh()] the cell content
/// without further propagation to e.g. the VirtualFlow.
///
/// @param <S>
///         the item type
/// @author Marius Hanl
public class ExtendedTreeTableRow<S> extends TreeTableRow<S> {

    /// Creates a new [ExtendedTreeTableRow] instance.
    public ExtendedTreeTableRow() {
    }

    /// Refreshes this row by calling [#updateItem(Object, boolean)] with the newest value.
    /// Note that unused rows (index = -1) or empty rows (index >= count) are not updated.
    public void refresh() {
        int index = getIndex();
        if (index < 0 || index >= getTreeTableView().getExpandedItemCount()) {
            return;
        }

        TreeItem<S> newTreeItem = getTreeTableView().getTreeItem(index);
        if (getTreeItem() != newTreeItem) {
            updateTreeItem(newTreeItem);
        }

        updateItem(newTreeItem.getValue(), false);
    }

    @Override
    protected Skin<?> createDefaultSkin() {
        return new ExtendedTreeTableRowSkin<>(this);
    }

    @Override
    protected boolean isItemChanged(S oldItem, S newItem) {
        return oldItem != newItem;
    }

    /// JavaFX and the skin both position nodes of the row, and every changed position requests another layout, although
    /// the result is always the same. Without this, every pulse would lay out the row again.
    @Override
    protected void layoutChildren() {
        super.layoutChildren();
        setNeedsLayout(false);
    }

}
