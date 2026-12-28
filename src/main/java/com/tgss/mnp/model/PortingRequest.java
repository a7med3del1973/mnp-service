package com.tgss.mnp.model;

import com.tgss.mnp.exception.InvalidPortingRequestStateException;
import com.tgss.mnp.model.enums.PortingRequestStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** A request to move a phone number from the donor operator to the recipient operator. */
@Entity
@Table(name = "porting_request")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PortingRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "phone_number", nullable = false, updatable = false, length = 11)
    private String phoneNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipient_operator_id", nullable = false, updatable = false)
    private MobileOperator recipientOperator;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "donor_operator_id", nullable = false, updatable = false)
    private MobileOperator donorOperator;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PortingRequestStatus status;

    @Column(name = "requested_at", nullable = false, updatable = false)
    private Instant requestedAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Version
    @Column(nullable = false)
    private int version;

    private PortingRequest(String phoneNumber, MobileOperator recipient, MobileOperator donor, Instant now) {
        this.phoneNumber = phoneNumber;
        this.recipientOperator = recipient;
        this.donorOperator = donor;
        this.status = PortingRequestStatus.PENDING;
        this.requestedAt = now;
    }

    public static PortingRequest submit(String phoneNumber, MobileOperator recipient, MobileOperator donor,
            Instant now) {
        return new PortingRequest(phoneNumber, recipient, donor, now);
    }

    public void accept(Instant now) {
        resolve(PortingRequestStatus.ACCEPTED, now);
    }

    public void reject(Instant now) {
        resolve(PortingRequestStatus.REJECTED, now);
    }

    public void cancel(Instant now) {
        resolve(PortingRequestStatus.CANCELED, now);
    }

    private void resolve(PortingRequestStatus target, Instant now) {
        if (status != PortingRequestStatus.PENDING) {
            throw new InvalidPortingRequestStateException(id, status, target);
        }
        status = target;
        resolvedAt = now;
    }
}
