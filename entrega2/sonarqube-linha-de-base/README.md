# SonarQube: estado inicial das classes sob teste

Análise feita antes de qualquer correção da Entrega 2, que serve de print do **antes** do item 6
para os 5 integrantes.

- **Servidor:** SonarQube Community Build 26.12.0 (local, Docker `sonarqube:community`)
- **Scanner:** `sonar-maven-plugin` 5.1.0.4751
- **Perfil de regras Java:** Sonar way comprehensive. O perfil padrão do servidor ("Sonar way core",
  263 regras) não apontou nenhuma issue nessas classes, por isso usamos o perfil mais completo, que
  inclui regras de manutenibilidade como complexidade cognitiva (S3776), literais duplicados (S1192)
  e exceções genéricas (S112).
- **Projeto:** `cos482-grupo-linha-de-base`, com as 5 classes e as suítes da Entrega 1
- **Data:** 06/12/2026

| Integrante | Classe | Issues | Print | Lista completa |
|---|---|---|---|---|
| Carlos | `IgnoreLineParser` | 9 | [png](sonar-antes-carlos.png) | [md](sonar-antes-carlos.md) |
| Gabriel | `OpenApiEvaluator` | 3 | [png](sonar-antes-gabriel.png) | [md](sonar-antes-gabriel.md) |
| Hygor | `ExampleGenerator` | 23 | [png](sonar-antes-hygor.png) | [md](sonar-antes-hygor.md) |
| Kauã | `MergedSpecBuilder` | 20 | [png](sonar-antes-kaua.png) | [md](sonar-antes-kaua.md) |
| Carlos Bruno | `OpenAPINormalizer` | 122 | [png](sonar-antes-ludwig.png) | [md](sonar-antes-ludwig.md) |

O print do `OpenAPINormalizer` mostra o total (122), mas a página do SonarQube lista só as 100
primeiras issues. A lista completa está no `.md`.

O estado **depois** das correções de cada integrante está na pasta de cada um (`entrega2/<pasta>/`).
