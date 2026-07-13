package com.biblioteca.config;
import com.biblioteca.security.*;
import com.biblioteca.repositories.*;
import com.biblioteca.models.*;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.time.LocalDateTime;
import java.util.List;

import com.biblioteca.models.Role;
import com.biblioteca.models.Usuario;
import com.biblioteca.repositories.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Configuration
public class DataInitializer {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    @Bean
    CommandLineRunner createDemoUser(
        UsuarioRepository userRepository,
        PasswordEncoder passwordEncoder,
        JdbcTemplate jdbcTemplate
    ) {
        return args -> {
            prepareUsuarioTable(jdbcTemplate);
            prepareBookTable(jdbcTemplate);
            prepareReservationTable(jdbcTemplate);
            prepareRepartidorTable(jdbcTemplate);
            prepareDeliveryTable(jdbcTemplate);
            prepareReturnTable(jdbcTemplate);
            preparePagoTable(jdbcTemplate);
            preparePrestamoAuditTable(jdbcTemplate);

            userRepository.findByNumeroDocumento("12345678")
                .ifPresentOrElse(
                    user -> log.debug("Usuario demo 12345678 ya existe; no se modifican sus datos."),
                    () -> {
                        Usuario user = new Usuario();
                        user.setUsername("12345678");
                        user.setPassword(passwordEncoder.encode("bnp12345"));
                        user.setFirstname("Carlos");
                        user.setLastname("Mendoza");
                        user.setDocumentType("dni");
                        user.setEmail("dhusarez20@gmail.com");
                        user.setFechaRegistro(LocalDateTime.now());
                        user.setRole(Role.USER);
                        userRepository.save(user);
                    }
                );

            userRepository.findByNumeroDocumento("55555555")
                .ifPresentOrElse(
                    user -> log.debug("Usuario demo 55555555 ya existe; no se modifican sus datos."),
                    () -> {
                        Usuario user = new Usuario();
                        user.setUsername("55555555");
                        user.setPassword(passwordEncoder.encode("Empleado123"));
                        user.setFirstname("Maria");
                        user.setLastname("Torres");
                        user.setDocumentType("dni");
                        user.setEmail("sami2000hc@gmail.com");
                        user.setPhone("999888777");
                        user.setFechaRegistro(LocalDateTime.now());
                        user.setRole(Role.EMPLEADO);
                        userRepository.save(user);
                    }
                );

            userRepository.findByNumeroDocumento("99999999")
                .ifPresentOrElse(
                    user -> log.debug("Usuario demo 99999999 ya existe; no se modifican sus datos."),
                    () -> {
                        Usuario user = new Usuario();
                        user.setUsername("99999999");
                        user.setPassword(passwordEncoder.encode("Admin12345"));
                        user.setFirstname("Luis");
                        user.setLastname("Garcia");
                        user.setDocumentType("dni");
                        user.setEmail("edson2000lopez@gmail.com");
                        user.setPhone("900000000");
                        user.setFechaRegistro(LocalDateTime.now());
                        user.setRole(Role.ADMIN);
                        userRepository.save(user);
                    }
                );

            userRepository.findByNumeroDocumento("55555555").ifPresent(user ->
                jdbcTemplate.update(
                    "INSERT INTO empleado (id_usuario, cargo) " +
                    "SELECT ?, ? WHERE NOT EXISTS (SELECT 1 FROM empleado WHERE id_usuario = ?)",
                    user.getIdUsuario(),
                    "Bibliotecario",
                    user.getIdUsuario()
                )
            );

            repairEmpleadoUsuarioReference(jdbcTemplate);
            repairRepartidorUsuarioReference(jdbcTemplate);
            replaceUsuarioForeignKey(jdbcTemplate, "empleado", "fk_empleado_user", "fk_empleado_usuario");
            replaceUsuarioForeignKey(jdbcTemplate, "repartidor", "fk_repartidor_user", "fk_repartidor_usuario");
        };
    }

