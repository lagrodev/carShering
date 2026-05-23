package org.example.carshering.auth.user.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

@Entity
@Table(name = "role", schema = "car_rental")
@Immutable
@Getter
@NoArgsConstructor
public class AuthRole {

    @Id
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;
}
