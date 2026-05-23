package org.example.carshering.fleet.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.carshering.common.domain.valueobject.CarId;
import org.example.carshering.fleet.api.dto.request.create.CreateCarRequest;
import org.example.carshering.fleet.api.dto.request.update.UpdateCarRequest;
import org.example.carshering.fleet.api.dto.request.update.UpdateCarStateRequest;
import org.example.carshering.fleet.api.dto.responce.CarDetailResponse;
import org.example.carshering.fleet.api.dto.responce.CarListItemResponse;
import org.example.carshering.fleet.api.dto.responce.CarStateResponse;
import org.example.carshering.bff.service.CarFacade;
import org.example.carshering.fleet.application.service.CarApplicationService;
import org.example.carshering.fleet.infrastructure.image.ImageService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.IntStream;

@RequiredArgsConstructor
@RequestMapping("/api/admin/cars")
@Tag(name = "Admin Car Management", description = "Endpoints for admin car management")
@RestController
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
public class AdminCarController {

    private final CarApplicationService carService;
    private final CarFacade carFacade;
    private final ImageService imageService;

    @GetMapping("/{carId}")
    @Operation(summary = "Get Car by ID", description = "Retrieve detailed information about a specific car (admin access)")
    @ApiResponse(responseCode = "200", description = "Car details retrieved successfully",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = CarDetailResponse.class)))
    @ApiResponse(responseCode = "404", description = "Car not found")
    public ResponseEntity<CarDetailResponse> getCar(@PathVariable Long carId) {
        return ResponseEntity.ok(carFacade.toDetailResponse(carService.getCarById(new CarId(carId)), null));
    }

    @PatchMapping("/{carId}")
    @Operation(summary = "Update Car", description = "Update the details of an existing car (admin access)")
    @ApiResponse(responseCode = "200", description = "Car updated successfully",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = CarDetailResponse.class)))
    public ResponseEntity<CarDetailResponse> updateCar(
            @PathVariable Long carId,
            @RequestBody @Valid UpdateCarRequest request
    ) {
        return ResponseEntity.ok(carFacade.toDetailResponse(carService.updateCar(carId, request), null));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Create Car", description = "Create a new car with image (admin access). Multipart: 'car' (JSON) + 'image' (file).")
    @ApiResponse(responseCode = "201", description = "Car created successfully",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = CarDetailResponse.class)))
    public ResponseEntity<CarDetailResponse> createCar(
            @RequestPart("car") @Valid CreateCarRequest request,
            @RequestPart("image") MultipartFile image
    ) {
        CarDetailResponse car = carFacade.toDetailResponse(carService.createCar(request));
        imageService.uploadToStorage(car.id(), image);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(carFacade.toDetailResponse(carService.getCarById(new CarId(car.id()))));
    }

    @DeleteMapping("/{carId}")
    @Operation(summary = "Delete Car", description = "Delete an existing car (admin access)")
    @ApiResponse(responseCode = "204", description = "Car deleted successfully")
    public ResponseEntity<?> deleteCar(@PathVariable Long carId) {
        carService.deleteCar(carId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{carId}/state")
    @Operation(summary = "Update Car State", description = "Update the state of a specific car (admin access)")
    @ApiResponse(responseCode = "200", description = "Car state updated successfully",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = CarDetailResponse.class)))
    public ResponseEntity<CarDetailResponse> updateCarState(
            @PathVariable Long carId,
            @RequestBody @Valid UpdateCarStateRequest request
    ) {
        return ResponseEntity.ok(carFacade.toDetailResponse(carService.updateCarState(carId, request.stateName())));
    }

    @GetMapping
    @Operation(summary = "Get Cars", description = "Retrieve a paginated list of all cars with optional filtering (admin access)")
    @ApiResponse(responseCode = "200", description = "Paginated list of cars retrieved successfully",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = Page.class)))
    public Page<CarListItemResponse> getCars(
            @RequestParam(value = "brand",      required = false) String brand,
            @RequestParam(value = "model",      required = false) String model,
            @RequestParam(value = "minYear",    required = false) Integer minYear,
            @RequestParam(value = "maxYear",    required = false) Integer maxYear,
            @RequestParam(value = "body_type",  required = false) String bodyType,
            @RequestParam(value = "car_class",  required = false) String carClass,
            @RequestParam(value = "car_state",  required = false) String carState,
            @RequestParam(value = "date_start", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateStart,
            @RequestParam(value = "date_end",   required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateEnd,
            @RequestParam(value = "min_cell",   required = false) BigDecimal minCell,
            @RequestParam(value = "max_cell",   required = false) BigDecimal maxCell,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        var filter = CarController.createFilter(brand, model, minYear, maxYear, bodyType, carClass,
                carState, dateStart, dateEnd, minCell, maxCell);
        return carFacade.toListItemResponsePage(carService.getAllCars(pageable, filter), null);
    }

    @GetMapping("/state")
    @Operation(summary = "Get All Car States", description = "Retrieve a list of all possible car states (admin access)")
    @ApiResponse(responseCode = "200", description = "List of car states retrieved successfully")
    public List<CarStateResponse> allCarStates() {
        List<String> states = carService.getAllStates();
        return IntStream.range(0, states.size())
                .mapToObj(i -> CarStateResponse.builder().id((long) (i + 1)).status(states.get(i)).build())
                .toList();
    }
}
