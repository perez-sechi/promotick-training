-- PLAT-2 · programas sintéticos de qa/casos/PLAT-2-programa-por-dominio.md («Datos sintéticos»).
-- Sólo en pruebas (D-11). Hibernate lo carga tras crear el esquema (ddl-auto=create-drop).
INSERT INTO programa (id, tenant_id, dominio, catalogo_por_defecto_id, estado) VALUES ('prg_bim', 'bim', 'bim.puntos.promotick.com', 'cat_bim_main', 'ACTIVE');
INSERT INTO programa (id, tenant_id, dominio, catalogo_por_defecto_id, estado) VALUES ('prg_el-tornillo', 'el-tornillo', 'el-tornillo.puntos.promotick.com', 'cat_el-tornillo_main', 'ACTIVE');
INSERT INTO programa (id, tenant_id, dominio, catalogo_por_defecto_id, estado) VALUES ('prg_p2n01', 'p2n01', 'p2n01.puntos.promotick.com', 'cat_p2n01_main', 'SUSPENDED');
INSERT INTO programa (id, tenant_id, dominio, catalogo_por_defecto_id, estado) VALUES ('prg_p2n02', 'p2n02', 'p2n02.puntos.promotick.com', 'cat_p2n02_main', 'DECOMMISSIONED');
INSERT INTO programa (id, tenant_id, dominio, catalogo_por_defecto_id, estado) VALUES ('prg_p2n03', 'p2n03', 'aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa.puntos.promotick.com', 'cat_p2n03_main', 'ACTIVE');
