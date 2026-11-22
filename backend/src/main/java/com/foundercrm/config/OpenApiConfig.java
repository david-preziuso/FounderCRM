package com.foundercrm.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI foundercrmOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("FounderCRM API")
                        .version("v1")
                        .description("API for the FounderCRM modular monolith. Authenticate with the HttpOnly fcrm_session cookie. Mutating requests also send X-FounderCRM: 1. Workspace scope is the X-Workspace-Id header."))
                .components(new Components().addSecuritySchemes("sessionCookie", new SecurityScheme()
                        .type(SecurityScheme.Type.APIKEY)
                        .in(SecurityScheme.In.COOKIE)
                        .name("fcrm_session")));
    }
}
