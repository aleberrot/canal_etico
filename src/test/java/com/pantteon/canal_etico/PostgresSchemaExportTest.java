package com.pantteon.canal_etico;

import java.nio.file.*;
import java.sql.DriverManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import static org.junit.jupiter.api.Assertions.*;

/** Operator-only metadata export. Does not connect to PostgreSQL or any real service. */
@EnabledIfSystemProperty(named="canal.schema.export",matches="true")
@SpringBootTest(properties={
 "spring.profiles.active=test","spring.datasource.url=jdbc:h2:mem:export_metadata;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
 "spring.datasource.driver-class-name=org.h2.Driver","spring.datasource.username=sa","spring.datasource.password=",
 "spring.jpa.hibernate.ddl-auto=none","spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect",
 "spring.jpa.properties.jakarta.persistence.schema-generation.database.action=none",
 "spring.jpa.properties.jakarta.persistence.schema-generation.scripts.action=create",
 "spring.jpa.properties.jakarta.persistence.schema-generation.scripts.create-target=target/postgres-schema-generated.sql",
 "spring.sql.init.mode=never","app.clients.mathiesen.enabled=false","app.demo-companies.enabled=false",
 "app.notifications.enabled=false","app.notifications.transport=smtp","app.storage.type=local","ADMIN_PASSWORD=export-only"
})
class PostgresSchemaExportTest {
 @Test void exportMetadataAndCheckFreshSchemaWithH2PostgresMode() throws Exception {
  Path path=Path.of("target/postgres-schema-generated.sql");assertTrue(Files.isRegularFile(path));
  String sql=Files.readString(path);
  for(String table:new String[]{"empresas","sucursales","denuncias","aportes_denuncia","notificaciones_denuncia"})
   assertTrue(sql.contains("create table "+table),table);
  assertFalse(sql.toLowerCase().contains("drop table"));
  try(var connection=DriverManager.getConnection("jdbc:h2:mem:export_check;MODE=PostgreSQL","sa","")){
   ScriptUtils.executeSqlScript(connection,new FileSystemResource(path));
   try(var statement=connection.createStatement();var result=statement.executeQuery("select count(*) from denuncias")){
    assertTrue(result.next());assertEquals(0,result.getInt(1));
   }
  }
 }
}
