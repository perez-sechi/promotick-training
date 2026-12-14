package com.promotick.plataforma.programa.api.seguridad;

import com.promotick.plataforma.programa.api.BaseApiConfig;
import com.promotick.plataforma.programa.api.Problemas;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.Curve;
import com.nimbusds.jose.jwk.ECKey;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.proc.JWSVerificationKeySelector;
import com.nimbusds.jose.proc.SecurityContext;
import com.nimbusds.jwt.proc.DefaultJWTProcessor;
import java.security.KeyFactory;
import java.security.interfaces.ECPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.firewall.RequestRejectedHandler;
import tools.jackson.databind.ObjectMapper;

/**
 * PLAT-2 · F5 · sólo el Gateway llama a getProgramByDomain (D-06, D-08; duda P-02). 401 y 403 se deciden antes
 * de mirar el dominio (R10), y el 403 es el mismo exista o no el dominio (CA-17). Tolerancia de reloj 0 s (D-07).
 */
@Configuration
@EnableConfigurationProperties(SeguridadProperties.class)
public class SeguridadConfig {

    @Bean
    SecurityFilterChain seguridad(HttpSecurity http, SeguridadProperties props, AuthenticationEntryPoint sinToken,
            AccessDeniedHandler prohibido) throws Exception {
        http.csrf(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers(BaseApiConfig.BASE + "/domains/**").access((auth, contexto) ->
                                new AuthorizationDecision(auth.get() instanceof JwtAuthenticationToken jwt
                                        && esLlamadorPermitido(jwt, props)))
                        .anyRequest().denyAll())
                .oauth2ResourceServer(o -> o.jwt(j -> { })
                        .authenticationEntryPoint(sinToken)
                        .accessDeniedHandler(prohibido))
                .exceptionHandling(e -> e.authenticationEntryPoint(sinToken).accessDeniedHandler(prohibido));
        return http.build();
    }

    /**
     * El llamador se identifica por el claim de identidad ({@code azp}). Algunos emisores dejan el cliente sólo en
     * {@code sub}: se acepta también, para no rechazar al Gateway cuando su token llega así.
     */
    private static boolean esLlamadorPermitido(JwtAuthenticationToken jwt, SeguridadProperties props) {
        return props.llamadoresPermitidos().contains(jwt.getToken().getClaimAsString(props.claimIdentidad()))
                || props.llamadoresPermitidos().contains(jwt.getToken().getSubject());
    }

    @Bean
    JwtDecoder jwtDecoder(SeguridadProperties props, Clock reloj) throws Exception {
        if (props.llavePublica() == null || props.llavePublica().isBlank()) {
            // Sin llave configurada (P-02 abierta) no se acepta ningún token: todo da 401.
            return token -> {
                throw new BadJwtException("promotick.seguridad.llave-publica sin configurar");
            };
        }
        ECPublicKey llave = (ECPublicKey) KeyFactory.getInstance("EC")
                .generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(props.llavePublica())));
        // NimbusJwtDecoder.withPublicKey sólo admite RSA: el procesador de Nimbus se arma a mano para ES256.
        DefaultJWTProcessor<SecurityContext> procesador = new DefaultJWTProcessor<>();
        procesador.setJWSKeySelector(new JWSVerificationKeySelector<>(JWSAlgorithm.ES256,
                new ImmutableJWKSet<>(new JWKSet(new ECKey.Builder(Curve.P_256, llave).build()))));
        // Sin el verificador de Nimbus, que tolera 60 s: exp y nbf los mira JwtTimestampValidator (D-07).
        procesador.setJWTClaimsSetVerifier((claims, contexto) -> { });
        NimbusJwtDecoder decoder = new NimbusJwtDecoder(procesador);
        JwtTimestampValidator tiempo = new JwtTimestampValidator(Duration.ZERO);
        tiempo.setClock(reloj);
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(tiempo, new JwtIssuerValidator(props.emisor())));
        return decoder;
    }

    @Bean
    AuthenticationEntryPoint sinToken(ObjectMapper json) {
        return (peticion, respuesta, ex) -> {
            respuesta.setHeader("WWW-Authenticate", "Bearer");
            Problemas.escribir(json, peticion, respuesta, HttpStatus.UNAUTHORIZED, "unauthorized",
                    "Token ausente o inválido", null);
        };
    }

    /** Mismo cuerpo para cualquier dominio: no revela si existe (D-08). */
    @Bean
    AccessDeniedHandler prohibido(ObjectMapper json) {
        return (peticion, respuesta, ex) -> Problemas.escribir(json, peticion, respuesta, HttpStatus.FORBIDDEN,
                "forbidden", "Llamador no autorizado", "Esta operación sólo la puede invocar el Gateway.");
    }

    /** El firewall rechaza {@code ..}, {@code //} o {@code %2F}: 400 con Problem (D-03, D-12; duda P-04). */
    @Bean
    RequestRejectedHandler rechazada(ObjectMapper json) {
        return (peticion, respuesta, ex) -> Problemas.escribir(json, peticion, respuesta, HttpStatus.BAD_REQUEST,
                "invalid-domain", "Dominio no válido", null);
    }
}
