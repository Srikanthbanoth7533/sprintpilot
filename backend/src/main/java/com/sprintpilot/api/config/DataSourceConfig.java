package com.sprintpilot.api.config;

import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.env.Environment;

import javax.sql.DataSource;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

@Configuration
public class DataSourceConfig {
    private static final Logger logger = LoggerFactory.getLogger(DataSourceConfig.class);

    @Bean
    @Primary
    @ConfigurationProperties("spring.datasource")
    public DataSourceProperties dataSourceProperties() {
        return new DataSourceProperties();
    }

    @Bean
    @Primary
    public DataSource dataSource(DataSourceProperties properties, Environment env) {
        String url = properties.getUrl();
        if (url == null || url.isBlank()) {
            url = env.getProperty("SPRING_DATASOURCE_URL");
        }
        if (url == null || url.isBlank()) {
            url = env.getProperty("DATABASE_URL");
        }

        if (url != null && (url.startsWith("postgres://") || url.startsWith("postgresql://"))) {
            logger.info("Transforming cloud PostgreSQL URL for JDBC format");
            String cleanUrl = url.startsWith("postgres://")
                    ? url.substring("postgres://".length())
                    : url.substring("postgresql://".length());

            String username = properties.getUsername();
            String password = properties.getPassword();
            String hostDb = cleanUrl;

            int atIndex = cleanUrl.lastIndexOf("@");
            if (atIndex != -1) {
                String userPass = cleanUrl.substring(0, atIndex);
                hostDb = cleanUrl.substring(atIndex + 1);

                int colonIndex = userPass.indexOf(":");
                if (colonIndex != -1) {
                    username = URLDecoder.decode(userPass.substring(0, colonIndex), StandardCharsets.UTF_8);
                    password = URLDecoder.decode(userPass.substring(colonIndex + 1), StandardCharsets.UTF_8);
                } else {
                    username = URLDecoder.decode(userPass, StandardCharsets.UTF_8);
                    password = "";
                }
            }

            String jdbcUrl = "jdbc:postgresql://" + hostDb;
            if (!jdbcUrl.contains("sslmode=") && !hostDb.startsWith("localhost") && !hostDb.startsWith("127.0.0.1")) {
                jdbcUrl += (jdbcUrl.contains("?") ? "&" : "?") + "sslmode=require";
            }

            logger.info("Configured production JDBC URL: {}", sanitizeUrl(jdbcUrl));

            HikariDataSource ds = new HikariDataSource();
            ds.setJdbcUrl(jdbcUrl);
            if (username != null && !username.isBlank()) {
                ds.setUsername(username);
            }
            if (password != null) {
                ds.setPassword(password);
            }
            ds.setDriverClassName("org.postgresql.Driver");
            ds.setMaximumPoolSize(5);
            ds.setMinimumIdle(1);
            ds.setConnectionTimeout(30000);
            ds.setIdleTimeout(600000);
            ds.setMaxLifetime(1800000);
            return ds;
        }

        HikariDataSource ds = properties.initializeDataSourceBuilder().type(HikariDataSource.class).build();
        ds.setMaximumPoolSize(5);
        ds.setMinimumIdle(1);
        ds.setConnectionTimeout(30000);
        return ds;
    }

    private String sanitizeUrl(String url) {
        if (url == null) return null;
        return url.replaceAll(":[^/@:]+@", ":***@");
    }
}
