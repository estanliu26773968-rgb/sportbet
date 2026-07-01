package com.sportbet.casino.roulette.engine;

import com.sportbet.casino.roulette.engine.model.SpinOutcome;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.Random;

@Component
public class RouletteRngEngine {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int EUROPEAN_MAX = 36;

    public SpinOutcome spin() {
        return spin(null);
    }

    public SpinOutcome spin(Long debugSeed) {
        Random random = debugSeed != null ? new Random(debugSeed) : SECURE_RANDOM;
        int number = random.nextInt(EUROPEAN_MAX + 1);
        return describe(number);
    }

    public SpinOutcome describe(int number) {
        if (number < 0 || number > EUROPEAN_MAX) {
            throw new IllegalArgumentException("European roulette number must be 0-36");
        }
        return SpinOutcome.builder()
                .number(number)
                .color(RouletteWheel.colorOf(number))
                .parity(RouletteWheel.parityOf(number))
                .dozen(RouletteWheel.dozenOf(number))
                .build();
    }
}
