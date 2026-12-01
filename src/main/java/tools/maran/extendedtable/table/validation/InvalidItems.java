package tools.maran.extendedtable.table.validation;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javafx.scene.control.TableColumnBase;

import tools.maran.extendedtable.table.common.ExtendedTable;

/// The invalid columns of every invalid item. Valid items are not kept, so they cost no memory.
///
/// @param <S>
///         the item type
/// @author Marius Hanl
final class InvalidItems<S> {

    private final Map<S, Set<TableColumnBase<S, ?>>> invalidColumnsMap = new IdentityHashMap<>();
    private final ExtendedTable<S> table;

    // Collected again when null, after the columns of the table changed.
    private List<TableColumnBase<S, ?>> columns;

    /// Creates a new [InvalidItems] instance without any invalid item.
    ///
    /// @param table
    ///         the table whose columns validate the items
    InvalidItems(ExtendedTable<S> table) {
        this.table = table;
    }

    /// Validates the given item for every column. An already added item is revalidated.
    ///
    /// @param item
    ///         the item to validate
    void add(S item) {
        if (columns == null) {
            columns = validatableColumns();
        }

        Set<TableColumnBase<S, ?>> invalidColumns = null;
        for (TableColumnBase<S, ?> column : columns) {
            if (!((ValidatableColumn<S>) column).validate(item)) {
                if (invalidColumns == null) {
                    invalidColumns = new HashSet<>();
                }
                invalidColumns.add(column);
            }
        }

        if (invalidColumns == null) {
            invalidColumnsMap.remove(item);
        } else {
            invalidColumnsMap.put(item, invalidColumns);
        }
    }

    /// Collects the columns again when an item is validated next.
    void columnsChanged() {
        columns = null;
    }

    /// Returns whether there is no invalid item.
    ///
    /// @return true, when every item is valid
    boolean isEmpty() {
        return invalidColumnsMap.isEmpty();
    }

    /// Returns whether the item is valid for the given column.
    ///
    /// @param item
    ///         the item
    /// @param column
    ///         the column
    /// @return true, when valid
    boolean isValid(S item, TableColumnBase<S, ?> column) {
        Set<TableColumnBase<S, ?>> invalidColumns = invalidColumnsMap.get(item);
        return invalidColumns == null || !invalidColumns.contains(column);
    }

    /// Returns whether the item is valid for every column.
    ///
    /// @param item
    ///         the item
    /// @return true, when valid
    boolean isValid(S item) {
        return !invalidColumnsMap.containsKey(item);
    }

    /// Forgets the given item, so it no longer counts as invalid.
    ///
    /// @param item
    ///         the item
    void remove(S item) {
        invalidColumnsMap.remove(item);
    }

    /// Validates only the given items, with the columns of the table collected again.
    ///
    /// @param items
    ///         the items
    void setAll(Collection<? extends S> items) {
        invalidColumnsMap.clear();
        columns = null;
        items.forEach(this::add);
    }

    private static <S> void addValidatableColumns(List<? extends TableColumnBase<S, ?>> columns,
            List<TableColumnBase<S, ?>> validatableColumns) {
        for (TableColumnBase<S, ?> column : columns) {
            if (column instanceof ValidatableColumn) {
                validatableColumns.add(column);
            }
            addValidatableColumns(column.getColumns(), validatableColumns);
        }
    }

    /// Returns every column of the table which validates, also nested and hidden ones.
    private List<TableColumnBase<S, ?>> validatableColumns() {
        List<TableColumnBase<S, ?>> validatableColumns = new ArrayList<>();
        addValidatableColumns(table.getColumns(), validatableColumns);
        return validatableColumns;
    }
}
