package com.tgss.mnp.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.tgss.mnp.TestcontainersConfiguration;
import com.tgss.mnp.model.MobileOperator;
import com.tgss.mnp.model.PortingRequest;
import com.tgss.mnp.model.enums.PortingRequestStatus;
import java.time.Instant;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
class PortingRequestRepositoryTest {

    private static final String NUMBER = "01000000001";
    private static final Instant BASE = Instant.parse("2026-01-10T10:00:00Z");

    @Autowired
    private PortingRequestRepository repository;
    @Autowired
    private MobileOperatorRepository operatorRepository;
    @Autowired
    private TestEntityManager entityManager;

    private MobileOperator vodafone;
    private MobileOperator etisalat;
    private MobileOperator orange;

    @BeforeEach
    void loadOperators() {
        vodafone = operator("vodafone");
        etisalat = operator("etisalat");
        orange = operator("orange");
    }

    @Test
    void existsMatchesBothPhoneNumberAndStatus() {
        save(pending(NUMBER, etisalat, vodafone, BASE));

        assertThat(repository.existsByPhoneNumberAndStatus(NUMBER, PortingRequestStatus.PENDING)).isTrue();
        assertThat(repository.existsByPhoneNumberAndStatus(NUMBER, PortingRequestStatus.ACCEPTED)).isFalse();
        assertThat(repository.existsByPhoneNumberAndStatus("01000000002", PortingRequestStatus.PENDING)).isFalse();
    }

    @Test
    void findsLatestAcceptedByResolutionTimeWithOperatorsLoaded() {
        // Requested first but resolved last, so it decides the current holder.
        PortingRequest latest = pending(NUMBER, orange, vodafone, BASE);
        latest.accept(at(100));
        PortingRequest earlier = pending(NUMBER, etisalat, vodafone, at(10));
        earlier.accept(at(20));
        PortingRequest rejected = pending(NUMBER, etisalat, orange, at(110));
        rejected.reject(at(120));
        PortingRequest otherNumber = pending("01000000002", etisalat, vodafone, at(130));
        otherNumber.accept(at(140));
        save(latest, earlier, rejected, otherNumber, pending(NUMBER, etisalat, orange, at(150)));
        entityManager.clear();

        PortingRequest found = repository.findLatestAccepted(NUMBER).orElseThrow();

        assertThat(found.getId()).isEqualTo(latest.getId());
        assertThat(Hibernate.isInitialized(found.getRecipientOperator())).isTrue();
        assertThat(Hibernate.isInitialized(found.getDonorOperator())).isTrue();
        assertThat(found.getRecipientOperator().getCode()).isEqualTo("ORANGE");
    }

    @Test
    void findsNoAcceptedRequestForNumberThatNeverMoved() {
        save(pending(NUMBER, etisalat, vodafone, BASE));

        assertThat(repository.findLatestAccepted(NUMBER)).isEmpty();
    }

    @Test
    void showsOwnRequestsAndAllAcceptedOnesNewestFirst() {
        PortingRequest asRecipient = pending("01100000001", vodafone, etisalat, at(1));
        PortingRequest asDonor = pending(NUMBER, orange, vodafone, at(2));
        asDonor.reject(at(20));
        PortingRequest othersAccepted = pending("01200000001", etisalat, orange, at(3));
        othersAccepted.accept(at(30));
        PortingRequest othersPending = pending("01200000002", etisalat, orange, at(4));
        PortingRequest othersRejected = pending("01200000003", etisalat, orange, at(5));
        othersRejected.reject(at(50));
        PortingRequest othersCanceled = pending("01200000004", etisalat, orange, at(6));
        othersCanceled.cancel(at(60));
        save(asRecipient, asDonor, othersAccepted, othersPending, othersRejected, othersCanceled);
        entityManager.clear();

        Page<PortingRequest> first = repository.findVisibleTo(vodafone.getId(), PageRequest.of(0, 2));
        Page<PortingRequest> second = repository.findVisibleTo(vodafone.getId(), PageRequest.of(1, 2));

        assertThat(first.getTotalElements()).isEqualTo(3);
        assertThat(first.getContent()).extracting(PortingRequest::getId)
                .containsExactly(othersAccepted.getId(), asDonor.getId());
        assertThat(second.getContent()).extracting(PortingRequest::getId)
                .containsExactly(asRecipient.getId());
        assertThat(first.getContent()).allSatisfy(request -> {
            assertThat(Hibernate.isInitialized(request.getRecipientOperator())).isTrue();
            assertThat(Hibernate.isInitialized(request.getDonorOperator())).isTrue();
        });
    }

