# Instalación Linux y Windows

## 1. Elegir el escenario

| Servidor disponible | Ruta |
| --- | --- |
| Linux con Docker Engine y Compose v2 | Contenedores, opción recomendada de esta guía |
| Linux sin Docker | JAR con Java 17 + systemd; SPA con Nginx |
| Windows 10/11 con entorno Docker autorizado | Contenedores Linux y proxy HTTPS; revisar requisitos/licencia de Docker Desktop |
| Windows Server | Java 17 como servicio + IIS con ARR/URL Rewrite, o una VM Linux para Docker |
| Base PostgreSQL gestionada/existente | Conservarla o migrarla; usar compose.external-db.yaml o ejecución nativa |

Docker Desktop no está soportado en Windows Server. Los contenedores de esta entrega son Linux, no imágenes Windows. No hay un instalador universal que pueda adivinar dominio, TLS, credenciales, base o firewall: el administrador debe completar los ejemplos y validar la ruta elegida.

## 2. Requisitos

Java 17 para ejecutar el JAR (objetivo de compilación 17). JDK 17/21 y Maven wrapper para compilar. Node 24+ y npm para compilar frontend; el navegador no necesita Node en el servidor. PostgreSQL con respaldo y acceso privado, preferiblemente mismo major de origen o mayor al migrar; la plantilla nueva usa PostgreSQL 18.

Dimensionamiento inicial orientativo para carga baja: 2 vCPU, 4 GiB RAM y 20 GiB libres más el tamaño real de base y archivos. No es una medición de capacidad ni un SLA. Las imágenes de aplicación y PostgreSQL tienen 1 GiB de límite en la plantilla; ajustar tras pruebas de carga y observabilidad.

Requiere DNS, certificado TLS válido, puertos públicos 443/80 según política y salida HTTPS 443 a Google/R2 si se utilizan. No publicar 5432 ni 8080 directamente. SMTP requiere salida al puerto elegido y no funciona por los puertos habituales en Render Free.

## 3. Estructura de entrega

Colocar los repositorios como carpetas hermanas frontend y backend. El Compose se encuentra en backend/deployment/handoff; sus rutas de build dependen de esta estructura. Los ZIP de fuente no incluyen node_modules, target, .git, uploads, bases ni secretos. El JAR y dist, si se acompañan, son artefactos separados; dist contiene un origen API de compilación y debe corresponder al destino real.

## 4. Base vacía o base existente: decisión obligatoria

Una instalación vacía utiliza operations/001_baseline.sql una sola vez. Crea cinco tablas, restricciones, índices y FK; no contiene datos reales ni credenciales. Hibernate produjo el DDL con PostgreSQLDialect y su ejecución se comprobó en H2 modo PostgreSQL. Antes de aceptar producción, ejecutarlo sobre un PostgreSQL de ensayo del major objetivo y arrancar con validate.

Una base existente o restaurada NO recibe el baseline. Comparar esquema y aplicar solo migraciones faltantes, con backup verificado. operations/20261124_observaciones.sql agrega instantes y outbox; no es una instalación completa ni un migrador universal de cualquier versión anterior. Mantener SPRING_SQL_INIT_MODE=never y SPRING_JPA_HIBERNATE_DDL_AUTO=validate en operación normal.

## 5. Linux con Docker: base nueva local

1. Instalar Docker Engine y Compose v2 según el sistema, revisar firewall y espacio. Descargar/verificar ambos fuentes y colocar como hermanos.
2. Entrar en backend/deployment/handoff. Copiar .env.example a .env y backend.env.example a backend.env. Restringir permisos (chmod 600). No incluir estos archivos completos al reenviar la fuente.
3. En .env definir PUBLIC_ORIGIN con el dominio HTTPS final, POSTGRES_ADMIN_PASSWORD y APP_DB_PASSWORD con contraseñas distintas. En backend.env definir ADMIN_PASSWORD, FRONTEND_ORIGIN y NOTIFICATION_ADMIN_URL con el mismo dominio. Reemplazar todos los ejemplos. Conservar avisos apagados y diagnósticos de prueba vacíos.
4. Elegir STORAGE_TYPE=local con volumen persistente o r2 con bucket y claves privadas. En local, la imagen prepara /app/uploads para UID 10001 y Compose monta un volumen persistente. No guardar adjuntos solo en la capa efímera del contenedor.
5. Revisar configuración sin imprimir secretos y construir:

```sh
cd backend/deployment/handoff
cp .env.example .env
cp backend.env.example backend.env
# Editar los dos archivos privados antes de continuar.
chmod 600 .env backend.env
docker compose config --quiet
docker compose build
docker compose up -d db
docker compose logs --tail=50 db
docker compose up -d api web
docker compose ps
docker compose logs --tail=100 api
```

La imagen Postgres ejecuta los scripts init únicamente cuando el volumen está vacío: crea un rol de aplicación sin superusuario, el baseline y permisos de lectura/escritura. Las contraseñas son del entorno privado, no SQL incluido. No usar este escenario para restaurar una base existente en el mismo volumen sin ajustar el procedimiento; ver migración.

El backend puede tardar minutos en estar listo. depends_on confirma disponibilidad de PostgreSQL, no readiness HTTP del backend. Esperar Started CanalEticoApplication y ausencia de errores de esquema antes de aceptar tráfico. web escucha solo en 127.0.0.1:8088 del host.

6. Instalar un proxy HTTPS del host o balanceador existente. nginx-edge.example.conf reenvía el dominio público al puerto local 8088; adaptar nombres/certificados y ejecutar nginx -t antes de recargar. El archivo no emite certificados. Mantener el puerto interno inaccesible desde Internet.
7. Ejecutar los checklist de lectura y luego pruebas funcionales autorizadas. Para parar sin borrar datos: docker compose stop. No ejecutar down -v ni borrar volúmenes como mantenimiento rutinario.

