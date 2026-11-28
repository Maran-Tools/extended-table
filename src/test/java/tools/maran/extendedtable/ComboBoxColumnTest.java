package tools.maran.extendedtable;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.IndexedCell;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableSelectionModel;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import tools.maran.extendedtable.data.Row;
import tools.maran.extendedtable.data.TableType;
import tools.maran.extendedtable.table.common.ExtendedTable;

/// Tests the ComboBox columns.
///
/// @author Marius Hanl
class ComboBoxColumnTest extends JavaFxTest {

    @DisplayName("Clicking the ComboBox of a cell selects only its row, like a click on the cell")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testClickingTheComboBoxSelectsOnlyItsRow(TableType tableType) {
        runOnFxThread(() -> {
            Control table = tableType.createTable(List.of(tableType.createComboBoxColumn(List.of("A", "B"))),
                    List.of(new Row("1", "A", null), new Row("2", "A", null), new Row("3", "A", null)));
            tableType.setEditable(table, true);
            showInStage(table, 400, 300);
            TableSelectionModel<?> selectionModel = ((ExtendedTable<?>) table).getSelectionModel();
            selectionModel.setSelectionMode(SelectionMode.MULTIPLE);
            selectionModel.select(0);

            ComboBox<?> comboBox = (ComboBox<?>) table.lookupAll(".combo-box").stream()
                    .filter(node -> node.getParent() instanceof IndexedCell<?> cell && cell.getIndex() == 2)
                    .findFirst().orElseThrow();
            click(comboBox);

            assertEquals(List.of(2), selectionModel.getSelectedIndices());
        });
    }
}
