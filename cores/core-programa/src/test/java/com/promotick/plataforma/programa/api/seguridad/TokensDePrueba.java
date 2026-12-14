package com.promotick.plataforma.programa.api.seguridad;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.security.spec.ECGenParameterSpec;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.test.context.DynamicPropertyRegistry;

/**
 * PLAT-2 · tokens de servicio de qa/casos/PLAT-2-programa-por-dominio.md («Tokens de servicio»), firmados en ES256
 * con llaves generadas al arrancar la prueba: ninguna llave en el repositorio (cores/CLAUDE.md).
 * duda P-02: emisor, llave, claim de identidad y tolerancia son la propuesta D-06 y D-07; el claim de identidad
 * es {@code azp} y las propiedades {@code promotick.seguridad.*} son las del record de la spec (§2.2).
 */
public final class TokensDePrueba {

    /** «Ahora» de los casos: 2026-12-01T10:00:00-05:00. */
    public static final Instant AHORA = OffsetDateTime.of(2026, 12, 1, 10, 0, 0, 0, ZoneOffset.ofHours(-5)).toInstant();
    public static final Clock RELOJ = Clock.fixed(AHORA, ZoneOffset.ofHours(-5));

    static final String EMISOR = "https://emisor.p2n.example.com";
    static final String OTRO_EMISOR = "https://otro-emisor.p2n.example.com";
    static final String CLAIM_IDENTIDAD = "azp";
    static final String GATEWAY = "p2n-gateway";

    private static final KeyPair LLAVE = generar();
    private static final KeyPair OTRA_LLAVE = generar();

    public static final String TOK_GATEWAY = firmar(LLAVE, GATEWAY, GATEWAY, EMISOR, 0, 60);
    public static final String TOK_GATEWAY_AL_LIMITE = firmar(LLAVE, GATEWAY, GATEWAY, EMISOR, 0, 1);
    public static final String TOK_GATEWAY_CADUCADO = firmar(LLAVE, GATEWAY, GATEWAY, EMISOR, -61, -1);
    public static final String TOK_OTRA_LLAVE = firmar(OTRA_LLAVE, GATEWAY, GATEWAY, EMISOR, 0, 60);
    public static final String TOK_OTRO_EMISOR = firmar(LLAVE, GATEWAY, GATEWAY, OTRO_EMISOR, 0, 60);
    public static final String TOK_MAL_FORMADO = "p2n-no-es-un-jwt";
    public static final String TOK_CORE_PUNTOS = firmar(LLAVE, "p2n-core-puntos", "p2n-core-puntos", EMISOR, 0, 60);
    /** PLAT-22: el sub es el del Gateway, pero el llamador (azp) es core-puntos. */
    public static final String TOK_SUB_GATEWAY_AZP_CORE_PUNTOS = firmar(LLAVE, GATEWAY, "p2n-core-puntos", EMISOR, 0, 60);
    public static final String TOK_PARTICIPANTE = firmar(LLAVE, "prt_sint01", "p2n-web-puntos", EMISOR, 0, 60);

    private TokensDePrueba() {
    }

    /** Configuración de seguridad de las pruebas (propuesta D-06; duda P-02). */
    public static void propiedades(DynamicPropertyRegistry registro) {
        registro.add("promotick.seguridad.emisor", () -> EMISOR);
        registro.add("promotick.seguridad.llave-publica",
                () -> Base64.getEncoder().encodeToString(LLAVE.getPublic().getEncoded()));
        registro.add("promotick.seguridad.claim-identidad", () -> CLAIM_IDENTIDAD);
        registro.add("promotick.seguridad.llamadores-permitidos", () -> GATEWAY);
    }

    /** JWT sin firma válida que imita el X-UIRequest de CA-07: el Core no lo lee. */
    public static String uiRequest(Map<String, String> claims) {
        return b64("{\"alg\":\"ES256\",\"typ\":\"JWT\"}") + "." + b64(json(claims)) + ".firma-que-no-importa";
    }

    private static String firmar(KeyPair llave, String sub, String identidad, String emisor, long iat, long exp) {
        long ahora = AHORA.getEpochSecond();
        String cabecera = b64("{\"alg\":\"ES256\",\"typ\":\"JWT\"}");
        String cuerpo = b64("{\"iss\":\"" + emisor + "\",\"sub\":\"" + sub + "\",\"" + CLAIM_IDENTIDAD + "\":\""
                + identidad + "\",\"iat\":" + (ahora + iat) + ",\"exp\":" + (ahora + exp) + "}");
        try {
            Signature firma = Signature.getInstance("SHA256withECDSAinP1363Format");
            firma.initSign(llave.getPrivate());
            firma.update((cabecera + "." + cuerpo).getBytes(StandardCharsets.US_ASCII));
            return cabecera + "." + cuerpo + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(firma.sign());
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static KeyPair generar() {
        try {
            KeyPairGenerator g = KeyPairGenerator.getInstance("EC");
            g.initialize(new ECGenParameterSpec("secp256r1"));
            return g.generateKeyPair();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static String json(Map<String, String> claims) {
        return claims.entrySet().stream().map(e -> "\"" + e.getKey() + "\":\"" + e.getValue() + "\"")
                .collect(Collectors.joining(",", "{", "}"));
    }

    private static String b64(String s) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }
}
