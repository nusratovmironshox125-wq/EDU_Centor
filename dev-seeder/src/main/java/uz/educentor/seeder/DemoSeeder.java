package uz.educentor.seeder;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import uz.educentor.seeder.DemoData.Person;
import uz.educentor.seeder.DemoData.Plan;
import uz.educentor.seeder.DemoData.Student;
import uz.educentor.seeder.DemoData.Track;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads the {@link DemoData} plan through the REST APIs: auth → academic → media and learning → billing → insight.
 */
@Slf4j
@Component
public class DemoSeeder implements ApplicationRunner {

    private static final int MIN_PASSWORD = 8;
    private static final int ASSIGNMENTS = 3;
    private static final BigDecimal MAX_SCORE = BigDecimal.TEN;
    private static final Duration EVENTS_SETTLE = Duration.ofSeconds(15);

    private final Api api;
    private final SeedProperties props;
    private final SeedProperties.Services url;
    /** Person key → user id, and person key → access token. */
    private final Map<String, String> ids = new HashMap<>();
    private final Map<String, String> tokens = new HashMap<>();

    public DemoSeeder(Api api, SeedProperties props) {
        this.api = api;
        this.props = props;
        this.url = props.services();
    }

    @Override
    public void run(ApplicationArguments args) {
        requirePasswords();
        Plan plan = DemoData.plan(LocalDate.now(props.zone()));
        String admin = login(props.adminLogin(), props.adminPassword());
        if (alreadySeeded(admin, plan)) {
            log.info("Demo data is already there (user {} exists); nothing to do",
                    plan.tracks().getFirst().teacher().phone());
            return;
        }
        log.info("Seeding demo data for {} (joined {}, {} students)", plan.today(), plan.joinedAt(),
                plan.studentCount());
        createUsers(admin, plan);
        Map<String, String> groups = new LinkedHashMap<>();
        for (Track track : plan.tracks()) {
            groups.put(track.code(), createGroup(admin, plan, track));
        }
        for (Track track : plan.tracks()) {
            String groupId = groups.get(track.code());
            lessonsAndAttendance(admin, plan, track, groupId);
            video(track, groupId);
            assignmentsAndGrades(plan, track, groupId);
        }
        billing(admin, plan, groups);
        risk(admin);
        printAccounts(plan);
    }

    private void requirePasswords() {
        if (isBlank(props.adminPassword())) {
            throw new IllegalStateException("SEED_ADMIN_PASSWORD is empty; set it in .env");
        }
        if (isBlank(props.demoPassword()) || props.demoPassword().length() < MIN_PASSWORD) {
            throw new IllegalStateException("DEMO_PASSWORD must be set in .env (at least 8 characters)");
        }
    }

    private boolean alreadySeeded(String admin, Plan plan) {
        String phone = plan.tracks().getFirst().teacher().phone().substring(1);
        JsonNode page = api.get(url.auth() + "/api/v1/users?q=" + phone, admin);
        return page.path("totalElements").asLong() > 0;
    }

    // --- auth -----------------------------------------------------------------------------------------------

    private void createUsers(String admin, Plan plan) {
        for (Track track : plan.tracks()) {
            createUser(admin, track.teacher(), "TEACHER");
            for (Student student : track.students()) {
                createUser(admin, student.person(), "STUDENT");
                createUser(admin, student.parent(), "PARENT");
                api.post(url.auth() + "/api/v1/users/" + id(student.parent()) + "/children/" + id(student.person()),
                        admin, null);
            }
        }
        log.info("Users: {} teachers, {} students, {} parents", plan.tracks().size(), plan.studentCount(),
                plan.studentCount());
    }

    private void createUser(String admin, Person person, String role) {
        JsonNode user = api.post(url.auth() + "/api/v1/users", admin, Map.of("fullName", person.fullName(),
                "phone", person.phone(), "email", person.email(), "password", props.demoPassword(), "role", role));
        ids.put(person.key(), user.get("id").asText());
    }

    // --- academic -------------------------------------------------------------------------------------------

