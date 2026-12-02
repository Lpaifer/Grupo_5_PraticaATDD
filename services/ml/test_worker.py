import json
import unittest
from pathlib import Path
from tempfile import TemporaryDirectory
from unittest.mock import Mock, patch

from af_ml import worker
from af_ml.modelo import ler_json


class WorkerTest(unittest.TestCase):
    def test_publica_metricas_e_reentrega_preserva_resultado(self):
        with TemporaryDirectory() as raiz, patch.object(worker, "VOLUME", Path(raiz)):
            canal = Mock()
            pedido = b'{"jobId":"3478b79e-3a44-49aa-9cbc-29daa065bcf5","tipo":"training.requested.v1","versaoDataset":"comunicacao-v2"}'
            worker.receber(canal, Mock(delivery_tag=1), None, pedido)
            fim = json.loads(canal.basic_publish.call_args.kwargs["body"])
            self.assertEqual(fim["tipo"], "training.completed.v1")
            self.assertEqual(len(fim["metricasPorClasse"]), 3)
            meta = ler_json(Path(raiz) / f'{fim["versaoModelo"]}.json')
            self.assertEqual(fim["metricasPorClasse"], meta["metricasPorClasse"])
            canal.basic_ack.assert_called_once_with(1)
            with patch.object(worker, "treinar", side_effect=AssertionError("não deve retreinar")):
                worker.receber(canal, Mock(delivery_tag=2), None, pedido)
            repetido = json.loads(canal.basic_publish.call_args.kwargs["body"])
            self.assertEqual(repetido, fim)


if __name__ == "__main__":
    unittest.main()
