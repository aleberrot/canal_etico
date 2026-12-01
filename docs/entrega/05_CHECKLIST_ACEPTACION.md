# Checklist de instalación y aceptación

## Antes de arrancar

- Registrar versiones y comprobar SHA-256 de los archivos recibidos.
- Confirmar sistema operativo, recursos, DNS, TLS, CA de base, puertos y responsable técnico.
- Elegir base nueva o migración; nunca aplicar baseline sobre tablas existentes.
- Reemplazar ejemplos de secretos, destinos y dominios; conservar correo apagado.
- Revisar los hallazgos P1 y registrar su aceptación o resolución.
- Confirmar base y adjuntos respaldados y restauración ensayada.

## Lectura y conectividad

- Arranque sin Schema-validation, errores de autenticación de base ni fallos de inicialización.
- Canal Mathiesen y catálogo de 17 sucursales; demos solo si se habilitaron.
- Acceso directo y recarga de /canal/mathiesen, /tracking y /admin sin 404 de servidor web.
- Bundle usa la API del cliente y no el servidor anterior; no expone secretos.
- HTTPS válido, API/base privadas y límite de petición 55 MiB en todas las capas.
- API administrativa rechaza acceso no autenticado con 401/403.

## Pruebas funcionales autorizadas

- General anónima y Karin con identidad sintética: términos, CAPTCHA y declaración de veracidad.
- Sin veracidad, aviso emergente, foco en casilla y ninguna solicitud de creación.
- Código distinto y contraseña independiente en dos casos; borrado del formulario al terminar.
- Seguimiento correcto y rechazo con clave errónea, sin revelar otros casos.
- Aportes General y Karin, texto, archivo y ambos; historial ordenado y preservado.
- Archivo propio descargable; ajeno/clave errónea rechazado. Verificar persistencia tras reinicio.
- Administración: estado, descargo privado, conclusiones, empresas/sucursales y estadísticas.
- Fechas de Chile, navegación contextual y vistas de 375 y 1280 px.

## Correo

- Autorización de Google válida y estado de publicación adecuado; remitente bajo responsabilidad acordada.
- Cuatro eventos/asuntos y tres destinos finales, sin datos privados de denuncia en cuerpos.
- Revisar cola/corte y activar un solo despachador lógico antes de la prueba de aceptación.
- Confirmar recepción con titulares de los buzones; Sent o ENVIADA no bastan para certificar todos.
- No generar reenvíos históricos ni repetir pruebas de envío por un timeout ambiguo.
- Retirar activadores de prueba y registrar resultado, fecha y responsable.

## Cierre

Guardar acta con versiones, pruebas ejecutadas/no ejecutadas, excepciones, responsables, respaldo y rollback. Entregar accesos privados por un canal separado. Confirmar soporte, horarios y costos de infraestructura con las partes. Este checklist no cambia contratos ni certifica cumplimiento legal.
