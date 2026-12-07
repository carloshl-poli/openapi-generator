package org.openapitools.codegen.validations.oas;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.media.ComposedSchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.HeaderParameter;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.tags.Tag;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.openapitools.codegen.validation.Invalid;
import org.openapitools.codegen.validation.ValidationResult;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Suíte Mockito de {@link OpenApiEvaluator#validate(OpenAPI)} (Entrega 2, item 1).
 * <p>
 * Aqui o avaliador é testado isolado das suas dependências: a {@link RuleConfiguration} (que decide quais regras
 * rodam) e os objetos do modelo da especificação ({@link OpenAPI}, {@link Components}, {@link PathItem},
 * {@link Operation}, {@link Tag}) são substituídos por mocks. Assim cada teste controla, com {@code when(...)},
 * exatamente o que o avaliador recebe e confere, com {@code verify(...)}, quais partes da especificação e da
 * configuração ele consulta.
 * <p>
 * Limitação: com o Mockito 4.10 do projeto (mock maker por subclasse) não é possível mockar os métodos estáticos
 * de {@code ModelUtils} nem os validadores {@code OpenApi*Validations}, que o avaliador cria com {@code new}. Isso
 * exigiria o {@code mockito-inline} no pom compartilhado pelo grupo. Esses colaboradores são, portanto, exercitados
 * de verdade, e o isolamento é feito nas entradas que eles leem (a especificação e a configuração).
 */
@ExtendWith(MockitoExtension.class)
class OpenApiEvaluatorMockitoTest {

    @Mock
    private RuleConfiguration config;

    // ---------------------------------------------------------------- helpers

    private static OpenAPI spec() {
        return new OpenAPI().openapi("3.0.1");
    }

    private static Content jsonContent(Schema<?> schema) {
        return new Content().addMediaType("application/json", new MediaType().schema(schema));
    }

    private static Parameter underscoreHeader() {
        return new HeaderParameter().name("X_Token").schema(new StringSchema());
    }

    private static List<String> warnings(ValidationResult result) {
        return result.getWarnings().stream().map(Invalid::getMessage).collect(Collectors.toList());
    }

    private static long warningsContaining(ValidationResult result, String text) {
        return result.getWarnings().stream()
                .filter(i -> i.getMessage().contains(text) || (i.getDetails() != null && i.getDetails().contains(text)))
                .count();
    }

    // ---------------------------------------------------------------- configuração (RuleConfiguration)

    @Test
    @DisplayName("M01 especificação nula: a configuração não é consultada")
    void m01NullSpecificationDoesNotTouchConfiguration() {
        // Isolado: RuleConfiguration (mock sem stubs).
        // Por quê: o caminho de saída antecipada (specification == null) não pode depender da configuração;
        // o mock prova que nenhuma regra foi sequer consultada.
        ValidationResult result = new OpenApiEvaluator(config).validate(null);

        assertTrue(result.getAll().isEmpty());
        verifyNoInteractions(config);
    }

    @Test
    @DisplayName("M02 todas as opções desligadas: nenhuma recomendação, e a regra de default nem é consultada")
    void m02AllOptionsOffProduceNoWarnings() {
        // Isolado: RuleConfiguration (todas as flags false; é o retorno padrão do mock, deixado explícito com when).
        // Por quê: com a configuração real, as flags dependem de propriedades de sistema (-Dopenapi.generator.rule.*);
        // o mock fixa o cenário "tudo desligado" sem depender do ambiente.
        when(config.isEnableRecommendations()).thenReturn(false);
        when(config.isEnableUnusedSchemasRecommendation()).thenReturn(false);
        StringSchema protocol = new StringSchema();
        protocol.setEnum(Arrays.asList("udp", "tcp"));
        protocol.setDefault("http");
        OpenAPI openAPI = spec().components(new Components()
                .addSchemas("Orphan", new ObjectSchema().addProperty("protocol", protocol)));

        ValidationResult result = new OpenApiEvaluator(config).validate(openAPI);

        assertEquals(Collections.emptyList(), warnings(result));
        verify(config).isEnableUnusedSchemasRecommendation();
        verify(config, atLeastOnce()).isEnableRecommendations();
        verify(config, never()).isEnableDefaultNotInEnumRecommendation(); // curto-circuito do &&
    }

    @Test
    @DisplayName("M03 só a regra de esquema não utilizado ligada: um aviso por esquema órfão")
    void m03OnlyUnusedSchemaRuleOn() {
        // Isolado: RuleConfiguration.
        // Por quê: verifica que o avaliador obedece à flag unused-schemas, independentemente das demais,
        // e que a consulta é feita exatamente uma vez por validação.
        when(config.isEnableUnusedSchemasRecommendation()).thenReturn(true);
        OpenAPI openAPI = spec().components(new Components()
                .addSchemas("Orphan", new ObjectSchema())
                .addSchemas("Lost", new ObjectSchema()));

        ValidationResult result = new OpenApiEvaluator(config).validate(openAPI);

        assertEquals(1, warningsContaining(result, "Unused model: Orphan"));
        assertEquals(1, warningsContaining(result, "Unused model: Lost"));
        assertEquals(2, result.getWarnings().size());
        verify(config, times(1)).isEnableUnusedSchemasRecommendation();
    }

    @Test
    @DisplayName("M04 default fora do enum só é avaliado com recommendations e default-not-in-enum ligados")
    void m04DefaultNotInEnumRequiresBothFlags() {
        // Isolado: RuleConfiguration.
        // Por quê: a regra depende de duas flags combinadas; o mock permite ligar exatamente essas duas
        // e verificar, com verify, que ambas foram consultadas.
        when(config.isEnableRecommendations()).thenReturn(true);
        when(config.isEnableDefaultNotInEnumRecommendation()).thenReturn(true);
        StringSchema protocol = new StringSchema();
        protocol.setEnum(Arrays.asList("udp", "tcp"));
        protocol.setDefault("http");
        OpenAPI openAPI = spec().components(new Components()
                .addSchemas("Config", new ObjectSchema().addProperty("protocol", protocol)));

        ValidationResult result = new OpenApiEvaluator(config).validate(openAPI);

        assertEquals(Collections.singletonList("Schema has default value 'http' not in enum [udp, tcp]"), warnings(result));
        verify(config).isEnableDefaultNotInEnumRecommendation();
    }

    @Test
    @DisplayName("M05 regra de esquema (oneOf com properties) é aplicada a cada esquema de components")
    void m05SchemaValidationsRunForEverySchema() {
        // Isolado: RuleConfiguration.
        // Por quê: o avaliador delega a validação de esquemas ao OpenApiSchemaValidations; ligando só a flag
        // oneof-properties-ambiguity, o único aviso possível prova que cada esquema é repassado ao validador
        // e que o resultado dele é incorporado (consume) ao resultado final.
        when(config.isEnableRecommendations()).thenReturn(true);
        when(config.isEnableOneOfWithPropertiesRecommendation()).thenReturn(true);
        ComposedSchema pet = new ComposedSchema();
        pet.setOneOf(Arrays.asList(new StringSchema(), new ObjectSchema()));
        pet.addProperty("name", new StringSchema());
        OpenAPI openAPI = spec().components(new Components().addSchemas("Pet", pet));

        ValidationResult result = new OpenApiEvaluator(config).validate(openAPI);

        assertEquals(1, result.getWarnings().size());
        assertEquals(1, warningsContaining(result, "oneOf"));
        verify(config).isEnableOneOfWithPropertiesRecommendation();
    }

    // ---------------------------------------------------------------- modelo da especificação

    @Test
    @DisplayName("M06 OpenAPI mockado vazio: o avaliador lê paths, components e tags e não lança exceção")
    void m06MockedOpenApiReadsEverySection() {
        // Isolado: OpenAPI (mock) e RuleConfiguration.
        // Por quê: com o modelo mockado, todas as seções retornam null; verify confirma quais seções o avaliador
        // percorre, sem depender do parser nem da construção do modelo.
        OpenAPI openAPI = mock(OpenAPI.class);

        ValidationResult result = new OpenApiEvaluator(config).validate(openAPI);

        assertTrue(result.getAll().isEmpty());
        verify(openAPI, atLeastOnce()).getPaths();
        verify(openAPI, atLeastOnce()).getComponents();
        verify(openAPI).getTags();
    }

    @Test
    @DisplayName("M07 Components mockado: security schemes vazios não são validados e parameters é consultado")
    void m07MockedComponentsEmptySecuritySchemes() {
        // Isolado: Components (mock) e RuleConfiguration.
        // Por quê: o mock devolve um mapa vazio de security schemes e null em parameters, valores-limite
        // difíceis de montar com o modelo real sem efeitos colaterais; verify confirma as leituras feitas.
        Components components = mock(Components.class);
        when(components.getSecuritySchemes()).thenReturn(Collections.emptyMap());
        when(components.getParameters()).thenReturn(null);
        OpenAPI openAPI = spec().components(components);

        ValidationResult result = new OpenApiEvaluator(config).validate(openAPI);

        assertTrue(result.getAll().isEmpty());
        verify(components).getSecuritySchemes();
        verify(components).getParameters();
    }

    @Test
    @DisplayName("M08 Components mockado: apiKey em header com '_' gera aviso")
    void m08MockedComponentsSecuritySchemeUnderscore() {
        // Isolado: Components (mock) e RuleConfiguration.
        // Por quê: verifica que cada security scheme devolvido por components é repassado ao validador de
        // security schemes, com só a flag apache-nginx-underscore ligada.
        when(config.isEnableRecommendations()).thenReturn(true);
        when(config.isEnableApacheNginxUnderscoreRecommendation()).thenReturn(true);
        Components components = mock(Components.class);
        Map<String, SecurityScheme> schemes = Collections.singletonMap("token", new SecurityScheme()
                .type(SecurityScheme.Type.APIKEY).in(SecurityScheme.In.HEADER).name("X_Api_Key"));
        when(components.getSecuritySchemes()).thenReturn(schemes);
        OpenAPI openAPI = spec().components(components);

        ValidationResult result = new OpenApiEvaluator(config).validate(openAPI);

        assertEquals(1, result.getWarnings().size());
        assertEquals(1, warningsContaining(result, "underscore"));
        verify(components, atLeastOnce()).getSecuritySchemes();
    }

    @Test
    @DisplayName("M09 Components mockado: parâmetro de components com '_' é validado")
    void m09MockedComponentsParameters() {
        // Isolado: Components (mock) e RuleConfiguration.
        // Por quê: o mock controla o mapa de parâmetros reutilizáveis, e o teste confirma que eles entram na
        // lista de parâmetros validados.
        when(config.isEnableRecommendations()).thenReturn(true);
        when(config.isEnableApacheNginxUnderscoreRecommendation()).thenReturn(true);
        Components components = mock(Components.class);
        when(components.getParameters()).thenReturn(Collections.singletonMap("token", underscoreHeader()));
        OpenAPI openAPI = spec().components(components);

        ValidationResult result = new OpenApiEvaluator(config).validate(openAPI);

        assertEquals(1, result.getWarnings().size());
        assertEquals(1, warningsContaining(result, "X_Token"));
        verify(components, atLeastOnce()).getParameters();
    }

    @Test
    @DisplayName("M10 PathItem mockado: GET com body gera aviso de anti-pattern")
    void m10MockedPathItemGetWithBody() {
        // Isolado: PathItem (mock) e RuleConfiguration.
        // Por quê: o mock controla o mapa de operações devolvido por readOperationsMap(); com só a flag
        // uri-unexpected-body ligada, o aviso prova que cada operação é repassada ao validador de operações.
        when(config.isEnableRecommendations()).thenReturn(true);
        when(config.isEnableApiRequestUriWithBodyRecommendation()).thenReturn(true);
        Operation get = new Operation().operationId("search")
                .requestBody(new RequestBody().content(jsonContent(new StringSchema())));
        PathItem pathItem = mock(PathItem.class);
        when(pathItem.getParameters()).thenReturn(null);
        when(pathItem.readOperationsMap()).thenReturn(Collections.singletonMap(PathItem.HttpMethod.GET, get));
        OpenAPI openAPI = spec().paths(new Paths().addPathItem("/search", pathItem));

        ValidationResult result = new OpenApiEvaluator(config).validate(openAPI);

        assertEquals(1, result.getWarnings().size());
        assertEquals(1, warningsContaining(result, "anti-pattern"));
        verify(pathItem).readOperationsMap();
    }

    @Test
    @DisplayName("M11 PathItem mockado: operação nula no mapa é ignorada sem exceção")
    void m11MockedPathItemWithNullOperation() {
        // Isolado: PathItem (mock).
        // Por quê: o PathItem real nunca devolve operação nula em readOperationsMap(), então o lado falso de
        // "op != null" só é alcançável com um mock; o teste mostra que o avaliador é robusto a esse valor.
        Map<PathItem.HttpMethod, Operation> operations = new LinkedHashMap<>();
        operations.put(PathItem.HttpMethod.GET, null);
        PathItem pathItem = mock(PathItem.class);
        when(pathItem.readOperationsMap()).thenReturn(operations);
        OpenAPI openAPI = spec().paths(new Paths().addPathItem("/nothing", pathItem));

        ValidationResult result = assertDoesNotThrow(() -> new OpenApiEvaluator(config).validate(openAPI));

        assertTrue(result.getAll().isEmpty());
        verify(pathItem).readOperationsMap();
    }

    @Test
    @DisplayName("M12 PathItem e Operation mockados: parâmetros do path e da operação são validados")
    void m12MockedPathItemAndOperationParameters() {
        // Isolado: PathItem, Operation (mocks) e RuleConfiguration.
        // Por quê: os mocks devolvem um header com '_' em cada nível (path e operação); o teste confere que os
        // dois níveis são coletados e que o avaliador lê os parâmetros de cada um.
        when(config.isEnableRecommendations()).thenReturn(true);
        when(config.isEnableApacheNginxUnderscoreRecommendation()).thenReturn(true);
        Operation operation = mock(Operation.class);
        when(operation.getParameters()).thenReturn(Collections.singletonList(
                new HeaderParameter().name("X_Op").schema(new StringSchema())));
        PathItem pathItem = mock(PathItem.class);
        when(pathItem.getParameters()).thenReturn(Collections.singletonList(
                new HeaderParameter().name("X_Path").schema(new StringSchema())));
        when(pathItem.readOperationsMap()).thenReturn(Collections.singletonMap(PathItem.HttpMethod.POST, operation));
        OpenAPI openAPI = spec().paths(new Paths().addPathItem("/items", pathItem));

        ValidationResult result = new OpenApiEvaluator(config).validate(openAPI);

        assertEquals(2, result.getWarnings().size());
        assertEquals(1, warningsContaining(result, "X_Op"));
        assertEquals(1, warningsContaining(result, "X_Path"));
        verify(operation, atLeastOnce()).getParameters();
        verify(pathItem, atLeastOnce()).getParameters();
    }

    @Test
    @DisplayName("M13 Tags mockadas: nome repetido gera um aviso e o nome é lido de novo só na repetição")
    void m13MockedDuplicatedTags() {
        // Isolado: Tag (mocks).
        // Por quê: verify conta as leituras de getName(): a primeira ocorrência é lida uma vez (entra em
        // "distinct"); a repetida é lida duas vezes (falha em "distinct" e entra em "duplicated").
        Tag first = mock(Tag.class);
        Tag repeated = mock(Tag.class);
        when(first.getName()).thenReturn("pet");
        when(repeated.getName()).thenReturn("pet");
        OpenAPI openAPI = spec();
        openAPI.setTags(Arrays.asList(first, repeated));

        ValidationResult result = new OpenApiEvaluator(config).validate(openAPI);

        assertEquals(Collections.singletonList("Duplicated tag(s): pet"), warnings(result));
        verify(first, times(1)).getName();
        verify(repeated, times(2)).getName();
    }

    @Test
    @DisplayName("M14 Tag única mockada (limite): o nome nem é lido")
    void m14MockedSingleTagIsNotInspected() {
        // Isolado: Tag (mock).
        // Por quê: com uma única tag não pode haver duplicata, então o avaliador não deve nem percorrer a lista
        // (condição tags.size() > 1); verify(never()) torna esse limite observável.
        Tag only = mock(Tag.class);
        OpenAPI openAPI = spec();
        openAPI.setTags(Collections.singletonList(only));

        ValidationResult result = new OpenApiEvaluator(config).validate(openAPI);

        assertTrue(result.getAll().isEmpty());
        verify(only, never()).getName();
    }

    @Test
    @DisplayName("M15 ordem das consultas: unused-schemas antes de default-not-in-enum")
    void m15ConfigurationIsQueriedInOrder() {
        // Isolado: RuleConfiguration.
        // Por quê: InOrder documenta a sequência de regras aplicada pelo avaliador, que define a ordem dos
        // avisos no resultado (a mesma que a CLI imprime).
        when(config.isEnableRecommendations()).thenReturn(true);
        when(config.isEnableUnusedSchemasRecommendation()).thenReturn(true);
        when(config.isEnableDefaultNotInEnumRecommendation()).thenReturn(true);
        StringSchema protocol = new StringSchema();
        protocol.setEnum(Collections.singletonList("udp"));
        protocol.setDefault("http");
        OpenAPI openAPI = spec().components(new Components()
                .addSchemas("Orphan", new ObjectSchema().addProperty("protocol", protocol)));

        ValidationResult result = new OpenApiEvaluator(config).validate(openAPI);

        assertEquals(Arrays.asList("Unused model: Orphan", "Schema has default value 'http' not in enum [udp]"),
                warnings(result));
        InOrder inOrder = inOrder(config);
        inOrder.verify(config).isEnableUnusedSchemasRecommendation();
        inOrder.verify(config).isEnableDefaultNotInEnumRecommendation();
    }
}
