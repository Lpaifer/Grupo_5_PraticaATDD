package org.example.grupo_5_praticaatdd.af;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class PrevisaoFastApiTest {
    @Test
    void recebeProbabilidadeERecusaContratoInvalido() {
        var builder = RestClient.builder().baseUrl("http://ml");
        var servidor = MockRestServiceServer.bindTo(builder).build();
        var adaptador = new PrevisaoFastApi(builder.build());
        var notas = new Competencias.Notas(4, 5, 6);
        var base = "{\"nivel\":\"INTERMEDIARIO\",\"versaoModelo\":\"v1\"";
        for (var fim : new String[]{ ",\"probabilidade\":0.75}", "}", ",\"probabilidade\":null}",
                                    ",\"probabilidade\":-0.1}", ",\"probabilidade\":1.1}" }) {
            servidor.expect(requestTo("http://ml/predict")).andRespond(withSuccess(base + fim, MediaType.APPLICATION_JSON));
        }
        assertEquals(new Competencias.Previsao(Competencias.Nivel.INTERMEDIARIO, "v1", 0.75), adaptador.prever(notas));
        for (int i = 0; i < 4; i++) {
            assertThrows(Competencias.ModeloIndisponivel.class, () -> adaptador.prever(notas));
        }
        servidor.verify();
    }
}
