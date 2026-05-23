package org.example.carshering.identity.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.carshering.identity.api.dto.request.RoleRequested;
import org.example.carshering.identity.api.dto.response.AllUserResponse;
import org.example.carshering.identity.api.dto.response.ShortUserResponse;
import org.example.carshering.identity.api.facade.ClientResponseFacade;
import org.example.carshering.identity.application.service.ClientApplicationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "Admin Client Management", description = "Endpoints for admin client management")
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
public class AdminClientController {

    private final ClientResponseFacade clientResponseFacade;
    private final ClientApplicationService clientService;

    @GetMapping("/users/{userId}")
    @Operation(summary = "Get User by ID", description = "Retrieve detailed information about a specific user by their ID (admin access)")
    @ApiResponse(responseCode = "200", description = "User details retrieved successfully",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = AllUserResponse.class)))
    @ApiResponse(responseCode = "404", description = "User not found")
    public AllUserResponse getUser(
            @Parameter(description = "ID of the user to retrieve", example = "1", required = true)
            @PathVariable Long userId
    ) {
        return clientResponseFacade.getAllUserResponse(clientService.findUser(userId));
    }

    @GetMapping("/users")
    @Operation(summary = "Get All Users",
            description = "Retrieve a paginated list of users with optional filtering by ban status and role (admin access)")
    @ApiResponse(responseCode = "200", description = "Paginated list of users retrieved successfully",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = Page.class)))
    public Page<ShortUserResponse> getAllUsers(
            @Parameter(description = "Filter by banned status", example = "false")
            @RequestParam(value = "banned", required = false) Boolean banned,
            @Parameter(description = "Filter by role name", example = "USER")
            @RequestParam(value = "roleName", required = false) String roleName,
            @Parameter(description = "Pagination and sorting information")
            @PageableDefault(size = 20, sort = "banned") Pageable pageable
    ) {
        return clientService.filterUsersByRoleName(banned, roleName, pageable)
                .map(clientResponseFacade::getShortUserById);
    }

    @PatchMapping("/users/{userId}/ban")
    @Operation(summary = "Ban User", description = "Ban a user by their ID (admin access)")
    @ApiResponse(responseCode = "200", description = "User banned successfully")
    @ApiResponse(responseCode = "404", description = "User not found")
    public ResponseEntity<?> banUser(
            @Parameter(description = "ID of the user to ban", example = "1", required = true)
            @PathVariable Long userId
    ) {
        return ResponseEntity.ok(clientService.banUser(userId));
    }

    @PatchMapping("/users/{userId}/unban")
    @Operation(summary = "Unban User", description = "Unban a user by their ID (admin access)")
    @ApiResponse(responseCode = "200", description = "User unbanned successfully")
    @ApiResponse(responseCode = "404", description = "User not found")
    public ResponseEntity<?> unbanUser(
            @Parameter(description = "ID of the user to unban", example = "1", required = true)
            @PathVariable Long userId
    ) {
        return ResponseEntity.ok(clientService.unbanUser(userId));
    }

    @PatchMapping("/users/{userId}/updateRole")
    @Operation(summary = "Update User Role", description = "Update the role of a user by their ID (admin access)")
    @ApiResponse(responseCode = "200", description = "User role updated successfully")
    @ApiResponse(responseCode = "404", description = "User not found")
    @ApiResponse(responseCode = "400", description = "Invalid role name")
    public ResponseEntity<?> updateRole(
            @Parameter(description = "ID of the user to update role", example = "1", required = true)
            @PathVariable Long userId,
            @Valid @RequestBody RoleRequested roleRequested
    ) {
        return ResponseEntity.ok(clientService.updateRoleByName(userId, roleRequested.RoleName()));
    }
}
