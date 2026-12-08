# COS482 — Entrega 2 de Carlos

**Complementação após o prazo.** As atualizações desta branch serão feitas após o prazo da Entrega 2. A versão publicada na `main` ao encerrar a entrega é o commit `8f891c2c563`.

## Testes unitários

- [U1 — IgnoreLineParser](IgnoreLineParser/README.md). Foram executados 40 casos, com 33 aprovações e sete falhas conhecidas. O JaCoCo registrou 92% de cobertura de desvios e o PIT registrou 92% de escore de mutação, incluindo nove timeouts. [Evidências](IgnoreLineParser/evidencias/)
- [U2 — GeneratorTemplateContentLocator](GeneratorTemplateContentLocator/README.md). Os 11 casos passaram e satisfizeram os 11 requisitos funcionais. [Evidências](GeneratorTemplateContentLocator/evidencias/)
- [Plano de testes unitários](Plano%20de%20Testes%20Unitarios%20OpenAPI%20generator.docx)

## Testes de integração

- [Relatório coletivo de integração](../relatorio-integracao.md). Complementação após o prazo com a reexecução das quatro suítes previstas. Dos 38 casos, 33 passaram e cinco reproduziram falhas conhecidas.

## ISO/IEC 25010

- [4.6 Segurança da informação](https://docs.google.com/document/d/1EoKlJUm03CPlC9-stO9VU4FBSBGlmeWKqEbAw8VMkPw/edit?tab=t.0#heading=h.1hh04zgb4cpz). Medidas, níveis desejados e justificativas das subcaracterísticas aplicáveis.
- [4.9 Segurança operacional](https://docs.google.com/document/d/1EoKlJUm03CPlC9-stO9VU4FBSBGlmeWKqEbAw8VMkPw/edit?tab=t.0#heading=h.no098510syhn). Justificativas para a inaplicabilidade das subcaracterísticas ao gerador.

## Inspeção de código

[Relatório SonarQube de IgnoreLineParser](IgnoreLineParser/sonarqube.md)

| Medida | Antes | Depois |
| --- | ---: | ---: |
| Ocorrências abertas no SonarQube | 9 | 0 |
| Complexidade cognitiva | 54 | 21 |
| Cobertura de desvios no JaCoCo | 94% (47/50) | 92% (38/41) |
| Escore de mutação no PIT | 96% (43/45) | 92% (47/51) |

## Teste de sistema

- [CT-K1 — Encerramento de tarefa e subtarefas no Kanboard](kanboard-k1/README.md). O teste Selenium passou e confirmou os estados após recarregar a página. [Rodadas](kanboard-k1/evidencias/) · [Validação do pacote](kanboard-k1/validacao/)

[Índice da Entrega 2 e planos coletivos](../README.md)
