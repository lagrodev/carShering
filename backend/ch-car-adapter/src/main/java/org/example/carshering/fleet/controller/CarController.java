package org.example.carshering.fleet.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.carshering.fleet.api.dto.request.CarFilterRequest;
import org.example.carshering.fleet.api.dto.responce.CarDetailResponse;
import org.example.carshering.fleet.api.dto.responce.CarListItemResponse;
import org.example.carshering.fleet.api.dto.responce.MinMaxCellForFilters;
import org.example.carshering.bff.service.CarFacade;
import org.example.carshering.fleet.application.dto.response.BrandDto;
import org.example.carshering.fleet.application.dto.response.CarClassDto;
import org.example.carshering.fleet.application.dto.response.ModelNameDto;
import org.example.carshering.fleet.application.service.BrandApplicationService;
import org.example.carshering.fleet.application.service.CarApplicationService;
import org.example.carshering.fleet.application.service.CarClassApplicationService;
import org.example.carshering.fleet.application.service.CarModelApplicationService;
import org.example.carshering.fleet.application.service.ModelNameApplicationService;
import org.example.carshering.common.security.UserPrincipal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

@Slf4j
@RestController
@Tag(name = "Car Catalogue", description = "Endpoints for browsing available cars and filters")
@RequiredArgsConstructor
@RequestMapping("api/car")
public class CarController {

    private final CarApplicationService carApplicationService;
    private final CarModelApplicationService carModelApplicationService;
    private final BrandApplicationService brandApplicationService;
    private final ModelNameApplicationService modelNameApplicationService;
    private final CarClassApplicationService carClassApplicationService;
    private final CarFacade carFacade;

    public static CarFilterRequest createFilter(String brand, String model, Integer minYear, Integer maxYear,
                                                String bodyType, String carClass, String carState,
                                                LocalDateTime dateStart, LocalDateTime dateEnd,
                                                BigDecimal minCell, BigDecimal maxCell) {
        List<String> brands    = brand    != null ? Arrays.asList(brand.split(","))    : List.of();
        List<String> models    = model    != null ? Arrays.asList(model.split(","))    : List.of();
        List<String> carClasses = carClass != null ? Arrays.asList(carClass.split(",")) : List.of();
        List<String> carStates  = carState != null ? Arrays.asList(carState.split(",")) : List.of();
        return new CarFilterRequest(brands, models, minYear, maxYear, bodyType, carClasses, carStates,
                dateStart, dateEnd, minCell, maxCell);
    }

    @GetMapping("/catalogue")
    @Operation(summary = "Get Car Catalogue", description = "Retrieve a paginated list of available cars with optional filtering")
    @ApiResponse(responseCode = "200", description = "Paginated list of available cars retrieved successfully",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = Page.class)))
    public Page<CarListItemResponse> getCatalogue(
            @RequestParam(value = "brand",      required = false) String brand,
            @RequestParam(value = "model",      required = false) String model,
            @RequestParam(value = "minYear",    required = false) Integer minYear,
            @RequestParam(value = "maxYear",    required = false) Integer maxYear,
            @RequestParam(value = "body_type",  required = false) String bodyType,
            @RequestParam(value = "car_class",  required = false) String carClass,
            @RequestParam(value = "date_start", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateStart,
            @RequestParam(value = "date_end",   required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateEnd,
            @RequestParam(value = "min_cell",   required = false) BigDecimal minCell,
            @RequestParam(value = "max_cell",   required = false) BigDecimal maxCell,
            @PageableDefault(size = 20) Pageable pageable,
            @Parameter(hidden = true) Authentication auth
    ) {
        var filter = createFilter(brand, model, minYear, maxYear, bodyType, carClass,
                "AVAILABLE", dateStart, dateEnd, minCell, maxCell);
        var carsPage = carApplicationService.getAllCars(pageable, filter);
        Long userId = auth != null ? ((UserPrincipal) auth.getPrincipal()).getId() : null;
        if (userId != null) {
            log.info("User '{}' is browsing the car catalogue.", auth.getName());
        }
        return carFacade.toListItemResponsePage(carsPage, userId);
    }

    @GetMapping("/filters/min-max-cell")
    @Operation(summary = "Get Min and Max Cell for Filters", description = "Retrieve the min/max rental prices for available cars")
    @ApiResponse(responseCode = "200", description = "Min/max prices retrieved successfully",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = MinMaxCellForFilters.class)))
    public MinMaxCellForFilters getMaxCell(
            @RequestParam(value = "brand",      required = false) String brand,
            @RequestParam(value = "model",      required = false) String model,
            @RequestParam(value = "minYear",    required = false) Integer minYear,
            @RequestParam(value = "maxYear",    required = false) Integer maxYear,
            @RequestParam(value = "body_type",  required = false) String bodyType,
            @RequestParam(value = "car_class",  required = false) String carClass,
            @RequestParam(value = "date_start", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateStart,
            @RequestParam(value = "date_end",   required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateEnd
    ) {
        var filter = createFilter(brand, model, minYear, maxYear, bodyType, carClass,
                "AVAILABLE", dateStart, dateEnd, null, null);
        return carApplicationService.getMinMaxCell(filter);
    }

    @GetMapping("/{carId}")
    @Operation(summary = "Get Valid Car", description = "Retrieve detailed information about a specific available car")
    @ApiResponse(responseCode = "200", description = "Car details retrieved successfully",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = CarDetailResponse.class)))
    @ApiResponse(responseCode = "404", description = "Car not found or not available")
    public CarDetailResponse findValidCar(
            @PathVariable Long carId,
            @Parameter(hidden = true) Authentication auth
    ) {
        var carDto = carApplicationService.getValidCarById(carId, false);
        Long userId = auth != null ? ((UserPrincipal) auth.getPrincipal()).getId() : null;
        return carFacade.toDetailResponse(carDto, userId);
    }

    @GetMapping("/filters/brands")
    @Operation(summary = "Get Filter Brands")
    public List<String> getBrands() {
        return brandApplicationService.getAllBrands().stream().map(BrandDto::name).toList();
    }

    @GetMapping("/filters/models")
    @Operation(summary = "Get Filter Models")
    public List<String> getModels() {
        return modelNameApplicationService.getAllCarClass().stream().map(ModelNameDto::name).toList();
    }

    @GetMapping("/filters/classes")
    @Operation(summary = "Get Filter Classes")
    public List<String> getClasses() {
        return carClassApplicationService.getAllCarClass().stream().map(CarClassDto::name).toList();
    }

    @GetMapping("/filters/body-types")
    @Operation(summary = "Get Filter Body Types")
    public List<String> getBodyTypes() {
        return carModelApplicationService.findAllBodyTypes();
    }
}
