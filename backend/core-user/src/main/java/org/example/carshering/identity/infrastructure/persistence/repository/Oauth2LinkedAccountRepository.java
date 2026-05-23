package org.example.carshering.identity.infrastructure.persistence.repository;

import org.example.carshering.identity.infrastructure.persistence.entity.Oauth2LinkedAccountJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface Oauth2LinkedAccountRepository extends JpaRepository<Oauth2LinkedAccountJpaEntity, Long> {

    Optional<Oauth2LinkedAccountJpaEntity> findByProviderAndProviderId(String provider, String providerId);

    List<Oauth2LinkedAccountJpaEntity> findAllByClientId(Long clientId);
}
