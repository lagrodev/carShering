package org.example.carshering.rental.domain.valueobject;

import lombok.Getter;

@Getter
public enum RentalStateType {
    PENDING("Ожидает подтверждения") {
        @Override
        public boolean canTransitionTo(RentalStateType target) {
            return target == CONFIRMED || target == CANCELLATION_REQUESTED;
        }

        @Override
        public boolean isUpdatable() {
            return true;
        }
    },
    CONFIRMED("Подтверждён") {
        @Override
        public boolean canTransitionTo(RentalStateType target) {
            return target == ACTIVE || target == CANCELLATION_REQUESTED;
        }

        @Override
        public boolean isUpdatable() {
            return true;
        }
    },
    ACTIVE("Активен") {
        @Override
        public boolean canTransitionTo(RentalStateType target) {
            return target == COMPLETED || target == CANCELLATION_REQUESTED;
        }

        @Override
        public boolean isUpdatable() {
            return false;
        }
    },
    COMPLETED("Завершён") {
        @Override
        public boolean canTransitionTo(RentalStateType target) {
            return false;
        }

        @Override
        public boolean isUpdatable() {
            return false;
        }
    },
    CANCELLED("Отменён") {
        @Override
        public boolean canTransitionTo(RentalStateType target) {
            return false;
        }

        @Override
        public boolean isUpdatable() {
            return false;
        }
    },
    CANCELLATION_REQUESTED("Запрошена отмена") {
        @Override
        public boolean canTransitionTo(RentalStateType target) {
            return target == CANCELLED || target == ACTIVE;
        }

        @Override
        public boolean isUpdatable() {
            return false;
        }
    };

    private final String description;

    RentalStateType(String description) {
        this.description = description;
    }

    public abstract boolean canTransitionTo(RentalStateType target);

    public abstract boolean isUpdatable();

    public boolean isTerminal() {
        return this == COMPLETED || this == CANCELLED;
    }

    public boolean isActive() {
        return this == ACTIVE;
    }

    public boolean isConfirmed() {
        return this == CONFIRMED;
    }
}
