package org.example.carshering.auth.user.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

@Entity
@Table(name = "client", schema = "car_rental")
@Immutable
@Getter
@NoArgsConstructor
public class AuthUser {

    @Id
    private Long id;

    @Column(name = "login")
    private String username;

    @Column(name = "password")
    private String passwordHash;

    @Column(name = "email")
    private String email;

    @Column(name = "email_verified")
    private boolean emailVerified;

    @Column(name = "is_banned")
    private boolean banned;

    @Column(name = "is_deleted")
    private boolean deleted;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "role_id")
    private AuthRole role;
}
