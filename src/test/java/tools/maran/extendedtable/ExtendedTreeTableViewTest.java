package tools.maran.extendedtable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.SnapshotParameters;
import javafx.scene.control.CheckBox;
import javafx.scene.control.IndexedCell;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.TreeItem;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.maran.extendedtable.data.Row;
import tools.maran.extendedtable.data.TableType;
import tools.maran.extendedtable.treetableview.ExtendedTreeTableView;
import tools.maran.extendedtable.treetableview.column.CheckBoxTreeTableColumn;
import tools.maran.extendedtable.treetableview.column.StringTreeTableColumn;
import tools.maran.extendedtable.treetableview.line.TreeLineDrawer;

/// Tests the [ExtendedTreeTableView].
///
/// @author Marius Hanl
class ExtendedTreeTableViewTest extends ControlTest {

    private ExtendedTreeTableView<Row> table;
    private StringTreeTableColumn<Row> column;

    private TreeItem<Row> itemA;
    private TreeItem<Row> itemA1;
    private TreeItem<Row> itemB;

    @BeforeEach
    void setUp() {
        runOnFxThread(() -> {
            itemA = new TreeItem<>(new Row("false", "A", null));
            itemA1 = new TreeItem<>(new Row("false", "A1", null));
            itemB = new TreeItem<>(new Row("false", "B", null));
            itemA.getChildren().add(itemA1);
            itemA.setExpanded(true);

            column = new StringTreeTableColumn<>();
            column.setReadFunction(Row::second);

            table = new ExtendedTreeTableView<>();
            table.getColumns().add(column);
            table.setItems(FXCollections.observableArrayList(List.of(itemA, itemB)));
        });
    }

    @DisplayName("All tree items contain the children of added items, but not the filtered out items")
    @Test
    void testAllTreeItemsContainChildrenButNotTheFilteredOutItems() {
        runOnFxThread(() -> {
            assertAllTreeItems(List.of(itemA, itemA1, itemB));

            table.filter(column, List.of(itemA));
            assertAllTreeItems(List.of(itemA, itemA1));

            table.restoreBackingItems();
            assertAllTreeItems(List.of(itemA, itemA1, itemB));
        });
    }

    @DisplayName("Changing the backing items while the items are bound changes the children of the root, which are shown")
    @Test
    void testChangingTheBackingItemsWhileTheItemsAreBoundChangesTheRootChildren() {
        runOnFxThread(() -> {
            ObservableList<TreeItem<Row>> items = FXCollections.unmodifiableObservableList(
                    FXCollections.observableArrayList(itemA));
            table.itemsProperty().bind(new SimpleObjectProperty<>(items));
            TreeItem<Row> itemC = new TreeItem<>(new Row("false", "C", null));

            table.getBackingItems().add(itemC);

            assertEquals(List.of(itemA, itemB, itemC), table.getRoot().getChildren());
            assertEquals(List.of(itemA), items);
        });
    }

    @DisplayName("The disclosure node stays in the fixed tree column when scrolled horizontally")
    @Test
    void testDisclosureNodeStaysInTheFixedTreeColumn() {
        runOnFxThread(() -> {
            StringTreeTableColumn<Row> treeColumn = createColumn(100);
            createColumn(500);
            table.setTreeColumn(treeColumn);
            table.setFixedColumnCount(2);
            showInStage(table, 300, 200);

            scrollToEnd();

            Node disclosureNode = lookupInRow(table, ".tree-disclosure-node", 0);
            IndexedCell<?> treeCell = TableType.TREE_TABLE_VIEW.getCell(table, 0, treeColumn);
            List<Node> children = disclosureNode.getParent().getChildrenUnmodifiable();
            assertTrue(disclosureNode.getLayoutX() >= treeCell.getLayoutX());
            assertTrue(disclosureNode.getLayoutX() < treeCell.getLayoutX() + treeCell.getWidth());
            assertTrue(children.indexOf(disclosureNode) > children.indexOf(treeCell));
        });
    }

    @DisplayName("Empty rows have no tree lines, so rows filled after hiding them show none")
    @Test
    void testEmptyRowsHaveNoTreeLines() {
        runOnFxThread(() -> {
            table.setShowTreeLines(true);
            showInStage(table, 300, 200);

            table.setShowTreeLines(false);
            for (int i = 0; i < 10; i++) {
                table.getItems().add(new TreeItem<>(new Row("false", "C" + i, null)));
            }
            table.layout();

            assertNull(table.lookup(".tree-line-drawer"));
        });
    }

