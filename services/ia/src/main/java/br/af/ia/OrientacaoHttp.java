package br.af.ia;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/ia")
class OrientacaoHttp {
    private static final Logger LOG = LoggerFactory.getLogger(OrientacaoHttp.class);
    private final Orientacao orientacao;

    OrientacaoHttp(Orientacao orientacao) { this.orientacao = orientacao; }

    record Objetivo(@NotBlank @Size(max = 500) String objetivo,
                    @Size(min = 1, max = 20) List<@NotBlank @Size(max = 40) String> guias) { }
    record Solicitacao(@NotBlank @Size(max = 500) String objetivo, @NotNull Boolean autorizaLeitura) { }
    record Decisao(@NotNull Boolean aprovado) { }
    record Progresso(@NotNull Boolean concluida) { }

    @GetMapping("/fontes")
    List<Orientacao.Fonte> fontes() { return orientacao.fontes(); }

    @GetMapping("/fontes/{id}")
    Orientacao.Fonte fonte(@PathVariable String id) { return orientacao.fonte(id); }

    @PostMapping("/recomendacoes")
    Orientacao.Recomendacao recomendar(@AuthenticationPrincipal Jwt token, @Valid @RequestBody Objetivo entrada) {
        var guias = entrada.guias() == null ? Set.<String>of() : Set.copyOf(entrada.guias());
        return orientacao.recomendar(identidade(token), entrada.objetivo(), guias);
    }

    @PostMapping("/planos")
    ResponseEntity<Orientacao.Plano> propor(@AuthenticationPrincipal Jwt token,
                                           @Valid @RequestBody Solicitacao entrada) {
        var plano = orientacao.propor(identidade(token), entrada.objetivo(), entrada.autorizaLeitura());
        return ResponseEntity.created(URI.create("/api/ia/planos/" + plano.id())).body(plano);
    }

    @GetMapping("/planos")
    List<Orientacao.Plano> listar(@AuthenticationPrincipal Jwt token) {
        return orientacao.listar(token.getSubject());
    }

    @GetMapping("/planos/{id}")
    Orientacao.Plano buscar(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
        return orientacao.buscar(token.getSubject(), id);
    }

    @PostMapping("/planos/{id}/decisao")
    Orientacao.Plano decidir(@AuthenticationPrincipal Jwt token, @PathVariable UUID id,
                             @Valid @RequestBody Decisao entrada) {
        return orientacao.decidir(token.getSubject(), id, entrada.aprovado());
    }

    @PatchMapping("/planos/{id}/acoes/{acaoId}")
    Orientacao.Plano concluir(@AuthenticationPrincipal Jwt token, @PathVariable UUID id, @PathVariable int acaoId,
                              @Valid @RequestBody Progresso entrada) {
        if (!entrada.concluida()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Envie a ação como concluída");
        }
        return orientacao.concluir(token.getSubject(), id, acaoId);
    }

    @ExceptionHandler(Orientacao.SemAutorizacao.class)
    ProblemDetail semAutorizacao() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "Autorize a leitura para solicitar orientação.");
    }

    @ExceptionHandler(Orientacao.NaoEncontrado.class)
    ProblemDetail naoEncontrado() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Plano ou ação não encontrado.");
    }

    @ExceptionHandler(Orientacao.FonteNaoEncontrada.class)
    ProblemDetail fonteNaoEncontrada() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Guia não encontrado ou ainda não indexado.");
    }

    @ExceptionHandler(Orientacao.Conflito.class)
    ProblemDetail conflito() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "O estado atual do plano impede esta operação.");
    }

    @ExceptionHandler(Orientacao.Indisponivel.class)
    ProblemDetail indisponivel(Orientacao.Indisponivel exception) {
        if (exception.getCause() != null) {
            LOG.warn("Integração de IA indisponível: {}", exception.getCause().getClass().getSimpleName());
        }
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage());
    }

    private Orientacao.Identidade identidade(Jwt token) {
        return new Orientacao.Identidade(token.getSubject(), token.getTokenValue());
    }
}
