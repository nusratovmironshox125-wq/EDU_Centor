package uz.educentor.seeder;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The demo data set, decided without any I/O so it can be unit-tested: three tracks with one group each, people,
 * lesson dates, attendance and who pays what. The same date always gives the same data.
 */
public final class DemoData {

    /** Fixed ids of the grading schemes inserted by academic-service's migration. */
    public static final String POINTS_100 = "00000000-0000-0000-0000-000000000001";
    public static final String CEFR = "00000000-0000-0000-0000-000000000003";
    public static final String PASS_FAIL = "00000000-0000-0000-0000-000000000004";

    public static final String EMAIL_DOMAIN = "demo.educentor.uz";
    private static final int LESSON_WEEKS = 4;
    private static final long RANDOM_SEED = 2026L;

    /** First names; {@code true} marks a girl's name (her surname gets the "-a" ending). */
    private static final Map<String, Boolean> FIRST_NAMES = orderedNames(
            "Aziz", false, "Malika", true, "Jasur", false, "Nilufar", true, "Bobur", false, "Madina", true,
            "Sherzod", false, "Kamola", true, "Otabek", false, "Shahnoza", true, "Doniyor", false, "Zarina", true,
            "Ulug'bek", false, "Sevara", true, "Javohir", false, "Gulnoza", true, "Akmal", false, "Dildora", true,
            "Islom", false, "Feruza", true, "Rustam", false, "Laylo", true, "Temur", false, "Mohira", true,
            "Sanjar", false, "Munisa", true, "Farrux", false);
    private static final String[] PARENT_NAMES = {"Anvar", "Shoira", "Baxtiyor", "Gulchehra", "Rahim", "Mavluda"};
    private static final String[] LAST_NAMES = {"Abdullayev", "Rahimova", "Yusupov", "Karimova", "Ergashev",
            "Nazarova", "Qodirov", "Saidova", "Xolmatov", "Toshmatova"};

    private DemoData() {
    }

    public record Person(String key, String fullName, String phone, String email) {
    }

    public record Track(String code, String subject, String subjectDescription, String course, String schemeId,
                        Map<String, BigDecimal> weights, BigDecimal monthlyPrice, String group, String room,
                        int capacity, List<DayOfWeek> days, LocalTime start, LocalTime end, Person teacher,
                        List<Student> students, String videoTitle, String videoUrl) {
    }

    /**
     * @param payMonths how many monthly charges (oldest first) the family has paid
     * @param risky     misses the last three lessons and the assignments (lands on RED)
     */
    public record Student(Person person, Person parent, int payMonths, boolean risky) {
    }

    public record Plan(LocalDate today, YearMonth joinedMonth, List<Track> tracks) {

        public LocalDate joinedAt() {
            return joinedMonth.atDay(1);
        }

        /** Past months to charge besides the current one (the current one is charged on enrollment). */
        public List<YearMonth> pastPeriods() {
            List<YearMonth> periods = new ArrayList<>();
            for (YearMonth p = joinedMonth; p.isBefore(YearMonth.from(today)); p = p.plusMonths(1)) {
                periods.add(p);
            }
            return periods;
        }

        /** Lessons of the last four weeks on the group's weekdays, up to yesterday. */
        public List<LocalDate> lessonDates(Track track) {
            List<LocalDate> dates = new ArrayList<>();
            for (LocalDate d = today.minusWeeks(LESSON_WEEKS); d.isBefore(today); d = d.plusDays(1)) {
                if (track.days().contains(d.getDayOfWeek())) {
                    dates.add(d);
                }
            }
            return dates;
        }

        /** PRESENT, LATE or ABSENT of a student on the lesson with this index (0 = oldest). */
        public String attendance(Track track, Student student, int lesson, int lessons) {
            if (student.risky() && lesson >= lessons - 3) {
                return "ABSENT";
            }
            int roll = new Random(RANDOM_SEED + track.code().hashCode() * 31L + student.person().key().hashCode()
                    + lesson).nextInt(100);
            if (roll < 8) {
                return "ABSENT";
            }
            return roll < 18 ? "LATE" : "PRESENT";
        }

        /** Score out of 10 for an assignment (0 = oldest), or -1 if the student does not hand it in. */
        public int assignmentScore(Track track, Student student, int assignment) {
            if (student.risky()) {
                return -1;
            }
            int roll = new Random(RANDOM_SEED * 7 + track.code().hashCode() + student.person().key().hashCode() * 13L
                    + assignment).nextInt(100);
            return roll < 6 ? -1 : 5 + roll % 6;
        }

