package com.agro.projectmonitoring.config;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.util.List;

@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME_NAME =
            "bearerAuth";

    @Bean
    public OpenAPI agroProjectMonitoringOpenApi() {
        SecurityScheme bearerSecurityScheme =
                new SecurityScheme()
                        .name(SECURITY_SCHEME_NAME)
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description(
                                "Enter the JWT access token"
                        );

        SecurityRequirement securityRequirement =
                new SecurityRequirement()
                        .addList(SECURITY_SCHEME_NAME);

        Contact contact = new Contact()
                .name("Agro Project Monitoring Team");

        Info info = new Info()
                .title("Agro Project Monitoring API")
                .description("""
                        REST API documentation for the Agro
                        Project Monitoring System.

                        Authentication uses mobile number,
                        OTP and JWT access tokens.
                        """)
                .version("1.0.0")
                .contact(contact)
                .license(
                        new License()
                                .name("Internal Government System")
                );

        Server localServer = new Server()
                .url("http://localhost:8080")
                .description("Local development server");

        return new OpenAPI()
                .info(info)
                .servers(List.of(localServer))
                .components(
                        new Components()
                                .addSecuritySchemes(
                                        SECURITY_SCHEME_NAME,
                                        bearerSecurityScheme
                                )
                )
                .addSecurityItem(securityRequirement);
    }
}