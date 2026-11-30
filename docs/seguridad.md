# Pruebas de seguridad — OmniMelody

**Autor:** Adrian Cuevas Capistrano · **Versión:** 1.0 · **Fecha:** 28/11/2026

## 1. Resumen

Se escaneó la aplicación con **OWASP ZAP 2.17.0** dos veces: antes y después de las correcciones, con el mismo plan.

| | Alto | Medio | Bajo | Informativo | Total |
|---|---|---|---|---|---|
| **Antes** | 1 | 5 | 3 | 4 | 13 |
| **Después** | 1 | 3 | 1 | 3 | 8 |

- **Corregido:** todos los hallazgos reales.
- **Lo que queda:**
  - el único hallazgo "Alto" es un **falso positivo** de confianza baja (sección 4);
  - los tres "Medio" son un riesgo aceptado, una condición que solo existe en local y un efecto del escaneo con HTTP.
- **En producción (Railway):** el escaneo pasivo da 3 alertas. Ya no aparecen "Sitio solo HTTP" ni la falta de HSTS.

Reportes completos, para abrir en el navegador:
- [seguridad/zap/reportes/antes.html](../seguridad/zap/reportes/antes.html)
- [seguridad/zap/reportes/despues.html](../seguridad/zap/reportes/despues.html)
- [seguridad/zap/reportes/railway.html](../seguridad/zap/reportes/railway.html): escaneo pasivo de producción, con 3 alertas (sección 7).

Junto a cada uno está su versión `.json`.

## 2. Alcance y método

- **Objetivo:** la instancia local con el perfil `prod`, es decir, la misma imagen Docker que se despliega en Railway, conectada a MySQL 8.4.
  - Solo se escanea una instancia propia: el escaneo activo envía ataques reales y crea datos de prueba.
- **Plan:** [seguridad/zap/plan.yaml](../seguridad/zap/plan.yaml), con el Automation Framework de ZAP.
  1. **Sesión:** todas las peticiones a `/api/*` llevan el token Bearer del cliente demo, para que también se ataquen las rutas que exigen sesión.
  2. **Rutas de la API (`requestor`):** 29 peticiones con sus parámetros y cuerpos JSON. Un spider no descubre una API JSON por sí solo.
  3. **Recorrido de la web:** spider clásico y AJAX spider con Firefox headless, que recorre las vistas `#/` que arma JavaScript.
  4. **Escaneo pasivo y activo:** inyección SQL, XSS, path traversal, inyección de comandos, fuzzing de cabeceras, entre otras pruebas.
  5. **Reportes** HTML y JSON.
- **Exclusiones:**
  - `/api/auth/logout`, porque cerraría la sesión del escaneo;
  - el actuator protegido, salvo `health` e `info`.
- **Cómo repetirlo:**

  ```bash
  docker compose --profile app up -d --build      # app + MySQL
  bash seguridad/zap/escanear.sh despues           # o: escanear.sh railway https://<app>.up.railway.app
  ```

  El script inicia sesión con el cliente demo, genera el plan con la URL y el token, y corre ZAP en Docker. El plan generado lleva el token, por eso se borra al terminar y está en `.gitignore`.

## 3. Hallazgos y correcciones

| # | Hallazgo (riesgo ZAP) | Causa | Corrección | Commit |
|---|---|---|---|---|
| 1 | CSP no definida (Medio) | No había política de contenido. | `SecurityHeadersFilter` agrega una CSP estricta: sin `unsafe-inline` ni `unsafe-eval`, y con `frame-ancestors 'none'` y `object-src 'none'`. | `86565b5` |
| 2 | Falta protección anti-clickjacking (Medio) | Sin `X-Frame-Options`. | `X-Frame-Options: DENY` y `frame-ancestors 'none'`. | `86565b5` |
| 3 | Falta `X-Content-Type-Options` (Bajo) | — | `nosniff` en toda respuesta, incluidas las de error. | `86565b5` |
| 4 | Sin Subresource Integrity (Medio) | La hoja de Google Fonts cambia según el navegador, así que no admite un hash fijo. | Las fuentes DM Sans y Manrope (SIL OFL 1.1) se sirven desde `assets/fonts`. La CSP queda en `'self'` para estilos y fuentes, y ya no hay terceros en la carga de la página. | `a3e530e` |
| 5 | Divulgación de errores (Bajo) | Un `GET /api/auth/login` respondía **500** y quedaba en el log como error inesperado. | El manejador global responde el 4xx que trae el framework (405 con `Allow: POST`, 415) y lo registra como `INFO`. | `dd3cd5f` |

**Lo que se endureció además, aunque ZAP no lo pidiera:**

