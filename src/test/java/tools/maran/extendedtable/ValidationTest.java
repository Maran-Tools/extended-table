package tools.maran.extendedtable;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import javafx.beans.Observable;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.css.PseudoClass;
import javafx.scene.control.Cell;
import javafx.scene.control.Control;
import javafx.scene.control.TableColumnBase;
import javafx.scene.control.TreeItem;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import tools.maran.extendedtable.data.FilterTableFixture;
import tools.maran.extendedtable.data.Row;
import tools.maran.extendedtable.data.TableType;
import tools.maran.extendedtable.data.ValueRow;
import tools.maran.extendedtable.table.common.ExtendedTable;
import tools.maran.extendedtable.tableview.ExtendedTableView;
import tools.maran.extendedtable.tableview.column.StringTableColumn;
import tools.maran.extendedtable.treetableview.ExtendedTreeTableView;
import tools.maran.extendedtable.treetableview.column.StringTreeTableColumn;

/// Tests the validation of the [ExtendedTableView] and [ExtendedTreeTableView].
///
/// @author Marius Hanl
class ValidationTest extends ControlTest {

    @DisplayName("An added invalid item makes the table invalid and removing it valid again")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testAddedAndRemovedInvalidItem(TableType tableType) {
        runOnFxThread(() -> {
            FilterTableFixture fixture = createValidatedFixture(tableType, new Row("1", "A", "1"));
            Row invalidRow = new Row("2", "", "2");

            fixture.addBackingRow(1, invalidRow);
            assertFalse(fixture.isValid());

            fixture.removeBackingRow(invalidRow);
            assertTrue(fixture.isValid());
        });
    }

    @DisplayName("An invalid child added to a tree item makes the tree table invalid")
    @Test
    void testAddedInvalidChildMakesTableInvalid() {
        runOnFxThread(() -> {
            TreeItem<Row> parent = new TreeItem<>(new Row(null, "A", null));
            ExtendedTreeTableView<Row> table = createValidatedTreeTable(parent);
            assertTrue(table.isValid());

            parent.getChildren().add(new TreeItem<>(new Row(null, "", null)));

            assertFalse(table.isValid());
        });
    }

    @DisplayName("A bound items property is validated, including its changes")
    @Test
    void testBoundItemsAreValidated() {
        runOnFxThread(() -> {
            ExtendedTableView<Row> table = createValidatedTable(new Row(null, "", null));
            assertFalse(table.isValid());

            ObservableList<Row> boundItems = FXCollections.observableArrayList(new Row(null, "A", null));
            table.itemsProperty().bind(new SimpleObjectProperty<>(boundItems));
            assertTrue(table.isValid());

            Row invalidRow = new Row(null, "", null);
            boundItems.add(invalidRow);
            assertFalse(table.isValid());

            boundItems.remove(invalidRow);
            assertTrue(table.isValid());
        });
    }

    @DisplayName("The own items bound to the items property are validated")
    @Test
    void testBoundOwnItemsAreValidated() {
        runOnFxThread(() -> {
            ExtendedTableView<Row> table = createValidatedTable(new Row(null, "A", null));
            ObservableList<Row> items = table.getItems();
            table.itemsProperty().bind(new SimpleObjectProperty<>(items));

            items.add(new Row(null, "", null));

            assertFalse(table.isValid());
        });
    }

    @DisplayName("Committing a value revalidates the item")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testCommitRevalidatesItem(TableType tableType) {
        runOnFxThread(() -> {
            FilterTableFixture fixture = createValidatedFixture(tableType, new Row("1", "A", "1"));
            assertTrue(fixture.isValid());

            fixture.commitValue(0, 1, "");
            assertFalse(fixture.isValid());

            fixture.commitValue(0, 1, "B");
            assertTrue(fixture.isValid());
        });
    }

    @DisplayName("Committing a value revalidates an item whose hash code changes with it")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testCommitRevalidatesItemWithChangedHashCode(TableType tableType) {
        runOnFxThread(() -> {
            FilterTableFixture fixture = createValidatedFixture(tableType, new ValueRow("1", "A", "1"));

            fixture.commitValue(0, 1, "");
            assertFalse(fixture.isValid());

            fixture.commitValue(0, 1, "B");
            assertTrue(fixture.isValid());
        });
    }

    @DisplayName("Committing an invalid value keeps the table valid, when the commit removes the item")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testCommitWhichRemovesTheItemKeepsTableValid(TableType tableType) {
        runOnFxThread(() -> {
            FilterTableFixture fixture = createValidatedFixture(tableType, new Row("1", "A", "1"));
            ((ExtendedTable<?>) fixture.getTable()).setOnPreCommit(
                    _ -> fixture.removeBackingRow(fixture.getBackingRows().getFirst()));

            fixture.commitValue(0, 1, "");

            assertTrue(fixture.isValid());
        });
    }

