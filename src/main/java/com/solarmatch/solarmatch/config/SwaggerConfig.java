package com.solarmatch.solarmatch.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class SwaggerConfig {

    @Value("${server.url:https://api.solarmatch.co.kr}")
    private String serverUrl;

    @Bean
    public OpenAPI solarmatchOpenAPI() {
        Server server = new Server();
        server.setUrl(serverUrl);
        server.setDescription("SolarMatch API Server");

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

        return new OpenAPI()
                .info(info)
                .servers(List.of(server));
    }
}

