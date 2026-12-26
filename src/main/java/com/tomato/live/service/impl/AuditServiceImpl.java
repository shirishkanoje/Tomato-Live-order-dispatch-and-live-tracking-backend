package com.tomato.live.service.impl;

import com.tomato.live.entity.AuditLog;
import com.tomato.live.repository.AuditLogRepo;
import com.tomato.live.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuditServiceImpl implements AuditService {
    private final AuditLogRepo repo;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(Long userId, String action, String target, String details) {
        AuditLog a = new AuditLog();
        a.setUserId(userId);
        a.setAction(action);
        a.setTarget(target);
        a.setDetails(details);
        repo.save(a);
    }
}