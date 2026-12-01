"""Verifica os serviços reais da AF pelo gateway. Usa apenas a biblioteca padrão."""

import argparse
import json
import os
import subprocess
import time
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen
from uuid import uuid4


class Af:
    def __init__(self, base, senha):
        self.base = base.rstrip("/")
        self.senha = senha

    def requisitar(self, rota, status=200, *, token=None, dados=None, metodo=None, chave=None):
        headers = {"Content-Type": "application/json"}
        if token:
            headers["Authorization"] = f"Bearer {token}"
        if chave:
            headers["Idempotency-Key"] = chave
        corpo = json.dumps(dados).encode() if dados is not None else None
        req = Request(self.base + rota, data=corpo, headers=headers, method=metodo)
        try:
            with urlopen(req, timeout=125) as resposta:
                recebido, bruto = resposta.status, resposta.read()
        except HTTPError as resposta:
            recebido, bruto = resposta.code, resposta.read()
        if recebido != status:
            raise AssertionError(f"{metodo or req.get_method()} {rota}: esperado {status}, veio {recebido} {bruto[:220]!r}")
        return json.loads(bruto) if bruto and bruto[:1] in (b"{", b"[") else None

    def login(self, usuario):
        dados = {"login": usuario, "senha": self.senha}
        return self.requisitar("/api/auth/login", dados=dados)["token"]


def aguardar(funcao, condicao, segundos, descricao):
    limite = time.monotonic() + segundos
    while time.monotonic() < limite:
        valor = funcao()
        if condicao(valor):
            return valor
        time.sleep(1)
    raise AssertionError(f"Tempo esgotado: {descricao}")


def compor(projeto, *comando):
    resposta = subprocess.run(["docker", "compose", "-p", projeto, *comando], stdout=subprocess.PIPE,
                              stderr=subprocess.STDOUT, text=True, encoding="utf-8", errors="replace")
    print(resposta.stdout, end="")
    resposta.check_returncode()


def repetir_resultado(projeto, job_id):
    publicar = """
import os
import sys
import pika
from af_ml.worker import VOLUME, evento, ler_json, publicar

job = sys.argv[1]
credenciais = pika.PlainCredentials('af', os.environ['AF_AMQP_PASSWORD'])
with pika.BlockingConnection(pika.ConnectionParameters('rabbitmq', credentials=credenciais)) as conn:
    canal = conn.channel()
    canal.confirm_delivery()
    publicar(canal, evento(job, 'training.started.v1'))
    publicar(canal, ler_json(VOLUME / 'resultados' / (job + '.json')))
"""
    compor(projeto, "exec", "-T", "worker", "python", "-c", publicar, job_id)


def avaliar(af, ana, bruno):
    af.requisitar("/api/avaliacoes", 401)
    dados = {"competencia": "COMUNICACAO", "teoria": 8, "pratica": 9, "aplicacao": 8}
    af.requisitar("/api/avaliacoes", 400, token=ana, dados={**dados, "pratica": -1})
    anterior = af.requisitar("/api/avaliacoes", 201, token=ana, dados={**dados, "teoria": 6})
    atual = af.requisitar("/api/avaliacoes", 201, token=ana, dados=dados)
    detalhe = f"/api/avaliacoes/{atual['id']}"
    assert af.requisitar(detalhe, token=ana)["id"] == atual["id"]
    af.requisitar(detalhe, 404, token=bruno)
    rota = detalhe + "/classificacao"
    af.requisitar(rota, 404, token=bruno, metodo="POST")
    resultado = af.requisitar(rota, token=ana, metodo="POST")
    assert resultado["nivel"] == "AVANCADO" and resultado["versaoModelo"]
    historico = af.requisitar("/api/avaliacoes", token=ana)
    assert [item["id"] for item in historico[:2]] == [atual["id"], anterior["id"]]
    assert all(item["id"] != atual["id"] for item in af.requisitar("/api/avaliacoes", token=bruno))
    print(f"AF-01/02/03/04/11 OK · avaliação {atual['id']} · {resultado['nivel']} · {resultado['versaoModelo']}")
    return rota


def treinar(af, ana, gestor, classificacao, projeto):
    rota = "/api/treinamentos"
    dados = {"versaoDataset": "comunicacao-v2"}
    chave = str(uuid4())
    af.requisitar(rota, 403, token=ana, dados=dados, chave=chave)
    if projeto:
        compor(projeto, "stop", "worker", "ml", "rabbitmq")
    try:
        if projeto:
            af.requisitar(classificacao, 503, token=ana, metodo="POST")
            assert af.requisitar("/api/cursos", token=ana)
        pedido = af.requisitar(rota, 202, token=gestor, dados=dados, chave=chave)
        repetido = af.requisitar(rota, 202, token=gestor, dados=dados, chave=chave)
        assert pedido["jobId"] == repetido["jobId"]
        af.requisitar(rota, 409, token=gestor, dados={"versaoDataset": "comunicacao-v1"}, chave=chave)
        consultar = lambda: af.requisitar(f"{rota}/{pedido['jobId']}", token=gestor)
        if projeto:
            assert consultar()["status"] == "PENDENTE"
            print(f"RNF02 · job {pedido['jobId']} aceito e pendente com ML e RabbitMQ parados")
    finally:
        if projeto:
            compor(projeto, "start", "ml", "rabbitmq", "worker")
    resultado = aguardar(consultar, lambda job: job["status"] in ("CONCLUIDO", "FALHOU"), 100, "treinamento")
    assert resultado["status"] == "CONCLUIDO", resultado
    assert resultado["acuracia"] >= 0.8 and resultado["versaoModelo"]
    if projeto:
        repetir_resultado(projeto, pedido["jobId"])
        time.sleep(2)
        assert consultar() == resultado
        print("RNF02 · eventos repetidos pelo RabbitMQ preservaram o resultado terminal")
    atualizado = af.requisitar(classificacao, token=ana, metodo="POST")
    assert atualizado["versaoModelo"] == resultado["versaoModelo"]
    print(f"AF-05/06/12 OK · {resultado['jobId']} · {resultado['versaoModelo']} · acurácia {resultado['acuracia']}")


