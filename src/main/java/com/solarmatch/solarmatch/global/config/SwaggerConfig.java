package com.solarmatch.solarmatch.global.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class SwaggerConfig {

    @Value("${server.url:https://api.solarmatch.co.kr}")
    private String serverUrl;

    @Value("${server.local-url:http://localhost:8080}")
    private String localServerUrl;

    @Bean
    public OpenAPI solarmatchOpenAPI() {
        Server productionServer = new Server();
        productionServer.setUrl(serverUrl);
        productionServer.setDescription("SolarMatch API Server");

        Server localServer = new Server();
        localServer.setUrl(localServerUrl);
        localServer.setDescription("SolarMatch Local Server");

        Contact contact = new Contact();
        contact.setName("SolarMatch Team");
        contact.setEmail("support@solarmatch.co.kr");

        License license = new License()
                .name("MIT License")
                .url("https://opensource.org/licenses/MIT");

        Info info = new Info()
                .title("SolarMatch API")
                .version("1.0.0")
                .description("SolarMatch 백엔드 API 문서입니다.")
                .contact(contact)
                .license(license);

        SecurityScheme bearerAuthScheme = new SecurityScheme()
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT")
                .in(SecurityScheme.In.HEADER)
                .name("Authorization")
                .description("JWT 액세스 토큰을 'Bearer {token}' 형식으로 입력하세요.");

        SecurityRequirement securityRequirement = new SecurityRequirement().addList("BearerAuth");

        return new OpenAPI()
                .info(info)
                .servers(List.of(productionServer, localServer))
                .components(new io.swagger.v3.oas.models.Components()
                        .addSecuritySchemes("BearerAuth", bearerAuthScheme))
                .addSecurityItem(securityRequirement);
    }
}

