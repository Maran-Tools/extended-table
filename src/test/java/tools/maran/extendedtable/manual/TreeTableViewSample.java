package tools.maran.extendedtable.manual;

import static tools.maran.extendedtable.manual.SamplerControls.GENERATOR;
import static tools.maran.extendedtable.manual.SamplerControls.ITEM_COUNT;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

import javafx.collections.FXCollections;
import javafx.scene.control.MenuButton;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeTableColumn;

import tools.maran.extendedtable.filter.popup.FilterPopupControl;
import tools.maran.extendedtable.manual.Person.Department;
import tools.maran.extendedtable.treetableview.ExtendedTreeTableView;
import tools.maran.extendedtable.treetableview.cell.ComboBoxTreeTableCell;
import tools.maran.extendedtable.treetableview.cell.ExtendedTreeTableCell;
import tools.maran.extendedtable.treetableview.cell.GenericTextAreaTreeTableCell;
import tools.maran.extendedtable.treetableview.column.CheckBoxTreeTableColumn;
import tools.maran.extendedtable.treetableview.column.DoubleTreeTableColumn;
import tools.maran.extendedtable.treetableview.column.GenericTreeTableColumn;
import tools.maran.extendedtable.treetableview.column.IntegerTreeTableColumn;
import tools.maran.extendedtable.treetableview.column.LongTreeTableColumn;
import tools.maran.extendedtable.treetableview.column.StringTreeTableColumn;

/// The [ExtendedTreeTableView] of the [TableSampler].
///
/// @author Marius Hanl
final class TreeTableViewSample {

    private TreeTableViewSample() {
    }

    static ExtendedTreeTableView<Person> create() {
        ExtendedTreeTableView<Person> treeTableView = new ExtendedTreeTableView<>();
        treeTableView.setEditable(true);
        treeTableView.setHeaderText("Persons");
        treeTableView.setShowTreeLines(true);
        treeTableView.getColumns().addAll(createIdColumn(), createNameColumn(), createAgeColumn(), createActiveColumn(),
                createDepartmentColumn(), createSalaryColumn(), createEmailColumn(), createHireDateColumn(),
                createNotesColumn());

        IntFunction<List<TreeItem<Person>>> generator = count -> GENERATOR.generate(count).stream()
                .map(TreeTableViewSample::createTreeItem).toList();
        treeTableView.setItems(FXCollections.observableArrayList(generator.apply(ITEM_COUNT)));
        SamplerControls.configure(treeTableView, treeTableView.fixedCellSizeProperty());

        MenuButton options = SamplerControls.createOptionsButton(treeTableView, treeTableView.editableProperty(),
                treeTableView.fixedCellSizeProperty());
        options.getItems().add(5, SamplerControls.createToggle("Tree lines", treeTableView.showTreeLinesProperty()));
        MenuButton actions = SamplerControls.createActionsButton(treeTableView, generator);
        actions.getItems().addAll(1,
                List.of(SamplerControls.createMenuItem("Expand all", () -> setExpanded(treeTableView, true)),
                        SamplerControls.createMenuItem("Collapse all", () -> setExpanded(treeTableView, false))));

        treeTableView.getHeaderButtons().addAll(SamplerControls.createFixedColumnsSpinner(treeTableView),
                SamplerControls.createValidationButton(treeTableView,
                        () -> getAllPersons(treeTableView.getBackingItems()),
                        () -> treeTableView.getItems().getFirst().getValue(), () -> showFirstInvalid(treeTableView)),
                options, actions);
        return treeTableView;
    }

    private static CheckBoxTreeTableColumn<Person> createActiveColumn() {
        CheckBoxTreeTableColumn<Person> column = new CheckBoxTreeTableColumn<>("Active");
        column.setReadFunction(Person::active);
        column.setWriteFunction(Person::setActive);
        return column;
    }

    private static IntegerTreeTableColumn<Person> createAgeColumn() {
        IntegerTreeTableColumn<Person> column = new IntegerTreeTableColumn<>("Age");
        column.setReadFunction(Person::age);
        column.setValidator(PersonRules::isValidAge);
        return column;
    }

