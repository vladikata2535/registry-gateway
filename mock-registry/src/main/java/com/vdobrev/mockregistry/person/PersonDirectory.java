package com.vdobrev.mockregistry.person;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toUnmodifiableMap;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class PersonDirectory {

    private final Map<IdentityKey, RegisteredPerson> people;

    public PersonDirectory() {
        this(FictionalPeople.ALL);
    }

    PersonDirectory(Collection<RegisteredPerson> people) {
        this.people = people.stream()
                .collect(toUnmodifiableMap(IdentityKey::of, identity()));
    }

    public Optional<RegisteredPerson> find(String personalNumber, String documentNumber) {
        return Optional.ofNullable(people.get(new IdentityKey(personalNumber, documentNumber)));
    }

    Collection<RegisteredPerson> all() {
        return people.values();
    }

    private record IdentityKey(String personalNumber, String documentNumber) {

        static IdentityKey of(RegisteredPerson person) {
            return new IdentityKey(person.personalNumber(), person.documentNumber());
        }
    }
}
