package org.example.grupo_5_praticaatdd.af;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("af")
@RequestMapping("/api/avaliacoes")
class CompetenciasHttp {
    private final Competencias competencias;

    CompetenciasHttp(Competencias.Avaliacoes repositorio, Competencias.Modelo modelo) {
        competencias = new Competencias(repositorio, modelo);
    }

    record Entrada(@NotBlank String competencia, @NotNull @Min(0) @Max(10) Integer teoria,
                   @NotNull @Min(0) @Max(10) Integer pratica, @NotNull @Min(0) @Max(10) Integer aplicacao) { }

    @PostMapping
    ResponseEntity<Competencias.Avaliacao> criar(@AuthenticationPrincipal Jwt token,
                                                 @Valid @RequestBody Entrada entrada) {
        var notas = new Competencias.Notas(entrada.teoria(), entrada.pratica(), entrada.aplicacao());
        var criada = competencias.registrar(token.getSubject(), entrada.competencia(), notas);
        return ResponseEntity.created(URI.create("/api/avaliacoes/" + criada.id())).body(criada);
    }

    @GetMapping
    List<Competencias.Avaliacao> listar(@AuthenticationPrincipal Jwt token) {
        return competencias.historico(token.getSubject());
    }

    @GetMapping("/{id}")
    Competencias.Avaliacao buscar(@AuthenticationPrincipal Jwt token, @PathVariable long id) {
        return competencias.buscar(token.getSubject(), id);
    }

    @GetMapping("/{id}/classificacoes")
    List<Competencias.Classificacao> classificacoes(@AuthenticationPrincipal Jwt token, @PathVariable long id) {
        return competencias.classificacoes(token.getSubject(), id);
    }

    @PostMapping("/{id}/classificacao")
    Competencias.Avaliacao classificar(@AuthenticationPrincipal Jwt token, @PathVariable long id) {
        return competencias.classificar(token.getSubject(), id);
    }

    @ExceptionHandler(Competencias.NaoEncontrada.class)
    ProblemDetail naoEncontrada() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Avaliação não encontrada");
    }

    @ExceptionHandler(Competencias.ModeloIndisponivel.class)
    ProblemDetail indisponivel() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "O modelo está indisponível. A avaliação foi mantida para nova tentativa.");
    }
}
