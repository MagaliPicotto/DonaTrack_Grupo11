package com.donaciones.serviciodonacionesydonantes.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.zaxxer.hikari.HikariDataSource;

@Configuration
public class DatabaseConfig {

    private static final Logger log = LoggerFactory.getLogger(DatabaseConfig.class);

    // jdbc:postgresql://host:puerto/nombreBase?params -> grupo 1: prefijo, 2: nombre de la base, 3: params
    private static final Pattern URL_POSTGRES = Pattern.compile("^(jdbc:postgresql://[^/]+/)([^?]+)(.*)$");

    @Value("${db.url}")
    private String url;

    @Value("${db.username}")
    private String username;

    @Value("${db.password}")
    private String password;

    @Value("${db.schema.comun:comun}")
    private String schemaComun;

    @Value("${db.schema.donaciones:donaciones}")
    private String schemaDonaciones;

    @Bean
    public DataSource dataSource() {
        crearBaseSiNoExiste();

        HikariDataSource dataSource = DataSourceBuilder.create()
            .type(HikariDataSource.class)
            .driverClassName("org.postgresql.Driver")
            .url(url)
            .username(username)
            .password(password)
            .build();

        // Al abrir cada conexión: crea los schemas si no existen y los deja en el search_path
        // (donaciones primero, común después) para que ambos sean accesibles.
        dataSource.setConnectionInitSql(
            "CREATE SCHEMA IF NOT EXISTS " + schemaComun + "; "
            + "CREATE SCHEMA IF NOT EXISTS " + schemaDonaciones + "; "
            + "SET search_path TO " + schemaDonaciones + ", " + schemaComun);

        return dataSource;
    }

    /**
     * Postgres no permite conectarse a una base que no existe, así que se conecta a la base
     * de mantenimiento "postgres" y crea la base configurada en db.url si todavía no está.
     */
    private void crearBaseSiNoExiste() {
        Matcher m = URL_POSTGRES.matcher(url);
        if (!m.matches()) {
            log.warn("No se pudo interpretar db.url '{}'; no se verifica la existencia de la base", url);
            return;
        }
        String nombreBase = m.group(2);
        String urlMantenimiento = m.group(1) + "postgres" + m.group(3);

        try (Connection conn = DriverManager.getConnection(urlMantenimiento, username, password)) {
            try (PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM pg_database WHERE datname = ?")) {
                ps.setString(1, nombreBase);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return;
                    }
                }
            }
            try (Statement st = conn.createStatement()) {
                st.executeUpdate("CREATE DATABASE \"" + nombreBase.replace("\"", "\"\"") + "\"");
            }
            log.info("Base de datos '{}' creada", nombreBase);
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo verificar/crear la base '" + nombreBase + "': " + e.getMessage(), e);
        }
    }
}
