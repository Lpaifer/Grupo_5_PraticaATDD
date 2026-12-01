package br.af.treinamento;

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
public class TreinamentoApplication {
    public static void main(String[] args) {
        SpringApplication.run(TreinamentoApplication.class, args);
    }

    @Bean
    SecurityFilterChain seguranca(HttpSecurity http, @Value("${af.chave.publica}") String arquivo) throws Exception {
        var decoder = TokensAf.decoder(arquivo);
        return http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.requestMatchers("/actuator/health", "/error").permitAll()
                        .requestMatchers("/api/treinamentos", "/api/treinamentos/**").hasRole("GESTOR")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(server -> server.jwt(jwt -> jwt
                        .decoder(decoder).jwtAuthenticationConverter(TokensAf.autoridades())))
                .build();
    }

    @Bean
    Treinamentos treinamentos(Treinamentos.Jobs jobs) {
        return new Treinamentos(jobs);
    }
}
