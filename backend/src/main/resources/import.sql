-- Datos SINTÉTICOS para el piloto. Fecha de referencia: 2026-10-15
-- (promotick.fecha-referencia), así que la ventana de 12 meses va del
-- 2025-10-15 al 2026-10-15, ambos inclusive. qa/casos/datos-sinteticos.md
-- explica qué caso cubre cada participante.

insert into participante (id, nombre, estado) values (1, 'Ana Sintética', 'ACTIVO');
insert into participante (id, nombre, estado) values (2, 'Bruno Sintético', 'ACTIVO');
insert into participante (id, nombre, estado) values (3, 'Carla Sintética', 'ACTIVO');
insert into participante (id, nombre, estado) values (4, 'Diego Sintético', 'ACTIVO');
insert into participante (id, nombre, estado) values (5, 'Elena Sintética', 'ACTIVO');
insert into participante (id, nombre, estado) values (6, 'Fernando Sintético', 'ACTIVO');
insert into participante (id, nombre, estado) values (7, 'Gloria Sintética', 'BAJA');
insert into participante (id, nombre, estado) values (8, 'Hugo Sintético', 'ACTIVO');

-- 1: 999 puntos -> Bronce, faltan 1 para Plata
insert into movimiento_puntos (id, participante_id, puntos, fecha_acreditacion, fecha_caducidad) values (101, 1, 500, '2026-03-10', null);
insert into movimiento_puntos (id, participante_id, puntos, fecha_acreditacion, fecha_caducidad) values (102, 1, 499, '2026-08-01', null);

-- 2: 1.000 puntos -> Plata, faltan 4.000 para Oro
insert into movimiento_puntos (id, participante_id, puntos, fecha_acreditacion, fecha_caducidad) values (201, 2, 1000, '2026-02-01', null);

-- 3: 4.999 puntos -> Plata, faltan 1 para Oro
insert into movimiento_puntos (id, participante_id, puntos, fecha_acreditacion, fecha_caducidad) values (301, 3, 3000, '2026-01-15', null);
insert into movimiento_puntos (id, participante_id, puntos, fecha_acreditacion, fecha_caducidad) values (302, 3, 1999, '2026-09-20', null);

-- 4: 5.000 puntos -> Oro, sin siguiente nivel
insert into movimiento_puntos (id, participante_id, puntos, fecha_acreditacion, fecha_caducidad) values (401, 4, 5000, '2026-04-04', null);

-- 5: ventana de 12 meses -> 900 puntos, Bronce
insert into movimiento_puntos (id, participante_id, puntos, fecha_acreditacion, fecha_caducidad) values (501, 5, 400, '2025-10-15', null); -- hace 12 meses justos: cuenta
insert into movimiento_puntos (id, participante_id, puntos, fecha_acreditacion, fecha_caducidad) values (502, 5, 500, '2026-05-01', null);
insert into movimiento_puntos (id, participante_id, puntos, fecha_acreditacion, fecha_caducidad) values (503, 5, 300, '2025-10-14', null); -- hace 12 meses y un día: NO cuenta

-- 6: caducidad -> 1.000 puntos, Plata
insert into movimiento_puntos (id, participante_id, puntos, fecha_acreditacion, fecha_caducidad) values (601, 6, 800, '2026-06-01', null);
insert into movimiento_puntos (id, participante_id, puntos, fecha_acreditacion, fecha_caducidad) values (602, 6, 400, '2026-01-10', '2026-10-14'); -- caducó ayer: NO cuenta
insert into movimiento_puntos (id, participante_id, puntos, fecha_acreditacion, fecha_caducidad) values (603, 6, 200, '2026-02-10', '2026-10-15'); -- caduca hoy: cuenta

-- 7: dado de baja con 6.000 puntos -> 404, sin nivel
insert into movimiento_puntos (id, participante_id, puntos, fecha_acreditacion, fecha_caducidad) values (701, 7, 6000, '2026-03-01', null);

-- 8: sin movimientos -> 0 puntos, Bronce, faltan 1.000 para Plata
