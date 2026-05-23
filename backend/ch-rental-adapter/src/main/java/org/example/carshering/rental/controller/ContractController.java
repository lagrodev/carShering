package org.example.carshering.rental.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.carshering.rental.api.dto.request.CreateContractRequest;
import org.example.carshering.rental.api.dto.request.UpdateContractRequest;
import org.example.carshering.rental.api.dto.response.ContractResponse;
import org.example.carshering.bff.service.ContractResponseFacade;
import org.example.carshering.rental.application.service.ContractApplicationService;
import org.example.carshering.common.domain.valueobject.ClientId;
import org.example.carshering.rental.domain.valueobject.ContractId;
import org.example.carshering.common.security.UserPrincipal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.math.BigDecimal;
import java.net.URI;

@RestController
@Tag(name = "Contract Management", description = "Endpoints for user contract management")
@RequestMapping("api/contracts")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class ContractController {

    private final ContractApplicationService contractService;
    private final ContractResponseFacade responseFacade;

    @PostMapping
    @Operation(summary = "Create Contract", description = "Create a new rental contract for the authenticated user")
    @ApiResponse(responseCode = "201", description = "Contract created successfully",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ContractResponse.class)))
    @ApiResponse(responseCode = "400", description = "Invalid request data or car not available for specified dates")
    @ApiResponse(responseCode = "404", description = "Car not found")
    public ResponseEntity<?> createContract(
            @Valid @RequestBody CreateContractRequest request,
            Authentication auth
    ) {
        Long userId = getCurrentUserId(auth);
        BigDecimal money = responseFacade.getCarPricePerHour(request.carId());
        var contractDto = contractService.createContract(userId, request, money);
        ContractResponse response = responseFacade.getContractResponse(contractDto);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(response.id()).toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping
    @Operation(summary = "Get User Contracts", description = "Retrieve all rental contracts for the authenticated user")
    @ApiResponse(responseCode = "200", description = "Paginated list of user contracts retrieved successfully",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = Page.class)))
    public Page<ContractResponse> getAllContracts(Authentication auth, Pageable pageable) {
        var contractDtos = contractService.getAllContractsByClientId(new ClientId(getCurrentUserId(auth)), pageable);
        return responseFacade.getContractsResponses(contractDtos);
    }

    @GetMapping("/{contractId}")
    @Operation(summary = "Get Contract", description = "Retrieve a specific contract by ID (only for contract owner)")
    @ApiResponse(responseCode = "200", description = "Contract details retrieved successfully",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ContractResponse.class)))
    @ApiResponse(responseCode = "403", description = "Access denied — not contract owner")
    @ApiResponse(responseCode = "404", description = "Contract not found")
    public ResponseEntity<ContractResponse> getContract(
            @Parameter(description = "ID of the contract", example = "1", required = true)
            @PathVariable Long contractId,
            Authentication auth
    ) {
        var contractDto = contractService.getUserContract(contractId, getCurrentUserId(auth));
        return ResponseEntity.ok(responseFacade.getContractResponse(contractDto));
    }

    @DeleteMapping("/{contractId}/cancel")
    @Operation(summary = "Cancel User Contract", description = "Cancel a rental contract (only contract owner can cancel)")
    @ApiResponse(responseCode = "204", description = "Contract cancelled successfully")
    @ApiResponse(responseCode = "403", description = "Access denied — not contract owner")
    @ApiResponse(responseCode = "404", description = "Contract not found")
    public ResponseEntity<?> cancelContract(
            @Parameter(description = "ID of the contract to cancel", example = "1", required = true)
            @PathVariable Long contractId,
            Authentication auth
    ) {
        contractService.cancelContractByUser(new ClientId(getCurrentUserId(auth)), new ContractId(contractId));
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{contractId}")
    @Operation(summary = "Update Contract", description = "Update the rental dates of an existing contract (only contract owner)")
    @ApiResponse(responseCode = "200", description = "Contract updated successfully",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ContractResponse.class)))
    @ApiResponse(responseCode = "403", description = "Access denied — not contract owner")
    @ApiResponse(responseCode = "404", description = "Contract not found")
    public ResponseEntity<ContractResponse> updateContract(
            @Parameter(description = "ID of the contract to update", example = "1", required = true)
            @PathVariable Long contractId,
            @Valid @RequestBody UpdateContractRequest request,
            Authentication auth
    ) {
        var response = contractService.updateContract(getCurrentUserId(auth), contractId, request);
        return ResponseEntity.ok(responseFacade.getContractResponse(response));
    }

    private Long getCurrentUserId(Authentication auth) {
        return ((UserPrincipal) auth.getPrincipal()).getId();
    }
}
