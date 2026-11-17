# portal · documentación de las APIs
<!-- Capa de carpeta. Entre paréntesis, el fichero del que sale cada regla, relativo a la raíz del repositorio. -->
- Generado por `build-portal.sh` y nunca a mano: `specs/*.json`, `{api}.html` y `guias/gateway-rutas.html`.
  (`.gitignore`, `build-portal.sh`, `gen-gateway-rutas.py`)
- Vendoreado, no se edita: `assets/redoc.standalone.js` y `assets/mermaid.min.js`. (`build-portal.sh`)
- Hecho a mano: `index.html` (navegación, con una entrada por operación) y `guias/*.html` salvo
  `gateway-rutas.html`, con el estilo común de `guias/_estilo.css`. (`portal/index.html`, `portal/guias/`)
- Una operación nueva se enlaza en `index.html` con `data-src="{api}.html"` y
  `data-hash="tag/{tag}/operation/{operationId}"`. (`portal/index.html`)
- Las guías repiten reglas que viven en otro sitio: `convenciones.html` (`API-STYLE-GUIDE.md`),
  `gateway-autorizacion.html` (matriz de `gen-gateway-rutas.py`), `adrs.html` (`adrs/`), `alcance-stack.html` y
  `uirequest.html` (schema `UIRequestClaims` de api-gateway). Si cambias la regla, cambia también la guía.
- `alcance-stack.html` dice que los Cores son Quarkus: no lo cambies sin decidir P-E01
  (`../docs/alcance/PLAT-1-epica.md`).
- Para comprobar un cambio: `bash build-portal.sh` desde la raíz y abrir `portal/index.html`. (`README.md:33-34`)
