package com.finvest.backend.repository;

import com.finvest.backend.domain.ClientManagerAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClientManagerAssignmentRepository extends JpaRepository<ClientManagerAssignment, Integer> {
    List<ClientManagerAssignment> findByManagerId(Integer managerId);

    long countByManagerId(Integer managerId);
}
