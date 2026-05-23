package org.example.carshering.rental.api.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Request to filter contracts")
public record FilterContractRequest(
        @Schema(description = "Filter by contract status", example = "ACTIVE")
        String status,
        @Schema(description = "Filter by user ID", example = "1")
        Long idUser,
        @Schema(description = "Filter by car ID", example = "1")
        Long idCar,
        // brand/bodyType/carClass accepted for API compatibility but not applied at DB level yet
        @Schema(description = "Filter by car brand (not yet applied at DB level)", example = "Toyota")
        String brand,
        @Schema(description = "Filter by body type (not yet applied at DB level)", example = "Sedan")
        String bodyType,
        @Schema(description = "Filter by car class (not yet applied at DB level)", example = "Economy")
        String carClass
) {}
