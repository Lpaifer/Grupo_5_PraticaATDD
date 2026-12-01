import unittest
from pathlib import Path
from tempfile import TemporaryDirectory

from af_ml.modelo import MIN_ACCURACY, ativo, treinar


class ModeloTest(unittest.TestCase):
    def test_treina_valida_e_ativa_nova_versao(self):
        with TemporaryDirectory() as raiz:
            volume = Path(raiz)
            resultado = treinar(volume, "teste-v2", "comunicacao-v2")
            modelo, meta = ativo(volume, volume)
            self.assertEqual(meta["versaoModelo"], "teste-v2")
            self.assertGreaterEqual(resultado["acuracia"], MIN_ACCURACY)
            self.assertEqual(list(modelo.predict([[0, 0, 0], [10, 10, 10]])), ["BASICO", "AVANCADO"])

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
