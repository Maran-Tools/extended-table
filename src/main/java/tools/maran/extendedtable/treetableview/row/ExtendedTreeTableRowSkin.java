package tools.maran.extendedtable.treetableview.row;

import java.util.List;
import java.util.function.DoubleSupplier;
import java.util.function.ToDoubleFunction;

import javafx.collections.MapChangeListener;
import javafx.collections.MapChangeListener.Change;
import javafx.collections.ObservableList;
import javafx.collections.ObservableMap;
import javafx.collections.WeakMapChangeListener;
import javafx.scene.Node;
import javafx.scene.control.TableColumnBase;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeTableCell;
import javafx.scene.control.TreeTableColumn;
import javafx.scene.control.TreeTableRow;
import javafx.scene.control.TreeTableView;
import javafx.scene.control.skin.TreeTableRowSkin;

import tools.maran.extendedtable.table.common.CellLayout;
import tools.maran.extendedtable.table.common.ExtendedTableSkin;
import tools.maran.extendedtable.table.common.FixedCells;
import tools.maran.extendedtable.treetableview.ExtendedTreeTableView;
import tools.maran.extendedtable.treetableview.cell.ExtendedTreeTableCell;
import tools.maran.extendedtable.treetableview.line.TreeLineDrawable;
import tools.maran.extendedtable.treetableview.line.TreeLineDrawer;
import tools.maran.extendedtable.treetableview.line.TreeLineOwner;

/// Extended [TreeTableRowSkin] for the [ExtendedTreeTableRow] to support fixed cells.
/// Also supports drawing tree lines via the [TreeLineDrawer].
///
/// @param <S>
///         the item type
/// @author Marius Hanl
public class ExtendedTreeTableRowSkin<S> extends TreeTableRowSkin<S> implements TreeLineDrawable {

    private static final String FIXED_TREE_TABLE_CELL = "fixed-tree-table-cell";

    private final MapChangeListener<Object, Object> propertiesMapListener = this::onPropertiesAdded;
    private final WeakMapChangeListener<Object, Object> weakPropertiesMapListener = new WeakMapChangeListener<>(
            propertiesMapListener);

    private final DoubleSupplier indentSupplier = this::getIndent;

    private FixedCells<TreeTableCell<S, ?>> fixedCells;
    private TreeLineDrawer treeLineDrawer;

    /// Creates a new [ExtendedTreeTableRowSkin] instance.
    ///
    /// @param extendedTableRow
    ///         the [ExtendedTreeTableRow]
    public ExtendedTreeTableRowSkin(ExtendedTreeTableRow<S> extendedTableRow) {
        super(extendedTableRow);

        extendedTableRow.getProperties().put(ExtendedTableSkin.INDENT, indentSupplier);

        TreeTableView<S> treeTableView = getSkinnable().getTreeTableView();
        if (treeTableView == null) {
            return;
        }

        ObservableMap<Object, Object> properties = treeTableView.getProperties();
        properties.addListener(weakPropertiesMapListener);

        if (treeTableView instanceof ExtendedTreeTableView<S> extendedTreeTableView) {
            // Request layout so the fixed cells will be removed/added.
            registerChangeListener(extendedTreeTableView.fixedColumnCountProperty(),
                    _ -> getSkinnable().requestLayout());
            // Request layout so the cell size is recalculated.
            registerChangeListener(extendedTreeTableView.cellSizeProviderProperty(),
                    _ -> getSkinnable().requestLayout());
        }
    }

    @Override
    public void dispose() {
        if (getSkinnable() == null) {
            return;
        }

        // Only the own one, as a new skin sets its own before this one is disposed.
        getSkinnable().getProperties().remove(ExtendedTableSkin.INDENT, indentSupplier);

        TreeTableView<S> treeTableView = getSkinnable().getTreeTableView();
        if (treeTableView != null) {
            treeTableView.getProperties().removeListener(weakPropertiesMapListener);
        }

        super.dispose();
    }

    @Override
    public Node getDisclosureNode() {
        return getSkinnable().getDisclosureNode();
    }

    @Override
    public TreeItem<?> getTreeItem() {
        return getSkinnable().getTreeItem();
    }

    @Override
    public int getTreeItemLevel(TreeItem<?> treeItem) {
        return getSkinnable().getTreeTableView().getTreeItemLevel(treeItem);
    }

    @Override
    public boolean isShowRoot() {
        return getSkinnable().getTreeTableView().isShowRoot();
    }

    @Override
    protected double computeMaxHeight(double width, double topInset, double rightInset, double bottomInset,
            double leftInset) {
        double cellSize = calculateCellSize();
        return snapSizeY(
                cellSize > 0 ? cellSize : super.computeMaxHeight(width, topInset, rightInset, bottomInset, leftInset));
    }

