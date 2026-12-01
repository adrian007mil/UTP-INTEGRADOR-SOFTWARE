# Arquitectura de OmniMelody

Este documento explica **dónde vive cada parte del sistema y cómo se comunican**. Está escrito para que se entienda sin saber informática; al final hay un apartado técnico.

**Tienda publicada:** <https://utp-integrador-software-production.up.railway.app>

---

## 1. La idea en una imagen

Una tienda física necesita un **local** donde atender, un **almacén** donde guardar la mercadería y los registros, y un **guardia** que saque copias de los registros importantes cada noche. OmniMelody tiene lo mismo, pero en internet:

| En una tienda física | En OmniMelody | Dónde está |
|---|---|---|
| El local: la vitrina y la caja | **La aplicación**: las páginas que ve el cliente y el "cerebro" que cobra, valida y registra | Railway |
| El almacén y el libro de registros | **La base de datos MySQL**: clientes, productos, pedidos, pagos y comprobantes | Railway |
| Las copias de seguridad del libro | **El servicio de respaldos**: una copia completa cada noche | Railway |
| El cartero | **Brevo**: envía los correos de confirmación y recuperación | Internet (servicio externo) |
| El cuaderno de planos del local | **GitHub**: el código fuente | Internet (servicio externo) |
| La cámara de vigilancia | **Prometheus y Grafana**: miden la salud de la tienda | La computadora de Adrian |

**Railway** es una empresa que alquila computadoras en internet ("servidores") que están encendidas las 24 horas. Es como alquilar un local en un centro comercial en lugar de atender desde la casa.

---

## 2. Diagrama

```mermaid
flowchart LR
    cliente["👤 Cliente o administrador<br/>(navegador o celular)"]

    subgraph railway["☁️ Railway (internet, 24 horas)"]
        app["🖥️ Aplicación OmniMelody<br/>páginas de la tienda + lógica del negocio<br/>(Spring Boot, Java 21)"]
        bd[("🗄️ Base de datos MySQL<br/>clientes, productos, pedidos,<br/>pagos, comprobantes")]
        respaldos["💾 Servicio de respaldos<br/>copia diaria 02:00"]
        volBd[("Disco de la base")]
        volResp[("Disco de respaldos<br/>7 diarios + 4 semanales")]
    end

    subgraph externos["🌐 Servicios externos"]
        brevo["✉️ Brevo<br/>envío de correos"]
        github["📦 GitHub<br/>código fuente"]
    end

    subgraph pc["💻 Computadora de Adrian"]
        prom["📈 Prometheus<br/>recoge métricas cada 15 s"]
        grafana["📊 Grafana<br/>tablero y alertas"]
        local["🧪 Copia de prueba<br/>(app + MySQL en Docker)"]
    end

    cliente -- "HTTPS (candado 🔒)" --> app
    app -- "lee y guarda datos<br/>(red privada)" --> bd
    bd --- volBd
    respaldos -- "copia la base cada noche" --> bd
    respaldos --- volResp
    app -- "correos por HTTPS" --> brevo
    brevo -- "correo" --> cliente
    github -- "cada cambio en main<br/>se publica solo" --> app
    prom -- "lee métricas con token" --> app
    grafana --> prom
```

La misma idea, en texto:

```
                         INTERNET
 Cliente (navegador) ──HTTPS──▶ ┌──────────────────── RAILWAY ─────────────────────┐
                                │  Aplicación  ──▶  Base de datos MySQL ◀── Respaldos │
                                │  (tienda)          (disco propio)       (disco propio)
                                └──────┬───────────────────▲──────────────────────────┘
                                       │ correos            │ publica el código
                                       ▼                    │
                                     Brevo               GitHub

 Computadora de Adrian:  Prometheus + Grafana ──(miran la salud)──▶ Aplicación en Railway
                         Copia de prueba en Docker (separada; no toca la tienda real)
```

---

## 3. Preguntas frecuentes sobre dónde está cada cosa

### ¿Railway tiene el backend y el frontend?
**Sí, los dos, en un solo servicio.**
- El **frontend** son las páginas que ve el cliente: el catálogo, el carrito y los botones.
- El **backend** es el "cerebro" que calcula precios, cobra, guarda pedidos y verifica permisos.

Los dos viajan empaquetados juntos en un solo archivo de Java, y Railway los ejecuta como una sola aplicación. Cuando alguien abre la tienda, la misma aplicación le entrega las páginas y responde a cada acción.

