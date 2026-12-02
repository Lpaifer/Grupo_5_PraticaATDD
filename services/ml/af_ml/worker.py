from datetime import datetime, timezone
import json
import logging
import os
from pathlib import Path
import time
from uuid import NAMESPACE_URL, UUID, uuid5

import pika

from af_ml.modelo import DATASETS, ler_json, salvar_json, treinar

JOBS = "af.training.jobs.v1"
RESULTADOS = "af.training.results.v1"
FALHAS = "af.training.dead.v1"
VOLUME = Path(os.getenv("AF_MODELS", "/models"))
LOG = logging.getLogger("af.training")


def evento(job_id, tipo, **dados):
    return {
        "eventId": str(uuid5(NAMESPACE_URL, f"{job_id}/{tipo}")),
        "jobId": job_id, "tipo": tipo,
        "ocorridoEm": datetime.now(timezone.utc).isoformat(),
        **dados,
    }


def publicar(canal, dados):
    canal.basic_publish(
        exchange="", routing_key=RESULTADOS,
        body=json.dumps(dados).encode("utf-8"),
        properties=pika.BasicProperties(
            content_type="application/json", delivery_mode=2,
            message_id=dados["eventId"], correlation_id=dados["jobId"]
        ),
        mandatory=True,
    )


def processar(job_id, dataset):
    recibo = VOLUME / "resultados" / f"{job_id}.json"
    if recibo.exists():
        return ler_json(recibo)
    for tentativa in range(1, 4):
        try:
            meta = treinar(VOLUME, f"ml-{job_id}", dataset)
        except (OSError, ValueError):
            LOG.exception("Falha no job %s, tentativa %s", job_id, tentativa)
            time.sleep(tentativa)
        else:
            fim = evento(job_id, "training.completed.v1", versaoModelo=meta["versaoModelo"],
                          acuracia=meta["acuracia"], metricasPorClasse=meta["metricasPorClasse"])
            salvar_json(recibo, fim)
            return fim
    fim = evento(job_id, "training.failed.v1", codigoErro="TREINO_FALHOU")
    salvar_json(recibo, fim)
    return fim


def receber(canal, entrega, _propriedades, corpo):
    try:
        pedido = json.loads(corpo)
        job_id = str(UUID(pedido["jobId"]))
        dataset = pedido["versaoDataset"]
        if pedido["tipo"] != "training.requested.v1" or dataset not in DATASETS:
            raise ValueError("Pedido incompatível")
    except (ValueError, KeyError, TypeError, AttributeError):
        LOG.warning("Mensagem de treinamento inválida enviada à fila de falhas")
        canal.basic_reject(entrega.delivery_tag, requeue=False)
        return
    publicar(canal, evento(job_id, "training.started.v1"))
    publicar(canal, processar(job_id, dataset))
    canal.basic_ack(entrega.delivery_tag)
    LOG.info("Resultado confirmado para job %s", job_id)


def consumir():
    credenciais = pika.PlainCredentials(os.getenv("AF_AMQP_USER", "af"), os.environ["AF_AMQP_PASSWORD"])
    configuracao = pika.ConnectionParameters(
        os.getenv("AF_AMQP_HOST", "rabbitmq"), credentials=credenciais,
        heartbeat=60, blocked_connection_timeout=15,
    )
    while True:
        try:
            with pika.BlockingConnection(configuracao) as conexao:
                canal = conexao.channel()
                canal.queue_declare(FALHAS, durable=True)
                canal.queue_declare(JOBS, durable=True, arguments={
                    "x-dead-letter-exchange": "", "x-dead-letter-routing-key": FALHAS,
                })
                canal.queue_declare(RESULTADOS, durable=True, arguments={
                    "x-dead-letter-exchange": "", "x-dead-letter-routing-key": FALHAS,
                })
                canal.confirm_delivery()
                canal.basic_qos(prefetch_count=1)
                canal.basic_consume(JOBS, on_message_callback=receber)
                LOG.info("Aguardando solicitações")
                canal.start_consuming()
        except (pika.exceptions.AMQPError, OSError):
            LOG.exception("Worker reconectando ao RabbitMQ")
            time.sleep(3)


if __name__ == "__main__":
    logging.basicConfig(level=logging.INFO)
    logging.getLogger("pika").setLevel(logging.WARNING)
    consumir()
