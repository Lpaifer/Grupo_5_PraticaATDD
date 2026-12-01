package br.af.ia;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
class AprendizagemRest implements Orientacao.Aprendizagem {
    private final RestClient cliente;

    AprendizagemRest(@Value("${af.aprendizagem.url}") String url) {
        var fabrica = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(550)).build());
        fabrica.setReadTimeout(Duration.ofSeconds(2));
        this.cliente = RestClient.builder().baseUrl(url).requestFactory(fabrica).build();
    }

    @Override
    public List<Orientacao.Curso> cursos(String token) {
        return consultar("/api/cursos", token, new ParameterizedTypeReference<>() { });
    }

    @Override
    public List<Orientacao.Resumo> historico(String token) {
        return consultar("/api/avaliacoes", token, new ParameterizedTypeReference<List<Orientacao.Resumo>>() { })
                .stream().limit(8).toList();
    }

    private <T> List<T> consultar(String rota, String token, ParameterizedTypeReference<List<T>> tipo) {
        try {
            var lista = cliente.get().uri(rota).headers(headers -> headers.setBearerAuth(token))
                    .retrieve().body(tipo);
            return lista == null ? List.of() : lista;
        } catch (RestClientException exception) {
            throw new Orientacao.Indisponivel("Não foi possível consultar Aprendizagem.", exception);
        }
    }
}
