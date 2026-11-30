package com.vdobrev.registrygateway.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;

class PersonalNumberTest {

    @Test
    void masksAllButTheLastFourDigits() {
        var personalNumber = new PersonalNumber("8503141047");

        assertThat(personalNumber.masked()).isEqualTo("******1047");
    }

    @Test
    void neverExposesTheFullValueThroughToString() {
        var personalNumber = new PersonalNumber("8503141047");

        assertThat(personalNumber.toString())
                .isEqualTo("******1047")
                .doesNotContain("850314");
    }

    @Test
    void hidesPersonalAndDocumentNumbersInQueryToString() {
        var query = new IdentityQuery(new PersonalNumber("8503141047"), "645128730");

        assertThat(query.toString())
                .doesNotContain("8503141047")
                .doesNotContain("645128730");
    }

    @Test
    void rejectsValuesTooShortToMask() {
        assertThatIllegalArgumentException().isThrownBy(() -> new PersonalNumber("1047"));
    }
}
