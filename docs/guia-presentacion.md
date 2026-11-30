# Guía para la presentación de OmniMelody

Guía de apoyo para exponer el proyecto al profesor. Indica qué mostrar, en qué orden, qué decir y qué hacer si algo falla.

**Tienda publicada:** <https://utp-integrador-software-production.up.railway.app>

La presentación usa **dos lugares**:

- **La tienda en Railway**, para todo el recorrido funcional.
- **Tu laptop con Docker**, para Grafana, Prometheus, los respaldos y los reportes de ZAP.
  - Prometheus lee las métricas de Railway, así que el tablero muestra en vivo lo que haces en la tienda.
  - Si Railway falla, la laptop sirve también de plan B (sección 7).

---

## 1. Antes de la presentación

### Una semana antes
- [ ] Revisa que en Railway estén todas las variables: `DB_*`, `APP_BASE_URL`, `MAIL_*` y `MONITORING_TOKEN`.
- [ ] Revisa que lleguen los correos. Haz una compra de prueba y confirma que el correo llega con el comprobante en PDF.
- [ ] Revisa que Prometheus lea las métricas de Railway: en <http://localhost:9090/targets>, el objetivo `omnimelody-produccion` debe estar **UP**.
  - Ya está configurado en `monitoring/prometheus/objetivos/produccion.json`, que no se sube a Git.
  - Si aparece **DOWN**, revisa que el `MONITORING_TOKEN` de tu `.env` sea el mismo que en Railway.
- [ ] Haz el recorrido completo de esta guía una vez, en la computadora y el navegador donde vas a presentar.

### El día anterior: preparar los datos

Al empezar, la base de datos solo tiene el catálogo y las dos cuentas: **`cliente.demo` no tiene pedidos ni direcciones**. Para tener historial que mostrar, deja estos datos listos:

1. **Como `cliente.demo`:**
   1. Entra a **Mi cuenta → Direcciones** y agrega la dirección **«Casa»**: Lima, Lima, Miraflores, Av. Larco 123.
   2. Compra con la tarjeta `4111 1111 1111 1111` la **Guía práctica de guitarra**, el curso **Tu primera canción en guitarra** y la **Flauta dulce soprano**.
   3. Con eso ya hay un pedido pagado, descargas, un curso comprado y un envío en *Procesando*.
2. **Como `admin`:** no toques ese pedido. Lo vas a avanzar en vivo.
3. **No hagas la compra por transferencia el día anterior.** Si nadie la confirma en 48 horas se cancela sola. Esa compra se hace en vivo (parte 6).

### Diez minutos antes
- [ ] En la laptop, levanta el monitoreo y los respaldos:

  ```bash
  docker compose --profile monitoreo --profile mantenimiento up -d
  ```

- [ ] Deja abiertas estas pestañas, en este orden:
  1. La tienda en Railway.
  2. Grafana, en <http://localhost:3000>, con el tablero **«OmniMelody · Salud y rendimiento»**.
  3. Prometheus, en <http://localhost:9090/alerts>.
  4. El panel del proyecto en Railway.
  5. `seguridad/zap/reportes/antes.html` y `despues.html`.
- [ ] Deja una terminal abierta en la carpeta `omnimelody`.
- [ ] Revisa que el tablero de Grafana esté en verde.
- [ ] Ten internet estable: los videos de los cursos vienen de YouTube.
- [ ] Deja el zoom del navegador al 100 % y cierra las demás pestañas.

> **No pulses «Restablecer datos de demo».** Con servidor, ese botón solo funciona en la demo sin backend y responde *«Con servidor no hay datos de demo que restablecer»*. Los datos viven en MySQL. Para volver a empezar, mira la sección 7.

---

## 2. Datos que vas a necesitar

| Para | Usuario | Contraseña |
|---|---|---|
| Cliente | `cliente.demo` | `Demo2026!` |
| Administrador | `admin` | `Admin2026!` |

En la pantalla de inicio de sesión, los botones **«Usar»** rellenan estas cuentas automáticamente.

**Tarjetas de la pasarela simulada:** usa vencimiento `12/28` y CVV `123`.

| Número | Resultado |
|---|---|
| `4111 1111 1111 1111` | Aprobada |
| `4000 0000 0000 0002` | Rechazada: fondos insuficientes |
| `4000 0000 0000 0069` | Rechazada: tarjeta vencida |

**Yape o Plin:** celular `987654321` y código de aprobación `123456`.

