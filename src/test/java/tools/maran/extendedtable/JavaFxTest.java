package tools.maran.extendedtable;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import javafx.application.Platform;
import javafx.stage.Window;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;

/// Base class for all tests which need a running JavaFX toolkit.
///
/// The toolkit is started once per JVM and runs headless.
///
/// @author Marius Hanl
abstract class JavaFxTest {

    private static final long TIMEOUT_SECONDS = 5;

    /// The last [Throwable] thrown on the JavaFX application thread, which is rethrown on the test thread.
    private static final AtomicReference<Throwable> FX_THROWABLE = new AtomicReference<>();

    private static boolean toolkitStarted;

    @AfterEach
    protected void closeWindows() {
        runOnFxThread(() -> List.copyOf(Window.getWindows()).forEach(Window::hide));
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

    /// Runs the given [Runnable] on the JavaFX application thread and waits until it is finished.
    /// Any [Throwable] thrown on the JavaFX application thread since the last call, e.g. a failed assertion or an
    /// exception in a listener, is rethrown on the calling thread.
    ///
    /// @param runnable
    ///         the [Runnable] to run
    protected static void runOnFxThread(Runnable runnable) {
        CountDownLatch latch = new CountDownLatch(1);

        Platform.runLater(() -> {
            try {
                runnable.run();
            } catch (Throwable throwable) {
                FX_THROWABLE.set(throwable);
            } finally {
                latch.countDown();
            }
        });

        await(latch);

        switch (FX_THROWABLE.getAndSet(null)) {
            case null -> {
                // Everything went fine.
            }
            case RuntimeException runtimeException -> throw runtimeException;
            case Error error -> throw error;
            case Throwable throwable -> throw new IllegalStateException(throwable);
        }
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
            // Handed over to the test thread, as throwing here kills the JavaFX application thread.
            Thread.currentThread().setUncaughtExceptionHandler((_, throwable) -> FX_THROWABLE.set(throwable));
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
