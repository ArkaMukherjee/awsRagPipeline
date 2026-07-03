package com.example.awsragpipeline;

import com.example.awsragpipeline.controller.ChatController;
import com.example.awsragpipeline.controller.DocumentController;
import com.example.awsragpipeline.service.DocumentIngestionService;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.TestPropertySource;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integration tests for the AWS RAG Pipeline application.
 * Tests application startup, bean initialization, and core component availability.
 */
@SpringBootTest
@Disabled("Disabled until AWS RAG Pipeline application is fully implemented")
@TestPropertySource(properties = {
		"OPENAI_API_KEY=test-key",
		"DB_HOST=localhost",
		"DB_NAME=testdb",
		"DB_USER=testuser",
		"DB_PASSWORD=testpass"
})
@DisplayName("AWS RAG Pipeline Application Tests")
class AwsRagPipelineApplicationTests {

	@Autowired
	private ApplicationContext applicationContext;

	@Autowired(required = false)
	private ChatController chatController;

	@Autowired(required = false)
	private DocumentController documentController;

	@Autowired(required = false)
	private DocumentIngestionService ingestionService;

	@Test
	@DisplayName("Application context should load successfully")
	void contextLoads() {
		assertNotNull(applicationContext, "Application context should not be null");
	}

	@Test
	@DisplayName("ChatController bean should be created")
	void chatControllerBeanCreated() {
		assertNotNull(chatController, "ChatController should be autowired");
		assertTrue(applicationContext.containsBean("chatController"),
				"ChatController bean should exist in application context");
	}

	@Test
	@DisplayName("DocumentController bean should be created")
	void documentControllerBeanCreated() {
		assertNotNull(documentController, "DocumentController should be autowired");
		assertTrue(applicationContext.containsBean("documentController"),
				"DocumentController bean should exist in application context");
	}

	@Test
	@DisplayName("DocumentIngestionService bean should be created")
	void ingestionServiceBeanCreated() {
		assertNotNull(ingestionService, "DocumentIngestionService should be autowired");
		assertTrue(applicationContext.containsBean("documentIngestionService"),
				"DocumentIngestionService bean should exist in application context");
	}

	@Test
	@DisplayName("Application should have required controllers")
	void requiredControllersPresent() {
		String[] requiredBeans = {"chatController", "documentController"};
		for (String beanName : requiredBeans) {
			assertTrue(applicationContext.containsBean(beanName),
					"Application should contain " + beanName + " bean");
		}
	}

	@Test
	@DisplayName("Application should have required services")
	void requiredServicesPresent() {
		String[] requiredBeans = {"documentIngestionService"};
		for (String beanName : requiredBeans) {
			assertTrue(applicationContext.containsBean(beanName),
					"Application should contain " + beanName + " bean");
		}
	}
}
