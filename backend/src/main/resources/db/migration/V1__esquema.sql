-- Esquema tienda_musical en 3FN, agrupado en los cuatro módulos del documento (Capítulo 2, Modelo de Datos).
-- Estado de registro: 'A' activo, 'I' inactivo.

-- ===== Módulo de Seguridad y Usuarios =====
CREATE TABLE rol (
    id_rol      INT          NOT NULL AUTO_INCREMENT PRIMARY KEY,
    nombre      VARCHAR(20)  NOT NULL UNIQUE
);

CREATE TABLE usuario (
    id_usuario       INT           NOT NULL AUTO_INCREMENT PRIMARY KEY,
    id_rol           INT           NOT NULL,
    nombres          VARCHAR(80)   NOT NULL,
    apellidos        VARCHAR(80)   NOT NULL,
    dni              CHAR(8)       NOT NULL UNIQUE,
    email            VARCHAR(120)  NOT NULL UNIQUE,
    usuario          VARCHAR(30)   NOT NULL UNIQUE,
    contrasena_hash  VARCHAR(100)  NOT NULL,
    telefono         VARCHAR(15),
    estado           CHAR(1)       NOT NULL DEFAULT 'A',
    fecha_registro   TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ultimo_acceso    TIMESTAMP     NULL,
    CONSTRAINT fk_usuario_rol FOREIGN KEY (id_rol) REFERENCES rol (id_rol)
);

CREATE TABLE cliente (
    id_usuario  INT NOT NULL PRIMARY KEY,
    CONSTRAINT fk_cliente_usuario FOREIGN KEY (id_usuario) REFERENCES usuario (id_usuario)
);

CREATE TABLE administrador (
    id_usuario  INT NOT NULL PRIMARY KEY,
    CONSTRAINT fk_admin_usuario FOREIGN KEY (id_usuario) REFERENCES usuario (id_usuario)
);

CREATE TABLE sesion (
    token             CHAR(64)   NOT NULL PRIMARY KEY,
    id_usuario        INT        NOT NULL,
    fecha_creacion    TIMESTAMP  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_expiracion  TIMESTAMP  NOT NULL,
    CONSTRAINT fk_sesion_usuario FOREIGN KEY (id_usuario) REFERENCES usuario (id_usuario)
);
CREATE INDEX ix_sesion_expiracion ON sesion (fecha_expiracion);

CREATE TABLE token_recuperacion (
    id_token          INT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    id_usuario        INT        NOT NULL,
    token_hash        CHAR(64)   NOT NULL UNIQUE,
    fecha_expiracion  TIMESTAMP  NOT NULL,
    usado             BOOLEAN    NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_token_usuario FOREIGN KEY (id_usuario) REFERENCES usuario (id_usuario)
);

-- ===== Módulo de Catálogo e Inventario =====
CREATE TABLE categoria (
    id_categoria        INT           NOT NULL AUTO_INCREMENT PRIMARY KEY,
    id_categoria_padre  INT           NULL,
    nombre              VARCHAR(60)   NOT NULL,
    descripcion         VARCHAR(200),
    estado              CHAR(1)       NOT NULL DEFAULT 'A',
    CONSTRAINT fk_categoria_padre FOREIGN KEY (id_categoria_padre) REFERENCES categoria (id_categoria)
);

CREATE TABLE marca (
    id_marca  INT          NOT NULL AUTO_INCREMENT PRIMARY KEY,
    nombre    VARCHAR(60)  NOT NULL UNIQUE,
    estado    CHAR(1)      NOT NULL DEFAULT 'A'
);

CREATE TABLE producto (
    id_producto      INT            NOT NULL AUTO_INCREMENT PRIMARY KEY,
    id_categoria     INT            NOT NULL,
    id_marca         INT            NOT NULL,
    nombre           VARCHAR(120)   NOT NULL,
    descripcion      VARCHAR(500)   NOT NULL,
    precio           DECIMAL(10, 2) NOT NULL,
    precio_anterior  DECIMAL(10, 2) NULL,
    tipo_producto    VARCHAR(12)    NOT NULL,
    tipo_instrumento VARCHAR(30)    NOT NULL DEFAULT '',
    familia          VARCHAR(20)    NOT NULL DEFAULT '',
    -- Datos de presentación (ícono, color, etiqueta, galería) que solo consume la interfaz.
    presentacion     TEXT           NOT NULL,
    estado           CHAR(1)        NOT NULL DEFAULT 'A',
    fecha_creacion   TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_producto_tipo CHECK (tipo_producto IN ('FISICO', 'DIGITAL', 'AUDIOVISUAL')),
    CONSTRAINT ck_producto_precio CHECK (precio > 0),
    CONSTRAINT fk_producto_categoria FOREIGN KEY (id_categoria) REFERENCES categoria (id_categoria),
    CONSTRAINT fk_producto_marca FOREIGN KEY (id_marca) REFERENCES marca (id_marca)
);

