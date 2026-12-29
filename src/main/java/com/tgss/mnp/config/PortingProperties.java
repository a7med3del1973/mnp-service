package com.tgss.mnp.config;

import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "mnp.porting")
public record PortingProperties(@NotNull Duration timeout, @NotNull Duration cancelCheckInterval) {
}
