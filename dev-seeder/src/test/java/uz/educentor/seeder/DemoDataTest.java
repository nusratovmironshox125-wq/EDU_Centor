package uz.educentor.seeder;

import org.junit.jupiter.api.Test;
import uz.educentor.seeder.DemoData.Plan;
import uz.educentor.seeder.DemoData.Student;
import uz.educentor.seeder.DemoData.Track;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class DemoDataTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 9);
    private final Plan plan = DemoData.plan(TODAY);

    @Test
    void threeTracks_withTheirSchemes_and8to10Students() {
        assertThat(plan.tracks()).extracting(Track::schemeId)
                .containsExactly(DemoData.CEFR, DemoData.POINTS_100, DemoData.PASS_FAIL);
        assertThat(plan.tracks()).allSatisfy(track -> {
            assertThat(track.students()).hasSizeBetween(8, 10);
            assertThat(track.capacity()).isGreaterThan(track.students().size());
            assertThat(track.weights().values().stream().reduce(BigDecimal.ZERO, BigDecimal::add))
                    .isEqualByComparingTo("100");
        });
    }

    @Test
    void phonesAndEmails_areUniqueAndValid() {
        List<DemoData.Person> people = plan.tracks().stream().flatMap(t -> Stream.concat(Stream.of(t.teacher()),
                t.students().stream().flatMap(s -> Stream.of(s.person(), s.parent())))).toList();

        assertThat(people).extracting(DemoData.Person::phone).doesNotHaveDuplicates()
                .allMatch(phone -> phone.matches("^\\+998\\d{9}$"))
                .doesNotContain("+998900000001");
        assertThat(people).extracting(DemoData.Person::email).doesNotHaveDuplicates()
                .allMatch(email -> email.endsWith("@" + DemoData.EMAIL_DOMAIN));
    }

    @Test
    void studentsJoinedTwoMonthsAgo_andPastMonthsAreCharged() {
        assertThat(plan.joinedAt()).isEqualTo(LocalDate.of(2026, 10, 1));
        assertThat(plan.pastPeriods()).containsExactly(YearMonth.of(2026, 10), YearMonth.of(2026, 11));
    }

    @Test
    void lessonsOfLastFourWeeks_onScheduleDays_beforeToday() {
        Track english = plan.tracks().getFirst();
        List<LocalDate> dates = plan.lessonDates(english);

        assertThat(dates).hasSize(12).allSatisfy(d -> {
            assertThat(d).isBefore(TODAY).isAfterOrEqualTo(TODAY.minusWeeks(4));
            assertThat(english.days()).contains(d.getDayOfWeek());
        });
    }

    @Test
    void riskyStudent_missesLastThreeLessons_assignmentsAndPaysNothing() {
        plan.tracks().forEach(track -> {
            Student risky = track.students().getFirst();
            int lessons = plan.lessonDates(track).size();
            assertThat(risky.risky()).isTrue();
            assertThat(risky.payMonths()).isZero();
            for (int i = lessons - 3; i < lessons; i++) {
                assertThat(plan.attendance(track, risky, i, lessons)).isEqualTo("ABSENT");
            }
            assertThat(plan.assignmentScore(track, risky, 0)).isNegative();
            assertThat(track.students().stream().filter(Student::risky)).hasSize(1);
            assertThat(track.students().stream().filter(s -> s.payMonths() == 1)).hasSize(2);
        });
    }

    @Test
    void sameDay_givesSameData() {
        Plan again = DemoData.plan(TODAY);
        Track track = plan.tracks().get(1);
        Student student = track.students().get(5);

        assertThat(again.attendance(again.tracks().get(1), again.tracks().get(1).students().get(5), 4, 12))
                .isEqualTo(plan.attendance(track, student, 4, 12));
        assertThat(again.examPercent(track, student)).isEqualTo(plan.examPercent(track, student)).isBetween(55, 98);
        assertThat(plan.assignmentScore(track, student, 1)).isBetween(-1, 10);
    }
}
