package br.af.ia;

import br.af.security.TokensAf;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@SpringBootApplication
@EnableScheduling
public class IaApplication {
    public static void main(String[] args) { SpringApplication.run(IaApplication.class, args); }

    @Bean
    SecurityFilterChain seguranca(HttpSecurity http, @Value("${af.chave.publica}") String arquivo) throws Exception {
        var decoder = TokensAf.decoder(arquivo);
        return http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.requestMatchers("/actuator/health", "/error").permitAll()
                        .requestMatchers("/api/ia/planos", "/api/ia/planos/**").hasRole("COLABORADOR")
                        .requestMatchers("/api/ia/fontes", "/api/ia/fontes/*", "/api/ia/recomendacoes").authenticated()
                        .anyRequest().denyAll())
                .oauth2ResourceServer(server -> server.jwt(jwt -> jwt
                        .decoder(decoder).jwtAuthenticationConverter(TokensAf.autoridades())))
                .build();
    }

    @Bean
    Orientacao orientacao(Orientacao.Indice indice, Orientacao.Aprendizagem aprendizagem,
                          Orientacao.Assistente assistente, Orientacao.Planos planos) {
        return new Orientacao(indice, aprendizagem, assistente, planos);
    }
}
