package tools.maran.extendedtable.manual;

import java.util.List;
import java.util.function.Consumer;

import javafx.application.ColorScheme;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TabPane.TabClosingPolicy;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.ToolBar;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;

import tools.maran.extendedtable.tableview.ExtendedTableView;
import tools.maran.extendedtable.treetableview.ExtendedTreeTableView;
import tools.maran.shadfx.Palette;
import tools.maran.shadfx.Styles;
import tools.maran.shadfx.Theme;

/// Manual test which shows the [ExtendedTableView] and the [ExtendedTreeTableView] side by side, each one inside its
/// own tab, so both tables can be tried out by hand with a realistic amount of data. Styled by ShadFX or Modena in
/// light or dark.
///
/// @author Marius Hanl
public final class TableSampler {

    private TableSampler() {
        // noop.
    }

    static void main() {
        Platform.startup(TableSampler::showStage);
    }

    private static void showStage() {
        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabClosingPolicy.UNAVAILABLE);
        tabPane.getTabs().addAll(new Tab("ExtendedTableView", TableViewSample.create()),
                new Tab("ExtendedTreeTableView", TreeTableViewSample.create()));

        BorderPane root = new BorderPane(tabPane);
        Scene scene = new Scene(root, 800, 600);
        root.setTop(themeBar(scene));

        Stage stage = new Stage();
        stage.setTitle("Extended-Table Sampler");
        stage.setScene(scene);
        stage.show();
    }

    /// Switches the scene between ShadFX, the default, and Modena, and the color scheme, initially the one of the OS.
    private static ToolBar themeBar(Scene scene) {
        HBox themes = buttonGroup("ShadFX", "Modena", false,
                modena -> scene.getStylesheets().setAll(modena
                        ? List.of(TableSampler.class.getResource("sampler-modena.css").toExternalForm(),
                                samplerStylesheet())
                        : stylesheets()));
        HBox schemes = buttonGroup("Light", "Dark", scene.getPreferences().getColorScheme() == ColorScheme.DARK,
                dark -> scene.getPreferences().setColorScheme(dark ? ColorScheme.DARK : ColorScheme.LIGHT));
        return new ToolBar(new Label("Theme"), themes, schemes);
    }

    /// Returns the stylesheets of ShadFX and the sampler.
    static List<String> stylesheets() {
        return Theme.of(Palette.of()).stylesheets(samplerStylesheet());
    }

    private static String samplerStylesheet() {
        return TableSampler.class.getResource("sampler.css").toExternalForm();
    }

    /// Returns two toggle buttons of which always one is selected, calling the given action with whether the second
    /// one is selected, also initially.
    private static HBox buttonGroup(String first, String second, boolean secondSelected, Consumer<Boolean> action) {
        ToggleButton firstButton = new ToggleButton(first);
        ToggleButton secondButton = new ToggleButton(second);
        ToggleGroup group = new ToggleGroup();
        group.getToggles().setAll(firstButton, secondButton);
        group.selectedToggleProperty().addListener((_, old, toggle) -> {
            if (toggle == null) {
                group.selectToggle(old);
                return;
            }
            action.accept(toggle == secondButton);
        });
        group.selectToggle(secondSelected ? secondButton : firstButton);

        HBox buttons = new HBox(firstButton, secondButton);
        buttons.getStyleClass().add(Styles.BUTTON_GROUP);
        return buttons;
    }
}
