import { expect, test } from '@playwright/test';

// Casos frontera de QA contra la API, con los participantes sintéticos.
// Ver qa/casos/datos-sinteticos.md.

const fronteras = [
  { id: 1, puntos: 999, nivel: 'BRONCE', faltan: 1, caso: '999 puntos sigue en Bronce' },
  { id: 2, puntos: 1000, nivel: 'PLATA', faltan: 4000, caso: '1.000 puntos pasa a Plata' },
  { id: 3, puntos: 4999, nivel: 'PLATA', faltan: 1, caso: '4.999 puntos sigue en Plata' },
  { id: 4, puntos: 5000, nivel: 'ORO', faltan: null, caso: '5.000 puntos pasa a Oro' },
];

for (const f of fronteras) {
  test(`${f.caso}`, { tag: ['@PIL-12', '@CA-02'] }, async ({ request }) => {
    const respuesta = await request.get(`/participantes/${f.id}/nivel`);
    expect(respuesta.status()).toBe(200);
    const cuerpo = await respuesta.json();
    expect(cuerpo.puntos).toBe(f.puntos);
    expect(cuerpo.nivel.codigo).toBe(f.nivel);
    expect(cuerpo.puntosParaSiguiente).toBe(f.faltan);
  });
}

test(
  'los puntos de hace 12 meses y un día no cuentan',
  { tag: ['@PIL-12', '@CA-03'] },
  async ({ request }) => {
    const cuerpo = await (await request.get('/participantes/5/nivel')).json();
    expect(cuerpo.puntos).toBe(900);
    expect(cuerpo.nivel.codigo).toBe('BRONCE');
  },
);

test('los puntos caducados no cuentan', { tag: ['@PIL-12', '@CA-04'] }, async ({ request }) => {
  const cuerpo = await (await request.get('/participantes/6/nivel')).json();
  expect(cuerpo.puntos).toBe(1000);
  expect(cuerpo.nivel.codigo).toBe('PLATA');
});

test(
  'un participante dado de baja no tiene nivel',
  { tag: ['@PIL-12', '@CA-05'] },
  async ({ request }) => {
    const respuesta = await request.get('/participantes/7/nivel');
    expect(respuesta.status()).toBe(404);
    expect((await respuesta.json()).codigo).toBe('PARTICIPANTE_SIN_NIVEL');
  },
);

test(
  'el catálogo devuelve Bronce, Plata y Oro',
  { tag: ['@PIL-13', '@CA-01'] },
  async ({ request }) => {
    const niveles = await (await request.get('/niveles')).json();
    expect(niveles.map((n: { codigo: string }) => n.codigo)).toEqual(['BRONCE', 'PLATA', 'ORO']);
  },
);
