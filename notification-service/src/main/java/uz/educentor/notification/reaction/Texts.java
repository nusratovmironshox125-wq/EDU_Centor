package uz.educentor.notification.reaction;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;

/**
 * Formatting of message texts (users read them in Uzbek).
 */
final class Texts {

    static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private static final Map<String, String> PAYMENT_STATUS = Map.of(
            "PAID", "to'langan", "PARTIAL", "qisman to'langan", "PENDING", "kutilmoqda",
            "OVERDUE", "muddati o'tgan", "FROZEN", "muzlatilgan");

    private static final Map<String, String> RISK_REASONS = Map.of(
            "CONSECUTIVE_ABSENCES", "ketma-ket darsga kelmagan",
            "LOW_ATTENDANCE", "davomat past",
            "FALLING_GRADES", "baholar pasaygan",
            "OVERDUE_DEBT", "to'lov kechikkan",
            "NO_VIDEO_ACTIVITY", "video darslarni ko'rmagan",
            "MISSED_ASSIGNMENTS", "vazifalar topshirilmagan");

    private Texts() {
    }

    /** 1250000.5 → "1 250 000,50" so'm style without trailing zeros: "1 250 000". */
    static String money(BigDecimal amount) {
        if (amount == null) {
            return "0";
        }
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.ROOT);
        symbols.setGroupingSeparator(' ');
        symbols.setDecimalSeparator(',');
        DecimalFormat format = new DecimalFormat("#,##0.##", symbols);
        return format.format(amount.setScale(2, RoundingMode.HALF_UP));
    }

    static String percent(BigDecimal value) {
        return value == null ? "-" : value.setScale(1, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString() + "%";
    }

    static String paymentStatus(String status) {
        return status == null ? "-" : PAYMENT_STATUS.getOrDefault(status, status);
    }

    static String riskReason(String code) {
        return RISK_REASONS.getOrDefault(code, code);
    }
}
