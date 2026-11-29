import { test } from 'node:test';
import assert from 'node:assert/strict';
import { chapterList } from '../../src/ui/views/learn-course.js';

const course = { capitulos: ['Postura', 'Acordes', 'Ritmo', 'Canción'] };

test('la barra de progreso no usa estilos en línea (los bloquea la CSP)', () => {
  const markup = String(chapterList(course, { owned: true, completados: [0], porcentaje: 25 }));

  assert.doesNotMatch(markup, /style=/);
  assert.match(markup, /data-progress="25"/);
});

test('sin compra no se muestra barra de progreso', () => {
  const markup = String(chapterList(course, { owned: false }));

  assert.doesNotMatch(markup, /data-progress/);
});
