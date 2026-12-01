# OmniMelody

Tienda web que reúne en un solo lugar la venta de **instrumentos musicales** y de **recursos para aprender música**: partituras, guías en PDF y cursos audiovisuales.

Proyecto Integrador — Grupo 4, Ingeniería de Sistemas e Informática, Universidad Tecnológica del Perú (2026). Autor: Adrian Cuevas Capistrano.

**Tienda publicada:** <https://utp-integrador-software-production.up.railway.app>.

> **Proyecto académico.** La pasarela de pagos y el courier son simulados, y los comprobantes no se envían a la SUNAT. El resto funciona de verdad: base de datos MySQL, transacciones, sesiones, correos por Brevo, monitoreo y respaldos.

## Contenido

- [Cómo está hecho](#cómo-está-hecho)
- [Ejecutarlo en local](#ejecutarlo-en-local)
- [Cuentas y datos de prueba](#cuentas-y-datos-de-prueba)
- [Pruebas](#pruebas)
- [Despliegue en Railway](#despliegue-en-railway)
- [Monitoreo, mantenimiento y seguridad](#monitoreo-mantenimiento-y-seguridad)
- [Estructura del repositorio](#estructura-del-repositorio)
- [Créditos](#créditos)

## Cómo está hecho

| Capa | Tecnología |
|---|---|
| Frontend | SPA en HTML, CSS y JavaScript con módulos nativos, sin framework ni compilación |
| Backend | Spring Boot 4.1 sobre Java 21, empaquetado con Maven como jar ejecutable |
| Datos | MySQL 8.4, con JdbcTemplate y consultas parametrizadas; esquema versionado con Flyway |
| Correo | SMTP de Brevo |
| Monitoreo | Spring Boot Actuator, Micrometer, Prometheus 3.5 y Grafana 12.1 |
| Despliegue | Docker (imagen en dos etapas) y Railway |

El backend sigue el flujo **controlador → servicio → repositorio**. Cada módulo (`auth`, `catalog`, `cart`, `order`, `payment`, `download`, `admin`…) tiene esas tres piezas. Las reglas de cálculo (precios con IGV, costo de envío, validación de pagos) son funciones puras, sin dependencias de Spring, y se prueban por separado.

El jar incluye el frontend: la misma aplicación sirve la página y la API `/api`. Si la página se abre sin backend, por ejemplo con `npm start`, el frontend funciona como **demo sin servidor** y guarda los datos en el navegador.

Cubre los 28 requerimientos funcionales del documento del proyecto:

- registro, inicio de sesión y recuperación de contraseña por correo;
- perfil y direcciones;
- catálogo con búsqueda y filtros;
- carrito y checkout transaccional con IGV y costo de envío;
- pasarela de pagos simulada y comprobante electrónico (boleta o factura);
- buzón de notificaciones;
- seguimiento de pedidos;
- descargas digitales protegidas y cursos;
- reseñas;
- panel de administración: productos, categorías, pedidos, transferencias y envíos.

## Ejecutarlo en local

Requisitos: **Docker Desktop** (con Compose v2) y **Git**. Para correr las pruebas también necesitas **Java 21** y **Node.js 20** o superior.

1. Clona el repositorio:

   ```bash
   git clone https://github.com/adrian007mil/UTP-INTEGRADOR-SOFTWARE.git
   cd UTP-INTEGRADOR-SOFTWARE
   ```

2. Copia `.env.example` como `.env` y cambia las contraseñas (`DB_PASSWORD`, `MYSQL_ROOT_PASSWORD`). El archivo `.env` nunca se sube a Git.

3. Levanta MySQL y la aplicación:

   ```bash
   docker compose --profile app up -d --build
   ```

   Al arrancar, Flyway crea las tablas y carga el catálogo y las cuentas de demostración.

4. Abre <http://localhost:8080>.

Los perfiles de `docker-compose.yml` se pueden combinar:

| Perfil | Levanta | Puertos |
|---|---|---|
| *(ninguno)* | Solo MySQL, para correr el backend desde el IDE | 3306 |
| `app` | MySQL y la aplicación | 8080 |
| `monitoreo` | Prometheus y Grafana | 9090, 3000 |
| `mantenimiento` | Contenedor de respaldos con cron | — |

**Backend desde el IDE o la terminal:** con solo MySQL levantado (`docker compose up -d`), ejecuta:

```bash
cd backend
./mvnw spring-boot:run
```

Usa el perfil `dev`, que trae credenciales locales de ejemplo.

**Correo:** con `MAIL_ENABLED=false`, valor por defecto, los correos no se envían: solo se registran en el log. Para enviarlos de verdad, completa las variables `MAIL_*` con los datos SMTP de Brevo y un remitente verificado. En local se usa SMTP (`MAIL_TRANSPORT=smtp`, con `MAIL_HOST`, `MAIL_PORT`, `MAIL_USER` y `MAIL_PASSWORD`). En Railway se usa la API (`MAIL_TRANSPORT=api` y `MAIL_API_KEY`), porque el hosting bloquea los puertos SMTP.

## Cuentas y datos de prueba

| Para | Usuario | Contraseña |
|---|---|---|
| Cliente | `cliente.demo` | `Demo2026!` |
| Administrador | `admin` | `Admin2026!` |

**Tarjetas de la pasarela simulada:** cualquier vencimiento futuro (por ejemplo `12/28`) y cualquier CVV de 3 dígitos.

| Número | Resultado |
|---|---|
| `4111 1111 1111 1111` | Aprobada |
| `4000 0000 0000 0002` | Rechazada por fondos insuficientes |
| `4000 0000 0000 0069` | Rechazada por tarjeta vencida |

**Yape o Plin:** cualquier celular que empiece con 9 y el código de aprobación `123456`.

**Transferencia bancaria:** el pedido queda *pendiente de pago* hasta que el administrador confirma el abono. Si no se confirma en 48 horas, se cancela solo.

**Envío:** S/ 0 si el pedido es solo digital, S/ 15 a Lima y Callao, y S/ 25 al resto del país. Los precios ya incluyen el IGV.

> **Límite de intentos:** 5 inicios de sesión fallidos por cuenta, o 20 desde la misma IP, bloquean el acceso durante 15 minutos (HTTP 429). Tenlo en cuenta al hacer demostraciones.

## Pruebas

```bash
cd backend && ./mvnw test    # 138 pruebas: JUnit 5, Mockito, MockMvc y H2 en modo MySQL
cd .. && npm test            # 264 pruebas del frontend con el ejecutor nativo de Node
```

Las pruebas de integración del backend usan H2. Flyway le aplica las mismas migraciones que a MySQL. El escaneo de seguridad con OWASP ZAP se describe en [docs/seguridad.md](docs/seguridad.md).

## Despliegue en Railway

1. Crea un proyecto en Railway desde este repositorio. [railway.json](railway.json) indica que se construya con el [Dockerfile](Dockerfile):
   - el healthcheck es `/actuator/health/readiness`;
   - si la app falla, Railway la reinicia sola.
2. Agrega una base de datos **MySQL** al proyecto.
3. Define las variables del servicio:

   | Variable | Uso |
   |---|---|
   | `DB_URL`, `DB_USER`, `DB_PASSWORD` | Conexión a MySQL. `DB_URL` debe tener el formato `jdbc:mysql://host:puerto/base` |
   | `APP_BASE_URL` | URL pública de la tienda; la usan los enlaces de los correos |
   | `MAIL_ENABLED`, `MAIL_FROM` | Activa el correo y define el remitente verificado en Brevo |
   | `MAIL_TRANSPORT=api`, `MAIL_API_KEY` | Envío por la API HTTPS de Brevo (clave `xkeysib-…`). Railway bloquea el SMTP saliente, así que en producción se usa la API |
   | `MONITORING_TOKEN` | Token para leer `/actuator/prometheus`. Obligatorio en producción, mínimo 16 caracteres |
   | `CORS_ALLOWED_ORIGINS` | Opcional: dominios permitidos si el frontend se publica aparte |

4. Opcional: agrega, **dentro del mismo proyecto**, un segundo servicio desde la carpeta `mantenimiento/`, con un volumen montado en `/backups`, para los respaldos automáticos. Los pasos están en [docs/mantenimiento.md](docs/mantenimiento.md), sección 6.

La imagen arranca con el perfil `prod`. Ese perfil activa los logs en JSON y la cabecera HSTS. Si falta una variable obligatoria, la aplicación no arranca y el log dice cuál es.

## Monitoreo, mantenimiento y seguridad

| Tema | Documento | Qué incluye |
|---|---|---|
| Monitoreo | [docs/monitoreo.md](docs/monitoreo.md) | Logs estructurados con `requestId`, métricas técnicas y de negocio, 13 alertas de Prometheus y el tablero de Grafana |
| Mantenimiento | [docs/mantenimiento.md](docs/mantenimiento.md) | Respaldos diarios verificados, limpiezas programadas, bitácora y procedimientos P1 a P10 |
| Seguridad | [docs/seguridad.md](docs/seguridad.md) | Escaneo OWASP ZAP antes y después de las correcciones (13 → 8 alertas), cabeceras de seguridad, límite de intentos y tabla del OWASP Top 10 |
| Arquitectura | [docs/arquitectura.md](docs/arquitectura.md) | Diagrama y explicación sencilla de dónde vive cada parte: Railway, GitHub, Brevo y la computadora local |
| Uso de la tienda | [docs/manual-usuario.md](docs/manual-usuario.md) | Manual para clientes y administradores: cuenta, compra, pagos, pedidos, descargas, panel de administración y preguntas frecuentes |
| Casos de prueba | [docs/casos-de-prueba.md](docs/casos-de-prueba.md) | 20 casos funcionales con datos, resultado esperado y obtenido (20/20 aprobados), y matriz de trazabilidad con los RF |
| Sustentación | [docs/guia-presentacion.md](docs/guia-presentacion.md) | Guion de la demo, preparación de datos, preguntas probables y plan B |

Grafana queda en <http://localhost:3000> y Prometheus en <http://localhost:9090> con `docker compose --profile monitoreo up -d`.

## Estructura del repositorio

```
backend/          Aplicación Spring Boot (pom.xml, ./mvnw)
  src/main/java/pe/edu/utp/omnimelody/   un paquete por módulo
  src/main/resources/db/                 migraciones de Flyway y eventos de MySQL
  src/test/                              pruebas del backend
index.html, src/, assets/   Frontend (SPA)
tests/            Pruebas del frontend
monitoring/       Configuración de Prometheus y Grafana
mantenimiento/    Contenedor de respaldos (cron y scripts)
seguridad/zap/    Plan de OWASP ZAP, script de escaneo y reportes
docs/             Planes de monitoreo y mantenimiento, y reporte de seguridad
tools/serve.js    Servidor estático para la demo sin backend (npm start)
```

## Créditos

**Tipografías:** DM Sans y Manrope, con licencia SIL Open Font License 1.1. Se sirven desde `assets/fonts`.

**Fotografías:** provienen de Wikimedia Commons y se usan según sus licencias. Son referencias visuales y no muestran necesariamente el producto exacto en venta.

- **Guitarra acústica:** Massimo Giuliani, dominio público.
- **Guitarra eléctrica:** Swerver15, dominio público.
- **Bajo:** Ziongarage, CC0.
- **Teclado:** Scott Detwiler, CC BY-SA 3.0.
- **Ukelele:** Naithik Shetty, CC0.
- **Cajón:** SLevinR, CC BY 3.0.
- **Flauta dulce:** Ikal-balam, CC BY-SA 4.0.
- **Micrófono:** Zzubnik, dominio público.

En la tienda, cada foto enlaza a su página de origen.
