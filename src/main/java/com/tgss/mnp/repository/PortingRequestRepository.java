package com.tgss.mnp.repository;

import com.tgss.mnp.model.PortingRequest;
import com.tgss.mnp.model.enums.PortingRequestStatus;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PortingRequestRepository extends JpaRepository<PortingRequest, Long> {

    @Override
    @EntityGraph(attributePaths = {"recipientOperator", "donorOperator"})
    Optional<PortingRequest> findById(Long id);

    boolean existsByPhoneNumberAndStatus(String phoneNumber, PortingRequestStatus status);

    @Query("""
            select r from PortingRequest r
            join fetch r.recipientOperator
            join fetch r.donorOperator
            where r.phoneNumber = :phoneNumber
              and r.status = com.tgss.mnp.model.enums.PortingRequestStatus.ACCEPTED
            order by r.resolvedAt desc, r.id desc
            limit 1
            """)
    Optional<PortingRequest> findLatestAccepted(@Param("phoneNumber") String phoneNumber);

    @Query(value = """
            select r from PortingRequest r
            join fetch r.recipientOperator
            join fetch r.donorOperator
            where r.recipientOperator.id = :operatorId
               or r.donorOperator.id = :operatorId
               or r.status = com.tgss.mnp.model.enums.PortingRequestStatus.ACCEPTED
            order by r.requestedAt desc, r.id desc
            """,
            countQuery = """
            select count(r) from PortingRequest r
            where r.recipientOperator.id = :operatorId
               or r.donorOperator.id = :operatorId
               or r.status = com.tgss.mnp.model.enums.PortingRequestStatus.ACCEPTED
            """)
    Page<PortingRequest> findVisibleTo(@Param("operatorId") Long operatorId, Pageable pageable);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update PortingRequest r
            set r.status = com.tgss.mnp.model.enums.PortingRequestStatus.CANCELED,
                r.resolvedAt = :now,
                r.version = r.version + 1
            where r.status = com.tgss.mnp.model.enums.PortingRequestStatus.PENDING
              and r.requestedAt < :cutoff
            """)
    int cancelPendingRequestedBefore(@Param("cutoff") Instant cutoff, @Param("now") Instant now);
}