    private static GenericTreeTableColumn<Person, Department> createDepartmentColumn() {
        GenericTreeTableColumn<Person, Department> column = new GenericTreeTableColumn<>("Department") {

            @Override
            protected ExtendedTreeTableCell<Person, Department> createTreeTableCell() {
                ComboBoxTreeTableCell<Person, Department> cell = new ComboBoxTreeTableCell<>(PersonRules.departments());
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

    private static StringTreeTableColumn<Person> createEmailColumn() {
        StringTreeTableColumn<Person> column = new StringTreeTableColumn<>("Email");
        column.setReadFunction(Person::email);
        column.setWriteFunction(Person::setEmail);
        column.setValidator(PersonRules::isValidEmail);
        return column;
    }

    private static StringTreeTableColumn<Person> createFirstNameColumn() {
        StringTreeTableColumn<Person> column = new StringTreeTableColumn<>("First Name");
        column.setReadFunction(Person::firstName);
        column.setWriteFunction(Person::setFirstName);
        column.setValidator(PersonRules::isNotBlank);
        return column;
    }

    private static GenericTreeTableColumn<Person, LocalDate> createHireDateColumn() {
        GenericTreeTableColumn<Person, LocalDate> column = new GenericTreeTableColumn<>("Hire Date");
        column.setReadFunction(Person::hireDate);
        column.setWriteFunction(Person::setHireDate);
        column.setToStringConverter(PersonRules::formatDate);
        column.setFromStringConverter(PersonRules::parseDate);
        return column;
    }

    /// The filter popup of the ids sorts them by number and matches their start.
    private static LongTreeTableColumn<Person> createIdColumn() {
        LongTreeTableColumn<Person> column = new LongTreeTableColumn<>("ID");
        column.setReadFunction(Person::id);
        column.setFilterPopupFactory(() -> {
            FilterPopupControl<TreeItem<Person>> popupControl = new FilterPopupControl<>();
            popupControl.fixedCellSizeProperty().bind(column.getTreeTableView().fixedCellSizeProperty());
            popupControl.setComparator(Comparator.comparingLong(item -> item.getValue().id()));
            popupControl.setFilterStrategy(filterText -> itemText -> itemText.startsWith(filterText));
            popupControl.setPrefWidth(200);
            return popupControl;
        });
        return column;
    }

    private static StringTreeTableColumn<Person> createLastNameColumn() {
        StringTreeTableColumn<Person> column = new StringTreeTableColumn<>("Last Name");
        column.setReadFunction(Person::lastName);
        column.setWriteFunction(Person::setLastName);
        column.setValidator(PersonRules::isNotBlank);
        return column;
    }

    private static TreeTableColumn<Person, String> createNameColumn() {
        TreeTableColumn<Person, String> column = new TreeTableColumn<>("Name");
        column.getColumns().addAll(createFirstNameColumn(), createLastNameColumn());
        return column;
    }

    private static StringTreeTableColumn<Person> createNotesColumn() {
        StringTreeTableColumn<Person> column = new StringTreeTableColumn<>("Notes") {

            @Override
            protected ExtendedTreeTableCell<Person, String> createTreeTableCell() {
                GenericTextAreaTreeTableCell<Person, String> cell = new GenericTextAreaTreeTableCell<>();
                cell.setReadFunction(this::convertToString);
                cell.setWriteFunction(this::convertFromString);
                return cell;
            }
        };
        column.setReadFunction(Person::notes);
        column.setWriteFunction(Person::setNotes);
        return column;
    }

    private static DoubleTreeTableColumn<Person> createSalaryColumn() {
        DoubleTreeTableColumn<Person> column = new DoubleTreeTableColumn<>("Salary");
        column.setReadFunction(Person::salary);
        column.setWriteFunction(Person::setSalary);
        column.setValidator(PersonRules::isValidSalary);
        return column;
    }

    private static TreeItem<Person> createTreeItem(Person person) {
        TreeItem<Person> treeItem = new TreeItem<>(person);
        for (Person child : person.children()) {
            treeItem.getChildren().add(createTreeItem(child));
        }
        treeItem.setExpanded(!treeItem.getChildren().isEmpty());
        return treeItem;
    }

    /// Returns the persons of the given tree items and their descendants.
    private static List<Person> getAllPersons(List<TreeItem<Person>> treeItems) {
        List<Person> persons = new ArrayList<>();
        for (TreeItem<Person> treeItem : treeItems) {
            persons.add(treeItem.getValue());
            persons.addAll(getAllPersons(treeItem.getChildren()));
        }
        return persons;
    }

    private static void setExpanded(ExtendedTreeTableView<Person> treeTableView, boolean expanded) {
        for (TreeItem<Person> treeItem : treeTableView.getAllTreeItems()) {
            if (!treeItem.getChildren().isEmpty()) {
                treeItem.setExpanded(expanded);
            }
        }

        // The root is never shown, so it always needs to stay expanded.
        treeTableView.getRoot().setExpanded(true);
    }

    private static void showFirstInvalid(ExtendedTreeTableView<Person> treeTableView) {
        for (int i = 0; i < treeTableView.getExpandedItemCount(); i++) {
            if (!treeTableView.isValid(treeTableView.getTreeItem(i))) {
                SamplerControls.showRow(treeTableView, i);
                treeTableView.scrollTo(i);
                return;
            }
        }
    }
}
