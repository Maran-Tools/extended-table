package tools.maran.extendedtable;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import javafx.collections.FXCollections;
import javafx.scene.control.TreeItem;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.maran.extendedtable.data.Row;
import tools.maran.extendedtable.tableview.ExtendedTableView;
import tools.maran.extendedtable.tableview.column.StringTableColumn;
import tools.maran.extendedtable.treetableview.ExtendedTreeTableView;
import tools.maran.extendedtable.treetableview.column.StringTreeTableColumn;

/// Tests the validation of the [ExtendedTableView] and [ExtendedTreeTableView].
///
/// @author Marius Hanl
class ValidationTest extends JavaFxTest {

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

    @DisplayName("A replaced invalid item does not keep the table invalid after a revalidation")
    @Test
    void testReplacedInvalidItemIsNotValidatedAnymore() {
        runOnFxThread(() -> {
            StringTableColumn<Row> column = new StringTableColumn<>();
            column.setReadFunction(Row::second);
            column.setValidator(ValidationTest::isNotBlank);

            ExtendedTableView<Row> table = new ExtendedTableView<>(
                    FXCollections.observableArrayList(new Row(null, "A", null), new Row(null, "", null)));
            table.getColumns().add(column);
            table.setValidationEnabled(true);
            assertFalse(table.isValid());

            table.getItems().setAll(new Row(null, "A", null), new Row(null, "B", null));
            table.revalidate();

            assertTrue(table.isValid());
        });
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

    private static boolean isNotBlank(String value) {
        return value != null && !value.isBlank();
    }
}
