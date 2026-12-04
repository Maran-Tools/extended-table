package tools.maran.extendedtable.treetableview.cell;

import java.util.function.DoubleSupplier;

import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeTableCell;
import javafx.scene.control.TreeTableColumn;
import javafx.scene.control.TreeTableRow;
import javafx.scene.control.TreeTableView;
import javafx.scene.control.skin.TreeTableCellSkin;

import tools.maran.extendedtable.table.common.ExtendedTableSkin;

/// [TreeTableCellSkin] for the [ExtendedTreeTableCell].
///
/// @param <S>
///         the source type
/// @param <T>
///         the target type
public class ExtendedTreeTableCellSkin<S, T> extends TreeTableCellSkin<S, T> {

    private static final PseudoClass PSEUDO_CLASS_EDITABLE = PseudoClass.getPseudoClass("editable");
    private static final PseudoClass PSEUDO_CLASS_EDITING = PseudoClass.getPseudoClass("editing");

    private ExtendedTreeTableCell<S, T> treeTableCell;

    /// Creates a new [ExtendedTreeTableCellSkin] instance.
    ///
    /// @param treeTableCell
    ///         the [ExtendedTreeTableCell] where this skin belongs to
    public ExtendedTreeTableCellSkin(ExtendedTreeTableCell<S, T> treeTableCell) {
        super(treeTableCell);
        this.treeTableCell = treeTableCell;

        registerInvalidationListener(treeTableCell.effectivelyEditableProperty(), _ -> updateEditablePseudoClass());
        registerInvalidationListener(treeTableCell.editingProperty(), _ -> updateEditingPseudoClass());

        updateEditablePseudoClass();
        updateEditingPseudoClass();
    }

    @Override
    public void dispose() {
        super.dispose();

        treeTableCell = null;
    }

    @Override
    protected void layoutChildren(double x, double y, double w, double h) {
        // Overwritten as JavaFX is calculating in some weird magic offset.
        double indentation = calculateIndent();
        double newX = x + indentation;
        double newW = w - indentation;

        layoutLabelInArea(newX, y, newW, h);
    }

    /// Copied from JavaFX, minimally adjusted to save the indentation in the column.
    ///
    /// @return the indentation
    private double calculateIndent() {
        double indentation = 0;

        TreeTableCell<S, T> cell = getSkinnable();

        TreeTableColumn<S, T> tableColumn = cell.getTableColumn();
        if (tableColumn == null) {
            return indentation;
        }

        TreeTableView<S> treeTable = cell.getTreeTableView();
        if (treeTable == null) {
            return indentation;
        }

        if (!isTreeColumn(treeTable, tableColumn)) {
            return indentation;
        }

        TreeTableRow<S> treeTableRow = cell.getTableRow();
        if (treeTableRow == null) {
            return indentation;
        }

        TreeItem<S> treeItem = treeTableRow.getTreeItem();
        if (treeItem == null) {
            return indentation;
        }

        int nodeLevel = treeTable.getTreeItemLevel(treeItem);
        if (!treeTable.isShowRoot()) {
            nodeLevel--;
        }

        double indentPerLevel = getIndent(treeTableRow);
        indentation += nodeLevel * indentPerLevel;

        double tableColIndent = getTableColumnIndent(tableColumn);
        indentation += tableColIndent;

        // adding in the width of the graphic on the tree item
        Node graphic = treeItem.getGraphic();
        indentation += graphic == null ? 0 : graphic.prefWidth(getSkinnable().getHeight());

        return indentation;
    }

    private double getIndent(TreeTableRow<S> treeTableRow) {
        return treeTableRow.getProperties().get(ExtendedTableSkin.INDENT) instanceof DoubleSupplier indent
                ? indent.getAsDouble() : 10;
    }

    private double getTableColumnIndent(TreeTableColumn<S, T> tableColumn) {
        // add in the width of the disclosure node, if one exists
        TreeTableRow<S> tableRow = getSkinnable().getTableRow();
        Node disclosureNode = tableRow.getDisclosureNode();

        double tableColIndent = 0;

        Object identObj = tableColumn.getProperties().get(ExtendedTableSkin.INDENTATION);
        if (identObj != null) {
            tableColIndent = (double) identObj;
        }

        double newTableColIndent = disclosureNode == null ? 0 : disclosureNode.prefWidth(getSkinnable().getHeight());
        if (newTableColIndent > tableColIndent) {
            tableColIndent = newTableColIndent;

            // Only the maximum width for this column so that other rows can grab it
            // (that may have not a disclosure node).
            tableColumn.getProperties().put(ExtendedTableSkin.INDENTATION, tableColIndent);
        }
        return tableColIndent;
    }

    /// Returns whether the column shows the disclosure node, which is the first visible one, when no tree column is set
    /// or it is hidden.
    private boolean isTreeColumn(TreeTableView<S> treeTable, TreeTableColumn<S, T> tableColumn) {
        TreeTableColumn<S, ?> treeColumn = treeTable.getTreeColumn();
        if (tableColumn == treeColumn) {
            return true;
        }

        return tableColumn == treeTable.getVisibleLeafColumn(0)
                && (treeColumn == null || treeTable.getVisibleLeafIndex(treeColumn) == -1);
    }

    private void updateEditablePseudoClass() {
        treeTableCell.pseudoClassStateChanged(PSEUDO_CLASS_EDITABLE, treeTableCell.isEffectivelyEditable());
        treeTableCell.updateValidState();
    }

    private void updateEditingPseudoClass() {
        treeTableCell.pseudoClassStateChanged(PSEUDO_CLASS_EDITING, treeTableCell.isEditing());
    }
}
