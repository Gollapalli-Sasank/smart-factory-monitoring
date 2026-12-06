package com.smartfactory.repository;

import com.smartfactory.model.DowntimeRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DowntimeRecordRepository extends JpaRepository<DowntimeRecord, Long> {
    List<DowntimeRecord> findAllByOrderByFailureTimeDesc();
}
