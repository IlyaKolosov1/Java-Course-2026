package ru.kolosov.lab3.database;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import ru.kolosov.lab3.repository.ItemRepository;
import ru.kolosov.lab3.repository.JdbcItemRepository;

@Configuration
public class DatabaseConfiguration {
    private final String url;
    private final String username;
    private final String password;
    private final String schema;

    public DatabaseConfiguration(@Value("${database.url}") String url,
                                 @Value("${database.username}") String username,
                                 @Value("${database.password}") String password,
                                 @Value("${database.schema}") String schema) {
        this.url = url;
        this.username = username;
        this.password = password;
        this.schema = schema;
    }

    @Bean(initMethod = "migrate")
    public DatabaseMigrator databaseMigrator() {
        return new DatabaseMigrator(url, username, password, schema);
    }

    // Сначала Flyway создаёт схему и таблицу, затем открывается пул подключений.
    @Bean(destroyMethod = "close")
    @DependsOn("databaseMigrator")
    public DatabaseConnection databaseConnection() {
        return new DatabaseConnection(url, username, password, schema);
    }

    @Bean
    public ItemRepository itemRepository(DatabaseConnection databaseConnection) {
        return new JdbcItemRepository(databaseConnection);
    }
}
