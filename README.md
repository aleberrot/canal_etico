# WEBETIKO — backend

API Java 17, Spring Boot 3.5.11, JPA, PostgreSQL y Spring Security para empresas, sucursales, denuncias General/Ley Karin, seguimiento, aportes, archivos y administración. El frontend se mantiene en [aleberrot/canalEticov6](https://github.com/aleberrot/canalEticov6).

La creación genera códigos independientes y guarda contraseñas con hash. General y Karin admiten múltiples aportes; las descargas requieren autorización del caso o acceso administrativo. Mathiesen utiliza 17 sucursales; emp-01/emp-02 son ejemplos. Los archivos tienen un máximo de 50 MiB, con almacenamiento local de desarrollo o R2 privado. Los instantes nuevos se conservan en UTC y se presentan en America/Santiago sin inventar horas para fechas históricas.

El backend exige aceptación y versión de términos. El frontend exige además confirmar la veracidad y muestra un aviso si falta esa casilla: esa corrección de interfaz no añade un campo de API ni valida automáticamente los hechos. El rol ADMIN utiliza autenticación Basic; no existen cuentas administrativas independientes por cliente en este modelo.

## Instalación local

Instalar Java 17, PostgreSQL y Maven o usar el wrapper incluido. Crear una base vacía. Definir las variables de `.env.example` en el entorno del proceso; Spring Boot no carga ese archivo automáticamente. Usar una contraseña administrativa propia. Para desarrollo mantener `NOTIFICATIONS_ENABLED=false` y `STORAGE_TYPE=local`; no configurar SMTP real en pruebas.

```sh
./mvnw spring-boot:run
./mvnw test
./mvnw package
```

En Windows usar `mvnw.cmd`. La suite usa H2 y mocks con perfil `test`; no requiere acceso a PostgreSQL, R2 o SMTP. El arnés de navegador se omite en una ejecución normal.

## Ensayo de navegador optativo

```sh
./mvnw -Dtest=AuditBrowserPreviewTest -Dcanal.audit.preview=true test
```

Esperar `AUDIT_BROWSER_READY`; arrancar el frontend en 5173 con `VITE_CANAL_API_URL=http://localhost:18081`. El arnés usa exclusivamente H2 y mocks, un reloj sintético y una cuenta local de prueba. Se detiene creando `target/audit-stop` o a los 25 minutos. Eliminar el marcador antes del siguiente ensayo. Al terminar escribe el conteo de avisos entregados al mock en `target/audit-outbox-evidence.json`.

Algunos equipos Windows restringen el autoacoplamiento de Mockito: ejecutar Maven con `-DargLine=-javaagent:RUTA/byte-buddy-agent-1.17.8.jar`, desde la dependencia resuelta por Maven.

## Esquema y despliegue

1. Validar backup y configuración actuales, sin copiar secretos al repositorio.
2. Revisar y aplicar la migración aditiva `operations/20261124_observaciones.sql` cuando corresponda al esquema.
3. Configurar destinatarios y remitente, con Gmail API por HTTPS o SMTP según el entorno.
4. Publicar manualmente el backend aprobado. En producción Hibernate valida el esquema y no lo modifica automáticamente.
5. Comprobar salud y configuración antes de activar el despachador; no enviar denuncias reales de prueba.
6. Publicar el frontend aprobado y ejecutar la aceptación acordada.

La migración es aditiva: no cambia las fechas históricas ni elimina denuncias o aportes. Se empaqueta en `classpath:db/20261124_observaciones.sql`. El inicializador SQL permanece desactivado por defecto; su activación explícita con `SPRING_SQL_INIT_MODE=always` debe hacerse con respaldo y revisión del esquema. Se ejecuta antes de JPA y falla ante errores. Después, devolverlo a `never` y verificar otro arranque con Hibernate en `validate`. Consultar `docs/DESPLIEGUE_CONTROLADO_20261128.md`.

## Correos automáticos

La creación y cada aporte registran un evento único en la misma transacción. El despachador revisa la cola cada 30 segundos por defecto, con lotes y reintentos acotados. Una avería de correo no revierte una denuncia guardada.

| Evento | Asunto |
| --- | --- |
| Nueva General | Detalle de la Denuncia General |
| Nueva Karin | Detalle de la Denuncia Karin |
| Aporte General | Nuevos antecedentes agregados a una Denuncia General |
| Aporte Karin | Nuevos antecedentes agregados a una Denuncia Karin |

Cada mensaje contiene HTML y texto, empresa, sucursal, código, tipo, fecha de Chile y enlace al panel. Excluye identidad del denunciante, contraseñas, contenido privado y documentos. `NOTIFICATION_RECIPIENTS` es una lista global CSV; no se usa automáticamente el correo de cada empresa.

| Variable | Uso |
| --- | --- |
| `NOTIFICATIONS_ENABLED` | Habilita el despachador; usar `false` al configurar o probar |
| `NOTIFICATION_TRANSPORT` | `gmail-api` para HTTPS o `smtp` para SMTP |
| `NOTIFICATION_RECIPIENTS` | Lista de destinatarios autorizados |
| `NOTIFICATION_FROM` | Remitente autorizado; en Gmail API debe coincidir con GMAIL_SENDER o estar vacío |
| `NOTIFICATION_ADMIN_URL` | Enlace HTTPS al panel |
| `NOTIFICATIONS_SEND_SINCE` | Corte UTC ISO-8601 para procesar eventos nuevos y conservar anteriores |
| `NOTIFICATIONS_POLL_MS` | Intervalo; predeterminado 30000 |

Gmail API requiere `GMAIL_CLIENT_ID`, `GMAIL_CLIENT_SECRET`, `GMAIL_REFRESH_TOKEN` y `GMAIL_SENDER` en el entorno privado, con autorización offline del titular para `gmail.send`. Las aplicaciones externas de Google en Testing emiten autorizaciones de siete días para ese permiso: revisar publicación y volver a autorizar para una conexión duradera. Consultar `docs/CORREO_GMAIL_API.md` y `.env.gmail-api.example` para configuración, diagnóstico sin envío y prueba explícita al propio titular.

SMTP mantiene las variables `SMTP_*` y sus alias `MAIL_*`, con opciones TLS explícitas. Render Free bloquea los puertos SMTP habituales; Gmail API utiliza HTTPS. El alojamiento gratuito puede suspender el proceso y retrasar la cola mientras esté inactivo.

`GET /api/admin/notificaciones/estado` es administrativo y de solo lectura: informa configuración y contadores sin secretos ni envíos. El estado ENVIADA significa aceptación del transporte, no recepción individual en bandeja de entrada. Un fallo ambiguo entre aceptación y confirmación puede producir duplicados: no se promete entrega exactamente una vez.

Antes de activar, revisar los pendientes y definir un corte estable si se desean solo eventos nuevos. No reiniciar ese corte en cada despliegue ni reintentar avisos históricos sin revisar su alcance. Publicar un commit no acredita qué versión responde: verificar SHA desplegado, arranque, API y registros.

## Documentación

Consultar `docs/WEBETIKO_DOCUMENTACION_TECNICA.md` y `docs/WEBETIKO_REPORTE_CAMBIOS_2026-11-23.md`. La entrega no incluye claves, respaldos con denuncias ni una cesión contractual de derechos o cuentas. Las credenciales antiguas que estuvieron versionadas requieren rotación fuera de Git.

Los informes fechados son evidencia histórica, no una declaración permanente del estado productivo. Persisten límites documentados del CAPTCHA en cliente y la autenticación administrativa en el navegador. Sucursales y alojamiento mantienen su alcance comercial separado de las correcciones originales. Esta documentación no cambia acuerdos de pagos, propiedad o soporte, ni acredita certificación jurídica o de seguridad.

## Entrega e instalación Linux / Windows

Consultar [guía de despliegue](docs/entrega/02_DESPLIEGUE.md), [arquitectura](docs/entrega/01_ARQUITECTURA.md) y [auditoría](docs/entrega/00_AUDITORIA.md). Las plantillas están en deployment/handoff. Para una base vacía existe operations/001_baseline.sql; nunca aplicarla sobre tablas existentes. PostgresSchemaExportTest permite regenerar el DDL desde las entidades.
