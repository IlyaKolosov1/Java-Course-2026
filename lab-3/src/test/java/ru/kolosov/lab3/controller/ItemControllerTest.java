package ru.kolosov.lab3.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import ru.kolosov.lab3.database.DatabaseConnection;
import ru.kolosov.lab3.dto.ItemRequest;
import ru.kolosov.lab3.model.ItemEntity;
import ru.kolosov.lab3.repository.ItemRepository;
import tools.jackson.databind.json.JsonMapper;

import java.sql.Connection;
import java.sql.Statement;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Проверяем контроллер, сервис, JDBC и миграцию на настоящем PostgreSQL в отдельном контейнере.
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class ItemControllerTest {
    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private ItemRepository repository;

    @Autowired
    private DatabaseConnection databaseConnection;

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        registry.add("database.url", POSTGRES::getJdbcUrl);
        registry.add("database.username", POSTGRES::getUsername);
        registry.add("database.password", POSTGRES::getPassword);
        registry.add("database.schema", () -> "items_app");
    }

    @BeforeEach
    void clearDatabase() throws Exception {
        try (Connection connection = databaseConnection.getConnection();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("TRUNCATE TABLE items_app.item RESTART IDENTITY");
        }
    }

    @Test
    void saveReturnsIdAndPersistsItem() throws Exception {
        ItemRequest request = new ItemRequest("Тетрадь", 10);

        String response = mockMvc.perform(post("/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/items/1"))
                .andReturn().getResponse().getContentAsString();

        int id = Integer.parseInt(response);
        ItemEntity item = repository.findById(id);
        assertNotNull(item);
        assertEquals("Тетрадь", item.getName());
        assertEquals(10, item.getQuantity());
    }

    @Test
    void findByIdReturnsItem() throws Exception {
        int id = repository.save(new ItemEntity("Тетрадь", 10));

        mockMvc.perform(get("/items/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Тетрадь"))
                .andExpect(jsonPath("$.quantity").value(10));
    }

    @Test
    void findByIdReturns404WhenItemIsMissing() throws Exception {
        mockMvc.perform(get("/items/5"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Товар с id 5 не найден"));
    }

    @Test
    void findByNameReturnsFirstItemWithMatchingName() throws Exception {
        int id = repository.save(new ItemEntity("Тетрадь", 10));
        repository.save(new ItemEntity("Тетрадь", 20));

        mockMvc.perform(get("/items").param("name", "Тетрадь"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Тетрадь"))
                .andExpect(jsonPath("$.quantity").value(10));
    }

    @Test
    void findByNameReturns404WhenItemIsMissing() throws Exception {
        mockMvc.perform(get("/items").param("name", "Тетрадь"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Товар с именем Тетрадь не найден"));
    }

    @Test
    void findAllReturnsItemsOrderedById() throws Exception {
        int firstId = repository.save(new ItemEntity("Тетрадь", 10));
        int secondId = repository.save(new ItemEntity("Ручка", 20));

        mockMvc.perform(get("/items"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(firstId))
                .andExpect(jsonPath("$[1].id").value(secondId));
    }

    @Test
    void findAllReturnsEmptyList() throws Exception {
        mockMvc.perform(get("/items"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void updateChangesExistingItem() throws Exception {
        int id = repository.save(new ItemEntity("Тетрадь", 10));
        ItemRequest request = new ItemRequest("Общая тетрадь", 12);

        mockMvc.perform(put("/items/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isNoContent());

        ItemEntity item = repository.findById(id);
        assertEquals("Общая тетрадь", item.getName());
        assertEquals(12, item.getQuantity());
    }

    @Test
    void updateReturns404WhenItemIsMissing() throws Exception {
        ItemRequest request = new ItemRequest("Тетрадь", 12);

        mockMvc.perform(put("/items/5")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Товар с id 5 не найден"));
        assertNull(repository.findById(5));
    }

    @Test
    void deleteRemovesItemAndCanBeRepeated() throws Exception {
        int id = repository.save(new ItemEntity("Тетрадь", 10));

        mockMvc.perform(delete("/items/{id}", id)).andExpect(status().isNoContent());
        assertNull(repository.findById(id));
        mockMvc.perform(delete("/items/{id}", id)).andExpect(status().isNoContent());
        mockMvc.perform(get("/items/{id}", id)).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "{\"name\":null,\"quantity\":10}",
            "{\"name\":\"\",\"quantity\":10}",
            "{\"name\":\"   \",\"quantity\":10}",
            "{\"name\":\"Тетрадь\"}",
            "{\"name\":\"Тетрадь\",\"quantity\":null}",
            "{\"name\":\"Тетрадь\",\"quantity\":-1}",
            "{\"name\":\"Тетрадь\",\"quantity\":1.5}",
            "{\"name\":\"Тетрадь\",\"quantity\":2147483648}",
            "{\"name\":\"Тетрадь\",\"quantity\":\"abc\"}",
            "null",
            "{"
    })
    void saveRejectsInvalidRequest(String body) throws Exception {
        mockMvc.perform(post("/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
        assertEquals(0, repository.findAll().size());
    }

    @Test
    void saveRejectsNameLongerThanDatabaseColumn() throws Exception {
        ItemRequest request = new ItemRequest("а".repeat(256), 10);

        mockMvc.perform(post("/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
        assertEquals(0, repository.findAll().size());
    }

    @Test
    void saveAcceptsZeroQuantityAndMaximumNameLength() throws Exception {
        ItemRequest request = new ItemRequest("а".repeat(255), 0);

        mockMvc.perform(post("/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        ItemEntity item = repository.findAll().getFirst();
        assertEquals(255, item.getName().length());
        assertEquals(0, item.getQuantity());
    }

    @Test
    void updateRejectsInvalidRequestAndPreservesItem() throws Exception {
        int id = repository.save(new ItemEntity("Тетрадь", 10));
        ItemRequest request = new ItemRequest("", -1);

        mockMvc.perform(put("/items/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        ItemEntity item = repository.findById(id);
        assertEquals("Тетрадь", item.getName());
        assertEquals(10, item.getQuantity());
    }

    @Test
    void findByIdRejectsNonNumericId() throws Exception {
        mockMvc.perform(get("/items/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }
}
