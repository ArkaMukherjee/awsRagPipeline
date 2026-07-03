package com.example.awsragpipeline.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger OpenAPI configuration for the AWS RAG Pipeline application.
 *
 * Provides API documentation accessible at:
 * - Swagger UI: http://localhost:8080/swagger-ui.html
 * - OpenAPI JSON: http://localhost:8080/v3/api-docs
 */
@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("AWS RAG Pipeline API")
                        .version("0.0.1")
                        .description("Retrieval-Augmented Generation (RAG) pipeline with Spring AI, OpenAI, and pgVector")
                        .contact(new Contact()
                                .name("AWS RAG Pipeline")
                                .url("https://github.com/example/AwsRagPipeline")))
                .addServersItem(new Server()
                        .url("http://localhost:8080")
                        .description("Local Development Server"));
    }
}