**Cuenta nueva para la demo de registro:**
- Usa **un correo tuyo real**: el correo de bienvenida y el de recuperación tienen que llegarte para mostrarlos.
- DNI, correo y usuario no se pueden repetir. Si ya ensayaste con estos datos, cambia los tres.

| Campo | Valor |
|---|---|
| Nombres | Carla |
| Apellidos | Ramos Soto |
| DNI | `45678912` |
| Correo | tu correo personal |
| Usuario | `carla.ramos` |
| Contraseña | `Musica2026` |

---

## 3. Orden sugerido (unos 20 minutos)

| # | Parte | Tiempo | Criterio de la rúbrica |
|---|---|---|---|
| 1 | Problema y propuesta | 1 min | — |
| 2 | Inicio y catálogo | 1,5 min | Construcción |
| 3 | Registro e inicio de sesión | 2 min | Construcción |
| 4 | Carrito y checkout: pago rechazado y aprobado | 3 min | Construcción |
| 5 | Comprobante, correo, pedidos, descargas y reseña | 2 min | Construcción |
| 6 | Administración y transferencia | 2,5 min | Construcción |
| 7 | Arquitectura y despliegue en Railway | 2 min | Despliegue Java Maven |
| 8 | Monitoreo | 2,5 min | Monitoreo |
| 9 | Mantenimiento | 2 min | Mantenimiento |
| 10 | Pruebas y seguridad | 1,5 min | Pruebas y seguridad |

**Si te dan menos tiempo:** acorta las partes 2, 3 y 5. **No recortes las partes 8 y 9**: monitoreo y mantenimiento valen 5 puntos cada uno.

---

## 4. Guion paso a paso

Cada paso dice **qué haces**, **qué decir** y **qué requisito funcional (RF) cubre**.

### Parte 1 — Problema y propuesta
**Qué decir:** «Hoy, quien quiere aprender música compra el instrumento en una tienda, busca partituras en otra plataforma y tutoriales en otra. OmniMelody reúne todo en un solo lugar: instrumentos, partituras y cursos audiovisuales.»

### Parte 2 — Inicio y catálogo (RF-06 a RF-11)
1. Muestra la **página de inicio**: los destacados y las categorías.
2. Entra a **Explorar catálogo**. Señala los tres bloques: *Instrumentos*, *Partituras y documentos* y *Material audiovisual* (RF-06 a RF-08).
3. Escribe **«yamaha»** en el buscador (RF-09).
4. Abre **Filtros**, elige *Cuerdas* y baja el precio máximo (RF-10).
5. Abre la **Guitarra acústica Sienna**: galería, precio con IGV incluido, stock y descripción (RF-11).

**Qué decir:** «La búsqueda y los filtros los resuelve el servidor, con consultas parametrizadas a MySQL.»

### Parte 3 — Registro e inicio de sesión (RF-01 a RF-03)
1. Pulsa **Ingresar** y luego **Crear cuenta**.
2. Llena el formulario con los datos de la sección 2, pero escribe el **DNI con 7 dígitos**. Aparece *«El DNI debe tener 8 dígitos»*.
3. Corrige el DNI y envía. La cuenta se crea y la sesión queda iniciada.
4. Cierra sesión. Pulsa **¿Olvidaste tu contraseña?** y escribe tu correo.
5. Muestra en tu celular el correo que llega desde Brevo, con el enlace válido por 30 minutos. Puedes completar el cambio: es tu cuenta nueva.
6. Vuelve a **Ingresar** y entra como `cliente.demo` con **«Usar»**.

**Qué decir:**
- «El servidor valida otra vez todo lo que valida el navegador. Las contraseñas se guardan con BCrypt.»
- «Los tokens de sesión y de recuperación solo se guardan como hash SHA-256.»
- «La recuperación responde lo mismo exista o no el correo, para no revelar quién está registrado.»

> No cambies la contraseña de `cliente.demo`: la necesitas durante toda la demo.

### Parte 4 — Carrito y checkout (RF-12 a RF-19)
1. Agrega la **Guitarra acústica Sienna** y **Partituras: clásicos del piano** (digital).
2. Abre **Mi carrito**. Sube la cantidad de la guitarra con **＋** hasta el límite del stock; el botón se desactiva. Vuelve a **1**.
3. Agrega la **Guía práctica de guitarra**. Aparece *«Ya tienes este producto»*, porque se compró el día anterior.
4. Pulsa **Continuar con la compra**.
   - **1 · Entrega:** elige la dirección *Casa* (Lima). El envío es **S/ 15**.
   - *Opcional:* agrega una dirección en Cusco y muestra que el envío pasa a **S/ 25**.
