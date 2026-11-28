// Genera la migración de datos iniciales del backend a partir de las mismas semillas que usa el
// frontend, para que el catálogo de la demo sin servidor y el de MySQL nunca se desalineen.
// Uso: node tools/generate-seed-sql.js <hash-bcrypt-admin> <hash-bcrypt-cliente>
import { writeFileSync } from 'node:fs';
import { SEED_CATEGORIES, SEED_BRANDS, SEED_PHYSICAL, SEED_DIGITAL } from '../src/data/seed-catalog.js';
import { SEED_COURSES } from '../src/data/seed-courses.js';
import { SEED_USERS } from '../src/data/seed-users.js';
import { DEFAULT_MIN_STOCK } from '../src/data/seeder.js';

const OUTPUT = new URL('../backend/src/main/resources/db/migration/V2__datos_iniciales.sql', import.meta.url);
const FILES_DIR = 'assets/files/';
const DIGITAL_BRAND = 'OmniMelody Ediciones';
const COURSE_BRAND = 'OmniMelody Aula';
const COURSE_CATEGORY = 'cursos';
const ROLES = ['ADMIN', 'CLIENTE'];
const PRESENTATION_FIELDS = ['visual', 'tono', 'etiqueta', 'imagenes', 'ajusteImagen'];

const sql = value => {
  if (value === null || value === undefined) return 'NULL';
  if (typeof value === 'number' || typeof value === 'boolean') return String(value);
  return `'${String(value).replaceAll("'", "''")}'`;
};
const row = values => `(${values.map(sql).join(', ')})`;
const insert = (table, columns, rows) => `INSERT INTO ${table} (${columns.join(', ')}) VALUES\n  ${rows.map(row).join(',\n  ')};\n`;

const categoryId = Object.fromEntries(SEED_CATEGORIES.map((c, i) => [c.clave, i + 1]));
const brandId = Object.fromEntries(SEED_BRANDS.map((name, i) => [name, i + 1]));

function presentation(seed) {
  const picked = Object.fromEntries(PRESENTATION_FIELDS.filter(f => seed[f] !== undefined).map(f => [f, seed[f]]));
  return JSON.stringify({ imagenes: [], ...picked });
}

function products() {
  const physical = SEED_PHYSICAL.map(s => ({ ...s, tipo: 'FISICO' }));
  const digital = SEED_DIGITAL.map(s => ({ ...s, marca: DIGITAL_BRAND, tipo: 'DIGITAL' }));
  const courses = SEED_COURSES.map(s => ({ ...s, marca: COURSE_BRAND, categoria: COURSE_CATEGORY, tipo: 'AUDIOVISUAL' }));
  return [...physical, ...digital, ...courses].sort((a, b) => a.idPrototipo - b.idPrototipo);
}

function usersSql(hashes) {
  const users = SEED_USERS.map((u, i) => [i + 1, ROLES.indexOf(u.rol) + 1, u.nombres, u.apellidos, u.dni, u.email, u.usuario, hashes[u.rol], u.telefono]);
  const byRole = rol => SEED_USERS.flatMap((u, i) => (u.rol === rol ? [[i + 1]] : []));
  return insert('usuario', ['id_usuario', 'id_rol', 'nombres', 'apellidos', 'dni', 'email', 'usuario', 'contrasena_hash', 'telefono'], users)
    + insert('administrador', ['id_usuario'], byRole('ADMIN'))
    + insert('cliente', ['id_usuario'], byRole('CLIENTE'));
}

function catalogSql() {
  const list = products();
  const productRows = list.map(p => [p.idPrototipo, categoryId[p.categoria], brandId[p.marca], p.nombre, p.descripcion, p.precio, p.precioAnterior ?? null, p.tipo, p.tipoInstrumento ?? '', p.familia ?? '', presentation(p)]);
  const physical = list.filter(p => p.tipo === 'FISICO');
  return insert('categoria', ['id_categoria', 'id_categoria_padre', 'nombre', 'descripcion'],
    SEED_CATEGORIES.map((c, i) => [i + 1, c.padre ? categoryId[c.padre] : null, c.nombre, c.descripcion]))
    + insert('marca', ['id_marca', 'nombre'], SEED_BRANDS.map((name, i) => [i + 1, name]))
    + insert('producto', ['id_producto', 'id_categoria', 'id_marca', 'nombre', 'descripcion', 'precio', 'precio_anterior', 'tipo_producto', 'tipo_instrumento', 'familia', 'presentacion'], productRows)
    + insert('producto_digital', ['id_producto', 'formato', 'numero_paginas', 'url_archivo'],
      list.filter(p => p.tipo === 'DIGITAL').map(p => [p.idPrototipo, 'PDF', p.numeroPaginas, `${FILES_DIR}${p.archivo}.pdf`]))
    + insert('material_audiovisual', ['id_producto', 'formato', 'duracion_min', 'url_archivo', 'video_id', 'video_titulo', 'capitulos'],
      list.filter(p => p.tipo === 'AUDIOVISUAL').map(p => [p.idPrototipo, 'VIDEO + PDF', p.duracionMin, `${FILES_DIR}${p.archivo}.pdf`, p.videoId, p.videoTitulo, JSON.stringify(p.capitulos)]))
    + insert('inventario', ['id_producto', 'stock', 'stock_minimo'], physical.map(p => [p.idPrototipo, p.stock, DEFAULT_MIN_STOCK]))
    + insert('alerta_stock', ['id_producto', 'stock_actual', 'stock_minimo'],
      physical.filter(p => p.stock <= DEFAULT_MIN_STOCK).map(p => [p.idPrototipo, p.stock, DEFAULT_MIN_STOCK]));
}

function main([adminHash, clienteHash]) {
  if (!adminHash?.startsWith('$2') || !clienteHash?.startsWith('$2')) {
    throw new Error('Pasa los hashes BCrypt de admin y cliente como argumentos');
  }
  const header = '-- Generado por tools/generate-seed-sql.js desde src/data/. No editar a mano.\n\n';
  const body = insert('rol', ['id_rol', 'nombre'], ROLES.map((r, i) => [i + 1, r])) + usersSql({ ADMIN: adminHash, CLIENTE: clienteHash }) + catalogSql();
  writeFileSync(OUTPUT, header + body);
  console.log(`Escrito ${OUTPUT.pathname}`);
}

main(process.argv.slice(2));
