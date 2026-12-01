package br.af.treinamento;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.net.URI;
import java.util.List;
import java.util.UUID;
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
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/treinamentos")
class TreinamentosHttp {
    private final Treinamentos treinamentos;

    TreinamentosHttp(Treinamentos treinamentos) { this.treinamentos = treinamentos; }

    record Entrada(@NotBlank String versaoDataset) { }

    @PostMapping
    ResponseEntity<Treinamentos.Job> solicitar(@AuthenticationPrincipal Jwt token,
            @RequestHeader("Idempotency-Key") String chave, @Valid @RequestBody Entrada entrada) {
        return aceitar(treinamentos.solicitar(token.getSubject(), chave, entrada.versaoDataset()));
    }

    @PostMapping("/{id}/retentativas")
    ResponseEntity<Treinamentos.Job> tentarNovamente(@AuthenticationPrincipal Jwt token, @PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String chave) {
        return aceitar(treinamentos.tentarNovamente(token.getSubject(), id, chave));
    }

    private static ResponseEntity<Treinamentos.Job> aceitar(Treinamentos.Job job) {
        return ResponseEntity.accepted().location(URI.create("/api/treinamentos/" + job.jobId())).body(job);
    }

    @GetMapping
    List<Treinamentos.Job> listar(@AuthenticationPrincipal Jwt token) {
        return treinamentos.listar(token.getSubject());
    }

    @GetMapping("/{id}")
    Treinamentos.Job buscar(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
        return treinamentos.buscar(token.getSubject(), id)
                .orElseThrow(Treinamentos.NaoEncontrado::new);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail entradaInvalida(IllegalArgumentException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(Treinamentos.ChaveEmUso.class)
    ProblemDetail chaveEmUso() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Chave utilizada em outra solicitação");
    }

    @ExceptionHandler(Treinamentos.NaoEncontrado.class)
    ProblemDetail naoEncontrado() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Solicitação não encontrada");
    }

    @ExceptionHandler(Treinamentos.RetentativaInvalida.class)
    ProblemDetail retentativaInvalida() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "A nova tentativa exige um treino com falha");
    }
}