    @DisplayName("Committing an invalid value keeps the table valid, when the commit replaces the item by an equal one")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testCommitWhichReplacesTheItemKeepsTableValid(TableType tableType) {
        runOnFxThread(() -> {
            FilterTableFixture fixture = createValidatedFixture(tableType, new IdRow("1", "A"));
            ((ExtendedTable<?>) fixture.getTable()).setOnPreCommit(_ -> {
                fixture.removeBackingRow(fixture.getBackingRows().getFirst());
                fixture.addBackingRow(0, new IdRow("1", "A"));
            });

            fixture.commitValue(0, 1, "");

            assertTrue(fixture.isValid());
        });
    }

    @DisplayName("Filtering out an invalid item makes the table valid")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testFilteredOutInvalidItemMakesTableValid(TableType tableType) {
        runOnFxThread(() -> {
            Row validRow = new Row("1", "A", "1");
            FilterTableFixture fixture = createValidatedFixture(tableType, validRow, new Row("2", "", "2"));
            assertFalse(fixture.isValid());

            fixture.filter(0, List.of(validRow));

            assertTrue(fixture.isValid());
        });
    }

    @DisplayName("An invalid cell is also marked as invalid, when it can not be edited")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testInvalidCellIsMarkedWhenItCanNotBeEdited(TableType tableType) {
        runOnFxThread(() -> {
            FilterTableFixture fixture = createValidatedFixture(tableType, new Row("1", "", "1"));
            Control table = (Control) fixture.getTable();
            tableType.setEditable(table, false);
            showInStage(table, 400, 300);

            assertTrue(isMarkedAsInvalid(tableType, table, 0, ((ExtendedTable<?>) table).getColumns().get(1)));
        });
    }

    @DisplayName("An invalid column removed and added again marks its cells by its current validator")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testInvalidColumnAddedAgainMarksItsCells(TableType tableType) {
        runOnFxThread(() -> {
            FilterTableFixture fixture = createValidatedFixture(tableType, new Row("1", "A", "1"));
            Control table = (Control) fixture.getTable();
            tableType.setEditable(table, true);
            showInStage(table, 400, 300);
            TableColumnBase<?, ?>[] columns = ((ExtendedTable<?>) table).getColumns()
                    .toArray(TableColumnBase<?, ?>[]::new);
            assertFalse(isMarkedAsInvalid(tableType, table, 0, columns[1]));

            fixture.enableValidation(1, _ -> false);
            fixture.removeColumn(1);
            table.layout();
            tableType.setColumns(table, columns);
            table.layout();

            assertTrue(isMarkedAsInvalid(tableType, table, 0, columns[1]));
        });
    }

    @DisplayName("An item is invalid while one of its cells is invalid")
    @Test
    void testItemIsInvalidWhileOneOfItsCellsIsInvalid() {
        runOnFxThread(() -> {
            Row validRow = new Row("1", "A", "1");
            Row invalidRow = new Row("2", "", "2");
            FilterTableFixture fixture = createValidatedFixture(TableType.TABLE_VIEW, validRow, invalidRow);
            ExtendedTableView<Row> table = (ExtendedTableView<Row>) fixture.getTable();
            assertTrue(table.isValid(validRow));
            assertFalse(table.isValid(invalidRow));

            fixture.commitValue(1, 1, "B");

            assertTrue(table.isValid(invalidRow));
        });
    }

    @DisplayName("Items added after a column was added to a validated table are validated by it")
    @Test
    void testItemsAddedAfterAColumnWasAddedAreValidatedByIt() {
        runOnFxThread(() -> {
            StringTableColumn<Row> column = new StringTableColumn<>();
            column.setReadFunction(Row::second);
            column.setValidator(ValidationTest::isNotBlank);
            ExtendedTableView<Row> table = new ExtendedTableView<>(
                    FXCollections.observableArrayList(new Row(null, "A", null)));
            table.setValidationEnabled(true);

            table.getColumns().add(column);
            table.getBackingItems().add(new Row(null, "", null));

            assertFalse(table.isValid());
        });
    }

    @DisplayName("An invalid child moved within a tree item keeps the tree table invalid")
    @Test
    void testMovedInvalidChildKeepsTableInvalid() {
        runOnFxThread(() -> {
            TreeItem<Row> invalidChild = new TreeItem<>(new Row(null, "", null));
            TreeItem<Row> validChild = new TreeItem<>(new Row(null, "A1", null));
            TreeItem<Row> parent = new TreeItem<>(new Row(null, "A", null));
            parent.getChildren().addAll(List.of(invalidChild, validChild));
            ExtendedTreeTableView<Row> table = createValidatedTreeTable(parent);
            assertFalse(table.isValid());

            parent.getChildren().setAll(List.of(validChild, invalidChild));

            assertFalse(table.isValid());
        });
    }

