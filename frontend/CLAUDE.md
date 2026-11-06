# frontend · Angular 22
<!-- Capa de carpeta. Entre paréntesis, el fichero del que sale cada regla, relativo a src/app/
     (styles.scss está en src/; proxy.conf.json, en esta carpeta). -->
## Capas
- Una carpeta por pantalla (`inicio/`, `mi-nivel/`) y otra por dominio de la API (`niveles/`). (árbol de `src/app/`)
- Pantalla: componente standalone sin sufijo `.component`: `mi-nivel.ts|html|scss`, clase `MiNivel`, selector `app-mi-nivel`. (`mi-nivel/mi-nivel.ts`)
- Dominio: `<dominio>-api.ts` (servicio `providedIn: 'root'`) y `<dominio>.model.ts`, con interfaces que copian campo a campo los DTO del backend (`| null` donde el backend da `null`). (`niveles/niveles-api.ts`, `niveles/niveles.model.ts`)
- Los componentes no usan `HttpClient`: piden recursos a la API de su dominio. (`mi-nivel/mi-nivel.ts`)
## Código
- Señales: `httpResource` en lugar de `subscribe`, `computed` para lo derivado, `input.required` para los parámetros de ruta. (`niveles/niveles-api.ts`, `mi-nivel/mi-nivel.ts`, `app.config.ts`)
- `inject()` en campos, no en el constructor; lo que usa la plantilla es `protected readonly`. (`inicio/inicio.ts`, `mi-nivel/mi-nivel.ts`)
- Plantillas con `@if`/`@for` (siempre con `track`), no `*ngIf`/`*ngFor`. (`mi-nivel/mi-nivel.html`)
- Una pantalla con datos pinta cuatro estados: cargando, 404 (sin datos), otro error con «Reintentar» y los datos. (`mi-nivel/mi-nivel.html`, `mi-nivel/mi-nivel.ts`)
- Textos en español en la plantilla y formato con pipes en locale `es`; no hay i18n. (`app.config.ts`, `mi-nivel/mi-nivel.html`)
- Colores y medidas con las variables CSS de `styles.scss`; las clases comunes (`.tarjeta`, `.insignia`, `.nota`) viven allí. (`styles.scss`)
## Rutas
- La API se llama con rutas relativas (`/participantes`, `/niveles`); ninguna ruta del frontend puede empezar por esos prefijos. (`app.routes.ts`, `proxy.conf.json`)