    @Override
    protected double computeMinHeight(double width, double topInset, double rightInset, double bottomInset,
            double leftInset) {
        double cellSize = calculateCellSize();
        return snapSizeY(
                cellSize > 0 ? cellSize : super.computeMinHeight(width, topInset, rightInset, bottomInset, leftInset));
    }

    @Override
    protected double computePrefHeight(double width, double topInset, double rightInset, double bottomInset,
            double leftInset) {
        double cellSize = calculateCellSize();
        return snapSizeY(
                cellSize > 0 ? cellSize : super.computePrefHeight(width, topInset, rightInset, bottomInset, leftInset));
    }

    // Raw type, as declared by JavaFX.
    @Override
    @SuppressWarnings("rawtypes")
    protected TreeTableCell<S, ?> createCell(TableColumnBase tcb) {
        TreeTableCell<S, ?> cell = super.createCell(tcb);
        fixedCells().put(cell.getTableColumn(), cell);
        return cell;
    }

    @Override
    protected void layoutChildren(double x, double y, double w, double h) {
        super.layoutChildren(x, y, w, h);

        layoutDisclosureNode(y, h);
        layoutExtended(x, y, h);
    }

    /// Returns the cell size provided for the item of the row, or a value <= 0 when none is provided.
    private double calculateCellSize() {
        TreeTableView<S> treeTableView = getSkinnable().getTreeTableView();
        if (!(treeTableView instanceof ExtendedTreeTableView)) {
            return -1;
        }
        // Let the super method calculate.
        if (treeTableView.getFixedCellSize() > 0) {
            return -1;
        }
        // We can't provide an item, therefore we can't call the cell size function.
        S item = getSkinnable().getItem();
        if (item == null) {
            return -1;
        }

        ToDoubleFunction<S> cellSizeProvider = ((ExtendedTreeTableView<S>) treeTableView).getCellSizeProvider();
        if (cellSizeProvider == null) {
            return -1;
        }

        return cellSizeProvider.applyAsDouble(item);
    }

    /// Returns the fixed cells, created lazily as the super constructor already creates cells.
    private FixedCells<TreeTableCell<S, ?>> fixedCells() {
        if (fixedCells == null) {
            fixedCells = new FixedCells<>(getSkinnable(), getChildren(), FIXED_TREE_TABLE_CELL);
        }
        return fixedCells;
    }

    /// Returns the graphic of the tree item, or null when there is none or it is not shown by this row.
    private Node getTreeItemGraphic() {
        TreeItem<S> treeItem = getSkinnable().getTreeItem();
        Node graphic = treeItem == null ? null : treeItem.getGraphic();
        return graphic != null && graphic.getParent() == getSkinnable() ? graphic : null;
    }

    private void layoutDisclosureNode(double y, double h) {
        Node disclosureNode = getDisclosureNode();
        if (disclosureNode == null || !disclosureNode.isVisible()) {
            return;
        }

        double disclosureWidth = snapSizeX(disclosureNode.prefWidth(h));
        double disclosureHeight = snapSizeY(disclosureNode.prefHeight(disclosureWidth));

        double minY = disclosureNode.getLayoutBounds().getMinY();
        disclosureNode.setLayoutY(snapPositionY(y + (h / 2.0 - disclosureHeight / 2.0)) - minY);
        disclosureNode.resize(disclosureWidth, disclosureHeight);
    }

    private void layoutExtended(double x, double y, double h) {
        // No cells are created yet.
        if (fixedCells == null
                || !(getSkinnable().getTreeTableView() instanceof ExtendedTreeTableView<S> treeTableView)) {
            return;
        }

        TreeTableColumn<S, ?> treeColumn = resolveTreeColumn();
        TreeTableCell<S, ?> treeCell = fixedCells.get(treeColumn);
        layoutFixedCells(x, y, treeTableView);
        // No columns are visible.
        if (treeCell == null) {
            return;
        }

        layoutTreeLines(treeCell);
        if (getSkinnable().isEmpty() || treeCell.getParent() == null) {
            return;
        }

        layoutTreeCellContent(treeCell, treeColumn, y, h);
        stackTreeCellContent(treeCell, treeTableView.getFixedColumnCount() > 0);
    }

    private void layoutFixedCells(double x, double y, ExtendedTreeTableView<S> treeTableView) {
        fixedCells.layout(treeTableView, x, y);
    }

