

package com.tomato.live.repository;

import com.tomato.live.entity.DispatchJob;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JobRepo extends JpaRepository<DispatchJob, Long> {
    List<DispatchJob> findTop50ByFailedFalseAndNextRunAtBeforeOrderByNextRunAtAsc(Instant now);
    List<DispatchJob> findTop50ByFailedTrueOrderByNextRunAtDesc();
}