package com.vdobrev.mockregistry.person;

import static com.vdobrev.mockregistry.contract.DocumentStatus.EXPIRED;
import static com.vdobrev.mockregistry.contract.DocumentStatus.LOST;
import static com.vdobrev.mockregistry.contract.DocumentStatus.VALID;
import static com.vdobrev.mockregistry.contract.DocumentType.ID_CARD;
import static com.vdobrev.mockregistry.contract.DocumentType.PASSPORT;

import java.time.LocalDate;
import java.util.List;

final class FictionalPeople {

    static final List<RegisteredPerson> ALL = List.of(
            new RegisteredPerson("8503141047", "645128730", "Ivan", "Petrov", "Testov",
                    LocalDate.of(1985, 3, 14), ID_CARD, LocalDate.of(2031, 3, 14), VALID),
            new RegisteredPerson("9007022116", "648301925", "Maria", "Georgieva", "Primerova",
                    LocalDate.of(1990, 7, 2), ID_CARD, LocalDate.of(2029, 7, 2), VALID),
            new RegisteredPerson("7811233428", "382947156", "Georgi", "Stoyanov", "Mockov",
                    LocalDate.of(1978, 11, 23), PASSPORT, LocalDate.of(2030, 11, 23), VALID),
            new RegisteredPerson("0145094577", "651093847", "Elena", "Dimitrova", "Fiktivna",
                    LocalDate.of(2001, 5, 9), ID_CARD, LocalDate.of(2032, 5, 9), VALID),
            new RegisteredPerson("6901305287", "379218465", "Nikolay", "Hristov", "Obraztsov",
                    LocalDate.of(1969, 1, 30), PASSPORT, LocalDate.of(2028, 1, 30), VALID),
            new RegisteredPerson("9906301757", "657392018", "Viktoria", "Nikolova", "Primerova",
                    LocalDate.of(1999, 6, 30), ID_CARD, LocalDate.of(2033, 6, 30), VALID),
            new RegisteredPerson("9509176335", "612874539", "Desislava", "Petrova", "Probna",
                    LocalDate.of(1995, 9, 17), ID_CARD, LocalDate.of(2024, 9, 17), EXPIRED),
            new RegisteredPerson("6012057467", "341928576", "Stefan", "Kolev", "Izmislenov",
                    LocalDate.of(1960, 12, 5), PASSPORT, LocalDate.of(2023, 12, 5), EXPIRED),
            new RegisteredPerson("8804288516", "639475821", "Radostina", "Ilieva", "Demova",
                    LocalDate.of(1988, 4, 28), ID_CARD, LocalDate.of(2030, 4, 28), LOST),
            new RegisteredPerson("0342119621", "395817264", "Kaloyan", "Atanasov", "Testov",
                    LocalDate.of(2003, 2, 11), PASSPORT, LocalDate.of(2031, 2, 11), LOST));

    private FictionalPeople() {
    }
}
