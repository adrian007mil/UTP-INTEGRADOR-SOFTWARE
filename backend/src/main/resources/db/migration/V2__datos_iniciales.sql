-- Generado por tools/generate-seed-sql.js desde src/data/. No editar a mano.

INSERT INTO rol (id_rol, nombre) VALUES
  (1, 'ADMIN'),
  (2, 'CLIENTE');
INSERT INTO usuario (id_usuario, id_rol, nombres, apellidos, dni, email, usuario, contrasena_hash, telefono) VALUES
  (1, 1, 'Valeria', 'Rojas Paredes', '40000001', 'admin@omnimelody.pe', 'admin', '$2a$10$sW0R56l4kyFnd191GM9YtuovwwdNnvQzM0EuSVfmt5ygLw3Aewfpi', '912345678'),
  (2, 2, 'Lucía', 'Fernández Quispe', '70000001', 'cliente@omnimelody.pe', 'cliente.demo', '$2a$10$G4uJ.SXYQ7UnRdWqOccSIOgX/hv9IbbKFcmUsSm.ANgnPBlvpNg9m', '987654321');
INSERT INTO administrador (id_usuario) VALUES
  (1);
INSERT INTO cliente (id_usuario) VALUES
  (2);
INSERT INTO categoria (id_categoria, id_categoria_padre, nombre, descripcion) VALUES
  (1, NULL, 'Cuerdas', 'Guitarras, bajos y ukeleles'),
  (2, 1, 'Guitarras', 'Acústicas y eléctricas'),
  (3, 1, 'Bajos', 'Bajos eléctricos'),
  (4, 1, 'Ukeleles', 'Ukeleles soprano y concierto'),
  (5, NULL, 'Teclados', 'Teclados y pianos digitales'),
  (6, NULL, 'Percusión', 'Cajones y percusión menor'),
  (7, NULL, 'Vientos', 'Flautas y otros vientos'),
  (8, NULL, 'Audio', 'Micrófonos y grabación'),
  (9, NULL, 'Partituras y documentos', 'Material digital descargable'),
  (10, 9, 'Partituras', 'Partituras en PDF'),
  (11, 9, 'Guías y métodos', 'Guías, métodos y teoría'),
  (12, NULL, 'Material audiovisual', 'Cursos y tutoriales en video'),
  (13, 12, 'Cursos', 'Cursos audiovisuales por capítulos');
INSERT INTO marca (id_marca, nombre) VALUES
  (1, 'Cordoba'),
  (2, 'Gibson'),
  (3, 'Yamaha'),
  (4, 'Casio'),
  (5, 'Kala'),
  (6, 'Meinl'),
  (7, 'Audio-Technica'),
  (8, 'OmniMelody Ediciones'),
  (9, 'OmniMelody Aula');
