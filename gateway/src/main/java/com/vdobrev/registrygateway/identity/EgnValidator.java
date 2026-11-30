package com.vdobrev.registrygateway.identity;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.regex.Pattern;

public final class EgnValidator {

    private static final Pattern TEN_DIGITS = Pattern.compile("\\d{10}");
    private static final int[] WEIGHTS = {2, 4, 8, 5, 10, 9, 7, 3, 6};

    private EgnValidator() {
    }

    public static boolean isValid(String egn) {
        return egn != null
                && TEN_DIGITS.matcher(egn).matches()
                && hasValidBirthDate(egn)
                && hasValidChecksum(egn);
    }

    private static boolean hasValidBirthDate(String egn) {
        var year = twoDigits(egn, 0);
        var encodedMonth = twoDigits(egn, 2);
        var day = twoDigits(egn, 4);
        try {
            LocalDate.of(century(encodedMonth) + year, encodedMonth % 20, day);
            return true;
        } catch (DateTimeException e) {
            return false;
        }
    }

    private static int century(int encodedMonth) {
        if (encodedMonth > 40) {
            return 2000;
        }
        if (encodedMonth > 20) {
            return 1800;
        }
        return 1900;
    }

    private static boolean hasValidChecksum(String egn) {
        var sum = 0;
        for (var i = 0; i < WEIGHTS.length; i++) {
            sum += digit(egn, i) * WEIGHTS[i];
        }
        var expected = sum % 11 % 10;
        return expected == digit(egn, 9);
    }

    private static int twoDigits(String egn, int start) {
        return digit(egn, start) * 10 + digit(egn, start + 1);
    }

    private static int digit(String egn, int index) {
        return egn.charAt(index) - '0';
    }
}