    @Test
    void cancelsOnlyPendingRequestsOlderThanCutoff() {
        Instant cutoff = at(100);
        Instant now = at(200);
        PortingRequest stale = pending("01000000011", etisalat, vodafone, cutoff.minusSeconds(1));
        PortingRequest atCutoff = pending("01000000012", etisalat, vodafone, cutoff);
        PortingRequest fresh = pending("01000000013", etisalat, vodafone, cutoff.plusSeconds(1));
        PortingRequest accepted = pending("01000000014", etisalat, vodafone, at(1));
        accepted.accept(at(2));
        PortingRequest rejected = pending("01000000015", etisalat, vodafone, at(1));
        rejected.reject(at(2));
        save(stale, atCutoff, fresh, accepted, rejected);

        int canceled = repository.cancelPendingRequestedBefore(cutoff, now);

        assertThat(canceled).isEqualTo(1);
        PortingRequest reloaded = reload(stale);
        assertThat(reloaded.getStatus()).isEqualTo(PortingRequestStatus.CANCELED);
        assertThat(reloaded.getResolvedAt()).isEqualTo(now);
        assertThat(reloaded.getVersion()).isEqualTo(stale.getVersion() + 1);
        assertUnchanged(atCutoff);
        assertUnchanged(fresh);
        assertUnchanged(accepted);
        assertUnchanged(rejected);
    }

    @Test
    void storesInstantsAsUtc() {
        Instant requestedAt = Instant.parse("2026-06-15T23:30:00.123456Z");
        PortingRequest request = pending(NUMBER, etisalat, vodafone, requestedAt);
        save(request);
        entityManager.clear();

        Object stored = entityManager.getEntityManager()
                .createNativeQuery("select to_char(requested_at, 'YYYY-MM-DD HH24:MI:SS.FF6') "
                        + "from porting_request where id = :id")
                .setParameter("id", request.getId())
                .getSingleResult();

        assertThat(stored).isEqualTo("2026-06-15 23:30:00.123456");
        assertThat(reload(request).getRequestedAt()).isEqualTo(requestedAt);
    }

    private MobileOperator operator(String organizationKey) {
        return operatorRepository.findByOrganizationKey(organizationKey).orElseThrow();
    }

    private static Instant at(long secondsAfterBase) {
        return BASE.plusSeconds(secondsAfterBase);
    }

    private static PortingRequest pending(String phoneNumber, MobileOperator recipient, MobileOperator donor,
            Instant requestedAt) {
        return PortingRequest.submit(phoneNumber, recipient, donor, requestedAt);
    }

    private void save(PortingRequest... requests) {
        for (PortingRequest request : requests) {
            entityManager.persist(request);
        }
        entityManager.flush();
    }

    private PortingRequest reload(PortingRequest request) {
        return entityManager.find(PortingRequest.class, request.getId());
    }

    private void assertUnchanged(PortingRequest original) {
        PortingRequest reloaded = reload(original);
        assertThat(reloaded.getStatus()).isEqualTo(original.getStatus());
        assertThat(reloaded.getResolvedAt()).isEqualTo(original.getResolvedAt());
        assertThat(reloaded.getVersion()).isEqualTo(original.getVersion());
    }
}
