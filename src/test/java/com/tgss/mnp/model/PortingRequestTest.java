package com.tgss.mnp.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.tgss.mnp.exception.InvalidPortingRequestStateException;
import com.tgss.mnp.model.enums.PortingRequestStatus;
import java.time.Instant;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class PortingRequestTest {

    private static final Instant SUBMITTED = Instant.parse("2026-01-10T10:00:00Z");
    private static final Instant RESOLVED = SUBMITTED.plusSeconds(60);

    private final MobileOperator recipient = new MobileOperator();
    private final MobileOperator donor = new MobileOperator();

    @Test
    void submitCreatesPendingRequest() {
        PortingRequest request = newRequest();

        assertThat(request.getPhoneNumber()).isEqualTo("01000000001");
        assertThat(request.getRecipientOperator()).isSameAs(recipient);
        assertThat(request.getDonorOperator()).isSameAs(donor);
        assertThat(request.getStatus()).isEqualTo(PortingRequestStatus.PENDING);
        assertThat(request.getRequestedAt()).isEqualTo(SUBMITTED);
        assertThat(request.getResolvedAt()).isNull();
    }

    @ParameterizedTest
    @MethodSource("transitions")
    void pendingRequestCanBeResolved(BiConsumer<PortingRequest, Instant> transition, PortingRequestStatus target) {
        PortingRequest request = newRequest();

        transition.accept(request, RESOLVED);

        assertThat(request.getStatus()).isEqualTo(target);
        assertThat(request.getResolvedAt()).isEqualTo(RESOLVED);
    }

    @ParameterizedTest
    @MethodSource("transitionsFromResolvedStates")
    void resolvedRequestCannotChange(BiConsumer<PortingRequest, Instant> first,
            BiConsumer<PortingRequest, Instant> second, PortingRequestStatus resolvedStatus) {
        PortingRequest request = newRequest();
        first.accept(request, RESOLVED);

        assertThatThrownBy(() -> second.accept(request, RESOLVED.plusSeconds(60)))
                .isInstanceOf(InvalidPortingRequestStateException.class)
                .hasMessageContaining(resolvedStatus.name());

        assertThat(request.getStatus()).isEqualTo(resolvedStatus);
        assertThat(request.getResolvedAt()).isEqualTo(RESOLVED);
    }

    private PortingRequest newRequest() {
        return PortingRequest.submit("01000000001", recipient, donor, SUBMITTED);
    }

    static Stream<Arguments> transitions() {
        return Stream.of(
                arguments(transition("accept", PortingRequest::accept), PortingRequestStatus.ACCEPTED),
                arguments(transition("reject", PortingRequest::reject), PortingRequestStatus.REJECTED),
                arguments(transition("cancel", PortingRequest::cancel), PortingRequestStatus.CANCELED));
    }

    static Stream<Arguments> transitionsFromResolvedStates() {
        List<Arguments> all = transitions().toList();
        return all.stream().flatMap(first -> all.stream()
                .map(second -> arguments(first.get()[0], second.get()[0], first.get()[1])));
    }

    private static Named<BiConsumer<PortingRequest, Instant>> transition(String name,
            BiConsumer<PortingRequest, Instant> action) {
        return Named.of(name, action);
    }
}
