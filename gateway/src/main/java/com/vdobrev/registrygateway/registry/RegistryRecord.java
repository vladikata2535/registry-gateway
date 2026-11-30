package com.vdobrev.registrygateway.registry;

import java.time.LocalDate;
import java.util.Objects;
import org.springframework.lang.Nullable;

public record RegistryRecord(Person person, Document document) {

    public RegistryRecord {
        Objects.requireNonNull(person, "person");
        Objects.requireNonNull(document, "document");
    }

    public record Person(String firstName, @Nullable String middleName, String lastName, LocalDate birthDate) {

        public Person {
            Objects.requireNonNull(firstName, "firstName");
            Objects.requireNonNull(lastName, "lastName");
            Objects.requireNonNull(birthDate, "birthDate");
        }
    }

    public record Document(DocumentType type, DocumentStatus status, LocalDate validUntil) {

        public Document {
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(status, "status");
            Objects.requireNonNull(validUntil, "validUntil");
        }
    }

    public enum DocumentType {
        ID_CARD,
        PASSPORT
    }

    public enum DocumentStatus {
        VALID,
        EXPIRED,
        LOST
    }
}
