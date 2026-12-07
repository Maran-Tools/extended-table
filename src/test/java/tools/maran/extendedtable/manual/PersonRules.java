package tools.maran.extendedtable.manual;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import tools.maran.extendedtable.manual.Person.Department;

/// Validation and conversion of the [Person] values, shared by both sampler tables.
///
/// @author Marius Hanl
final class PersonRules {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private PersonRules() {
    }

    static String departmentLabel(Department department) {
        return department == null ? null : department.label();
    }

    static ObservableList<Department> departments() {
        return FXCollections.observableArrayList(Department.values());
    }

    static String formatDate(LocalDate date) {
        return date == null ? null : DATE_FORMATTER.format(date);
    }

    static boolean isNotBlank(String value) {
        return value != null && !value.isBlank();
    }

    static boolean isValidAge(Integer age) {
        return age != null && age >= 0 && age <= 120;
    }

    static boolean isValidEmail(String email) {
        return email == null || email.contains("@");
    }

    static boolean isValidSalary(Double salary) {
        return salary == null || salary >= 0;
    }

    static void makeValid(Person person) {
        if (!isNotBlank(person.firstName())) {
            person.setFirstName("First");
        }
        if (!isNotBlank(person.lastName())) {
            person.setLastName("Last");
        }
        if (!isValidAge(person.age())) {
            person.setAge(30);
        }
        if (!isValidEmail(person.email())) {
            person.setEmail((person.firstName() + "." + person.lastName() + "@example.com").toLowerCase(Locale.ROOT));
        }
        if (!isValidSalary(person.salary())) {
            person.setSalary(50_000.0);
        }
    }

    static LocalDate parseDate(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }

        try {
            return LocalDate.parse(text, DATE_FORMATTER);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
