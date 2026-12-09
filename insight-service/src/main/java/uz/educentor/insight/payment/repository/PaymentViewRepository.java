package uz.educentor.insight.payment.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import uz.educentor.insight.payment.dto.PaymentStatusFact;
import uz.educentor.insight.payment.dto.PaymentStatusRow;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class PaymentViewRepository {

    private static final RowMapper<PaymentStatusRow> ROW = (rs, row) -> new PaymentStatusRow(
            rs.getObject("charge_id", UUID.class), rs.getObject("student_id", UUID.class),
            rs.getObject("group_id", UUID.class), rs.getString("period"), rs.getString("status"),
            rs.getBigDecimal("amount"), rs.getBigDecimal("debt_amount"), rs.getInt("overdue_days"));

    private final NamedParameterJdbcTemplate jdbc;

    public void upsert(PaymentStatusFact fact, Instant at) {
        jdbc.update("""
                INSERT INTO payment_status_view (charge_id, student_id, group_id, period, status, amount, debt_amount,
                                                 overdue_days, due_date, event_at)
                VALUES (:charge, :student, :group, :period, :status, :amount, :debt, :overdue, :due, :at)
                ON CONFLICT (charge_id) DO UPDATE
                    SET status = EXCLUDED.status, amount = EXCLUDED.amount, debt_amount = EXCLUDED.debt_amount,
                        overdue_days = EXCLUDED.overdue_days, due_date = EXCLUDED.due_date,
                        event_at = EXCLUDED.event_at
                    WHERE payment_status_view.event_at <= EXCLUDED.event_at""",
                new MapSqlParameterSource().addValue("charge", fact.chargeId()).addValue("student", fact.studentId())
                        .addValue("group", fact.groupId()).addValue("period", fact.period())
                        .addValue("status", fact.status()).addValue("amount", fact.amount())
                        .addValue("debt", fact.debt()).addValue("overdue", fact.overdueDays())
                        .addValue("due", fact.dueDate()).addValue("at", Timestamp.from(at)));
    }

    public List<PaymentStatusRow> ofStudent(UUID studentId) {
        return jdbc.query("SELECT * FROM payment_status_view WHERE student_id = :student ORDER BY period",
                new MapSqlParameterSource("student", studentId), ROW);
    }

    public List<PaymentStatusRow> ofGroups(Collection<UUID> groupIds) {
        if (groupIds.isEmpty()) {
            return List.of();
        }
        return jdbc.query("SELECT * FROM payment_status_view WHERE group_id IN (:groups) ORDER BY period",
                new MapSqlParameterSource("groups", groupIds), ROW);
    }

    public List<PaymentStatusRow> all() {
        return jdbc.query("SELECT * FROM payment_status_view ORDER BY period", ROW);
    }
}
