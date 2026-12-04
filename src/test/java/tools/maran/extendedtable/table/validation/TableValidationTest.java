package tools.maran.extendedtable.table.validation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import javafx.beans.Observable;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.maran.extendedtable.ControlTest;
import tools.maran.extendedtable.tableview.ExtendedTableView;
import tools.maran.extendedtable.tableview.column.StringTableColumn;

/// Tests the [TableValidation] with its own shown items, independent of the items of the table.
///
/// @author Marius Hanl
class TableValidationTest extends ControlTest {

    private final ObservableList<Item> shownItems = FXCollections.observableArrayList(
            item -> new Observable[] {item.value});

    @DisplayName("Adding an invalid column makes it invalid and removing it makes it valid")
    @Test
    void testAddingAndRemovingAnInvalidColumnUpdatesValid() {
        runOnFxThread(() -> {
            shownItems.add(new Item(1, ""));
            StringTableColumn<Item> column = createColumn();
            ExtendedTableView<Item> table = new ExtendedTableView<>();
            TableValidation<Item> validation = createValidation(table);

            table.getColumns().add(column);
            assertFalse(validation.isValid());

            table.getColumns().remove(column);
            assertTrue(validation.isValid());
        });
    }

    @DisplayName("Disabling the validation makes it valid")
    @Test
    void testDisablingMakesValid() {
        runOnFxThread(() -> {
            shownItems.add(new Item(1, ""));
            TableValidation<Item> validation = createValidation();
            assertFalse(validation.isValid());

            validation.enabledProperty().set(false);

            assertTrue(validation.isValid());
        });
    }

    @DisplayName("Hiding an invalid nested column keeps it invalid, also after revalidating")
    @Test
    void testHidingAnInvalidNestedColumnKeepsInvalid() {
        runOnFxThread(() -> {
            shownItems.add(new Item(1, ""));
            StringTableColumn<Item> column = createColumn();
            StringTableColumn<Item> parentColumn = new StringTableColumn<>();
            parentColumn.getColumns().add(column);
            ExtendedTableView<Item> table = new ExtendedTableView<>();
            table.getColumns().add(parentColumn);
            TableValidation<Item> validation = createValidation(table);

            column.setVisible(false);
            validation.revalidate();

            assertFalse(validation.isValid());
        });
    }

    @DisplayName("An invalid item moved within the shown items keeps it invalid")
    @Test
    void testMovedInvalidItemKeepsInvalid() {
        runOnFxThread(() -> {
            Item invalidItem = new Item(1, "");
            Item validItem = new Item(2, "A");
            shownItems.addAll(invalidItem, validItem);
            TableValidation<Item> validation = createValidation();

            shownItems.setAll(List.of(validItem, invalidItem));

            assertFalse(validation.isValid());
        });
    }

    @DisplayName("Only an added column validates the items, reordered, hidden and remaining columns do not")
    @Test
    void testOnlyAnAddedColumnValidatesTheItems() {
        runOnFxThread(() -> {
            shownItems.add(new Item(1, ""));
            AtomicInteger validated = new AtomicInteger();
            StringTableColumn<Item> countingColumn = createColumn();
            countingColumn.setValidator(_ -> validated.incrementAndGet() == 0);
            StringTableColumn<Item> otherColumn = createColumn();
            ExtendedTableView<Item> table = new ExtendedTableView<>();
            table.getColumns().addAll(List.of(countingColumn, otherColumn));
            createValidation(table);
            assertEquals(1, validated.get());

            table.getColumns().setAll(List.of(otherColumn, countingColumn));
            countingColumn.setVisible(false);
            countingColumn.setVisible(true);
            table.getColumns().add(createColumn());
            table.getColumns().remove(otherColumn);

            assertEquals(1, validated.get());
        });
    }

    @DisplayName("Removing one of an invalid item contained multiple times keeps it invalid")
    @Test
    void testRemovingADuplicateInvalidItemKeepsInvalid() {
        runOnFxThread(() -> {
            Item invalidItem = new Item(1, "");
            shownItems.addAll(invalidItem, invalidItem);
            TableValidation<Item> validation = createValidation();

            shownItems.removeFirst();
            assertFalse(validation.isValid());

            shownItems.removeFirst();
            assertTrue(validation.isValid());
        });
    }

