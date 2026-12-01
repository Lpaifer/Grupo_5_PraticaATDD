package org.example.grupo_5_praticaatdd.af;

import br.af.security.TokensAf;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.interfaces.RSAPrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import org.example.grupo_5_praticaatdd.api.dto.AlunoResponse;
import org.example.grupo_5_praticaatdd.service.AlunoService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@Profile("af")
class IdentidadeAf {
    private static final long DURACAO_SEGUNDOS = 1800;
    private final JdbcClient banco;
    private final AlunoService alunos;
    private final RSAPrivateKey chave;
    private final BCryptPasswordEncoder senhas = new BCryptPasswordEncoder();
    private final String hashInexistente = senhas.encode("conta-inexistente-af");

    IdentidadeAf(JdbcClient banco, AlunoService alunos, @Value("${af.chaves.privada}") String arquivo)
            throws IOException, GeneralSecurityException {
        this.banco = banco;
        this.alunos = alunos;
        chave = (RSAPrivateKey) KeyFactory.getInstance("RSA")
                .generatePrivate(new PKCS8EncodedKeySpec(TokensAf.lerPem(arquivo, "PRIVATE KEY")));
    }

    record Credenciais(@NotBlank @Size(max = 80) String login, @NotBlank @Size(max = 64) String senha) { }
    record Sessao(String token, String nome, String perfil, long expiraEmSegundos) { }
    private record Conta(String nome, String hash, String perfil) { }

    @PostMapping("/api/auth/login")
    Sessao login(@Valid @RequestBody Credenciais dados) throws JOSEException {
        var conta = banco.sql("select nome, senha_hash, perfil from af_contas where login = ?")
                .param(dados.login())
                .query((rs, n) -> new Conta(rs.getString(1), rs.getString(2), rs.getString(3))).optional();
        boolean senhaValida = senhas.matches(dados.senha(), conta.map(Conta::hash).orElse(hashInexistente));
        if (!senhaValida || conta.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciais inválidas");
        }
        Conta usuario = conta.get();
        Instant agora = Instant.now();
        var claims = new JWTClaimsSet.Builder().issuer(TokensAf.EMISSOR).audience(TokensAf.PUBLICO)
                .subject(dados.login()).issueTime(Date.from(agora))
                .expirationTime(Date.from(agora.plusSeconds(DURACAO_SEGUNDOS)))
                .claim("roles", List.of(usuario.perfil())).build();
        var jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).type(JOSEObjectType.JWT).build(), claims);
        jwt.sign(new RSASSASigner(chave));
        return new Sessao(jwt.serialize(), usuario.nome(), usuario.perfil(), DURACAO_SEGUNDOS);
    }

    @GetMapping("/api/perfil")
    AlunoResponse perfil(@AuthenticationPrincipal Jwt token) {
        Long alunoId = banco.sql("select aluno_id from af_contas where login = ? and aluno_id is not null")
                .param(token.getSubject()).query(Long.class).optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Perfil não encontrado"));
        return alunos.buscar(alunoId);
    }
}
