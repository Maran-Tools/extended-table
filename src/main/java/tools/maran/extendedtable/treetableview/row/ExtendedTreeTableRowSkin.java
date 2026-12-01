package tools.maran.extendedtable.treetableview.row;

import java.lang.ref.Reference;
import java.lang.ref.WeakReference;
import java.util.List;
import java.util.WeakHashMap;
import java.util.function.ToDoubleFunction;

import javafx.collections.MapChangeListener;
import javafx.collections.MapChangeListener.Change;
import javafx.collections.ObservableMap;
import javafx.collections.WeakMapChangeListener;
import javafx.scene.Node;
import javafx.scene.control.TableColumnBase;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeTableCell;
import javafx.scene.control.TreeTableColumn;
import javafx.scene.control.TreeTableRow;
import javafx.scene.control.TreeTableView;
import javafx.scene.control.skin.TableRowSkin;
import javafx.scene.control.skin.TreeTableRowSkin;

import tools.maran.extendedtable.table.common.CellLayout;
import tools.maran.extendedtable.table.common.ExtendedTable;
import tools.maran.extendedtable.table.common.ExtendedTableSkin;
import tools.maran.extendedtable.treetableview.ExtendedTreeTableView;
import tools.maran.extendedtable.treetableview.cell.ExtendedTreeTableCell;
import tools.maran.extendedtable.treetableview.line.TreeLineDrawable;
import tools.maran.extendedtable.treetableview.line.TreeLineDrawer;

