package com.smartfactory.repository;

import com.smartfactory.model.Machine;
import com.smartfactory.model.MachineStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface MachineRepository extends JpaRepository<Machine, Long> {
    Optional<Machine> findByMachineCode(String machineCode);
    long countByStatus(MachineStatus status);
}
