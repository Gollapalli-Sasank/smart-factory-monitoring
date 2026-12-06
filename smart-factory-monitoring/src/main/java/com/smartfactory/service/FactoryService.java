package com.smartfactory.service;

import com.smartfactory.model.*;
import com.smartfactory.repository.*;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class FactoryService {

    private final MachineRepository machineRepo;
    private final ProductionRecordRepository productionRepo;
    private final DowntimeRecordRepository downtimeRepo;
    private final MaintenanceRecordRepository maintenanceRepo;
    private final AlertRepository alertRepo;
    private final AuditLogRepository auditRepo;
    private final MeterRegistry meterRegistry;

    @PostConstruct
    public void registerPrometheusMetrics() {
        Gauge.builder("factory_machines_total", machineRepo, MachineRepository::count)
            .description("Total registered factory machines").register(meterRegistry);
        Gauge.builder("factory_machines_running", machineRepo, r -> r.countByStatus(MachineStatus.RUNNING))
            .description("Currently running machines").register(meterRegistry);
        Gauge.builder("factory_machines_fault", machineRepo, r -> r.countByStatus(MachineStatus.FAULT))
            .description("Machines currently in FAULT state").register(meterRegistry);
        Gauge.builder("factory_alerts_active", alertRepo, AlertRepository::countByResolvedFalse)
            .description("Active unresolved alerts").register(meterRegistry);
        Gauge.builder("factory_production_actual_total", productionRepo,
                r -> r.findAll().stream().mapToInt(ProductionRecord::getActualQuantity).sum())
            .description("Cumulative actual production units").register(meterRegistry);
    }

    public void logAudit(String username, String module, String action, String details) {
        auditRepo.save(AuditLog.builder()
            .username(username == null ? "system" : username)
            .module(module)
            .action(action)
            .details(details)
            .timestamp(LocalDateTime.now())
            .build());
    }

    public void createAlert(String machineCode, String alertType, String severity, String message) {
        alertRepo.save(Alert.builder()
            .machineCode(machineCode)
            .alertType(alertType)
            .severity(severity)
            .message(message)
            .resolved(false)
            .createdAt(LocalDateTime.now())
            .build());
    }

    public Map<String, Object> getDashboardSummary() {
        List<Machine> machines = machineRepo.findAll();
        List<ProductionRecord> prod = productionRepo.findAll();

        int totalTarget = prod.stream().mapToInt(ProductionRecord::getTargetQuantity).sum();
        int totalActual = prod.stream().mapToInt(ProductionRecord::getActualQuantity).sum();
        long totalDowntimeMin = downtimeRepo.findAll().stream().mapToLong(DowntimeRecord::getDowntimeMinutes).sum();

        Map<String, Object> map = new LinkedHashMap<>();
        map.put("totalMachines", machines.size());
        map.put("runningMachines", machines.stream().filter(m -> m.getStatus() == MachineStatus.RUNNING).count());
        map.put("idleMachines", machines.stream().filter(m -> m.getStatus() == MachineStatus.IDLE).count());
        map.put("stoppedMachines", machines.stream().filter(m -> m.getStatus() == MachineStatus.STOPPED).count());
        map.put("maintenanceMachines", machines.stream().filter(m -> m.getStatus() == MachineStatus.MAINTENANCE).count());
        map.put("faultMachines", machines.stream().filter(m -> m.getStatus() == MachineStatus.FAULT).count());
        map.put("totalProduction", totalActual);
        map.put("productionTarget", totalTarget);
        map.put("completionPercentage", totalTarget > 0 ? Math.round((totalActual * 1000.0) / totalTarget) / 10.0 : 0.0);
        map.put("totalDowntimeMinutes", totalDowntimeMin);
        map.put("activeAlerts", alertRepo.countByResolvedFalse());
        map.put("scheduledMaintenance", maintenanceRepo.findAll().stream().filter(m -> !"COMPLETED".equals(m.getStatus())).count());
        return map;
    }

    public List<Map<String, Object>> getMachineOeeAnalytics() {
        List<Map<String, Object>> analytics = new ArrayList<>();
        for (Machine m : machineRepo.findAll()) {
            double planned = m.getPlannedHours() > 0 ? m.getPlannedHours() : 160.0;
            double availability = Math.min(100.0, (m.getOperatingHours() / planned) * 100.0);
            double downtimePct = Math.min(100.0, (m.getDowntimeHours() / planned) * 100.0);

            List<ProductionRecord> records = productionRepo.findByMachineId(m.getId());
            int target = records.stream().mapToInt(ProductionRecord::getTargetQuantity).sum();
            int actual = records.stream().mapToInt(ProductionRecord::getActualQuantity).sum();
            int defects = records.stream().mapToInt(ProductionRecord::getDefectiveQuantity).sum();

            double performance = target > 0 ? Math.min(100.0, (actual * 100.0) / target) : 85.0;
            double quality = actual > 0 ? Math.max(0.0, ((actual - defects) * 100.0) / actual) : 98.0;
            double oee = calculateOee(availability, performance, quality);

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("machineCode", m.getMachineCode());
            row.put("machineName", m.getName());
            row.put("status", m.getStatus());
            row.put("availability", round1(availability));
            row.put("downtimePercentage", round1(downtimePct));
            row.put("performance", round1(performance));
            row.put("quality", round1(quality));
            row.put("oee", round1(oee));
            analytics.add(row);
        }
        return analytics;
    }

    public static double calculateOee(double availabilityPct, double performancePct, double qualityPct) {
        return (availabilityPct / 100.0) * (performancePct / 100.0) * (qualityPct / 100.0) * 100.0;
    }

    private double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }
}
