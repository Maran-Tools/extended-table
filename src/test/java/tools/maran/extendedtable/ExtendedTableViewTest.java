package tools.maran.extendedtable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import javafx.beans.Observable;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.IndexedCell;
import javafx.scene.control.Label;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.maran.extendedtable.data.Row;
import tools.maran.extendedtable.data.TableType;
import tools.maran.extendedtable.tableview.ExtendedTableView;
import tools.maran.extendedtable.tableview.column.StringTableColumn;

/// Tests the [ExtendedTableView].
///
/// @author Marius Hanl
class ExtendedTableViewTest extends ControlTest {

    private final Row rowA = new Row("A", "1", "T8");
    private final Row rowB = new Row("B", "2", "T9");

    @DisplayName("Binding the items shows them as they are, without an error")
    @Test
    void testBindingTheItemsShowsThemAsTheyAre() {
        runOnFxThread(() -> {
            ExtendedTableView<Row> table = new ExtendedTableView<>();
            ObservableList<Row> rows = FXCollections.observableArrayList(rowA);

            table.itemsProperty().bind(new SimpleObjectProperty<>(rows));

            assertSame(rows, table.getItems());
        });
    }

    @DisplayName("The cell size provider sets the height of every row, also when it is replaced")
    @Test
    void testCellSizeProviderSetsTheHeightOfEveryRow() {
        runOnFxThread(() -> {
            ExtendedTableView<Row> table = createTable();
            table.setCellSizeProvider(row -> row == rowA ? 40 : 60);
            showInStage(table, 400, 300);
            assertEquals(40, getCell(table, 0, 0).getHeight());
            assertEquals(60, getCell(table, 1, 0).getHeight());

            table.setCellSizeProvider(_ -> 50);
            table.layout();
            assertEquals(50, getCell(table, 0, 0).getHeight());
        });
    }

    @DisplayName("Changing the backing items never changes bound items")
    @Test
    void testChangingTheBackingItemsNeverChangesBoundItems() {
        runOnFxThread(() -> {
            ExtendedTableView<Row> table = new ExtendedTableView<>();
            ObservableList<Row> rows = FXCollections.unmodifiableObservableList(FXCollections.observableArrayList(rowA));
            table.itemsProperty().bind(new SimpleObjectProperty<>(rows));

            table.getBackingItems().add(rowB);

            assertEquals(List.of(rowA), rows);
        });
    }

    @DisplayName("A column of bound items, also null ones, can not be filtered")
    @Test
    void testColumnOfBoundItemsCanNotBeFiltered() {
        runOnFxThread(() -> {
            StringTableColumn<Row> column = new StringTableColumn<>();
            column.setReadFunction(Row::first);
            ExtendedTableView<Row> table = new ExtendedTableView<>();
            table.getColumns().add(column);
            assertNotNull(column.getFilterPopup());
            assertFalse(column.isFilteringDisabled());
            SimpleObjectProperty<ObservableList<Row>> rows = new SimpleObjectProperty<>(
                    FXCollections.observableArrayList(rowA));

            table.itemsProperty().bind(rows);
            assertTrue(column.isFilteringDisabled());

            rows.set(null);
            assertEquals(List.of(), column.getFilterPopup().getItems());
        });
    }

    @DisplayName("The filter popup of the default factory uses the fixed cell size of the table of its column")
    @Test
    void testFilterPopupOfTheDefaultFactoryUsesTheFixedCellSize() {
        runOnFxThread(() -> {
            StringTableColumn<Row> column = new StringTableColumn<>();
            column.setReadFunction(Row::first);
            assertNull(column.getFilterPopup());

            ExtendedTableView<Row> table = new ExtendedTableView<>(FXCollections.observableArrayList(rowA));
            table.getColumns().add(column);
            table.setFixedCellSize(30);
            assertEquals(30, column.getFilterPopup().getFixedCellSize());

            ExtendedTableView<Row> otherTable = new ExtendedTableView<>(FXCollections.observableArrayList(rowB));
            otherTable.setFixedCellSize(40);
            table.getColumns().remove(column);
            otherTable.getColumns().add(column);
            assertEquals(40, column.getFilterPopup().getFixedCellSize());
        });
    }

    @DisplayName("Filtering never modifies or replaces the set items, which may be unmodifiable")
    @Test
    void testFilteringNeverModifiesOrReplacesTheSetItems() {
        runOnFxThread(() -> {
            StringTableColumn<Row> column = new StringTableColumn<>();
            column.setReadFunction(Row::first);
            ExtendedTableView<Row> table = new ExtendedTableView<>();
            table.getColumns().add(column);

            ObservableList<Row> rows = FXCollections.unmodifiableObservableList(
                    FXCollections.observableArrayList(rowA, rowB));
            table.setItems(rows);
            ObservableList<Row> items = table.getItems();

            table.filter(column, List.of(rowA));
            assertEquals(List.of(rowA), table.getItems());

            table.restoreBackingItems();
            assertEquals(List.of(rowA, rowB), table.getItems());

            assertSame(items, table.getItems());
            assertEquals(List.of(rowA, rowB), rows);
        });
    }

