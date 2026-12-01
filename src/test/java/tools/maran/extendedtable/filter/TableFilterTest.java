package tools.maran.extendedtable.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;

import javafx.beans.binding.Bindings;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import tools.maran.extendedtable.ControlTest;
import tools.maran.extendedtable.data.TableType;
import tools.maran.extendedtable.data.TableType.ItemTable;
import tools.maran.extendedtable.table.common.ExtendedTable;

/// Tests [TableFilter] directly on every table.
///
/// @author Marius Hanl
class TableFilterTest extends ControlTest {

    @DisplayName("The backing items are created from the current items when first needed")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testBackingItemsAreCreatedFromTheCurrentItems(TableType tableType) {
        runOnFxThread(() -> backingItemsAreCreatedFromTheCurrentItems(tableType.createItemTable()));
    }

    @DisplayName("Changes of the items keep the backing items in sync while not filtered")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testItemChangesKeepBackingItemsInSync(TableType tableType) {
        runOnFxThread(() -> itemChangesKeepBackingItemsInSync(tableType.createItemTable()));
    }

    @DisplayName("Setting the backing items or the items of the table to the table keeps them")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testSettingTheBackingItemsOrTheItemsKeepsThem(TableType tableType) {
        runOnFxThread(() -> settingTheBackingItemsOrTheItemsKeepsThem(tableType.createItemTable()));
    }

    @DisplayName("Sorting a list bound to the backing items keeps the filtered out items hidden")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testSortingAListBoundToTheBackingItemsKeepsTheFilteredOutItemsHidden(TableType tableType) {
        runOnFxThread(() -> sortingAListBoundToTheBackingItemsKeepsTheFilteredOutItemsHidden(tableType.createItemTable()));
    }

    private static <T> void backingItemsAreCreatedFromTheCurrentItems(ItemTable<T> itemTable) {
        ExtendedTable<T> table = itemTable.table();
        Supplier<T> newItem = itemTable.newItemFactory();
        table.setItems(FXCollections.observableArrayList(newItems(newItem, 10)));
        table.getItems().remove(0, 3);
        table.getItems().addAll(newItems(newItem, 5));

        List<T> filteredItems = List.copyOf(table.getItems().subList(0, 4));
        table.filter(new KeyColumn<>(), filteredItems);

        assertEquals(12, table.getBackingItems().size());
        assertEquals(filteredItems, table.getItems());
    }

    private static <T> void itemChangesKeepBackingItemsInSync(ItemTable<T> itemTable) {
        ExtendedTable<T> table = itemTable.table();
        Supplier<T> newItem = itemTable.newItemFactory();
        table.setItems(FXCollections.observableArrayList(newItems(newItem, 10)));
        ObservableList<T> items = table.getItems();

        items.set(2, newItem.get());
        assertEquals(items, table.getBackingItems());

        items.removeAll(items.get(1), items.get(5), items.get(7));
        assertEquals(items, table.getBackingItems());

        FXCollections.sort(items, Comparator.comparingInt(System::identityHashCode));
        assertEquals(items, table.getBackingItems());

        items.setAll(newItems(newItem, 4));
        assertEquals(items, table.getBackingItems());
    }

    private static <T> List<T> newItems(Supplier<T> newItem, int count) {
        return Stream.generate(newItem).limit(count).toList();
    }

    private static <T> void settingTheBackingItemsOrTheItemsKeepsThem(ItemTable<T> itemTable) {
        ExtendedTable<T> table = itemTable.table();
        List<T> items = newItems(itemTable.newItemFactory(), 3);
        table.setItems(FXCollections.observableArrayList(items));
        table.filter(new KeyColumn<>(), items.subList(0, 1));

        table.setItems(table.getBackingItems());
        assertEquals(items, table.getItems());
        assertEquals(items, table.getBackingItems());

        table.setItems(table.getItems());
        assertEquals(items, table.getItems());
        assertEquals(items, table.getBackingItems());

        table.filter(new KeyColumn<>(), items.subList(0, 1));
        table.setItems(table.getItems());
        assertEquals(items.subList(0, 1), table.getItems());
        assertEquals(items, table.getBackingItems());
    }

    private static <T> void sortingAListBoundToTheBackingItemsKeepsTheFilteredOutItemsHidden(ItemTable<T> itemTable) {
        ExtendedTable<T> table = itemTable.table();
        List<T> items = newItems(itemTable.newItemFactory(), 4);
        ObservableList<T> source = FXCollections.observableArrayList(items);
        Bindings.bindContent(table.getBackingItems(), source);
        table.filter(new KeyColumn<>(), List.of(items.get(1), items.get(2)));

        source.sort(Comparator.comparingInt(items::indexOf).reversed());

        assertEquals(List.of(items.get(2), items.get(1)), table.getItems());
        assertEquals(items.reversed(), table.getBackingItems());
    }
}
