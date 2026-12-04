package tools.maran.extendedtable.table.common;

import java.util.Collection;
import java.util.Comparator;
import java.util.function.DoubleSupplier;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.ObservableList;
import javafx.collections.ObservableMap;
import javafx.event.EventHandler;
import javafx.event.EventType;
import javafx.scene.Node;
import javafx.scene.control.TableColumnBase;
import javafx.scene.control.TableFocusModel;
import javafx.scene.control.TablePositionBase;
import javafx.scene.control.TableSelectionModel;

import tools.maran.extendedtable.filter.FilterableColumn;

/// Interface that shares common functionality for the extended table implementation(s).
///
/// @param <S>
///         the item type
/// @author Marius Hanl
public interface ExtendedTable<S> {

    /// Pre Commit event.
    EventType<?> PRE_COMMIT_EVENT = new EventType<>(CommitEvent.ANY, "TABLE_PRE_COMMIT");

    /// Commit event.
    EventType<?> COMMIT_EVENT = new EventType<>(CommitEvent.ANY, "TABLE_COMMIT");

    /// Autosizes all columns. That is, all columns will be set to the best-fitting size,
    /// measured by probing the column header and some cells.
    void autosizeColumns();

    /// Returns the [EventType] of the commit event.
    ///
    /// @param <S>
    ///         the item type
    /// @return the [CommitEvent] [EventType]
    static <S> EventType<CommitEvent<S>> commitEvent() {
        return (EventType<CommitEvent<S>>) COMMIT_EVENT;
    }

    /// Edits the cell at the given row and column, if possible.
    ///
    /// @param row
    ///         the row index
    /// @param column
    ///         the column, which must be a column of this table
    void edit(int row, TableColumnBase<S, ?> column);

    /// Returns the editing property.
    ///
    /// @return the editing property
    BooleanProperty editingProperty();

    /// Filters this table by the given column, so that column only lets the given items through.
    /// The items shown are all backing items which are not filtered out by any filtered column.
    ///
    /// New items which are added to (or replace items of) the backing items afterward are unknown to the filter and
    /// therefore not filtered out by it, while items which are just moved stay filtered out.
    ///
    /// All filters are dropped when new items are set via [#setItems(ObservableList)], or when all columns together let
    /// every item through, as there is nothing to filter then.
    ///
    /// @param column
    ///         the column which filters
    /// @param filteredItems
    ///         the backing items the column lets through
    /// @throws IllegalArgumentException
    ///         when a filtered item is not inside the backing items
    void filter(FilterableColumn<S> column, Collection<S> filteredItems);

    /// Returns the filtered property, which tells whether this table is filtered or not.
    ///
    /// @return the filtered property
    ReadOnlyBooleanProperty filteredProperty();

    /// Returns the property with the number of top-level columns, from the first one, which stay fixed while scrolled.
    /// A nested column is fixed with all its children.
    ///
    /// @return the fixed column count property
    IntegerProperty fixedColumnCountProperty();

    /// Returns the backing items [ObservableList], which initially are a copy of the last items set via
    /// [#setItems(ObservableList)] and can be modified.
    ///
    /// **Note:** The result of this method can differ from [#getItems()].
    ///
    /// @return the backing items [ObservableList]
    ObservableList<S> getBackingItems();

    /// The [TableColumnBase]s are part of this table. As the user reorders the columns, this list will be updated
    /// to reflect the current visual ordering.
    ///
    /// @return the [TableColumnBase]s
    ObservableList<? extends TableColumnBase<S, ?>> getColumns();

    /// Returns the comparator the items are sorted by, or null when they are not sorted.
    ///
    /// @return the comparator the items are sorted by, may be null
    Comparator<S> getComparator();

    /// Returns the position of the editing cell, also of a cell which is not an extended cell, or null.
    ///
    /// @return the position of the editing cell
    TablePositionBase<?> getEditingCell();

    /// Returns the fixed cell size of this table.
    ///
    /// @return the fixed cell size, or a value of 0 or smaller when no fixed cell size is used
    double getFixedCellSize();

    /// Returns the number of top-level columns, from the first one, which stay fixed while scrolled.
    ///
    /// @return the fixed column count
    int getFixedColumnCount();

    /// Returns the number of leading visible leaf columns which stay fixed while scrolled, as a nested column is fixed
    /// with all its children.
    ///
    /// @return the fixed leaf column count
    default int getFixedLeafColumnCount() {
        int fixedColumnCount = getFixedColumnCount();
        int fixedLeafColumnCount = 0;
        TableColumnBase<S, ?> previousTopMostColumn = null;
        for (TableColumnBase<S, ?> column : getVisibleLeafColumns()) {
            TableColumnBase<S, ?> topMostColumn = column;
            while (topMostColumn.getParentColumn() != null) {
                topMostColumn = topMostColumn.getParentColumn();
            }
            if (topMostColumn != previousTopMostColumn) {
                if (fixedColumnCount-- <= 0) {
                    break;
                }
                previousTopMostColumn = topMostColumn;
            }
            fixedLeafColumnCount++;
        }
        return fixedLeafColumnCount;
    }

    /// Returns the focus model of this table.
    ///
    /// @return the focus model
    TableFocusModel<S, ?> getFocusModel();

    /// Returns the column of the focused cell.
    ///
    /// @return the column of the focused cell, or null when only a row or nothing is focused
    TableColumnBase<S, ?> getFocusedColumn();

    /// Returns the current value of the horizontal scroll bar of the given table.
    ///
    /// @param table
    ///         the table
    /// @return the horizontal scroll bar value, or 0, when the table has no skin
    static double getHBarValue(ExtendedTable<?> table) {
        return table.getProperties().get(ExtendedTableSkin.HBAR_VALUE) instanceof DoubleSupplier supplier
                ? supplier.getAsDouble() : 0;
    }

