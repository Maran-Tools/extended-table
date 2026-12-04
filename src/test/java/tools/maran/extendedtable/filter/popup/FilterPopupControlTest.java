package tools.maran.extendedtable.filter.popup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;

import javafx.event.Event;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseDragEvent;
import javafx.scene.layout.Region;
import javafx.scene.text.Font;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import tools.maran.extendedtable.ControlTest;
import tools.maran.extendedtable.filter.popup.FilterPopupControl.Status;
import tools.maran.extendedtable.filter.popup.strategy.FilterStrategy;

/// Tests the [FilterPopupControl].
///
/// @author Marius Hanl
class FilterPopupControlTest extends ControlTest {

    @DisplayName("A changed filter strategy filters the items again by the typed text")
    @Test
    void testChangedFilterStrategyFiltersAgain() {
        runOnFxThread(() -> {
            FilterPopupControl<String> popup = createPopupWithItems();
            show(popup);
            getFilterTextField(popup).setText("A");
            assertEquals(1, getListView(popup).getItems().size());

            popup.setFilterStrategy(createNotEqualStrategy());

            assertEquals(1, getListView(popup).getItems().size());
            assertEquals("B", ((SelectableItem<?>) getListView(popup).getItems().getFirst()).getItemText());
        });
    }

    @DisplayName("A filter strategy changed while the popup is hidden only filters the items again when shown")
    @Test
    void testChangedFilterStrategyWhileHiddenFiltersAgainWhenShown() {
        runOnFxThread(() -> {
            FilterPopupControl<String> popup = createPopupWithItems();
            show(popup);
            getFilterTextField(popup).setText("A");
            popup.hide();

            List<?> items = getListView(popup).getItems();
            popup.setFilterStrategy(createNotEqualStrategy());
            assertSame(items, getListView(popup).getItems());

            show(popup);
            assertEquals(1, getListView(popup).getItems().size());
            assertEquals("B", ((SelectableItem<?>) getListView(popup).getItems().getFirst()).getItemText());
        });
    }

    @DisplayName("A click on an item toggles it")
    @Test
    void testClickOnAnItemTogglesIt() {
        runOnFxThread(() -> {
            FilterPopupControl<String> popup = createPopupWithItems();
            show(popup);
            ListView<?> listView = getListView(popup);
            SelectableItem<?> selectableItem = (SelectableItem<?>) listView.getItems().getFirst();
            listView.layout();
            Node cell = listView.lookup(".list-cell");

            click(cell);
            assertTrue(selectableItem.isSelected());

            click(cell);
            assertFalse(selectableItem.isSelected());
        });
    }

    @DisplayName("With a theme, which overrides the padding of a context menu, the content keeps its padding")
    @Test
    void testContentKeepsItsPaddingWithATheme() {
        runOnFxThread(() -> {
            FilterPopupControl<String> popup = new FilterPopupControl<>();
            show(popup);
            Region filterPane = getFilterPane(popup);
            filterPane.getScene().getStylesheets().add("data:text/css,.context-menu { -fx-padding: 0; }");
            filterPane.applyCss();

            Region content = (Region) filterPane.lookup(".content");
            double padding = Font.getDefault().getSize() * 0.333333;
            assertEquals(padding, content.getPadding().getTop(), 0.1);
            assertEquals(padding, content.getPadding().getLeft(), 0.1);
        });
    }

    @DisplayName("CTRL + ENTER applies the filter, also in the item list")
    @Test
    void testCtrlEnterApplies() {
        runOnFxThread(() -> {
            FilterPopupControl<String> popup = createPopupWithItems();
            show(popup);

            ListView<?> listView = getListView(popup);
            SelectableItem<?> selectableItem = (SelectableItem<?>) listView.getItems().getFirst();
            selectableItem.setSelected(true);
            listView.getSelectionModel().select(0);

            pressControl(listView, KeyCode.ENTER);

            assertEquals(Status.APPLY, popup.getStatus());
        });
    }

    @DisplayName("CTRL + ENTER does nothing while the apply button is disabled")
    @Test
    void testCtrlEnterDoesNothingWhenApplyIsDisabled() {
        runOnFxThread(() -> {
            FilterPopupControl<String> popup = createPopupWithItems();
            show(popup);

            pressControl(getListView(popup), KeyCode.ENTER);

            assertTrue(popup.isShowing());
        });
    }

