package com.finvest.backend.repository;

import com.finvest.backend.domain.ClientProfile;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClientProfileRepository extends JpaRepository<ClientProfile, Integer> {
}