INSERT INTO producto (id_producto, id_categoria, id_marca, nombre, descripcion, precio, precio_anterior, tipo_producto, tipo_instrumento, familia, presentacion) VALUES
  (1, 2, 1, 'Guitarra acústica Sienna', 'Tapa de abeto · sonido cálido · ideal para comenzar', 489, 559, 'FISICO', 'guitarra-acustica', 'cuerda', '{"imagenes":[{"url":"assets/img/guitarra-acustica.jpg","credito":"Massimo Giuliani · dominio público","enlace":"https://commons.wikimedia.org/wiki/File:Acoustic_guitar.jpg"}],"visual":"🎸","tono":"peach","etiqueta":"MÁS VENDIDO"}'),
  (2, 5, 4, 'Teclado digital LK-120', '61 teclas sensibles · 100 tonos · incluye atril', 899, NULL, 'FISICO', 'teclado', '', '{"imagenes":[{"url":"assets/img/teclado.jpg","credito":"Scott Detwiler · CC BY-SA 3.0","enlace":"https://commons.wikimedia.org/wiki/File:Piano_Keyboard.jpg"}],"visual":"🎹","tono":"blue","etiqueta":"POPULAR"}'),
  (3, 10, 8, 'Partituras: clásicos del piano', '12 piezas seleccionadas · nivel inicial e intermedio', 39, NULL, 'DIGITAL', '', '', '{"imagenes":[],"visual":"📖","tono":"lav","etiqueta":"DESCARGA DIGITAL"}'),
  (4, 4, 5, 'Ukelele soprano Marea', 'Madera de caoba · ligero · afinación estable', 219, NULL, 'FISICO', 'ukelele', 'cuerda', '{"imagenes":[{"url":"assets/img/ukelele.jpg","credito":"Naithik Shetty · CC0","enlace":"https://commons.wikimedia.org/wiki/File:Concert_sized_ukulele.jpg"}],"visual":"🪕","tono":"sage","etiqueta":"AGOTADO"}'),
  (5, 6, 6, 'Cajón peruano Raíces', 'Cuerpo de abedul · sonido grave y brillante', 349, NULL, 'FISICO', 'cajon', '', '{"imagenes":[{"url":"assets/img/cajon.jpg","credito":"SLevinR · CC BY 3.0","enlace":"https://commons.wikimedia.org/wiki/File:Cajon3.JPG"}],"visual":"🥁","tono":"sand","etiqueta":"HECHO PARA EL RITMO"}'),
  (6, 11, 8, 'Guía práctica de guitarra', 'Acordes, ejercicios y canciones para principiantes', 29, NULL, 'DIGITAL', '', '', '{"imagenes":[],"visual":"📄","tono":"mint","etiqueta":"PDF · 34 PÁGINAS"}'),
  (7, 8, 7, 'Micrófono de condensador Aura', 'Captura clara para voces, instrumentos y grabación', 629, NULL, 'FISICO', 'microfono', '', '{"imagenes":[{"url":"assets/img/microfono.jpg","credito":"Zzubnik · dominio público","enlace":"https://commons.wikimedia.org/wiki/File:Microphone_studio.jpg"}],"visual":"🎙","tono":"rose","etiqueta":"SELECCIÓN PRO"}'),
  (8, 7, 3, 'Flauta dulce soprano', 'Resina ABS · digitación barroca · funda incluida', 79, NULL, 'FISICO', 'flauta', 'aire', '{"imagenes":[{"url":"assets/img/flauta.jpg","credito":"Ikal-balam · CC BY-SA 4.0","enlace":"https://commons.wikimedia.org/wiki/File:Flute_on_wood.jpg"}],"visual":"🎶","tono":"yellow","etiqueta":"IDEAL PARA EMPEZAR"}'),
  (9, 2, 2, 'Guitarra eléctrica vintage', 'Cuerpo sólido · sonido versátil · ideal para rock y pop', 1299, NULL, 'FISICO', 'guitarra-electrica', 'cuerda', '{"imagenes":[{"url":"assets/img/guitarra-electrica.jpg","credito":"Swerver15 · dominio público","enlace":"https://commons.wikimedia.org/wiki/File:Elecguitar.jpg"}],"visual":"🎸","tono":"rose","etiqueta":"NUEVO"}'),
  (10, 3, 3, 'Bajo eléctrico de 4 cuerdas', 'Cuatro cuerdas · sonido definido para ritmo y armonía', 1399, NULL, 'FISICO', 'bajo', 'cuerda', '{"imagenes":[{"url":"assets/img/bajo.jpg","credito":"Ziongarage · CC0","enlace":"https://commons.wikimedia.org/wiki/File:Bass_guitar_(instrument).jpg"}],"visual":"🎸","tono":"sage","etiqueta":"NUEVO","ajusteImagen":"contain"}'),
  (11, 11, 8, 'Acordes esenciales para guitarra', 'Diagramas de acordes y ejercicios para nivel inicial', 24, NULL, 'DIGITAL', '', '', '{"imagenes":[],"visual":"📘","tono":"mint","etiqueta":"GUÍA DIGITAL · PDF"}'),
  (12, 10, 8, 'Partituras: música peruana para guitarra', 'Selección de temas peruanos con cifrado y melodía', 49, NULL, 'DIGITAL', '', '', '{"imagenes":[],"visual":"🎼","tono":"lav","etiqueta":"PARTITURAS · PDF"}'),
  (13, 11, 8, 'Método de bajo: líneas y ritmo', 'Patrones rítmicos y líneas de bajo para comenzar', 34, NULL, 'DIGITAL', '', '', '{"imagenes":[],"visual":"🎸","tono":"blue","etiqueta":"MÉTODO DIGITAL"}'),
  (14, 13, 9, 'Curso audiovisual: primeros pasos en teclado', 'Lecciones breves de postura, notas y práctica inicial', 69, NULL, 'AUDIOVISUAL', '', '', '{"imagenes":[],"visual":"▶","tono":"peach","etiqueta":"CURSO · VIDEO"}'),
  (15, 11, 8, 'Teoría musical práctica', 'Notas, compases y lectura musical con ejercicios', 29, NULL, 'DIGITAL', '', '', '{"imagenes":[],"visual":"📚","tono":"sand","etiqueta":"CUADERNO DIGITAL"}'),
  (16, 13, 9, 'Tu primera canción en guitarra', 'Conoce acordes iniciales, rasgueo y cambios sencillos para tocar tu primera canción.', 29, NULL, 'AUDIOVISUAL', '', '', '{"imagenes":[],"visual":"♬","tono":"peach","etiqueta":"PARTITURA · NIVEL INICIAL"}'),
  (17, 13, 9, 'Lee música a tu propio ritmo', 'Identifica las notas principales del teclado y practica una escala inicial con ambas manos.', 24, NULL, 'AUDIOVISUAL', '', '', '{"imagenes":[],"visual":"▥","tono":"blue","etiqueta":"GUÍA · PIANO"}'),
  (18, 13, 9, 'Cómo afinar tu instrumento', 'Observa cómo preparar y afinar una guitarra antes de empezar a practicar.', 19, NULL, 'AUDIOVISUAL', '', '', '{"imagenes":[],"visual":"▷","tono":"mint","etiqueta":"VIDEO · 12 MIN"}'),
  (19, 13, 9, 'Practica con constancia', 'Prueba una secuencia breve de ritmo, coordinación y práctica con cajón.', 24, NULL, 'AUDIOVISUAL', '', '', '{"imagenes":[],"visual":"♪","tono":"sand","etiqueta":"RUTA · PRINCIPIANTE"}'),
  (20, 13, 9, 'Clásicos para piano', 'Repasa lectura de notas y una escala que te ayudará a abordar piezas sencillas.', 39, NULL, 'AUDIOVISUAL', '', '', '{"imagenes":[],"visual":"𝄞","tono":"lav","etiqueta":"PARTITURA · INTERMEDIO"}'),
  (21, 13, 9, 'El ritmo está en tus manos', 'Aprende la posición de las manos, dinámicas y patrones básicos de cajón.', 29, NULL, 'AUDIOVISUAL', '', '', '{"imagenes":[],"visual":"◉","tono":"rose","etiqueta":"VIDEO · 18 MIN"}');
