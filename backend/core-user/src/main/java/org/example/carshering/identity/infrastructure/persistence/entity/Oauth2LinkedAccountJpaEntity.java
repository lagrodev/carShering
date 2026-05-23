package org.example.carshering.identity.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * Links an external OAuth2 provider account to an internal client.
 *
 * One client can have multiple linked providers (GitHub, Google, …).
 * The (provider, provider_id) pair is globally unique.
 */
@Entity
@Table(
        name = "oauth2_linked_accounts",
        schema = "car_rental",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_oauth2_provider_provider_id",
                columnNames = {"provider", "provider_id"}
        )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Oauth2LinkedAccountJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "oauth2_linked_accounts_seq")
    @SequenceGenerator(
            name = "oauth2_linked_accounts_seq",
            sequenceName = "car_rental.oauth2_linked_accounts_id_seq",
            allocationSize = 1
    )
    private Long id;

    /** Internal user ID (FK to car_rental.client). */
    @Column(name = "client_id", nullable = false)
    private Long clientId;

    /** OAuth2 provider identifier, e.g. "github", "google". */
    @Column(name = "provider", nullable = false, length = 50)
    private String provider;

    /** Immutable numeric/opaque ID from the provider (never changes, unlike username). */
    @Column(name = "provider_id", nullable = false, length = 255)
    private String providerId;

    /** Email as returned by the provider at the time of linking (may differ from client.email). */
    @Column(name = "provider_email", length = 255)
    private String providerEmail;

    /** Provider username / login at the time of linking (informational, may change). */
    @Column(name = "provider_username", length = 255)
    private String providerUsername;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void prePersist() {
        if (createdAt == null) createdAt = Instant.now();
    }
}
