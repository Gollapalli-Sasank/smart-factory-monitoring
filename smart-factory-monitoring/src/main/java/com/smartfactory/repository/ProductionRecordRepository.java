package com.smartfactory.repository;

import com.smartfactory.model.ProductionRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProductionRecordRepository extends JpaRepository<ProductionRecord, Long> {
    List<ProductionRecord> findAllByOrderByRecordedAtDesc();
    List<ProductionRecord> findByMachineId(Long machineId);
}
