package com.sportbet.casino.roulette.engine;

import java.util.Set;

final class RouletteWheel {

    static final Set<Integer> RED_NUMBERS = Set.of(
            1, 3, 5, 7, 9, 12, 14, 16, 18, 19, 21, 23, 25, 27, 30, 32, 34, 36
    );

    private RouletteWheel() {
    }

    static String colorOf(int number) {
        if (number == 0) {
            return "GREEN";
        }
        return RED_NUMBERS.contains(number) ? "RED" : "BLACK";
    }

    static String parityOf(int number) {
        if (number == 0) {
            return "NONE";
        }
        return number % 2 == 0 ? "EVEN" : "ODD";
    }

    static String dozenOf(int number) {
        if (number == 0) {
            return "NONE";
        }
        if (number <= 12) {
            return "DOZEN_1";
        }
        if (number <= 24) {
            return "DOZEN_2";
        }
        return "DOZEN_3";
    }
}
