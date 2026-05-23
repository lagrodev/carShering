package org.example.carshering.rental.domain.valueobject;

import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.example.carshering.common.exceptions.custom.BusinessConflictException;
import org.example.carshering.common.exceptions.custom.NotFoundException;

import java.time.Duration;
import java.time.LocalDateTime;

@Embeddable
@NoArgsConstructor(force = true, access = AccessLevel.PROTECTED)
@Getter
@EqualsAndHashCode
public class RentalPeriod {
    private static final long MAX_RENTAL_DAYS = 90;
    private static final long MIN_RENTAL_MINUTES = 30;

    private final LocalDateTime startDate;
    private final LocalDateTime endDate;
    private final Long durationMinutes;

    private RentalPeriod(LocalDateTime startDate, LocalDateTime endDate) {
        this.startDate = startDate;
        this.endDate = endDate;
        this.durationMinutes = Duration.between(startDate, endDate).toMinutes();
    }

    public static RentalPeriod of(LocalDateTime startDate, LocalDateTime endDate) {
        if (startDate == null) {
            throw new NotFoundException("Rental start date cannot be null");
        }
        if (endDate == null) {
            throw new NotFoundException("Rental end date cannot be null");
        }

        if (!endDate.isAfter(startDate)) {
            throw new BusinessConflictException(
                String.format("Rental end date (%s) must be after start date (%s)", endDate, startDate)
            );
        }

        long durationMinutes = Duration.between(startDate, endDate).toMinutes();

        if (durationMinutes < MIN_RENTAL_MINUTES) {
            throw new BusinessConflictException(
                String.format("Minimum rental duration: %d minutes. Got: %d minutes",
                    MIN_RENTAL_MINUTES, durationMinutes)
            );
        }

        long durationDays = Duration.between(startDate, endDate).toDays();
        if (durationDays > MAX_RENTAL_DAYS) {
            throw new BusinessConflictException(
                String.format("Maximum rental duration: %d days. Got: %d days",
                    MAX_RENTAL_DAYS, durationDays)
            );
        }

        return new RentalPeriod(startDate, endDate);
    }

    public long getDurationInHours() {
        return durationMinutes / 60;
    }

    public long getDurationInDays() {
        return durationMinutes / (60 * 24);
    }

    public boolean overlaps(RentalPeriod other) {
        if (other == null) {
            return false;
        }
        return !this.endDate.isBefore(other.startDate) && !this.startDate.isAfter(other.endDate);
    }

    public boolean contains(LocalDateTime date) {
        if (date == null) {
            return false;
        }
        return !date.isBefore(startDate) && !date.isAfter(endDate);
    }

    public boolean isLongTerm() {
        return getDurationInDays() > 7;
    }

    public boolean isShortTerm() {
        return getDurationInHours() < 24;
    }

    public boolean hasStarted() {
        return LocalDateTime.now().isAfter(startDate);
    }

    public boolean hasEnded() {
        return LocalDateTime.now().isAfter(endDate);
    }

    public boolean isActive() {
        LocalDateTime now = LocalDateTime.now();
        return !now.isBefore(startDate) && !now.isAfter(endDate);
    }

    @Override
    public String toString() {
        return String.format("RentalPeriod[%s - %s, %d minutes]", startDate, endDate, durationMinutes);
    }

    public void updatePeriod(RentalPeriod newPeriod) {
    }
}
