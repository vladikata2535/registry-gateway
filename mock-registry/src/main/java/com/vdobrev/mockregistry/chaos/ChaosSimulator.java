package com.vdobrev.mockregistry.chaos;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.stereotype.Component;

@Component
public class ChaosSimulator {

    private final ChaosProperties properties;

    public ChaosSimulator(ChaosProperties properties) {
        this.properties = properties;
    }

    public void disrupt(String personalNumber) {
        if (personalNumber.equals(properties.timeoutPersonalNumber())) {
            pause(properties.timeoutDelay());
            return;
        }
        pause(randomLatency());
        if (ThreadLocalRandom.current().nextDouble() < properties.faultRate()) {
            throw new RegistryUnavailableException();
        }
    }

    private Duration randomLatency() {
        var min = properties.minLatency().toMillis();
        var max = properties.maxLatency().toMillis();
        return Duration.ofMillis(ThreadLocalRandom.current().nextLong(min, max + 1));
    }

    private static void pause(Duration duration) {
        if (duration.isZero()) {
            return;
        }
        try {
            Thread.sleep(duration);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
