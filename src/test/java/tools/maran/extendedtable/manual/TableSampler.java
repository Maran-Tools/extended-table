package tools.maran.extendedtable.manual;

import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TabPane.TabClosingPolicy;
import javafx.stage.Stage;

import tools.maran.extendedtable.tableview.ExtendedTableView;
import tools.maran.extendedtable.treetableview.ExtendedTreeTableView;

/// Manual test which shows the [ExtendedTableView] and the [ExtendedTreeTableView] side by side, each one inside its
/// own tab, so both tables can be tried out by hand with a realistic amount of data.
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

        Stage stage = new Stage();
        stage.setTitle("Extended-Table Sampler");
        Scene scene = new Scene(tabPane, 800, 600);
        scene.getStylesheets().add(TableSampler.class.getResource("sampler.css").toExternalForm());
        stage.setScene(scene);
        stage.show();
    }
}
