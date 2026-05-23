package org.example.carshering.adapter.identity.domain.dto.response;

public record ClientStatusResponse(boolean verified, boolean active, String email) {
}
