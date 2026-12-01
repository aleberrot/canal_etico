# Arquitectura del sistema

## Contexto y componentes

Frontend SPA React 18 + TypeScript + Vite. Backend monolítico Spring Boot 3.5.11, Java objetivo 17, Spring MVC, Spring Security Basic, JPA/Hibernate y PostgreSQL. Almacenamiento de adjuntos por una interfaz con adaptadores local y R2 S3-compatible. Una outbox en PostgreSQL y un scheduler del propio backend separan el guardado de la denuncia del envío del correo. No se usa Redis, RabbitMQ ni un worker externo.

```mermaid
flowchart TB
 U[Denunciante o administrador] --> P[Proxy HTTPS y archivos SPA]
 P --> F[Frontend React]
 F --> A[API Spring Boot]
 A --> D[(PostgreSQL)]
 A --> S[Adjuntos privados local o R2]
 A --> M[Gmail API o SMTP]
```

En la instalación propuesta, un mismo dominio sirve SPA y /api mediante proxy. También puede usarse una API HTTPS en un dominio independiente, siempre con CORS exactamente igual al origen del frontend. El origen API queda embebido al compilar el frontend; no es una variable de runtime del navegador.

## Modelo de datos

| Tabla | Función | Relaciones |
| --- | --- | --- |
| empresas | Canal, marca, estado y correo de referencia | 1:N sucursales y denuncias |
| sucursales | Catálogo activo por empresa, código único dentro de ella | N:1 empresa; referencia opcional desde denuncia |
| denuncias | Caso, tipo, clasificación, estado, contraseña hash, referencia a archivos y consentimiento | N:1 empresa; N:1 sucursal; 1:N aportes |
| aportes_denuncia | Antecedentes inmutables de texto y/o archivo con instante | N:1 denuncia |
| notificaciones_denuncia | Metadatos de evento, estado, intentos y próximo intento | Correlación lógica por código/evento; sin FK a denuncia |

```mermaid
erDiagram
 empresas ||--o{ sucursales : contiene
 empresas ||--o{ denuncias : recibe
 sucursales o|--o{ denuncias : identifica
 denuncias ||--o{ aportes_denuncia : conserva
```

Identificadores UUID. Índice único para codigo_unico, códigos de empresa, par empresa/código de sucursal y evento de correo. El evento usa NUEVA:<id de denuncia> o APORTE:<id de aporte>. Las notificaciones no almacenan cuerpos de denuncia, nombres, correos personales ni contraseñas.

Los campos históricos created_at/updated_at de denuncias son DATE. registered_at y last_activity_at son instantes nuevos; no debe convertirse automáticamente un DATE en una hora inventada. Empresa usa LocalDateTime para sus metadatos; no confundirlo con el instante de registro del caso.

## Flujo de creación y envío

```mermaid
sequenceDiagram
 participant U as Usuario
 participant A as API
 participant D as PostgreSQL
 participant W as Scheduler
 participant G as Correo
 U->>A: Crear denuncia o aportar
 A->>D: Guardar caso/aporte y evento en transacción
 D-->>A: Commit
 A-->>U: Confirmación y código
 W->>D: Seleccionar pendientes vencidos con bloqueo
 W->>G: Enviar plantilla
 G-->>W: Aceptación o error
 W->>D: Estado y próximo intento
```

El intervalo normal es 30 segundos desde el final de cada ciclo, lote de hasta 10 eventos. Los fallos se reintentan con espera creciente, hasta cinco intentos; entonces quedan FALLIDA. No hay reenvío manual público. Una falla de correo no revierte el commit del caso. La hora de respuesta HTTP no es la hora de recepción del aviso.

El corte NOTIFICATIONS_SEND_SINCE limita por ocurrido_at y no borra eventos anteriores. Es persistente como configuración, no cambia en cada reinicio. Puede notificar un aporte nuevo de una denuncia antigua si el evento del aporte está después del corte.

El bloqueo JPA evita seleccionar simultáneamente el mismo evento en el escenario probado. No existe garantía de entrega exactamente una vez: una desconexión después de aceptar el mensaje, o un fallo al confirmar el estado, puede ocasionar duplicados en reintentos. Gmail puede reescribir Message-ID; la cabecera X-WEBETIKO-Event-ID conserva la correlación.

## Límites de seguridad y confianza

El navegador requiere términos, veracidad y CAPTCHA visual. La API valida consentimiento/versiones, identidad Karin, empresa/sucursal y contraseña; CAPTCHA y veracidad no se verifican como retos de servidor. Las descargas comprueban el caso y su contraseña o el rol ADMIN. El administrador es global y se autentica por Basic; no hay portal de cuentas por empresa ni RBAC granular.

Publicar únicamente HTTPS. El backend y PostgreSQL deben quedar detrás del proxy/red privada. El bucket o directorio de adjuntos no debe exponerse como estático. Evitar registrar cuerpos HTTP, Authorization, contraseñas o tokens. VITE_* son datos públicos del bundle; nunca alojar allí secretos.

## Directorios y responsabilidad

Frontend: src/app/pages para flujos, services/api.ts para contrato, layouts/PublicChannelLayout.tsx para contexto/reset, data/terms.ts para texto aprobado y componentes de sucursales/marca. El aviso de veracidad reside en SubmitReport.tsx y su prueba local truth-confirmation.e2e.cjs.

Backend: controller expone API, service contiene reglas, repository persistencia, model entidades, infra/storage adaptadores y configuración, infra scheduler/diagnósticos y seeders. El generador de claves de archivo evita salir de la ruta privada. application-prod.properties conserva validate. operations contiene baseline y migraciones aditivas, no un backup de datos.

Mathiesen se registra mediante un inicializador configurable, con 17 sucursales y preservación de ediciones existentes. Requiere correo de referencia al crear la empresa. Emp-01/02 son demos opcionales. El correo_notificacion de empresa no reemplaza la lista global NOTIFICATION_RECIPIENTS usada por el despachador actual.
