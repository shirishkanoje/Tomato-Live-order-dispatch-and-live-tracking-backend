package com.tomato.live.repository;

import com.tomato.live.entity.AuditLog;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepo extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findTop100ByOrderByIdDesc();
}