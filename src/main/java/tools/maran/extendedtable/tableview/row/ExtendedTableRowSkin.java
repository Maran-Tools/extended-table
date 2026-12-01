package tools.maran.extendedtable.tableview.row;

import java.util.function.ToDoubleFunction;

import javafx.collections.MapChangeListener;
import javafx.collections.MapChangeListener.Change;
import javafx.collections.ObservableList;
import javafx.collections.ObservableMap;
import javafx.collections.WeakMapChangeListener;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableColumnBase;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.skin.TableRowSkin;

import tools.maran.extendedtable.table.common.ExtendedTableSkin;
import tools.maran.extendedtable.table.common.FixedCells;
import tools.maran.extendedtable.tableview.ExtendedTableView;
import tools.maran.extendedtable.tableview.cell.ExtendedTableCell;

/// Extended [TableRowSkin] for the [ExtendedTableRow] to support fixed cells.
///
/// @param <S>
///         the item type
/// @author Marius Hanl
public class ExtendedTableRowSkin<S> extends TableRowSkin<S> {

    private static final String FIXED_TABLE_CELL = "fixed-table-cell";

    private final MapChangeListener<Object, Object> propertiesMapListener = this::onPropertiesAdded;
    private final WeakMapChangeListener<Object, Object> weakPropertiesMapListener =
            new WeakMapChangeListener<>(propertiesMapListener);

    private FixedCells<TableCell<S, ?>> fixedCells;

    /// Creates a new [ExtendedTableRowSkin] instance.
    ///
    /// @param extendedTableRow
    ///         the [ExtendedTableRow]
    public ExtendedTableRowSkin(ExtendedTableRow<S> extendedTableRow) {
        super(extendedTableRow);

        TableView<S> tableView = getSkinnable().getTableView();
        if (tableView == null) {
            return;
        }

        ObservableMap<Object, Object> properties = tableView.getProperties();
        properties.addListener(weakPropertiesMapListener);

        if (tableView instanceof ExtendedTableView<S> extendedTableView) {
            // Request layout so the fixed cells will be removed/added.
            registerChangeListener(extendedTableView.fixedColumnCountProperty(), _ -> getSkinnable().requestLayout());
            // Request layout so the cell size is recalculated.
            registerChangeListener(extendedTableView.cellSizeProviderProperty(), _ -> getSkinnable().requestLayout());
        }
    }

    @Override
    public void dispose() {
        if (getSkinnable() == null) {
            return;
        }
        TableView<S> tableView = getSkinnable().getTableView();

        if (tableView != null) {
            tableView.getProperties().removeListener(weakPropertiesMapListener);
        }

        super.dispose();
    }

    @Override
    protected double computeMaxHeight(double width, double topInset, double rightInset, double bottomInset,
            double leftInset) {
        double cellSize = calculateCellSize();
        return snapSizeY(cellSize > 0 ? cellSize
                : super.computeMaxHeight(width, topInset, rightInset, bottomInset, leftInset));
    }

    @Override
    protected double computeMinHeight(double width, double topInset, double rightInset, double bottomInset,
            double leftInset) {
        double cellSize = calculateCellSize();
        return snapSizeY(cellSize > 0 ? cellSize
                : super.computeMinHeight(width, topInset, rightInset, bottomInset, leftInset));
    }

    @Override
    protected double computePrefHeight(double width, double topInset, double rightInset, double bottomInset,
            double leftInset) {
        double cellSize = calculateCellSize();
        return snapSizeY(cellSize > 0 ? cellSize
                : super.computePrefHeight(width, topInset, rightInset, bottomInset, leftInset));
    }

    // Raw type, as declared by JavaFX.
    @Override
    @SuppressWarnings("rawtypes")
    protected TableCell<S, ?> createCell(TableColumnBase tcb) {
        TableCell<S, ?> cell = super.createCell(tcb);
        fixedCells().put(cell.getTableColumn(), cell);
        return cell;
    }

    @Override
    protected void layoutChildren(double x, double y, double w, double h) {
        super.layoutChildren(x, y, w, h);

        TableView<S> tableView = getSkinnable().getTableView();
        if (tableView == null) {
            return;
        }

        // No cells are created yet.
        if (fixedCells == null) {
            return;
        }

        layoutFixedCells(x, y, tableView);
    }

    /// Returns the cell size provided for the item of the row, or a value <= 0 when none is provided.
    private double calculateCellSize() {
        TableView<S> tableView = getSkinnable().getTableView();
        if (!(tableView instanceof ExtendedTableView)) {
            return -1;
        }
        // Let the super method calculate.
        if (tableView.getFixedCellSize() > 0) {
            return -1;
        }
        // We can't provide an item, therefore we can't call the cell size function.
        S item = getSkinnable().getItem();
        if (item == null) {
            return -1;
        }

        ToDoubleFunction<S> cellSizeProvider = ((ExtendedTableView<S>) tableView).getCellSizeProvider();
        if (cellSizeProvider == null) {
            return -1;
        }

        return cellSizeProvider.applyAsDouble(item);
    }

    /// Returns the fixed cells, created lazily as the super constructor already creates cells.
    private FixedCells<TableCell<S, ?>> fixedCells() {
        if (fixedCells == null) {
            fixedCells = new FixedCells<>(getSkinnable(), getChildren(), FIXED_TABLE_CELL);
        }
        return fixedCells;
    }

    private void layoutFixedCells(double x, double y, TableView<S> tableView) {
        if (tableView instanceof ExtendedTableView<S> extendedTableView) {
            fixedCells.layout(extendedTableView, x, y);
        }
    }

    private void onPropertiesAdded(Change<?, ?> change) {
        if (!change.wasAdded()) {
            return;
        }

        TableRow<S> tableRow = getSkinnable();
        TableView<S> tableView = tableRow.getTableView();

        int index = tableRow.getIndex();
        ObservableList<S> items = tableView.getItems();
        if (items == null) {
            return;
        }
        // Empty or unused rows will be ignored.
        if (index < 0 || index >= items.size()) {
            return;
        }

        if (ExtendedTableSkin.REFRESH_COLUMN.equals(change.getKey())) {
            TableColumn<S, ?> column = (TableColumn<S, ?>) change.getValueAdded();
            refresh(fixedCells().get(column));
        }
        if (ExtendedTableSkin.REFRESH.equals(change.getKey())) {
            // Update row first, then the cells.
            if (tableRow instanceof ExtendedTableRow<?> extendedTableRow) {
                extendedTableRow.refresh();
            }

            fixedCells().forEach(ExtendedTableRowSkin::refresh);
        }
    }

    private static void refresh(TableCell<?, ?> tableCell) {
        if (tableCell instanceof ExtendedTableCell<?, ?> extendedTableCell) {
            extendedTableCell.refresh();
        }
    }
}
