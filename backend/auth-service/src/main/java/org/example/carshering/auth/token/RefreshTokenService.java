package org.example.carshering.auth.token;

public interface RefreshTokenService {

    String create(Long userId);

    Long rotate(String token);

    void invalidateToken(String token);

    void invalidateAll(Long userId);
}
