package com.smartfactory.service;

import com.smartfactory.model.Machine;
import com.smartfactory.model.MachineStatus;
import com.smartfactory.repository.MachineRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

@Service
@RequiredArgsConstructor
public class MachineSimulatorService {

    private final MachineRepository machineRepo;
    private final FactoryService factoryService;
    private final Random random = new Random();

    @Value("${factory.simulator.enabled:true}")
    private boolean simulatorEnabled;

    @Scheduled(fixedRate = 15000)
    public void simulateSensorTelemetry() {
        if (!simulatorEnabled) return;
        List<Machine> machines = machineRepo.findAll();
        if (machines.isEmpty()) return;

        Machine m = machines.get(random.nextInt(machines.size()));
        if (m.getStatus() == MachineStatus.RUNNING) {
            double delta = (random.nextDouble() * 8.0) - 3.0;
            double newTemp = Math.max(35.0, Math.round((m.getTemperature() + delta) * 10.0) / 10.0);
            m.setTemperature(newTemp);
            m.setOperatingHours(Math.round((m.getOperatingHours() + 0.1) * 10.0) / 10.0);
            m.setLastUpdated(LocalDateTime.now());

            if (newTemp > m.getMaxTempThreshold()) {
                m.setStatus(MachineStatus.FAULT);
                factoryService.createAlert(
                    m.getMachineCode(),
                    "HIGH_TEMPERATURE",
                    "CRITICAL",
                    "ALERT: Machine " + m.getMachineCode() + " (" + m.getName() + ") temperature (" + newTemp
                        + "C) exceeded safety threshold (" + m.getMaxTempThreshold() + "C)."
                );
            }
            machineRepo.save(m);
        }
    }
}
