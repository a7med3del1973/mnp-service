package com.tgss.mnp.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.tgss.mnp.TestcontainersConfiguration;
import com.tgss.mnp.model.MobileOperator;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
class OperatorNumberRangeRepositoryTest {

    @Autowired
    private OperatorNumberRangeRepository repository;

    @ParameterizedTest
    @CsvSource({
            "01000000000, VODAFONE",
            "01099999999, VODAFONE",
            "01100000000, ETISALAT",
            "01199999999, ETISALAT",
            "01200000000, ORANGE",
            "01299999999, ORANGE"
    })
    void findsOriginalOperatorIncludingRangeBoundaries(String phoneNumber, String expectedCode) {
        assertThat(repository.findOriginalOperator(phoneNumber))
                .map(MobileOperator::getCode)
                .contains(expectedCode);
    }

    @ParameterizedTest
    @ValueSource(strings = {"00999999999", "01300000000", "01500000000"})
    void returnsEmptyForNumberOutsideEveryRange(String phoneNumber) {
        assertThat(repository.findOriginalOperator(phoneNumber)).isEmpty();
    }
}