5. **2 · Pago:** elige *Tarjeta*, escribe `4000 0000 0000 0002`, `12/28` y `123`, y pulsa **Pagar ahora**. Aparece **«Pago rechazado: Fondos insuficientes»**.
6. Cambia el número a `4111 1111 1111 1111` y paga de nuevo. Llegas a la confirmación.

**Qué decir:**
- «El checkout es **una sola transacción de base de datos**: bloquea el carrito y el inventario con `SELECT … FOR UPDATE`, verifica el stock y el total, cobra, registra el pedido, descuenta el stock y emite el comprobante.»
- «Si el pago se rechaza, se hace ROLLBACK: no queda ni pedido ni pago, y el stock no se toca.»
- «Por eso dos clientes no pueden comprar la última unidad al mismo tiempo.»
- «Los precios ya incluyen el IGV; el sistema separa la base imponible dividiendo entre 1.18.»

### Parte 5 — Comprobante, correo, pedidos, descargas y reseña (RF-05, RF-20 a RF-24)
1. En la confirmación, pulsa **Ver comprobante**: boleta con serie **B001** y número correlativo (RF-20).
2. Muestra el **Buzón** de la tienda y el **correo** que llegó con el comprobante en PDF adjunto (RF-21).
   - El correo de `cliente.demo` es ficticio y no llega a ninguna bandeja.
   - Si el profesor quiere verlo, repite una compra corta con tu cuenta nueva.
3. Ve a **Mis pedidos** y abre el pedido del día anterior: estado *Procesando* (RF-05, RF-23).
4. Ve a **Mis descargas** y descarga la **Guía práctica de guitarra** (RF-22).
5. Ve a **Aprende** y abre **Tu primera canción en guitarra**. Marca 2 capítulos y la barra de progreso avanza.
6. Abre un curso no comprado: muestra la vista previa con el temario bloqueado (RF-08).
7. En la ficha de la **Guitarra acústica Sienna**, publica una reseña de 5 estrellas (RF-24).

**Qué decir:**
- «Los archivos no están en una carpeta pública. El servidor comprueba que el pedido sea tuyo y esté pagado antes de entregar el PDF, y registra cada descarga.»
- «Solo se puede reseñar lo que se compró y pagó, y una vez por producto.»

### Parte 6 — Administración y transferencia (RF-25 a RF-28)
1. Como `cliente.demo`, compra **Partituras: música peruana para guitarra** con **Transferencia bancaria**. El pedido queda *Pendiente de pago* y la página muestra los datos bancarios.
2. Cierra sesión y entra como **`admin`**.
3. **Panel:**
   - ventas, ticket promedio, pedidos pendientes y alertas de stock bajo (ukelele, micrófono y bajo) (RF-27);
   - pulsa **Descargar reporte**: es un **Excel** generado en el servidor (RF-28).
4. **Pedidos:**
   - pulsa **Confirmar transferencia** en el pedido de la partitura;
   - en el pedido de la flauta pulsa **Marcar enviado**: se asigna un código de seguimiento «OM» de 10 dígitos y el cliente recibe el aviso (RF-23).
5. **Productos:**
   - crea uno sencillo y muestra que aparece en el catálogo;
   - intenta eliminar la guitarra: *«Este producto tiene ventas; deshabilítalo en su lugar»* (RF-25).
6. **Categorías:** crea «Accesorios» (RF-26).
7. **Usuarios:** muestra que se puede activar o desactivar una cuenta.

**Qué decir:** «Las rutas `/api/admin` exigen la sesión de un administrador: un cliente recibe 403 aunque conozca la dirección.»

### Parte 7 — Arquitectura y despliegue (Despliegue Java Maven)
1. Muestra la estructura de `backend/src/main/java/pe/edu/utp/omnimelody`: un paquete por módulo, cada uno con controlador, servicio y repositorio.
2. En el panel de Railway, muestra el último **deployment**, sus logs de construcción y el healthcheck en verde. **No abras la pestaña Variables en pantalla**: tiene las contraseñas.

**Qué decir:**
- «El backend es **Spring Boot 4.1 con Java 21**. Maven lo empaqueta en un **jar ejecutable** que incluye el frontend, así que una sola aplicación sirve la página y la API.»
- «El Dockerfile tiene dos etapas: la primera compila con Maven y la segunda solo lleva el JRE y el jar, y corre con un usuario sin privilegios.»
- «Railway construye la imagen en cada despliegue y no publica la versión nueva hasta que `/actuator/health/readiness` responde.»
- «Flyway crea y actualiza las tablas al arrancar, con migraciones versionadas.»
- «Las credenciales vienen de variables de entorno. Si falta una obligatoria, la aplicación no arranca.»