def ia(af, ana, bruno):
    fontes = aguardar(lambda: af.requisitar("/api/ia/fontes", token=ana), lambda f: len(f) == 3, 150, "indexação")
    assert len({fonte["id"] for fonte in fontes}) == 3
    rota = "/api/ia/recomendacoes"
    resposta = af.requisitar(rota, token=ana, dados={"objetivo": "Quero escrever mensagens claras no trabalho."})
    assert resposta["estado"] == "OK" and resposta["explicacao"]
    assert any(ref["fonte"]["id"] == "guia-comunicacao" and ref["curso"]["nome"] == "Comunicação Clara"
               for ref in resposta["referencias"])
    vazio = af.requisitar(rota, token=ana, dados={"objetivo": "Como adubar um cacto cultivado em vaso?"})
    assert vazio["estado"] == "SEM_EVIDENCIA" and not vazio["referencias"]
    print("AF-07/08 OK · três guias, recomendação com fonte e consulta sem evidência")

    dados = {"objetivo": "Quero praticar a escrita de mensagens claras.", "autorizaLeitura": False}
    af.requisitar("/api/ia/planos", 403, token=ana, dados=dados)
    dados["autorizaLeitura"] = True
    plano = af.requisitar("/api/ia/planos", 201, token=ana, dados=dados)
    assert plano["estado"] == "RASCUNHO" and plano["acoes"]
    assert set(plano["ferramentas"]) == {"listar_cursos", "listar_historico"}
    rota = f"/api/ia/planos/{plano['id']}"
    af.requisitar(rota, 404, token=bruno)
    decisao = rota + "/decisao"
    af.requisitar(decisao, 404, token=bruno, dados={"aprovado": True})
    acao = f"{rota}/acoes/{plano['acoes'][0]['id']}"
    af.requisitar(acao, 409, token=ana, dados={"concluida": True}, metodo="PATCH")
    for _ in range(2):
        assert af.requisitar(decisao, token=ana, dados={"aprovado": True})["estado"] == "ATIVO"
    af.requisitar(decisao, 409, token=ana, dados={"aprovado": False})
    progresso = af.requisitar(acao, token=ana, dados={"concluida": True}, metodo="PATCH")
    assert progresso["acoes"][0]["concluida"]
    outro = af.requisitar("/api/ia/planos", 201, token=ana, dados=dados)
    rejeitado = af.requisitar(f"/api/ia/planos/{outro['id']}/decisao", token=ana, dados={"aprovado": False})
    assert rejeitado["estado"] == "REJEITADO"
    print("AF-09/10/11 OK · autorização, titularidade, decisão idempotente, progresso e rejeição")


def isolar_ia(af, ana, gestor, projeto):
    compor(projeto, "stop", "ia")
    try:
        af.requisitar("/api/ia/fontes", 503, token=ana)
        nome = f"Curso prova de isolamento {str(uuid4())[:8]}"
        curso = af.requisitar("/api/cursos", 201, token=gestor, dados={"nome": nome})
        assert curso in af.requisitar("/api/cursos", token=ana)
    finally:
        compor(projeto, "start", "ia")

    def consultar():
        try:
            return af.requisitar("/api/ia/fontes", token=ana)
        except AssertionError:
            return []

    fontes = aguardar(consultar, lambda f: len(f) == 3, 90, "reinício independente da IA")
    assert len({fonte["id"] for fonte in fontes}) == 3
    print("RNF04 · cadastro e consulta de cursos disponíveis com IA parada · três fontes após reinício")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base", default="http://localhost:5173")
    parser.add_argument("--falhas-no-projeto", help="Somente em ambiente descartável. Para e religa ML, RabbitMQ e IA.")
    parser.add_argument("--sem-ia", action="store_true", help="Executa apenas avaliação, acesso e treinamento.")
    args = parser.parse_args()
    af = Af(args.base, os.getenv("AF_DEMO_PASSWORD", "AfGrupo5Demo!"))

    def tentar_login():
        try:
            return af.login("ana")
        except (AssertionError, URLError, TimeoutError):
            return None

    ana = aguardar(tentar_login, bool, 120, "gateway e aprendizagem")
    bruno, gestor = af.login("bruno"), af.login("gestor")
    classificacao = avaliar(af, ana, bruno)
    treinar(af, ana, gestor, classificacao, args.falhas_no_projeto)
    if not args.sem_ia:
        ia(af, ana, bruno)
        if args.falhas_no_projeto:
            isolar_ia(af, ana, gestor, args.falhas_no_projeto)
    print("Aceite aprovado.")


if __name__ == "__main__":
    main()
