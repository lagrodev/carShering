package org.example.carshering.identity.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.carshering.identity.api.dto.request.NewPasswordRequest;
import org.example.carshering.identity.api.dto.request.RegistrationRequest;
import org.example.carshering.identity.api.dto.response.UserResponse;
import org.example.carshering.identity.api.facade.ClientResponseFacade;
import org.example.carshering.identity.application.service.ClientApplicationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RequiredArgsConstructor
@RestController
@Tag(name = "Registration", description = "User registration and password reset")
@RequestMapping("/api")
public class AuthController {

    private final ClientResponseFacade clientResponseFacade;
    private final ClientApplicationService clientService;

    @PostMapping("/registration")
    @Operation(summary = "Register", description = "Register a new user.")
    @ApiResponse(responseCode = "200", description = "User created",
            content = @Content(schema = @Schema(implementation = UserResponse.class)))
    public ResponseEntity<?> register(
            @Valid @RequestBody RegistrationRequest request
    ) {
        UserResponse user = clientResponseFacade.getClientById(clientService.createUser(request));
        return ResponseEntity.ok(user);
    }

    @PostMapping("/reset")
    @Operation(summary = "Reset password", description = "Apply a password-reset code sent by email.")
    @ApiResponse(responseCode = "200", description = "Password reset")
    @ApiResponse(responseCode = "400", description = "Invalid or expired code")
    public ResponseEntity<Void> resetPassword(
            @RequestParam("code") String code,
            @RequestBody NewPasswordRequest request
    ) {
        clientService.resetPassword(code, request);
        return ResponseEntity.ok().build();
    }
}
