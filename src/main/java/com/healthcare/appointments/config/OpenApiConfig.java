package com.healthcare.appointments.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        final String name = "bearer-jwt";
        return new OpenAPI()
                .info(new Info()
                        .title("Healthcare Appointments API")
                        .version("0.1.0")
                        .description("Appointments, slots, authentication, and event-driven notifications."))
                .addSecurityItem(new SecurityRequirement().addList(name))
                .components(new Components().addSecuritySchemes(name,
                        new SecurityScheme()
                                .name(name)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}