## 6. Docker con PostgreSQL externo

Preparar la base (baseline si vacía, o restauración si corresponde) y el rol de aplicación antes de arrancar. Establecer DATABASE_URL JDBC, PGUSER y PGPASSWORD en backend.env; incluir TLS y CA verificable para una base fuera del host. El contenedor debe poder alcanzar el hostname de la base; localhost dentro del contenedor no es el host ni Aiven.

```sh
docker compose -f compose.external-db.yaml config --quiet
docker compose -f compose.external-db.yaml build
docker compose -f compose.external-db.yaml up -d
docker compose -f compose.external-db.yaml logs --tail=100 api
```

No combinar ambos Compose como overrides: son alternativas completas. Mantener el mismo nombre/proyecto y documentar los volúmenes. Si se usa una CA montada dentro del contenedor, añadir explícitamente ese bind read-only y utilizar su ruta interna en JDBC. No sustituir validación del certificado por parámetros inseguros.

## 7. Linux sin Docker

Compilar en una estación de build; no es obligatorio instalar compiladores en producción:

```sh
cd backend
chmod +x mvnw
./mvnw test
./mvnw package
cd ../frontend
npm ci
npm run check
npm test
VITE_CANAL_API_URL=https://canal.suempresa.cl npm run build
```

Copiar el JAR a /opt/webetiko/backend/canal-etico.jar y el contenido de dist a /opt/webetiko/frontend/dist. El build genérico npm run build requiere origen HTTPS explícito; el script build-vercel.mjs conserva un origen predeterminado de la instalación anterior y no debe usarse a ciegas en el nuevo servidor.

Crear usuario de sistema webetiko sin login, preparar uploads con dueño webetiko y configuración privada /etc/webetiko/backend.env, accesible solo al usuario del servicio y al administrador. Adaptar deployment/handoff/webetiko.service a la ruta de java del host e instalarla en systemd:

```sh
sudo systemctl daemon-reload
sudo systemctl enable --now webetiko
sudo systemctl status webetiko
sudo journalctl -u webetiko -n 100 --no-pager
```

La unidad usa WorkingDirectory: de él depende la carpeta uploads. Configurar Nginx con nginx-native.example.conf y certificados reales; agregar redirección de HTTP a HTTPS según la política local. El backend escucha en loopback mediante SERVER_ADDRESS, y el proxy conserva /api completo.

## 8. Windows: compilación y ejecución directa

Instalar JDK 17/21 y Node 24 en el equipo de compilación. El wrapper Maven está incluido:

```powershell
Set-Location C:\Entrega\backend
.\mvnw.cmd test
.\mvnw.cmd package
Set-Location C:\Entrega\frontend
npm ci
npm run check
npm test
$env:VITE_CANAL_API_URL='https://canal.suempresa.cl'
npm run build
```

Copiar JAR a C:\Webetiko\backend\canal-etico.jar, frontend a C:\Webetiko\www y plantillas a C:\Webetiko\config. Crear backend.env privado a partir del ejemplo. Configurar Java en el PATH de la cuenta de servicio o adaptar la ruta absoluta en Start-Webetiko.ps1. Aplicar ACL a config y uploads con acceso de la cuenta dedicada; no Everyone. Ejecutar primero en consola para comprobar:

```powershell
& C:\Webetiko\config\Start-Webetiko.ps1
```

El script importa solamente pares NOMBRE=valor al proceso, no evalúa código del archivo. Sin comillas alrededor del valor; contraseñas con espacios se conservan tras el signo igual. No pegar secretos como argumentos de java ni en el XML de servicio.

## 9. Windows: servicio e IIS

Para operación permanente, el equipo de Windows puede instalar un wrapper autorizado como WinSW. Descargarlo de su proyecto oficial, verificar la versión y requisitos .NET, revisar la política de ejecución/firma de scripts y usar una cuenta de servicio dedicada. La plantilla XML no contiene secretos; adaptar rutas, cuenta y sintaxis a la versión elegida. No ejecutar el servicio como administrador del dominio.

En modo WinSW v2 bundled, colocar el ejecutable renombrado WebetikoApi.exe junto a WebetikoApi.xml y usar WebetikoApi.exe install y WebetikoApi.exe start desde consola administrativa. En v3 utilizar la sintaxis oficial winsw install archivo.xml. No instalar ambos modos. Validar parada, recuperación y rotación de logs en el servidor.

IIS necesita Static Content, URL Rewrite y Application Request Routing con proxy habilitado. Crear sitio HTTPS apuntando a C:\Webetiko\www y adaptar iis-web.config.example como web.config. Habilitar preserveHostHeader y configurar los encabezados Forwarded/HTTPS según la topología; no confiar en encabezados enviados directamente por clientes. El límite del ejemplo es 55 MiB. Configurar MIME .webp/.woff2 si el servidor los desconoce, sin duplicar entradas ya heredadas. Confirmar que IIS envía Authorization al backend y que el frontend puede cargar rutas profundas. Un reverse proxy corporativo existente puede reemplazar IIS si mantiene estos requisitos.

## 10. Cambios de dominio y aceptación

Cambiar dominio exige recompilar frontend, actualizar FRONTEND_ORIGIN exacto (sin barra final), NOTIFICATION_ADMIN_URL, DNS y certificado. Las rutas de logos son del frontend. No es necesario mover la base para cambiar el frontend, pero se debe preservar el contexto de empresa y el acceso autenticado.

Leer el checklist final. Activar correo solamente cuando haya autorización válida, destinatarios finales, revisión de cola/corte y una prueba acordada. Instalar fuente no concede permiso para enviar avisos históricos ni reenviar fallidos.
