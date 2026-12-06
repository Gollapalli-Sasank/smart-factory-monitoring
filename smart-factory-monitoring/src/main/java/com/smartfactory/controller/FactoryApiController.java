package com.smartfactory.controller;

import com.smartfactory.model.*;
import com.smartfactory.repository.*;
import com.smartfactory.service.FactoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class FactoryApiController {

    private final FactoryService factoryService;
    private final UserRepository userRepo;
    private final MachineRepository machineRepo;
    private final ProductionRecordRepository productionRepo;
    private final DowntimeRecordRepository downtimeRepo;
    private final MaintenanceRecordRepository maintenanceRepo;
    private final AlertRepository alertRepo;
    private final SparePartRepository sparePartRepo;
    private final AuditLogRepository auditRepo;
    private final PasswordEncoder passwordEncoder;

    @GetMapping("/me")
    public Map<String, Object> currentUser(Authentication auth) {
        return Map.of(
            "username", auth.getName(),
            "roles", auth.getAuthorities().stream().map(Object::toString).toList()
        );
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard() {
        return factoryService.getDashboardSummary();
    }

    @GetMapping("/users")
    public List<User> getUsers() {
        List<User> users = userRepo.findAll();
        users.forEach(u -> u.setPassword("***"));
        return users;
    }

    @PostMapping("/users")
    public User createUser(@RequestBody User user, Authentication auth) {
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setActive(true);
        User saved = userRepo.save(user);
        factoryService.logAudit(auth.getName(), "USERS", "CREATE", "Created user " + saved.getUsername() + " (" + saved.getRole() + ")");
        saved.setPassword("***");
        return saved;
    }

    @PutMapping("/users/{id}/toggle")
    public User toggleUser(@PathVariable Long id, Authentication auth) {
        User u = userRepo.findById(id).orElseThrow();
        u.setActive(!u.isActive());
        User saved = userRepo.save(u);
        factoryService.logAudit(auth.getName(), "USERS", "UPDATE", "Toggled active status for " + u.getUsername() + " to " + u.isActive());
        saved.setPassword("***");
        return saved;
    }

    @GetMapping("/machines")
    public List<Machine> getMachines() {
        return machineRepo.findAll();
    }

    @PostMapping("/machines")
    public Machine addMachine(@RequestBody Machine machine, Authentication auth) {
        if (machine.getStatus() == null) machine.setStatus(MachineStatus.IDLE);
        if (machine.getInstallationDate() == null) machine.setInstallationDate(LocalDate.now());
        if (machine.getPlannedHours() <= 0) machine.setPlannedHours(160);
        if (machine.getMaxTempThreshold() <= 0) machine.setMaxTempThreshold(85);
        machine.setLastUpdated(LocalDateTime.now());
        Machine saved = machineRepo.save(machine);
        factoryService.logAudit(auth.getName(), "MACHINES", "CREATE", "Added machine " + saved.getMachineCode() + " - " + saved.getName());
        return saved;
    }

    @PutMapping("/machines/{id}/status")
    public Machine updateMachineStatus(@PathVariable Long id, @RequestParam MachineStatus status, Authentication auth) {
        Machine m = machineRepo.findById(id).orElseThrow();
        MachineStatus old = m.getStatus();
        m.setStatus(status);
        if (status == MachineStatus.RUNNING && m.getTemperature() > m.getMaxTempThreshold()) {
            m.setTemperature(m.getMaxTempThreshold() - 15.0);
        }
        m.setLastUpdated(LocalDateTime.now());
        Machine saved = machineRepo.save(m);

        factoryService.logAudit(auth.getName(), "MACHINES", "STATUS_CHANGE",
            m.getMachineCode() + " status changed from " + old + " to " + status);

        if (status == MachineStatus.FAULT || status == MachineStatus.STOPPED) {
            factoryService.createAlert(m.getMachineCode(), "MACHINE_" + status,
                status == MachineStatus.FAULT ? "CRITICAL" : "WARNING",
                "Machine " + m.getMachineCode() + " (" + m.getName() + ") changed status to " + status);
        }
        return saved;
    }

    @DeleteMapping("/machines/{id}")
    public void deleteMachine(@PathVariable Long id, Authentication auth) {
        Machine m = machineRepo.findById(id).orElseThrow();
        machineRepo.deleteById(id);
        factoryService.logAudit(auth.getName(), "MACHINES", "DELETE", "Deleted machine " + m.getMachineCode());
    }

    @GetMapping("/production")
    public List<ProductionRecord> getProduction() {
        return productionRepo.findAllByOrderByRecordedAtDesc();
    }

    @PostMapping("/production")
    public ProductionRecord addProduction(@RequestBody ProductionRecord record, Authentication auth) {
        Machine m = machineRepo.findById(record.getMachineId()).orElseThrow();
        record.setMachineCode(m.getMachineCode());
        record.setMachineName(m.getName());
        if (record.getProductionDate() == null) record.setProductionDate(LocalDate.now());
        record.setRecordedAt(LocalDateTime.now());
        ProductionRecord saved = productionRepo.save(record);

        factoryService.logAudit(auth.getName(), "PRODUCTION", "CREATE",
            "Recorded production for " + m.getMachineCode() + ": " + record.getActualQuantity() + "/" + record.getTargetQuantity());

        if (record.getTargetQuantity() > 0 && ((double) record.getActualQuantity() / record.getTargetQuantity()) < 0.75) {
            factoryService.createAlert(m.getMachineCode(), "LOW_PRODUCTION", "WARNING",
                "Low Production Alert: " + m.getMachineCode() + " achieved " + record.getActualQuantity() + "/" + record.getTargetQuantity() + " units (<75%).");
        }
        return saved;
    }

    @GetMapping("/downtime")
    public List<DowntimeRecord> getDowntime() {
        return downtimeRepo.findAllByOrderByFailureTimeDesc();
    }

    @PostMapping("/downtime")
    public DowntimeRecord addDowntime(@RequestBody DowntimeRecord record, Authentication auth) {
        Machine m = machineRepo.findById(record.getMachineId()).orElseThrow();
        record.setMachineCode(m.getMachineCode());
        record.setMachineName(m.getName());
        record.setFailureTime(LocalDateTime.now());
        if (record.getStatus() == null) record.setStatus("UNDER_REPAIR");

        m.setDowntimeHours(m.getDowntimeHours() + (record.getDowntimeMinutes() / 60.0));
        if ("UNDER_REPAIR".equals(record.getStatus())) m.setStatus(MachineStatus.FAULT);
        machineRepo.save(m);

        DowntimeRecord saved = downtimeRepo.save(record);
        factoryService.createAlert(m.getMachineCode(), "EQUIPMENT_FAILURE", "CRITICAL",
            "Failure on " + m.getMachineCode() + ": " + record.getFailureDescription());
        factoryService.logAudit(auth.getName(), "DOWNTIME", "CREATE",
            "Logged failure for " + m.getMachineCode() + " (" + record.getDowntimeMinutes() + " min)");
        return saved;
    }

    @PutMapping("/downtime/{id}/recover")
    public DowntimeRecord recoverDowntime(@PathVariable Long id, Authentication auth) {
        DowntimeRecord d = downtimeRepo.findById(id).orElseThrow();
        d.setStatus("RECOVERED");
        d.setRecoveryTime(LocalDateTime.now());
        machineRepo.findById(d.getMachineId()).ifPresent(m -> {
            m.setStatus(MachineStatus.RUNNING);
            machineRepo.save(m);
        });
        factoryService.logAudit(auth.getName(), "DOWNTIME", "RECOVER", "Marked " + d.getMachineCode() + " recovered");
        return downtimeRepo.save(d);
    }

    @GetMapping("/maintenance")
    public List<MaintenanceRecord> getMaintenance() {
        return maintenanceRepo.findAllByOrderByScheduledDateDesc();
    }

    @PostMapping("/maintenance")
    public MaintenanceRecord scheduleMaintenance(@RequestBody MaintenanceRecord record, Authentication auth) {
        Machine m = machineRepo.findById(record.getMachineId()).orElseThrow();
        record.setMachineCode(m.getMachineCode());
        record.setMachineName(m.getName());
        if (record.getScheduledDate() == null) record.setScheduledDate(LocalDate.now());
        if (record.getStatus() == null) record.setStatus("SCHEDULED");
        if (record.getType() == MaintenanceType.EMERGENCY) {
            m.setStatus(MachineStatus.MAINTENANCE);
            machineRepo.save(m);
        }
        MaintenanceRecord saved = maintenanceRepo.save(record);
        factoryService.logAudit(auth.getName(), "MAINTENANCE", "SCHEDULE",
            "Scheduled " + record.getType() + " maintenance for " + m.getMachineCode());
        return saved;
    }

    @PutMapping("/maintenance/{id}/complete")
    public MaintenanceRecord completeMaintenance(@PathVariable Long id, Authentication auth) {
        MaintenanceRecord r = maintenanceRepo.findById(id).orElseThrow();
        r.setStatus("COMPLETED");
        machineRepo.findById(r.getMachineId()).ifPresent(m -> {
            m.setStatus(MachineStatus.RUNNING);
            machineRepo.save(m);
        });
        factoryService.logAudit(auth.getName(), "MAINTENANCE", "COMPLETE", "Completed maintenance for " + r.getMachineCode());
        return maintenanceRepo.save(r);
    }

    @GetMapping("/alerts")
    public List<Alert> getAlerts() {
        return alertRepo.findAllByOrderByCreatedAtDesc();
    }

    @PutMapping("/alerts/{id}/resolve")
    public Alert resolveAlert(@PathVariable Long id, Authentication auth) {
        Alert a = alertRepo.findById(id).orElseThrow();
        a.setResolved(true);
        factoryService.logAudit(auth.getName(), "ALERTS", "RESOLVE", "Resolved alert #" + id);
        return alertRepo.save(a);
    }

    @GetMapping("/analytics/oee")
    public List<Map<String, Object>> getOeeAnalytics() {
        return factoryService.getMachineOeeAnalytics();
    }

    @GetMapping("/reports/production.csv")
    public ResponseEntity<String> exportProductionCsv() {
        StringBuilder sb = new StringBuilder("Date,Machine Code,Machine Name,Target,Actual,Defective,Completion %\n");
        for (ProductionRecord r : productionRepo.findAllByOrderByRecordedAtDesc()) {
            double pct = r.getTargetQuantity() > 0 ? (r.getActualQuantity() * 100.0) / r.getTargetQuantity() : 0;
            sb.append(String.format("%s,%s,\"%s\",%d,%d,%d,%.1f%%\n",
                r.getProductionDate(), r.getMachineCode(), r.getMachineName(),
                r.getTargetQuantity(), r.getActualQuantity(), r.getDefectiveQuantity(), pct));
        }
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=factory-production-report.csv")
            .contentType(MediaType.parseMediaType("text/csv"))
            .body(sb.toString());
    }

    @GetMapping("/spare-parts")
    public List<SparePart> getSpareParts() {
        return sparePartRepo.findAll();
    }

    @PostMapping("/spare-parts")
    public SparePart addSparePart(@RequestBody SparePart part, Authentication auth) {
        SparePart saved = sparePartRepo.save(part);
        if (saved.getAvailableQuantity() < saved.getMinimumStock()) {
            factoryService.createAlert("INVENTORY", "LOW_STOCK", "WARNING",
                "Low Stock Alert: " + saved.getName() + " (" + saved.getAvailableQuantity() + " < min " + saved.getMinimumStock() + ")");
        }
        factoryService.logAudit(auth.getName(), "INVENTORY", "CREATE", "Added spare part " + saved.getName());
        return saved;
    }

    @PutMapping("/spare-parts/{id}/consume")
    public SparePart consumePart(@PathVariable Long id, @RequestParam int qty, Authentication auth) {
        SparePart part = sparePartRepo.findById(id).orElseThrow();
        part.setAvailableQuantity(Math.max(0, part.getAvailableQuantity() - qty));
        SparePart saved = sparePartRepo.save(part);
        if (saved.getAvailableQuantity() < saved.getMinimumStock()) {
            factoryService.createAlert("INVENTORY", "LOW_STOCK", "CRITICAL",
                "Low Stock Alert: " + saved.getName() + " dropped to " + saved.getAvailableQuantity() + " (min: " + saved.getMinimumStock() + ")");
        }
        factoryService.logAudit(auth.getName(), "INVENTORY", "CONSUME", "Consumed " + qty + "x " + saved.getName());
        return saved;
    }

    @GetMapping("/audit-logs")
    public List<AuditLog> getAuditLogs() {
        return auditRepo.findTop100ByOrderByTimestampDesc();
    }
}
