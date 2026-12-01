package tools.maran.extendedtable.table.common;

import java.lang.ref.WeakReference;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;

import javafx.scene.Node;
import javafx.scene.control.IndexedCell;
import javafx.scene.control.TableColumnBase;
import javafx.scene.layout.Region;

/// The cells of a row by their column, which lays out the cells of the fixed columns over the scrolled ones.
///
/// @param <C>
///         the cell type
/// @author Marius Hanl
public final class FixedCells<C extends IndexedCell<?>> {

    private final Map<TableColumnBase<?, ?>, WeakReference<C>> cells = new WeakHashMap<>();

    private final Region row;
    private final List<Node> children;
    private final String fixedStyleClass;

    /// Creates a new [FixedCells] instance.
    ///
    /// @param row
    ///         the row
    /// @param children
    ///         the children of the row, where the cells are in
    /// @param fixedStyleClass
    ///         the style class of a fixed cell
    public FixedCells(Region row, List<Node> children, String fixedStyleClass) {
        this.row = row;
        this.children = children;
        this.fixedStyleClass = fixedStyleClass;
    }

    /// Calls the given action for every cell.
    ///
    /// @param action
    ///         the action
    public void forEach(Consumer<? super C> action) {
        for (WeakReference<C> cellReference : cells.values()) {
            C cell = cellReference.get();
            if (cell != null) {
                action.accept(cell);
            }
        }
    }

    /// Returns the cell of the given column.
    ///
    /// @param column
    ///         the column
    /// @return the cell, or null when there is none
    public C get(TableColumnBase<?, ?> column) {
        WeakReference<C> cellReference = cells.get(column);
        return cellReference == null ? null : cellReference.get();
    }

    /// Lays out the fixed cells over the scrolled cells and clips the part of every scrolled cell they overlap.
    ///
    /// @param table
    ///         the table of the row
    /// @param x
    ///         the x where the cells start
    /// @param y
    ///         the y of the cells
    public void layout(ExtendedTable<?> table, double x, double y) {
        List<? extends TableColumnBase<?, ?>> columns = table.getVisibleLeafColumns();
        int fixedLeafColumnCount = table.getFixedLeafColumnCount();
        double hScrollValue = ExtendedTable.getHBarValue(table);
        double fixedCellSize = table.getFixedCellSize();

        double fixedColumnWidth = 0;
        double newX = row.snapPositionX(x + Math.abs(hScrollValue - x));

        for (int i = 0; i < columns.size(); i++) {
            TableColumnBase<?, ?> column = columns.get(i);
            C cell = get(column);
            if (cell == null) {
                cells.remove(column);
                continue;
            }

            if (i >= fixedLeafColumnCount) {
                cell.getStyleClass().remove(fixedStyleClass);
                // The fixed cells come first and only move once scrolled, so newX is where they end then.
                CellLayout.clipLeftOf(cell, fixedColumnWidth > 0 ? newX : x);
                continue;
            }

            if (!cell.getStyleClass().contains(fixedStyleClass)) {
                cell.getStyleClass().add(fixedStyleClass);
            }
            CellLayout.clipLeftOf(cell, x);

            double widthCol = row.snapSizeX(column.getWidth());

            if (hScrollValue + fixedColumnWidth > x) {
                fixedColumnWidth = row.snapSpaceX(fixedColumnWidth + widthCol);

                // Re-add the cell when removed by the super class, as it is out of view.
                if (!children.contains(cell)) {
                    children.add(cell);
                } else {
                    cell.toFront();
                }

                double height;
                if (fixedCellSize > 0) {
                    height = row.snapSizeY(fixedCellSize);
                } else {
                    // Same as in JavaFX api.
                    height = Math.max(row.snapSpaceY(row.getHeight()), row.snapSizeY(cell.prefHeight(-1)));
                }

                cell.resize(widthCol, height);
                cell.relocate(newX, y);
                cell.requestLayout();

                newX = row.snapPositionX(newX + widthCol);
            }
        }
    }

    /// Puts the cell of the given column.
    ///
    /// @param column
    ///         the column
    /// @param cell
    ///         the cell
    public void put(TableColumnBase<?, ?> column, C cell) {
        cells.put(column, new WeakReference<>(cell));
    }
}