    @DisplayName("The filter popup of the default factory uses the fixed cell size of the table of its column")
    @Test
    void testFilterPopupOfTheDefaultFactoryUsesTheFixedCellSize() {
        runOnFxThread(() -> {
            StringTreeTableColumn<Row> otherColumn = new StringTreeTableColumn<>();
            otherColumn.setReadFunction(Row::second);
            assertNull(otherColumn.getFilterPopup());

            table.getColumns().add(otherColumn);
            table.setFixedCellSize(30);
            assertEquals(30, otherColumn.getFilterPopup().getFixedCellSize());

            ExtendedTreeTableView<Row> otherTable = new ExtendedTreeTableView<>();
            otherTable.setFixedCellSize(40);
            table.getColumns().remove(otherColumn);
            otherTable.getColumns().add(otherColumn);
            assertEquals(40, otherColumn.getFilterPopup().getFixedCellSize());
        });
    }

    @DisplayName("Selecting the header checkbox selects all top level items, even when children are expanded")
    @Test
    void testHeaderCheckBoxSelectsAllTopLevelItems() {
        runOnFxThread(() -> {
            CheckBoxTreeTableColumn<Row> checkBoxColumn = new CheckBoxTreeTableColumn<>();
            checkBoxColumn.setReadFunction(row -> Boolean.valueOf(row.first()));
            checkBoxColumn.setWriteFunction((row, value) -> row.setFirst(value.toString()));
            table.getColumns().add(checkBoxColumn);

            TreeItem<Row> itemC = new TreeItem<>(new Row("false", "C", null));
            table.setItems(FXCollections.observableArrayList(List.of(itemA, itemB, itemC)));
            table.setEditable(true);

            CheckBox checkBox = (CheckBox) checkBoxColumn.getGraphic();
            itemA.getValue().setFirst("true");
            checkBoxColumn.refreshFilter();
            assertTrue(checkBox.isIndeterminate());

            checkBox.setSelected(false);
            checkBox.fire();

            assertEquals("true", itemA.getValue().first());
            assertEquals("false", itemA1.getValue().first());
            assertEquals("true", itemB.getValue().first());
            assertEquals("true", itemC.getValue().first());
            assertTrue(checkBox.isSelected());
        });
    }

    @DisplayName("Scrolling to an item scrolls to its row")
    @Test
    void testScrollToItem() {
        runOnFxThread(() -> {
            // The scroll is only performed once the table has a skin.
            showInStage(table, 400, 300);

            AtomicInteger scrolledRow = new AtomicInteger(-1);
            table.setOnScrollTo(event -> scrolledRow.set(event.getScrollTarget()));

            table.scrollTo(itemB.getValue());

            assertEquals(2, scrolledRow.get());
        });
    }

    @DisplayName("Setting a root while the items are bound keeps them and takes its children as backing items")
    @Test
    void testSettingARootWhileTheItemsAreBound() {
        runOnFxThread(() -> {
            ObservableList<TreeItem<Row>> items = FXCollections.observableArrayList(itemA);
            table.itemsProperty().bind(new SimpleObjectProperty<>(items));
            TreeItem<Row> root = new TreeItem<>();
            root.getChildren().add(itemB);

            table.setRoot(root);

            assertSame(items, table.getItems());
            assertEquals(List.of(itemB), table.getBackingItems());
        });
    }

    @DisplayName("Setting and restoring the items without a root keeps them as backing items")
    @Test
    void testSettingAndRestoringTheItemsWithoutARootKeepsThemAsBackingItems() {
        runOnFxThread(() -> {
            table.setRoot(null);

            table.setItems(FXCollections.observableArrayList(List.of(itemA, itemB)));
            table.restoreBackingItems();

            assertEquals(List.of(itemA, itemB), table.getBackingItems());
        });
    }

    @DisplayName("Showing and hiding the tree lines adds and removes them")
    @Test
    void testShowingAndHidingTheTreeLinesAddsAndRemovesThem() {
        runOnFxThread(() -> {
            showInStage(table, 300, 200);
            assertNull(table.lookup(".tree-line-drawer"));

            table.setShowTreeLines(true);
            table.layout();
            assertNotNull(table.lookup(".tree-line-drawer"));

            table.setShowTreeLines(false);
            table.layout();
            assertNull(table.lookup(".tree-line-drawer"));
        });
    }

