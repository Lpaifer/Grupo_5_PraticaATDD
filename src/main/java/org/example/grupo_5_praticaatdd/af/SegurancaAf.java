package org.example.grupo_5_praticaatdd.af;

import br.af.security.TokensAf;
import java.io.IOException;
import java.security.GeneralSecurityException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration(proxyBeanMethods = false)
class SegurancaAf {
    @Bean
    @Profile("af")
    JwtDecoder afJwtDecoder(@Value("${af.chaves.publica}") String arquivo)
            throws GeneralSecurityException, IOException {
        return TokensAf.decoder(arquivo);
    }

    @Bean
    @Profile("af")
    SecurityFilterChain segurancaDaAf(HttpSecurity http, JwtDecoder decoder) throws Exception {
        return http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health", "/actuator/info", "/actuator/prometheus", "/error").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/cursos").authenticated()
                        .requestMatchers("/api/avaliacoes", "/api/avaliacoes/**", "/api/perfil").hasRole("COLABORADOR")
                        .requestMatchers("/api/alunos", "/api/alunos/**", "/api/cursos",
                                "/api/conclusoes", "/api/ranking").hasRole("GESTOR")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(server -> server.jwt(jwt -> jwt
                        .decoder(decoder).jwtAuthenticationConverter(TokensAf.autoridades())))
                .build();
    }

    @Bean
    @Profile("!af")
    SecurityFilterChain compatibilidadeAc2(HttpSecurity http) throws Exception {
        return http.csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .build();
    }
}
