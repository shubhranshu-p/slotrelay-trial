package com.slotrelay.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * Settings for the Swagger page at /swagger-ui.html.
 * The security scheme adds the "Authorize" button, where you paste the token from login.
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(title = "SlotRelay API", version = "1.0", description = "Court booking and waitlist"),
        security = @SecurityRequirement(name = "token"))
@SecurityScheme(name = "token", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {
}