    private String createGroup(String admin, Plan plan, Track track) {
        String subjectId = api.post(url.academic() + "/api/v1/subjects", admin, Map.of("name", track.subject(),
                "description", track.subjectDescription())).get("id").asText();
        String courseId = api.post(url.academic() + "/api/v1/courses", admin, Map.of("subjectId", subjectId,
                "name", track.course(), "gradingSchemeId", track.schemeId(), "weights", track.weights(),
                "monthlyPrice", track.monthlyPrice())).get("id").asText();
        // The teacher reaches academic-service through Kafka (edu.user).
        String groupId = api.eventually(HttpMethod.POST, url.academic() + "/api/v1/groups", admin, Map.of(
                "courseId", courseId, "teacherId", id(track.teacher()), "name", track.group(), "room", track.room(),
                "capacity", track.capacity(), "status", "ACTIVE")).get("id").asText();
        List<Map<String, Object>> slots = track.days().stream().map(day -> Map.<String, Object>of("weekday", day,
                "startTime", track.start().toString(), "endTime", track.end().toString())).toList();
        api.put(url.academic() + "/api/v1/groups/" + groupId + "/schedule", admin, Map.of("slots", slots));
        for (Student student : track.students()) {
            api.eventually(HttpMethod.POST, url.academic() + "/api/v1/groups/" + groupId + "/enrollments", admin,
                    Map.of("studentId", id(student.person()), "joinedAt", plan.joinedAt().toString()));
        }
        log.info("{}: group {} with {} students", track.code(), track.group(), track.students().size());
        return groupId;
    }

    private void lessonsAndAttendance(String admin, Plan plan, Track track, String groupId) {
        List<LocalDate> dates = plan.lessonDates(track);
        for (int i = 0; i < dates.size(); i++) {
            String lessonId = api.post(url.academic() + "/api/v1/groups/" + groupId + "/lessons", admin, Map.of(
                    "lessonDate", dates.get(i).toString(), "topic", track.course() + ": " + (i + 1) + "-dars"))
                    .get("id").asText();
            List<Map<String, String>> entries = new ArrayList<>();
            for (Student student : track.students()) {
                entries.add(Map.of("studentId", id(student.person()),
                        "status", plan.attendance(track, student, i, dates.size())));
            }
            api.put(url.academic() + "/api/v1/lessons/" + lessonId + "/attendance", admin, Map.of("entries", entries));
        }
        log.info("{}: {} lessons with attendance", track.code(), dates.size());
    }

    // --- media and learning ---------------------------------------------------------------------------------

    private void video(Track track, String groupId) {
        api.eventually(HttpMethod.POST, url.media() + "/api/v1/groups/" + groupId + "/videos", teacher(track),
                Map.of("title", track.videoTitle(), "url", track.videoUrl()));
    }

    private void assignmentsAndGrades(Plan plan, Track track, String groupId) {
        String teacher = teacher(track);
        Instant now = Instant.now();
        for (int a = 0; a < ASSIGNMENTS; a++) {
            // Deadlines one, two and three weeks ago: the risky students count as having missed them.
            Instant deadline = now.minus(Duration.ofDays(7L * (ASSIGNMENTS - a)));
            String assignmentId = api.eventually(HttpMethod.POST,
                    url.learning() + "/api/v1/groups/" + groupId + "/assignments", teacher, Map.of(
                            "title", (a + 1) + "-uy vazifasi", "description", track.course() + " bo'yicha mashqlar",
                            "type", "TEXT", "deadline", deadline.toString(), "maxScore", MAX_SCORE,
                            "component", "ASSIGNMENT")).get("id").asText();
            for (Student student : track.students()) {
                int score = plan.assignmentScore(track, student, a);
                if (score >= 0) {
                    MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
                    form.add("text", "Javob: " + student.person().fullName());
                    String submissionId = api.eventually(HttpMethod.POST,
                            url.learning() + "/api/v1/assignments/" + assignmentId + "/submissions",
                            student(student), form).get("id").asText();
                    api.put(url.learning() + "/api/v1/submissions/" + submissionId + "/grade", teacher,
                            Map.of("score", score));
                }
            }
        }
        api.post(url.learning() + "/api/v1/groups/" + groupId + "/assignments", teacher, Map.of(
                "title", "Keyingi hafta vazifasi", "description", "Yangi mavzu bo'yicha mashqlar", "type", "TEXT",
                "deadline", now.plus(Duration.ofDays(7)).toString(), "maxScore", MAX_SCORE,
                "component", "ASSIGNMENT"));
        for (Student student : track.students()) {
            api.post(url.learning() + "/api/v1/groups/" + groupId + "/grades", teacher, Map.of(
                    "studentId", id(student.person()), "component", "EXAM", "title", "Oraliq imtihon",
                    "valuePercent", plan.examPercent(track, student)));
        }
        if (track.weights().containsKey("QUIZ")) {
            quiz(track, groupId, teacher, now);
        }
        log.info("{}: assignments, submissions and grades", track.code());
    }

