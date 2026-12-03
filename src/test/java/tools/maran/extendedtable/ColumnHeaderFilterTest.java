package tools.maran.extendedtable;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import javafx.scene.control.Control;
import javafx.scene.control.skin.TableColumnHeader;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Region;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import tools.maran.extendedtable.data.FilterTableFixture;
import tools.maran.extendedtable.data.Row;
import tools.maran.extendedtable.data.TableType;
import tools.maran.extendedtable.filter.popup.FilterPopupControl;
import tools.maran.extendedtable.table.common.ExtendedTable;
import tools.maran.extendedtable.table.header.ExtendedTableColumnHeader;

/// Tests the filter of the [ExtendedTableColumnHeader].
///
/// @author Marius Hanl
class ColumnHeaderFilterTest extends ControlTest {

    @DisplayName("The header shows the funnel only while its column is filtered")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testFunnelIsOnlyShownWhileFiltered(TableType tableType) {
        runOnFxThread(() -> {
            FilterTableFixture fixture = createShownFixture(tableType);
            Region table = fixture.getTable();
            assertNull(getFirstHeader(fixture).lookup(".funnel"));

            fixture.filter(0, fixture.getBackingRows().subList(0, 1));
            table.layout();
            assertNotNull(getFirstHeader(fixture).lookup(".funnel"));

            ((ExtendedTable<?>) table).restoreBackingItems();
            table.layout();
            assertNull(getFirstHeader(fixture).lookup(".funnel"));
        });
    }

    @DisplayName("The header shows the funnel of a column which was filtered before the table is shown")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testFunnelIsShownWhenFilteredBefore(TableType tableType) {
        runOnFxThread(() -> {
            FilterTableFixture fixture = tableType.createFixture();
            List<Row> rows = List.of(new Row("1", "A", null), new Row("2", "B", null));
            fixture.setRows(rows);
            fixture.filter(0, rows.subList(0, 1));

            showInStage(fixture.getTable(), 400, 300);

            assertNotNull(getFirstHeader(fixture).lookup(".funnel"));
        });
    }

    @DisplayName("Only a right click on the header shows the filter popup")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testOnlyARightClickShowsTheFilterPopup(TableType tableType) {
        runOnFxThread(() -> {
            FilterTableFixture fixture = createShownFixture(tableType);
            TableColumnHeader header = getFirstHeader(fixture);
            FilterPopupControl<?> popup = fixture.getFilterPopup(0);

            click(header, MouseButton.PRIMARY, false);
            assertFalse(popup.isShowing());

            click(header, MouseButton.MIDDLE, false);
            assertFalse(popup.isShowing());

            click(header, MouseButton.SECONDARY, false);
            assertTrue(popup.isShowing());
        });
    }

    @DisplayName("A right click on the header shows no filter popup when the filtering of the column is disabled")
    @ParameterizedTest
    @EnumSource(TableType.class)
    void testRightClickShowsNoFilterPopupWhenDisabled(TableType tableType) {
        runOnFxThread(() -> {
            FilterTableFixture fixture = createShownFixture(tableType);
            fixture.setFilteringDisabled(0, true);

            click(getFirstHeader(fixture), MouseButton.SECONDARY, false);

            assertFalse(fixture.getFilterPopup(0).isShowing());
        });
    }

    private static FilterTableFixture createShownFixture(TableType tableType) {
        FilterTableFixture fixture = tableType.createFixture();
        fixture.setRows(List.of(new Row("1", "A", null), new Row("2", "B", null)));
        showInStage(fixture.getTable(), 400, 300);
        return fixture;
    }

    private static TableColumnHeader getFirstHeader(FilterTableFixture fixture) {
        Control table = (Control) fixture.getTable();
        return lookupColumnHeader(table, ((ExtendedTable<?>) table).getColumns().getFirst());
    }
}
