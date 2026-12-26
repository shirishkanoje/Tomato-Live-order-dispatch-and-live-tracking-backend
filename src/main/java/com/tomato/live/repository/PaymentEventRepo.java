package com.tomato.live.repository;


import com.tomato.live.entity.PaymentEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentEventRepo extends JpaRepository<PaymentEvent, String> { }
