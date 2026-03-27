package com.example.user_service.model;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "users") // ✅ IMPORTANT (avoid 'user')
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Column(unique = true, nullable = false)
    private String phone;

    @Column(unique = true)
    private String email;
}