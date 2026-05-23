package org.example.carshering.identity.domain.valueobject.document;

import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.Period;

@Embeddable
@NoArgsConstructor(force = true, access = AccessLevel.PROTECTED)
@Getter
@EqualsAndHashCode
public class DateOfIssue {
    private static final int MAX_YEARS_AGO = 100;

    private final LocalDate value;

    private DateOfIssue(LocalDate value) {
        this.value = value;
    }

    public static DateOfIssue of(LocalDate value) {
        if (value == null) {
            throw new IllegalArgumentException("Дата выдачи документа не может быть null");
        }

        LocalDate today = LocalDate.now();

        if (value.isAfter(today)) {
            throw new IllegalArgumentException(
                String.format("Дата выдачи документа не может быть в будущем: %s", value)
            );
        }

        LocalDate minDate = today.minusYears(MAX_YEARS_AGO);
        if (value.isBefore(minDate)) {
            throw new IllegalArgumentException(
                String.format("Дата выдачи документа слишком старая (более %d лет назад): %s", MAX_YEARS_AGO, value)
            );
        }

        return new DateOfIssue(value);
    }

    public int getYearsSinceIssue() {
        return Period.between(value, LocalDate.now()).getYears();
    }

    public boolean isRecent() {
        return getYearsSinceIssue() < 1;
    }

    public boolean isOld() {
        return getYearsSinceIssue() > 10;
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