    @DisplayName("CTRL + ENTER in the filter text field applies the filter and keeps the selection")
    @Test
    @SuppressWarnings("unchecked")
    void testCtrlEnterInTheTextFieldKeepsTheSelection() {
        runOnFxThread(() -> {
            FilterPopupControl<String> popup = createPopupWithItems();
            show(popup);
            List<SelectableItem<?>> items = List.copyOf((List<SelectableItem<?>>) getListView(popup).getItems());
            items.getFirst().setSelected(true);

            pressControl(getFilterTextField(popup), KeyCode.ENTER);

            assertEquals(Status.APPLY, popup.getStatus());
            assertEquals(items.subList(0, 1), items.stream().filter(SelectableItem::isSelected).toList());
        });
    }

    @DisplayName("Without a pref width, the popup has the default width from the CSS")
    @Test
    void testDefaultWidth() {
        runOnFxThread(() -> {
            FilterPopupControl<String> popup = new FilterPopupControl<>();
            show(popup);

            // The list view pref width plus the padding of the filter pane.
            double expectedWidth = Font.getDefault().getSize() * (33.333333 + 2 * 0.333333);
            assertEquals(expectedWidth, getFilterPane(popup).getWidth(), 1);
        });
    }

    @DisplayName("Dragging over the items toggles them")
    @Test
    void testDraggingOverTheItemsTogglesThem() {
        runOnFxThread(() -> {
            FilterPopupControl<String> popup = createPopupWithItems();
            show(popup);
            List<Node> cells = getFilledCells(popup);

            cells.forEach(cell -> Event.fireEvent(cell, new MouseDragEvent(MouseDragEvent.MOUSE_DRAG_ENTERED, 0, 0, 0,
                    0, MouseButton.PRIMARY, 1, false, false, false, false, true, true, false, false, true, null, null)));

            assertEquals(2, cells.size());
            assertTrue(getListView(popup).getItems().stream().allMatch(item -> ((SelectableItem<?>) item).isSelected()));
        });
    }

    @DisplayName("ENTER does not apply the filter, although the apply button is the default button")
    @Test
    void testEnterDoesNotApply() {
        runOnFxThread(() -> {
            FilterPopupControl<String> popup = createPopupWithItems();
            show(popup);

            ((SelectableItem<?>) getListView(popup).getItems().getFirst()).setSelected(true);

            pressKey(getFilterPane(popup), KeyCode.ENTER, false);

            assertTrue(popup.isShowing());
        });
    }

    @DisplayName("ENTER in the filter text field selects all items, another ENTER deselects them")
    @Test
    void testEnterTogglesTheSelection() {
        runOnFxThread(() -> {
            FilterPopupControl<String> popup = createPopupWithItems();
            show(popup);

            ListView<?> listView = getListView(popup);
            SelectableItem<?> selectableItem = (SelectableItem<?>) listView.getItems().getFirst();
            selectableItem.setSelected(true);
            TextField filterTextField = getFilterTextField(popup);

            pressKey(filterTextField, KeyCode.ENTER, false);
            assertTrue(listView.getItems().stream().allMatch(item -> ((SelectableItem<?>) item).isSelected()));

            pressKey(filterTextField, KeyCode.ENTER, false);
            assertTrue(listView.getItems().stream().noneMatch(item -> ((SelectableItem<?>) item).isSelected()));
        });
    }

    @DisplayName("ENTER in the filter text field with a text selects only the matching items")
    @Test
    void testEnterWithAFilterTextSelectsOnlyTheMatchingItems() {
        runOnFxThread(() -> {
            FilterPopupControl<String> popup = createPopupWithItems();
            show(popup);
            TextField filterTextField = getFilterTextField(popup);

            filterTextField.setText("B");
            pressKey(filterTextField, KeyCode.ENTER, false);
            filterTextField.setText("");

            List<?> items = getListView(popup).getItems();
            assertFalse(((SelectableItem<?>) items.get(0)).isSelected());
            assertTrue(((SelectableItem<?>) items.get(1)).isSelected());
        });
    }

    @DisplayName("ESCAPE in the item list hides the popup")
    @Test
    void testEscapeInTheItemListHides() {
        runOnFxThread(() -> {
            FilterPopupControl<String> popup = createPopupWithItems();
            show(popup);

            pressKey(getListView(popup), KeyCode.ESCAPE, false);

            assertFalse(popup.isShowing());
        });
    }