CREATE TABLE producto_digital (
    id_producto     INT           NOT NULL PRIMARY KEY,
    formato         VARCHAR(20)   NOT NULL,
    numero_paginas  INT           NOT NULL,
    url_archivo     VARCHAR(200)  NOT NULL,
    CONSTRAINT fk_digital_producto FOREIGN KEY (id_producto) REFERENCES producto (id_producto)
);

CREATE TABLE material_audiovisual (
    id_producto   INT           NOT NULL PRIMARY KEY,
    formato       VARCHAR(20)   NOT NULL,
    duracion_min  INT           NOT NULL,
    url_archivo   VARCHAR(200)  NOT NULL,
    video_id      VARCHAR(20)   NOT NULL,
    video_titulo  VARCHAR(150)  NOT NULL,
    capitulos     TEXT          NOT NULL,
    CONSTRAINT fk_audiovisual_producto FOREIGN KEY (id_producto) REFERENCES producto (id_producto)
);

CREATE TABLE inventario (
    id_producto          INT        NOT NULL PRIMARY KEY,
    stock                INT        NOT NULL,
    stock_minimo         INT        NOT NULL,
    fecha_actualizacion  TIMESTAMP  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_inventario_stock CHECK (stock >= 0),
    CONSTRAINT fk_inventario_producto FOREIGN KEY (id_producto) REFERENCES producto (id_producto)
);

CREATE TABLE alerta_stock (
    id_alerta     INT          NOT NULL AUTO_INCREMENT PRIMARY KEY,
    id_producto   INT          NOT NULL,
    stock_actual  INT          NOT NULL,
    stock_minimo  INT          NOT NULL,
    fecha_alerta  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    estado        VARCHAR(10)  NOT NULL DEFAULT 'PENDIENTE',
    CONSTRAINT fk_alerta_producto FOREIGN KEY (id_producto) REFERENCES producto (id_producto)
);

CREATE TABLE proveedor (
    id_proveedor  INT           NOT NULL AUTO_INCREMENT PRIMARY KEY,
    razon_social  VARCHAR(120)  NOT NULL,
    ruc           CHAR(11)      NOT NULL UNIQUE,
    email         VARCHAR(120),
    telefono      VARCHAR(15),
    estado        CHAR(1)       NOT NULL DEFAULT 'A'
);

CREATE TABLE producto_proveedor (
    id_producto     INT            NOT NULL,
    id_proveedor    INT            NOT NULL,
    costo_unitario  DECIMAL(10, 2) NOT NULL,
    PRIMARY KEY (id_producto, id_proveedor),
    CONSTRAINT fk_pp_producto FOREIGN KEY (id_producto) REFERENCES producto (id_producto),
    CONSTRAINT fk_pp_proveedor FOREIGN KEY (id_proveedor) REFERENCES proveedor (id_proveedor)
);

-- ===== Módulo de Ventas y Facturación =====
CREATE TABLE carrito (
    id_carrito           INT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    id_usuario           INT        NOT NULL UNIQUE,
    fecha_actualizacion  TIMESTAMP  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_carrito_usuario FOREIGN KEY (id_usuario) REFERENCES usuario (id_usuario)
);

CREATE TABLE detalle_carrito (
    id_carrito   INT  NOT NULL,
    id_producto  INT  NOT NULL,
    cantidad     INT  NOT NULL,
    PRIMARY KEY (id_carrito, id_producto),
    CONSTRAINT ck_detalle_carrito_cantidad CHECK (cantidad > 0),
    CONSTRAINT fk_dc_carrito FOREIGN KEY (id_carrito) REFERENCES carrito (id_carrito),
    CONSTRAINT fk_dc_producto FOREIGN KEY (id_producto) REFERENCES producto (id_producto)
);