### Parte 8 — Monitoreo
1. **Grafana:** recorre las filas del tablero:
   - *Salud del servicio*;
   - *Tráfico*, donde aparecen las peticiones que acabas de hacer;
   - *Negocio*, con los pedidos y el pago rechazado de la parte 4;
   - *JVM y base de datos*;
   - *Mantenimiento*.
2. **Prometheus → Alerts:** muestra las **13 reglas** de alerta, por ejemplo `AplicacionCaida`, `LatenciaAlta`, `PagosRechazadosAltos` y `RespaldoAtrasado`.
3. **Logs:** en Railway, abre los logs de la app y filtra por un `requestId`. Se ve todo lo que pasó en una sola petición, en JSON.

**Qué decir:**
- «Hay tres fuentes: logs estructurados, métricas y alertas.»
- «Además de las métricas técnicas, medimos el negocio: pagos aprobados y rechazados, correos fallidos, stock bajo y antigüedad del último respaldo.»
- «Los objetivos son disponibilidad de 99 %, latencia p95 menor a 1 segundo y menos de 1 % de errores 5xx. Cada uno tiene su alerta.»
- «Las métricas están protegidas con un token: sin él, `/actuator/prometheus` responde 401.»

### Parte 9 — Mantenimiento
1. En la terminal, haz un respaldo en vivo y muestra los archivos:

   ```bash
   docker compose exec backup /opt/omnimelody/backup.sh
   docker compose exec backup ls -lh /backups/diarios
   ```

2. Muestra la fila *Mantenimiento* de Grafana: último respaldo, tareas ejecutadas y fallidas.
3. Abre `docs/mantenimiento.md` en la tabla de tareas automatizadas y en la lista de procedimientos P1 a P10.

**Qué decir:**
- «El respaldo es diario a las 2:00, comprimido y con checksum SHA-256. Se guardan 7 diarios y 4 semanales.»
- «Cada domingo un script restaura el último respaldo en una base temporal y compara las tablas, para comprobar que sirve.»
- «Perderíamos como máximo un día de datos, el RPO, y volvemos a operar en menos de 15 minutos, el RTO.»
- «Las tareas de limpieza corren solas: sesiones vencidas cada hora, transferencias impagas cada 30 minutos y eventos de MySQL para el buzón, las alertas y la bitácora.»
- «Cada ejecución queda en la tabla `registro_mantenimiento` y en las métricas.»

### Parte 10 — Pruebas y seguridad
1. En la terminal, ejecuta `npm test` (tarda segundos) y menciona las **131 pruebas del backend** con `./mvnw test`. Esas tardan más: córrelas antes y deja el resultado en pantalla.
2. Abre `antes.html` y `despues.html` de ZAP: **13 alertas antes y 8 después**.
3. En el navegador, pulsa F12 → **Red** → cualquier petición → cabeceras de respuesta. Muestra `Content-Security-Policy`, `X-Frame-Options` y `Strict-Transport-Security`.

**Qué decir:**
- «Las pruebas se escribieron con TDD y corren antes de cada commit.»
- «ZAP encontró cabeceras de seguridad faltantes y errores 500 ante métodos no soportados. Los corregimos y volvimos a escanear con el mismo plan.»
- «Lo que queda está analizado en `docs/seguridad.md`: un falso positivo y riesgos aceptados.»
- «Además, el login bloquea 15 minutos tras 5 intentos fallidos por cuenta o 20 por IP.»

**Opcional:** intenta entrar 6 veces con el usuario inexistente `intruso` y cualquier contraseña. La sexta vez aparece *«Demasiados intentos…»*. No uses una cuenta real, porque quedaría bloqueada.

---

## 5. Preguntas que podría hacer el profesor

**¿Qué pasa si el pago falla a la mitad?**
Todo el checkout es una transacción. Si el pago se rechaza o algo falla, se hace ROLLBACK y no queda pedido, pago ni descuento de stock a medias. Lo prueba `CheckoutFlowApiTest`.

**¿Y si dos personas compran la última unidad al mismo tiempo?**
La segunda espera, porque `SELECT … FOR UPDATE` bloquea la fila de inventario. Cuando le toca, ve que ya no hay stock y recibe el error, sin cobro.

**¿Qué pasa si cambio el precio mientras alguien paga?**
El servidor compara el total que vio el cliente con el actual. Si cambió, no cobra y pide revisar el resumen.

