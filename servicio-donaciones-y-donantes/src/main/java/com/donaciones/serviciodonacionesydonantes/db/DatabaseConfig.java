package com.donaciones.serviciodonacionesydonantes.db;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.zaxxer.hikari.HikariDataSource;

@Configuration
public class DatabaseConfig {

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
}
