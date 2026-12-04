package com.example.backendeduca.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class MigracionEsquema {
    private static final Logger log = LoggerFactory.getLogger(MigracionEsquema.class);
    private final JdbcTemplate jdbc;

    public MigracionEsquema(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void ejecutar() {
        String motor = jdbc.execute((ConnectionCallback<String>) c -> c.getMetaData().getDatabaseProductName());
        if (motor == null || !motor.toLowerCase().contains("mysql")) return;
        enumAVarchar("boleta", "estado");
        enumAVarchar("usuario", "rol");
    }

    private void enumAVarchar(String tabla, String columna) {
        try {
            String tipo = jdbc.queryForList(
                    "SELECT data_type FROM information_schema.columns "
                            + "WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ?",
                    String.class, tabla, columna).stream().findFirst().orElse(null);
            if ("enum".equalsIgnoreCase(tipo)) {
                jdbc.execute("ALTER TABLE " + tabla + " MODIFY " + columna + " VARCHAR(20) NOT NULL");
                log.info("Migración: {}.{} convertida de ENUM a VARCHAR(20)", tabla, columna);
            }
        } catch (DataAccessException e) {
            log.warn("No se pudo migrar {}.{}: {}", tabla, columna, e.getMessage());
        }
    }
}
