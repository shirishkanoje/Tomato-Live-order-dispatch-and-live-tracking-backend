package com.tomato.live.repository;


import com.tomato.live.entity.FraudAlert;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FraudRepo extends JpaRepository<FraudAlert, Long> {
    List<FraudAlert> findTop100ByOrderByIdDesc();
}
