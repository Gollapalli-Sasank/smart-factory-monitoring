package com.smartfactory.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "production_records")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class ProductionRecord {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long machineId;
    private String machineCode;
    private String machineName;
    private int targetQuantity;
    private int actualQuantity;
    private int defectiveQuantity;
    private LocalDate productionDate;
    private LocalDateTime recordedAt;
}
