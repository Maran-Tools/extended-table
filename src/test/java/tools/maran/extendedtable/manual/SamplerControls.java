package tools.maran.extendedtable.manual;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.function.Supplier;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.DoubleProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.Spinner;
import javafx.scene.control.TableColumnBase;
import javafx.scene.layout.HBox;

import tools.maran.extendedtable.filter.FilterableColumn;
import tools.maran.extendedtable.table.common.ExtendedTable;

/// Header controls of the sampler tables, which work with any [ExtendedTable].
///
/// @author Marius Hanl
final class SamplerControls {

    static final int ITEM_COUNT = 25_000;
    static final PersonGenerator GENERATOR = new PersonGenerator();

    private static final double FIXED_CELL_SIZE = 24;

    private SamplerControls() {
    }

    /// Sets the defaults of the sampler on the given table.
    static void configure(ExtendedTable<?> table, DoubleProperty fixedCellSize) {
        fixedCellSize.set(FIXED_CELL_SIZE);
        table.setFixedColumnCount(2);
        table.setValidationEnabled(true);
        ((Node) table).getStyleClass().add("highlight-invalid");
        setSortable(table.getColumns());
    }

    static <T> MenuButton createActionsButton(ExtendedTable<T> table, IntFunction<List<T>> generator) {
        Supplier<T> newItem = () -> generator.apply(1).getFirst();
        return new MenuButton("Actions", null, createMenuItem("Autosize columns", table::autosizeColumns),
                new SeparatorMenuItem(), createMenuItem("Regenerate",
                () -> table.setItems(FXCollections.observableArrayList(generator.apply(ITEM_COUNT)))),
                createMenuItem("Start filtered", () -> startFiltered(table, generator)), new SeparatorMenuItem(),
                createMenuItem("Add first", () -> add(table, 0, newItem.get())),
                createMenuItem("Add middle", () -> add(table, table.getItems().size() / 2, newItem.get())),
                createMenuItem("Add last", () -> add(table, table.getItems().size(), newItem.get())),
                new SeparatorMenuItem(), createMenuItem("Remove first", () -> remove(table, 0)),
                createMenuItem("Remove middle", () -> remove(table, table.getItems().size() / 2)),
                createMenuItem("Remove last", () -> remove(table, table.getItems().size() - 1)));
    }

    static Node createFixedColumnsSpinner(ExtendedTable<?> table) {
        Spinner<Integer> spinner = new Spinner<>(0, table.getColumns().size(), table.getFixedColumnCount());
        spinner.setPrefWidth(70);
        spinner.valueProperty().addListener((_, _, value) -> table.setFixedColumnCount(value));

        Label label = new Label("Fixed columns");
        label.setLabelFor(spinner);

        HBox spinnerBox = new HBox(4, label, spinner);
        spinnerBox.setAlignment(Pos.CENTER);
        return spinnerBox;
    }

    static MenuButton createOptionsButton(ExtendedTable<?> table, BooleanProperty editable,
            DoubleProperty fixedCellSize) {
        Node tableNode = (Node) table;
        return new MenuButton("Options", null, createToggle("Editable", editable),
                createToggle("Validation", table.validationEnabledProperty()),
                createStyleClassToggle("Highlight editable cells", tableNode, "highlight-editable"),
                createStyleClassToggle("Highlight fixed cells", tableNode, "highlight-fixed"),
                createStyleClassToggle("Highlight invalid cells", tableNode, "highlight-invalid"),
                createToggle("Cell selection", table.getSelectionModel().cellSelectionEnabledProperty()),
                createToggle("Multiple selection", selected -> table.getSelectionModel()
                        .setSelectionMode(selected ? SelectionMode.MULTIPLE : SelectionMode.SINGLE), false),
                createToggle("Fixed cell size", selected -> fixedCellSize.set(selected ? FIXED_CELL_SIZE : 0),
                        fixedCellSize.get() > 0));
    }