### ¿La información de la base de datos está en Railway?
**Sí. Toda la información real vive en la base MySQL de Railway:** clientes, contraseñas (cifradas), productos, stock, pedidos, pagos, comprobantes, envíos, reseñas y avisos del buzón.
- Esa base tiene su **propio disco** dentro de Railway, así que los datos no se pierden si la aplicación se reinicia o se actualiza.
- El **servicio de respaldos** saca una copia completa cada noche a las 02:00 (hora de Lima) y la guarda en **otro disco**. Conserva 7 copias diarias y 4 semanales.
- Los **PDF y cursos que se venden** viajan dentro de la aplicación, en una carpeta protegida: solo se entregan a quien los compró. Las **fotos de los productos** también van dentro de la aplicación.

### ¿Entonces no hay nada en la computadora local?
**La tienda real no depende de ninguna computadora personal.** Si la computadora de Adrian se apaga, la tienda sigue funcionando, vendiendo y guardando datos en Railway.

En la computadora de Adrian solo hay dos cosas, y ninguna es necesaria para que la tienda funcione:

| En la computadora | Para qué | Si se apaga… |
|---|---|---|
| **Prometheus y Grafana** | Mirar la salud de la tienda real: si está en línea, qué tan rápido responde, ventas, errores y respaldos | La tienda sigue funcionando; solo deja de verse el tablero |
| **Una copia de prueba** (aplicación + MySQL en Docker) | Probar cambios antes de publicarlos | No afecta nada: tiene su propia base, separada de la real |

Los datos de la copia de prueba **no** son los de la tienda real. Un pedido hecho en la copia local no aparece en Railway, y al revés.

### ¿Cómo llega un cambio del código a la tienda?
1. El código se guarda en **GitHub**.
2. Cuando un cambio entra en la rama `main`, **Railway lo detecta solo**, arma la aplicación nueva y la prueba.
3. Solo cuando la nueva versión responde bien, Railway reemplaza a la anterior. Así la tienda no se cae durante la actualización.

### ¿Qué pasa cuando un cliente compra?
1. El navegador del cliente envía la compra a la **aplicación**, por una conexión cifrada (HTTPS).
2. La aplicación revisa el stock y el precio, y pide la autorización del pago (simulada).
3. En **una sola operación**, guarda el pedido, el pago y el comprobante en **MySQL**, y descuenta el stock. Si algo falla, no se guarda nada a medias.
4. La aplicación le pide a **Brevo** que envíe el correo de confirmación con el comprobante en PDF.
5. **Prometheus** registra la venta, y **Grafana** la muestra en el tablero.

---

## 4. Seguridad de las conexiones

| Conexión | Cómo se protege |
|---|---|
| Cliente → aplicación | HTTPS obligatorio (el candado del navegador) y cabeceras de seguridad |
| Aplicación → base de datos | Red privada de Railway: la base **no** tiene acceso desde internet |
| Respaldos → base de datos | La misma red privada |
| Aplicación → Brevo | HTTPS con una clave que solo permite enviar correos |
| Prometheus → aplicación | HTTPS con un token: sin él, las métricas no se pueden leer |

Las contraseñas y claves nunca están en el código: se guardan como variables cifradas en Railway.

---

## 5. Detalle técnico

| Componente | Tecnología | Dónde | Configuración |
|---|---|---|---|
| Aplicación | Spring Boot 4.1, Java 21, jar ejecutable con el frontend (SPA en JavaScript) como recursos estáticos | Railway, servicio de la app | [Dockerfile](../Dockerfile), [railway.json](../railway.json); healthcheck `/actuator/health/readiness` |
| Base de datos | MySQL 8.4; esquema versionado con Flyway (V1 a V4) | Railway, servicio MySQL con volumen | Red privada `*.railway.internal` |
| Respaldos | Contenedor `mysql:8.4` con cron: mysqldump, checksum SHA-256 y rotación | Railway, servicio de respaldos con volumen en `/backups` | [mantenimiento/railway.json](../mantenimiento/railway.json) |
| Correo | API transaccional de Brevo por HTTPS (`MAIL_TRANSPORT=api`) | Externo | En local se usa SMTP |
| Monitoreo | Actuator y Micrometer en la app; Prometheus 3.5 y Grafana 12.1 | La computadora de Adrian (Docker) | [monitoreo.md](monitoreo.md) |
| Código | Git, con ramas `feat/*` → `v01` → `main` | GitHub | Railway despliega desde `main` |

Dentro de la aplicación, cada módulo sigue el flujo **controlador → servicio → repositorio**:
- el **controlador** recibe la petición y valida los datos;
- el **servicio** aplica las reglas del negocio;
- el **repositorio** habla con MySQL.

Los cálculos de precios, IGV y envío son funciones puras que no dependen de la base ni del framework. Por eso se prueban por separado.
