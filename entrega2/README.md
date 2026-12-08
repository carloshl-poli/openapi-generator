# COS482 — Entrega 2

Artefatos da Entrega 2 da disciplina COS482 — Qualidade de Software,
realizada sobre o OpenAPI Generator v7.25.0.

## Documentos (Google Docs)

- [Plano de teste unitário](https://docs.google.com/document/d/13QwjhDqpTOLQtDfkIGn0VtTjagNs5IWzORhmHfIQaF8/edit)
- [Plano de teste de sistema — Kanboard](https://docs.google.com/document/d/1dm5FWELXDYxUcI4IvE1yIyP1SadpY3IMxrw8R-zx-7A/edit)
- [Plano de teste de integração](https://docs.google.com/document/d/1ieHIPaIk56Njqnr8YGgVIY2dhYIjm-jcy5ipvg6XQQw/edit?tab=t.0#heading=h.guy3iwfcp9lm)
- [Análise dos atributos de qualidade](https://docs.google.com/document/d/1EoKlJUm03CPlC9-stO9VU4FBSBGlmeWKqEbAw8VMkPw/edit?tab=t.0#heading=h.qpcvop7fb32z)

## Relatório de integração

- [Execução e resultados das quatro suítes de integração](relatorio-integracao.md). Complementação após o prazo.

## SonarQube: estado inicial

- [Análise das classes antes das correções](sonarqube-linha-de-base/README.md) (print do "antes" do item 6 de cada integrante)

## Integrantes

### Carlos

- [Testes unitários de IgnoreLineParser e GeneratorTemplateContentLocator, inspeção SonarQube e caso E2E K1 do Kanboard](carlos/README.md)

### Gabriel

Classe sob teste: `org.openapitools.codegen.validations.oas.OpenApiEvaluator`. Detalhes, métricas antes/depois e comandos: [entrega2/gabriel/README.md](gabriel/README.md).

#### Testes

- [OpenApiEvaluatorMockitoTest.java](../modules/openapi-generator/src/test/java/org/openapitools/codegen/validations/oas/OpenApiEvaluatorMockitoTest.java) (Mockito): 15 casos, 15 PASS
- [OpenApiEvaluatorIntegrationTest.java](../modules/openapi-generator/src/test/java/org/openapitools/codegen/validations/oas/OpenApiEvaluatorIntegrationTest.java) (integração, sem mocks): 7 cenários, 6 PASS e 1 FAIL (bug conhecido #25232)
- [OpenApiEvaluatorJUnitTest.java](../modules/openapi-generator/src/test/java/org/openapitools/codegen/validations/oas/OpenApiEvaluatorJUnitTest.java) (suíte da Entrega 1 ampliada): 31 casos, 29 PASS e 2 FAIL (bugs conhecidos #25232 e #25233)
- [Oráculos, classes de equivalência, valores-limite e matriz](gabriel/planilha-oraculos-matriz-OpenApiEvaluator.xlsx)

#### Cobertura e mutação

- JaCoCo, 100% dos desvios (44/44): [relatório](gabriel/relatorios/jacoco/org.openapitools.codegen.validations.oas/OpenApiEvaluator.html) · [print](gabriel/prints/jacoco-gabriel.png)
- PIT, 100% (45/45): [relatório](gabriel/relatorios/pit/index.html) · [print](gabriel/prints/pit-gabriel.png) · [mutantes.md](gabriel/mutantes.md)
- PIT antes (suíte da Entrega 1), 86% (32/37): [relatório](gabriel/relatorios/pit-antes-entrega1/index.html) · [print](gabriel/prints/pit-antes-entrega1.png)
- [Relatórios Surefire das três suítes](gabriel/relatorios/surefire/)

#### SonarQube

- [OpenApiEvaluator.java](../modules/openapi-generator/src/main/java/org/openapitools/codegen/validations/oas/OpenApiEvaluator.java) refatorada: 3 issues antes, 0 depois, sem mudança de comportamento.
- [sonarqube.md](gabriel/sonarqube.md) · print depois: [issues](gabriel/prints/sonar-depois-gabriel.png), [resumo](gabriel/prints/sonar-depois-gabriel-resumo.png)

#### Selenium (E2E)

Caso K2: busca avançada de tarefas do Kanboard (seção 5.2 do plano E2E).

- [KanboardTest.java](gabriel/e2e-kanboard/src/test/java/br/ufrj/cos482/kanboard/KanboardTest.java) (método `k2AdvancedSearchFiltersByStatusAndAssignee`)
- [fixtures-k2.py](gabriel/e2e-kanboard/fixtures-k2.py) · [pom.xml](gabriel/e2e-kanboard/pom.xml)

Resultado: **Aprovado** · [log](gabriel/e2e-kanboard/evidencias/execucao-k2.log) · [relatório Surefire](gabriel/e2e-kanboard/evidencias/TEST-br.ufrj.cos482.kanboard.KanboardTest.xml) · [print do passo 6](gabriel/e2e-kanboard/evidencias/k2-passo6-busca.png)

### Carlos Bruno

Classe sob teste: `org.openapitools.codegen.OpenAPINormalizer`. Detalhes, métricas antes/depois e comandos: [entrega2/ludwig/README.md](ludwig/README.md).

#### Testes

- [OpenAPINormalizerMockitoTest.java](../modules/openapi-generator/src/test/java/org/openapitools/codegen/OpenAPINormalizerMockitoTest.java) (Mockito): 22 casos, 22 PASS
- [OpenAPINormalizerIntegrationTest.java](../modules/openapi-generator/src/test/java/org/openapitools/codegen/OpenAPINormalizerIntegrationTest.java) (integração, sem mocks, com geração de código): 7 cenários, 7 PASS
- [OpenAPINormalizerJUnitTest.java](../modules/openapi-generator/src/test/java/org/openapitools/codegen/OpenAPINormalizerJUnitTest.java) (suíte da Entrega 1 ampliada, CT-NO-01 a CT-NO-161): 246 invocações, 244 PASS e 2 FAIL (bugs conhecidos DEF-01 e DEF-02)
- [Oráculos, classes de equivalência, valores-limite e matriz](ludwig/planilha-oraculos-matriz-OpenAPINormalizer.xlsx)

#### Cobertura e mutação

- JaCoCo, 95,5% dos desvios (780/817): [relatório](ludwig/relatorios/jacoco/org.openapitools.codegen/OpenAPINormalizer.html) · [print](ludwig/prints/jacoco-ludwig.png)
- PIT, 99,9% (755/756): [relatório](ludwig/relatorios/pit/index.html) · [print](ludwig/prints/pit-ludwig.png) · [mutantes.md](ludwig/mutantes.md)
- PIT antes (suíte da Entrega 1), 25,5% (193/756): [relatório](ludwig/relatorios/pit-antes-entrega1/index.html) · [print](ludwig/prints/pit-antes-entrega1.png)
- [Relatórios Surefire das três suítes](ludwig/relatorios/surefire/)

#### SonarQube

- [OpenAPINormalizer.java](../modules/openapi-generator/src/main/java/org/openapitools/codegen/OpenAPINormalizer.java) refatorada: 122 issues antes, 119 corrigidas (todas as de severidade alta) e 3 justificadas, sem mudança de comportamento além da correção do DEF-03.
- [sonarqube.md](ludwig/sonarqube.md) · [print depois](ludwig/prints/sonar-depois-ludwig.png): 122 → 3 issues (S1172 justificadas)

#### ISO/IEC 25010

- [iso25010.md](ludwig/iso25010.md): Confiabilidade e Manutenibilidade (seções 4.5 e 4.7)

#### Selenium (E2E)

Caso K3 (seção 5.3 do plano E2E): [automação e evidências](ludwig/e2e-kanboard/). Resultado: reprovado no valor-limite n = L (a coluna só fica vermelha acima do limite, e não ao atingi-lo, como diz a documentação).
