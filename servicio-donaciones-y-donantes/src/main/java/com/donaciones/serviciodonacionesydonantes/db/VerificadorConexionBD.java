package com.donaciones.serviciodonacionesydonantes.db;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Al iniciar la aplicación comprueba la conexión a PostgreSQL y que existan los
 * schemas común y donaciones. Si no puede conectarse, aborta el arranque.
 */
@Component
public class VerificadorConexionBD implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(VerificadorConexionBD.class);

    private final DataSource dataSource;

    @Value("${db.schema.comun:comun}")
    private String schemaComun;

    @Value("${db.schema.donaciones:donaciones}")
    private String schemaDonaciones;

    public VerificadorConexionBD(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) {
        try (Connection conn = dataSource.getConnection(); Statement st = conn.createStatement()) {
            log.info("Conectado a la BD '{}' en {}", conn.getCatalog(), conn.getMetaData().getURL());

            List<String> encontrados = new ArrayList<>();
            try (ResultSet rs = st.executeQuery("SELECT schema_name FROM information_schema.schemata")) {
                while (rs.next()) {
                    encontrados.add(rs.getString(1));
                }
            }
            for (String schema : List.of(schemaComun, schemaDonaciones)) {
                if (encontrados.contains(schema)) {
                    log.info("Schema '{}' disponible", schema);
                } else {
                    throw new IllegalStateException("No existe el schema '" + schema + "' en la BD");
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo conectar a PostgreSQL: " + e.getMessage(), e);
        }
    }
}
