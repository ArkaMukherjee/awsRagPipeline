package com.example.awsragpipeline.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for SwaggerConfig.
 * Tests OpenAPI documentation bean configuration.
 */
@DisplayName("SwaggerConfig Tests")
class SwaggerConfigTest {

    private SwaggerConfig swaggerConfig;

    @BeforeEach
    void setUp() {
        swaggerConfig = new SwaggerConfig();
    }

    @Test
    @DisplayName("Should create OpenAPI bean successfully")
    void testOpenAPIBeanCreation() {
        OpenAPI openAPI = swaggerConfig.customOpenAPI();

        assertNotNull(openAPI, "OpenAPI bean should not be null");
    }

    @Test
    @DisplayName("OpenAPI should have correct title")
    void testOpenAPITitle() {
        OpenAPI openAPI = swaggerConfig.customOpenAPI();
        Info info = openAPI.getInfo();

        assertNotNull(info, "Info should not be null");
        assertEquals("AWS RAG Pipeline API", info.getTitle(),
                "API title should be AWS RAG Pipeline API");
    }

    @Test
    @DisplayName("OpenAPI should have correct version")
    void testOpenAPIVersion() {
        OpenAPI openAPI = swaggerConfig.customOpenAPI();
        Info info = openAPI.getInfo();

        assertNotNull(info, "Info should not be null");
        assertEquals("0.0.1", info.getVersion(),
                "API version should be 0.0.1");
    }

    @Test
    @DisplayName("OpenAPI should have description")
    void testOpenAPIDescription() {
        OpenAPI openAPI = swaggerConfig.customOpenAPI();
        Info info = openAPI.getInfo();

        assertNotNull(info, "Info should not be null");
        assertNotNull(info.getDescription(), "Description should not be null");
        assertTrue(info.getDescription().contains("RAG"),
                "Description should mention RAG");
        assertTrue(info.getDescription().contains("pgVector"),
                "Description should mention pgVector");
    }

    @Test
    @DisplayName("OpenAPI should have contact information")
    void testOpenAPIContact() {
        OpenAPI openAPI = swaggerConfig.customOpenAPI();
        Info info = openAPI.getInfo();

        assertNotNull(info.getContact(), "Contact should not be null");
        assertEquals("AWS RAG Pipeline", info.getContact().getName(),
                "Contact name should be AWS RAG Pipeline");
        assertNotNull(info.getContact().getUrl(), "Contact URL should not be null");
    }

    @Test
    @DisplayName("OpenAPI should have server configuration")
    void testOpenAPIServerConfiguration() {
        OpenAPI openAPI = swaggerConfig.customOpenAPI();

        assertNotNull(openAPI.getServers(), "Servers list should not be null");
        assertTrue(openAPI.getServers().size() > 0, "Should have at least one server configured");

        Server server = openAPI.getServers().get(0);
        assertEquals("http://localhost:8080", server.getUrl(),
                "Server URL should be http://localhost:8080");
        assertEquals("Local Development Server", server.getDescription(),
                "Server description should match");
    }

    @Test
    @DisplayName("OpenAPI should be reproducible")
    void testOpenAPIReproducibility() {
        OpenAPI openAPI1 = swaggerConfig.customOpenAPI();
        OpenAPI openAPI2 = swaggerConfig.customOpenAPI();

        // Check that both have same title
        assertEquals(openAPI1.getInfo().getTitle(), openAPI2.getInfo().getTitle(),
                "Multiple OpenAPI instances should have same title");

        // Check that both have same version
        assertEquals(openAPI1.getInfo().getVersion(), openAPI2.getInfo().getVersion(),
                "Multiple OpenAPI instances should have same version");
    }
}

