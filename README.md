# Proyecto piloto de capacitación

Aplicación web estática mínima. Editar `src/index.html`, hacer commit/push a `main` y seguir el job **Capacitacion/proyecto-piloto** de Jenkins sandbox. Jenkins consulta cambios cada dos minutos; también permite ejecución manual.

El pipeline obtiene el código con una clave Bitbucket de solo lectura, compila HTML y metadatos con Python, sube un artefacto y solicita el despliegue mediante un documento SSM fijo. Jenkins no tiene acceso al socket Docker ni permiso de ejecutar comandos arbitrarios en el servidor.

Destino: DEV002, `i-087482b8564ca7045`, Promotick UAT/Virginia. Solo se gestiona el contenedor `promotick-proyecto-piloto`, con CPU máxima 0.25, memoria 128 MiB, filesystem de solo lectura y red Docker propia sin salida. Los contenedores y puertos 9081/9082 de BonoPay se preservan y verifican antes/después de cada operación.

El piloto escucha únicamente en `127.0.0.1:9083` del servidor. No se publica un puerto nuevo a Internet. Un operador con permisos SSM de acceso puede abrir un túnel local a ese puerto; la publicación con dominio/HTTPS queda como integración posterior. La versión y el resultado del despliegue quedan disponibles como artefactos autenticados del build Jenkins.

En **Build with Parameters**, `ACTION=DEPLOY` despliega; `ROLLBACK` vuelve a la versión anterior y `STATUS` consulta el estado. Solo se conservan dos versiones locales. Si falla la comprobación HTTP del nuevo contenedor, el servidor restaura la versión anterior. Una cancelación en Jenkins no interrumpe una operación SSM ya enviada: revisar el resultado antes de reintentar.

El paquete admite solo `index.html`, `healthz` y `version.json`, con límites de tamaño. Para convertir el ejemplo en otra tecnología hay que revisar explícitamente compilación, runtime y restricciones del despliegue.
