
package com.tomato.live.service.impl;

import com.tomato.live.entity.FraudAlert;
import com.tomato.live.enums.FraudType;
import com.tomato.live.repository.FraudRepo;
import com.tomato.live.service.FraudService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FraudServiceImpl implements FraudService {

    private final FraudRepo repo;

    public FraudServiceImpl(FraudRepo repo) {
        this.repo = repo;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(FraudType type, Long userId, String details) {

        FraudAlert alert = new FraudAlert();
        alert.setType(type);
        alert.setUserId(userId);
        alert.setDetails(details);

        repo.save(alert);
    }
}
