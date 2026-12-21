package com.smashpoint.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI smashPointOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("SmashPoint Commerce API")
                        .version("1.0.0")
                        .description("""
                                Badminton e-commerce API. All monetary values are integer paise (INR).
                                Authenticate with a Bearer JWT from /api/auth/login or /api/auth/otp/verify.
                                Admin endpoints require staff roles and are audited.
                                """)
                        .contact(new Contact().name("SmashPoint Engineering").email("engineering@smashpoint.in"))
                        .license(new License().name("Proprietary")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Paste the JWT returned by the auth endpoints.")));
    }
}
