# COS482 — Qualidade de Software: OpenAPI Generator

Fork do [OpenAPI Generator](https://github.com/OpenAPITools/openapi-generator) v7.25.0 usado pelo grupo nos trabalhos da disciplina COS482 — Qualidade de Software (UFRJ).

Este README reúne só o que o grupo fez. O README original do projeto está em [README-openapi-generator.md](README-openapi-generator.md).

## Entregas

| Entrega | Conteúdo | Artefatos |
|---|---|---|
| Entrega 1 | Plano de Teste, testes unitários (JUnit), oráculos e matriz de testes, casos manuais no TestLink e evidências | [entrega1/README.md](entrega1/README.md) |
| Entrega 2 | Mockito, testes de integração, técnicas funcional, estrutural (JaCoCo) e baseada em defeitos (PIT), SonarQube, ISO/IEC 25010 e testes de sistema com Selenium (Kanboard) | [entrega2/README.md](entrega2/README.md) |

## Integrantes e classes sob teste

| Integrante | Classe | Entrega 1 | Entrega 2 |
|---|---|---|---|
| Carlos | `IgnoreLineParser`, `GeneratorTemplateContentLocator` | [artefatos](entrega1/README.md#carlos) | [índice](entrega2/carlos/README.md) · [testes U1](entrega2/carlos/IgnoreLineParser/README.md) · [testes U2](entrega2/carlos/GeneratorTemplateContentLocator/README.md) · [SonarQube](entrega2/carlos/IgnoreLineParser/sonarqube.md) · [Kanboard K1](entrega2/carlos/kanboard-k1/README.md) |
| Gabriel | `OpenApiEvaluator` | [artefatos](entrega1/README.md#gabriel) | [artefatos](entrega2/README.md#gabriel) |
| Hygor | `ExampleGenerator` | [artefatos](entrega1/README.md#hygor) | [artefatos](entrega2/README.md#hygor) |
| Kauã | `MergedSpecBuilder` | [artefatos](entrega1/README.md#kauã) | |
| Carlos Bruno | `OpenAPINormalizer` | [artefatos](entrega1/README.md#carlos-bruno) | [artefatos](entrega2/README.md#carlos-bruno) |

## Onde fica cada coisa

- `entrega1/` e `entrega2/`: planilhas, relatórios (JaCoCo, PIT, Surefire), prints e índices de cada entrega, com uma pasta por integrante.
- `modules/openapi-generator/src/test/java/...`: as suítes de teste do grupo, junto dos testes do próprio projeto.
- Google Docs: os textos (planos de teste, ISO/IEC 25010, relatórios), com os links nos READMEs de cada entrega.
