package org.example.carshering.auth.controller;

import lombok.RequiredArgsConstructor;
import org.example.carshering.auth.controller.dto.GenerateTokensRequest;
import org.example.carshering.auth.service.AuthService;
import org.example.carshering.auth.service.AuthTokens;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal")
@RequiredArgsConstructor
public class InternalTokenController {

    private final AuthService authService;

    @PostMapping("/tokens")
    public AuthTokens generateTokens(@RequestBody GenerateTokensRequest request) {
        return authService.generateForUser(request.userId());
    }
}
