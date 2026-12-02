package tools.maran.extendedtable.treetableview;

import java.util.List;
import java.util.function.DoubleSupplier;

import javafx.beans.InvalidationListener;
import javafx.beans.property.BooleanProperty;
import javafx.collections.MapChangeListener;
import javafx.collections.MapChangeListener.Change;
import javafx.collections.ObservableMap;
import javafx.event.EventHandler;
import javafx.geometry.HPos;
import javafx.geometry.VPos;
import javafx.scene.Node;
import javafx.scene.control.TableColumnBase;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeItem.TreeModificationEvent;
import javafx.scene.control.TreeTableCell;
import javafx.scene.control.TreeTableColumn;
import javafx.scene.control.TreeTableRow;
import javafx.scene.control.skin.TreeTableViewSkin;

import tools.maran.extendedtable.table.common.CellKeyEvent;
import tools.maran.extendedtable.table.common.CellPosition;
import tools.maran.extendedtable.table.common.ExtendedTable;
import tools.maran.extendedtable.table.common.ExtendedTableSkin;
import tools.maran.extendedtable.table.common.KeyHandlingCell;
import tools.maran.extendedtable.table.header.ExtendedRootHeader;
import tools.maran.extendedtable.table.header.ExtendedTableHeader;
import tools.maran.extendedtable.table.header.ExtendedTableHeaderRow;
import tools.maran.extendedtable.table.virtualflow.ExtendedVirtualFlow;

/// [TreeTableViewSkin] which supports the [ExtendedTreeTableView] functionality.
/// That is fixed cells support, an optional table header
/// as well as multiple operations, like refresh or autosizing.
///
/// @param <S>
///         the source type
/// @author Marius Hanl
public class ExtendedTreeTableViewSkin<S> extends TreeTableViewSkin<S> implements ExtendedTableSkin {

    private final MapChangeListener<Object, Object> propertiesMapListener = this::onPropertiesAdded;
    // The tree lines of a row depend on the siblings of its ancestors, which may change without changing its item.
    private final EventHandler<TreeModificationEvent<S>> treeItemsChangedHandler = _ -> refreshTreeLines();

    private final InvalidationListener rootListener = _ -> updateObservedRoot();

    // The root, which is observed while the tree lines are shown.
    private TreeItem<S> observedRoot;

    private ExtendedTableHeader tableHeader;

    /// Creates a new [ExtendedTreeTableViewSkin] instance.
    ///
    /// @param tableView
    ///         the [ExtendedTreeTableView] this skin belongs to
    public ExtendedTreeTableViewSkin(ExtendedTreeTableView<S> tableView) {
        super(tableView);

        registerChangeListener(getExtendedVirtualFlow().getHorizontalBar().valueProperty(), _ -> requestCellLayout());
        registerChangeListener(tableView.showHeaderProperty(), _ -> headerVisibilityChanged(tableView.isShowHeader()));
        headerVisibilityChanged(tableView.isShowHeader());
        registerChangeListener(tableView.showTreeLinesProperty(), _ -> treeLinesChanged(tableView.isShowTreeLines()));
        showTreeLinesChanged(tableView.isShowTreeLines());

        ObservableMap<Object, Object> properties = tableView.getProperties();
        properties.remove(AUTOSIZE_COLUMNS);
        properties.remove(REFRESH);
        properties.remove(REFRESH_COLUMN);
        properties.remove(REFRESH_TREE_LINES);
        properties.remove(SCROLL_INTO_VIEW);
        properties.remove(CELL_KEY);
        properties.put(HBAR_VALUE, (DoubleSupplier) () -> getExtendedVirtualFlow().getHorizontalBarValue());
        properties.addListener(propertiesMapListener);
    }