INSERT INTO producto_digital (id_producto, formato, numero_paginas, url_archivo) VALUES
  (3, 'PDF', 28, 'assets/files/partituras-clasicos-piano.pdf'),
  (6, 'PDF', 34, 'assets/files/guia-practica-guitarra.pdf'),
  (11, 'PDF', 20, 'assets/files/acordes-esenciales-guitarra.pdf'),
  (12, 'PDF', 32, 'assets/files/partituras-musica-peruana.pdf'),
  (13, 'PDF', 26, 'assets/files/metodo-bajo.pdf'),
  (15, 'PDF', 40, 'assets/files/teoria-musical-practica.pdf');
INSERT INTO material_audiovisual (id_producto, formato, duracion_min, url_archivo, video_id, video_titulo, capitulos) VALUES
  (14, 'VIDEO + PDF', 45, 'assets/files/curso-primeros-pasos-teclado.pdf', '2dTm75ak6lQ', 'Clases de piano desde cero · Curso para principiantes', '["Postura frente al teclado","Ubica el do central","Notas de la mano derecha","Acompañamiento con la mano izquierda","Tu primera melodía completa"]'),
  (16, 'VIDEO + PDF', 35, 'assets/files/curso-primera-cancion-guitarra.pdf', 'eJGs9_kgRyg', 'Aprende guitarra desde cero · clase para principiantes', '["Conoce la guitarra y sus cuerdas","Postura y afinación básica","Primeros acordes","Rasgueo y ritmo","Cambia de acorde y toca una canción"]'),
  (17, 'VIDEO + PDF', 30, 'assets/files/curso-lee-musica.pdf', '2dTm75ak6lQ', 'Clases de piano desde cero · Curso para principiantes', '["Ubica las notas en el teclado","Numeración y postura de los dedos","Toca una escala inicial","Coordina ambas manos","Practica una melodía sencilla"]'),
  (18, 'VIDEO + PDF', 12, 'assets/files/curso-afinar-instrumento.pdf', 'eJGs9_kgRyg', 'Afinación y primeros pasos con guitarra', '["Identifica las partes de la guitarra","Reconoce el nombre de cada cuerda","Ajusta la afinación paso a paso","Comprueba la afinación antes de tocar"]'),
  (19, 'VIDEO + PDF', 25, 'assets/files/curso-practica-constancia.pdf', '85pUJTV1dLA', 'Primeros pasos para aprender cajón peruano', '["Posición y postura al tocar","Colocación de las manos","Sonidos graves y agudos","Primeros patrones rítmicos","Rutina breve para practicar"]'),
  (20, 'VIDEO + PDF', 40, 'assets/files/curso-clasicos-piano.pdf', '2dTm75ak6lQ', 'Clases de piano desde cero · Curso para principiantes', '["Repasa notas y figuras musicales","Lectura de una melodía","Digitación y control del pulso","Coordina melodía y acompañamiento","Prepara una pieza corta"]'),
  (21, 'VIDEO + PDF', 18, 'assets/files/curso-ritmo-manos.pdf', '85pUJTV1dLA', 'Primeros pasos para aprender cajón peruano', '["Calentamiento de manos","Golpe grave y golpe agudo","Alternancia y coordinación","Arma un patrón de festejo básico","Practica con pulso constante"]');
INSERT INTO inventario (id_producto, stock, stock_minimo) VALUES
  (1, 7, 3),
  (2, 4, 3),
  (4, 0, 3),
  (5, 5, 3),
  (7, 3, 3),
  (8, 14, 3),
  (9, 6, 3),
  (10, 3, 3);
INSERT INTO alerta_stock (id_producto, stock_actual, stock_minimo) VALUES
  (4, 0, 3),
  (7, 3, 3),
  (10, 3, 3);
