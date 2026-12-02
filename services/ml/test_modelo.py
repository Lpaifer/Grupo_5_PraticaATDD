import unittest
from pathlib import Path
from tempfile import TemporaryDirectory

from af_ml.modelo import MIN_ACCURACY, NIVEIS, ativo, ler_json, metricas_por_classe, treinar


class ModeloTest(unittest.TestCase):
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
