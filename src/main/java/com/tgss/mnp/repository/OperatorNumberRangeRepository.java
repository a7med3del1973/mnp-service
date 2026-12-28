package com.tgss.mnp.repository;

import com.tgss.mnp.model.MobileOperator;
import com.tgss.mnp.model.OperatorNumberRange;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OperatorNumberRangeRepository extends JpaRepository<OperatorNumberRange, Long> {

    /** The operator whose range contains the number, whoever holds the number today. */
    @Query("""
            select r.operator from OperatorNumberRange r
            where :phoneNumber between r.rangeStart and r.rangeEnd
            """)
    Optional<MobileOperator> findOriginalOperator(@Param("phoneNumber") String phoneNumber);
}
