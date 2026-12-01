# Casos de prueba — OmniMelody

| | |
|---|---|
| **Producto** | OmniMelody, versión 1.0.0 |
| **Responsable** | Adrian Cuevas Capistrano |
| **Fecha de ejecución** | 01/12/2026 |
| **Resultado** | **20 de 20 casos aprobados** |

## 1. Objetivo y alcance

Este documento verifica que el sistema cumple los requisitos funcionales (RF) del documento del proyecto. Para cada caso indica qué se probó, con qué datos, qué se esperaba y qué se obtuvo. Cubre:
- la cuenta del cliente;
- el catálogo;
- el carrito y el checkout (precios, envío y pagos);
- las descargas protegidas;
- las reseñas;
- la administración;
- los controles de seguridad.

Complementa a las pruebas automatizadas (138 del backend y 264 del frontend) y al escaneo de seguridad de [seguridad.md](seguridad.md).

## 2. Entorno y método

- **Instancia probada:** aplicación local levantada con `docker compose --profile app up -d --build`.
  - Usa **la misma versión del código que está desplegada en Railway** (rama `main`) y el perfil `prod`, con MySQL 8.4.
  - El correo estuvo desactivado (`MAIL_ENABLED=false`), para no enviar mensajes a direcciones de prueba.
- **Por qué no se probó contra Railway:** los casos crean cuentas, pedidos y reseñas de prueba. Ejecutarlos en producción dejaría esos datos en la tienda real y en la cuenta de demostración.
- **Ejecución:** cada caso se ejecutó contra la API REST, que es la misma que usan las pantallas, con [pruebas/ejecutar_casos.py](../pruebas/ejecutar_casos.py). La columna **Pasos** describe la acción equivalente en la interfaz.
- **Datos:** cada caso crea su propio cliente, para no depender del estado de otro caso. Las tarjetas son las de prueba de la pasarela simulada.
- **Cómo repetirlo:**

  ```bash
  docker compose --profile app up -d --build
  python -X utf8 pruebas/ejecutar_casos.py http://localhost:8080 resultados.json
  ```

  El límite de intentos de inicio de sesión cuenta los fallos **por IP** durante 15 minutos (20 como máximo). Cada ejecución suma 7. Si se repite varias veces seguidas, conviene reiniciar la aplicación (`docker compose restart app`) antes de volver a correrlo.

## 3. Resumen

| Módulo | Casos | Aprobados |
|---|---|---|
| Cuenta y acceso (RF-01, RF-02) | CP-01 a CP-06 | 6 / 6 |
| Catálogo y carrito (RF-09, RF-10, RF-13) | CP-07, CP-08 | 2 / 2 |
| Precios y checkout (RF-15 a RF-20) | CP-09 a CP-11, CP-14 | 4 / 4 |
| Descargas protegidas (RF-22) | CP-12, CP-13 | 2 / 2 |
| Administración y seguimiento (RF-23, RF-25 a RF-28) | CP-15 a CP-17, CP-19 | 4 / 4 |
| Reseñas (RF-24) | CP-18 | 1 / 1 |
| Seguridad (RNF-03) | CP-20 | 1 / 1 |
| **Total** | **20** | **20 / 20** |

## 4. Casos de prueba

### Cuenta y acceso

| ID | RF | Caso | Pasos | Datos | Resultado esperado | Resultado obtenido | Estado |
|---|---|---|---|---|---|---|---|
| CP-01 | RF-01 | Registro con datos válidos | Ingresar → Crear cuenta → completar el formulario → Crear cuenta | DNI de 8 dígitos, correo y usuario nuevos, contraseña `Clave2026` | La cuenta se crea y la sesión queda iniciada | HTTP 201; cuenta creada y token de sesión emitido | ✅ Aprobado |
| CP-02 | RF-01 | Registro con DNI inválido | Igual que CP-01, con DNI de 7 dígitos | DNI `4567891` | Se rechaza e indica el error en el campo DNI | HTTP 400; campo dni: «El DNI debe tener 8 dígitos» | ✅ Aprobado |
| CP-03 | RF-01 | Registro con correo ya usado | Registrar una cuenta y otra con el mismo correo | Correo repetido, DNI y usuario distintos | Se rechaza por duplicado | HTTP 409; «Ya existe una cuenta con ese correo» | ✅ Aprobado |
| CP-04 | RF-02 | Inicio de sesión con usuario o con correo | Ingresar con el usuario; luego, con el correo | Credenciales correctas | Ambos inicios de sesión funcionan | HTTP 200 en ambos; se emite el token de sesión | ✅ Aprobado |
| CP-05 | RF-02 | Credenciales incorrectas sin revelar si el usuario existe | Ingresar con clave errónea a un usuario existente y a uno inexistente | Clave `Incorrecta1` | Se rechaza con el mismo mensaje en los dos casos | HTTP 401 y 401; mismo mensaje: «Usuario o contraseña incorrectos» | ✅ Aprobado |
| CP-06 | RF-02, RNF-03 | Bloqueo tras 5 intentos fallidos | 5 intentos con clave errónea; el 6.º con la clave correcta | Clave `Incorrecta1` y luego `Clave2026` | El 6.º intento se bloquea aunque la clave sea correcta, e indica el tiempo de espera | 5 × HTTP 401; 6.º: HTTP 429, `Retry-After` 899 s, «Demasiados intentos. Vuelve a intentarlo en 15 minutos» | ✅ Aprobado |

