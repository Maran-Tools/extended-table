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
import java.util.stream.Stream;

import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Orientation;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.SnapshotParameters;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Button;
import javafx.scene.control.IndexedCell;
import javafx.scene.control.Labeled;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.TreeItem;
import javafx.scene.image.Image;
import javafx.scene.layout.VBox;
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
import tools.maran.extendedtable.treetableview.row.ExtendedTreeTableRow;
import tools.maran.extendedtable.treetableview.row.ExtendedTreeTableRowSkin;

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

    @DisplayName("The cell size provider sets the height of every row, also when it is replaced")
    @Test
    void testCellSizeProviderSetsTheHeightOfEveryRow() {
        runOnFxThread(() -> {
            table.setCellSizeProvider(row -> row == itemA.getValue() ? 40 : 60);
            showInStage(table, 400, 300);
            assertEquals(40, TableType.TREE_TABLE_VIEW.getCell(table, 0, column).getHeight());
            assertEquals(60, TableType.TREE_TABLE_VIEW.getCell(table, 1, column).getHeight());

            table.setCellSizeProvider(_ -> 50);
            table.layout();
            assertEquals(50, TableType.TREE_TABLE_VIEW.getCell(table, 0, column).getHeight());
        });
    }

    @DisplayName("The text of a cell is vertically centered")
    @ParameterizedTest
    @ValueSource(doubles = {-1, 24, 40})
    void testCellTextIsVerticallyCentered(double fixedCellSize) {
        runOnFxThread(() -> {
            table.setFixedCellSize(fixedCellSize);
            showInStage(table, 400, 300);

            IndexedCell<?> cell = TableType.TREE_TABLE_VIEW.getCell(table, 0, column);
            Node text = cell.lookup(".text");
            assertEquals(cell.getHeight() / 2, text.getBoundsInParent().getCenterY(), 0.5);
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

    @DisplayName("The header checkbox is disabled while the root is collapsed")
    @Test
    void testHeaderCheckBoxIsDisabledWithACollapsedRoot() {
        runOnFxThread(() -> {
            CheckBoxTreeTableColumn<Row> checkBoxColumn = new CheckBoxTreeTableColumn<>();
            checkBoxColumn.setReadFunction(row -> Boolean.valueOf(row.first()));
            checkBoxColumn.setWriteFunction((row, value) -> row.setFirst(value.toString()));
            table.getColumns().add(checkBoxColumn);
            table.setEditable(true);

            CheckBox checkBox = (CheckBox) checkBoxColumn.getGraphic();
            assertFalse(checkBox.isDisabled());

            table.getRoot().setExpanded(false);
            assertTrue(checkBox.isDisabled());

            table.getRoot().setExpanded(true);
            assertFalse(checkBox.isDisabled());

            TreeItem<Row> root = new TreeItem<>(new Row("false", "Root", null));
            root.getChildren().add(new TreeItem<>(new Row("false", "B", null)));
            table.setShowRoot(true);
            table.setRoot(root);
            assertTrue(checkBox.isDisabled());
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

    @DisplayName("Refreshing a column refreshes only its cells")
    @Test
    void testRefreshingAColumnRefreshesOnlyItsCells() {
        runOnFxThread(() -> {
            StringTreeTableColumn<Row> otherColumn = createColumn(100);
            showInStage(table, 400, 300);

            itemA.getValue().setSecond("X");
            table.refreshColumn(column);
            table.layout();

            assertEquals("X", TableType.TREE_TABLE_VIEW.getCell(table, 0, column).getText());
            assertEquals("A", TableType.TREE_TABLE_VIEW.getCell(table, 0, otherColumn).getText());
        });
    }

    @DisplayName("Rows without a disclosure node show their cells")
    @Test
    void testRowsWithoutADisclosureNodeShowTheirCells() {
        runOnFxThread(() -> {
            table.setRowFactory(_ -> {
                ExtendedTreeTableRow<Row> row = new ExtendedTreeTableRow<>();
                row.disclosureNodeProperty().subscribe(_ -> row.setDisclosureNode(null));
                return row;
            });
            showInStage(table, 400, 300);

            IndexedCell<?> cell = TableType.TREE_TABLE_VIEW.getCell(table, 0, column);
            assertEquals("A", cell.getText());
            assertTrue(cell.lookup(".text").getLayoutX() > 0);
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

    @DisplayName("The text of the first column is right of the disclosure node after the tree column was hidden")
    @Test
    void testTextIsRightOfTheDisclosureNodeWhenTheTreeColumnIsHidden() {
        runOnFxThread(() -> {
            StringTreeTableColumn<Row> treeColumn = createColumn(100);
            table.setTreeColumn(treeColumn);
            showInStage(table, 300, 200);

            treeColumn.setVisible(false);
            table.applyCss();
            table.layout();

            Node disclosureNode = lookupInRow(table, ".tree-disclosure-node", 0);
            IndexedCell<?> cell = TableType.TREE_TABLE_VIEW.getCell(table, 0, column);
            Node text = cell.lookup(".text");
            assertTrue(cell.localToScene(text.getBoundsInParent()).getMinX() >= disclosureNode.localToScene(
                    disclosureNode.getLayoutBounds()).getMaxX());
        });
    }

    @DisplayName("The disclosure nodes and graphics stay in the fixed tree column when scrolled in both directions")
    @ParameterizedTest
    @ValueSource(doubles = {24, 40})
    void testTreeCellContentStaysInTheFixedTreeColumnWhenScrolledInBothDirections(double fixedCellSize) {
        runOnFxThread(() -> {
            table.getItems().clear();
            for (int i = 0; i < 60; i++) {
                TreeItem<Row> parent = new TreeItem<>(new Row("false", "P", null), new Rectangle(8, 8));
                parent.getChildren().add(new TreeItem<>(new Row("false", "C", null), new Rectangle(8, 8)));
                parent.setExpanded(true);
                table.getItems().add(parent);
            }
            createColumn(1000);
            table.setFixedCellSize(fixedCellSize);
            table.setFixedColumnCount(1);
            showInStage(table, 300, 200);
            ScrollBar hbar = lookupScrollBar(table, Orientation.HORIZONTAL);

            hbar.setValue(160);
            table.layout();
            table.scrollTo(30);
            table.layout();
            List<Point2D> scrolled = treeCellContentPositions(30);

            hbar.setValue(0);
            table.layout();
            assertEquals(treeCellContentPositions(30), scrolled);
        });
    }

    @DisplayName("The text of the tree cell follows the indent of its row, also with a new row skin")
    @Test
    void testTreeCellFollowsTheIndentOfItsRow() {
        runOnFxThread(() -> {
            showInStage(table, 300, 200);
            ExtendedTreeTableRow<?> row =
                    (ExtendedTreeTableRow<?>) TableType.TREE_TABLE_VIEW.getCell(table, 1, column).getParent();
            double x = treeTextX(row, 20);
            double indentedX = treeTextX(row, 50);
            assertEquals(x + 30, indentedX);

            row.setSkin(new ExtendedTreeTableRowSkin<>(row));
            assertEquals(indentedX, treeTextX(row, 50));
        });
    }

    @DisplayName("The tree item graphic is vertically centered")
    @ParameterizedTest
    @ValueSource(doubles = {24, 40})
    void testTreeItemGraphicIsVerticallyCentered(double fixedCellSize) {
        runOnFxThread(() -> {
            Rectangle graphic = new Rectangle(8, 8);
            itemA.setGraphic(graphic);
            table.setFixedCellSize(fixedCellSize);
            showInStage(table, 300, 200);

            IndexedCell<?> cell = TableType.TREE_TABLE_VIEW.getCell(table, 0, column);
            assertEquals(cell.getHeight() / 2, graphic.getBoundsInParent().getCenterY(), 0.5);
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
            assertSame(treeCell, treeLineDrawer.getParent());
            assertTrue(disclosureNode.getLayoutX() >= treeCell.getLayoutX());
            assertTrue(children.indexOf(disclosureNode) > children.indexOf(treeCell));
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
            assertSame(treeCell, treeLineDrawer.getParent());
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

            table.setShowTreeLines(true);
            table.layout();
            assertTreeLinesUnderFixedCell();

            hbar.setValue(90);
            table.layout();
            assertTreeLinesUnderFixedCell();
        });
    }

    @DisplayName("The tree lines are removed from the previous tree column when the new one is out of view")
    @Test
    void testTreeLinesAreRemovedWhenTheNewTreeColumnIsOutOfView() {
        runOnFxThread(() -> {
            createColumn(1000);
            StringTreeTableColumn<Row> columnOutOfView = createColumn(200);
            table.setFixedCellSize(24);
            table.setShowTreeLines(true);
            showInStage(table, 300, 200);
            IndexedCell<?> cell = TableType.TREE_TABLE_VIEW.getCell(table, 1, column);
            assertNotNull(cell.lookup(".tree-line-drawer"));

            table.setTreeColumn(columnOutOfView);
            table.layout();

            assertNull(cell.lookup(".tree-line-drawer"));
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

    @DisplayName("The tree lines have the text color of their tree cell, also when only the cell is selected")
    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    void testTreeLinesHaveTheTextColorOfTheirTreeCell(boolean cellSelection) {
        runOnFxThread(() -> {
            table.setShowTreeLines(true);
            table.getSelectionModel().setCellSelectionEnabled(cellSelection);
            Button button = new Button();
            showInStage(new VBox(table, button), 300, 300);
            table.applyCss();
            table.layout();
            assertTreeLinesHaveTheTextColor();

            for (Node focusOwner : List.of(table, button)) {
                focusOwner.requestFocus();
                table.getSelectionModel().select(1, column);
                assertTreeLinesHaveTheTextColor();

                table.getSelectionModel().clearSelection();
                assertTreeLinesHaveTheTextColor();
            }
        });
    }

    @DisplayName("The tree lines of a child are redrawn when a sibling is added after its parent, also in a new root")
    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    void testTreeLinesOfAChildAreRedrawnWhenASiblingIsAddedAfterItsParent(boolean inNewRoot) {
        runOnFxThread(() -> {
            TreeItem<Row> itemA1a = new TreeItem<>(new Row("false", "A1a", null));
            itemA1.getChildren().add(itemA1a);
            itemA1.setExpanded(true);
            column.setPrefWidth(100);
            table.setShowTreeLines(true);
            showInStage(table, 300, 200);
            if (inNewRoot) {
                TreeItem<Row> root = new TreeItem<>();
                root.setExpanded(true);
                root.getChildren().add(itemA);
                table.setRoot(root);
                table.layout();
            }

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

    @DisplayName("The tree lines stay in the tree cell when its content or the tree column changes, or it is edited")
    @Test
    void testTreeLinesStayInTheTreeCell() {
        runOnFxThread(() -> {
            StringTreeTableColumn<Row> otherColumn = createColumn(150);
            column.setWriteFunction((_, _) -> {});
            table.setEditable(true);
            table.setShowTreeLines(true);
            showInStage(table, 400, 300);
            IndexedCell<?> treeCell = TableType.TREE_TABLE_VIEW.getCell(table, 1, column);
            assertTreeLinesInCell(treeCell);

            List<Runnable> changes = List.of(() -> treeCell.setText("Text"), () -> treeCell.setText(null),
                    () -> treeCell.setGraphic(new Button()), () -> treeCell.setGraphic(null), treeCell::startEdit,
                    treeCell::cancelEdit, table::refresh);
            for (Runnable change : changes) {
                change.run();
                table.layout();
                assertTreeLinesInCell(TableType.TREE_TABLE_VIEW.getCell(table, 1, column));
            }

            table.setTreeColumn(otherColumn);
            table.layout();
            assertTreeLinesInCell(TableType.TREE_TABLE_VIEW.getCell(table, 1, otherColumn));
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

    private void assertTreeLinesHaveTheTextColor() {
        table.applyCss();
        TreeLineDrawer treeLineDrawer = lookupInRow(table, ".tree-line-drawer", 1);
        Labeled treeCell = (Labeled) TableType.TREE_TABLE_VIEW.getCell(table, 1, column);
        assertEquals(treeCell.getTextFill(), treeLineDrawer.getStroke());
    }

    private void assertTreeLinesInCell(IndexedCell<?> treeCell) {
        List<Node> treeLines = table.lookupAll(".tree-line-drawer").stream()
                .filter(node -> ((IndexedCell<?>) node.getParent()).getIndex() == 1).toList();
        assertEquals(1, treeLines.size());
        assertSame(treeCell, treeLines.getFirst().getParent());
    }

    private void assertTreeLinesUnderFixedCell() {
        TreeLineDrawer treeLineDrawer = lookupInRow(table, ".tree-line-drawer", 1);
        IndexedCell<?> fixedCell = TableType.TREE_TABLE_VIEW.getCell(table, 1, column);
        Node treeCell = treeLineDrawer.getParent();
        Rectangle clip = assertInstanceOf(Rectangle.class, treeCell.getClip());
        assertEquals(fixedCell.getBoundsInParent().getMaxX() - treeCell.getLayoutX(), clip.getX(), 0.001);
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

    /// Returns the positions of the disclosure node and the graphics of the parent and child row in their tree cells.
    private List<Point2D> treeCellContentPositions(int parentIndex) {
        return Stream.of(lookupInRow(table, ".tree-disclosure-node", parentIndex),
                        table.getTreeItem(parentIndex).getGraphic(), table.getTreeItem(parentIndex + 1).getGraphic())
                .map(node -> {
                    int index = ((IndexedCell<?>) node.getParent()).getIndex();
                    IndexedCell<?> treeCell = TableType.TREE_TABLE_VIEW.getCell(table, index, column);
                    return new Point2D(node.getLayoutX() - treeCell.getLayoutX(),
                            node.getLayoutY() - treeCell.getLayoutY());
                }).toList();
    }

    private double treeTextX(ExtendedTreeTableRow<?> row, int indent) {
        row.setStyle("-fx-indent: " + indent + ";");
        table.applyCss();
        row.requestLayout();
        table.layout();

        Node text = TableType.TREE_TABLE_VIEW.getCell(table, 1, column).lookup(".text");
        return text.localToScene(text.getLayoutBounds()).getMinX();
    }
}
