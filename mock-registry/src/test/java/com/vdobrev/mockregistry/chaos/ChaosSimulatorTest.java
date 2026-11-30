package com.vdobrev.mockregistry.chaos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class ChaosSimulatorTest {

    private static final String TIMEOUT_NUMBER = "7001011208";

    @Test
    void passesThroughWhenFaultRateIsZero() {
        var simulator = new ChaosSimulator(properties(0.0, Duration.ZERO));

        assertThatNoException().isThrownBy(() -> simulator.disrupt("8503141047"));
    }

    @Test
    void failsEveryCallWhenFaultRateIsOne() {
        var simulator = new ChaosSimulator(properties(1.0, Duration.ZERO));

        assertThatThrownBy(() -> simulator.disrupt("8503141047"))
                .isInstanceOf(RegistryUnavailableException.class);
    }

    @Test
    void holdsTheTimeoutPersonalNumberForTheConfiguredDelay() {
        var simulator = new ChaosSimulator(properties(1.0, Duration.ofMillis(200)));

        var started = System.nanoTime();
        simulator.disrupt(TIMEOUT_NUMBER);
        var elapsed = Duration.ofNanos(System.nanoTime() - started);

        assertThat(elapsed).isGreaterThanOrEqualTo(Duration.ofMillis(200));
    }

    @Test
    void rejectsMinimumLatencyAboveMaximum() {
        assertThatIllegalArgumentException().isThrownBy(() -> new ChaosProperties(
                Duration.ofSeconds(2), Duration.ofSeconds(1), 0.0, TIMEOUT_NUMBER, Duration.ZERO));
    }

    @Test
    void rejectsFaultRateOutsideZeroToOne() {
        assertThatIllegalArgumentException().isThrownBy(() -> new ChaosProperties(
                Duration.ZERO, Duration.ZERO, 1.5, TIMEOUT_NUMBER, Duration.ZERO));
    }

    private static ChaosProperties properties(double faultRate, Duration timeoutDelay) {
        return new ChaosProperties(Duration.ZERO, Duration.ZERO, faultRate, TIMEOUT_NUMBER, timeoutDelay);
    }
}
