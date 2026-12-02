package org.example.grupo_5_praticaatdd.af;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
@Profile("af")
class PrevisaoFastApi implements Competencias.Modelo {
    private final RestClient cliente;

    @org.springframework.beans.factory.annotation.Autowired
    PrevisaoFastApi(@Value("${af.ml.url}") String url) {
        var fabrica = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(350)).build());
        fabrica.setReadTimeout(Duration.ofMillis(1450));
        cliente = RestClient.builder().baseUrl(url).requestFactory(fabrica).build();
    }

    PrevisaoFastApi(RestClient cliente) { this.cliente = cliente; }

    @Override
    public Competencias.Previsao prever(Competencias.Notas notas) {
        try {
            var resposta = cliente.post().uri("/predict").contentType(MediaType.APPLICATION_JSON)
                    .body(notas).retrieve().body(Competencias.Previsao.class);
            if (resposta == null || resposta.nivel() == null || resposta.versaoModelo() == null
                    || resposta.probabilidade() == null || !Double.isFinite(resposta.probabilidade())
                    || resposta.probabilidade() < 0 || resposta.probabilidade() > 1
                    || resposta.versaoModelo().isBlank() || resposta.versaoModelo().length() > 100) {
                throw new IllegalStateException("Modelo retornou uma previsão incompleta");
            }
            return resposta;
        } catch (RestClientException | IllegalStateException exception) {
            throw new Competencias.ModeloIndisponivel(exception);
        }
    }
}
