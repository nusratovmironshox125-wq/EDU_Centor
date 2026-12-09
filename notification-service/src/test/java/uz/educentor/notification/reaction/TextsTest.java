package uz.educentor.notification.reaction;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class TextsTest {

    @Test
    void money_groupsThousandsWithSpaces_andDropsZeroKopecks() {
        assertThat(Texts.money(new BigDecimal("1250000.00"))).isEqualTo("1 250 000");
        assertThat(Texts.money(new BigDecimal("1500.5"))).isEqualTo("1 500,5");
        assertThat(Texts.money(null)).isEqualTo("0");
    }

    @Test
    void unknownCodes_areShownAsIs() {
        assertThat(Texts.riskReason("CONSECUTIVE_ABSENCES")).isEqualTo("ketma-ket darsga kelmagan");
        assertThat(Texts.riskReason("SOMETHING_NEW")).isEqualTo("SOMETHING_NEW");
        assertThat(Texts.paymentStatus("OVERDUE")).isEqualTo("muddati o'tgan");
    }
}
