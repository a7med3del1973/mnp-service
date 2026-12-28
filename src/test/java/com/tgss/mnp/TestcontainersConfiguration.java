package com.tgss.mnp;

import java.time.Duration;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.oracle.OracleContainer;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    /** Static so that every test context shares one database. */
    private static final OracleContainer ORACLE = new OracleContainer("gvenzl/oracle-free:23-slim-faststart")
            // The default 60 seconds is too short for Oracle on a modest machine.
            .withStartupTimeout(Duration.ofMinutes(5));

    @Bean
    @ServiceConnection
    OracleContainer oracleContainer() {
        return ORACLE;
    }
}
