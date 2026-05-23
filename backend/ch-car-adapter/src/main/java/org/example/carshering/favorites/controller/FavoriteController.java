package org.example.carshering.favorites.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.example.carshering.common.security.UserPrincipal;
import org.example.carshering.common.domain.valueobject.CarId;
import org.example.carshering.common.domain.valueobject.ClientId;
import org.example.carshering.favorites.application.dto.FavoriteDto;
import org.example.carshering.favorites.application.service.FavoriteApplicationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/favorites")
@Tag(name = "Favorites", description = "Endpoints for managing user's favorite cars")
@PreAuthorize("isAuthenticated()")
public class FavoriteController {

    private final FavoriteApplicationService favoriteService;

    @GetMapping
    @Operation(summary = "Get User Favorites", description = "Retrieve a paginated list of user's favorite cars")
    @ApiResponse(responseCode = "200", description = "List of favorites retrieved successfully",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = FavoriteDto.class)))
    public Page<FavoriteDto> getFavorites(
            @Parameter(hidden = true) Authentication auth,
            Pageable pageable
    ) {
        return favoriteService.getAllFavoritesByClient(currentClientId(auth), pageable);
    }

    @PostMapping("/{carId}")
    @Operation(summary = "Add Favorite", description = "Add a car to user's favorites")
    @ApiResponse(responseCode = "201", description = "Favorite added successfully",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = FavoriteDto.class)))
    @ApiResponse(responseCode = "409", description = "Car already in favorites")
    public ResponseEntity<FavoriteDto> addFavorite(
            @Parameter(hidden = true) Authentication auth,
            @Parameter(description = "ID of the car to add to favorites", example = "1")
            @PathVariable Long carId
    ) {
        FavoriteDto result = favoriteService.addFavorite(new CarId(carId), currentClientId(auth));
        return ResponseEntity.status(201).body(result);
    }

    @DeleteMapping("/{carId}")
    @Operation(summary = "Delete Favorite", description = "Remove a car from user's favorites")
    @ApiResponse(responseCode = "204", description = "Favorite deleted successfully")
    @ApiResponse(responseCode = "404", description = "Favorite not found")
    public ResponseEntity<Void> deleteFavorite(
            @Parameter(hidden = true) Authentication auth,
            @Parameter(description = "ID of the car to remove from favorites", example = "1")
            @PathVariable Long carId
    ) {
        favoriteService.deleteFavorite(currentClientId(auth), new CarId(carId));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{carId}")
    @Operation(summary = "Get Favorite", description = "Check if a specific car is in user's favorites")
    @ApiResponse(responseCode = "200", description = "Favorite found",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = FavoriteDto.class)))
    @ApiResponse(responseCode = "404", description = "Favorite not found")
    public ResponseEntity<FavoriteDto> getFavorite(
            @Parameter(hidden = true) Authentication auth,
            @Parameter(description = "ID of the car to check", example = "1")
            @PathVariable Long carId
    ) {
        return ResponseEntity.ok(favoriteService.getFavoriteByClientAndCar(new CarId(carId), currentClientId(auth)));
    }

    private ClientId currentClientId(Authentication auth) {
        return new ClientId(((UserPrincipal) auth.getPrincipal()).getId());
    }
}
