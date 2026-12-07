package org.openapitools.codegen.validations.oas;

import io.swagger.parser.OpenAPIParser;
import io.swagger.v3.parser.core.models.ParseOptions;
import io.swagger.v3.parser.core.models.SwaggerParseResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openapitools.codegen.validation.Invalid;
import org.openapitools.codegen.validation.ValidationResult;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Suíte de integração de {@link OpenApiEvaluator} (Entrega 2, item 2), sem mocks.
 * <p>
 * Cada cenário reproduz o fluxo do comando {@code validate} da CLI ({@code Validate.execute()}):
 * arquivo YAML real, lido pelo swagger-parser ({@link OpenAPIParser}, com {@code resolve = true}),
 * depois {@link RuleConfiguration} real com {@code setEnableRecommendations(--recommend)} e, por fim,
 * {@link OpenApiEvaluator#validate}. As especificações são as mesmas do caso manual CTM-OE-01 da Entrega 1
 * ({@code entrega1/gabriel/testes-manuais/entradas/}), então esta suíte é a versão automatizada daquele caso.
 */
class OpenApiEvaluatorIntegrationTest {

    /** O surefire executa em modules/openapi-generator; a raiz do fork fica dois níveis acima. */
    private static final Path ENTRADAS = Paths.get("..", "..", "entrega1", "gabriel", "testes-manuais", "entradas");

    private static final String GET_WITH_BODY =
            "While technically allowed, GET/HEAD with request body may indicate programming error, and is considered an anti-pattern.";

    /** Resultado combinado como a CLI faz: mensagens do parser são erros; o avaliador soma erros e avisos. */
    private static final class Outcome {
        final SwaggerParseResult parse;
        final ValidationResult evaluation;

        Outcome(SwaggerParseResult parse, ValidationResult evaluation) {
            this.parse = parse;
            this.evaluation = evaluation;
        }

        Set<String> errors() {
            Set<String> errors = new HashSet<>(parse.getMessages());
            evaluation.getErrors().forEach(i -> errors.add(i.getMessage()));
            return errors;
        }

        Set<String> warnings() {
            return evaluation.getWarnings().stream().map(Invalid::getMessage).collect(Collectors.toSet());
        }
    }

    private static Outcome validate(Path file, boolean recommend) {
        assertTrue(Files.isRegularFile(file), "arquivo de entrada não encontrado: " + file.toAbsolutePath());
        ParseOptions options = new ParseOptions();
        options.setResolve(true);
        SwaggerParseResult parse = new OpenAPIParser().readLocation(file.toString(), null, options);

        RuleConfiguration ruleConfiguration = new RuleConfiguration();
        ruleConfiguration.setEnableRecommendations(recommend);
        ValidationResult evaluation = new OpenApiEvaluator(ruleConfiguration).validate(parse.getOpenAPI());
        return new Outcome(parse, evaluation);
    }

    private static Outcome validate(String entrada, boolean recommend) {
        return validate(ENTRADAS.resolve(entrada), recommend);
    }

    @Test
    @DisplayName("I01 spec-valida.yaml: nenhum erro e nenhum aviso (CTM-OE-01, passo 2)")
    void i01ValidSpecificationHasNoIssues() {
        Outcome outcome = validate("spec-valida.yaml", false);

        assertNotNull(outcome.parse.getOpenAPI());
        assertEquals(Collections.emptySet(), outcome.errors());
        assertEquals(Collections.emptySet(), outcome.warnings());
    }

    @Test
    @DisplayName("I02 spec-sem-info.yaml: o parser acusa 'info' ausente e o avaliador processa o modelo sem falhar (passo 3)")
    void i02MissingInfoIsReportedByParser() {
        Outcome outcome = validate("spec-sem-info.yaml", false);

        assertNotNull(outcome.parse.getOpenAPI(), "o parser ainda devolve o modelo parcial");
        assertNull(outcome.parse.getOpenAPI().getInfo());
        assertEquals(Collections.singleton("attribute info is missing"), outcome.errors());
        assertTrue(outcome.evaluation.getAll().isEmpty(), "o avaliador não acrescenta erros nem avisos");
    }

    @Test
    @DisplayName("I03 spec-recomendacoes.yaml com --recommend: 'Unused model: Orphan' e GET com body (passo 5)")
    void i03RecommendationsEnabled() {
        Outcome outcome = validate("spec-recomendacoes.yaml", true);

        assertEquals(Collections.emptySet(), outcome.errors());
        assertEquals(new HashSet<>(Arrays.asList("Unused model: Orphan", GET_WITH_BODY)), outcome.warnings());
    }

    @Test
    @org.junit.jupiter.api.Tag("bug-conhecido") // issue #25232: "Unused model" ignora a desativação global das recomendações
    @DisplayName("I04 spec-recomendacoes.yaml sem --recommend: nenhuma recomendação (passo 4)")
    void i04RecommendationsDisabled() {
        Outcome outcome = validate("spec-recomendacoes.yaml", false);

        assertEquals(Collections.emptySet(), outcome.errors());
        assertEquals(Collections.emptySet(), outcome.warnings(),
                "recomendações emitidas sem --recommend: " + outcome.warnings());
    }

    @Test
    @DisplayName("I05 spec-recomendacoes.yaml sem --recommend: o aviso de GET com body é suprimido (passo 4, parte que passa)")
    void i05GetWithBodySuppressedWithoutRecommend() {
        Outcome outcome = validate("spec-recomendacoes.yaml", false);

        assertFalse(outcome.warnings().contains(GET_WITH_BODY));
    }

    @Test
    @DisplayName("I06 spec-tags-duplicadas.yaml: erro do parser e aviso 'Duplicated tag(s): pet', sem citar store (passo 6)")
    void i06DuplicatedTags() {
        Outcome outcome = validate("spec-tags-duplicadas.yaml", false);

        assertEquals(Collections.singleton("attribute tags.pet is repeated"), outcome.errors());
        assertEquals(Collections.singleton("Duplicated tag(s): pet"), outcome.warnings());
    }

    @Test
    @DisplayName("I07 petstore.yaml do projeto com --recommend: especificação real grande sem erros")
    void i07PetstoreHasNoErrors() {
        Outcome outcome = validate(Paths.get("src", "test", "resources", "3_0", "petstore.yaml"), true);

        assertEquals(Collections.emptySet(), outcome.errors());
        List<String> unexpected = outcome.warnings().stream()
                .filter(w -> w.startsWith("Duplicated tag"))
                .collect(Collectors.toList());
        assertEquals(Collections.emptyList(), unexpected);
    }
}