    /// Shows whether the table is valid, selects the first invalid row and makes the persons valid or invalid.
    ///
    /// @param persons
    ///         all persons of the table, including the filtered out and collapsed ones
    static MenuButton createValidationButton(ExtendedTable<?> table, Supplier<List<Person>> persons,
            Supplier<Person> firstShownPerson, Runnable showFirstInvalid) {
        MenuItem firstInvalid = createMenuItem("First invalid", showFirstInvalid);
        firstInvalid.disableProperty().bind(table.validProperty());
        MenuItem makeAllValid = createMenuItem("Make all items valid", () -> {
            persons.get().forEach(PersonRules::makeValid);
            table.refresh();
        });
        MenuItem makeFirstInvalid = createMenuItem("Make first item invalid (remove email)", () -> {
            if (!table.getItems().isEmpty()) {
                firstShownPerson.get().setEmail(null);
                table.refresh();
            }
        });

        MenuButton button = new MenuButton(null, null, firstInvalid, new SeparatorMenuItem(), makeAllValid,
                makeFirstInvalid);
        button.textProperty()
                .bind(table.validProperty().map(isValid -> isValid ? "Validation: Valid" : "Validation: Invalid"));
        button.styleProperty().bind(table.validProperty().map(isValid -> isValid ? "" : "-fx-text-fill: #FF3838;"));
        return button;
    }

    static MenuItem createMenuItem(String text, Runnable action) {
        MenuItem menuItem = new MenuItem(text);
        menuItem.setOnAction(_ -> action.run());
        return menuItem;
    }

    static CheckMenuItem createToggle(String text, BooleanProperty property) {
        CheckMenuItem menuItem = new CheckMenuItem(text);
        menuItem.setSelected(property.get());
        property.bindBidirectional(menuItem.selectedProperty());
        return menuItem;
    }

    /// Selects the given row of the given table and focuses the table.
    static void showRow(ExtendedTable<?> table, int row) {
        table.getSelectionModel().clearAndSelect(row);
        ((Node) table).requestFocus();
    }

    /// Adds the item at the given visible index to the backing items.
    private static <T> void add(ExtendedTable<T> table, int index, T item) {
        List<T> items = table.getItems();
        List<T> backingItems = table.getBackingItems();
        if (items.isEmpty()) {
            backingItems.add(item);
            return;
        }
        int backingIndex = index < items.size() ? backingItems.indexOf(items.get(index))
                : backingItems.indexOf(items.getLast()) + 1;
        backingItems.add(backingIndex, item);
    }

    private static CheckMenuItem createStyleClassToggle(String text, Node node, String styleClass) {
        return createToggle(text, selected -> {
            node.getStyleClass().remove(styleClass);
            if (selected) {
                node.getStyleClass().add(styleClass);
            }
        }, node.getStyleClass().contains(styleClass));
    }

    private static CheckMenuItem createToggle(String text, Consumer<Boolean> onSelectionChanged, boolean selected) {
        CheckMenuItem menuItem = new CheckMenuItem(text);
        menuItem.setSelected(selected);
        menuItem.selectedProperty().addListener((_, _, isSelected) -> onSelectionChanged.accept(isSelected));
        return menuItem;
    }

    /// Removes the visible item at the given index from the backing items.
    private static <T> void remove(ExtendedTable<T> table, int index) {
        if (!table.getItems().isEmpty()) {
            table.getBackingItems().remove(table.getItems().get(index));
        }
    }

    private static void setSortable(List<? extends TableColumnBase<?, ?>> columns) {
        for (TableColumnBase<?, ?> column : columns) {
            column.setSortable(true);
            setSortable(column.getColumns());
        }
    }

    /// Shows new items, where only the first 10 items are not filtered out by the first column.
    private static <T> void startFiltered(ExtendedTable<T> table, IntFunction<List<T>> generator) {
        List<T> items = generator.apply(ITEM_COUNT);
        table.setItems(FXCollections.observableArrayList(items));

        FilterableColumn<T> first = (FilterableColumn<T>) table.getVisibleLeafColumns().getFirst();
        table.filter(first, items.subList(0, 10));
    }
}
