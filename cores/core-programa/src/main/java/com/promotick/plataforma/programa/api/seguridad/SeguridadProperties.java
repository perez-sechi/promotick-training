package com.promotick.plataforma.programa.api.seguridad;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Identidad del llamador (D-06; duda P-02): emisor, llave pública ES256 (X.509 en Base64), claim que lleva la
 * identidad y la lista de llamadores permitidos (sólo el Gateway).
 */
@ConfigurationProperties("promotick.seguridad")
public record SeguridadProperties(String emisor, String llavePublica, String claimIdentidad,
        List<String> llamadoresPermitidos) {
}
