package org.example.carshering.rental.domain.valueobject;

import java.util.Objects;

public record ContractId(Long value) {
    public ContractId {
        Objects.requireNonNull(value, "ContractId cannot be null");
    }
}
