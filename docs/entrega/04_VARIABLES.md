# Configuración y secretos

Spring Boot lee el entorno del proceso; no carga .env por sí mismo. Compose sí carga su .env para sustitución y backend.env para el contenedor. systemd usa EnvironmentFile; el launcher Windows importa pares de un archivo privado. No usar el mismo mecanismo sin adaptar el formato de cada sistema.

| Grupo | Variables | Regla |
| --- | --- | --- |
| Ejecución | SPRING_PROFILES_ACTIVE, PORT, SERVER_ADDRESS | prod; puerto 8080; loopback en instalación nativa |
| Proxy | SERVER_FORWARD_HEADERS_STRATEGY | framework solo detrás de proxies confiables |
| PostgreSQL | DATABASE_URL, PGUSER, PGPASSWORD | URL JDBC, no postgres://; TLS para conexiones fuera del host |
| Esquema | SPRING_JPA_HIBERNATE_DDL_AUTO, SPRING_SQL_INIT_MODE | validate y never normalmente |
| Administrador | ADMIN_PASSWORD | Clave larga exclusiva, no vacía; usuario admin global |
| CORS | FRONTEND_ORIGIN | Origen HTTPS exacto del navegador, sin rutas/barra final |
| Clientes | APP_CLIENTS_MATHIESEN_ENABLED, MATHIESEN_NOTIFICATION_EMAIL | Inicializador configurable; correo no vacío para crear Mathiesen |
| Demos | APP_DEMO_COMPANIES_ENABLED | false normalmente; emp-01/02 para ensayo |
| Archivos | STORAGE_TYPE | local o r2, único adaptador global |
| R2 | R2_ENDPOINT, R2_BUCKET, R2_ACCESS_KEY_ID, R2_SECRET_ACCESS_KEY | Endpoint HTTPS y bucket privado; R2_ACCOUNT_ID no reemplaza endpoint |
| Correo | NOTIFICATIONS_ENABLED, NOTIFICATION_TRANSPORT | false durante instalación; gmail-api o smtp |
| Destinos | NOTIFICATION_RECIPIENTS | CSV global, sin valores de ejemplo al operar |
| Remitente | NOTIFICATION_FROM, NOTIFICATION_ADMIN_URL | Cuenta autorizada y URL HTTPS al panel |
| Cola | NOTIFICATIONS_SEND_SINCE, NOTIFICATIONS_POLL_MS | Corte UTC persistente; intervalo predeterminado 30000 |
| Gmail | GMAIL_CLIENT_ID, GMAIL_CLIENT_SECRET, GMAIL_REFRESH_TOKEN, GMAIL_SENDER | Secretos de backend; permiso gmail.send |
| Diagnóstico | GMAIL_VALIDATE_ON_START | false por defecto; true renueva token sin envío |
| Prueba real | GMAIL_SELF_TEST_ID, GMAIL_SELF_TEST_RECIPIENT | Vacíos salvo operación expresamente autorizada |
| SMTP | SMTP_HOST, SMTP_PORT, SMTP_USERNAME, SMTP_PASSWORD | Compatibles con alias MAIL_*; STARTTLS 587 o TLS 465 según proveedor |
| TLS SMTP | SMTP_SSL_ENABLED, SMTP_STARTTLS_ENABLED, SMTP_STARTTLS_REQUIRED | Configuración coherente con puerto; no desactivar TLS para Internet |
| Frontend | VITE_CANAL_API_URL | Público, de compilación, origen HTTPS sin /api ni secretos |

app.storage.type=local guarda en uploads relativo al directorio de trabajo. No existe en esta versión una variable libre STORAGE_PATH; no documentar una variable que el código no consume. La plantilla monta /app/uploads en Docker.

Ejemplos sin secretos: deployment/handoff/.env.example, backend.env.example y .env.gmail-api.example. Cualquier contraseña de ejemplo debe reemplazarse. Para Linux, proteger archivos con chmod/propiedad de la cuenta del servicio. En Windows, aplicar ACL a esa cuenta y administradores según la política de TI. No usar capturas que muestren los valores.