    @DisplayName("The tree item graphic stays in the fixed tree column when scrolled horizontally")
    @ParameterizedTest
    @ValueSource(doubles = {-1, 24})
    void testTreeItemGraphicStaysInTheFixedTreeColumn(double fixedCellSize) {
        runOnFxThread(() -> {
            Rectangle graphic = new Rectangle(8, 8);
            itemA.setGraphic(graphic);
            createColumn(1000);
            table.setFixedCellSize(fixedCellSize);
            table.setFixedColumnCount(1);
            showInStage(table, 300, 200);
            IndexedCell<?> treeCell = TableType.TREE_TABLE_VIEW.getCell(table, 0, column);
            double offset = graphic.getLayoutX() - treeCell.getLayoutX();
            ScrollBar hbar = lookupScrollBar(table, Orientation.HORIZONTAL);

            // Scrolls twice, as JavaFX does not lay out the graphic anymore once the cell is out of view.
            for (double value : new double[] {hbar.getMax() / 2, hbar.getMax()}) {
                hbar.setValue(value);
                table.layout();

                List<Node> children = treeCell.getParent().getChildrenUnmodifiable();
                assertEquals(treeCell.getLayoutX() + offset, graphic.getLayoutX());
                assertTrue(children.indexOf(graphic) > children.indexOf(treeCell));
            }
        });
    }

    @DisplayName("The tree lines and disclosure node stay in the fixed tree column with a fixed cell size")
    @Test
    void testTreeLinesAndDisclosureNodeStayInTheFixedTreeColumnWithAFixedCellSize() {
        runOnFxThread(() -> {
            createColumn(1000);
            table.setFixedCellSize(24);
            table.setFixedColumnCount(1);
            table.setShowTreeLines(true);
            showInStage(table, 300, 200);

            scrollToEnd();

            Node disclosureNode = lookupInRow(table, ".tree-disclosure-node", 0);
            TreeLineDrawer treeLineDrawer = lookupInRow(table, ".tree-line-drawer", 0);
            IndexedCell<?> treeCell = TableType.TREE_TABLE_VIEW.getCell(table, 0, column);
            List<Node> children = treeCell.getParent().getChildrenUnmodifiable();
            assertEquals(treeCell.getLayoutX(), treeLineDrawer.getLayoutX());
            assertTrue(disclosureNode.getLayoutX() >= treeCell.getLayoutX());
            assertTrue(children.indexOf(disclosureNode) > children.indexOf(treeCell));
            assertTrue(children.indexOf(treeLineDrawer) > children.indexOf(treeCell));
        });
    }

    @DisplayName("The tree lines are drawn in the cell of the tree column")
    @Test
    void testTreeLinesAreDrawnInTheCellOfTheTreeColumn() {
        runOnFxThread(() -> {
            StringTreeTableColumn<Row> treeColumn = createColumn(200);
            table.setTreeColumn(treeColumn);
            table.setShowTreeLines(true);
            showInStage(table, 400, 300);

            TreeLineDrawer treeLineDrawer = lookupInRow(table, ".tree-line-drawer", 1);
            IndexedCell<?> treeCell = TableType.TREE_TABLE_VIEW.getCell(table, 1, treeColumn);
            assertEquals(treeCell.getLayoutX(), treeLineDrawer.getLayoutX());
            assertEquals(treeCell.getLayoutY(), treeLineDrawer.getLayoutY());
            assertFalse(treeLineDrawer.getElements().isEmpty());
        });
    }

    @DisplayName("The tree lines are drawn under the fixed cells and clipped when the tree column scrolls under them")
    @Test
    void testTreeLinesAreDrawnUnderTheFixedCells() {
        runOnFxThread(() -> {
            StringTreeTableColumn<Row> treeColumn = createColumn(150);
            createColumn(800);
            table.setTreeColumn(treeColumn);
            table.setFixedColumnCount(1);
            showInStage(table, 300, 200);
            ScrollBar hbar = lookupScrollBar(table, Orientation.HORIZONTAL);
            hbar.setValue(80);
            table.layout();

            // The first layout adds the drawer, the next one only reorders it.
            table.setShowTreeLines(true);
            table.layout();
            assertTreeLinesUnderFixedCell();

            hbar.setValue(90);
            table.layout();
            assertTreeLinesUnderFixedCell();
        });
    }

    @DisplayName("The tree lines are removed when the tree column is scrolled out of view with a fixed cell size")
    @Test
    void testTreeLinesAreRemovedWhenTheTreeColumnIsScrolledOutOfView() {
        runOnFxThread(() -> {
            table.setTreeColumn(createColumn(100));
            createColumn(1000);
            table.setFixedCellSize(24);
            table.setShowTreeLines(true);
            showInStage(table, 300, 200);
            assertNotNull(table.lookup(".tree-line-drawer"));

            scrollToEnd();

            assertNull(table.lookup(".tree-line-drawer"));
        });
    }

