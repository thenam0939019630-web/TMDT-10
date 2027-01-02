package com.group4.ecommerceplatform;

import com.group4.ecommerceplatform.config.MomoConfig;
import com.group4.ecommerceplatform.services.client.ChatAIService;
import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class ApplicationTests {
    @Autowired private EntityManagerFactory entityManagerFactory;
    @Autowired private DataSource dataSource;
    @Autowired private ChatAIService chatAIService;
    @Autowired private MomoConfig momoConfig;

    @Autowired private org.springframework.web.context.WebApplicationContext webContext;
    @Autowired private com.group4.ecommerceplatform.repositories.UserRepository users;
    @Autowired private com.group4.ecommerceplatform.repositories.OrderRepository orders;
    @Autowired private org.springframework.core.env.Environment environment;

    @Test
    void customerTemplatesRenderWithSeededData() throws Exception {
        var mvc = org.springframework.test.web.servlet.setup.MockMvcBuilders
                .webAppContextSetup(webContext)
                .apply(org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity())
                .build();
        var customer = users.findByEmail("khach1@pcgear.vn").orElseThrow();
        var userDetails = new com.group4.ecommerceplatform.security.CustomUserDetails(customer);
        var session = new org.springframework.mock.web.MockHttpSession();
        session.setAttribute("user", customer);
        session.setAttribute("userId", customer.getId());
        session.setAttribute("userName", customer.getFullName());
        session.setAttribute("userRole", customer.getRole());
        for (String path : new String[]{"/cart", "/orders"}) {
            mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(path)
                            .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user(userDetails))
                            .session(session))
                    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk());
        }
        var order = orders.findByUserOrderByCreatedAtDesc(customer).getFirst();
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/orders/" + order.getId())
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user(userDetails))
                        .session(session))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk());
    }

    @Test
    void chatFallsBackWhenOptionalApiKeyIsMissing() {
        if (!org.springframework.util.StringUtils.hasText(environment.getProperty("spring.ai.google.genai.api-key"))) {
            assertTrue(chatAIService.processMessage("Tư vấn CPU").contains("chưa được kích hoạt"));
        }
    }

    @Test
    void contextLoads() {
        assertNotNull(entityManagerFactory);
    }

    @Test
    @Tag("sqlserver")
    void entityColumnsMatchSqlServerSchema() throws Exception {
        assertEquals(16, entityManagerFactory.getMetamodel().getEntities().size());
        try (var connection = dataSource.getConnection()) {
            connection.setReadOnly(true);
            assertEquals(System.getenv().getOrDefault("PCGEAR_TEST_CATALOG", "PCGearDB"), connection.getCatalog(), "Integration tests must use PCGearDB");
            for (var entity : entityManagerFactory.getMetamodel().getEntities()) {
                var type = entity.getJavaType();
                String table = type.getAnnotation(Table.class).name();
                Set<String> expected = new HashSet<>();
                Set<String> actual = new HashSet<>();
                for (var field : type.getDeclaredFields()) {
                    Column column = field.getAnnotation(Column.class);
                    JoinColumn join = field.getAnnotation(JoinColumn.class);
                    if (column != null) expected.add(column.name().isBlank() ? field.getName() : column.name());
                    else if (join != null) expected.add(join.name());
                    else if (field.isAnnotationPresent(Id.class)) expected.add(field.getName());
                }
                try (var columns = connection.getMetaData().getColumns(connection.getCatalog(), "dbo", table, null)) {
                    while (columns.next()) {
                        String name = columns.getString("COLUMN_NAME").toLowerCase(Locale.ROOT);
                        actual.add(name);
                        for (var field : type.getDeclaredFields()) {
                            Column column = field.getAnnotation(Column.class);
                            if (column != null && column.name().equals(name) && field.getType() == BigDecimal.class) {
                                assertEquals(18, columns.getInt("COLUMN_SIZE"), table + "." + name);
                                assertEquals(2, columns.getInt("DECIMAL_DIGITS"), table + "." + name);
                            }
                        }
                    }
                }
                assertEquals(expected, actual, "Columns for " + table);
            }
        }
    }

    @Test
    @Tag("sqlserver")
    void seededSchemaAndDashboardQueriesAreReadable() throws Exception {
        try (var connection = dataSource.getConnection(); var statement = connection.createStatement()) {
            connection.setReadOnly(true);
            try (var result = statement.executeQuery(
                    "SELECT CONVERT(VARCHAR(5), created_at, 105), SUM(final_price) FROM orders "
                            + "WHERE payment_status='PAID' GROUP BY CONVERT(VARCHAR(5), created_at, 105)")) {
                assertNotNull(result);
            }
            try (var result = statement.executeQuery("SELECT COUNT(*) FROM messages")) {
                assertTrue(result.next());
            }
            try (var result = statement.executeQuery("SELECT COUNT(*) FROM users WHERE password NOT LIKE '$2[aby]$%'")) {
                assertTrue(result.next());
                assertEquals(0, result.getInt(1), "PCGearDB users must use BCrypt");
            }
        }
    }
}
