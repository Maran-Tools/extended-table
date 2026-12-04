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
        invalidColumnsMap.remove(item);
        validate(item, columns);
    }

    /// Forgets the removed columns and validates the given items only for the added ones.
    ///
    /// @param items
    ///         the shown items
    void columnsChanged(Collection<? extends S> items) {
        List<TableColumnBase<S, ?>> oldColumns = columns;
        columns = validatableColumns();
        Set<TableColumnBase<S, ?>> removed = difference(oldColumns, columns);
        Set<TableColumnBase<S, ?>> added = difference(columns, oldColumns);

        if (!removed.isEmpty()) {
            invalidColumnsMap.values().removeIf(invalidColumns -> {
                invalidColumns.removeAll(removed);
                return invalidColumns.isEmpty();
            });
        }
        if (!added.isEmpty()) {
            items.forEach(item -> validate(item, added));
        }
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
        columns = validatableColumns();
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

    private <T> Set<T> difference(List<T> list, List<T> other) {
        Set<T> difference = new HashSet<>(list);
        other.forEach(difference::remove);
        return difference;
    }

    /// Returns every column of the table which validates, also nested and hidden ones.
    private List<TableColumnBase<S, ?>> validatableColumns() {
        List<TableColumnBase<S, ?>> validatableColumns = new ArrayList<>();
        addValidatableColumns(table.getColumns(), validatableColumns);
        return validatableColumns;
    }

    private void validate(S item, Collection<TableColumnBase<S, ?>> validatedColumns) {
        for (TableColumnBase<S, ?> column : validatedColumns) {
            if (!((ValidatableColumn<S>) column).validate(item)) {
                invalidColumnsMap.computeIfAbsent(item, _ -> new HashSet<>()).add(column);
            }
        }
    }
}
