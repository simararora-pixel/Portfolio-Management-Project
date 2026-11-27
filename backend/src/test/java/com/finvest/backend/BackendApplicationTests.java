package com.finvest.backend;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Boots the full application (Flyway + Hibernate schema validation) against a TEST database.
 * Skipped unless FINVEST_IT_DB_URL is set, so "mvn test" never touches the real portfomax DB.
 *   createdb portfomax_test
 *   FINVEST_IT_DB_URL=jdbc:postgresql://localhost:5432/portfomax_test DB_PASSWORD=... ./mvnw test
 */
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "FINVEST_IT_DB_URL", matches = ".+")
class BackendApplicationTests {

	@DynamicPropertySource
	static void db(DynamicPropertyRegistry r) {
		r.add("spring.datasource.url", () -> System.getenv("FINVEST_IT_DB_URL"));
	}

	@Test
	void contextLoadsAndEntitiesMatchSchema() {
		// If any entity does not match its table, ddl-auto=validate fails the context and this test.
	}
}
