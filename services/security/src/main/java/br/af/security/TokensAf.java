package br.af.security;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.List;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

public final class TokensAf {
    public static final String EMISSOR = "af-aprendizagem";
    public static final String PUBLICO = "af-grupo5";

    private TokensAf() { }

    public static JwtDecoder decoder(String arquivo) throws GeneralSecurityException, IOException {
        var bytes = lerPem(arquivo, "PUBLIC KEY");
        var chave = (RSAPublicKey) KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(bytes));
        var decoder = NimbusJwtDecoder.withPublicKey(chave).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(EMISSOR),
                new JwtClaimValidator<List<String>>("aud", aud -> aud != null && aud.contains(PUBLICO))));
        return decoder;
    }

    public static JwtAuthenticationConverter autoridades() {
        var grupos = new JwtGrantedAuthoritiesConverter();
        grupos.setAuthoritiesClaimName("roles");
        grupos.setAuthorityPrefix("ROLE_");
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(grupos);
        return converter;
    }

    public static byte[] lerPem(String arquivo, String tipo) throws IOException {
        String pem = Files.readString(Path.of(arquivo))
                .replace("-----BEGIN " + tipo + "-----", "")
                .replace("-----END " + tipo + "-----", "");
        return Base64.getMimeDecoder().decode(pem);
    }
}