/// Extended [TableRowSkin] for the [ExtendedTreeTableRow] to support fixed cells.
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

    private WeakHashMap<TreeTableColumn<S, ?>, WeakReference<TreeTableCell<S, ?>>> cellMap;
    private TreeLineDrawer treeLineDrawer;

    /// Creates a new [ExtendedTreeTableRowSkin] instance.
    ///
    /// @param extendedTableRow
    ///         the [ExtendedTreeTableRow]
    public ExtendedTreeTableRowSkin(ExtendedTreeTableRow<S> extendedTableRow) {
        super(extendedTableRow);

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

        TreeTableView<S> treeTableView = getSkinnable().getTreeTableView();
        if (treeTableView != null) {
            treeTableView.getProperties().removeListener(weakPropertiesMapListener);
        }

        super.dispose();
    }

    @Override
    public double getCellHeight() {
        TreeTableCell<S, ?> treeCell = getTreeCell(resolveTreeColumn());
        return treeCell == null ? 0 : treeCell.getHeight();
    }

    @Override
    public double getCellWidth() {
        TreeTableCell<S, ?> treeCell = getTreeCell(resolveTreeColumn());
        return treeCell == null ? 0 : treeCell.getWidth();
    }

    @Override
    public Node getDisclosureNode() {
        TreeTableRow<S> treeTableRow = getSkinnable();
        return treeTableRow.getDisclosureNode();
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
        if (cellMap == null) {
            cellMap = new WeakHashMap<>();
        }
        cellMap.put(cell.getTableColumn(), new WeakReference<>(cell));
        return cell;
    }

    @Override
    protected void layoutChildren(double x, double y, double w, double h) {
        super.layoutChildren(x, y, w, h);

        TreeTableView<S> treeTableView = getSkinnable().getTreeTableView();
        if (treeTableView == null) {
            return;
        }

        if (cellMap == null) {
            return;
        }

        prepareTreeLines();

        TreeTableColumn<S, ?> treeColumn = resolveTreeColumn();
        double treeClipX = x;
        if (treeTableView instanceof ExtendedTreeTableView<S> extendedTreeTableView) {
            int fixedLeafColumnCount = extendedTreeTableView.getFixedLeafColumnCount();
            double fixedEndX = layoutFixedCells(x, y, fixedLeafColumnCount,
                    ExtendedTable.getHBarValue(extendedTreeTableView), treeColumn);
            // A fixed tree cell is never overlapped.
            if (getVisibleLeafColumns().indexOf(treeColumn) >= fixedLeafColumnCount) {
                treeClipX = fixedEndX;
            }
        }

        Node disclosureNode = getDisclosureNode();
        if (disclosureNode != null && disclosureNode.isVisible()) {
            double disclosureWidth = snapSizeX(disclosureNode.prefWidth(h));
            double disclosureHeight = snapSizeY(disclosureNode.prefHeight(disclosureWidth));

            double minY = disclosureNode.getLayoutBounds().getMinY();
            disclosureNode.setLayoutY(snapPositionY(y + (h / 2.0 - disclosureHeight / 2.0)) - minY);
            disclosureNode.resize(disclosureWidth, disclosureHeight);
        }

        drawTreeLines(treeColumn);

        clipTreeCellContent(treeClipX);
    }

    private void drawTreeLines(TreeTableColumn<S, ?> treeColumn) {
        if (treeLineDrawer != null) {
            // Checked after the fixed cells, which re-adds a fixed tree cell removed by the super class.
            TreeTableCell<S, ?> treeCell = getTreeCell(treeColumn);
            if (treeCell == null) {
                getChildren().remove(treeLineDrawer);
            } else {
                if (!getChildren().contains(treeLineDrawer)) {
                    int index = getChildren().indexOf(treeCell) + 1;
                    getChildren().add(index, treeLineDrawer);
                }
                treeLineDrawer.relocate(treeCell.getLayoutX(), treeCell.getLayoutY());
                treeLineDrawer.clear();
                treeLineDrawer.drawTreeLines();
            }
        }
    }

    private void prepareTreeLines() {
        TreeTableView<S> treeTableView = getSkinnable().getTreeTableView();

        boolean showTreeLines =
                !getSkinnable().isEmpty() && treeTableView instanceof ExtendedTreeTableView<S> extendedTreeTableView
                        && extendedTreeTableView.isShowTreeLines();
        if (showTreeLines && treeLineDrawer == null) {
            treeLineDrawer = new TreeLineDrawer(this);
        } else if (!showTreeLines && treeLineDrawer != null) {
            getChildren().remove(treeLineDrawer);
            treeLineDrawer = null;
        }

        // Above the scrolled cells, the fixed cells are brought to the front afterward.
        if (treeLineDrawer != null) {
            treeLineDrawer.toFront();
        }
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

    /// Clips the tree lines, the disclosure node and the tree item graphic of a scrolled tree cell like the cell, as
    /// they are children of the row.
    private void clipTreeCellContent(double clipX) {
        if (treeLineDrawer != null) {
            CellLayout.clipLeftOf(treeLineDrawer, clipX);
        }

        Node disclosureNode = getDisclosureNode();
        if (disclosureNode != null) {
            CellLayout.clipLeftOf(disclosureNode, clipX);
        }

        TreeItem<S> treeItem = getSkinnable().getTreeItem();
        Node graphic = treeItem == null ? null : treeItem.getGraphic();
        if (graphic != null && graphic.getParent() == getSkinnable()) {
            CellLayout.clipLeftOf(graphic, clipX);
        }
    }

    /// Returns the cell of the given tree column, or null when it is not shown, e.g. when it is scrolled out of view
    /// with a fixed cell size.
    private TreeTableCell<S, ?> getTreeCell(TreeTableColumn<S, ?> treeColumn) {
        Reference<TreeTableCell<S, ?>> cellReference = cellMap == null ? null : cellMap.get(treeColumn);
        TreeTableCell<S, ?> treeCell = cellReference == null ? null : cellReference.get();
        return treeCell == null || treeCell.getParent() == null ? null : treeCell;
    }

    /// Lays out the fixed cells over the scrolled cells and clips the part of every scrolled cell they overlap.
    ///
    /// @return the x where the fixed cells end
    private double layoutFixedCells(double x, double y, int fixedLeafColumnCount, double hScrollValue,
            TreeTableColumn<S, ?> treeColumn) {
        TreeTableView<S> treeTableView = getSkinnable().getTreeTableView();
        double fixedCellSize = treeTableView.getFixedCellSize();

        double fixedColumnWidth = 0;
        double newX = snapPositionX(x + Math.abs(hScrollValue - x));

        List<? extends TreeTableColumn<S, ?>> columns = getVisibleLeafColumns();
        for (int i = 0; i < columns.size(); i++) {
            TreeTableColumn<S, ?> column = columns.get(i);
            Reference<TreeTableCell<S, ?>> tableCellReference = cellMap.get(column);
            if (tableCellReference == null) {
                cellMap.remove(column);
                continue;
            }

            TreeTableCell<S, ?> tableCell = tableCellReference.get();
            if (tableCell == null) {
                cellMap.remove(column);
                continue;
            }

            if (i >= fixedLeafColumnCount) {
                tableCell.getStyleClass().remove(FIXED_TREE_TABLE_CELL);
                CellLayout.clipLeftOf(tableCell, fixedColumnWidth > 0 ? newX : x);
                continue;
            }

            if (!tableCell.getStyleClass().contains(FIXED_TREE_TABLE_CELL)) {
                tableCell.getStyleClass().add(FIXED_TREE_TABLE_CELL);
            }
            CellLayout.clipLeftOf(tableCell, x);

            double widthCol = snapSizeX(column.getWidth());

            if (hScrollValue + fixedColumnWidth > x) {
                fixedColumnWidth = snapSpaceX(fixedColumnWidth + widthCol);

                // Re-add table cell when removed by the layoutChildren(..) method in super class.
                if (!getChildren().contains(tableCell)) {
                    getChildren().add(tableCell);
                } else {
                    tableCell.toFront();
                }

                double height;
                if (fixedCellSize > 0) {
                    height = snapSizeY(fixedCellSize);
                } else {
                    // Same as in JavaFX api.
                    height = Math.max(snapSpaceY(getSkinnable().getHeight()), snapSizeY(tableCell.prefHeight(-1)));
                }

                if (column == treeColumn) {
                    layoutOverFixedTreeCell(newX, newX - tableCell.getLayoutX());
                }

                tableCell.resize(widthCol, height);
                tableCell.relocate(newX, y);
                tableCell.requestLayout();

                newX = snapPositionX(newX + widthCol);
            }
        }
        return fixedColumnWidth > 0 ? newX : x;
    }

    /// Moves the disclosure node and the tree item graphic with the fixed tree cell and draws them and the tree lines
    /// over the cell. The graphic is shifted by the given distance the cell moves, keeping its position from JavaFX.
    private void layoutOverFixedTreeCell(double cellX, double shift) {
        Node disclosureNode = getSkinnable().getDisclosureNode();
        if (disclosureNode != null && disclosureNode.isVisible()) {
            int indentationLevel = getSkinnable().getTreeTableView().getTreeItemLevel(getSkinnable().getTreeItem());
            if (!isShowRoot()) {
                indentationLevel--;
            }
            double leftIndent = indentationLevel * getIndent();

            disclosureNode.setLayoutX(snapPositionX(cellX + leftIndent) - disclosureNode.getLayoutBounds().getMinX());
            disclosureNode.toFront();
        }

        TreeItem<S> treeItem = getSkinnable().getTreeItem();
        Node graphic = treeItem == null ? null : treeItem.getGraphic();
        if (graphic != null && graphic.getParent() == getSkinnable()) {
            graphic.setLayoutX(graphic.getLayoutX() + shift);
            graphic.toFront();
        }

        if (treeLineDrawer != null) {
            treeLineDrawer.toFront();
        }
    }

    private void onPropertiesAdded(Change<?, ?> change) {
        if (!change.wasAdded() || cellMap == null) {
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

            WeakReference<TreeTableCell<S, ?>> cellRef = cellMap.get(column);
            if (cellRef == null) {
                return;
            }

            TreeTableCell<S, ?> treeTableCell = cellRef.get();
            if (treeTableCell == null) {
                return;
            }

            if (treeTableCell instanceof ExtendedTreeTableCell<S, ?> extendedTreeTableCell) {
                extendedTreeTableCell.refresh();
            }
        }
        if (ExtendedTableSkin.REFRESH.equals(change.getKey())) {
            // Update row first, then the cells.
            if (treeTableRow instanceof ExtendedTreeTableRow<?> extendedTreeTableRow) {
                extendedTreeTableRow.refresh();
            }

            for (WeakReference<TreeTableCell<S, ?>> cellRef : cellMap.values()) {
                if (cellRef == null) {
                    continue;
                }

                TreeTableCell<S, ?> treeTableCell = cellRef.get();
                if (treeTableCell == null) {
                    continue;
                }

                if (treeTableCell instanceof ExtendedTreeTableCell<S, ?> extendedTreeTableCell) {
                    extendedTreeTableCell.refresh();
                }
            }
        }
        if (ExtendedTableSkin.REFRESH_TREE_LINES.equals(change.getKey())) {
            refreshTreeLines();
        }
    }

    /// Removes the tree lines when they are not shown anymore, otherwise draws them again, which the layout adds first.
    private void refreshTreeLines() {
        boolean showTreeLines = getSkinnable().getTreeTableView() instanceof ExtendedTreeTableView<S> treeTableView
                && treeTableView.isShowTreeLines();
        if (!showTreeLines) {
            getChildren().remove(treeLineDrawer);
            treeLineDrawer = null;
        } else if (treeLineDrawer == null) {
            getSkinnable().requestLayout();
        } else {
            treeLineDrawer.clear();
            treeLineDrawer.drawTreeLines();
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

}