    private void prepareUsuarioTable(JdbcTemplate jdbcTemplate) {
        dropForeignKeysReferencingTablaUsuario(jdbcTemplate);

        try {
            jdbcTemplate.execute("RENAME TABLE `user` TO `usuario`");
        } catch (Exception ex) {
            log.debug("Tabla `user` no existe o ya fue renombrada: {}", ex.getMessage());
        }

        try {
            jdbcTemplate.execute(
                "INSERT IGNORE INTO `usuario` (`numero_documento`, `apellido`, `nombre`, `tipo_documento`, `correo`, `telefono`, `fecha_registro`, `contrasena`, `rol`) " +
                "SELECT `numero_documento`, `lastname`, `firstname`, `document_type`, `email`, `phone`, `fecha_registro`, `password`, `role` FROM `user`"
            );
        } catch (Exception ex) {
            log.debug("No se pudo migrar datos de `user` a `usuario`: {}", ex.getMessage());
        }

        normalizeUsuarioColumn(jdbcTemplate, "NUMERO_DOCUMENTO", "numero_documento", "varchar(255) NOT NULL");
        normalizeUsuarioColumn(jdbcTemplate, "TIPO_DOCUMENTO", "tipo_documento", "varchar(255)");
        normalizeUsuarioColumn(jdbcTemplate, "CORREO", "correo", "varchar(255)");
        normalizeUsuarioColumn(jdbcTemplate, "FECHA_REGISTRO", "fecha_registro", "datetime(6) DEFAULT CURRENT_TIMESTAMP(6)");
        normalizeUsuarioColumn(jdbcTemplate, "NOMBRE", "nombre", "varchar(255)");
        normalizeUsuarioColumn(jdbcTemplate, "APELLIDO", "apellido", "varchar(255) NOT NULL");
        normalizeUsuarioColumn(jdbcTemplate, "CONTRASENA", "contrasena", "varchar(255)");
        normalizeUsuarioColumn(jdbcTemplate, "TELEFONO", "telefono", "varchar(255)");
        normalizeUsuarioColumn(jdbcTemplate, "ROL", "rol", "enum('ADMIN','USER','EMPLEADO','REPARTIDOR')");
        normalizeUsuarioColumn(jdbcTemplate, "username", "numero_documento", "varchar(255) NOT NULL");
        normalizeUsuarioColumn(jdbcTemplate, "numero_documento", "numero_documento", "varchar(255) NOT NULL");
        normalizeUsuarioColumn(jdbcTemplate, "lastname", "apellido", "varchar(255) NOT NULL");
        normalizeUsuarioColumn(jdbcTemplate, "firstname", "nombre", "varchar(255)");
        normalizeUsuarioColumn(jdbcTemplate, "document_type", "tipo_documento", "varchar(255)");
        normalizeUsuarioColumn(jdbcTemplate, "email", "correo", "varchar(255)");
        normalizeUsuarioColumn(jdbcTemplate, "phone", "telefono", "varchar(255)");
        normalizeUsuarioColumn(jdbcTemplate, "fecha_registro", "fecha_registro", "datetime(6) DEFAULT CURRENT_TIMESTAMP(6)");
        normalizeUsuarioColumn(jdbcTemplate, "password", "contrasena", "varchar(255)");
        normalizeUsuarioColumn(jdbcTemplate, "role", "rol", "enum('ADMIN','USER','EMPLEADO','REPARTIDOR')");
        normalizeUsuarioColumn(jdbcTemplate, "tipo_documento", "tipo_documento", "varchar(255)");
        normalizeUsuarioColumn(jdbcTemplate, "correo", "correo", "varchar(255)");
        normalizeUsuarioColumn(jdbcTemplate, "nombre", "nombre", "varchar(255)");
        normalizeUsuarioColumn(jdbcTemplate, "apellido", "apellido", "varchar(255) NOT NULL");
        normalizeUsuarioColumn(jdbcTemplate, "contrasena", "contrasena", "varchar(255)");
        normalizeUsuarioColumn(jdbcTemplate, "telefono", "telefono", "varchar(255)");
        normalizeUsuarioColumn(jdbcTemplate, "rol", "rol", "enum('ADMIN','USER','EMPLEADO','REPARTIDOR')");
        ensureIdUsuarioColumn(jdbcTemplate);
        ensureNumeroDocumentoColumn(jdbcTemplate);
        repairUsuarioIdentityColumns(jdbcTemplate);
        ensureUsuarioColumns(jdbcTemplate);

        try {
            jdbcTemplate.execute("ALTER TABLE `usuario` MODIFY COLUMN `rol` enum('ADMIN','USER','EMPLEADO','REPARTIDOR')");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE `usuario` DROP CHECK `user_chk_1`");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE `usuario` ADD COLUMN `fecha_registro` datetime(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE `usuario` MODIFY COLUMN `fecha_registro` datetime(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE `usuario` DROP COLUMN `country`");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE `usuario` DROP INDEX `UKsb8bbouer5wak8vyiiy4pf2bx`");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE `usuario` DROP COLUMN `id`");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE `usuario` ADD UNIQUE INDEX `uk_usuario_numero_documento` (`numero_documento`)");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE `usuario` ADD UNIQUE INDEX `uk_usuario_correo` (`correo`)");
        } catch (Exception ignored) {
        }

        repairEmpleadoUsuarioReference(jdbcTemplate);
        repairRepartidorUsuarioReference(jdbcTemplate);
        replaceUsuarioForeignKey(jdbcTemplate, "empleado", "fk_empleado_user", "fk_empleado_usuario");
        replaceUsuarioForeignKey(jdbcTemplate, "repartidor", "fk_repartidor_user", "fk_repartidor_usuario");
        replaceUsuarioForeignKey(jdbcTemplate, "prestamo", "fk_prestamo_user", "fk_prestamo_usuario");
        replaceUsuarioForeignKey(jdbcTemplate, "reserva", "fk_reserva_user", "fk_reserva_usuario");
        replaceUsuarioForeignKey(jdbcTemplate, "notificacion", "fk_notificacion_user", "fk_notificacion_usuario");
        replaceUsuarioForeignKey(jdbcTemplate, "direccion", "fk_direccion_user", "fk_direccion_usuario");
        dropOldUsuarioTable(jdbcTemplate);
    }

    private void normalizeUsuarioColumn(JdbcTemplate jdbcTemplate, String oldColumn, String newColumn, String definition) {
        ensureUsuarioColumn(jdbcTemplate, newColumn, definition);

        try {
            jdbcTemplate.execute("ALTER TABLE `usuario` CHANGE COLUMN `" + oldColumn + "` `" + newColumn + "` " + definition);
        } catch (Exception ignored) {
        }

        if (oldColumn.equalsIgnoreCase(newColumn)) {
            return;
        }

        if (!oldColumn.equals(newColumn)) {
            ensureUsuarioColumn(jdbcTemplate, newColumn, definition);

            try {
                jdbcTemplate.execute("UPDATE `usuario` SET `" + newColumn + "` = `" + oldColumn + "` WHERE (`" + newColumn + "` IS NULL OR `" + newColumn + "` = '') AND `" + oldColumn + "` IS NOT NULL");
            } catch (Exception ignored) {
            }

            try {
                jdbcTemplate.execute("ALTER TABLE `usuario` DROP COLUMN `" + oldColumn + "`");
            } catch (Exception ignored) {
            }
        }
    }

    private void ensureUsuarioColumn(JdbcTemplate jdbcTemplate, String column, String definition) {
        try {
            jdbcTemplate.execute("ALTER TABLE `usuario` ADD COLUMN `" + column + "` " + definition);
        } catch (Exception ignored) {
            try {
                jdbcTemplate.execute("ALTER TABLE `usuario` ADD COLUMN `" + column + "` " + nullableDefinition(definition));
            } catch (Exception ignoredAgain) {
            }
        }
    }

    private String nullableDefinition(String definition) {
        return definition
            .replace(" NOT NULL", "")
            .replace(" not null", "");
    }

    private void ensureUsuarioColumns(JdbcTemplate jdbcTemplate) {
        ensureUsuarioColumn(jdbcTemplate, "numero_documento", "varchar(255) NOT NULL");
        ensureUsuarioColumn(jdbcTemplate, "tipo_documento", "varchar(255)");
        ensureUsuarioColumn(jdbcTemplate, "correo", "varchar(255)");
        ensureUsuarioColumn(jdbcTemplate, "fecha_registro", "datetime(6) DEFAULT CURRENT_TIMESTAMP(6)");
        ensureUsuarioColumn(jdbcTemplate, "nombre", "varchar(255)");
        ensureUsuarioColumn(jdbcTemplate, "apellido", "varchar(255) NOT NULL");
        ensureUsuarioColumn(jdbcTemplate, "contrasena", "varchar(255)");
        ensureUsuarioColumn(jdbcTemplate, "telefono", "varchar(255)");
        ensureUsuarioColumn(jdbcTemplate, "rol", "enum('ADMIN','USER','EMPLEADO','REPARTIDOR')");
    }

    private void ensureIdUsuarioColumn(JdbcTemplate jdbcTemplate) {
        if (!columnExists(jdbcTemplate, "usuario", "id_usuario")) {
            try {
                jdbcTemplate.execute("ALTER TABLE `usuario` DROP PRIMARY KEY");
            } catch (Exception ignored) {
            }

            try {
                jdbcTemplate.execute("ALTER TABLE `usuario` ADD UNIQUE INDEX `uk_usuario_numero_documento` (`numero_documento`)");
            } catch (Exception ignored) {
            }
        }

        try {
            jdbcTemplate.execute("ALTER TABLE `usuario` ADD COLUMN `id_usuario` int NOT NULL AUTO_INCREMENT PRIMARY KEY FIRST");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE `usuario` MODIFY COLUMN `id_usuario` int NOT NULL AUTO_INCREMENT");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE `usuario` ADD PRIMARY KEY (`id_usuario`)");
        } catch (Exception ignored) {
        }
    }

    private boolean columnExists(JdbcTemplate jdbcTemplate, String table, String column) {
        try {
            Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS " +
                "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?",
                Integer.class,
                table,
                column
            );
            return count != null && count > 0;
        } catch (Exception ignored) {
            return false;
        }
    }

    private void repairUsuarioIdentityColumns(JdbcTemplate jdbcTemplate) {
        try {
            jdbcTemplate.execute(
                "DELETE FROM `usuario` " +
                "WHERE `rol` IS NULL " +
                "AND (`nombre` IS NULL OR `nombre` = '') " +
                "AND (`contrasena` IS NULL OR `contrasena` = '') " +
                "AND `numero_documento` REGEXP '^0+[0-9]+$'"
            );
        } catch (Exception ignored) {
        }
    }

    private void ensureNumeroDocumentoColumn(JdbcTemplate jdbcTemplate) {
        try {
            jdbcTemplate.execute("ALTER TABLE `usuario` ADD COLUMN `numero_documento` varchar(255)");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("UPDATE `usuario` SET `numero_documento` = '12345678' WHERE (`numero_documento` IS NULL OR `numero_documento` = '') AND `rol` = 'USER'");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("UPDATE `usuario` SET `numero_documento` = '55555555' WHERE (`numero_documento` IS NULL OR `numero_documento` = '') AND `rol` = 'EMPLEADO'");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("UPDATE `usuario` SET `numero_documento` = '99999999' WHERE (`numero_documento` IS NULL OR `numero_documento` = '') AND `rol` = 'ADMIN'");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("SET @usuario_row_number = 0");
            jdbcTemplate.execute("UPDATE `usuario` SET `numero_documento` = LPAD((@usuario_row_number := @usuario_row_number + 1), 8, '0') WHERE `numero_documento` IS NULL OR `numero_documento` = ''");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE `usuario` MODIFY COLUMN `numero_documento` varchar(255) NOT NULL");
        } catch (Exception ignored) {
        }
    }

    private void repairEmpleadoUsuarioReference(JdbcTemplate jdbcTemplate) {
        try {
            jdbcTemplate.execute(
                "UPDATE `empleado` " +
                "SET `id_usuario` = (SELECT `id_usuario` FROM `usuario` WHERE `numero_documento` = '55555555' LIMIT 1) " +
                "WHERE `id_usuario` NOT IN (SELECT `id_usuario` FROM `usuario`)"
            );
        } catch (Exception ignored) {
        }
    }

    private void repairRepartidorUsuarioReference(JdbcTemplate jdbcTemplate) {
        try {
            jdbcTemplate.execute(
                "UPDATE `repartidor` r " +
                "JOIN `usuario` u ON u.`telefono` = r.`telefono` AND u.`rol` = 'REPARTIDOR' " +
                "SET r.`id_usuario` = u.`id_usuario` " +
                "WHERE r.`id_usuario` IS NULL"
            );
        } catch (Exception ignored) {
        }
    }

    private void replaceUsuarioForeignKey(JdbcTemplate jdbcTemplate, String table, String oldConstraint, String newConstraint) {
        try {
            jdbcTemplate.execute("ALTER TABLE " + table + " DROP FOREIGN KEY " + oldConstraint);
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE " + table + " DROP FOREIGN KEY " + newConstraint);
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute(
                "ALTER TABLE " + table + " ADD CONSTRAINT " + newConstraint +
                " FOREIGN KEY (id_usuario) REFERENCES `usuario`(id_usuario)"
            );
        } catch (Exception ignored) {
        }
    }

    private void dropOldUsuarioTable(JdbcTemplate jdbcTemplate) {
        dropForeignKeysReferencingOldUsuarioTable(jdbcTemplate);

        try {
            jdbcTemplate.execute("DROP TABLE IF EXISTS `user`");
        } catch (Exception ignored) {
        }
    }

    private void dropForeignKeysReferencingOldUsuarioTable(JdbcTemplate jdbcTemplate) {
        try {
            List<ForeignKeyInfo> foreignKeys = jdbcTemplate.query(
                "SELECT TABLE_NAME, CONSTRAINT_NAME " +
                "FROM INFORMATION_SCHEMA.KEY_COLUMN_USAGE " +
                "WHERE TABLE_SCHEMA = DATABASE() " +
                "AND REFERENCED_TABLE_NAME = 'user'",
                (rs, rowNum) -> new ForeignKeyInfo(rs.getString("TABLE_NAME"), rs.getString("CONSTRAINT_NAME"))
            );

            for (ForeignKeyInfo foreignKey : foreignKeys) {
                try {
                    jdbcTemplate.execute("ALTER TABLE `" + foreignKey.tableName() + "` DROP FOREIGN KEY `" + foreignKey.constraintName() + "`");
                } catch (Exception ignored) {
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void dropForeignKeysReferencingTablaUsuario(JdbcTemplate jdbcTemplate) {
        try {
            List<ForeignKeyInfo> foreignKeys = jdbcTemplate.query(
                "SELECT TABLE_NAME, CONSTRAINT_NAME " +
                "FROM INFORMATION_SCHEMA.KEY_COLUMN_USAGE " +
                "WHERE TABLE_SCHEMA = DATABASE() " +
                "AND REFERENCED_TABLE_NAME = 'usuario'",
                (rs, rowNum) -> new ForeignKeyInfo(rs.getString("TABLE_NAME"), rs.getString("CONSTRAINT_NAME"))
            );

            for (ForeignKeyInfo foreignKey : foreignKeys) {
                try {
                    jdbcTemplate.execute("ALTER TABLE `" + foreignKey.tableName() + "` DROP FOREIGN KEY `" + foreignKey.constraintName() + "`");
                } catch (Exception ignored) {
                }
            }
        } catch (Exception ignored) {
        }
    }

    private record ForeignKeyInfo(String tableName, String constraintName) {
    }

    private void prepareBookTable(JdbcTemplate jdbcTemplate) {
        try {
            jdbcTemplate.execute("ALTER TABLE libro ADD COLUMN categoria VARCHAR(100)");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE libro ADD COLUMN imagen_url VARCHAR(1000)");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE libro ADD COLUMN precio DECIMAL(10,2) DEFAULT 0");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE libro DROP COLUMN disponible");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE ejemplar MODIFY COLUMN codigo_barras VARCHAR(50) NOT NULL");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE ejemplar ADD CONSTRAINT uk_ejemplar_codigo_barras UNIQUE (codigo_barras)");
        } catch (Exception ignored) {
        }
    }

    private void prepareReservationTable(JdbcTemplate jdbcTemplate) {
        try {
            jdbcTemplate.execute("ALTER TABLE reserva ADD COLUMN fecha_prestamo DATE");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE reserva ADD COLUMN fecha_limite DATE");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE reserva ADD COLUMN tipo_prestamo VARCHAR(20)");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE reserva ADD COLUMN delivery_direccion VARCHAR(255)");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE reserva ADD COLUMN delivery_referencia VARCHAR(255)");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE reserva ADD COLUMN delivery_distrito VARCHAR(100)");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE reserva ADD COLUMN delivery_ciudad VARCHAR(100)");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE reserva ADD COLUMN delivery_fecha_entrega DATE");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE reserva ADD COLUMN delivery_turno VARCHAR(50)");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE reserva ADD COLUMN delivery_observaciones VARCHAR(255)");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE reserva ADD COLUMN grupo_reserva VARCHAR(36)");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE reserva ADD INDEX idx_reserva_grupo_reserva (grupo_reserva)");
        } catch (Exception ignored) {
        }
    }

    private void prepareReturnTable(JdbcTemplate jdbcTemplate) {
        try {
            jdbcTemplate.execute("ALTER TABLE devolucion ADD COLUMN id_ejemplar INT NULL");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE devolucion ADD INDEX idx_devolucion_prestamo_ejemplar (id_prestamo, id_ejemplar)");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE devolucion ADD COLUMN observacion VARCHAR(255)");
        } catch (Exception ignored) {
        }
    }

    private void prepareRepartidorTable(JdbcTemplate jdbcTemplate) {
        try {
            jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS repartidor (
                    id_repartidor INT NOT NULL AUTO_INCREMENT,
                    id_usuario INT NULL,
                    nombre VARCHAR(100),
                    telefono VARCHAR(15),
                    estado_operativo VARCHAR(30) NOT NULL DEFAULT 'DISPONIBLE',
                    fecha_estado_operativo DATETIME(6) NULL,
                    PRIMARY KEY (id_repartidor)
                )
            """);
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE repartidor ADD COLUMN id_usuario INT NULL");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE repartidor ADD COLUMN estado_operativo VARCHAR(30) NOT NULL DEFAULT 'DISPONIBLE'");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE repartidor ADD COLUMN fecha_estado_operativo DATETIME(6) NULL");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("UPDATE repartidor SET estado_operativo = 'DISPONIBLE' WHERE estado_operativo IS NULL OR estado_operativo = ''");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE repartidor ADD UNIQUE INDEX uk_repartidor_usuario (id_usuario)");
        } catch (Exception ignored) {
        }
    }

    private void prepareDeliveryTable(JdbcTemplate jdbcTemplate) {
        try {
            jdbcTemplate.execute("ALTER TABLE reserva ADD COLUMN codigo_entrega VARCHAR(12) NULL");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE detalle_prestamo ADD COLUMN codigo_entrega VARCHAR(12) NULL");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE detalle_prestamo ADD COLUMN estado_entrega VARCHAR(30) NULL");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE detalle_prestamo ADD COLUMN fecha_entrega DATETIME(6) NULL");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE delivery ADD COLUMN codigo_entrega VARCHAR(12) NULL");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE delivery ADD INDEX idx_delivery_codigo_entrega (codigo_entrega)");
        } catch (Exception ignored) {
        }
    }

    private void preparePagoTable(JdbcTemplate jdbcTemplate) {
            try {
                jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS pago (
                    id_pago INT NOT NULL AUTO_INCREMENT,
                    id_usuario INT NOT NULL,
                    id_multa INT NULL,
                    id_delivery INT NULL,
                    id_reserva INT NULL,
                    monto DECIMAL(10,2) NOT NULL,
                    metodo_pago VARCHAR(50) NOT NULL DEFAULT 'TARJETA',
                    numero_tarjeta VARCHAR(4) NOT NULL,
                    titular VARCHAR(255) NOT NULL,
                    estado VARCHAR(20) NOT NULL DEFAULT 'COMPLETADO',
                    fecha_pago DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    PRIMARY KEY (id_pago),
                    FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario),
                    FOREIGN KEY (id_multa) REFERENCES multa(id_multa),
                    FOREIGN KEY (id_delivery) REFERENCES delivery(id_delivery)
                )
            """);
                jdbcTemplate.execute("ALTER TABLE pago ADD COLUMN id_reserva INT NULL");
            } catch (Exception ex) {
                log.debug("No se pudo crear/actualizar tabla pago: {}", ex.getMessage());
            }
    }

    private void preparePrestamoAuditTable(JdbcTemplate jdbcTemplate) {
        try {
            jdbcTemplate.execute("ALTER TABLE prestamo_audit ADD COLUMN id_usuario INT NULL");
        } catch (Exception ignored) {}
        try {
            jdbcTemplate.execute("ALTER TABLE prestamo_audit ADD COLUMN id_empleado INT NULL");
        } catch (Exception ignored) {}
        try {
            jdbcTemplate.execute("ALTER TABLE prestamo_audit ADD COLUMN operacion VARCHAR(1) NULL");
        } catch (Exception ignored) {}

        try {
            jdbcTemplate.execute("DROP TRIGGER IF EXISTS ti_prestamo");
            jdbcTemplate.execute("DROP TRIGGER IF EXISTS tu_prestamo");
            jdbcTemplate.execute("DROP TRIGGER IF EXISTS td_prestamo");
        } catch (Exception ignored) {}

        try {
            jdbcTemplate.execute("""
                CREATE TRIGGER ti_prestamo AFTER INSERT ON prestamo FOR EACH ROW
                INSERT INTO prestamo_audit (id_prestamo, id_usuario, id_empleado, operacion, accion, estado_anterior, estado_nuevo, detalle, fecha)
                VALUES (NEW.id_prestamo, NEW.id_usuario, NEW.id_empleado, 'I', 'PRESTAMO_CREADO', NULL, NEW.estado, CONCAT('Prestamo creado - tipo: ', COALESCE(NEW.tipo_prestamo, 'N/A')), NOW())
            """);
        } catch (Exception ex) {
            log.debug("No se pudo crear trigger ti_prestamo: {}", ex.getMessage());
        }

        try {
            jdbcTemplate.execute("""
                CREATE TRIGGER tu_prestamo AFTER UPDATE ON prestamo FOR EACH ROW
                INSERT INTO prestamo_audit (id_prestamo, id_usuario, id_empleado, operacion, accion, estado_anterior, estado_nuevo, detalle, fecha)
                VALUES (NEW.id_prestamo, NEW.id_usuario, NEW.id_empleado, 'U',
                    CASE WHEN NEW.estado != OLD.estado THEN 'ESTADO_CAMBIADO' ELSE 'PRESTAMO_ACTUALIZADO' END,
                    OLD.estado, NEW.estado,
                    CONCAT('Estado actualizado de ', COALESCE(OLD.estado, 'N/A'), ' a ', COALESCE(NEW.estado, 'N/A')),
                    NOW())
            """);
        } catch (Exception ex) {
            log.debug("No se pudo crear trigger tu_prestamo: {}", ex.getMessage());
        }

        try {
            jdbcTemplate.execute("""
                CREATE TRIGGER td_prestamo AFTER DELETE ON prestamo FOR EACH ROW
                INSERT INTO prestamo_audit (id_prestamo, id_usuario, id_empleado, operacion, accion, estado_anterior, estado_nuevo, detalle, fecha)
                VALUES (OLD.id_prestamo, OLD.id_usuario, OLD.id_empleado, 'D', 'PRESTAMO_ELIMINADO', OLD.estado, NULL, 'Prestamo eliminado', NOW())
            """);
        } catch (Exception ex) {
            log.debug("No se pudo crear trigger td_prestamo: {}", ex.getMessage());
        }
    }

}