CREATE TABLE direccion_envio (
    id_direccion    INT           NOT NULL AUTO_INCREMENT PRIMARY KEY,
    id_usuario      INT           NOT NULL,
    alias           VARCHAR(30)   NOT NULL,
    telefono        CHAR(9)       NOT NULL,
    departamento    VARCHAR(40)   NOT NULL,
    provincia       VARCHAR(60)   NOT NULL,
    distrito        VARCHAR(60)   NOT NULL,
    direccion       VARCHAR(150)  NOT NULL,
    referencia      VARCHAR(100)  NOT NULL DEFAULT '',
    predeterminada  BOOLEAN       NOT NULL DEFAULT FALSE,
    -- Baja lógica: los pedidos antiguos siguen apuntando a la dirección con la que se enviaron.
    estado          CHAR(1)       NOT NULL DEFAULT 'A',
    CONSTRAINT fk_direccion_usuario FOREIGN KEY (id_usuario) REFERENCES usuario (id_usuario)
);

CREATE TABLE pedido (
    id_pedido                INT            NOT NULL AUTO_INCREMENT PRIMARY KEY,
    id_usuario               INT            NOT NULL,
    id_direccion             INT            NULL,
    tipo_compra              VARCHAR(10)    NOT NULL,
    tipo_envio               VARCHAR(10)    NOT NULL,
    metodo_pago              VARCHAR(15)    NOT NULL,
    comprobante_tipo         VARCHAR(10)    NOT NULL,
    comprobante_ruc          CHAR(11)       NULL,
    comprobante_razon_social VARCHAR(150)   NULL,
    subtotal                 DECIMAL(10, 2) NOT NULL,
    igv                      DECIMAL(10, 2) NOT NULL,
    costo_envio              DECIMAL(10, 2) NOT NULL,
    total                    DECIMAL(10, 2) NOT NULL,
    estado                   VARCHAR(20)    NOT NULL,
    fecha_pedido             TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_pedido_tipo CHECK (tipo_compra IN ('FISICO', 'DIGITAL', 'MIXTO')),
    CONSTRAINT ck_pedido_estado CHECK (estado IN ('PENDIENTE_PAGO', 'PAGADO', 'CANCELADO')),
    CONSTRAINT fk_pedido_usuario FOREIGN KEY (id_usuario) REFERENCES usuario (id_usuario),
    CONSTRAINT fk_pedido_direccion FOREIGN KEY (id_direccion) REFERENCES direccion_envio (id_direccion)
);
CREATE INDEX ix_pedido_fecha ON pedido (fecha_pedido);
CREATE INDEX ix_pedido_usuario_estado ON pedido (id_usuario, estado);

CREATE TABLE detalle_pedido (
    id_detalle       INT            NOT NULL AUTO_INCREMENT PRIMARY KEY,
    id_pedido        INT            NOT NULL,
    id_producto      INT            NOT NULL,
    -- Nombre y tipo copiados al vender: el comprobante no cambia si luego se edita el producto.
    nombre           VARCHAR(120)   NOT NULL,
    tipo_producto    VARCHAR(12)    NOT NULL,
    cantidad         INT            NOT NULL,
    precio_unitario  DECIMAL(10, 2) NOT NULL,
    subtotal         DECIMAL(10, 2) NOT NULL,
    CONSTRAINT ck_detalle_cantidad CHECK (cantidad > 0),
    CONSTRAINT fk_dp_pedido FOREIGN KEY (id_pedido) REFERENCES pedido (id_pedido),
    CONSTRAINT fk_dp_producto FOREIGN KEY (id_producto) REFERENCES producto (id_producto)
);

CREATE TABLE pago (
    id_pago         INT            NOT NULL AUTO_INCREMENT PRIMARY KEY,
    id_pedido       INT            NOT NULL,
    metodo_pago     VARCHAR(15)    NOT NULL,
    monto           DECIMAL(10, 2) NOT NULL,
    estado          VARCHAR(12)    NOT NULL,
    id_transaccion  VARCHAR(20)    NOT NULL UNIQUE,
    respuesta       VARCHAR(120)   NOT NULL,
    fecha_pago      TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_pago_estado CHECK (estado IN ('APROBADO', 'PENDIENTE', 'RECHAZADO')),
    CONSTRAINT fk_pago_pedido FOREIGN KEY (id_pedido) REFERENCES pedido (id_pedido)
);