    @DisplayName("The tree lines of a child are redrawn when a sibling is added after its parent")
    @Test
    void testTreeLinesOfAChildAreRedrawnWhenASiblingIsAddedAfterItsParent() {
        runOnFxThread(() -> {
            TreeItem<Row> itemA1a = new TreeItem<>(new Row("false", "A1a", null));
            itemA1.getChildren().add(itemA1a);
            itemA1.setExpanded(true);
            column.setPrefWidth(100);
            table.setShowTreeLines(true);
            showInStage(table, 300, 200);

            itemA.getChildren().add(new TreeItem<>(new Row("false", "A2", null)));
            table.layout();

            TreeItem<Row> expectedItemA1 = new TreeItem<>(itemA1.getValue());
            expectedItemA1.getChildren().add(new TreeItem<>(itemA1a.getValue()));
            expectedItemA1.setExpanded(true);
            TreeItem<Row> expectedItemA = new TreeItem<>(itemA.getValue());
            expectedItemA.getChildren().addAll(List.of(expectedItemA1, new TreeItem<>(new Row("false", "A2", null))));
            expectedItemA.setExpanded(true);
            ExtendedTreeTableView<Row> expectedTable = new ExtendedTreeTableView<>();
            StringTreeTableColumn<Row> expectedColumn = new StringTreeTableColumn<>();
            expectedColumn.setReadFunction(Row::second);
            expectedColumn.setPrefWidth(100);
            expectedTable.getColumns().add(expectedColumn);
            expectedTable.setItems(FXCollections.observableArrayList(List.of(expectedItemA)));
            expectedTable.setShowTreeLines(true);
            showInStage(expectedTable, 300, 200);

            assertSamePixels(lookupInRow(expectedTable, ".tree-line-drawer", 2),
                    lookupInRow(table, ".tree-line-drawer", 2));
        });
    }

    @DisplayName("The unwrapped backing items are the values of all backing items, also when filtered")
    @Test
    void testUnwrappedBackingItemsAreTheValuesOfAllBackingItems() {
        runOnFxThread(() -> {
            table.filter(column, List.of(itemA));

            assertEquals(List.of(itemA.getValue(), itemB.getValue()), table.getUnwrappedBackingItems());
        });
    }

    private void assertAllTreeItems(List<TreeItem<Row>> treeItems) {
        assertEquals(treeItems.size(), table.getAllTreeItems().size());
        assertTrue(table.getAllTreeItems().containsAll(treeItems));
    }

    private static void assertSamePixels(Node expected, Node actual) {
        SnapshotParameters parameters = new SnapshotParameters();
        parameters.setFill(Color.TRANSPARENT);
        Image expectedImage = expected.snapshot(parameters, null);
        Image actualImage = actual.snapshot(parameters, null);
        assertEquals(expectedImage.getWidth(), actualImage.getWidth());
        assertEquals(expectedImage.getHeight(), actualImage.getHeight());
        for (int x = 0; x < expectedImage.getWidth(); x++) {
            for (int y = 0; y < expectedImage.getHeight(); y++) {
                assertEquals(expectedImage.getPixelReader().getArgb(x, y), actualImage.getPixelReader().getArgb(x, y));
            }
        }
    }

    private void assertTreeLinesUnderFixedCell() {
        TreeLineDrawer treeLineDrawer = lookupInRow(table, ".tree-line-drawer", 1);
        IndexedCell<?> fixedCell = TableType.TREE_TABLE_VIEW.getCell(table, 1, column);
        List<Node> children = fixedCell.getParent().getChildrenUnmodifiable();
        assertTrue(children.indexOf(treeLineDrawer) < children.indexOf(fixedCell));

        Rectangle clip = assertInstanceOf(Rectangle.class, treeLineDrawer.getClip());
        assertEquals(fixedCell.getBoundsInParent().getMaxX() - treeLineDrawer.getLayoutX(), clip.getX(), 0.001);
    }

    /// Adds a column after the column of the setup with the given width.
    private StringTreeTableColumn<Row> createColumn(double width) {
        StringTreeTableColumn<Row> newColumn = new StringTreeTableColumn<>();
        newColumn.setReadFunction(Row::second);
        newColumn.setPrefWidth(width);
        table.getColumns().add(newColumn);
        return newColumn;
    }

    private void scrollToEnd() {
        ScrollBar hbar = lookupScrollBar(table, Orientation.HORIZONTAL);
        hbar.setValue(hbar.getMax());
        table.layout();
    }
}
