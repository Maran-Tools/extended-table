package tools.maran.extendedtable.data;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.Event;
import javafx.scene.Node;
import javafx.scene.control.Control;
import javafx.scene.control.IndexedCell;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableColumnBase;
import javafx.scene.control.TablePosition;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeTableCell;
import javafx.scene.control.TreeTableColumn;
import javafx.scene.control.TreeTablePosition;
import javafx.scene.layout.Region;

import tools.maran.extendedtable.filter.popup.FilterPopupControl;
import tools.maran.extendedtable.table.common.ExtendedTable;
import tools.maran.extendedtable.tableview.ExtendedTableView;
import tools.maran.extendedtable.tableview.cell.ComboBoxTableCell;
import tools.maran.extendedtable.tableview.cell.ExtendedTableCell;
import tools.maran.extendedtable.tableview.cell.GenericTextAreaTableCell;
import tools.maran.extendedtable.tableview.column.AbstractFilterTableColumn;
import tools.maran.extendedtable.tableview.column.CheckBoxTableColumn;
import tools.maran.extendedtable.tableview.column.DoubleTableColumn;
import tools.maran.extendedtable.tableview.column.GenericTableColumn;
import tools.maran.extendedtable.tableview.column.IntegerTableColumn;
import tools.maran.extendedtable.tableview.column.LongTableColumn;
import tools.maran.extendedtable.tableview.column.StringTableColumn;
import tools.maran.extendedtable.treetableview.ExtendedTreeTableView;
import tools.maran.extendedtable.treetableview.cell.ComboBoxTreeTableCell;
import tools.maran.extendedtable.treetableview.cell.ExtendedTreeTableCell;
import tools.maran.extendedtable.treetableview.cell.GenericTextAreaTreeTableCell;
import tools.maran.extendedtable.treetableview.column.AbstractFilterTreeTableColumn;
import tools.maran.extendedtable.treetableview.column.CheckBoxTreeTableColumn;
import tools.maran.extendedtable.treetableview.column.DoubleTreeTableColumn;
import tools.maran.extendedtable.treetableview.column.GenericTreeTableColumn;
import tools.maran.extendedtable.treetableview.column.IntegerTreeTableColumn;
import tools.maran.extendedtable.treetableview.column.LongTreeTableColumn;
import tools.maran.extendedtable.treetableview.column.StringTreeTableColumn;

