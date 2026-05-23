package org.example.carshering.identity.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.carshering.identity.api.dto.request.ChangePasswordRequest;
import org.example.carshering.identity.api.dto.request.CreateDocumentRequest;
import org.example.carshering.identity.api.dto.request.UpdateDocumentRequest;
import org.example.carshering.identity.api.dto.request.UpdateProfileRequest;
import org.example.carshering.identity.api.dto.response.DocumentResponse;
import org.example.carshering.identity.api.dto.response.UserResponse;
import org.example.carshering.identity.api.dto.response.VerifyStatusResponse;
import org.example.carshering.identity.api.facade.ClientResponseFacade;
import org.example.carshering.identity.application.service.ClientApplicationService;
import org.example.carshering.common.security.UserPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.Map;

@RestController
@Tag(name = "User Profile", description = "Endpoints for user profile and document management")
@RequestMapping("api/profile")
@RequiredArgsConstructor
@Slf4j
@PreAuthorize("isAuthenticated()")
public class ProfileController {

    private final ClientResponseFacade clientResponseFacade;
    private final ClientApplicationService clientService;

    @GetMapping
    @Operation(summary = "Get Profile", description = "Retrieve the profile of the authenticated user")
    @ApiResponse(responseCode = "200", description = "User profile retrieved successfully",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = UserResponse.class)))
    public ResponseEntity<?> getProfile(Authentication auth) {
        UserResponse user = clientResponseFacade.getClientById(clientService.findUser(getCurrentUserId(auth)));
        if (user == null) return ResponseEntity.noContent().build();
        return ResponseEntity.ok(user);
    }

    @GetMapping("/me")
    @Operation(summary = "Get Me", description = "Retrieve basic information about the authenticated user")
    @ApiResponse(responseCode = "200", description = "User information retrieved successfully")
    public ResponseEntity<?> me(@AuthenticationPrincipal UserPrincipal user) {
        if (user == null) return ResponseEntity.noContent().build();
        return ResponseEntity.ok(Map.of(
                "username", user.getUsername(),
                "authorities", user.getAuthorities()
        ));
    }

    @DeleteMapping
    @Operation(summary = "Delete Profile", description = "Delete the profile of the authenticated user")
    @ApiResponse(responseCode = "204", description = "Profile deleted successfully")
    public ResponseEntity<?> deleteProfile(Authentication auth) {
        clientService.deleteUser(getCurrentUserId(auth));
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    @PatchMapping("/password")
    @Operation(summary = "Change Password", description = "Change the password of the authenticated user")
    @ApiResponse(responseCode = "204", description = "Password changed successfully")
    public ResponseEntity<?> changePassword(
            Authentication auth,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        clientService.changePassword(getCurrentUserId(auth), request);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/document")
    @Operation(summary = "Get Document", description = "Retrieve the document of the authenticated user")
    @ApiResponse(responseCode = "200", description = "Document retrieved successfully",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = DocumentResponse.class)))
    public ResponseEntity<?> getDocument(Authentication auth) {
        DocumentResponse doc = clientResponseFacade.getDocumentResponse(
                clientService.findDocument(getCurrentUserId(auth)));
        if (doc == null) return ResponseEntity.noContent().build();
        return ResponseEntity.ok(doc);
    }

    @PostMapping("/document")
    @Operation(summary = "Create Document", description = "Create a new document for the authenticated user")
    @ApiResponse(responseCode = "201", description = "Document created successfully",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = DocumentResponse.class)))
    public ResponseEntity<?> createDocument(
            @Valid @RequestBody CreateDocumentRequest request,
            Authentication auth,
            UriComponentsBuilder uriComponentsBuilder
    ) {
        Long userId = getCurrentUserId(auth);
        log.info("Creating document for user ID: {}", userId);
        DocumentResponse doc = clientResponseFacade.getDocumentResponse(
                clientService.createDocument(request, userId));
        URI location = uriComponentsBuilder.path("/api/profile/document").build().toUri();
        return ResponseEntity.created(location).body(doc);
    }

    @PatchMapping("/document")
    @Operation(summary = "Update Document", description = "Update the document of the authenticated user")
    @ApiResponse(responseCode = "200", description = "Document updated successfully",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = DocumentResponse.class)))
    public ResponseEntity<?> updateDocument(
            @Valid @RequestBody UpdateDocumentRequest request,
            Authentication auth
    ) {
        Long userId = getCurrentUserId(auth);
        log.info("Updating document for user ID: {}", userId);
        return ResponseEntity.ok(clientResponseFacade.getDocumentResponse(
                clientService.updateDocument(userId, request)));
    }

    @DeleteMapping("/document")
    @Operation(summary = "Delete Document", description = "Delete the document of the authenticated user")
    @ApiResponse(responseCode = "204", description = "Document deleted successfully")
    public ResponseEntity<?> deleteDocument(Authentication auth) {
        clientService.deleteDocument(getCurrentUserId(auth));
        return ResponseEntity.noContent().build();
    }

    @PatchMapping
    @Operation(summary = "Update Profile", description = "Update the profile information of the authenticated user")
    @ApiResponse(responseCode = "204", description = "Profile updated successfully")
    public ResponseEntity<?> updateProfile(
            @Valid @RequestBody UpdateProfileRequest request,
            Authentication auth
    ) {
        clientService.updateProfile(getCurrentUserId(auth), request);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/verify")
    @Operation(summary = "Verify email", description = "Send verification letter to the authenticated user's email")
    @ApiResponse(responseCode = "200", description = "Verification letter sent successfully")
    public ResponseEntity<?> verifyEmail(Authentication auth) {
        VerifyStatusResponse response = clientService.sendForVerifyEmail(getCurrentUserId(auth));
        return ResponseEntity.ok(response);
    }

    private Long getCurrentUserId(Authentication auth) {
        return ((UserPrincipal) auth.getPrincipal()).getId();
    }
}
