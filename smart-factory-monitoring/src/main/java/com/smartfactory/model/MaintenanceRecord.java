package com.smartfactory.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;

@Entity
@Table(name = "maintenance_records")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class MaintenanceRecord {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long machineId;
    private String machineCode;
    private String machineName;

    @Enumerated(EnumType.STRING)
    private MaintenanceType type;

    private String technicianName;
    private LocalDate scheduledDate;
    private String status;
    private String repairDetails;
    private String sparePartUsed;
}