/// The table types every table test runs against.
public enum TableType {
    TABLE_VIEW(".table-cell") {
        @Override
        public ItemTable<Object> createItemTable() {
            return new ItemTable<>(new ExtendedTableView<>(), Object::new);
        }

        @Override
        public FilterTableFixture createFixture() {
            return new TableViewFixture();
        }

        @Override
        public TableColumnBase<?, ?> createColumn(String text, String value, Supplier<Node> cellGraphicFactory) {
            TableColumn<Row, String> column = new TableColumn<>(text);
            column.setCellValueFactory(_ -> new SimpleStringProperty(value));
            column.setCellFactory(_ -> new ExtendedTableCell<>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);

                    setText(empty ? null : item);
                    setGraphic(empty ? null : cellGraphicFactory.get());
                }
            });
            return column;
        }

        @Override
        public TableColumnBase<?, ?> createNestedColumn(String text, TableColumnBase<?, ?>... children) {
            TableColumn<Row, ?> column = new TableColumn<>(text);
            column.getColumns().addAll((List) List.of(children));
            return column;
        }

        @Override
        public TableColumnBase<?, ?> createCheckBoxColumn() {
            CheckBoxTableColumn<Row> column = new CheckBoxTableColumn<>();
            column.setReadFunction(row -> row.first() == null ? null : Boolean.valueOf(row.first()));
            column.setWriteFunction((row, value) -> row.setFirst(value.toString()));
            return column;
        }

        @Override
        public TableColumnBase<?, ?> createComboBoxColumn(List<String> values) {
            GenericTableColumn<Row, String> column = new GenericTableColumn<>() {
                @Override
                protected ExtendedTableCell<Row, String> createTableCell() {
                    ComboBoxTableCell<Row, String> cell = new ComboBoxTableCell<>(
                            FXCollections.observableArrayList(values));
                    cell.setReadFunction(value -> value);
                    return cell;
                }
            };
            column.setReadFunction(Row::second);
            column.setWriteFunction(Row::setSecond);
            return column;
        }

        @Override
        public Control createTable(List<TableColumnBase<?, ?>> columns, List<Row> rows) {
            ExtendedTableView<Row> table = new ExtendedTableView<>(FXCollections.observableArrayList(rows));
            columns.forEach(column -> table.getColumns().add((TableColumn) column));
            return table;
        }

        @Override
        public void setEditable(Control table, boolean editable) {
            ((ExtendedTableView<?>) table).setEditable(editable);
        }

        @Override
        public TableColumnBase<?, ?> createColumnWithoutFromStringConverter() {
            GenericTableColumn<Row, String> column = new GenericTableColumn<>();
            column.setReadFunction(Row::first);
            column.setWriteFunction(Row::setFirst);
            column.setToStringConverter(value -> value);
            return column;
        }

        private static <T> TableColumnBase<?, ?> createNumberColumn(GenericTableColumn<Row, T> column,
                Function<String, T> parser) {
            column.setReadFunction(row -> row.first() == null ? null : parser.apply(row.first()));
            column.setWriteFunction((row, value) -> row.setFirst(value == null ? null : value.toString()));
            return column;
        }

        @Override
        public List<TableColumnBase<?, ?>> createNumberColumns() {
            return List.of(createNumberColumn(new IntegerTableColumn<>(), Integer::valueOf),
                    createNumberColumn(new LongTableColumn<>(), Long::valueOf),
                    createNumberColumn(new DoubleTableColumn<>(), Double::valueOf));
        }

        @Override
        public TableColumnBase<?, ?> createStringColumn() {
            StringTableColumn<Row> column = new StringTableColumn<>();
            column.setReadFunction(Row::first);
            column.setWriteFunction(Row::setFirst);
            return column;
        }

        @Override
        public TableColumnBase<?, ?> createTextAreaColumn() {
            GenericTableColumn<Row, String> column = new GenericTableColumn<>() {
                @Override
                protected ExtendedTableCell<Row, String> createTableCell() {
                    GenericTextAreaTableCell<Row, String> cell = new GenericTextAreaTableCell<>();
                    cell.setReadFunction(value -> value);
                    cell.setWriteFunction(text -> text);
                    return cell;
                }
            };
            column.setReadFunction(Row::first);
            column.setWriteFunction(Row::setFirst);
            return column;
        }

        @Override
        public IndexedCell<?> getCell(Control table, int row, TableColumnBase<?, ?> column) {
            return table.lookupAll(getCellSelector()).stream().map(TableCell.class::cast)
                    .filter(cell -> cell.getIndex() == row && cell.getTableColumn() == column).findFirst()
                    .orElseThrow();
        }

        @Override
        public void onEditStart(TableColumnBase<?, ?> column, Runnable handler) {
            column.addEventHandler(TableColumn.editStartEvent(), _ -> handler.run());
        }
    }, TREE_TABLE_VIEW(".tree-table-cell") {
        @Override
        public ItemTable<TreeItem<Object>> createItemTable() {
            return new ItemTable<>(new ExtendedTreeTableView<>(), () -> new TreeItem<>(new Object()));
        }

        @Override
        public FilterTableFixture createFixture() {
            return new TreeTableViewFixture();
        }

        @Override
        public TableColumnBase<?, ?> createColumn(String text, String value, Supplier<Node> cellGraphicFactory) {
            TreeTableColumn<Row, String> column = new TreeTableColumn<>(text);
            column.setCellValueFactory(_ -> new SimpleStringProperty(value));
            column.setCellFactory(_ -> new ExtendedTreeTableCell<>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);

                    setText(empty ? null : item);
                    setGraphic(empty ? null : cellGraphicFactory.get());
                }
            });
            return column;
        }

        @Override
        public TableColumnBase<?, ?> createNestedColumn(String text, TableColumnBase<?, ?>... children) {
            TreeTableColumn<Row, ?> column = new TreeTableColumn<>(text);
            column.getColumns().addAll((List) List.of(children));
            return column;
        }

        @Override
        public TableColumnBase<?, ?> createCheckBoxColumn() {
            CheckBoxTreeTableColumn<Row> column = new CheckBoxTreeTableColumn<>();
            column.setReadFunction(row -> row.first() == null ? null : Boolean.valueOf(row.first()));
            column.setWriteFunction((row, value) -> row.setFirst(value.toString()));
            return column;
        }

        @Override
        public TableColumnBase<?, ?> createComboBoxColumn(List<String> values) {
            GenericTreeTableColumn<Row, String> column = new GenericTreeTableColumn<>() {
                @Override
                protected ExtendedTreeTableCell<Row, String> createTreeTableCell() {
                    ComboBoxTreeTableCell<Row, String> cell = new ComboBoxTreeTableCell<>(
                            FXCollections.observableArrayList(values));
                    cell.setReadFunction(value -> value);
                    return cell;
                }
            };
            column.setReadFunction(Row::second);
            column.setWriteFunction(Row::setSecond);
            return column;
        }

        @Override
        public Control createTable(List<TableColumnBase<?, ?>> columns, List<Row> rows) {
            ExtendedTreeTableView<Row> table = new ExtendedTreeTableView<>();
            table.setItems(FXCollections.observableArrayList(rows.stream().map(TreeItem::new).toList()));
            columns.forEach(column -> table.getColumns().add((TreeTableColumn) column));
            return table;
        }

        @Override
        public void setEditable(Control table, boolean editable) {
            ((ExtendedTreeTableView<?>) table).setEditable(editable);
        }

        @Override
        public TableColumnBase<?, ?> createColumnWithoutFromStringConverter() {
            GenericTreeTableColumn<Row, String> column = new GenericTreeTableColumn<>();
            column.setReadFunction(Row::first);
            column.setWriteFunction(Row::setFirst);
            column.setToStringConverter(value -> value);
            return column;
        }

        private static <T> TableColumnBase<?, ?> createNumberColumn(GenericTreeTableColumn<Row, T> column,
                Function<String, T> parser) {
            column.setReadFunction(row -> row.first() == null ? null : parser.apply(row.first()));
            column.setWriteFunction((row, value) -> row.setFirst(value == null ? null : value.toString()));
            return column;
        }

        @Override
        public List<TableColumnBase<?, ?>> createNumberColumns() {
            return List.of(createNumberColumn(new IntegerTreeTableColumn<>(), Integer::valueOf),
                    createNumberColumn(new LongTreeTableColumn<>(), Long::valueOf),
                    createNumberColumn(new DoubleTreeTableColumn<>(), Double::valueOf));
        }

        @Override
        public TableColumnBase<?, ?> createStringColumn() {
            StringTreeTableColumn<Row> column = new StringTreeTableColumn<>();
            column.setReadFunction(Row::first);
            column.setWriteFunction(Row::setFirst);
            return column;
        }

        @Override
        public TableColumnBase<?, ?> createTextAreaColumn() {
            GenericTreeTableColumn<Row, String> column = new GenericTreeTableColumn<>() {
                @Override
                protected ExtendedTreeTableCell<Row, String> createTreeTableCell() {
                    GenericTextAreaTreeTableCell<Row, String> cell = new GenericTextAreaTreeTableCell<>();
                    cell.setReadFunction(value -> value);
                    cell.setWriteFunction(text -> text);
                    return cell;
                }
            };
            column.setReadFunction(Row::first);
            column.setWriteFunction(Row::setFirst);
            return column;
        }

        @Override
        public IndexedCell<?> getCell(Control table, int row, TableColumnBase<?, ?> column) {
            return table.lookupAll(getCellSelector()).stream().map(TreeTableCell.class::cast)
                    .filter(cell -> cell.getIndex() == row && cell.getTableColumn() == column).findFirst()
                    .orElseThrow();
        }

        @Override
        public void onEditStart(TableColumnBase<?, ?> column, Runnable handler) {
            column.addEventHandler(TreeTableColumn.editStartEvent(), _ -> handler.run());
        }
    };

    private final String cellSelector;

    TableType(String cellSelector) {
        this.cellSelector = cellSelector;
    }

    /// Adds the given child column to the given column.
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addNestedColumn(TableColumnBase<?, ?> column, TableColumnBase<?, ?> child) {
        ((ObservableList) column.getColumns()).add(child);
    }

    /// Creates a checkbox column, which reads and writes the first value of a [Row].
    public abstract TableColumnBase<?, ?> createCheckBoxColumn();

    /// Creates a column with an [ExtendedTableCell] or [ExtendedTreeTableCell], which shows the given value and a
    /// graphic from the given factory in every non-empty cell.
    public abstract TableColumnBase<?, ?> createColumn(String text, String value, Supplier<Node> cellGraphicFactory);

    /// Creates a column with an [ExtendedTableCell] or [ExtendedTreeTableCell], which shows the given value.
    public TableColumnBase<?, ?> createColumn(String text, String value) {
        return createColumn(text, value, () -> null);
    }

    /// Creates a column, which reads and writes the first value of a [Row], but can not convert a typed text.
    public abstract TableColumnBase<?, ?> createColumnWithoutFromStringConverter();

    /// Creates the given number of columns with the given width.
    public List<TableColumnBase<?, ?>> createColumns(int count, double width) {
        return IntStream.range(0, count)
                .<TableColumnBase<?, ?>>mapToObj(i -> createColumn("Column " + i, "Value"))
                .peek(column -> column.setPrefWidth(width)).toList();
    }

    /// Creates an editable combobox column with the given values, which reads and writes the second value of a [Row].
    public abstract TableColumnBase<?, ?> createComboBoxColumn(List<String> values);

    public abstract FilterTableFixture createFixture();

    public abstract ItemTable<?> createItemTable();

    /// Creates a column which contains the given child columns.
    public abstract TableColumnBase<?, ?> createNestedColumn(String text, TableColumnBase<?, ?>... children);

    /// Creates an editable integer, long and double column, which read and write the first value of a [Row].
    public abstract List<TableColumnBase<?, ?>> createNumberColumns();

    /// Creates an editable string column, which reads and writes the first value of a [Row].
    public abstract TableColumnBase<?, ?> createStringColumn();

    /// Creates a table with the given columns and rows.
    public abstract Control createTable(List<TableColumnBase<?, ?>> columns, List<Row> rows);

    /// Creates a table with the given columns and two rows.
    public Control createTable(List<TableColumnBase<?, ?>> columns) {
        return createTable(columns, List.of(new Row("1", "1", "1"), new Row("2", "2", "2")));
    }

    /// Creates an editable column, which edits the first value of a [Row] with a text area.
    public abstract TableColumnBase<?, ?> createTextAreaColumn();

    /// Selects and edits the cell of the given row and column inside the table.
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void edit(Control table, int row, TableColumnBase<?, ?> column) {
        select(table, row, column);
        ((ExtendedTable) table).edit(row, column);
    }

    /// Focuses the cell of the given row and column inside the table.
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void focus(Control table, int row, TableColumnBase<?, ?> column) {
        ((ExtendedTable) table).getFocusModel().focus(row, column);
    }

    /// Returns the cell of the given row and column inside the table.
    public abstract IndexedCell<?> getCell(Control table, int row, TableColumnBase<?, ?> column);

    /// Returns the CSS selector of the cells inside a table created by [#createTable(List)].
    public String getCellSelector() {
        return cellSelector;
    }

    /// Calls the handler whenever a cell of the given column starts to edit.
    public abstract void onEditStart(TableColumnBase<?, ?> column, Runnable handler);

    /// Scrolls as little as possible, so that the cell at the given row and column of the table is fully visible.
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void scrollIntoView(Control table, int row, TableColumnBase<?, ?> column) {
        ((ExtendedTable) table).scrollIntoView(row, column);
    }

    /// Selects the cell of the given row and column inside the table.
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void select(Control table, int row, TableColumnBase<?, ?> column) {
        ((ExtendedTable) table).getSelectionModel().select(row, column);
    }

    /// Replaces the columns of the table with the given columns.
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void setColumns(Control table, TableColumnBase<?, ?>... columns) {
        ((ObservableList) ((ExtendedTable<?>) table).getColumns()).setAll(List.of(columns));
    }

    public abstract void setEditable(Control table, boolean editable);

    public void setFixedColumnCount(Control table, int count) {
        ((ExtendedTable<?>) table).setFixedColumnCount(count);
    }

    public record ItemTable<T>(ExtendedTable<T> table, Supplier<T> newItemFactory) {

        public List<T> newItems(int count) {
            return Stream.generate(newItemFactory).limit(count).toList();
        }
    }

    /// [FilterTableFixture] for the [ExtendedTableView].
    static final class TableViewFixture implements FilterTableFixture {

        private final ExtendedTableView<Row> tableView = new ExtendedTableView<>();

        TableViewFixture() {
            tableView.getColumns().addAll(List.of(createColumn("Column 1", Row::first, Row::setFirst),
                    createColumn("Column 2", Row::second, Row::setSecond),
                    createColumn("Column 3", Row::third, Row::setThird)));
        }

        @Override
        public void addBackingRow(int index, Row row) {
            tableView.getBackingItems().add(index, row);
        }

        @Override
        public void addVisibleRow(int index, Row row) {
            tableView.getItems().add(index, row);
        }

        @Override
        public void commitValue(int rowIndex, int columnIndex, String value) {
            TableColumn<Row, String> column = (TableColumn<Row, String>) tableView.getColumns().get(columnIndex);
            TablePosition<Row, String> position = new TablePosition<>(tableView, rowIndex, column);

            Event.fireEvent(column,
                    new TableColumn.CellEditEvent<>(tableView, position, TableColumn.editCommitEvent(), value));
        }

        @Override
        public void enableValidation(int columnIndex, Predicate<String> validator) {
            ((StringTableColumn<Row>) tableView.getColumns().get(columnIndex)).setValidator(validator);
            tableView.setValidationEnabled(true);
        }

        @Override
        public void filter(int columnIndex, List<Row> rows) {
            tableView.filter((AbstractFilterTableColumn<Row, ?>) tableView.getColumns().get(columnIndex), rows);
        }

        @Override
        public List<Row> getBackingRows() {
            return List.copyOf(tableView.getBackingItems());
        }

        @Override
        public FilterPopupControl<?> getFilterPopup(int columnIndex) {
            return ((AbstractFilterTableColumn<Row, ?>) tableView.getColumns().get(columnIndex)).getFilterPopup();
        }

        @Override
        public Region getTable() {
            return tableView;
        }

        @Override
        public List<Row> getVisibleRows() {
            return List.copyOf(tableView.getItems());
        }

        @Override
        public boolean isColumnFiltered(int columnIndex) {
            return ((AbstractFilterTableColumn<Row, ?>) tableView.getColumns().get(columnIndex)).isFiltered();
        }

        @Override
        public boolean isFiltered() {
            return tableView.isFiltered();
        }

        @Override
        public boolean isSortedBy(int columnIndex) {
            return tableView.getSortOrder().contains(tableView.getColumns().get(columnIndex));
        }

        @Override
        public boolean isValid() {
            return tableView.isValid();
        }

        @Override
        public void moveColumn(int fromIndex, int toIndex) {
            List<TableColumn<Row, ?>> columns = new ArrayList<>(tableView.getColumns());
            columns.add(toIndex, columns.remove(fromIndex));
            tableView.getColumns().setAll(columns);
        }

        @Override
        public void refreshFilter(int columnIndex) {
            ((AbstractFilterTableColumn<Row, ?>) tableView.getColumns().get(columnIndex)).refreshFilter();
        }

        @Override
        public void removeBackingRow(int index) {
            tableView.getBackingItems().remove(index);
        }

        @Override
        public void removeBackingRow(Row row) {
            tableView.getBackingItems().removeIf(item -> item == row);
        }

        @Override
        public void removeColumn(int columnIndex) {
            tableView.getColumns().remove(columnIndex);
        }

        @Override
        public void removeVisibleRow(Row row) {
            tableView.getItems().removeIf(item -> item == row);
        }

        @Override
        public void replaceBackingRow(Row oldRow, Row newRow) {
            ObservableList<Row> backingItems = tableView.getBackingItems();
            for (int i = 0; i < backingItems.size(); i++) {
                if (backingItems.get(i) == oldRow) {
                    backingItems.set(i, newRow);
                    return;
                }
            }
        }

        @Override
        public void setBackingRows(List<Row> rows) {
            tableView.getBackingItems().setAll(rows);
        }

        @Override
        public void setColumnVisible(int columnIndex, boolean visible) {
            tableView.getColumns().get(columnIndex).setVisible(visible);
        }

        @Override
        public void setFilterComparator(int columnIndex, Comparator<Row> comparator) {
            ((AbstractFilterTableColumn<Row, ?>) tableView.getColumns().get(columnIndex)).setFilterPopupFactory(() -> {
                FilterPopupControl<Row> popupControl = new FilterPopupControl<>();
                popupControl.setComparator(comparator);
                return popupControl;
            });
        }

        @Override
        public void setFilteringDisabled(int columnIndex, boolean disabled) {
            ((AbstractFilterTableColumn<Row, ?>) tableView.getColumns().get(columnIndex)).setFilteringDisabled(
                    disabled);
        }

        @Override
        public void setRows(List<Row> rows) {
            tableView.setItems(FXCollections.observableArrayList(rows));
        }

        @Override
        public void sortBackingRows(Comparator<Row> comparator) {
            FXCollections.sort(tableView.getBackingItems(), comparator);
        }

        @Override
        public void sortDescendingBy(int columnIndex) {
            TableColumn<Row, ?> column = tableView.getColumns().get(columnIndex);
            column.setSortable(true);
            column.setSortType(TableColumn.SortType.DESCENDING);
            tableView.getSortOrder().setAll(column);
        }

        @Override
        public void sortVisibleRows(Comparator<Row> comparator) {
            tableView.getItems().sort(comparator);
        }

        private StringTableColumn<Row> createColumn(String text, Function<Row, String> readFunction,
                BiConsumer<Row, String> writeFunction) {
            StringTableColumn<Row> column = new StringTableColumn<>(text);
            column.setReadFunction(readFunction::apply);
            column.setWriteFunction(writeFunction);
            return column;
        }
    }

    /// [FilterTableFixture] for the [ExtendedTreeTableView], with the rows as flat children of the root.
    static final class TreeTableViewFixture implements FilterTableFixture {

        private final ExtendedTreeTableView<Row> treeTableView = new ExtendedTreeTableView<>();

        TreeTableViewFixture() {
            treeTableView.getColumns().addAll(List.of(createColumn("Column 1", Row::first, Row::setFirst),
                    createColumn("Column 2", Row::second, Row::setSecond),
                    createColumn("Column 3", Row::third, Row::setThird)));
        }

        @Override
        public void addBackingRow(int index, Row row) {
            treeTableView.getBackingItems().add(index, new TreeItem<>(row));
        }

        @Override
        public void addVisibleRow(int index, Row row) {
            treeTableView.getRoot().getChildren().add(index, new TreeItem<>(row));
        }

        @Override
        public void commitValue(int rowIndex, int columnIndex, String value) {
            TreeTableColumn<Row, String> column = (TreeTableColumn<Row, String>) treeTableView.getColumns()
                    .get(columnIndex);
            TreeTablePosition<Row, String> position = new TreeTablePosition<>(treeTableView, rowIndex, column);

            Event.fireEvent(column,
                    new TreeTableColumn.CellEditEvent<>(treeTableView, position, TreeTableColumn.editCommitEvent(),
                            value));
        }

        @Override
        public void enableValidation(int columnIndex, Predicate<String> validator) {
            ((StringTreeTableColumn<Row>) treeTableView.getColumns().get(columnIndex)).setValidator(validator);
            treeTableView.setValidationEnabled(true);
        }

        @Override
        public void filter(int columnIndex, List<Row> rows) {
            treeTableView.filter((AbstractFilterTreeTableColumn<Row, ?>) treeTableView.getColumns().get(columnIndex),
                    toTreeItems(rows));
        }

        @Override
        public List<Row> getBackingRows() {
            return treeTableView.getBackingItems().stream().map(TreeItem::getValue).toList();
        }

        @Override
        public FilterPopupControl<?> getFilterPopup(int columnIndex) {
            return ((AbstractFilterTreeTableColumn<Row, ?>) treeTableView.getColumns()
                    .get(columnIndex)).getFilterPopup();
        }

        @Override
        public Region getTable() {
            return treeTableView;
        }

        @Override
        public List<Row> getVisibleRows() {
            return treeTableView.getItems().stream().map(TreeItem::getValue).toList();
        }

        @Override
        public boolean isColumnFiltered(int columnIndex) {
            return ((AbstractFilterTreeTableColumn<Row, ?>) treeTableView.getColumns().get(columnIndex)).isFiltered();
        }

        @Override
        public boolean isFiltered() {
            return treeTableView.isFiltered();
        }

        @Override
        public boolean isSortedBy(int columnIndex) {
            return treeTableView.getSortOrder().contains(treeTableView.getColumns().get(columnIndex));
        }

        @Override
        public boolean isValid() {
            return treeTableView.isValid();
        }

        @Override
        public void moveColumn(int fromIndex, int toIndex) {
            List<TreeTableColumn<Row, ?>> columns = new ArrayList<>(treeTableView.getColumns());
            columns.add(toIndex, columns.remove(fromIndex));
            treeTableView.getColumns().setAll(columns);
        }

        @Override
        public void refreshFilter(int columnIndex) {
            ((AbstractFilterTreeTableColumn<Row, ?>) treeTableView.getColumns().get(columnIndex)).refreshFilter();
        }

        @Override
        public void removeBackingRow(int index) {
            treeTableView.getBackingItems().remove(index);
        }

        @Override
        public void removeBackingRow(Row row) {
            treeTableView.getBackingItems().removeIf(item -> item.getValue() == row);
        }

        @Override
        public void removeColumn(int columnIndex) {
            treeTableView.getColumns().remove(columnIndex);
        }

        @Override
        public void removeVisibleRow(Row row) {
            treeTableView.getRoot().getChildren().removeIf(item -> item.getValue() == row);
        }

        @Override
        public void replaceBackingRow(Row oldRow, Row newRow) {
            ObservableList<TreeItem<Row>> backingItems = treeTableView.getBackingItems();
            for (int i = 0; i < backingItems.size(); i++) {
                if (backingItems.get(i).getValue() == oldRow) {
                    backingItems.set(i, new TreeItem<>(newRow));
                    return;
                }
            }
        }

        @Override
        public void setBackingRows(List<Row> rows) {
            treeTableView.getBackingItems().setAll(toTreeItems(rows));
        }

        @Override
        public void setColumnVisible(int columnIndex, boolean visible) {
            treeTableView.getColumns().get(columnIndex).setVisible(visible);
        }

        @Override
        public void setFilterComparator(int columnIndex, Comparator<Row> comparator) {
            ((AbstractFilterTreeTableColumn<Row, ?>) treeTableView.getColumns().get(columnIndex)).setFilterPopupFactory(
                    () -> {
                        FilterPopupControl<TreeItem<Row>> popupControl = new FilterPopupControl<>();
                        popupControl.setComparator(Comparator.comparing(TreeItem::getValue, comparator));
                        return popupControl;
                    });
        }

        @Override
        public void setFilteringDisabled(int columnIndex, boolean disabled) {
            ((AbstractFilterTreeTableColumn<Row, ?>) treeTableView.getColumns().get(columnIndex)).setFilteringDisabled(
                    disabled);
        }

        @Override
        public void setRows(List<Row> rows) {
            treeTableView.setItems(FXCollections.observableArrayList(rows.stream().map(TreeItem::new).toList()));
        }

        @Override
        public void sortBackingRows(Comparator<Row> comparator) {
            FXCollections.sort(treeTableView.getBackingItems(), Comparator.comparing(TreeItem::getValue, comparator));
        }

        @Override
        public void sortDescendingBy(int columnIndex) {
            TreeTableColumn<Row, ?> column = treeTableView.getColumns().get(columnIndex);
            column.setSortable(true);
            column.setSortType(TreeTableColumn.SortType.DESCENDING);
            treeTableView.getSortOrder().setAll(column);
        }

        @Override
        public void sortVisibleRows(Comparator<Row> comparator) {
            treeTableView.getRoot().getChildren().sort(Comparator.comparing(TreeItem::getValue, comparator));
        }

        private StringTreeTableColumn<Row> createColumn(String text, Function<Row, String> readFunction,
                BiConsumer<Row, String> writeFunction) {
            StringTreeTableColumn<Row> column = new StringTreeTableColumn<>(text);
            column.setReadFunction(readFunction::apply);
            column.setWriteFunction(writeFunction);
            return column;
        }

        private List<TreeItem<Row>> toTreeItems(List<Row> rows) {
            Map<Row, TreeItem<Row>> treeItems = new IdentityHashMap<>();
            treeTableView.getBackingItems().forEach(item -> treeItems.put(item.getValue(), item));

            return rows.stream().map(row -> treeItems.computeIfAbsent(row, TreeItem::new)).toList();
        }
    }
}
