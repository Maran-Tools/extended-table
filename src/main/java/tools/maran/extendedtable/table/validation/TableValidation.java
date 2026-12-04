package tools.maran.extendedtable.table.validation;

import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

import javafx.beans.InvalidationListener;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.collections.ListChangeListener.Change;
import javafx.scene.control.TableColumnBase;
import tools.maran.extendedtable.table.common.ExtendedTable;

/// The validation of a table, which validates the shown items while it is enabled.
/// Changes are ignored while the validation is disabled.
///
/// @param <S>
///         the item type
/// @author Marius Hanl
public final class TableValidation<S> {

    private final ExtendedTable<S> table;
    private final Supplier<Collection<S>> shownItems;
    private final InvalidationListener columnsListener = _ -> notifyColumnsChanged();

    private ReadOnlyBooleanWrapper valid;
    private InvalidItems<S> invalidItems;
    private BooleanProperty enabled;

    /// Creates a new [TableValidation] instance, which is disabled.
    ///
    /// @param table
    ///         the table whose columns validate its items
    /// @param shownItems
    ///         returns the items shown in the table
    public TableValidation(ExtendedTable<S> table, Supplier<Collection<S>> shownItems) {
        this.table = table;
        this.shownItems = shownItems;
    }

    /// Validates the given item, e.g. after it was added or changed.
    ///
    /// @param item
    ///         the item
    public void add(S item) {
        if (invalidItems != null) {
            invalidItems.add(item);
            updateValid();
        }
    }

    /// Returns the property, which tells whether the validation is enabled.
    ///
    /// @return the enabled property
    public BooleanProperty enabledProperty() {
        if (enabled == null) {
            enabled = new SimpleBooleanProperty(table, "validationEnabled", false) {
                @Override
                protected void invalidated() {
                    if (get()) {
                        invalidItems = new InvalidItems<>(table);
                        invalidItems.setAll(shownItems.get());
                        table.getVisibleLeafColumns().addListener(columnsListener);
                    } else {
                        table.getVisibleLeafColumns().removeListener(columnsListener);
                        invalidItems = null;
                    }
                    updateValid();
                    table.refreshCells();
                }
            };
        }
        return enabled;
    }

    /// Returns whether the validation is enabled.
    ///
    /// @return true, when the validation is enabled
    public boolean isEnabled() {
        return enabled != null && enabled.get();
    }

    /// Returns whether every shown item is valid, see [#validProperty()].
    ///
    /// @return true, when valid
    public boolean isValid() {
        return valid == null || valid.get();
    }

    /// Returns whether the item is valid for every column.
    ///
    /// @param item
    ///         the item
    /// @return true, when valid or when the validation is disabled
    public boolean isValid(S item) {
        return invalidItems == null || invalidItems.isValid(item);
    }

    /// Returns whether the item is valid for the column.
    ///
    /// @param item
    ///         the item
    /// @param column
    ///         the column
    /// @return true, when valid or when the validation is disabled
    public boolean isValid(S item, TableColumnBase<S, ?> column) {
        return invalidItems == null || invalidItems.isValid(item, column);
    }

    /// Validates the given committed item, which is forgotten when the commit removed it from the shown items.
    ///
    /// @param item
    ///         the committed item
    public void itemCommitted(S item) {
        if (invalidItems == null) {
            return;
        }

        invalidItems.add(item);
        if (!invalidItems.isValid(item) && !containsSame(shownItems.get(), item)) {
            invalidItems.remove(item);
        }
        updateValid();
    }

    /// Applies the change of a list to the shown items: Added and updated items are validated and removed items
    /// forgotten. For a list which is not shown, e.g. a set list whose items were copied, only its updated items which
    /// are shown are validated.
    ///
    /// @param change
    ///         the change of the list
    public void itemsChanged(Change<? extends S> change) {
        if (invalidItems == null) {
            return;
        }

        Collection<S> shownItems = this.shownItems.get();
        boolean isShown = change.getList() == shownItems;
        Set<S> lookups = applyChange(change, isShown);

        for (S item : shownItems) {
            if (lookups.isEmpty()) {
                break;
            }
            if (lookups.remove(item) && !isShown) {
                invalidItems.add(item);
            }
        }
        if (isShown) {
            for (S lookup : lookups) {
                invalidItems.remove(lookup);
            }
        }
        updateValid();
    }

    /// Forgets the given item, e.g. after it was removed.
    ///
    /// @param item
    ///         the item
    public void remove(S item) {
        if (invalidItems != null) {
            invalidItems.remove(item);
            updateValid();
        }
    }

    /// Validates all shown items again and refreshes the cells, which show whether they are valid.
    public void revalidate() {
        if (invalidItems != null) {
            invalidItems.setAll(shownItems.get());
            updateValid();
            table.refreshCells();
        }
    }

    /// Returns the property, which tells whether every shown item is valid. Always true while the validation is
    /// disabled.
    ///
    /// @return the valid property
    public ReadOnlyBooleanProperty validProperty() {
        return validPropertyImpl().getReadOnlyProperty();
    }

    /// Validates the added and updated items of the change and returns the items which are left to look up in the
    /// shown items: the updated items of a list which is not shown, or the removed invalid items.
    private Set<S> applyChange(Change<? extends S> change, boolean isShown) {
        Set<S> lookups = Collections.newSetFromMap(new IdentityHashMap<>());
        change.reset();
        while (change.next()) {
            if (change.wasUpdated()) {
                List<? extends S> updated = change.getList().subList(change.getFrom(), change.getTo());
                if (isShown) {
                    updated.forEach(invalidItems::add);
                } else {
                    lookups.addAll(updated);
                }
            } else if (isShown) {
                for (S item : change.getRemoved()) {
                    if (!invalidItems.isValid(item)) {
                        lookups.add(item);
                    }
                }
                change.getAddedSubList().forEach(invalidItems::add);
            }
        }
        return lookups;
    }

    private static boolean containsSame(Collection<?> items, Object item) {
        for (Object other : items) {
            if (other == item) {
                return true;
            }
        }
        return false;
    }

    private void notifyColumnsChanged() {
        invalidItems.columnsChanged(shownItems.get());
        updateValid();
    }

    private void updateValid() {
        boolean isValid = invalidItems == null || invalidItems.isEmpty();
        // Created only when needed, as most tables are always valid.
        if (valid != null || !isValid) {
            validPropertyImpl().set(isValid);
        }
    }

    private ReadOnlyBooleanWrapper validPropertyImpl() {
        if (valid == null) {
            valid = new ReadOnlyBooleanWrapper(table, "valid", true);
        }
        return valid;
    }
}
