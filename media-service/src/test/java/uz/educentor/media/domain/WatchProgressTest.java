package uz.educentor.media.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class WatchProgressTest {

    private final WatchProgress watch = new WatchProgress(90);

    @Test
    void percent_furthestPositionOverDuration() {
        assertThat(watch.percent(45, 100)).isEqualByComparingTo("45.00");
        assertThat(watch.percent(1, 3)).isEqualByComparingTo("33.33");
    }

    @Test
    void percent_beyondEndOrUnknownLength() {
        assertThat(watch.percent(150, 100)).isEqualByComparingTo("100.00");
        assertThat(watch.percent(50, null)).isEqualByComparingTo("0");
        assertThat(watch.percent(0, 100)).isEqualByComparingTo("0");
    }

    @Test
    void isCompleted_from90PercentOn() {
        assertThat(watch.isCompleted(new BigDecimal("89.99"))).isFalse();
        assertThat(watch.isCompleted(new BigDecimal("90.00"))).isTrue();
        assertThat(watch.isCompleted(watch.percent(899, 1000))).isFalse();
        assertThat(watch.isCompleted(watch.percent(900, 1000))).isTrue();
    }

    @Test
    void minuteIndex_andClamp() {
        assertThat(WatchProgress.minuteIndex(0)).isZero();
        assertThat(WatchProgress.minuteIndex(59)).isZero();
        assertThat(WatchProgress.minuteIndex(60)).isEqualTo(1);
        assertThat(watch.clamp(-5, 100)).isZero();
        assertThat(watch.clamp(130, 100)).isEqualTo(100);
        assertThat(watch.clamp(130, null)).isEqualTo(130);
    }
}