- **`Referrer-Policy`, `Permissions-Policy` y `Cross-Origin-Opener-Policy` / `Cross-Origin-Resource-Policy`**
  - `Referrer-Policy: strict-origin-when-cross-origin`.
  - `Permissions-Policy`: sin cámara, micrófono, geolocalización, pagos ni USB.
  - COOP y CORP en `same-origin`.
- **`Cache-Control: no-store`** en `/api/*` y `/actuator/*`. Así ni el navegador ni un proxy guardan pedidos, perfiles o tokens. Los archivos estáticos se revalidan con `Last-Modified`.
- **HSTS** (`max-age=31536000; includeSubDomains`), solo en el perfil `prod`.
  - Railway sirve todo por HTTPS.
  - En local se omite: el navegador recordaría la regla y dejaría de abrir `http://localhost`.
- **Límite de intentos (OWASP A07)**, en el commit `2922401`:

  | Límite | Ventana de 15 min |
  |---|---|
  | Fallos de login por **cuenta** | 5 |
  | Fallos de login por **IP** | 20 |
  | Solicitudes de recuperación por **correo** | 3 |
  | Solicitudes de recuperación por **IP** | 10 |

  - Al superarse, la API responde `429 TooManyRequestsError` con `Retry-After`.
  - La cuenta se cuenta por su id: alternar el usuario y el correo de la misma cuenta no da intentos extra.
  - Durante el segundo escaneo, los ataques de ZAP al login llegaron al límite por IP. Al final la app respondía:

    ```
    HTTP/1.1 429
    Retry-After: 347
    {"error":"TooManyRequestsError","mensaje":"Demasiados intentos. Vuelve a intentarlo en 6 minutos", ...}
    ```

- **Frontend compatible con la CSP:** la barra de progreso del curso dejó de usar `style="width:…"` en el HTML. El ancho se asigna desde JavaScript, algo que la CSP permite.

## 4. Hallazgos que permanecen (justificados)

| Hallazgo | Riesgo ZAP | Análisis | Decisión |
|---|---|---|---|
| Path Traversal en `POST /api/direcciones` (`alias`) | Alto, **confianza baja** | ZAP envió `alias=direcciones` y encontró ese texto en la respuesta, porque la API devuelve la dirección guardada. Ese endpoint no lee archivos. El único que sí lee archivos son las descargas (`ProtectedFileStore`), y solo acepta nombres `^[a-z0-9-]+\.pdf$` dentro de `descargables/`. | **Falso positivo.** |
| XSS persistente en JSON (`/api/direcciones`) | Bajo, confianza baja | El texto `<script>` se guarda tal cual, pero la respuesta es `application/json` con `nosniff`. El frontend escapa toda interpolación con `html\`\``, y `tests/ui/html.test.js` lo prueba. Además, la CSP bloquearía un script inyectado. | **Mitigado.** |
| CSP: directiva amplia en `img-src` | Medio | `img-src 'self' data: https:` existe porque el administrador puede usar imágenes externas `https://`. Ambas capas lo validan: `ProductValidator` y `product-validators.js`. Una imagen no ejecuta código; el riesgo es de privacidad: el sitio externo ve la visita. | **Riesgo aceptado.** Si se decide guardar solo imágenes propias, basta con dejar `img-src 'self' data:`. |
| Sitio solo HTTP | Medio | El escaneo fue contra `http://localhost`. En Railway la app solo se sirve por HTTPS y envía HSTS. | **No aplica en producción**: el escaneo de Railway (sección 7) ya no lo reporta. |
| Fuga de información de Spring Actuator (`/actuator/health`) | Medio | Solo responde `{"status":"UP","groups":["liveness","readiness"]}`. Railway y Docker necesitan esa sonda sin credenciales. Métricas, entorno y demás endpoints exigen el token de monitoreo (ver [monitoreo.md](monitoreo.md)). | **Riesgo aceptado.** |
| Comentarios sospechosos, fuzzer de User-Agent, aplicación web moderna | Informativo | Son comentarios en inglés que contienen palabras como *from* o *user*, más respuestas idénticas para cualquier navegador. No exponen nada sensible. | **Sin acción.** |

## 5. Controles frente al OWASP Top 10 (2021)