    @DisplayName("Removing a hidden invalid column makes it valid")
    @Test
    void testRemovingAHiddenInvalidColumnMakesValid() {
        runOnFxThread(() -> {
            shownItems.add(new Item(1, ""));
            StringTableColumn<Item> column = createColumn();
            column.setVisible(false);
            ExtendedTableView<Item> table = new ExtendedTableView<>();
            table.getColumns().addAll(List.of(new StringTableColumn<>(), column));
            TableValidation<Item> validation = createValidation(table);
            assertFalse(validation.isValid());

            table.getColumns().remove(column);

            assertTrue(validation.isValid());
        });
    }

    @DisplayName("Removing an invalid item makes it valid, even when an equal item is still shown")
    @Test
    void testRemovingAnInvalidItemWithAnEqualItemShownMakesValid() {
        runOnFxThread(() -> {
            Item invalidItem = new Item(1, "");
            shownItems.addAll(invalidItem, new Item(1, "A"));
            TableValidation<Item> validation = createValidation();

            shownItems.removeFirst();

            assertTrue(validation.isValid());
        });
    }

    @DisplayName("Removing one of two invalid columns keeps it invalid")
    @Test
    void testRemovingOneOfTwoInvalidColumnsKeepsInvalid() {
        runOnFxThread(() -> {
            Item item = new Item(1, "");
            shownItems.add(item);
            StringTableColumn<Item> column = createColumn();
            StringTableColumn<Item> removedColumn = createColumn();
            ExtendedTableView<Item> table = new ExtendedTableView<>();
            table.getColumns().addAll(List.of(column, removedColumn));
            TableValidation<Item> validation = createValidation(table);

            table.getColumns().remove(removedColumn);

            assertFalse(validation.isValid());
            assertFalse(validation.isValid(item, column));
            assertTrue(validation.isValid(item, removedColumn));
        });
    }

    @DisplayName("An updated item which is not shown is not validated, even when an equal item is shown")
    @Test
    void testUpdatedItemWhichIsNotShownIsNotValidated() {
        runOnFxThread(() -> {
            Item item = new Item(1, "A");
            ObservableList<Item> sourceItems = FXCollections.observableArrayList(i -> new Observable[] {i.value});
            sourceItems.add(item);
            shownItems.add(new Item(1, "B"));
            TableValidation<Item> validation = createValidation();
            sourceItems.addListener(validation::itemsChanged);

            item.value.set("");

            assertTrue(validation.isValid());
        });
    }

    @DisplayName("An updated shown item is revalidated")
    @Test
    void testUpdatedShownItemIsRevalidated() {
        runOnFxThread(() -> {
            Item item = new Item(1, "A");
            shownItems.add(item);
            TableValidation<Item> validation = createValidation();
            assertTrue(validation.isValid());

            item.value.set("");
            assertFalse(validation.isValid());

            item.value.set("B");
            assertTrue(validation.isValid());
        });
    }

    private static StringTableColumn<Item> createColumn() {
        StringTableColumn<Item> column = new StringTableColumn<>();
        column.setReadFunction(item -> item.value.get());
        column.setValidator(value -> !value.isBlank());
        return column;
    }

    private TableValidation<Item> createValidation(ExtendedTableView<Item> table) {
        TableValidation<Item> validation = new TableValidation<>(table, () -> shownItems);
        shownItems.addListener(validation::itemsChanged);
        validation.enabledProperty().set(true);
        return validation;
    }

    private TableValidation<Item> createValidation() {
        ExtendedTableView<Item> table = new ExtendedTableView<>();
        table.getColumns().add(createColumn());
        return createValidation(table);
    }

    /// An item which is equal to every item with the same id.
    private record Item(int id, StringProperty value) {

        Item(int id, String value) {
            this(id, new SimpleStringProperty(value));
        }

        @Override
        public boolean equals(Object obj) {
            return obj instanceof Item other && id == other.id;
        }

        @Override
        public int hashCode() {
            return Integer.hashCode(id);
        }
    }
}
