package tools.maran.extendedtable.manual;

import java.time.LocalDate;
import java.util.Random;

import tools.maran.extendedtable.data.RandomSeed;
import tools.maran.extendedtable.manual.Person.Department;

/// Provides the random values the [PersonGenerator] fills its [Person]s with, the same ones for the same
/// `-Dtest.seed`.
///
/// @author Marius Hanl
public final class PersonData {

    private static final String[] FIRST_NAMES = { "Anna", "Ben", "Clara", "David", "Emma", "Felix", "Greta", "Hannes",
            "Ida", "Jonas", "Katharina", "Lukas", "Marie", "Noah", "Olivia", "Paul", "Quinn", "Rosa", "Simon", "Theo" };

    private static final String[] LAST_NAMES = { "Bauer", "Becker", "Fischer", "Hoffmann", "Kaiser", "Klein", "Koch",
            "König", "Krause", "Lehmann", "Meyer", "Müller", "Neumann", "Richter", "Schmidt", "Schneider", "Schulz",
            "Wagner", "Weber", "Zimmermann" };

    private static final String[] NOTES = { "", "Works from the office.", "Prefers remote work.",
            "On parental leave until the end of the year.", "Mentors two of the new colleagues.",
            "Team lead.\nResponsible for the release planning.",
            "Joined from the support team.\nStill helps out on busy days.\nSpeaks four languages.",
            "No notes available." };

    private static final LocalDate FIRST_HIRE_DATE = LocalDate.of(2000, 1, 1);
    private static final int HIRE_DATE_RANGE_DAYS = 9_400;

    private static final int LOWEST_SALARY = 30_000;
    private static final int SALARY_RANGE = 90_000;

    private final Random random;

    public PersonData() {
        random = new Random(RandomSeed.next());
    }

    /// Returns whether the person is an active employee, null when not an employee at all.
    public Boolean active(long id) {
        // Every 250th person is not an employee (null), and every fifth one left the company (false).
        return id % 250 == 0 ? null : random.nextInt(5) != 0;
    }

    /// Returns a random number within the given inclusive bounds.
    public int between(int minimum, int maximum) {
        return minimum + random.nextInt(maximum - minimum + 1);
    }

    /// Returns true with a chance of one out of the given number, e.g. 4 for 25 percent.
    public boolean chance(int oneOutOf) {
        return random.nextInt(oneOutOf) == 0;
    }

    public String childNotes(Person parent) {
        return "Child of " + parent.firstName() + " " + parent.lastName() + ".";
    }

    public Department department() {
        Department[] departments = Department.values();
        return departments[random.nextInt(departments.length)];
    }

    public String email(String firstName, String lastName, long id) {
        String email = (firstName + "." + lastName + id + "@example.com").toLowerCase();

        // Every 100th email is invalid, so the column validation has something to complain about.
        return id % 100 == 0 ? email.replace("@", "") : email;
    }

    public String firstName() {
        return FIRST_NAMES[random.nextInt(FIRST_NAMES.length)];
    }

    public LocalDate hireDate() {
        return FIRST_HIRE_DATE.plusDays(random.nextInt(HIRE_DATE_RANGE_DAYS));
    }

    public String lastName() {
        return LAST_NAMES[random.nextInt(LAST_NAMES.length)];
    }

    public String notes() {
        return NOTES[random.nextInt(NOTES.length)];
    }

    public double salary() {
        return LOWEST_SALARY + random.nextInt(SALARY_RANGE) + random.nextInt(100) / 100.0;
    }

}
