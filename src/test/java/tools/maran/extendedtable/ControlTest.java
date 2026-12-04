package tools.maran.extendedtable;

import java.util.List;

import javafx.event.Event;
import javafx.event.EventType;
import javafx.geometry.Orientation;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Control;
import javafx.scene.control.IndexedCell;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.TableColumnBase;
import javafx.scene.control.skin.TableColumnHeader;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;

import tools.maran.extendedtable.data.Row;
import tools.maran.extendedtable.data.TableType;

/// Base class for tests which show controls and interact with them like a user would.
///
/// @author Marius Hanl
public abstract class ControlTest extends JavaFxTest {

    /// Clicks the center of the given node with the primary mouse button.
    protected static void click(Node node) {
        click(node, MouseButton.PRIMARY, false);
    }

    /// Clicks the center of the given node with the given mouse button: pressed, released and clicked.
    protected static void click(Node node, MouseButton button, boolean shortcutDown) {
        Point2D center = node.localToScene(node.getLayoutBounds().getWidth() / 2, node.getLayoutBounds().getHeight() / 2);
        for (EventType<MouseEvent> type : List.of(MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED,
                MouseEvent.MOUSE_CLICKED)) {
            boolean down = type == MouseEvent.MOUSE_PRESSED;
            // The shortcut is CONTROL or META, depending on the platform.
            Event.fireEvent(node, new MouseEvent(type, center.getX(), center.getY(), center.getX(), center.getY(),
                    button, 1, false, shortcutDown, false, shortcutDown, down && button == MouseButton.PRIMARY,
                    down && button == MouseButton.MIDDLE, down && button == MouseButton.SECONDARY, false,
                    down && button == MouseButton.SECONDARY, true, null));
        }
    }

    /// Clicks at the given position of the given node with the mouse itself, so the topmost node there gets the click.
    protected static void clickAt(Node node, double x, double y) {
        Robot robot = new Robot();
        robot.mouseMove(node.localToScreen(x, y));
        robot.mousePress(MouseButton.PRIMARY);
        robot.mouseRelease(MouseButton.PRIMARY);
    }

    protected static TableColumnHeader lookupColumnHeader(Control table, TableColumnBase<?, ?> column) {
        return table.lookupAll(".column-header").stream().filter(TableColumnHeader.class::isInstance)
                .map(TableColumnHeader.class::cast).filter(header -> header.getTableColumn() == column).findFirst()
                .orElseThrow();
    }

    /// Returns the node matching the given selector, whose parent is the cell of the given row, e.g. its CheckBox.
    @SuppressWarnings("unchecked")
    protected static <T extends Node> T lookupInRow(Control table, String selector, int row) {
        return (T) table.lookupAll(selector).stream()
                .filter(node -> node.getParent() instanceof IndexedCell<?> cell && cell.getIndex() == row)
                .findFirst().orElseThrow();
    }

    protected static ScrollBar lookupScrollBar(Control table, Orientation orientation) {
        return table.lookupAll(".scroll-bar").stream().map(ScrollBar.class::cast)
                .filter(bar -> bar.getOrientation() == orientation).findFirst().orElseThrow();
    }

    protected static void pressControl(Node target, KeyCode code) {
        Event.fireEvent(target, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, true, false, false));
    }

    protected static void pressKey(Node target, KeyCode code, boolean shift) {
        Event.fireEvent(target, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, shift, false, false, false));
    }

    /// Presses the given key with the shortcut key held down on the given target: META on macOS, otherwise CONTROL.
    protected static void pressShortcut(Node target, KeyCode code) {
        boolean mac = System.getProperty("os.name").startsWith("Mac");
        Event.fireEvent(target, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, !mac, false, mac));
    }

    /// Creates an editable table with the given rows and columns, shows and focuses it.
    protected static Control showEditableTable(TableType tableType, List<Row> rows, TableColumnBase<?, ?>... columns) {
        Control table = tableType.createTable(List.of(columns), rows);
        tableType.setEditable(table, true);
        showInStage(table, 400, 300);
        table.requestFocus();
        return table;
    }

    /// Shows the given root inside a new [Stage] with the given size and lays it out.
    /// All windows are closed after each test.
    protected static Stage showInStage(Parent root, double width, double height) {
        Stage stage = new Stage();
        stage.setScene(new Scene(root, width, height));
        stage.show();
        root.layout();
        return stage;
    }

    protected static void typeKey(Node target, String character, boolean shift) {
        Event.fireEvent(target,
                new KeyEvent(KeyEvent.KEY_TYPED, character, "", KeyCode.UNDEFINED, shift, false, false, false));
    }

}
