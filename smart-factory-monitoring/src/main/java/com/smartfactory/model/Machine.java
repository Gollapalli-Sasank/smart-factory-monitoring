package com.smartfactory.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "machines")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Machine {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String machineCode;

    private String name;
    private String description;
    private String category;
    private String department;
    private String location;
    private String manufacturer;
    private LocalDate installationDate;

    @Enumerated(EnumType.STRING)
    private MachineStatus status;

    private double temperature;
    private double maxTempThreshold;
    private double operatingHours;
    private double plannedHours;
    private double downtimeHours;
    private LocalDateTime lastUpdated;
}