        /** Exam result in percent. */
        public int examPercent(Track track, Student student) {
            if (student.risky()) {
                return 42;
            }
            return 55 + new Random(RANDOM_SEED + student.person().key().hashCode()).nextInt(44);
        }

        public int studentCount() {
            return tracks.stream().mapToInt(t -> t.students().size()).sum();
        }
    }

    public static Plan plan(LocalDate today) {
        YearMonth joined = YearMonth.from(today).minusMonths(2);
        Counter people = new Counter();
        List<Track> tracks = List.of(
                new Track("ENG", "Ingliz tili", "Umumiy ingliz tili va IELTS", "IELTS B1-B2", CEFR,
                        Map.of("ASSIGNMENT", new BigDecimal("40"), "EXAM", new BigDecimal("60")),
                        new BigDecimal("600000"), "IELTS-B1-01", "101-xona", 10,
                        List.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
                        LocalTime.of(14, 0), LocalTime.of(15, 30),
                        teacher(people, "eng", "Dilnoza Karimova"), students(people, "eng", 9),
                        "Present Perfect tense", "https://www.youtube.com/watch?v=4Ss8SUWbsSY"),
                new Track("MATH", "Matematika", "Maktab va abituriyentlar uchun matematika", "Abituriyent matematika",
                        POINTS_100, Map.of("ASSIGNMENT", new BigDecimal("30"), "EXAM", new BigDecimal("70")),
                        new BigDecimal("500000"), "MATH-01", "203-xona", 15,
                        List.of(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY),
                        LocalTime.of(10, 0), LocalTime.of(11, 30),
                        teacher(people, "math", "Bekzod Tursunov"), students(people, "math", 10),
                        "Kvadrat tenglamalar", "https://www.youtube.com/watch?v=i7idZfS8t8w"),
                new Track("JAVA", "Dasturlash", "Java va Spring", "Java Backend", PASS_FAIL,
                        Map.of("ASSIGNMENT", new BigDecimal("40"), "QUIZ", new BigDecimal("20"),
                                "EXAM", new BigDecimal("40")),
                        new BigDecimal("800000"), "JAVA-01", "305-xona", 15,
                        List.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY),
                        LocalTime.of(18, 0), LocalTime.of(20, 0),
                        teacher(people, "java", "Sardor Aliyev"), students(people, "java", 8),
                        "Java: OOP asoslari", "https://www.youtube.com/watch?v=pTB0EiLXUC8"));
        return new Plan(today, joined, tracks);
    }

    private static Person teacher(Counter counter, String track, String name) {
        int n = counter.nextTeacher();
        return new Person("teacher-" + track, name, "+99890100%04d".formatted(n), "teacher." + track + "@" + EMAIL_DOMAIN);
    }

    /** The first student of every group is the risky one, the next two pay only part, the rest pay in full. */
    private static List<Student> students(Counter counter, String track, int count) {
        List<Student> students = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            int n = counter.nextStudent();
            String first = FIRST_NAMES.keySet().stream().skip((n - 1L) % FIRST_NAMES.size()).findFirst().orElseThrow();
            String last = LAST_NAMES[(n - 1) % LAST_NAMES.length];
            String surname = FIRST_NAMES.get(first) ? feminine(last) : masculine(last);
            String parentFirst = PARENT_NAMES[(n - 1) % PARENT_NAMES.length];
            boolean mother = (n - 1) % PARENT_NAMES.length % 2 == 1;
            Person student = new Person("student-%02d".formatted(n), first + " " + surname,
                    "+99890200%04d".formatted(n), "student%02d@%s".formatted(n, EMAIL_DOMAIN));
            Person parent = new Person("parent-%02d".formatted(n),
                    parentFirst + " " + (mother ? feminine(last) : masculine(last)),
                    "+99890300%04d".formatted(n), "parent%02d@%s".formatted(n, EMAIL_DOMAIN));
            boolean risky = i == 1;
            int payMonths = risky ? 0 : i <= 3 ? 1 : Integer.MAX_VALUE;
            students.add(new Student(student, parent, payMonths, risky));
        }
        return students;
    }

    private static Map<String, Boolean> orderedNames(Object... pairs) {
        Map<String, Boolean> names = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            names.put((String) pairs[i], (Boolean) pairs[i + 1]);
        }
        return names;
    }

    private static String feminine(String last) {
        return last.endsWith("a") ? last : last + "a";
    }

    private static String masculine(String last) {
        return last.endsWith("a") ? last.substring(0, last.length() - 1) : last;
    }

    private static final class Counter {
        private int teachers;
        private int students;

        int nextTeacher() {
            return ++teachers;
        }

        int nextStudent() {
            return ++students;
        }
    }
}
