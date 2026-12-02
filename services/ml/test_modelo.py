import unittest
from pathlib import Path
from tempfile import TemporaryDirectory

from af_ml.modelo import MIN_ACCURACY, NIVEIS, ativo, ler_json, metricas_por_classe, treinar


class ModeloTest(unittest.TestCase):
    def test_probabilidade_da_classe_no_contrato(self):
        from unittest.mock import Mock, patch
        from af_ml.api import Notas, prever

        classes = ["INTERMEDIARIO", "AVANCADO", "BASICO"]
        for indice, nivel in enumerate(classes):
            modelo = Mock(classes_=classes)
            modelo.predict.return_value = [nivel]
            distribuicao = [0.15, 0.15, 0.15]
            distribuicao[indice] = 0.7
            modelo.predict_proba.return_value = [distribuicao]
            with patch("af_ml.api.modelo_atual", return_value=(modelo, {"versaoModelo": "teste"})):
                resultado = prever(Notas(teoria=5, pratica=5, aplicacao=5))
                self.assertEqual(resultado.model_dump(), {
                    "nivel": nivel, "versaoModelo": "teste", "probabilidade": 0.7
                })
                modelo.predict_proba.assert_called_once_with([[5, 5, 5]])

    def test_http_com_modelo_treinado(self):
        import json
        import socket
        from threading import Thread
        from time import monotonic, sleep
        from urllib.error import HTTPError
        from urllib.request import Request, urlopen
        from unittest.mock import patch
        import uvicorn
        from af_ml import api

        with TemporaryDirectory() as raiz, socket.socket() as porta:
            volume = Path(raiz)
            treinar(volume, "http-v1", "comunicacao-v1")
            porta.bind(("127.0.0.1", 0))
            porta.listen()
            porta.setblocking(False)
            servidor = uvicorn.Server(uvicorn.Config(api.app, log_level="error"))
            tarefa = Thread(target=servidor.run, kwargs={"sockets": [porta]}, daemon=True)

            def post(notas):
                req = Request(f"http://127.0.0.1:{porta.getsockname()[1]}/predict",
                              data=json.dumps(notas).encode(), headers={"Content-Type": "application/json"})
                with urlopen(req, timeout=4) as resposta:
                    return json.load(resposta)

            with patch.object(api, "VOLUME", volume):
                tarefa.start()
                try:
                    prazo = monotonic() + 5
                    while not servidor.started and monotonic() < prazo:
                        sleep(0.02)
                    self.assertTrue(servidor.started)
                    modelo, _ = ativo(volume, volume)
                    for nota in [0, 5, 10]:
                        resultado = post(dict.fromkeys(["teoria", "pratica", "aplicacao"], nota))
                        linha = [[nota] * 3]
                        nivel = modelo.predict(linha)[0]
                        indice = list(modelo.classes_).index(nivel)
                        self.assertEqual(resultado, {"nivel": nivel, "versaoModelo": "http-v1",
                                         "probabilidade": modelo.predict_proba(linha)[0][indice]})
                    with self.assertRaises(HTTPError) as falha:
                        post({"teoria": 11, "pratica": 0, "aplicacao": 0})
                    self.assertEqual(falha.exception.code, 422)
                finally:
                    servidor.should_exit = True
                    tarefa.join(timeout=5)

    def test_treina_valida_e_ativa_nova_versao(self):
        with TemporaryDirectory() as raiz:
            volume = Path(raiz)
            resultado = treinar(volume, "teste-v2", "comunicacao-v2")
            modelo, meta = ativo(volume, volume)
            self.assertEqual(meta["versaoModelo"], "teste-v2")
            self.assertGreaterEqual(resultado["acuracia"], MIN_ACCURACY)
            metricas = resultado["metricasPorClasse"]
            self.assertEqual([m["nivel"] for m in metricas], list(NIVEIS))
            self.assertEqual(sum(m["suporte"] for m in metricas), resultado["amostrasTeste"])
            self.assertAlmostEqual(sum(m["acertos"] for m in metricas) / resultado["amostrasTeste"],
                                   resultado["acuracia"], places=4)
            self.assertEqual(meta["metricasPorClasse"], metricas)
            self.assertEqual(ler_json(volume / "teste-v2.json"), resultado)
            self.assertEqual(list(modelo.predict([[0, 0, 0], [10, 10, 10]])), ["BASICO", "AVANCADO"])

    def test_metricas_revelam_destino_dos_erros(self):
        metricas = metricas_por_classe(
            ["BASICO", "BASICO", "INTERMEDIARIO", "INTERMEDIARIO", "AVANCADO"],
            ["BASICO", "INTERMEDIARIO", "INTERMEDIARIO", "AVANCADO", "AVANCADO"],
        )
        basico, intermediario, avancado = metricas
        self.assertEqual((basico["precisao"], basico["recall"], basico["f1"]), (1.0, 0.5, 0.6667))
        self.assertEqual((intermediario["precisao"], intermediario["recall"], intermediario["f1"]), (0.5, 0.5, 0.5))
        self.assertEqual((avancado["precisao"], avancado["recall"], avancado["f1"]), (0.5, 1.0, 0.6667))
        self.assertEqual(basico["previsoes"], {"BASICO": 1, "INTERMEDIARIO": 1, "AVANCADO": 0})
        self.assertEqual((basico["suporte"], basico["acertos"], basico["erros"]), (2, 1, 1))

    def test_classe_sem_previsoes_tem_metricas_finitas(self):
        metricas = metricas_por_classe(list(NIVEIS), ["BASICO"] * 3)
        self.assertEqual(metricas[1]["precisao"], 0)
        self.assertEqual(metricas[2]["f1"], 0)

    def test_treino_invalido_preserva_versao_ativa(self):
        with TemporaryDirectory() as raiz:
            volume = Path(raiz)
            treinar(volume, "anterior", "comunicacao-v1")
            with self.assertRaises(KeyError):
                treinar(volume, "invalido", "dataset-desconhecido")
            _, meta = ativo(volume, volume)
            self.assertEqual(meta["versaoModelo"], "anterior")


if __name__ == "__main__":
    unittest.main()
