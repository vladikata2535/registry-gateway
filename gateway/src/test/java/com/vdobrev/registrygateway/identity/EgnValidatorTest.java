package com.vdobrev.registrygateway.identity;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class EgnValidatorTest {

    @ParameterizedTest
    @ValueSource(strings = {"8503141047", "9007022116", "7811233428", "6901305287", "9906301757"})
    void acceptsValidNumbersBornInThe1900s(String egn) {
        assertThat(EgnValidator.isValid(egn)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"0145094577", "0342119621", "1042283301"})
    void acceptsValidNumbersBornInThe2000s(String egn) {
        assertThat(EgnValidator.isValid(egn)).isTrue();
    }

    @Test
    void acceptsValidNumberBornInThe1800s() {
        assertThat(EgnValidator.isValid("5026152220")).isTrue();
    }

    @Test
    void acceptsNumberWhoseChecksumRemainderIsTen() {
        assertThat(EgnValidator.isValid("7501010010")).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"8503141048", "9007022110", "0145094570", "7501010011"})
    void rejectsInvalidChecksum(String egn) {
        assertThat(EgnValidator.isValid(egn)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"850314104", "85031410477", "1", "85031410470000"})
    void rejectsWrongLength(String egn) {
        assertThat(EgnValidator.isValid(egn)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"85031410a7", "8503-41047", " 850314104", "８５０３１４１０４７"})
    void rejectsNonDigitCharacters(String egn) {
        assertThat(EgnValidator.isValid(egn)).isFalse();
    }

    @ParameterizedTest
    @NullAndEmptySource
    void rejectsMissingValue(String egn) {
        assertThat(EgnValidator.isValid(egn)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "8513140000",
            "8500140000",
            "8502300000",
            "8502290000",
            "8504310000",
            "8503000000",
            "8553140000",
            "8533140000"
    })
    void rejectsImpossibleBirthDates(String digits) {
        assertThat(EgnValidator.isValid(withValidChecksum(digits))).isFalse();
    }

    @Test
    void acceptsLeapDayInLeapYear() {
        assertThat(EgnValidator.isValid(withValidChecksum("8402290000"))).isTrue();
    }

    private static String withValidChecksum(String tenDigits) {
        int[] weights = {2, 4, 8, 5, 10, 9, 7, 3, 6};
        var sum = 0;
        for (var i = 0; i < weights.length; i++) {
            sum += (tenDigits.charAt(i) - '0') * weights[i];
        }
        return tenDigits.substring(0, 9) + (sum % 11 % 10);
    }
}
