# Manual de usuario — OmniMelody

**Versión del producto:** 1.0.0 · **Fecha:** 01/12/2026 · **Responsable:** Adrian Cuevas Capistrano · **Público:** clientes y administradores de la tienda

**Tienda:** <https://utp-integrador-software-production.up.railway.app>

Este manual explica cómo usar la tienda, primero como **cliente** y luego como **administrador**. No hace falta instalar nada: basta un navegador actualizado (Chrome, Edge, Firefox o Safari), en computadora o en celular.

> **Pagos de prueba.** La pasarela de pagos es una simulación: no se cobra dinero real. Los datos de prueba están en la sección 3.4.

**Contenido**

1. [Recorrido rápido](#1-recorrido-rápido)
2. [Cuenta](#2-cuenta)
3. [Comprar](#3-comprar)
4. [Después de comprar](#4-después-de-comprar)
5. [Otras herramientas](#5-otras-herramientas)
6. [Administración](#6-administración)
7. [Preguntas frecuentes](#7-preguntas-frecuentes)

---

## 1. Recorrido rápido

| Quiero… | Dónde |
|---|---|
| Ver productos | **Tienda** (menú superior) |
| Buscar algo concreto | Buscador de **Tienda** |
| Ver mi carrito | **Mi carrito** (arriba a la derecha) |
| Ver mis compras | Menú de la cuenta → **Mis pedidos** |
| Descargar un PDF o ver un curso comprado | Menú de la cuenta → **Mis descargas**, o **Aprende** |
| Ver los avisos de la tienda | Menú de la cuenta → **Buzón** |
| Cambiar mis datos o mi contraseña | Menú de la cuenta → **Mi cuenta** |

El **menú de la cuenta** aparece arriba a la derecha, con tu nombre, cuando inicias sesión.

---

## 2. Cuenta

### 2.1 Crear una cuenta
1. Pulsa **Ingresar** y luego **Crear cuenta**.
2. Completa **Datos personales**:
   - nombres, apellidos y DNI (8 dígitos);
   - correo electrónico;
   - celular, que es opcional.
3. Completa **Datos de acceso**:
   - un nombre de usuario;
   - una contraseña de **mínimo 8 caracteres, con letras y números**.
4. Pulsa **Crear cuenta**. La sesión queda iniciada.

Si un dato no es válido, el error aparece en rojo debajo del campo. No se puede repetir un DNI, un correo ni un usuario que ya estén registrados.

### 2.2 Iniciar y cerrar sesión
- Pulsa **Ingresar** y escribe tu **usuario o correo** y tu contraseña.
- La sesión dura 8 horas. Para salir antes, usa el menú de la cuenta → **Cerrar sesión**.
- **Si te equivocas 5 veces seguidas**, la cuenta se bloquea por 15 minutos para protegerla. El mensaje te dice cuánto falta.

### 2.3 Olvidé mi contraseña
1. En **Ingresar**, pulsa **¿Olvidaste tu contraseña?**
2. Escribe el correo de tu cuenta y pulsa **Enviar enlace**.
3. Revisa tu correo, incluida la carpeta de spam. Llega un enlace que **vale 30 minutos** y sirve **una sola vez**.
4. Abre el enlace, escribe la nueva contraseña y confírmala.

Por seguridad, la tienda muestra el mismo mensaje exista o no el correo.

### 2.4 Mis datos y mis direcciones
- **Mi cuenta:** cambia nombres, apellidos, correo y celular, y pulsa **Guardar cambios**. En **Cambiar contraseña** escribe la actual y la nueva.
- **Direcciones:** pulsa **Agregar dirección**. Cada dirección se puede **Editar**, **Eliminar** o **Usar como predeterminada**. La predeterminada aparece elegida al comprar.

---

## 3. Comprar

### 3.1 Buscar productos
En **Tienda** hay tres tipos de productos:

| Tipo | Qué recibes |
|---|---|
| **Instrumento** | Un producto físico que se envía a tu dirección |
| **Documento digital** | Partituras y guías en PDF para descargar |
| **Curso audiovisual** | Videos por capítulos y material en PDF |

- **Buscador:** escribe un instrumento, una marca o un tema, por ejemplo «yamaha» o «guitarra».
- **Filtros:** categoría, marca, tipo de instrumento, familia sonora, precio máximo y disponibilidad. **Limpiar filtros** los quita todos.
- **Ordenar:** destacados, precio de menor a mayor, precio de mayor a menor o nombre.

Los filtros quedan en la dirección de la página, así que puedes recargarla o compartirla sin perderlos.

### 3.2 La ficha del producto
Al abrir un producto ves su galería, descripción, stock y precio. **El precio ya incluye el IGV.**
- Pulsa **Agregar al carrito**.
- Un producto **Agotado** no se puede agregar.
- Si ya compraste un producto digital, en lugar del botón aparece **Ya es tuyo — ir a Mis descargas**. Los digitales se compran una sola vez.
- Más abajo están las **Reseñas de clientes**.

### 3.3 El carrito
Pulsa **Mi carrito** (arriba a la derecha):
- Con **＋** y **−** cambias la cantidad. No se puede superar el stock disponible.
- **Quitar** saca un producto y **Vaciar carrito** los saca todos.
- Pulsa **Continuar con la compra** para pagar.

Puedes llenar el carrito sin haber iniciado sesión. Al ingresar, se conserva.

### 3.4 Pagar
La compra tiene dos pasos y un resumen a la derecha.

**1 · Entrega.** Elige la dirección o agrega una con **＋ Agregar una dirección**. El envío se calcula solo:

| Destino | Costo de envío |
|---|---|
| Pedido solo con productos digitales | S/ 0.00 |
| Lima y Callao | S/ 15.00 |
| Resto del país | S/ 25.00 |

**2 · Pago.** Elige el método:

| Método | Qué pasa |
|---|---|
| **Tarjeta crédito / débito** | Se aprueba o se rechaza al instante |
| **Yape / Plin** | Celular y código de aprobación; se aprueba al instante |
| **Transferencia bancaria** | El pedido queda **pendiente de pago** hasta que la tienda confirme el abono |

Datos de prueba de la pasarela simulada:

| Para probar | Datos |
|---|---|
| Tarjeta aprobada | `4111 1111 1111 1111`, vencimiento `12/28`, CVV `123` |
| Tarjeta rechazada (fondos insuficientes) | `4000 0000 0000 0002` |
| Tarjeta rechazada (tarjeta vencida) | `4000 0000 0000 0069` |
| Yape o Plin | Celular que empiece con 9 y código `123456` |

**Comprobante.** Elige **Boleta** o **Factura**. Para la factura se piden el RUC (11 dígitos) y la razón social.

**Resumen.** Muestra el subtotal sin IGV, el IGV (18 %), el envío y el total. Pulsa **Pagar ahora**.

- **Pago aprobado:** aparece **¡Gracias por tu compra!** con el número de pedido, y recibes un correo con el comprobante en PDF.
- **Pago rechazado:** se muestra el motivo y **no se crea ningún pedido** ni se cobra nada. Puedes intentar con otro método.
- **Transferencia:** se muestran los datos bancarios. Tienes **48 horas** para transferir; si el pago no se confirma en ese plazo, el pedido se cancela solo y te llega un aviso.

---

## 4. Después de comprar

### 4.1 Mis pedidos
En el menú de la cuenta → **Mis pedidos** ves cada compra con su fecha, total, estado del pago y del envío. **Ver detalle** muestra los productos, el desglose de precios y el **Seguimiento del envío**:

| Estado | Significa |
|---|---|
| Pendiente de pago | Esperamos tu transferencia |
| Pagado | El pago está confirmado |
| Procesando | Estamos preparando tu envío |
| Enviado | El paquete va en camino; aparece su **código de seguimiento** (OM más 10 dígitos) |
| Entregado | El paquete llegó |

Desde la confirmación o el pedido puedes abrir **Ver comprobante** e imprimirlo o guardarlo en PDF.

### 4.2 Mis descargas y cursos
- **Mis descargas** reúne lo digital que compraste. Pulsa **Descargar PDF** en partituras y guías, o **Ver curso ▶** en los cursos.
- Lo digital se habilita **cuando el pago está confirmado**. Con una transferencia pendiente, todavía no aparece.
- **Aprende** muestra todos los cursos y documentos:
  - un curso comprado dice **✓ Comprado** y se abre completo;
  - uno no comprado muestra **Ver vista previa** con el temario bloqueado.
- **Dentro de un curso** ves el video, el temario y el material en PDF. Puedes marcar los capítulos que terminaste para ver tu avance. Ese avance se guarda en el navegador que usas.

### 4.3 Buzón
El menú de la cuenta → **Buzón** guarda todos los avisos de la tienda: confirmaciones de compra, envíos, pagos confirmados y pedidos cancelados.

A tu correo llegan dos de ellos: la **confirmación de compra**, con el comprobante en PDF adjunto, y el enlace para **recuperar la contraseña**.

### 4.4 Reseñas
En la ficha de un producto que compraste y pagaste, elige de 1 a 5 estrellas, escribe tu comentario y pulsa **Publicar reseña**. Se permite una reseña por producto.

---

## 5. Otras herramientas

| Herramienta | Cómo se usa |
|---|---|
| **Favoritos** | Pulsa el corazón ♡ de un producto. Lo encuentras luego en **Favoritos** (menú superior). |
| **Comparador** | Pulsa ⇄ en hasta 3 instrumentos del catálogo para verlos lado a lado: precio, marca, familia y disponibilidad. |
| **Recomendador** | Pulsa **Ayúdame a elegir**. Responde qué sonido te interesa, tu nivel y tu presupuesto, y recibes instrumentos y recursos sugeridos. |

Los favoritos y la comparación se guardan en el navegador que usas.

---

## 6. Administración

Solo para cuentas de administrador. Entra desde el menú de la cuenta → **Panel de administración**, o con **Administración** en el menú superior. El panel tiene cinco secciones: **Panel**, **Pedidos**, **Productos**, **Categorías** y **Usuarios**.

### 6.1 Panel
- **Indicadores:** ventas del periodo, ticket promedio, pedidos pendientes y stock bajo.
- **Desde / Hasta:** elige el periodo y pulsa **Aplicar**.
- **Descargar reporte ↓:** descarga un **Excel** con las ventas del periodo.
- **Alertas de inventario:** productos con stock igual o menor al mínimo.
  - **Reponer** abre el producto para subir su stock.
  - **Marcar atendida** cierra la alerta.
- **Pedidos recientes:** las últimas compras, con un acceso a **Ver todos**.

### 6.2 Pedidos
- **Filtros:** por estado (pendientes de pago, pagados, envío procesando, en camino, entregados) y buscador.
- **Confirmar transferencia:** úsalo cuando el abono llegue a la cuenta. El pedido pasa a pagado, se descuenta el stock y el cliente recibe el aviso.
- **Marcar enviado:** asigna el código de seguimiento y avisa al cliente.
- **Marcar entregado:** cierra el envío.

### 6.3 Productos
- **＋ Nuevo producto:** elige el tipo y completa los campos que pide cada uno.

  | Tipo | Campos |
  |---|---|
  | Instrumento (físico) | Stock y stock mínimo para la alerta |
  | Documento digital (PDF) | Ruta del archivo y número de páginas |
  | Curso audiovisual | ID del video de YouTube, duración y capítulos, uno por línea |

- **El precio se escribe con IGV incluido.** La imagen puede ser una URL `https://` o una ruta `assets/`.
- **Editar** cambia los datos. El tipo de un producto existente no se puede cambiar.
- **Deshabilitar** oculta el producto del catálogo sin borrarlo; **Habilitar** lo vuelve a mostrar.
- **Eliminar** solo funciona si el producto **no tiene ventas**. Si las tiene, deshabilítalo.

### 6.4 Categorías
- **Nueva categoría:** nombre, descripción y, en **Pertenece a**, la categoría padre. Si no tiene padre, elige *(Categoría principal)*.
- **Renombrar** y **Eliminar** están en cada categoría.

### 6.5 Usuarios
- Lista de clientes y administradores, con su último acceso. Se puede filtrar por rol y buscar.
- Una cuenta se puede **desactivar**, para que no pueda ingresar, y volver a **activar**.
- Tu propia cuenta aparece marcada como **Tu cuenta** y no se puede desactivar.

---

## 7. Preguntas frecuentes

**¿Los precios incluyen IGV?**
Sí. El resumen de compra muestra por separado la base sin IGV y el IGV del 18 %.

**Pagué con tarjeta y fue rechazada. ¿Me cobraron?**
No. Un pago rechazado no crea el pedido ni descuenta nada. Prueba con otra tarjeta u otro método.

**Pagué por transferencia. ¿Cuándo tengo mi pedido?**
Cuando la tienda confirma el abono, el pedido pasa a **Pagado**: te llega un aviso y se habilitan tus descargas. Si no se confirma en 48 horas, el pedido se cancela solo.

**No me llegó el correo.**
Revisa la carpeta de spam o promociones. La confirmación de compra también queda en tu **Buzón**, dentro de la tienda.

**¿Puedo volver a comprar un PDF o un curso que ya tengo?**
No hace falta: los productos digitales quedan en **Mis descargas** para siempre. La tienda avisa *«Ya tienes este producto»*.

**Me bloqueó el inicio de sesión.**
Ocurre tras 5 intentos fallidos. Espera los minutos que indica el mensaje o usa **¿Olvidaste tu contraseña?**

**¿Por qué no veo mi avance del curso en otra computadora?**
El avance por capítulo, los favoritos y la comparación se guardan en el navegador donde los marcaste. Tus compras, pedidos y descargas sí están en tu cuenta y se ven desde cualquier equipo.

**¿Puedo usar la tienda desde el celular?**
Sí. La tienda se adapta a pantallas pequeñas. El menú se abre con el botón ☰.