    @DisplayName("Null items make the table valid")
    @Test
    void testNullItemsMakeTableValid() {
        runOnFxThread(() -> {
            StringTableColumn<Row> column = new StringTableColumn<>();
            column.setReadFunction(Row::second);
            column.setValidator(ValidationTest::isNotBlank);

            ExtendedTableView<Row> table = new ExtendedTableView<>(
                    FXCollections.observableArrayList(new Row(null, "", null)));
            table.getColumns().add(column);
            table.setValidationEnabled(true);
            assertFalse(table.isValid());

            table.setItems(null);
            assertTrue(table.isValid());

            table.setValidationEnabled(false);
            table.setValidationEnabled(true);
            assertTrue(table.isValid());
        });
    }

    @DisplayName("Only the invalid cell is marked as invalid, until a valid value is committed")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testOnlyTheInvalidCellIsMarkedAsInvalid(TableType tableType) {
        runOnFxThread(() -> {
            FilterTableFixture fixture = createValidatedFixture(tableType, new Row("1", "A", "1"),
                    new Row("2", "", "2"));
            Control table = (Control) fixture.getTable();
            tableType.setEditable(table, true);
            showInStage(table, 400, 300);
            List<? extends TableColumnBase<?, ?>> columns = ((ExtendedTable<?>) table).getColumns();

            assertTrue(isMarkedAsInvalid(tableType, table, 1, columns.get(1)));
            assertFalse(isMarkedAsInvalid(tableType, table, 1, columns.get(0)));
            assertFalse(isMarkedAsInvalid(tableType, table, 0, columns.get(1)));

            @SuppressWarnings("unchecked")
            Cell<String> invalidCell = (Cell<String>) tableType.getCell(table, 1, columns.get(1));
            invalidCell.startEdit();
            invalidCell.commitEdit("B");
            assertFalse(isMarkedAsInvalid(tableType, table, 1, columns.get(1)));
        });
    }

    @DisplayName("A child with an invalid descendant removed from a tree item makes the tree table valid")
    @Test
    void testRemovedInvalidDescendantMakesTableValid() {
        runOnFxThread(() -> {
            TreeItem<Row> child = new TreeItem<>(new Row(null, "A1", null));
            child.getChildren().add(new TreeItem<>(new Row(null, "", null)));
            TreeItem<Row> parent = new TreeItem<>(new Row(null, "A", null));
            parent.getChildren().add(child);
            ExtendedTreeTableView<Row> table = createValidatedTreeTable(parent);
            assertFalse(table.isValid());

            parent.getChildren().clear();

            assertTrue(table.isValid());
        });
    }

    @DisplayName("A replaced invalid child does not keep the tree table invalid after a revalidation")
    @Test
    void testReplacedInvalidChildIsNotValidatedAnymore() {
        runOnFxThread(() -> {
            TreeItem<Row> parent = new TreeItem<>(new Row(null, "A", null));
            parent.getChildren().add(new TreeItem<>(new Row(null, "", null)));
            ExtendedTreeTableView<Row> table = createValidatedTreeTable(parent);
            assertFalse(table.isValid());

            parent.getChildren().setAll(List.of(new TreeItem<>(new Row(null, "A1", null))));
            table.revalidate();

            assertTrue(table.isValid());
        });
    }

    @DisplayName("Replacing the value of a tree item revalidates it")
    @Test
    void testReplacedValueRevalidatesTreeItem() {
        runOnFxThread(() -> {
            TreeItem<Row> child = new TreeItem<>(new Row(null, "A1", null));
            TreeItem<Row> parent = new TreeItem<>(new Row(null, "A", null));
            parent.getChildren().add(child);
            ExtendedTreeTableView<Row> table = createValidatedTreeTable(parent);
            assertTrue(table.isValid());

            child.setValue(new Row(null, "", null));
            assertFalse(table.isValid());

            child.setValue(new Row(null, "B", null));
            assertTrue(table.isValid());
        });
    }

    @DisplayName("Revalidating after a validator change updates the invalid marks of the cells")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testRevalidatingAfterAValidatorChangeUpdatesTheInvalidMarks(TableType tableType) {
        runOnFxThread(() -> {
            FilterTableFixture fixture = createValidatedFixture(tableType, new Row("1", "", "1"));
            Control table = (Control) fixture.getTable();
            tableType.setEditable(table, true);
            showInStage(table, 400, 300);
            TableColumnBase<?, ?> column = ((ExtendedTable<?>) table).getColumns().get(1);
            assertTrue(isMarkedAsInvalid(tableType, table, 0, column));

            fixture.enableValidation(1, _ -> true);
            ((ExtendedTable<?>) table).revalidate();

            assertFalse(isMarkedAsInvalid(tableType, table, 0, column));
        });
    }

