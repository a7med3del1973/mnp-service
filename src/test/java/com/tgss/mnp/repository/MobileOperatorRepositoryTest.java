package com.tgss.mnp.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.tgss.mnp.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
class MobileOperatorRepositoryTest {

    @Autowired
    private MobileOperatorRepository repository;

    @Test
    void findsOperatorByOrganizationKey() {
        assertThat(repository.findByOrganizationKey("vodafone")).hasValueSatisfying(operator -> {
            assertThat(operator.getCode()).isEqualTo("VODAFONE");
            assertThat(operator.getName()).isEqualTo("Vodafone");
            assertThat(operator.getCreatedAt()).isNotNull();
        });
    }

    @Test
    void returnsEmptyForUnknownOrganizationKey() {
        assertThat(repository.findByOrganizationKey("unknown")).isEmpty();
    }
}
