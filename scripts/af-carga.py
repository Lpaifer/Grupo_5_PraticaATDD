"""Mede a classificação real por REST com usuários virtuais simultâneos."""

import argparse
from concurrent.futures import ThreadPoolExecutor
import http.client
import json
import math
import os
from statistics import mean
import threading
import time
from urllib.parse import urlsplit


def cliente(url):
    classe = http.client.HTTPSConnection if url.scheme == "https" else http.client.HTTPConnection
    return classe(url.hostname, url.port, timeout=5)


def post(conexao, rota, corpo=None, token=None):
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = f"Bearer {token}"
    conexao.request("POST", rota, json.dumps(corpo) if corpo is not None else None, headers)
    resposta = conexao.getresponse()
    return resposta.status, resposta.read()


def preparar(url, quantidade):
    conn = cliente(url)
    senha = os.getenv("AF_DEMO_PASSWORD", "AfGrupo5Demo!")
    status, corpo = post(conn, "/api/auth/login", {"login": "ana", "senha": senha})
    if status != 200:
        raise RuntimeError(f"Login de laboratório retornou HTTP {status}")
    token = json.loads(corpo)["token"]
    rotas = []
    for numero in range(quantidade):
        notas = {"competencia": "COMUNICACAO", "teoria": numero % 11,
                 "pratica": (numero // 11) % 11, "aplicacao": (numero // 121) % 11}
        status, corpo = post(conn, "/api/avaliacoes", notas, token)
        if status != 201:
            raise RuntimeError(f"Criação de fixture retornou HTTP {status}")
        rotas.append(f"/api/avaliacoes/{json.loads(corpo)['id']}/classificacao")
    conn.close()
    return token, rotas


def usuario(url, rota, token, barreira, janela, pausa):
    resultados = []
    conn = cliente(url)
    barreira.wait()
    while time.monotonic() < janela[1]:
        inicio = time.monotonic()
        try:
            status, _ = post(conn, rota, token=token)
        except (OSError, http.client.HTTPException):
            status = 0
            conn.close()
            conn = cliente(url)
        fim = time.monotonic()
        if inicio >= janela[0]:
            resultados.append((status, (fim - inicio) * 1000))
        time.sleep(pausa)
    conn.close()
    return resultados


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base", default="http://localhost:5173")
    parser.add_argument("--usuarios", type=int, default=300)
    parser.add_argument("--segundos", type=int, default=45)
    parser.add_argument("--aquecimento", type=int, default=10)
    parser.add_argument("--pausa", type=float, default=1.0)
    args = parser.parse_args()
    if min(args.usuarios, args.segundos) < 1 or min(args.aquecimento, args.pausa) < 0:
        parser.error("Verifique quantidade, duração e pausas.")
    url = urlsplit(args.base)
    token, rotas = preparar(url, args.usuarios)
    janela = [0, 0]

    def iniciar():
        janela[0] = time.monotonic() + args.aquecimento
        janela[1] = janela[0] + args.segundos

    barreira = threading.Barrier(args.usuarios, action=iniciar)
    with ThreadPoolExecutor(max_workers=args.usuarios) as pool:
        futures = [pool.submit(usuario, url, rota, token, barreira, janela, args.pausa) for rota in rotas]
        amostras = [item for future in futures for item in future.result()]
    tempos = sorted(ms for _, ms in amostras)
    validas = sum(status == 200 and ms <= 2000 for status, ms in amostras)
    percentual = validas / len(amostras) if amostras else 0
    print(json.dumps({
        "usuariosVirtuais": args.usuarios, "contasSinteticasUsadas": 1,
        "duracaoMedidaSegundos": args.segundos, "aquecimentoSegundos": args.aquecimento,
        "pausaEntreConsultasSegundos": args.pausa, "requisicoes": len(amostras),
        "falhas": sum(status != 200 for status, _ in amostras),
        "p95Ms": round(tempos[math.ceil(len(tempos) * 0.95) - 1], 2) if tempos else None,
        "mediaMs": round(mean(tempos), 2) if tempos else None,
        "percentualSucessoAte2s": round(percentual * 100, 2),
        "metaAtendida": args.usuarios >= 300 and percentual >= 0.95,
    }, indent=2))
    if percentual < 0.95:
        raise SystemExit(1)


if __name__ == "__main__":
    main()
