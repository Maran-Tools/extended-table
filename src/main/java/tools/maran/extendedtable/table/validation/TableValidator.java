package tools.maran.extendedtable.table.validation;

import java.util.Collection;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.collections.ObservableList;
import javafx.scene.control.TableColumnBase;

import tools.maran.extendedtable.table.common.ExtendedTable;

/// Validator for an [ExtendedTable].
/// The [TableValidator] only keeps the invalid columns of invalid items, so valid items cost no memory and
/// [#evaluateValidity()] is lightweight.
///
/// @param <S>
///         the item type
/// @author Marius Hanl
public class TableValidator<S> {

    // The invalid columns of every invalid item. Valid items are not contained.
    private final Map<S, Set<TableColumnBase<S, ?>>> invalidColumnsMap = new IdentityHashMap<>();
    private final Collection<? extends TableColumnBase<S, ?>> columns;

    private ReadOnlyBooleanWrapper valid;

    /// Creates a new [TableValidator] instance and validates the given items right away.
    ///
    /// @param columns
    ///         the columns which hold the validators
    /// @param items
    ///         the items to validate
    public TableValidator(ObservableList<? extends TableColumnBase<S, ?>> columns, Collection<S> items) {
        this.columns = columns;

        setAll(items);
        evaluateValidity();
    }

    /// Validates the given item for every column. An already added item is revalidated.
    ///
    /// @param item
    ///         the item to validate
    public void add(S item) {
        Set<TableColumnBase<S, ?>> invalidColumns = null;
        for (TableColumnBase<S, ?> column : columns) {
            if (column instanceof ValidatableColumn && !((ValidatableColumn<S>) column).validate(item)) {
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

    /// Evaluates the validity based on the results and updates the [#validProperty()] accordingly.
    public final void evaluateValidity() {
        setValid(invalidColumnsMap.isEmpty());
    }

    /// Returns whether the item in the given column is valid.
    ///
    /// @param item
    ///         the item
    /// @param tableColumn
    ///         the [TableColumnBase]
    /// @return true when valid, false otherwise
    public final boolean isValid(S item, TableColumnBase<S, ?> tableColumn) {
        Set<TableColumnBase<S, ?>> invalidColumns = invalidColumnsMap.get(item);
        return invalidColumns == null || !invalidColumns.contains(tableColumn);
    }

    /// Returns whether all items are valid, see [#validProperty()].
    ///
    /// @return true, when all items are valid, false otherwise
    public final boolean isValid() {
        return validProperty().get();
    }

    /// Returns whether the item is valid.
    ///
    /// @param item
    ///         the item
    /// @return true when valid, false otherwise
    public final boolean isValid(S item) {
        return !invalidColumnsMap.containsKey(item);
    }

    /// Removes the given item, so it no longer counts for the validity.
    ///
    /// @param item
    ///         the item to remove
    public void remove(S item) {
        invalidColumnsMap.remove(item);
    }

    /// Sets all items.
    ///
    /// @param items
    ///         the items
    public void setAll(Collection<? extends S> items) {
        invalidColumnsMap.clear();

        for (S item : items) {
            add(item);
        }
    }

    /// Returns the valid property.
    ///
    /// @return the valid property
    public final ReadOnlyBooleanProperty validProperty() {
        return validPropertyImpl().getReadOnlyProperty();
    }

    private void setValid(boolean value) {
        validPropertyImpl().set(value);
    }

    private ReadOnlyBooleanWrapper validPropertyImpl() {
        if (valid == null) {
            valid = new ReadOnlyBooleanWrapper(this, "valid", true);
        }
        return valid;
    }

}
