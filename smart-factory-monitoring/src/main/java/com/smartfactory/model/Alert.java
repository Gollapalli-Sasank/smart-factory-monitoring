package com.smartfactory.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "alerts")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Alert {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String machineCode;
    private String alertType;
    private String severity;
    private String message;
    private boolean resolved;
    private LocalDateTime createdAt;
}
