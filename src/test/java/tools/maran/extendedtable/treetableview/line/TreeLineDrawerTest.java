package tools.maran.extendedtable.treetableview.line;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import javafx.scene.Node;
import javafx.scene.control.TreeItem;
import javafx.scene.layout.Region;
import javafx.scene.shape.LineTo;
import javafx.scene.shape.MoveTo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tools.maran.extendedtable.ControlTest;

/// Tests the [TreeLineDrawer]. Needs the toolkit, as loading a node initializes JavaFX.
///
/// @author Marius Hanl
class TreeLineDrawerTest extends ControlTest {

    private final TreeItem<String> root = new TreeItem<>("Root");
    private final TreeItem<String> parent = new TreeItem<>("Parent");
    private final TreeItem<String> child = new TreeItem<>("Child");

    TreeLineDrawerTest() {
        root.getChildren().add(parent);
        parent.getChildren().add(child);
    }

    @DisplayName("The line of an ancestor is only drawn when it has a next sibling")
    @Test
    void testAncestorWithNextSibling() {
        root.getChildren().add(new TreeItem<>("Sibling"));

        assertEquals(List.of("19.5,0 -> 19.5,11", "19.5,10.5 -> 30,10.5", "9.5,0 -> 9.5,20"),
                drawLines(child, null, true, 100));
    }

    @DisplayName("The line of a child with a next sibling goes through the whole cell")
    @Test
    void testChildWithNextSibling() {
        parent.getChildren().add(new TreeItem<>("Sibling"));

        assertEquals(List.of("19.5,0 -> 19.5,20", "19.5,10.5 -> 30,10.5"), drawLines(child, null, true, 100));
    }

    @DisplayName("Children of a hidden root have no lines and their descendants are indented less")
    @Test
    void testHiddenRoot() {
        TreeItem<String> grandchild = new TreeItem<>("Grandchild");
        child.getChildren().add(grandchild);
        parent.getChildren().add(new TreeItem<>("Sibling"));
        root.getChildren().add(new TreeItem<>("Sibling"));

        assertEquals(List.of(), drawLines(parent, null, false, 100));
        assertEquals(List.of("9.5,0 -> 9.5,20", "9.5,10.5 -> 20,10.5"), drawLines(child, null, false, 100));
        assertEquals(List.of("19.5,0 -> 19.5,11", "19.5,10.5 -> 30,10.5", "9.5,0 -> 9.5,20"),
                drawLines(grandchild, null, false, 100));
    }

    @DisplayName("The line of the last child ends at the middle of the cell")
    @Test
    void testLastChild() {
        assertEquals(List.of("19.5,0 -> 19.5,11", "19.5,10.5 -> 30,10.5"), drawLines(child, null, true, 100));
    }

    @DisplayName("The horizontal line ends at a visible disclosure node")
    @Test
    void testLineEndsAtVisibleDisclosureNode() {
        Region disclosureNode = new Region();
        assertEquals("9.5,10.5 -> 15,10.5", drawLines(parent, disclosureNode, true, 100).getLast());

        disclosureNode.setVisible(false);
        assertEquals("9.5,10.5 -> 20,10.5", drawLines(parent, disclosureNode, true, 100).getLast());
    }

    @DisplayName("Lines outside a narrow cell are not drawn, and a horizontal line ends at its edge")
    @Test
    void testNarrowCell() {
        root.getChildren().add(new TreeItem<>("Sibling"));

        assertEquals(List.of("9.5,0 -> 9.5,20"), drawLines(child, null, true, 15));
        assertEquals("19.5,10.5 -> 25,10.5", drawLines(child, null, true, 25).get(1));
    }

    @DisplayName("Coordinates are snapped to the physical pixel grid, odd line widths to the pixel center")
    @ParameterizedTest
    @CsvSource({
            "10.3, 1, 1, 10.5",
            "10.3, 1, 2, 10",
            "10.3, 1.25, 1, 10",
            "10.3, 1.25, 2, 9.6",
            "10.3, 1.5, 1, 10.333333333333334",
            "10.3, 2, 2, 10",
    })
    void testSnap(double value, double scale, double lineWidth, double expected) {
        assertEquals(expected, TreeLineDrawer.snap(value, scale, lineWidth), 1e-9);
    }

    @DisplayName("The stroke is scaled to whole physical pixels")
    @ParameterizedTest
    @CsvSource({
            "1, 1, 1",
            "1, 1.25, 0.8",
            "1, 1.5, 1.3333333333333333",
            "0.5, 1, 2",
            "2, 1.25, 1.2",
    })
    void testStrokeScale(double strokeWidth, double scale, double expected) {
        assertEquals(expected, TreeLineDrawer.strokeScale(strokeWidth, scale), 1e-9);
    }

    /// Returns the drawn lines of a cell with a height of 20 and an indent of 10.
    private static List<String> drawLines(TreeItem<?> treeItem, Node disclosureNode, boolean showRoot, double width) {
        TreeLineDrawer drawer = new TreeLineDrawer(new TestDrawable(treeItem, disclosureNode, showRoot));
        drawer.drawTreeLines(width, 20);

        List<String> lines = new ArrayList<>();
        for (int i = 0; i < drawer.getElements().size(); i += 2) {
            MoveTo start = (MoveTo) drawer.getElements().get(i);
            LineTo end = (LineTo) drawer.getElements().get(i + 1);
            lines.add(format(start.getX()) + "," + format(start.getY()) + " -> " + format(end.getX()) + ","
                    + format(end.getY()));
        }
        return lines;
    }

    private static String format(double value) {
        return value == Math.rint(value) ? Long.toString((long) value) : Double.toString(value);
    }

    private record TestDrawable(TreeItem<?> treeItem, Node disclosureNode, boolean showRoot)
            implements TreeLineDrawable {

        @Override
        public Node getDisclosureNode() {
            return disclosureNode;
        }

        @Override
        public double getIndent() {
            return 10;
        }

        @Override
        public TreeItem<?> getTreeItem() {
            return treeItem;
        }

        @Override
        public int getTreeItemLevel(TreeItem<?> item) {
            return item.getParent() == null ? 0 : getTreeItemLevel(item.getParent()) + 1;
        }

        @Override
        public boolean isShowRoot() {
            return showRoot;
        }
    }
}