    @DisplayName("Setting the own items again after unbinding validates them")
    @Test
    void testSettingTheOwnItemsAgainAfterUnbindingValidatesThem() {
        runOnFxThread(() -> {
            ExtendedTableView<Row> table = createValidatedTable(new Row(null, "A", null));
            ObservableList<Row> items = table.getItems();
            table.itemsProperty().bind(new SimpleObjectProperty<>(
                    FXCollections.observableArrayList(new Row(null, "", null))));

            table.itemsProperty().unbind();
            table.setItems(items);
            assertTrue(table.isValid());

            items.add(new Row(null, "", null));
            assertFalse(table.isValid());
        });
    }

    @DisplayName("Setting valid items after unbinding invalid items makes the table valid")
    @Test
    void testSettingValidItemsAfterUnbindingMakesTableValid() {
        runOnFxThread(() -> {
            ExtendedTableView<Row> table = createValidatedTable(new Row(null, "A", null));
            table.itemsProperty().bind(new SimpleObjectProperty<>(
                    FXCollections.observableArrayList(new Row(null, "", null))));
            assertFalse(table.isValid());

            table.itemsProperty().unbind();
            table.setItems(FXCollections.observableArrayList(new Row(null, "B", null)));

            assertTrue(table.isValid());
        });
    }

    @DisplayName("A tree item is invalid while one of its cells is invalid, independent of its children")
    @Test
    void testTreeItemIsInvalidWhileOneOfItsCellsIsInvalid() {
        runOnFxThread(() -> {
            TreeItem<Row> invalidChild = new TreeItem<>(new Row(null, "", null));
            TreeItem<Row> parent = new TreeItem<>(new Row(null, "A", null));
            parent.getChildren().add(invalidChild);
            ExtendedTreeTableView<Row> table = createValidatedTreeTable(parent);
            assertTrue(table.isValid(parent));
            assertFalse(table.isValid(invalidChild));

            invalidChild.setValue(new Row(null, "B", null));

            assertTrue(table.isValid(invalidChild));
        });
    }

    @DisplayName("An updated item of a list with an extractor is revalidated")
    @Test
    void testUpdatedItemIsRevalidated() {
        runOnFxThread(() -> {
            StringTableColumn<StringProperty> column = new StringTableColumn<>();
            column.setReadFunction(StringProperty::get);
            column.setValidator(ValidationTest::isNotBlank);

            StringProperty value = new SimpleStringProperty("A");
            ObservableList<StringProperty> items = FXCollections.observableArrayList(
                    item -> new Observable[] {item});
            items.add(value);
            ExtendedTableView<StringProperty> table = new ExtendedTableView<>(items);
            table.getColumns().add(column);
            table.setValidationEnabled(true);
            assertTrue(table.isValid());

            value.set("");
            assertFalse(table.isValid());

            value.set("B");
            assertTrue(table.isValid());
        });
    }

    private static FilterTableFixture createValidatedFixture(TableType tableType, Row... rows) {
        FilterTableFixture fixture = tableType.createFixture();
        fixture.setRows(List.of(rows));
        fixture.enableValidation(1, ValidationTest::isNotBlank);
        return fixture;
    }

    private static ExtendedTableView<Row> createValidatedTable(Row... rows) {
        return (ExtendedTableView<Row>) createValidatedFixture(TableType.TABLE_VIEW, rows).getTable();
    }

    private static ExtendedTreeTableView<Row> createValidatedTreeTable(TreeItem<Row> item) {
        StringTreeTableColumn<Row> column = new StringTreeTableColumn<>();
        column.setReadFunction(Row::second);
        column.setValidator(ValidationTest::isNotBlank);

        ExtendedTreeTableView<Row> table = new ExtendedTreeTableView<>();
        table.getColumns().add(column);
        table.setItems(FXCollections.observableArrayList(List.of(item)));
        table.setValidationEnabled(true);
        return table;
    }

    private static boolean isMarkedAsInvalid(TableType tableType, Control table, int row,
            TableColumnBase<?, ?> column) {
        return tableType.getCell(table, row, column).getPseudoClassStates()
                .contains(PseudoClass.getPseudoClass("invalid"));
    }

    private static boolean isNotBlank(String value) {
        return value != null && !value.isBlank();
    }

    /// A row which is equal to any other one with the same first value.
    private static final class IdRow extends Row {

        IdRow(String id, String second) {
            super(id, second, null);
        }

        @Override
        public boolean equals(Object obj) {
            return obj instanceof IdRow row && first().equals(row.first());
        }

        @Override
        public int hashCode() {
            return first().hashCode();
        }
    }
}