### Catálogo y carrito

| ID | RF | Caso | Pasos | Datos | Resultado esperado | Resultado obtenido | Estado |
|---|---|---|---|---|---|---|---|
| CP-07 | RF-09, RF-10 | Búsqueda y filtros | Tienda → buscar; luego Filtros → Categoría *Cuerdas* y precio máximo | Texto `yamaha`; categoría 1; precio máximo S/ 500 | Solo aparecen productos que cumplen la búsqueda y los filtros | «yamaha»: 2 resultados (Flauta dulce soprano y Bajo eléctrico de 4 cuerdas, ambos de marca Yamaha); Cuerdas ≤ S/ 500: 2 productos, todos dentro del límite | ✅ Aprobado |
| CP-08 | RF-13 | No se puede superar el stock | Mi carrito → subir la cantidad por encima del stock | Guitarra acústica Sienna, stock + 1 | Se rechaza e informa cuántas unidades quedan | Stock 5, se piden 6: HTTP 409, «Solo quedan 5 unidades» | ✅ Aprobado |

### Precios y checkout

| ID | RF | Caso | Pasos | Datos | Resultado esperado | Resultado obtenido | Estado |
|---|---|---|---|---|---|---|---|
| CP-09 | RF-15, RF-17 | IGV incluido y costo de envío por destino | Carrito → Continuar con la compra → ver el resumen con cada destino | Flauta (S/ 79) a Lima y a Cusco; Guía práctica (digital) a Cusco | Base + IGV = precio; envío S/ 15 a Lima, S/ 25 a provincias y S/ 0 si es solo digital | Base 66.95 + IGV 12.05 = 79.00; envío a Lima 15.00, a Cusco 25.00; solo digital: 0.00 | ✅ Aprobado |
| CP-10 | RF-19 | Pago rechazado: sin pedido ni descuento de stock | Pagar con la tarjeta de fondos insuficientes | Tarjeta `4000 0000 0000 0002` | Se muestra el motivo; no se crea el pedido y el stock no cambia | HTTP 402, motivo «Fondos insuficientes»; 0 pedidos; stock de la flauta sin cambios | ✅ Aprobado |
| CP-11 | RF-16, RF-18 a RF-20 | Compra aprobada con tarjeta | Carrito (flauta y guía) → dirección → Tarjeta → Boleta → Pagar ahora | Tarjeta `4111 1111 1111 1111` | Pedido PAGADO, boleta B001, stock descontado y carrito vacío | HTTP 201; pedido PAGADO; comprobante B001-00000008; stock de la flauta 8 → 7; carrito vacío | ✅ Aprobado |
| CP-14 | RF-18 | Compra por transferencia queda pendiente | Pagar con Transferencia bancaria | Partituras: música peruana para guitarra | Pedido PENDIENTE_PAGO, sin comprobante ni descarga habilitada | HTTP 201; pedido PENDIENTE_PAGO, sin comprobante; acceso: PENDIENTE_PAGO; 0 descargas | ✅ Aprobado |

### Descargas protegidas

| ID | RF | Caso | Pasos | Datos | Resultado esperado | Resultado obtenido | Estado |
|---|---|---|---|---|---|---|---|
| CP-12 | RF-22 | El comprador descarga su PDF | Mis descargas → Descargar PDF | Pedido de CP-11 | Se entrega el archivo PDF | HTTP 200; `Content-Type: application/pdf`; el archivo empieza con `%PDF` | ✅ Aprobado |
| CP-13 | RF-22 | Nadie más puede descargarlo | Otro cliente pide la misma descarga; se intenta abrir el PDF por su ruta pública | Detalle de pedido ajeno | Se deniega; el PDF no es público | Otro cliente: HTTP 403; ruta pública `/assets/files/…pdf`: HTTP 404 | ✅ Aprobado |

### Administración y seguimiento

