package tools.maran.extendedtable;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import javafx.application.Application;
import javafx.application.Platform;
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
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;
import javafx.stage.Window;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;

import tools.maran.extendedtable.data.Row;
import tools.maran.extendedtable.data.TableType;

/// Base class for all tests which need a running JavaFX toolkit.
///
/// The toolkit is started once per JVM and runs headless.
///
/// @author Marius Hanl
public abstract class JavaFxTest {

    private static final long TIMEOUT_SECONDS = 2;

    private static boolean toolkitStarted;

    /// Clicks the center of the given node with the primary mouse button.
    ///
    /// @param node
    ///         the node to click
    protected static void click(Node node) {
        click(node, MouseButton.PRIMARY, false);
    }

    /// Clicks the center of the given node with the given mouse button: pressed, released and clicked.
    ///
    /// @param node
    ///         the node to click
    /// @param button
    ///         the mouse button to click with
    /// @param shortcutDown
    ///         whether the shortcut key is held down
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

    /// Rethrows an exception inside a listener, which JavaFX passes on to the uncaught exception handler instead.
    @BeforeEach
    protected void rethrowUncaughtExceptions() {
        runOnFxThread(() -> Thread.currentThread().setUncaughtExceptionHandler((_, throwable) -> {
            if (throwable instanceof RuntimeException exception) {
                throw exception;
            }
            throw new RuntimeException(throwable);
        }));
    }

    @AfterEach
    protected void closeWindows() {
        runOnFxThread(() -> {
            List.copyOf(Window.getWindows()).forEach(Window::hide);
            Thread.currentThread().setUncaughtExceptionHandler(null);
        });
    }

    /// Runs the given [Supplier] on the JavaFX application thread and returns its value.
    ///
    /// @param supplier
    ///         the [Supplier] to run
    /// @param <T>
    ///         the type of the value
    /// @return the value supplied on the JavaFX application thread
    protected static <T> T getOnFxThread(Supplier<T> supplier) {
        AtomicReference<T> valueRef = new AtomicReference<>();
        runOnFxThread(() -> valueRef.set(supplier.get()));
        return valueRef.get();
    }

    /// Returns the node matching the given selector, whose parent is the cell of the given row, e.g. its CheckBox.
    ///
    /// @param table
    ///         the table to look up in
    /// @param selector
    ///         the CSS selector of the node
    /// @param row
    ///         the row index of the cell
    /// @param <T>
    ///         the node type
    /// @return the node
    @SuppressWarnings("unchecked")
    protected static <T extends Node> T lookupInRow(Control table, String selector, int row) {
        return (T) table.lookupAll(selector).stream()
                .filter(node -> node.getParent() instanceof IndexedCell<?> cell && cell.getIndex() == row)
                .findFirst().orElseThrow();
    }

    /// Returns the scroll bar of the given table with the given orientation.
    ///
    /// @param table
    ///         the table to look up in
    /// @param orientation
    ///         the orientation of the scroll bar
    /// @return the scroll bar
    protected static ScrollBar lookupScrollBar(Control table, Orientation orientation) {
        return table.lookupAll(".scroll-bar").stream().map(ScrollBar.class::cast)
                .filter(bar -> bar.getOrientation() == orientation).findFirst().orElseThrow();
    }

    /// Presses the given key on the given target.
    ///
    /// @param target
    ///         the target, e.g. the focus owner
    /// @param code
    ///         the key to press
    /// @param shift
    ///         whether SHIFT is held down
    protected static void pressKey(Node target, KeyCode code, boolean shift) {
        Event.fireEvent(target, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, shift, false, false, false));
    }

    /// Presses the given key with the shortcut key held down on the given target.
    ///
    /// @param target
    ///         the target, e.g. the focus owner
    /// @param code
    ///         the key to press
    protected static void pressShortcut(Node target, KeyCode code) {
        Event.fireEvent(target, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, true, false, false));
    }

    /// Runs the given [Runnable] on the JavaFX application thread and waits until it is finished.
    /// Any [Throwable] thrown inside the [Runnable], e.g. a failed assertion, is rethrown on the calling thread.
    ///
    /// @param runnable
    ///         the [Runnable] to run
    protected static void runOnFxThread(Runnable runnable) {
        AtomicReference<Throwable> throwableRef = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);

        Platform.runLater(() -> {
            try {
                runnable.run();
            } catch (Throwable throwable) {
                throwableRef.set(throwable);
            } finally {
                latch.countDown();
            }
        });

        await(latch);

        Throwable throwable = throwableRef.get();
        switch (throwable) {
            case null -> {
                // Everything went fine.
            }
            case RuntimeException runtimeException -> throw runtimeException;
            case Error error -> throw error;
            default -> throw new IllegalStateException(throwable);
        }
    }

    /// Creates an editable table with the given rows and columns, shows and focuses it.
    ///
    /// @param tableType
    ///         the type of the table
    /// @param rows
    ///         the rows
    /// @param columns
    ///         the columns
    /// @return the shown table
    protected static Control showEditableTable(TableType tableType, List<Row> rows, TableColumnBase<?, ?>... columns) {
        Control table = tableType.createTable(List.of(columns), rows);
        tableType.setEditable(table, true);
        showInStage(table, 400, 300);
        table.requestFocus();
        return table;
    }

    /// Shows the given root inside a new [Stage] with the given size and lays it out.
    /// All windows are closed after each test.
    ///
    /// @param root
    ///         the root of the [Scene]
    /// @param width
    ///         the width of the [Scene]
    /// @param height
    ///         the height of the [Scene]
    /// @return the shown [Stage]
    protected static Stage showInStage(Parent root, double width, double height) {
        Stage stage = new Stage();
        stage.setScene(new Scene(root, width, height));
        stage.show();
        root.layout();
        return stage;
    }

    /// Types the given character on the given target.
    ///
    /// @param target
    ///         the target
    /// @param character
    ///         the typed character
    /// @param shift
    ///         whether SHIFT is held down
    protected static void typeKey(Node target, String character, boolean shift) {
        Event.fireEvent(target,
                new KeyEvent(KeyEvent.KEY_TYPED, character, "", KeyCode.UNDEFINED, shift, false, false, false));
    }

    @BeforeAll
    static void initToolkit() {
        if (toolkitStarted) {
            return;
        }
        toolkitStarted = true;

        System.setProperty("glass.platform", "Headless");
        System.setProperty("prism.order", "sw");

        CountDownLatch latch = new CountDownLatch(1);
        Platform.startup(() -> {
            Platform.setImplicitExit(false);
            Application.setUserAgentStylesheet(null);
            latch.countDown();
        });

        await(latch);
    }

    private static void await(CountDownLatch latch) {
        try {
            if (!latch.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                throw new IllegalStateException(
                        "The JavaFX application thread did not finish within " + TIMEOUT_SECONDS + " seconds.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for the JavaFX application thread.", e);
        }
    }

}
