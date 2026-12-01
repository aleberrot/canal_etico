# Auditoría técnica y dictamen de entrega

WEBETIKO · Canal Ético · 1 de diciembre de 2026

## Dictamen ejecutivo

La plataforma implementa el flujo funcional de denuncias General y Ley Karin, seguimiento protegido por código/contraseña, aportes, archivos, administración, empresas y sucursales. Los avisos de creación y aportes se registran en una outbox transaccional y se transportan mediante Gmail API o SMTP. La entrega es una candidata verificable para que el equipo receptor instale y acepte el servicio. No equivale a una certificación de seguridad, cumplimiento jurídico o disponibilidad continua.

Se añadió un baseline para bases vacías: la migración aditiva anterior no bastaba para instalar todo el modelo desde cero. Se incluyeron plantillas de despliegue para Linux y Windows y persistencia de uploads en el contenedor. No se cambió el servicio productivo, sus credenciales, DNS ni datos como parte de esta entrega.

## Alcance y método

Revisión del código de ambos repositorios, modelos JPA, configuración, rutas y seguridad, transporte de correo, persistencia de archivos, inicializadores, Docker y build del frontend. Pruebas locales con H2, datos sintéticos y servicios simulados. Regeneración de DDL con el dialecto PostgreSQL de Hibernate y ensayo de creación en H2 PostgreSQL mode. Consulta de documentación oficial de proveedores. Las pruebas concretas y sus versiones se registran en VALIDACION.json.

No se accedió a denuncias reales ni se exportó una base productiva. No se instalaron programas en el servidor del cliente. Docker, Linux/systemd, IIS/ARR, WinSW, PostgreSQL real, TLS del destino y restauración de respaldos requieren aceptación en ese servidor. Una plantilla revisada estáticamente no es una instalación ejecutada.

## Estado de requisitos

| Área | Resultado | Límite de la evidencia |
| --- | --- | --- |
| General / Karin | Implementado; identidad Karin y términos comprobados en servicio | La validación de identidad no verifica documentos ni hechos |
| Código y contraseña | Código independiente, hash BCrypt y credenciales exigidas en seguimiento | Hace falta limitar intentos en servidor/perímetro |
| Veracidad | Aviso emergente al intentar grabar sin marcar la casilla, bloqueo y foco en casilla | Control de interfaz; no hay un campo nuevo de API ni certificación de hechos |
| Aportes | Historial 1:N, General y Karin, texto y/o archivo | No existe una cuota de aportes por caso en esta versión |
| Archivos | Hasta 50 MiB; local privado o R2; acceso a través de la aplicación | Bucket, permisos y restauración reales deben verificarse en destino |
| Empresas / sucursales | Configuración por empresa y catálogo Mathiesen de 17 sucursales | La administración utiliza un único rol global |
| Avisos | Cuatro asuntos; texto y HTML; tres destinos configurables globalmente | Aceptación por Google no prueba entrada a todos los buzones |
| Fechas | Instantes nuevos UTC, presentación America/Santiago; DATE histórico conservado | No se reconstruyen horas históricas inexistentes |
| Portabilidad | Fuente, baseline y plantillas Linux/Windows | Dominio, TLS y secretos requieren completar configuración |
| Términos | Texto común versionado, introducción por empresa | No hay documentos jurídicos por país o por cliente |

## Hallazgos y prioridades

| Prioridad | Hallazgo | Acción del receptor |
| --- | --- | --- |
| P1 | CAPTCHA solo en navegador | Añadir validación de servidor; mientras tanto aplicar controles de abuso en el perímetro |
| P1 | Credencial Basic administrativa persistida en localStorage | Definir evolución a sesión segura/credencial de corta duración y revisar exposición a scripts |
| P1 | Un administrador global, sin cuentas independientes por cliente | Restringir distribución de la cuenta; no prometer aislamiento administrativo por cliente |
| P1 | No se identificó limitador de intentos en el backend | Aplicar controles y monitorización en el proxy; probar tasas normales antes de imponer límites |
| P1 | Último estado OAuth informado: Google Testing | Publicar la configuración apropiada y volver a autorizar; los tokens Testing de gmail.send caducan a siete días |
| P1 | No se ensayó restauración de base/adjuntos productivos | Ejecutar restauración aislada y documentar recuperación antes de cortar el servicio anterior |
| P2 | Migraciones SQL manuales sin historial Flyway/Liquibase | Mantener un registro de versiones aplicado por el DBA y revisión de diferencias |
| P2 | Imágenes Docker con tags, sin digest fijado | Elegir y fijar digests tras validar el entorno; revisar actualizaciones planificadas |
| P2 | Sin endpoint dedicado de readiness/metrics | Monitorizar proceso, base y consulta pública controlada; planificar observabilidad |
| P2 | Claves históricamente versionadas en etapas anteriores | Confirmar rotación por sus titulares; los ZIP de entrega no incluyen historial Git |

La titularidad debe evaluar estos riesgos según la exposición y criticidad de su instalación. No se consideran resueltos por redactar este informe. La documentación no sustituye una auditoría jurídica o un pentest independiente.

## Evidencia operativa histórica relevante

El 30/11 se creó una denuncia General y una Karin en emp-01, identificadas expresamente como pruebas sintéticas, y un aporte en cada una. Se verificaron cuatro correos distintos en Enviados y su correlación con eventos del despachador, tres destinatarios, asuntos, HTML y exclusión de identidad/contraseña/documentos. No acredita recepción en los tres buzones. Los registros de esas pruebas permanecen en la base anterior; este paquete no contiene esa base ni sus credenciales.

La configuración de envío productiva fue habilitada con un corte UTC para eventos nuevos; no debe restablecerse el corte a EPOCH al trasladar la base sin revisar su cola. Su valor debe transferirse por el canal privado de operación.

## Condiciones de aceptación

Aceptar la entrega una vez completados los checklist de instalación, controles de acceso, preservación de datos, adjuntos y correo. Resolver o aceptar expresamente los riesgos P1 con un responsable y fecha. Hosting, soporte continuo, cambios legales, propiedad/licenciamiento y servicios de terceros siguen los acuerdos entre las partes; este informe no crea acuerdos comerciales nuevos.

## Resultado de la validación de esta entrega

Backend: 76 casos encontrados, 74 aprobados, cero fallos/errores y dos ensayos optativos omitidos. El exportador de esquema se ejecutó aparte y aprobó su único caso. JAR construido con Java 21 y objetivo 17. Frontend: 66 tests aprobados, TypeScript y build correctos; cuatro recorridos locales del aviso de veracidad (General/Karin, 375/1280 px, ratón/teclado) sin escrituras productivas. npm audit no reportó vulnerabilidades en la consulta realizada; no equivale a una evaluación de todas las dependencias Java.

La instalación limpia npm ci de la copia aislada fue bloqueada por permisos del host. Se reutilizó la instalación de dependencias existente, verificando igualdad de package.json/package-lock.json y del contenido fuente, salvo espacios/saltos finales. Este límite no se oculta como una instalación limpia aprobada. Las plantillas Docker y de servicios no se ejecutaron porque no se dispone de esos motores en el entorno de auditoría.