    private void quiz(Track track, String groupId, String teacher, Instant now) {
        String assignmentId = api.post(url.learning() + "/api/v1/groups/" + groupId + "/assignments", teacher,
                Map.of("title", "Java asoslari testi", "description", "5 ta savol, 10 daqiqa", "type", "QUIZ",
                        "deadline", now.plus(Duration.ofDays(5)).toString(), "maxScore", MAX_SCORE,
                        "component", "QUIZ")).get("id").asText();
        api.post(url.learning() + "/api/v1/assignments/" + assignmentId + "/quiz", teacher, Map.of(
                "timeLimitMin", 10, "maxAttempts", 2, "questions", List.of(
                        question("Java'da butun son turi qaysi?", "int", "String", "boolean"),
                        question("Obyekt yaratish kalit so'zi?", "new", "class", "this"),
                        question("Merosxo'rlik kalit so'zi?", "extends", "implements", "import"),
                        question("Ro'yxat interfeysi?", "List", "Map", "Optional"),
                        question("Dastur kirish nuqtasi?", "main", "start", "run"))));
        log.info("{}: quiz {}", track.code(), track.group());
    }

    private static Map<String, Object> question(String text, String right, String wrong1, String wrong2) {
        return Map.of("text", text, "options", List.of(Map.of("text", right, "correct", true),
                Map.of("text", wrong1, "correct", false), Map.of("text", wrong2, "correct", false)));
    }

    // --- billing and insight --------------------------------------------------------------------------------

    private void billing(String admin, Plan plan, Map<String, String> groups) {
        YearMonth current = YearMonth.from(plan.today());
        for (Track track : plan.tracks()) {
            awaitCharges(admin, groups.get(track.code()), current, track.students().size());
        }
        for (YearMonth period : plan.pastPeriods()) {
            api.post(url.billing() + "/api/v1/billing/charges?period=" + period, admin, null);
        }
        int months = plan.pastPeriods().size() + 1;
        for (Track track : plan.tracks()) {
            for (Student student : track.students()) {
                int paid = Math.min(student.payMonths(), months);
                if (paid > 0) {
                    api.post(url.billing() + "/api/v1/payments", admin, Map.of(
                                    "studentId", id(student.person()),
                                    "amount", track.monthlyPrice().multiply(BigDecimal.valueOf(paid)),
                                    "method", paid == months ? "CARD" : "CASH",
                                    "note", "Demo to'lov"),
                            Map.of("Idempotency-Key", "demo-seed-" + student.person().key()));
                }
            }
        }
        api.post(url.billing() + "/api/v1/billing/statuses/recalculate", admin, null);
        log.info("Billing: charges for {} and {}, payments and statuses", plan.pastPeriods(), current);
    }

    /** Enrollments reach billing-service through Kafka; wait until every student has this month's charge. */
    private void awaitCharges(String admin, String groupId, YearMonth period, int students) {
        Instant until = Instant.now().plus(props.patience());
        while (api.get(url.billing() + "/api/v1/payments/status?groupId=" + groupId + "&period=" + period, admin)
                .size() < students) {
            if (Instant.now().isAfter(until)) {
                throw new IllegalStateException("billing-service did not get the enrollments of group " + groupId);
            }
            Api.sleep(Duration.ofSeconds(2));
        }
    }

    private void risk(String admin) {
        // Attendance, grades and payment statuses reach insight-service through Kafka first.
        Api.sleep(EVENTS_SETTLE);
        api.eventually(HttpMethod.POST, url.insight() + "/api/v1/risk/recalculate", admin, null);
        log.info("Risk radar recalculated");
    }

    private void printAccounts(Plan plan) {
        StringBuilder out = new StringBuilder("\nDemo accounts (password: DEMO_PASSWORD from .env)\n");
        for (Track track : plan.tracks()) {
            out.append("  ").append(track.group()).append(" teacher: ").append(track.teacher().phone())
                    .append(" (").append(track.teacher().fullName()).append(")\n");
            Student risky = track.students().getFirst();
            out.append("    risky student: ").append(risky.person().phone()).append(", parent: ")
                    .append(risky.parent().phone()).append('\n');
            out.append("    paying student: ").append(track.students().getLast().person().phone()).append(", parent: ")
                    .append(track.students().getLast().parent().phone()).append('\n');
        }
        log.info(out.toString());
    }

    // --- helpers --------------------------------------------------------------------------------------------

    private String login(String login, String password) {
        return api.post(url.auth() + "/api/v1/auth/login", null, Map.of("login", login, "password", password))
                .get("accessToken").asText();
    }

    private String teacher(Track track) {
        return tokens.computeIfAbsent(track.teacher().key(), k -> login(track.teacher().phone(), props.demoPassword()));
    }

    private String student(Student student) {
        return tokens.computeIfAbsent(student.person().key(),
                k -> login(student.person().phone(), props.demoPassword()));
    }

    private String id(Person person) {
        return ids.get(person.key());
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
