import os
from pathlib import Path
from typing import Annotated, Literal

from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, ConfigDict, Field

from af_ml.modelo import FEATURES, ativo

app = FastAPI(title="AF Grupo 5 · ML", version="1.0.0")
VOLUME = Path(os.getenv("AF_MODELS", "/models"))
BASELINE = Path(os.getenv("AF_BASELINE", "/app/baseline"))
Nota = Annotated[int, Field(strict=True, ge=0, le=10)]


class Notas(BaseModel):
    model_config = ConfigDict(extra="forbid")
    teoria: Nota
    pratica: Nota
    aplicacao: Nota


class Previsao(BaseModel):
    nivel: Literal["BASICO", "INTERMEDIARIO", "AVANCADO"]
    versaoModelo: str


def modelo_atual():
    try:
        return ativo(VOLUME, BASELINE)
    except (OSError, KeyError, ValueError) as exc:
        raise HTTPException(status_code=503, detail="Modelo indisponível") from exc


@app.get("/health")
def health():
    _, meta = modelo_atual()
    return {"status": "UP", "versaoModelo": meta["versaoModelo"]}


@app.post("/predict", response_model=Previsao)
def prever(notas: Notas):
    modelo, meta = modelo_atual()
    features = [getattr(notas, feature) for feature in FEATURES]
    return Previsao(nivel=modelo.predict([features])[0], versaoModelo=meta["versaoModelo"])
