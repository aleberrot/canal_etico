# Operación, migración y recuperación

## Inventario previo al corte

Registrar versión de frontend/backend, origen API compilado, Java/Node/PostgreSQL, dominios, modo de almacenamiento, bucket o carpeta uploads, tamaño de datos, destinatarios y estado/corte de la cola. Las credenciales se transfieren por un canal seguro separado. No son parte de Git ni de este paquete.

La entrega de fuente no incluye denuncias, archivos ni una copia productiva de Aiven. Para trasladar el historial se requiere un procedimiento de datos autorizado por sus responsables y una ventana de corte. Copiar solo el código no mueve PostgreSQL ni R2. Copiar la base sin adjuntos rompe referencias a archivos.

## Exportación PostgreSQL

Elegir pg_dump de versión compatible: no usar un cliente anterior al major del servidor. Preferir destino de igual major o mayor validado; no prometer restauración hacia un major inferior. Para conexiones externas usar TLS con verificación de hostname y la CA del proveedor, configurada mediante PGSSLMODE=verify-full y PGSSLROOTCERT, o parámetros equivalentes.

Usar .pgpass/pgpass.conf con permisos adecuados o introducir la contraseña cuando psql/pg_dump la soliciten. No escribir contraseñas en comandos, capturas o archivos de documentación.

```sh
pg_dump -h ORIGEN -U USUARIO_EXPORTACION -d BASE_ORIGEN -Fc --no-owner --no-acl -f webetiko-backup.dump
pg_restore --list webetiko-backup.dump
```

Las mismas utilidades funcionan en PowerShell con rutas del directorio bin de PostgreSQL. pg_dump exporta una base, no todos los roles del cluster ni archivos externos. Mantener el archivo de respaldo cifrado y su checksum; no reenviarlo por un enlace público.

## Restauración en destino

Crear base destino vacía y rol apropiado. No ejecutar el baseline sobre una base restaurada. Revisar primero la lista del dump y restaurar en un entorno aislado:

```sh
pg_restore -h DESTINO -U DBA -d BASE_DESTINO --no-owner --no-acl --single-transaction --exit-on-error webetiko-backup.dump
```

Aplicar permisos al rol webetiko_app y verificar índices/FK. La plantilla db-init/20-grants.sql supone public y el nombre webetiko_app: adaptar al diseño del DBA. Probar el arranque con prod/validate y revisar las diferencias de esquema; aplicar solo migraciones faltantes.

Para usar el contenedor PostgreSQL con un dump, preparar un volumen de destino vacío que no ejecute los scripts del baseline; el administrador puede usar su propio servicio de base o una copia adaptada del Compose sin los mounts db-init. No iniciar la plantilla de base nueva y luego restaurar encima sin un plan explícito.

## Adjuntos

En local, el objeto guardado es una clave relativa bajo WorkingDirectory/uploads. Transferir todo el árbol conservando claves/rutas y permisos, sin exponerlo como contenido web. En R2, mantener el bucket privado y sus claves de objeto o copiarlo a otro bucket verificando inventario y tamaños. No basta con exportar tablas.

El código elige un único adaptador para toda la instalación. Cambiar de r2 a local o viceversa no migra automáticamente archivos existentes. Se necesita una copia de objetos que respete sus claves y pruebas de descarga con autorización correcta/incorrecta.

## Correo y OAuth

Los destinatarios son una lista global del backend; correo_notificacion de cada empresa no define automáticamente rutas diferentes. Confirmar con el titular la lista final y evitar destinos de prueba. El remitente de Gmail API debe coincidir con la cuenta autorizada. Configurar cliente OAuth propio, gmail.send y autorización offline privada; no reutilizar tokens del conector Gmail de ChatGPT.

Último estado informado por el operador anterior: Google Testing. Debe verificarse el estado actual. Para gmail.send, Testing caduca a siete días; resolver publicación/verificación que corresponda y emitir una nueva autorización. La propiedad de la cuenta remitente y de los accesos de recuperación debe quedar asignada al responsable acordado. No copiar credenciales personales al repositorio.

El diagnóstico GMAIL_VALIDATE_ON_START=true renueva autorización sin envío y emite un código sanitizado. La operación de prueba GMAIL_SELF_TEST_ID es distinta: envía al propio remitente solo con aprobación expresa y reserva un marcador persistente para no repetir el intento. Conservar sus dos campos vacíos en operación normal.

Antes de habilitar NOTIFICATIONS_ENABLED=true, leer /api/admin/notificaciones/estado con autenticación administrativa, revisar estados, destinos y NOTIFICATIONS_SEND_SINCE. Preservar el corte anterior al mover una base en uso. Establecer un corte nuevo es una decisión operativa sobre qué eventos se enviarán; no reiniciarlo en cada arranque. FALLIDA no se reabre automáticamente. ENVIADA significa aceptación de transporte, no lectura ni recepción garantizada.

## Corte y rollback

1. Ensayar restauración y descargas en destino sin correo real habilitado.
2. Acordar ventana de mantenimiento y bloquear escrituras en origen.
3. Obtener copia final consistente y mover los adjuntos o confirmar el bucket compartido.
4. Restaurar, validar esquema, roles, TLS, frontend y autorización.
5. Redirigir tráfico y habilitar correo una sola vez con cola/corte revisados.
6. Comprobar casos/archivos, monitorizar errores y registrar hora, versiones y responsables.

Un rollback de código no debe restaurar una base antigua sobre denuncias nuevas. Si hubo escrituras en destino, evaluar conciliación antes de volver al origen. No ejecutar drop/create ni down -v para recuperar servicio. Mantener copia anterior del JAR/dist y respaldos de datos independientes.

## Mantenimiento

Programar respaldos de PostgreSQL y de adjuntos, probar restauración, limitar retención de logs y revisar cuota de disco, fallos de notificación y errores HTTP. El intervalo de respaldos, RPO/RTO y retención deben acordarse; no hay valores garantizados por este código. Usar un gestor de secretos o archivos con permisos privados, actualizar certificados y revisar dependencias mediante un procedimiento de cambios.

Para diagnóstico consultar logs del servicio o docker compose logs api; no habilitar logging de cuerpos o credenciales. El healthcheck de PostgreSQL no reemplaza una comprobación HTTP ni un monitoreo de correo. Mantener una única instalación encargada de despachar la cola mientras se migra.
