# COS482 — Entrega 2

Artefatos da Entrega 2 da disciplina COS482 — Qualidade de Software,
realizada sobre o OpenAPI Generator v7.25.0.

## Documentos (Google Docs)

- [Plano de teste unitário](https://docs.google.com/document/d/13QwjhDqpTOLQtDfkIGn0VtTjagNs5IWzORhmHfIQaF8/edit)
- [Plano de teste de sistema — Kanboard](https://docs.google.com/document/d/1dm5FWELXDYxUcI4IvE1yIyP1SadpY3IMxrw8R-zx-7A/edit)
- [Plano de teste de integração](https://docs.google.com/document/d/1ieHIPaIk56Njqnr8YGgVIY2dhYIjm-jcy5ipvg6XQQw/edit?tab=t.0#heading=h.guy3iwfcp9lm)
- [Análise dos atributos de qualidade](https://docs.google.com/document/d/1EoKlJUm03CPlC9-stO9VU4FBSBGlmeWKqEbAw8VMkPw/edit?tab=t.0#heading=h.qpcvop7fb32z)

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

### Kauã

Classe sob teste: `org.openapitools.codegen.config.MergedSpecBuilder`. Detalhes, métricas antes/depois e comandos: [entrega2/kaua/README.md](kaua/README.md).

#### Testes

- [MergedSpecBuilderMockitoTest.java](../modules/openapi-generator/src/test/java/org/openapitools/codegen/config/MergedSpecBuilderMockitoTest.java) (Mockito): 13 casos, 13 PASS
- [MergedSpecBuilderIntegrationTest.java](../modules/openapi-generator/src/test/java/org/openapitools/codegen/config/MergedSpecBuilderIntegrationTest.java) (integração, sem mocks, com parser e geração de código): 13 cenários, 12 PASS e 1 FAIL (bug conhecido D01, IT-MSB-04)
- [MergedSpecBuilderJUnitTest.java](../modules/openapi-generator/src/test/java/org/openapitools/codegen/config/MergedSpecBuilderJUnitTest.java) (suíte da Entrega 1 ampliada, CT-MSB-01 a CT-MSB-51): 51 casos, 51 PASS
- [Oráculos, classes de equivalência, valores-limite e matrizes](kaua/planilha-oraculos-matriz-MergedSpecBuilder-entrega2.xlsx)

#### Cobertura e mutação

- JaCoCo, 97,8% dos desvios (178/182): [relatório](kaua/relatorios/jacoco/org.openapitools.codegen.config/MergedSpecBuilder.html)
- PIT, 98,1% (157/160): [relatório](kaua/relatorios/pit/index.html) · [mutantes.md](kaua/mutantes.md)
- Entrega 1, para comparação: 79,1% dos desvios (144/182) e PIT 76% (113/149)

#### SonarQube

- [MergedSpecBuilder.java](../modules/openapi-generator/src/main/java/org/openapitools/codegen/config/MergedSpecBuilder.java) refatorada: 20 issues antes, 0 depois, sem mudança de comportamento (suíte original `MergedSpecBuilderTest`: 54/54 PASS).
- [sonarqube.md](kaua/sonarqube.md) · print depois: [issues](kaua/evidencias/sonar-depois-kaua-issues.png), [resumo](kaua/evidencias/sonar-depois-kaua-overview.png)

#### ISO/IEC 25010

- [iso25010.md](kaua/iso25010.md): Compatibilidade e Flexibilidade (seções 4.3 e 4.8)

#### Selenium (E2E)

Caso K4: validação do formulário de nova tarefa do Kanboard (seção 5.4 do plano E2E).

- [KanboardTest.java](kaua/e2e-kanboard/src/test/java/br/ufrj/cos482/kanboard/KanboardTest.java) (método `k4NewTaskFormValidation`)
- [fixtures-k4.py](kaua/e2e-kanboard/fixtures-k4.py) · [pom.xml](kaua/e2e-kanboard/pom.xml)

Resultado: **Aprovado** · [log](kaua/e2e-kanboard/evidencias/execucao-k4.log) · [relatório Surefire](kaua/e2e-kanboard/evidencias/TEST-br.ufrj.cos482.kanboard.KanboardTest.xml) · [print do passo 5](kaua/e2e-kanboard/evidencias/k4-passo5-reference.png)
