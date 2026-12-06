package com.smartfactory.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "downtime_records")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class DowntimeRecord {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long machineId;
    private String machineCode;
    private String machineName;
    private String failureDescription;
    private LocalDateTime failureTime;
    private LocalDateTime recoveryTime;
    private long downtimeMinutes;
    private String status;
}