| Riesgo | Control en OmniMelody | Evidencia |
|---|---|---|
| A01 Control de acceso | Cada consulta filtra por el usuario de la sesión. Las rutas `/api/admin/*` exigen `@CurrentAdmin`. | `CheckoutFlowApiTest.nadieVeElPedidoDeOtroCliente`, `AdminApiTest` |
| A02 Fallas criptográficas | Contraseñas con BCrypt. En la base solo se guarda el SHA-256 de los tokens de sesión y de recuperación. HTTPS y HSTS en producción. | `BCryptPasswordHasher`, `SessionTokensTest` |
| A03 Inyección | SQL siempre parametrizado (`NamedParameterJdbcTemplate`; las únicas consultas sin parámetros son fijas). Los fragmentos dinámicos son constantes del código. Salida HTML escapada. | Escaneo activo sin hallazgos de SQLi ni XSS reflejado |
| A04 Diseño inseguro | Mismo mensaje para usuario inexistente y contraseña incorrecta. La recuperación responde igual exista o no el correo. | `AuthServiceTest` |
| A05 Configuración insegura | Cabeceras de seguridad. Sin trazas ni mensajes internos en las respuestas (`include-stacktrace=never`). Actuator protegido. | `SecurityHeadersApiTest`, `ErrorHandlingApiTest` |
| A06 Componentes vulnerables | Spring Boot 4.1.1 y Java 21 al día. El frontend no tiene dependencias npm. | Procedimiento P8 en [mantenimiento.md](mantenimiento.md) |
| A07 Autenticación | Límite de intentos, sesión con vencimiento (8 h) y token de recuperación de un solo uso (30 min). | `AuthApiTest`, `AttemptLimiterTest` |
| A08 Integridad | Respaldos con checksum SHA-256. Ya no se cargan scripts ni estilos de terceros. | [mantenimiento.md](mantenimiento.md) |
| A09 Registro y monitoreo | Log JSON con `requestId`. Alertas de errores 5xx y errores en log en Prometheus; cada login fallido queda como `WARN` con la IP. | [monitoreo.md](monitoreo.md) |
| A10 SSRF | El servidor nunca descarga URLs que envíe el usuario; las imágenes externas las carga el navegador. | — |

## 6. Pruebas automatizadas de seguridad

Corren con `./mvnw test` y `npm test`, antes de cada commit:

| Prueba | Qué garantiza |
|---|---|
| `SecurityHeadersApiTest` (4) | CSP estricta y cabeceras en la página, en la API y en los errores; `no-store` en la API; sin HSTS en HTTP. |
| `SecurityHeadersFilterTest` (3) | HSTS en producción; el actuator no se guarda en caché; los archivos estáticos no reciben `no-store`. |
| `AttemptLimiterTest` (8) | Bloqueo al llegar al máximo, `Retry-After` correcto, desbloqueo al pasar la ventana, claves independientes y configuración inválida rechazada. |
| `AuthApiTest` (+3) | Bloqueo de cuenta tras 5 fallos aunque luego la contraseña sea correcta; un login correcto reinicia el contador; límite de recuperación por correo. |
| `AuthServiceTest` (+1) | Alternar usuario y correo de la misma cuenta no da intentos extra. |
| `ErrorHandlingApiTest` (2) | Un método no permitido responde 405 con `Allow`; un formato no soportado, 415. |
| `tests/ui/learn-course.test.js` (2) | El HTML generado no usa estilos en línea, que la CSP bloquearía. |

Totales: backend **138** pruebas y frontend **264**, todas en verde.

## 7. Escaneo en producción (Railway)

El 30/11/2026 se escaneó la tienda publicada: <https://utp-integrador-software-production.up.railway.app>. Reporte: [seguridad/zap/reportes/railway.html](../seguridad/zap/reportes/railway.html).

```bash
bash seguridad/zap/escanear.sh railway https://utp-integrador-software-production.up.railway.app pasivo
```

**Es un escaneo pasivo.** El modo `pasivo` del script quita del plan:
- las peticiones que escriben datos (POST y PUT);
- el AJAX spider, que pulsa botones;
- el escaneo activo.

Así ZAP recorre el sitio y analiza las respuestas, pero no ataca ni deja datos de prueba en la cuenta demo de producción. Los ataques ya se probaron contra la misma imagen Docker en local (secciones 3 y 4).

| Alerta | Riesgo | Resultado |
|---|---|---|
| CSP: directiva amplia (`img-src https:`) | Medio | El mismo riesgo aceptado de la sección 4. |
| Aplicación web moderna | Informativo | Sin acción. |
| Revisar las directivas de Cache-control | Informativo | Los archivos estáticos usan `no-cache`, que obliga a revalidar sin prohibir la caché. Es intencional: así no se mezclan módulos de dos despliegues. |

**Lo que confirma este escaneo:**
- **Desaparece "Sitio solo HTTP".** Railway sirve todo por HTTPS.
- **HSTS llega en producción:** `Strict-Transport-Security: max-age=31536000; includeSubDomains`. ZAP no reporta que falte.
- **Las demás cabeceras** (CSP, X-Frame-Options, nosniff) están presentes en todas las respuestas.

**Pendiente:**
- Revisar el reporte de [securityheaders.com](https://securityheaders.com) para el dominio de Railway.
- Repetir el escaneo después de cada cambio grande en la API, agregando las rutas nuevas a la sección `requestor` del plan.
