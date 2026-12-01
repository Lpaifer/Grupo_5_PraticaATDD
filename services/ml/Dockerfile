FROM python:3.12-slim-bookworm
WORKDIR /app
ENV PYTHONDONTWRITEBYTECODE=1 PYTHONUNBUFFERED=1 OPENBLAS_NUM_THREADS=1 OMP_NUM_THREADS=1
COPY requirements.txt ./
RUN pip install --no-cache-dir -r requirements.txt
COPY af_ml/ af_ml/
COPY test_modelo.py ./
RUN python -m unittest -v && python -m af_ml.modelo /app/baseline
CMD ["uvicorn", "af_ml.api:app", "--host", "0.0.0.0", "--port", "8000"]
