package com.gridguard.repository;

import com.gridguard.model.Alert;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface AlertRepository extends JpaRepository<Alert, Long> {
    List<Alert> findAllByOrderByCreatedAtDesc(Pageable pageable);
    List<Alert> findBySeverityOrderByCreatedAtDesc(String severity, Pageable pageable);
    List<Alert> findByNodeIdOrderByCreatedAtDesc(int nodeId, Pageable pageable);

    @Query("select a.attackType, count(a) from Alert a group by a.attackType")
    List<Object[]> countByType();
}
