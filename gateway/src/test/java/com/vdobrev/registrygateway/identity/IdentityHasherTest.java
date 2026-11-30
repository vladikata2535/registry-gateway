package com.vdobrev.registrygateway.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;

class IdentityHasherTest {

    private static final IdentityQuery QUERY = new IdentityQuery(new PersonalNumber("8503141047"), "645128730");

    private final IdentityHasher hasher = new IdentityHasher(new HashingProperties("unit-test-hash-secret"));

    @Test
    void producesStableHexDigestWithoutRawValues() {
        var key = hasher.identityKey(QUERY);

        assertThat(key)
                .isEqualTo(hasher.identityKey(QUERY))
                .matches("[0-9a-f]{64}")
                .doesNotContain("8503141047")
                .doesNotContain("645128730");
    }

    @Test
    void producesDifferentKeysForDifferentDocuments() {
        var other = new IdentityQuery(new PersonalNumber("8503141047"), "645128731");

        assertThat(hasher.identityKey(QUERY)).isNotEqualTo(hasher.identityKey(other));
    }

    @Test
    void dependsOnTheSecret() {
        var otherHasher = new IdentityHasher(new HashingProperties("another-hash-secret"));

        assertThat(hasher.identityKey(QUERY)).isNotEqualTo(otherHasher.identityKey(QUERY));
    }

    @Test
    void rejectsShortSecrets() {
        assertThatIllegalArgumentException().isThrownBy(() -> new HashingProperties("short"));
    }
}
