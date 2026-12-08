# COS482 — Entrega 2 de Carlos

## Testes unitários

- [U1 — IgnoreLineParser](IgnoreLineParser/README.md). Foram executados 40 casos, com 33 aprovações e sete falhas conhecidas. O JaCoCo registrou 92% de cobertura de desvios e o PIT registrou 92% de escore de mutação, incluindo nove timeouts. [Evidências](IgnoreLineParser/evidencias/)
- [U2 — GeneratorTemplateContentLocator](GeneratorTemplateContentLocator/README.md). Os 11 casos passaram e satisfizeram os 11 requisitos funcionais. [Evidências](GeneratorTemplateContentLocator/evidencias/)
- [Plano de testes unitários](Plano%20de%20Testes%20Unitarios%20OpenAPI%20generator.docx)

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