    /// Returns a list of all buttons that should be shown in the table header.
    ///
    /// @return a list containing all buttons currently in the table header, and allowing for further buttons to be
    /// added or removed
    ObservableList<Node> getHeaderButtons();

    /// Returns the text that is currently set in the header.
    ///
    /// @return the text that is currently set in the header
    String getHeaderText();

    /// Returns the items currently shown, which are a subset of the [backing items][#getBackingItems()] while filtered.
    ///
    /// @return the items currently shown
    ObservableList<S> getItems();

    /// Returns the properties of this table.
    ///
    /// @return the properties
    ObservableMap<Object, Object> getProperties();

    /// Returns the selection model of this table.
    ///
    /// @return the selection model
    TableSelectionModel<S> getSelectionModel();

    /// Returns the visible leaf columns of this table.
    ///
    /// @return the visible leaf columns
    ObservableList<? extends TableColumnBase<S, ?>> getVisibleLeafColumns();

    /// Returns the header text property.
    ///
    /// @return the header text property
    StringProperty headerTextProperty();

    /// Returns true, when the table is editable.
    ///
    /// @return true, when the table is editable
    boolean isEditable();

    /// Returns true, when the table is considered to be in editing mode.
    ///
    /// @return true, when the table is considered to be in editing mode
    boolean isEditing();

    /// Returns true, when this table is considered filtered, false otherwise.
    ///
    /// @return true, when this table is considered filtered, false otherwise
    boolean isFiltered();

    /// Returns true, when the header is shown. False otherwise.
    ///
    /// @return true, when the header is shown, false otherwise.
    boolean isShowHeader();

    /// Returns whether this table is valid, see [#validProperty()].
    ///
    /// @return true, when this table is valid, false otherwise
    boolean isValid();

    /// Returns whether the given item is valid for every column.
    ///
    /// @param item
    ///         the item
    /// @return true, when valid or when the validation is disabled
    boolean isValid(S item);

    /// Returns whether the table validation is enabled.
    ///
    /// @return true, when the table validation is enabled, false otherwise
    boolean isValidationEnabled();

    /// Returns the items property.
    ///
    /// @return items property
    ObjectProperty<ObservableList<S>> itemsProperty();

    /// Returns the [EventType] of the pre commit event.
    ///
    /// @param <S>
    ///         the item type
    /// @return the [CommitEvent] [EventType]
    static <S> EventType<CommitEvent<S>> preCommitEvent() {
        return (EventType<CommitEvent<S>>) PRE_COMMIT_EVENT;
    }

    /// Forces the table to update what it is showing to the user.
    /// This is useful in cases where the underlying data source has changed
    /// in a way that is not observed by the table itself.
    void refresh();

    /// Requests every row with its cells to refresh itself.
    default void refreshCells() {
        getProperties().put(ExtendedTableSkin.REFRESH, true);
    }

    /// Refreshes the filter of all filterable columns.
    void refreshColumnFilters();

    /// Resets the filter of the given column, so only the filters of the remaining filtered columns are applied.
    ///
    /// @param column
    ///         the column whose filter is reset
    void resetFilter(FilterableColumn<S> column);

    /// Shows all backing items again, which drops all filters.
    void restoreBackingItems();

    /// Revalidates all items if the validation is enabled.
    void revalidate();

    /// Scrolls as little as possible, so that the cell at the given row and column is fully visible and exists right
    /// away, e.g. to edit it.
    ///
    /// @param row
    ///         the row index, or -1 to only scroll to the column
    /// @param column
    ///         the column, which must be a column of this table, or null to only scroll to the row
    void scrollIntoView(int row, TableColumnBase<S, ?> column);

    /// Sets, whether the table is currently considered to be in editing mode.
    ///
    /// @param isEditing
    ///         true, when the table is currently considered to be in editing mode
    void setEditing(boolean isEditing);

    /// Sets the number of top-level columns, from the first one, which stay fixed while scrolled.
    ///
    /// @param count
    ///         the fixed column count
    void setFixedColumnCount(int count);

    /// Sets the header text.
    ///
    /// @param headerText
    ///         the text should be set in the header
    void setHeaderText(String headerText);

    /// Sets the underlying data model (backing items) to a copy of the given items, which also drops all filters.
    ///
    /// @param backingItems
    ///         the underlying data model (backing items)
    void setItems(ObservableList<S> backingItems);

    /// Sets an event handler to the table which is fired right after the commit is performed.
    ///
    /// @param eventHandler
    ///         the [EventHandler]
    void setOnCommit(EventHandler<CommitEvent<S>> eventHandler);

    /// Sets an event handler to the table which is fired right before the commit is performed.
    ///
    /// @param eventHandler
    ///         the [EventHandler]
    void setOnPreCommit(EventHandler<CommitEvent<S>> eventHandler);

    /// Sets, whether the header should be shown or not.
    ///
    /// @param showHeader
    ///         true, when the header should be shown, false otherwise
    void setShowHeader(boolean showHeader);

    /// Sets the validation enabled flag.
    ///
    /// @param validationEnabled
    ///         the validation enabled flag
    void setValidationEnabled(boolean validationEnabled);

    /// Returns the show header property.
    ///
    /// @return the show header property
    BooleanProperty showHeaderProperty();

    /// Returns the valid property, which tells whether this table is valid or not.
    /// It is specified by the column validators if the validation is enabled. Filtered out items are not validated.
    ///
    /// @return the valid property
    ReadOnlyBooleanProperty validProperty();

    /// Returns the validation enabled property, which tells whether the table validation is enabled or not.
    ///
    /// @return the validation enabled property
    BooleanProperty validationEnabledProperty();
}