**¿Y si Brevo no responde?**
El correo se envía después de confirmar la compra y en segundo plano, así que el pedido se registra igual. El fallo queda en la métrica de correos y dispara la alerta `CorreosFallando`.

**¿Por qué JdbcTemplate y no JPA/Hibernate?**
El modelo de datos ya estaba definido en el documento y el checkout necesita bloqueos y consultas exactas. Con SQL parametrizado se ve y se controla cada consulta. Los repositorios aíslan esa decisión: los servicios no dependen de ella.

**¿Se cobra de verdad?**
No. La pasarela es una simulación con tarjetas de prueba, como el modo *sandbox* de las pasarelas reales. Está detrás de la interfaz `PaymentGateway`, que permite cambiarla por Culqi o Niubiz sin tocar el checkout.

**¿Los comprobantes son válidos ante la SUNAT?**
No. Tienen serie y numeración correlativa, pero para validarlos se necesita un operador de servicios electrónicos (OSE). Está en las recomendaciones.

**¿Cómo sabrían que la tienda se cayó?**
Railway reinicia la app si falla el healthcheck. Prometheus dispara `AplicacionCaida` si deja de responder más de un minuto, y Grafana lo muestra en rojo.

**¿Cómo restauran un respaldo?**
Con el procedimiento P2 de `docs/mantenimiento.md`. Primero se respalda la base actual por seguridad y luego se ejecuta `restore.sh` con el archivo elegido. En la prueba local tomó 5 segundos.

**¿Es seguro?**
Para un proyecto académico, sí:
- contraseñas con BCrypt;
- SQL siempre parametrizado;
- cabeceras de seguridad con una CSP estricta;
- límite de intentos;
- HTTPS con HSTS;
- control de acceso por usuario y por rol, verificado con ZAP y con pruebas automatizadas.

Para una tienda real faltaría una pasarela real, una auditoría externa y copias de los respaldos fuera de Railway.

**¿Se adapta al celular?**
Sí. Achica la ventana del navegador o abre el enlace en tu celular.

---

## 6. Requisitos funcionales y dónde mostrarlos

| RF | Qué es | Dónde se muestra |
|---|---|---|
| RF-01 a RF-03 | Registro, inicio de sesión y recuperación | Parte 3 |
| RF-04 | Perfil y direcciones | Menú → Mi cuenta (preparación) |
| RF-05 | Historial de pedidos | Parte 5 |
| RF-06 a RF-11 | Catálogos, búsqueda, filtros y ficha | Parte 2 |
| RF-12 a RF-15 | Carrito, subtotal, IGV y total | Parte 4 |
| RF-16, RF-17 | Direcciones y costo de envío | Parte 4 |
| RF-18, RF-19 | Métodos de pago y pasarela | Partes 4 y 6 |
| RF-20, RF-21 | Comprobante y correo de confirmación | Parte 5 |
| RF-22 | Descargas | Parte 5 |
| RF-23 | Seguimiento del pedido | Partes 5 y 6 |
| RF-24 | Reseñas | Parte 5 |
| RF-25 a RF-28 | Productos, categorías, stock, panel y reportes | Parte 6 |

---

## 7. Si algo falla

| Problema | Qué hacer |
|---|---|
| Railway no carga | Plan B: en la laptop, `docker compose --profile app up -d` y abre <http://localhost:8080>. Prepara los datos de la sección 1 también ahí. |
| No llega el correo | Muestra el **Buzón** de la tienda y sigue. Después revisa en Railway que `MAIL_ENABLED=true` y que el remitente esté verificado en Brevo. |
| *«Demasiados intentos…»* al iniciar sesión | Espera los minutos que indica el mensaje o usa la otra cuenta. Ocurre tras 5 fallos en la misma cuenta. |
| Grafana sin datos | Revisa `produccion.json` y el token, o usa la app local: Prometheus también la lee. |
| Ya no hay stock de un producto que necesitas | Entra como `admin` y súbelo en **Productos**. |
| No cargan los videos | Revisa la conexión. El resto de la tienda funciona igual. |
| La página se queda en blanco | Recarga con `Ctrl + F5`. |

**Volver a la base inicial, solo en la laptop.** Esto borra todos los pedidos y cuentas creados:

```bash
docker compose down
docker volume rm omnimelody_mysql-data
docker compose --profile app up -d
```

Flyway vuelve a crear las tablas y los datos iniciales. Después repite la preparación de la sección 1. **En Railway no borres la base**: si los datos se desordenan, crea lo que necesites con las cuentas existentes.
