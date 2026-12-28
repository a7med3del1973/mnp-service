package com.tgss.mnp.repository;

import com.tgss.mnp.model.MobileOperator;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MobileOperatorRepository extends JpaRepository<MobileOperator, Long> {

    Optional<MobileOperator> findByOrganizationKey(String organizationKey);
}
