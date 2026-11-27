package com.promotick.plataforma.programa.persistencia;

import com.promotick.plataforma.programa.dominio.EstadoPrograma;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Programa de la plataforma: tabla mínima con los campos de {@code ProgramByDomain} (S-01). */
@Entity
@Table(name = "programa")
public class Programa {

    @Id
    @Column(name = "id")
    private String id;

    @Column(name = "tenant_id", nullable = false)
    private String tenantId;

    @Column(name = "dominio", nullable = false, unique = true, length = 253)
    private String dominio;

    @Column(name = "catalogo_por_defecto_id", nullable = false)
    private String catalogoPorDefectoId;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false)
    private EstadoPrograma estado;

    /** Para JPA. */
    protected Programa() {
    }

    public String getId() { return id; }
    public String getTenantId() { return tenantId; }
    public String getDominio() { return dominio; }
    public String getCatalogoPorDefectoId() { return catalogoPorDefectoId; }
    public EstadoPrograma getEstado() { return estado; }
}
