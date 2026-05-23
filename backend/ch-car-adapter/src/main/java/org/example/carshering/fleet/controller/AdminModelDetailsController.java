package org.example.carshering.fleet.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.carshering.fleet.api.dto.request.FilterCarModelRequest;
import org.example.carshering.fleet.api.dto.request.create.CreateCarModelName;
import org.example.carshering.fleet.api.dto.request.create.CreateCarModelRequest;
import org.example.carshering.fleet.api.dto.request.create.CreateCarModelsBrand;
import org.example.carshering.fleet.api.dto.request.update.UpdateCarModelRequest;
import org.example.carshering.fleet.api.dto.responce.BrandResponse;
import org.example.carshering.fleet.api.dto.responce.CarModelResponse;
import org.example.carshering.fleet.api.dto.responce.ModelNameResponse;
import org.example.carshering.fleet.api.facade.BrandFacade;
import org.example.carshering.fleet.api.facade.CarClassFacade;
import org.example.carshering.fleet.api.facade.CarModelFacade;
import org.example.carshering.fleet.api.facade.ModelNameFacade;
import org.example.carshering.fleet.application.dto.response.BrandDto;
import org.example.carshering.fleet.application.dto.response.CarClassDto;
import org.example.carshering.fleet.application.dto.response.ModelNameDto;
import org.example.carshering.fleet.application.service.BrandApplicationService;
import org.example.carshering.fleet.application.service.CarClassApplicationService;
import org.example.carshering.fleet.application.service.CarModelApplicationService;
import org.example.carshering.fleet.application.service.ModelNameApplicationService;
import org.example.carshering.fleet.domain.valueobject.id.ModelId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Tag(name = "Admin Model Details Management", description = "Endpoints for admin model details management")
@RequiredArgsConstructor
@RequestMapping("/api/admin")
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
public class AdminModelDetailsController {

    private final CarModelApplicationService carModelService;
    private final BrandApplicationService carBrandService;
    private final ModelNameApplicationService carModelNameService;
    private final CarClassApplicationService carClassService;
    private final BrandFacade brandFacade;
    private final ModelNameFacade modelNameFacade;
    private final CarModelFacade carModelFacade;
    private final CarClassFacade carClassFacade;

    @GetMapping("/models")
    @Operation(summary = "Get Models", description = "Retrieve a paginated list of car models with optional filtering (admin access)")
    @ApiResponse(responseCode = "200", description = "Paginated list of car models retrieved successfully",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = Page.class)))
    public Page<CarModelResponse> allModels(
            @RequestParam(value = "brand",      required = false) String brand,
            @RequestParam(value = "body_type",  required = false) String bodyType,
            @RequestParam(value = "car_class",  required = false) String carClass,
            @PageableDefault(size = 20, sort = "brand.name") Pageable pageable
    ) {
        var filter = new FilterCarModelRequest(brand, bodyType, carClass, false);
        return carModelFacade.toResponsePage(carModelService.getAllModelsIncludingDeleted(filter, pageable));
    }

    @GetMapping("/models/{modelId}")
    @Operation(summary = "Get Model by ID", description = "Retrieve a specific car model (admin access)")
    @ApiResponse(responseCode = "200", description = "Model details retrieved successfully",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = CarModelResponse.class)))
    public CarModelResponse getModelById(
            @Parameter(description = "ID of the model to retrieve", example = "1", required = true)
            @PathVariable Long modelId
    ) {
        return carModelFacade.toResponse(carModelService.getModelById(new ModelId(modelId)));
    }

    @PostMapping("/filters/brands")
    @Operation(summary = "Create Brand", description = "Create a new car brand (admin access)")
    @ApiResponse(responseCode = "201", description = "Brand created successfully",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = BrandResponse.class)))
    public ResponseEntity<BrandResponse> createBrands(@RequestBody @Valid CreateCarModelsBrand request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(brandFacade.toResponse(carBrandService.createBrand(request)));
    }

    @PostMapping("/filters/models")
    @Operation(summary = "Create Model Name", description = "Create a new model name (admin access)")
    @ApiResponse(responseCode = "201", description = "Model name created successfully")
    public ResponseEntity<?> createModels(@RequestBody @Valid CreateCarModelName request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(modelNameFacade.toResponse(carModelNameService.createCarClass(request)));
    }

    @PostMapping("/filters/classes")
    @Operation(summary = "Create Class", description = "Create a new car class (admin access)")
    @ApiResponse(responseCode = "201", description = "Car class created successfully")
    public ResponseEntity<?> createClasses(@RequestBody @Valid CreateCarModelName request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(carClassFacade.toResponse(carClassService.createCarClass(request)));
    }

    @GetMapping("/filters/brands")
    @Operation(summary = "Get Brands")
    public List<String> getBrands() {
        return carBrandService.getAllBrands().stream().map(BrandDto::name).toList();
    }

    @GetMapping("/filters/models")
    @Operation(summary = "Get Model Names")
    public List<String> getModels() {
        return carModelNameService.getAllCarClass().stream().map(ModelNameDto::name).toList();
    }

    @GetMapping("/filters/classes")
    @Operation(summary = "Get Classes")
    public List<String> getClasses() {
        return carClassService.getAllCarClass().stream().map(CarClassDto::name).toList();
    }

    @PutMapping("/models/{modelId}")
    @Operation(summary = "Update Model", description = "Update an existing car model (admin access)")
    @ApiResponse(responseCode = "200", description = "Model updated successfully",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = CarModelResponse.class)))
    public ResponseEntity<CarModelResponse> updateModel(
            @RequestBody UpdateCarModelRequest request,
            @PathVariable Long modelId
    ) {
        return ResponseEntity.ok(carModelFacade.toResponse(carModelService.updateModel(new ModelId(modelId), request)));
    }

    @PostMapping("/models")
    @Operation(summary = "Create Model", description = "Create a new car model (admin access)")
    @ApiResponse(responseCode = "201", description = "Model created successfully",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = CarModelResponse.class)))
    public ResponseEntity<CarModelResponse> createModel(@RequestBody @Valid CreateCarModelRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(carModelFacade.toResponse(carModelService.createModel(request)));
    }

    @DeleteMapping("/models/{modelId}")
    @Operation(summary = "Delete Model", description = "Delete an existing car model (admin access)")
    @ApiResponse(responseCode = "204", description = "Model deleted successfully")
    public ResponseEntity<?> deleteModel(@PathVariable Long modelId) {
        carModelService.deleteModel(new ModelId(modelId));
        return ResponseEntity.noContent().build();
    }
}
