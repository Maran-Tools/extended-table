package tools.maran.extendedtable.manual;

import static tools.maran.extendedtable.manual.SamplerControls.GENERATOR;
import static tools.maran.extendedtable.manual.SamplerControls.ITEM_COUNT;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

import javafx.collections.FXCollections;
import javafx.scene.control.TableColumn;

import tools.maran.extendedtable.filter.popup.FilterPopupControl;
import tools.maran.extendedtable.manual.Person.Department;
import tools.maran.extendedtable.tableview.ExtendedTableView;
import tools.maran.extendedtable.tableview.cell.ComboBoxTableCell;
import tools.maran.extendedtable.tableview.cell.ExtendedTableCell;
import tools.maran.extendedtable.tableview.cell.GenericTextAreaTableCell;
import tools.maran.extendedtable.tableview.column.CheckBoxTableColumn;
import tools.maran.extendedtable.tableview.column.DoubleTableColumn;
import tools.maran.extendedtable.tableview.column.GenericTableColumn;
import tools.maran.extendedtable.tableview.column.IntegerTableColumn;
import tools.maran.extendedtable.tableview.column.LongTableColumn;
import tools.maran.extendedtable.tableview.column.StringTableColumn;

/// The [ExtendedTableView] of the [TableSampler].
///
/// @author Marius Hanl
final class TableViewSample {

    private TableViewSample() {
    }

    static ExtendedTableView<Person> create() {
        ExtendedTableView<Person> tableView = new ExtendedTableView<>();
        tableView.setEditable(true);
        tableView.setHeaderText("Persons");
        tableView.getColumns().addAll(createIdColumn(), createNameColumn(), createAgeColumn(), createActiveColumn(),
                createDepartmentColumn(), createSalaryColumn(), createEmailColumn(), createHireDateColumn(),
                createNotesColumn());
        tableView.setItems(FXCollections.observableArrayList(GENERATOR.generate(ITEM_COUNT)));
        SamplerControls.configure(tableView, tableView.fixedCellSizeProperty());

        tableView.getHeaderButtons().addAll(SamplerControls.createFixedColumnsSpinner(tableView),
                SamplerControls.createValidationButton(tableView, tableView::getBackingItems,
                        () -> tableView.getItems().getFirst(), () -> showFirstInvalid(tableView)),
                SamplerControls.createOptionsButton(tableView, tableView.editableProperty(),
                        tableView.fixedCellSizeProperty()),
                SamplerControls.createActionsButton(tableView, GENERATOR::generate));
        return tableView;
    }

    private static CheckBoxTableColumn<Person> createActiveColumn() {
        CheckBoxTableColumn<Person> column = new CheckBoxTableColumn<>("Active");
        column.setReadFunction(Person::active);
        column.setWriteFunction(Person::setActive);
        return column;
    }

    private static IntegerTableColumn<Person> createAgeColumn() {
        IntegerTableColumn<Person> column = new IntegerTableColumn<>("Age");
        column.setReadFunction(Person::age);
        column.setValidator(PersonRules::isValidAge);
        return column;
    }

    private static GenericTableColumn<Person, Department> createDepartmentColumn() {
        GenericTableColumn<Person, Department> column = new GenericTableColumn<>("Department") {

            @Override
            protected ExtendedTableCell<Person, Department> createTableCell() {
                ComboBoxTableCell<Person, Department> cell = new ComboBoxTableCell<>(PersonRules.departments());
                cell.setReadFunction(PersonRules::departmentLabel);
                return cell;
            }
        };
        column.setReadFunction(Person::department);
        column.setWriteFunction(Person::setDepartment);
        column.setToStringConverter(PersonRules::departmentLabel);
        column.setFromStringConverter(Department::fromLabel);
        return column;
    }

    private static StringTableColumn<Person> createEmailColumn() {
        StringTableColumn<Person> column = new StringTableColumn<>("Email");
        column.setReadFunction(Person::email);
        column.setWriteFunction(Person::setEmail);
        column.setValidator(PersonRules::isValidEmail);
        return column;
    }

    private static StringTableColumn<Person> createFirstNameColumn() {
        StringTableColumn<Person> column = new StringTableColumn<>("First Name");
        column.setReadFunction(Person::firstName);
        column.setWriteFunction(Person::setFirstName);
        column.setValidator(PersonRules::isNotBlank);
        return column;
    }

    private static GenericTableColumn<Person, LocalDate> createHireDateColumn() {
        GenericTableColumn<Person, LocalDate> column = new GenericTableColumn<>("Hire Date");
        column.setReadFunction(Person::hireDate);
        column.setWriteFunction(Person::setHireDate);
        column.setToStringConverter(PersonRules::formatDate);
        column.setFromStringConverter(PersonRules::parseDate);
        return column;
    }

    /// The filter popup of the ids sorts them by number and matches their start.
    private static LongTableColumn<Person> createIdColumn() {
        LongTableColumn<Person> column = new LongTableColumn<>("ID");
        column.setReadFunction(Person::id);
        column.setFilterPopupFactory(() -> {
            FilterPopupControl<Person> popupControl = new FilterPopupControl<>();
            popupControl.fixedCellSizeProperty().bind(column.getTableView().fixedCellSizeProperty());
            popupControl.setComparator(Comparator.comparingLong(Person::id));
            popupControl.setFilterStrategy(filterText -> itemText -> itemText.startsWith(filterText));
            popupControl.setPrefWidth(200);
            return popupControl;
        });
        return column;
    }

    private static StringTableColumn<Person> createLastNameColumn() {
        StringTableColumn<Person> column = new StringTableColumn<>("Last Name");
        column.setReadFunction(Person::lastName);
        column.setWriteFunction(Person::setLastName);
        column.setValidator(PersonRules::isNotBlank);
        return column;
    }

    private static TableColumn<Person, String> createNameColumn() {
        TableColumn<Person, String> column = new TableColumn<>("Name");
        column.getColumns().addAll(createFirstNameColumn(), createLastNameColumn());
        return column;
    }

    private static StringTableColumn<Person> createNotesColumn() {
        StringTableColumn<Person> column = new StringTableColumn<>("Notes") {

            @Override
            protected ExtendedTableCell<Person, String> createTableCell() {
                GenericTextAreaTableCell<Person, String> cell = new GenericTextAreaTableCell<>();
                cell.setReadFunction(this::convertToString);
                cell.setWriteFunction(this::convertFromString);
                return cell;
            }
        };
        column.setReadFunction(Person::notes);
        column.setWriteFunction(Person::setNotes);
        return column;
    }

    private static DoubleTableColumn<Person> createSalaryColumn() {
        DoubleTableColumn<Person> column = new DoubleTableColumn<>("Salary");
        column.setReadFunction(Person::salary);
        column.setWriteFunction(Person::setSalary);
        column.setValidator(PersonRules::isValidSalary);
        return column;
    }

    private static void showFirstInvalid(ExtendedTableView<Person> tableView) {
        List<Person> items = tableView.getItems();
        for (int i = 0; i < items.size(); i++) {
            if (!tableView.isValid(items.get(i))) {
                SamplerControls.showRow(tableView, i);
                tableView.scrollTo(i);
                return;
            }
        }
    }
}
