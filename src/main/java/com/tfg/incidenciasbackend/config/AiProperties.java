package com.tfg.incidenciasbackend.config;

import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Component
@Validated
@ConfigurationProperties(prefix = "app.ai")
public class AiProperties {

    private boolean enabled;

    @Min(1000)
    private int timeoutMs = 4000;

    private String endpoint;
    private String deploymentName;
    private String apiKey;
    private String apiVersion = "2024-10-21";
}