    /// Lays out the disclosure node and the tree item graphic at the tree cell, as JavaFX does not know about fixed cells.
    private void layoutTreeCellContent(TreeTableCell<S, ?> treeCell, TreeTableColumn<S, ?> treeColumn, double y,
            double h) {
        int level = getTreeItemLevel(getTreeItem()) - (isShowRoot() ? 0 : 1);
        double contentX = treeCell.getLayoutX() + level * getIndent();

        Node disclosureNode = getDisclosureNode();
        if (disclosureNode != null) {
            disclosureNode.setLayoutX(snapPositionX(contentX) - disclosureNode.getLayoutBounds().getMinX());
        }

        Node graphic = getTreeItemGraphic();
        if (graphic == null) {
            return;
        }

        double disclosureWidth = disclosureNode != null && disclosureNode.isVisible() ? disclosureNode.prefWidth(h)
                : (double) treeColumn.getProperties().getOrDefault(ExtendedTableSkin.INDENTATION, 0.0);
        double graphicY = y + (h - graphic.prefHeight(-1)) / 2;
        graphic.relocate(snapPositionX(contentX + disclosureWidth), snapPositionY(graphicY));
    }

    /// Draws the tree lines inside the tree cell, so they have its text color and clip, or removes them when not shown.
    private void layoutTreeLines(TreeTableCell<S, ?> treeCell) {
        boolean showTreeLines = !getSkinnable().isEmpty()
                && getSkinnable().getTreeTableView() instanceof ExtendedTreeTableView<S> treeTableView
                && treeTableView.isShowTreeLines();
        if (!showTreeLines || !(treeCell instanceof TreeLineOwner owner) || treeCell.getParent() == null) {
            removeTreeLines();
            return;
        }

        if (treeLineDrawer == null) {
            treeLineDrawer = new TreeLineDrawer(this);
        }
        treeLineDrawer.setOwner(owner);
        treeLineDrawer.drawTreeLines(treeCell.getWidth(), treeCell.getHeight());
    }

    private void onPropertiesAdded(Change<?, ?> change) {
        if (!change.wasAdded()) {
            return;
        }

        TreeTableRow<S> treeTableRow = getSkinnable();
        TreeTableView<S> treeTableView = treeTableRow.getTreeTableView();

        int index = treeTableRow.getIndex();
        // Empty or unused rows will be ignored.
        if (index < 0 || index >= treeTableView.getExpandedItemCount()) {
            return;
        }

        if (ExtendedTableSkin.REFRESH_COLUMN.equals(change.getKey())) {
            TreeTableColumn<S, ?> column = (TreeTableColumn<S, ?>) change.getValueAdded();
            refresh(fixedCells().get(column));
        }
        if (ExtendedTableSkin.REFRESH.equals(change.getKey())) {
            // Update row first, then the cells.
            if (treeTableRow instanceof ExtendedTreeTableRow<?> extendedTreeTableRow) {
                extendedTreeTableRow.refresh();
            }

            fixedCells().forEach(ExtendedTreeTableRowSkin::refresh);
        }
        // The layout adds, draws or removes the tree lines.
        if (ExtendedTableSkin.REFRESH_TREE_LINES.equals(change.getKey())) {
            getSkinnable().requestLayout();
        }
    }

    private static void refresh(TreeTableCell<?, ?> treeTableCell) {
        if (treeTableCell instanceof ExtendedTreeTableCell<?, ?> extendedTreeTableCell) {
            extendedTreeTableCell.refresh();
        }
    }

    private void removeTreeLines() {
        if (treeLineDrawer != null) {
            treeLineDrawer.setOwner(null);
            treeLineDrawer = null;
        }
    }

    /// Returns the tree column, or the first visible leaf column when none is set, or it is hidden.
    private TreeTableColumn<S, ?> resolveTreeColumn() {
        TreeTableColumn<S, ?> treeColumn = getSkinnable().getTreeTableView().getTreeColumn();
        List<? extends TreeTableColumn<S, ?>> columns = getVisibleLeafColumns();
        if (columns.contains(treeColumn)) {
            return treeColumn;
        }
        return columns.isEmpty() ? null : columns.getFirst();
    }

    /// Keeps the disclosure node and the tree item graphic directly above the tree cell, so the fixed cells after it
    /// stay above them, and clips them like it.
    private void stackTreeCellContent(TreeTableCell<S, ?> treeCell, boolean hasFixedCells) {
        Node cellClip = treeCell.getClip();
        double clipX = cellClip == null ? treeCell.getLayoutX()
                : treeCell.localToParent(cellClip.getBoundsInLocal().getMinX(), 0).getX();

        ObservableList<Node> children = getChildren();
        Node below = treeCell;
        for (Node node : new Node[] { getDisclosureNode(), getTreeItemGraphic() }) {
            if (node == null || node.getParent() != getSkinnable()) {
                continue;
            }

            CellLayout.clipLeftOf(node, clipX);

            if (hasFixedCells) {
                int nodeIndex = children.indexOf(node);
                int belowIndex = children.indexOf(below);
                if (nodeIndex != belowIndex + 1) {
                    children.remove(nodeIndex);
                    children.add(nodeIndex < belowIndex ? belowIndex : belowIndex + 1, node);
                }
            }
            below = node;
        }
    }
}