    @DisplayName("ESCAPE in the filter text field hides the popup")
    @Test
    void testEscapeInTheTextFieldHides() {
        runOnFxThread(() -> {
            FilterPopupControl<String> popup = createPopupWithItems();
            show(popup);

            pressKey(getFilterTextField(popup), KeyCode.ESCAPE, false);

            assertFalse(popup.isShowing());
        });
    }

    @DisplayName("Cells of items which do not match the filter text are cleared")
    @Test
    void testFilteredOutItemsAreCleared() {
        runOnFxThread(() -> {
            FilterPopupControl<String> popup = createPopupWithItems();
            show(popup);
            assertEquals(2, getFilledCells(popup).size());

            getFilterTextField(popup).setText("A");

            assertEquals(1, getFilledCells(popup).size());
        });
    }

    @DisplayName("SPACE and ENTER in the item list toggle the selected item, without hiding the popup")
    @ParameterizedTest
    @EnumSource(value = KeyCode.class, names = {"SPACE", "ENTER"})
    void testKeyInTheItemListTogglesTheSelectedItem(KeyCode code) {
        runOnFxThread(() -> {
            FilterPopupControl<String> popup = createPopupWithItems();
            show(popup);
            ListView<?> listView = getListView(popup);
            listView.getSelectionModel().select(0);
            SelectableItem<?> selectableItem = (SelectableItem<?>) listView.getItems().getFirst();

            pressKey(listView, code, false);
            assertTrue(selectableItem.isSelected());

            pressKey(listView, code, false);
            assertFalse(selectableItem.isSelected());
            assertTrue(popup.isShowing());
        });
    }

    @DisplayName("ENTER, TAB and ESCAPE in the popup are not redirected to the owner")
    @ParameterizedTest
    @EnumSource(value = KeyCode.class, names = {"ENTER", "TAB", "ESCAPE"})
    void testKeyIsNotRedirectedToTheOwner(KeyCode code) {
        runOnFxThread(() -> {
            FilterPopupControl<String> popup = createPopupWithItems();
            Label owner = show(popup);

            AtomicBoolean ownerPressed = new AtomicBoolean();
            owner.setOnKeyPressed(_ -> ownerPressed.set(true));

            pressKey(owner, code, false);

            assertFalse(ownerPressed.get());
        });
    }

    @DisplayName("Typing a letter in the item list focuses the filter text field")
    @Test
    void testLetterInTheItemListFocusesTheTextField() {
        runOnFxThread(() -> {
            FilterPopupControl<String> popup = createPopupWithItems();
            show(popup);
            getListView(popup).requestFocus();

            pressKey(getListView(popup), KeyCode.B, false);

            assertTrue(getFilterTextField(popup).isFocused());
        });
    }

    @DisplayName("The popup looks like a context menu of the theme")
    @Test
    void testLooksLikeAContextMenu() {
        runOnFxThread(() -> {
            FilterPopupControl<String> popup = new FilterPopupControl<>();
            show(popup);
            ContextMenu contextMenu = new ContextMenu(new MenuItem("Item"));
            contextMenu.show(getFilterPane(popup), 0, 0);

            assertEquals(((Region) contextMenu.getSkin().getNode()).getBackground(), getFilterPane(popup).getBackground());
            contextMenu.hide();
        });
    }

    @DisplayName("The pref width and pref height of the popup are used by the filter pane")
    @Test
    void testPrefSize() {
        runOnFxThread(() -> {
            FilterPopupControl<String> popup = new FilterPopupControl<>();
            popup.setPrefWidth(1600);
            popup.setPrefHeight(500);
            show(popup);

            Region filterPane = getFilterPane(popup);
            assertEquals(1600, filterPane.getWidth());
            assertEquals(500, filterPane.getHeight());
        });
    }

    @DisplayName("A right click on an item does not toggle it")
    @Test
    void testRightClickOnAnItemDoesNotToggleIt() {
        runOnFxThread(() -> {
            FilterPopupControl<String> popup = createPopupWithItems();
            show(popup);

            click(getFilledCells(popup).getFirst(), MouseButton.SECONDARY, false);

            assertFalse(((SelectableItem<?>) getListView(popup).getItems().getFirst()).isSelected());
        });
    }