    @Override
    public void dispose() {
        if (getSkinnable() == null) {
            return;
        }

        getSkinnable().getProperties().removeListener(propertiesMapListener);
        getSkinnable().getProperties().remove(HBAR_VALUE);
        getSkinnable().rootProperty().removeListener(rootListener);
        if (observedRoot != null) {
            observedRoot.removeEventHandler(TreeItem.childrenModificationEvent(), treeItemsChangedHandler);
            observedRoot = null;
        }

        if (tableHeader != null) {
            tableHeader.dispose();
            tableHeader = null;
        }

        super.dispose();
    }

    @Override
    protected ExtendedTableHeaderRow createTableHeaderRow() {
        return new ExtendedTableHeaderRow(this);
    }

    @Override
    protected ExtendedVirtualFlow<TreeTableRow<S>> createVirtualFlow() {
        return new ExtendedVirtualFlow<>();
    }

    @Override
    protected void layoutChildren(double x, double y, double w, double h) {
        boolean isShowHeader = showHeaderProperty().get();
        if (!isShowHeader) {
            super.layoutChildren(x, y, w, h);
        } else {
            double headerHeight = snapSizeY(tableHeader.prefHeight(w));
            layoutInArea(tableHeader, x, y, w, headerHeight, 0, HPos.CENTER, VPos.CENTER);
            super.layoutChildren(x, snapPositionY(y + headerHeight), w, snapSpaceY(h - headerHeight));
        }
    }

    @Override
    protected void scrollHorizontally(TreeTableColumn<S, ?> col) {
        List<? extends TreeTableColumn<S, ?>> columns = getSkinnable().getVisibleLeafColumns();
        int index = columns.indexOf(col);
        int fixedLeafColumnCount = ((ExtendedTreeTableView<S>) getSkinnable()).getFixedLeafColumnCount();
        // Fixed columns are always visible.
        if (index < fixedLeafColumnCount) {
            return;
        }

        double fixedWidth = 0;
        double start = 0;
        for (int i = 0; i < index; i++) {
            if (i < fixedLeafColumnCount) {
                fixedWidth = snapSpaceX(fixedWidth + snapSizeX(columns.get(i).getWidth()));
            } else {
                start = snapPositionX(start + snapSizeX(columns.get(i).getWidth()));
            }
        }
        getExtendedVirtualFlow().scrollHorizontallyIntoView(start, snapSizeX(col.getWidth()), fixedWidth);
    }

    /// Returns the visible cell of the given row and column, or null when there is none.
    private TreeTableCell<?, ?> getCell(int row, TableColumnBase<?, ?> column) {
        TreeTableRow<S> tableRow = getExtendedVirtualFlow().getVisibleCell(row);
        if (tableRow == null) {
            return null;
        }

        for (Node child : tableRow.getChildrenUnmodifiable()) {
            if (child instanceof TreeTableCell<?, ?> cell && cell.getTableColumn() == column) {
                return cell;
            }
        }
        return null;
    }

    private ExtendedVirtualFlow<TreeTableRow<S>> getExtendedVirtualFlow() {
        return (ExtendedVirtualFlow<TreeTableRow<S>>) getVirtualFlow();
    }

    private int getFixedColumnCount() {
        return ((ExtendedTreeTableView<S>) getSkinnable()).getFixedColumnCount();
    }

    private void headerVisibilityChanged(boolean isShowHeader) {
        if (tableHeader == null) {
            if (!isShowHeader) {
                return;
            }
            tableHeader = new ExtendedTableHeader((ExtendedTable<?>) getSkinnable());
        }

        if (isShowHeader) {
            getChildren().add(tableHeader);
        } else {
            getChildren().remove(tableHeader);
        }

        updateShowHeaderPseudoClass(isShowHeader);

        getSkinnable().requestLayout();
    }

