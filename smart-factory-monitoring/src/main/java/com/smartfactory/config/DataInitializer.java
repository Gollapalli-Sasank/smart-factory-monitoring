package com.smartfactory.config;

import com.smartfactory.model.*;
import com.smartfactory.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepo;
    private final MachineRepository machineRepo;
    private final ProductionRecordRepository productionRepo;
    private final DowntimeRecordRepository downtimeRepo;
    private final MaintenanceRecordRepository maintenanceRepo;
    private final SparePartRepository sparePartRepo;
    private final AlertRepository alertRepo;
    private final AuditLogRepository auditRepo;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (userRepo.count() == 0) {
            userRepo.saveAll(List.of(
                User.builder().username("admin").password(passwordEncoder.encode("admin123"))
                    .fullName("Factory Administrator").role(Role.ADMIN).active(true).build(),
                User.builder().username("supervisor").password(passwordEncoder.encode("super123"))
                    .fullName("Shift Supervisor").role(Role.SUPERVISOR).active(true).build(),
                User.builder().username("maintenance").password(passwordEncoder.encode("maint123"))
                    .fullName("Lead Technician").role(Role.MAINTENANCE).active(true).build()
            ));
        }

        if (machineRepo.count() == 0) {
            Machine m1 = machineRepo.save(Machine.builder()
                .machineCode("M001").name("CNC Machine").description("5-Axis Precision CNC")
                .category("Machining").department("Production").location("Bay A1").manufacturer("Siemens")
                .installationDate(LocalDate.of(2023, 3, 15)).status(MachineStatus.RUNNING)
                .temperature(68.5).maxTempThreshold(85.0).operatingHours(142).plannedHours(160)
                .downtimeHours(6).lastUpdated(LocalDateTime.now()).build());

            Machine m2 = machineRepo.save(Machine.builder()
                .machineCode("M002").name("Conveyor Belt").description("Automated Assembly Line")
                .category("Material Handling").department("Packaging").location("Bay B2").manufacturer("Bosch Rexroth")
                .installationDate(LocalDate.of(2022, 8, 10)).status(MachineStatus.RUNNING)
                .temperature(49.2).maxTempThreshold(75.0).operatingHours(150).plannedHours(160)
                .downtimeHours(4).lastUpdated(LocalDateTime.now()).build());

            Machine m3 = machineRepo.save(Machine.builder()
                .machineCode("M003").name("Hydraulic Press").description("200-Ton Stamping Press")
                .category("Forming").department("Manufacturing").location("Bay C1").manufacturer("Schuler")
                .installationDate(LocalDate.of(2021, 11, 5)).status(MachineStatus.MAINTENANCE)
                .temperature(55.0).maxTempThreshold(90.0).operatingHours(125).plannedHours(160)
                .downtimeHours(18).lastUpdated(LocalDateTime.now()).build());

            Machine m4 = machineRepo.save(Machine.builder()
                .machineCode("M004").name("Laser Cutting Machine").description("Fiber Laser Cutter")
                .category("Cutting").department("Production").location("Bay A3").manufacturer("Trumpf")
                .installationDate(LocalDate.of(2024, 1, 20)).status(MachineStatus.IDLE)
                .temperature(61.0).maxTempThreshold(85.0).operatingHours(136).plannedHours(160)
                .downtimeHours(8).lastUpdated(LocalDateTime.now()).build());

            Machine m5 = machineRepo.save(Machine.builder()
                .machineCode("M005").name("Packaging Unit").description("High-Speed Carton Sealer")
                .category("Packaging").department("Packaging").location("Bay D1").manufacturer("Tetra Pak")
                .installationDate(LocalDate.of(2023, 6, 12)).status(MachineStatus.RUNNING)
                .temperature(44.8).maxTempThreshold(70.0).operatingHours(148).plannedHours(160)
                .downtimeHours(5).lastUpdated(LocalDateTime.now()).build());

            productionRepo.saveAll(List.of(
                ProductionRecord.builder().machineId(m1.getId()).machineCode("M001").machineName("CNC Machine")
                    .targetQuantity(500).actualQuantity(455).defectiveQuantity(8).productionDate(LocalDate.now())
                    .recordedAt(LocalDateTime.now()).build(),
                ProductionRecord.builder().machineId(m4.getId()).machineCode("M004").machineName("Laser Cutting Machine")
                    .targetQuantity(400).actualQuantity(380).defectiveQuantity(5).productionDate(LocalDate.now())
                    .recordedAt(LocalDateTime.now()).build(),
                ProductionRecord.builder().machineId(m5.getId()).machineCode("M005").machineName("Packaging Unit")
                    .targetQuantity(600).actualQuantity(540).defectiveQuantity(10).productionDate(LocalDate.now())
                    .recordedAt(LocalDateTime.now()).build()
            ));

            downtimeRepo.saveAll(List.of(
                DowntimeRecord.builder().machineId(m1.getId()).machineCode("M001").machineName("CNC Machine")
                    .failureDescription("Spindle motor overheat").failureTime(LocalDateTime.now().minusHours(5))
                    .recoveryTime(LocalDateTime.now().minusHours(4).minusMinutes(30)).downtimeMinutes(30)
                    .status("RECOVERED").build(),
                DowntimeRecord.builder().machineId(m3.getId()).machineCode("M003").machineName("Hydraulic Press")
                    .failureDescription("Hydraulic valve pressure drop").failureTime(LocalDateTime.now().minusMinutes(45))
                    .downtimeMinutes(45).status("UNDER_REPAIR").build()
            ));

            maintenanceRepo.saveAll(List.of(
                MaintenanceRecord.builder().machineId(m3.getId()).machineCode("M003").machineName("Hydraulic Press")
                    .type(MaintenanceType.CORRECTIVE).technicianName("Lead Technician")
                    .scheduledDate(LocalDate.now()).status("IN_PROGRESS")
                    .repairDetails("Replacing pressure seal and flushing hydraulic fluid").sparePartUsed("Hydraulic Oil").build(),
                MaintenanceRecord.builder().machineId(m1.getId()).machineCode("M001").machineName("CNC Machine")
                    .type(MaintenanceType.PREVENTIVE).technicianName("Lead Technician")
                    .scheduledDate(LocalDate.now().plusDays(3)).status("SCHEDULED")
                    .repairDetails("Quarterly calibration and bearing inspection").sparePartUsed("Bearings").build()
            ));

            sparePartRepo.saveAll(List.of(
                SparePart.builder().partCode("SP-101").name("Motor Belt").supplier("Industrial Drive Co.")
                    .availableQuantity(15).minimumStock(5).unitPrice(45.0).build(),
                SparePart.builder().partCode("SP-102").name("Precision Bearings").supplier("SKF Supply")
                    .availableQuantity(20).minimumStock(10).unitPrice(32.5).build(),
                SparePart.builder().partCode("SP-103").name("Hydraulic Oil (20L)").supplier("Castrol Industrial")
                    .availableQuantity(8).minimumStock(10).unitPrice(120.0).build()
            ));

            alertRepo.saveAll(List.of(
                Alert.builder().machineCode("M003").alertType("MACHINE_MAINTENANCE").severity("WARNING")
                    .message("Machine M003 is undergoing corrective maintenance due to pressure drop.")
                    .resolved(false).createdAt(LocalDateTime.now().minusMinutes(40)).build(),
                Alert.builder().machineCode("INVENTORY").alertType("LOW_STOCK").severity("CRITICAL")
                    .message("Low Stock Alert: Hydraulic Oil (20L) available quantity (8) is below minimum stock (10).")
                    .resolved(false).createdAt(LocalDateTime.now().minusMinutes(15)).build()
            ));

            auditRepo.save(AuditLog.builder().username("system").module("SYSTEM").action("INITIALIZE")
                .details("Initialized default factory equipment, users, and baseline production records.")
                .timestamp(LocalDateTime.now()).build());
        }
    }
}