    @DisplayName("The header counts bound items as all items")
    @Test
    void testHeaderCountsBoundItemsAsAllItems() {
        runOnFxThread(() -> {
            ExtendedTableView<Row> table = new ExtendedTableView<>();
            ObservableList<Row> rows = FXCollections.observableArrayList(rowA);
            table.itemsProperty().bind(new SimpleObjectProperty<>(rows));
            showInStage(table, 400, 300);
            Label label = (Label) table.lookup(".header > .label");
            assertEquals("(1/1)", label.getText());

            rows.add(rowB);
            assertEquals("(2/2)", label.getText());
        });
    }

    @DisplayName("Refreshing a column refreshes only its cells")
    @Test
    void testRefreshingAColumnRefreshesOnlyItsCells() {
        runOnFxThread(() -> {
            ExtendedTableView<Row> table = createTable();
            showInStage(table, 400, 300);

            rowA.setFirst("X");
            rowA.setSecond("Y");
            table.refreshColumn(table.getColumns().getFirst());
            table.layout();

            assertEquals("X", getCell(table, 0, 0).getText());
            assertEquals("1", getCell(table, 0, 1).getText());
        });
    }

    @DisplayName("Setting items copies them without notifying a change listener, as the own items stay the value")
    @Test
    void testSettingItemsCopiesThemWithoutNotifyingAChangeListener() {
        runOnFxThread(() -> {
            ExtendedTableView<Row> table = new ExtendedTableView<>();
            ObservableList<Row> items = table.getItems();
            List<ObservableList<Row>> newValues = new ArrayList<>();
            table.itemsProperty().addListener((_, _, newValue) -> newValues.add(newValue));

            table.setItems(FXCollections.observableArrayList(rowA, rowB));

            assertEquals(List.of(), newValues);
            assertSame(items, table.getItems());
            assertEquals(List.of(rowA, rowB), items);
        });
    }

    @DisplayName("An updated item of a bound list with an extractor refreshes its cell")
    @Test
    void testUpdatedItemOfABoundListRefreshesItsCell() {
        runOnFxThread(() -> {
            StringProperty value = new SimpleStringProperty("A");
            ExtendedTableView<StringProperty> table = createValidatedStringPropertyTable();
            table.itemsProperty().bind(new SimpleObjectProperty<>(createExtractorList(value)));
            showInStage(table, 200, 200);

            value.set("B");
            table.layout();

            assertEquals("B", TableType.TABLE_VIEW.getCell(table, 0, table.getColumns().getFirst()).getText());
        });
    }

    @DisplayName("An updated item of a set list with an extractor refreshes its cell")
    @Test
    void testUpdatedItemOfASetListRefreshesItsCell() {
        runOnFxThread(() -> {
            StringProperty value = new SimpleStringProperty("A");
            ExtendedTableView<StringProperty> table = createValidatedStringPropertyTable();
            table.setItems(createExtractorList(value));
            showInStage(table, 200, 200);

            value.set("B");
            table.layout();

            assertEquals("B", TableType.TABLE_VIEW.getCell(table, 0, table.getColumns().getFirst()).getText());
        });
    }

    private static ObservableList<StringProperty> createExtractorList(StringProperty value) {
        ObservableList<StringProperty> items = FXCollections.observableArrayList(item -> new Observable[] {item});
        items.add(value);
        return items;
    }

    /// Creates a table with both rows and a column for their first and second value.
    private ExtendedTableView<Row> createTable() {
        StringTableColumn<Row> firstColumn = new StringTableColumn<>();
        firstColumn.setReadFunction(Row::first);
        StringTableColumn<Row> secondColumn = new StringTableColumn<>();
        secondColumn.setReadFunction(Row::second);
        ExtendedTableView<Row> table = new ExtendedTableView<>(FXCollections.observableArrayList(rowA, rowB));
        table.getColumns().addAll(List.of(firstColumn, secondColumn));
        return table;
    }

    private static ExtendedTableView<StringProperty> createValidatedStringPropertyTable() {
        StringTableColumn<StringProperty> column = new StringTableColumn<>();
        column.setReadFunction(StringProperty::get);
        ExtendedTableView<StringProperty> table = new ExtendedTableView<>();
        table.getColumns().add(column);
        table.setValidationEnabled(true);
        return table;
    }

    private static IndexedCell<?> getCell(ExtendedTableView<?> table, int row, int column) {
        return TableType.TABLE_VIEW.getCell(table, row, table.getColumns().get(column));
    }
}
