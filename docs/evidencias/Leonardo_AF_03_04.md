# AF-03 e AF-04 | Execução de 2 de dezembro de 2026

Base 834ae99. Recortes dos logs desta execução.

## JDK 26 e Maven offline

~~~text
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 4.248 s -- in org.example.grupo_5_praticaatdd.af.CompetenciasTest
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 3.667 s -- in org.example.grupo_5_praticaatdd.af.PrevisaoFastApiTest
[INFO] Tests run: 42, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
~~~

## Reprodução da ausência de AF-04 na base

~~~text
  symbol:   method classificacoes(java.lang.String,long)
~~~

O teste de titularidade foi escrito antes do caso de uso. A primeira execução com Java 21 parou na compilação por exigir release 26. A falha acima foi reproduzida depois em uma cópia separada do commit base, com Java 26.

## Ambiente e verificações restantes

- Vite 8.3.0 compilou 46 módulos. node --check aceitou o cenário Cypress.
- py_compile aceitou api.py e test_modelo.py. unittest parou na importação de joblib. A resolução DNS de pypi.org falhou ao instalar as dependências.
- docker compose config --services leu o Compose. docker compose up --build encontrou o pipe dockerDesktopLinuxEngine indisponível.
- HistoricoPostgresIT compilou e iniciou. O driver PostgreSQL recebeu SocketException: Permission denied: getsockopt antes de criar o esquema.
- A aplicação pelo gateway, o navegador Cypress e a indisponibilidade real do FastAPI continuam sem evidência de execução.
