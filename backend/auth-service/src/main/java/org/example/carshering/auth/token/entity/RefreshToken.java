package org.example.carshering.auth.token.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(
        name = "refresh_tokens",
        schema = "car_rental",
        indexes = @Index(columnList = "client_id")
)
public class RefreshToken {

    @Id
    @GeneratedValue(generator = "refresh_token_seq", strategy = GenerationType.SEQUENCE)
    @SequenceGenerator(name = "refresh_token_seq", sequenceName = "refresh_token_sequence", allocationSize = 1)
    private Long id;

    @Column(name = "token_hash", nullable = false, unique = true, length = 60)
    private String tokenHash;

    @Column(name = "client_id", nullable = false)
    private Long userId;

    @Column(name = "expiry_date", nullable = false)
    private Instant expiryDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    @CreationTimestamp
    private Instant createdAt;

    @Builder.Default
    @Column(nullable = false)
    private boolean revoked = false;

    @Column
    private Instant revokedAt;

    public boolean isExpired() {
        return Instant.now().isAfter(expiryDate);
    }
}