    @DisplayName("The select all checkbox follows the selected items")
    @Test
    void testSelectAllCheckBoxFollowsTheSelectedItems() {
        runOnFxThread(() -> {
            FilterPopupControl<String> popup = createPopupWithItems();
            show(popup);
            CheckBox selectAllCheckBox = (CheckBox) getFilterPane(popup).lookup(".check-box");
            List<?> items = getListView(popup).getItems();

            ((SelectableItem<?>) items.get(0)).setSelected(true);
            assertTrue(selectAllCheckBox.isIndeterminate());

            ((SelectableItem<?>) items.get(1)).setSelected(true);
            assertFalse(selectAllCheckBox.isIndeterminate());
            assertTrue(selectAllCheckBox.isSelected());
        });
    }

    @DisplayName("The select all checkbox selects the matching items of every search, also when some are selected")
    @Test
    void testSelectAllCheckBoxSelectsTheMatchingItemsOfEverySearch() {
        runOnFxThread(() -> {
            FilterPopupControl<String> popup = createPopupWithItems();
            show(popup);
            TextField filterTextField = getFilterTextField(popup);
            CheckBox selectAllCheckBox = (CheckBox) getFilterPane(popup).lookup(".check-box");

            filterTextField.setText("A");
            selectAllCheckBox.fire();
            filterTextField.setText("B");
            selectAllCheckBox.fire();
            filterTextField.setText("");

            assertTrue(getListView(popup).getItems().stream().allMatch(item -> ((SelectableItem<?>) item).isSelected()));
        });
    }

    @DisplayName("The set filter strategy decides which items match the filter text")
    @Test
    void testSetFilterStrategyDecidesWhichItemsMatch() {
        runOnFxThread(() -> {
            FilterPopupControl<String> popup = createPopupWithItems();
            popup.setFilterStrategy(text -> itemText -> !itemText.equalsIgnoreCase(text));
            show(popup);

            getFilterTextField(popup).setText("A");

            assertEquals(1, getListView(popup).getItems().size());
            assertEquals("B", ((SelectableItem<?>) getListView(popup).getItems().getFirst()).getItemText());
        });
    }

    @DisplayName("TAB in the filter text field moves the focus inside the popup")
    @Test
    void testTabMovesTheFocusInsideThePopup() {
        runOnFxThread(() -> {
            FilterPopupControl<String> popup = new FilterPopupControl<>();
            show(popup);

            TextField filterTextField = getFilterTextField(popup);
            filterTextField.requestFocus();

            pressKey(filterTextField, KeyCode.TAB, false);

            Node focusOwner = filterTextField.getScene().getFocusOwner();
            assertNotSame(filterTextField, focusOwner);
        });
    }

    private static FilterStrategy createNotEqualStrategy() {
        return new FilterStrategy() {

            @Override
            public Predicate<String> createMatcher(String text) {
                return itemText -> !itemText.equals(text);
            }

            @Override
            public String normalize(String text) {
                return text;
            }
        };
    }

    private static FilterPopupControl<String> createPopupWithItems() {
        FilterPopupControl<String> popup = new FilterPopupControl<>();
        List<String> items = List.of("A", "B");
        popup.setBackingItems(items);
        popup.setItems(items);
        return popup;
    }

    private static List<Node> getFilledCells(FilterPopupControl<String> popup) {
        ListView<?> listView = getListView(popup);
        listView.layout();
        return listView.lookupAll(".list-cell").stream().filter(cell -> ((ListCell<?>) cell).getGraphic() != null)
                .toList();
    }

    private static Region getFilterPane(FilterPopupControl<String> popup) {
        return (Region) popup.getSkin().getNode();
    }

    private static TextField getFilterTextField(FilterPopupControl<String> popup) {
        return (TextField) getFilterPane(popup).lookup(".text-field");
    }

    private static ListView<?> getListView(FilterPopupControl<String> popup) {
        return (ListView<?>) getFilterPane(popup).lookup(".list-view");
    }

    private static Label show(FilterPopupControl<String> popup) {
        popup.setReadFunction(String::valueOf);
        Label owner = new Label();
        showInStage(owner, 200, 200);
        popup.show(owner, 0, 0);
        return owner;
    }
}