    private void onPropertiesAdded(Change<?, ?> change) {
        if (!change.wasAdded()) {
            return;
        }
        // Autosize propagation.
        if (AUTOSIZE_COLUMNS.equals(change.getKey())) {
            getSkinnable().getProperties().remove(AUTOSIZE_COLUMNS);

            if (getTableHeaderRow().getRootHeader() instanceof ExtendedRootHeader rootHeader) {
                rootHeader.resizeColumnToFitContent();
            }
        }
        // Refresh is handled by every row.
        // So they will receive this event, and we remove it here once and for all.
        if (REFRESH.equals(change.getKey())) {
            getSkinnable().getProperties().remove(REFRESH);
        }
        // Refresh column is handled by every row.
        // So they will receive this event, and we remove it here once and for all.
        if (REFRESH_COLUMN.equals(change.getKey())) {
            getSkinnable().getProperties().remove(REFRESH_COLUMN);
        }
        // Refresh tree lines is handled by every row.
        if (REFRESH_TREE_LINES.equals(change.getKey())) {
            getSkinnable().getProperties().remove(REFRESH_TREE_LINES);
        }
        if (SCROLL_INTO_VIEW.equals(change.getKey())) {
            getSkinnable().getProperties().remove(SCROLL_INTO_VIEW);

            // The double layout is really needed as we need the VirtualFlow to lay out the cells again.
            CellPosition<TreeItem<S>> position = (CellPosition<TreeItem<S>>) change.getValueAdded();
            if (position.row() != -1) {
                getExtendedVirtualFlow().scrollTo(position.row());
                getExtendedVirtualFlow().layout();
            }
            if (position.column() != null) {
                scrollHorizontally((TreeTableColumn<S, ?>) position.column());
                getExtendedVirtualFlow().layout();
            }
        }
        if (CELL_KEY.equals(change.getKey())) {
            getSkinnable().getProperties().remove(CELL_KEY);

            CellKeyEvent<TreeItem<S>> keyEvent = (CellKeyEvent<TreeItem<S>>) change.getValueAdded();
            TreeTableCell<?, ?> treeTableCell = getCell(keyEvent.row(), keyEvent.column());
            if (treeTableCell instanceof KeyHandlingCell keyCell && keyCell.handleKey(keyEvent.text())) {
                keyEvent.event().consume();
            }
        }
    }

    private void refreshTreeLines() {
        getSkinnable().getProperties().put(REFRESH_TREE_LINES, true);
    }

    private void requestCellLayout() {
        // JavaFX will request a layout when the fixed cell size is > 0.
        // We also need this without a fixed cell size set when the fixed column count is > 0.
        if (getSkinnable().getFixedCellSize() <= 0 && getFixedColumnCount() > 0) {
            getExtendedVirtualFlow().requestCellLayout();
        }
    }

    private BooleanProperty showHeaderProperty() {
        return ((ExtendedTreeTableView<S>) getSkinnable()).showHeaderProperty();
    }

    /// Observes the root only while the tree lines are shown.
    private void showTreeLinesChanged(boolean showTreeLines) {
        if (showTreeLines) {
            getSkinnable().rootProperty().addListener(rootListener);
        } else {
            getSkinnable().rootProperty().removeListener(rootListener);
        }
        updateObservedRoot();
    }

    private void treeLinesChanged(boolean showTreeLines) {
        showTreeLinesChanged(showTreeLines);
        refreshTreeLines();
    }

    private void updateObservedRoot() {
        if (observedRoot != null) {
            observedRoot.removeEventHandler(TreeItem.childrenModificationEvent(), treeItemsChangedHandler);
        }

        observedRoot = ((ExtendedTreeTableView<S>) getSkinnable()).isShowTreeLines() ? getSkinnable().getRoot() : null;
        if (observedRoot != null) {
            observedRoot.addEventHandler(TreeItem.childrenModificationEvent(), treeItemsChangedHandler);
        }
    }

    private void updateShowHeaderPseudoClass(boolean showHeader) {
        getSkinnable().pseudoClassStateChanged(PSEUDO_CLASS_SHOW_HEADER, showHeader);
    }
}
