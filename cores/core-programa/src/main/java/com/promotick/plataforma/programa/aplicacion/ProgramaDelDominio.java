package com.promotick.plataforma.programa.aplicacion;

import com.promotick.plataforma.programa.dominio.EstadoPrograma;

/** Resultado de resolver un dominio: lo que devuelve {@code ProgramByDomain}. */
public record ProgramaDelDominio(String tenantId, String programId, String defaultCatalogId, EstadoPrograma status) {
}
