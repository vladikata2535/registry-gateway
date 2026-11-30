package com.vdobrev.mockregistry.person;

import static org.assertj.core.api.Assertions.assertThat;

import com.vdobrev.mockregistry.contract.DocumentStatus;
import org.junit.jupiter.api.Test;

class PersonDirectoryTest {

    private final PersonDirectory directory = new PersonDirectory();

    @Test
    void findsPersonByPersonalAndDocumentNumber() {
        var person = directory.find("8503141047", "645128730");

        assertThat(person).hasValueSatisfying(found -> {
            assertThat(found.firstName()).isEqualTo("Ivan");
            assertThat(found.documentStatus()).isEqualTo(DocumentStatus.VALID);
        });
    }

    @Test
    void doesNotFindPersonWhenDocumentNumberBelongsToSomeoneElse() {
        var person = directory.find("8503141047", "648301925");

        assertThat(person).isEmpty();
    }

    @Test
    void seedCoversEveryStoredDocumentStatus() {
        var statuses = directory.all().stream().map(RegisteredPerson::documentStatus).distinct();

        assertThat(statuses).containsExactlyInAnyOrder(DocumentStatus.VALID, DocumentStatus.EXPIRED, DocumentStatus.LOST);
    }
}