| ID | RF | Caso | Pasos | Datos | Resultado esperado | Resultado obtenido | Estado |
|---|---|---|---|---|---|---|---|
| CP-15 | RF-25 a RF-28 | Un cliente no entra a la administración | Con sesión de cliente, y sin sesión, abrir el panel de administración | `/api/admin/dashboard` | Se deniega el acceso | Cliente: HTTP 403; sin sesión: HTTP 401 | ✅ Aprobado |
| CP-16 | RF-18, RF-22 | El administrador confirma la transferencia | Administración → Pedidos → Confirmar transferencia | Pedido de CP-14 | El pedido pasa a PAGADO y se habilita la descarga | HTTP 200; pedido PAGADO; 1 descarga disponible | ✅ Aprobado |
| CP-17 | RF-23 | Seguimiento del envío | Administración → Pedidos → Marcar enviado; luego Marcar entregado | Pedido de CP-11 | ENVIADO con código OM de 10 dígitos, luego ENTREGADO; no hay más estados | ENVIADO con código `OM2114502283`; luego ENTREGADO; un tercer avance: HTTP 409 | ✅ Aprobado |
| CP-19 | RF-25 | No se elimina un producto con ventas | Administración → Productos → Eliminar | Flauta dulce soprano (con ventas) | Se rechaza y sugiere deshabilitarlo | HTTP 409; «Este producto tiene ventas; deshabilítalo en su lugar» | ✅ Aprobado |

### Reseñas

| ID | RF | Caso | Pasos | Datos | Resultado esperado | Resultado obtenido | Estado |
|---|---|---|---|---|---|---|---|
| CP-18 | RF-24 | Solo el comprador reseña, una vez | Ficha del producto → Publicar reseña; repetir; intentarlo con un cliente sin compra | Flauta, 5 estrellas | El comprador publica; la segunda reseña y la de quien no compró se rechazan | Comprador: HTTP 201; segunda reseña: HTTP 409; sin compra: HTTP 403, «Compra este producto para reseñarlo» | ✅ Aprobado |

### Seguridad

| ID | RF | Caso | Pasos | Datos | Resultado esperado | Resultado obtenido | Estado |
|---|---|---|---|---|---|---|---|
| CP-20 | RNF-03 | Cabeceras de seguridad y método no permitido | Abrir la tienda y revisar las cabeceras (F12 → Red); llamar con GET a un endpoint que solo acepta POST | `/` y `GET /api/auth/login` | Cabeceras de seguridad presentes; método no permitido responde 405, no 500 | CSP con `default-src 'self'`, `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Strict-Transport-Security: max-age=31536000; includeSubDomains`; GET a login: HTTP 405 con `Allow: POST` | ✅ Aprobado |

## 5. Matriz de trazabilidad

| Requisito | Casos de prueba | Pruebas automatizadas relacionadas |
|---|---|---|
| RF-01 Registro | CP-01, CP-02, CP-03 | `AuthApiTest`, `validators.test.js` |
| RF-02 Inicio de sesión | CP-04, CP-05, CP-06 | `AuthApiTest`, `AuthServiceTest`, `AttemptLimiterTest` |
| RF-09, RF-10 Búsqueda y filtros | CP-07 | `CatalogApiTest`, `ProductSearchQueryTest` |
| RF-13 Cantidades y stock | CP-08 | `CheckoutFlowApiTest` |
| RF-15, RF-17 IGV y envío | CP-09 | `PricingTest` |
| RF-16, RF-18 a RF-20 Checkout, pago y comprobante | CP-10, CP-11, CP-14, CP-16 | `CheckoutFlowApiTest`, `SimulatedPaymentGatewayTest` |
| RF-22 Descargas | CP-12, CP-13, CP-16 | `CheckoutFlowApiTest` |
| RF-23 Seguimiento | CP-17 | `AdminApiTest` |
| RF-24 Reseñas | CP-18 | `AccountApiTest` |
| RF-25 a RF-28 Administración | CP-15, CP-19 | `AdminApiTest`, `AdminRulesTest` |
| RNF-03 Seguridad | CP-06, CP-13, CP-15, CP-20 | `SecurityHeadersApiTest`, `ErrorHandlingApiTest` y el escaneo OWASP ZAP |

## 6. Conclusión

Los 20 casos se ejecutaron sobre la misma versión publicada en Railway, y todos obtuvieron el resultado esperado. Las reglas críticas del negocio se cumplen:
- **Un pago rechazado** no deja pedidos ni descuenta stock.
- **El contenido digital** solo lo descarga quien lo pagó.
- **La administración** está cerrada a los clientes.
- **Los intentos de acceso por fuerza bruta** se bloquean.
