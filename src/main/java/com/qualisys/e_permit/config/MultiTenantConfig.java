package com.qualisys.e_permit.config;

import org.flywaydb.core.Flyway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Statement;

@Configuration
public class MultiTenantConfig {
    private static final Logger log = LoggerFactory.getLogger(MultiTenantConfig.class);
    @Autowired
    private DataSource dataSource;

    @Bean
    public CommandLineRunner tenantSchemaInitializer(DataSource dataSource) {
        return args -> {
            for (String tenant : TenantRegistry.TENANTS) {
                try (Connection conn = dataSource.getConnection();
                     Statement stmt = conn.createStatement()) {
                    stmt.execute("CREATE SCHEMA IF NOT EXISTS " + tenant);
                }
                migrateTenantSchema(tenant);
            }
        };
    }

    public void migrateTenantSchema(String tenant) {
        try {
            Flyway flyway = Flyway.configure()
                    .dataSource(dataSource)
                    .schemas(tenant)
                    .locations("db/migration")
                    .failOnMissingLocations(true)
                    .baselineOnMigrate(true)
                    .load();
            flyway.migrate();
            log.info("Successfully migrated schema: {}", tenant);
        } catch (Exception e) {
            log.error("Failed to migrate schema {}: {}", tenant, e.getMessage(), e);
            throw new RuntimeException(e);
        }
    }

    @Bean
    public TopicExchange permitExchange() {
        return new TopicExchange("permit.exchange");
    }

    @Bean
    public Queue permitQueue() {
        return QueueBuilder.durable("permit.created.queue").build();
    }

    @Bean
    public Binding permitBinding(Queue permitQueue, TopicExchange permitExchange) {
        return BindingBuilder.bind(permitQueue).to(permitExchange).with("permit.created");
    }
}
