from functools import lru_cache
import json
import os
from pathlib import Path
from random import Random
import re
import sys
from tempfile import NamedTemporaryFile

import joblib
from sklearn.metrics import confusion_matrix, precision_recall_fscore_support
from sklearn.model_selection import train_test_split
from sklearn.tree import DecisionTreeClassifier

DATASETS = {"comunicacao-v1": 19, "comunicacao-v2": 41}
FEATURES = ("teoria", "pratica", "aplicacao")
BASELINE = "baseline-v1"
MIN_ACCURACY = 0.80
NIVEIS = ("BASICO", "INTERMEDIARIO", "AVANCADO")


def metricas_por_classe(reais, previstos):
    matriz = confusion_matrix(reais, previstos, labels=NIVEIS)
    precisao, recall, f1, suporte = precision_recall_fscore_support(
        reais, previstos, labels=NIVEIS, zero_division=0
    )
    return [
        {"nivel": nivel, "precisao": round(float(precisao[i]), 4),
         "recall": round(float(recall[i]), 4), "f1": round(float(f1[i]), 4),
         "suporte": int(suporte[i]), "acertos": int(matriz[i, i]),
         "erros": int(suporte[i] - matriz[i, i]),
         "previsoes": {rotulo: int(matriz[i, j]) for j, rotulo in enumerate(NIVEIS)}}
        for i, nivel in enumerate(NIVEIS)
    ]


def dados(versao):
    """Dados sintéticos, sem histórico de colaboradores."""
    rng = Random(DATASETS[versao])
    combinacoes = [(t, p, a) for t in range(11) for p in range(11) for a in range(11)]
    amostras = rng.sample(combinacoes, 1150)
    rotulos = []
    pesos = (2, 5, 3) if versao == "comunicacao-v1" else (3, 4, 3)
    for amostra in amostras:
        nota = sum(n * peso for n, peso in zip(amostra, pesos))
        nivel = "BASICO" if nota < 44 else "INTERMEDIARIO" if nota < 75 else "AVANCADO"
        rotulos.append(nivel)
    return amostras, rotulos


def gravar_atomico(caminho, escrever):
    caminho.parent.mkdir(parents=True, exist_ok=True)
    with NamedTemporaryFile(dir=caminho.parent, delete=False) as tmp:
        temporario = Path(tmp.name)
    try:
        escrever(temporario)
        os.replace(temporario, caminho)
    finally:
        temporario.unlink(missing_ok=True)


def salvar_json(caminho, documento):
    gravar_atomico(caminho, lambda p: p.write_text(json.dumps(documento), encoding="utf-8"))


def ler_json(caminho):
    return json.loads(caminho.read_text(encoding="utf-8"))


def treinar(destino, versao, dataset):
    if not re.fullmatch(r"[a-z0-9-]{1,100}", versao):
        raise ValueError("Versão de modelo inválida")
    amostras, rotulos = dados(dataset)
    x_treino, x_teste, y_treino, y_teste = train_test_split(
        amostras, rotulos, test_size=0.25, random_state=23, stratify=rotulos
    )
    classificador = DecisionTreeClassifier(max_depth=9, min_samples_leaf=2, random_state=23)
    classificador.fit(x_treino, y_treino)
    acuracia = float(classificador.score(x_teste, y_teste))
    if acuracia < MIN_ACCURACY:
        raise ValueError("Acurácia abaixo do mínimo")
    caminho = destino / f"{versao}.joblib"
    gravar_atomico(caminho, lambda p: joblib.dump(classificador, p))
    metadados = {
        "versaoModelo": versao, "versaoDataset": dataset, "features": list(FEATURES),
        "acuracia": round(acuracia, 4), "amostrasTeste": len(y_teste),
        "metricasPorClasse": metricas_por_classe(y_teste, classificador.predict(x_teste)),
    }
    salvar_json(destino / f"{versao}.json", metadados)
    salvar_json(destino / "ativo.json", metadados)
    return metadados


@lru_cache(maxsize=4)
def ler_modelo(arquivo):
    return joblib.load(arquivo)


def ativo(volume, baseline):
    raiz = volume if (volume / "ativo.json").exists() else baseline
    metadados = ler_json(raiz / "ativo.json")
    versao = metadados["versaoModelo"]
    if metadados["features"] != list(FEATURES) or not re.fullmatch(r"[a-z0-9-]{1,100}", versao):
        raise ValueError("Manifesto de modelo incompatível")
    return ler_modelo(raiz / f"{versao}.joblib"), metadados


if __name__ == "__main__":
    print(treinar(Path(sys.argv[1]), BASELINE, "comunicacao-v1"))