CREATE TABLE comprobante (
    id_comprobante     INT            NOT NULL AUTO_INCREMENT PRIMARY KEY,
    id_pedido          INT            NOT NULL UNIQUE,
    tipo               VARCHAR(10)    NOT NULL,
    serie              CHAR(4)        NOT NULL,
    numero             INT            NOT NULL,
    documento_cliente  VARCHAR(11)    NOT NULL,
    razon_social       VARCHAR(150)   NOT NULL,
    monto              DECIMAL(10, 2) NOT NULL,
    fecha_emision      TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_comprobante_tipo CHECK (tipo IN ('BOLETA', 'FACTURA')),
    CONSTRAINT uq_comprobante_numero UNIQUE (serie, numero),
    CONSTRAINT fk_comprobante_pedido FOREIGN KEY (id_pedido) REFERENCES pedido (id_pedido)
);

-- ===== Módulo de Logística y Postventa =====
CREATE TABLE envio (
    id_envio            INT          NOT NULL AUTO_INCREMENT PRIMARY KEY,
    id_pedido           INT          NOT NULL UNIQUE,
    empresa             VARCHAR(60)  NOT NULL,
    -- Se asigna al despachar (ENVIADO); mientras se prepara aún no existe.
    codigo_seguimiento  VARCHAR(20)  NULL UNIQUE,
    estado              VARCHAR(12)  NOT NULL,
    fecha_envio         TIMESTAMP    NULL,
    fecha_entrega       TIMESTAMP    NULL,
    CONSTRAINT ck_envio_estado CHECK (estado IN ('PROCESANDO', 'ENVIADO', 'ENTREGADO')),
    CONSTRAINT fk_envio_pedido FOREIGN KEY (id_pedido) REFERENCES pedido (id_pedido)
);

CREATE TABLE seguimiento_envio (
    id_seguimiento  INT           NOT NULL AUTO_INCREMENT PRIMARY KEY,
    id_envio        INT           NOT NULL,
    estado          VARCHAR(12)   NOT NULL,
    descripcion     VARCHAR(200)  NOT NULL,
    fecha_registro  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_seguimiento_envio FOREIGN KEY (id_envio) REFERENCES envio (id_envio)
);

CREATE TABLE descarga (
    id_descarga     INT           NOT NULL AUTO_INCREMENT PRIMARY KEY,
    id_detalle      INT           NOT NULL,
    id_usuario      INT           NOT NULL,
    direccion_ip    VARCHAR(45)   NOT NULL,
    agente_usuario  VARCHAR(255)  NOT NULL DEFAULT '',
    fecha_descarga  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_descarga_detalle FOREIGN KEY (id_detalle) REFERENCES detalle_pedido (id_detalle),
    CONSTRAINT fk_descarga_usuario FOREIGN KEY (id_usuario) REFERENCES usuario (id_usuario)
);

CREATE TABLE resena (
    id_resena     INT           NOT NULL AUTO_INCREMENT PRIMARY KEY,
    id_producto   INT           NOT NULL,
    id_usuario    INT           NOT NULL,
    calificacion  TINYINT       NOT NULL,
    comentario    VARCHAR(500)  NOT NULL,
    fecha         TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_resena_calificacion CHECK (calificacion BETWEEN 1 AND 5),
    CONSTRAINT uq_resena_usuario_producto UNIQUE (id_producto, id_usuario),
    CONSTRAINT fk_resena_producto FOREIGN KEY (id_producto) REFERENCES producto (id_producto),
    CONSTRAINT fk_resena_usuario FOREIGN KEY (id_usuario) REFERENCES usuario (id_usuario)
);

-- Notificaciones dentro de la cuenta (buzón). El correo real (RF-21) se envía además por SMTP.
CREATE TABLE buzon_mensaje (
    id_mensaje  INT           NOT NULL AUTO_INCREMENT PRIMARY KEY,
    id_usuario  INT           NOT NULL,
    asunto      VARCHAR(150)  NOT NULL,
    cuerpo      VARCHAR(1000) NOT NULL,
    enlace      VARCHAR(120)  NULL,
    leido       BOOLEAN       NOT NULL DEFAULT FALSE,
    fecha       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_buzon_usuario FOREIGN KEY (id_usuario) REFERENCES usuario (id_usuario)
);
CREATE INDEX ix_buzon_usuario ON buzon_mensaje (id_usuario, leido);
