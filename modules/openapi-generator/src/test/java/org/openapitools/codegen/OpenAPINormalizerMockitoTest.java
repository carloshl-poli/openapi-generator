package org.openapitools.codegen;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Suíte Mockito de {@link OpenAPINormalizer} (Entrega 2, item 1).
 * <p>
 * O normalizador é testado isolado do modelo da especificação: {@link OpenAPI}, {@link Components},
 * {@link PathItem}, {@link Operation}, {@link Schema} e {@link SecurityScheme} são substituídos por mocks.
 * Com {@code when(...)} cada teste controla o que a regra lê, e com {@code verify(...)} confere exatamente
 * quais alterações ela faz (ou que não faz nenhuma quando está desligada). Em alguns casos o próprio
 * normalizador é um {@code spy}, para verificar a orquestração entre os seus métodos sem executar as etapas.
 * <p>
 * Limitação: o Mockito 4.10 do projeto usa o mock maker por subclasse, então os métodos estáticos de
 * {@code ModelUtils} e {@code StringUtils} rodam de verdade. O isolamento é feito nas entradas que eles leem.
 */
@ExtendWith(MockitoExtension.class)
@SuppressWarnings({"rawtypes", "unchecked"})
class OpenAPINormalizerMockitoTest {

    @Mock
    private OpenAPI openAPI;

    @Mock
    private Components components;

    @Mock
    private PathItem pathItem;

    @Mock
    private Operation operation;

    private OpenAPINormalizer normalizer(Map<String, String> rules) {
        return new OpenAPINormalizer(openAPI, new HashMap<>(rules));
    }

    /** Coloca o PathItem mockado num Paths real (Paths estende LinkedHashMap, e mocká-lo quebraria entrySet). */
    private void pathWithOperations(Operation... ops) {
        Paths paths = new Paths();
        paths.addPathItem("/pets", pathItem);
        when(openAPI.getPaths()).thenReturn(paths);
        when(pathItem.readOperations()).thenReturn(List.of(ops));
    }

    // ------------------------------------------------------------ orquestração

    @Test
    @DisplayName("CT-NM-01: com DISABLE_ALL, normalize() não toca na especificação")
    void disableAllDoesNotTouchSpec() {
        // Isolado: OpenAPI. Se a regra DISABLE_ALL falhar, qualquer leitura (getComponents, getPaths...) aparece no mock.
        normalizer(Map.of("DISABLE_ALL", "true")).normalize();

        verifyNoInteractions(openAPI);
    }

    @Test
    @DisplayName("CT-NM-02: sem components e sem info, normalize() cria os dois com os valores padrão")
    void createsComponentsSchemasAndInfo() {
        // Isolado: OpenAPI e Components. getSchemas é forçado a null (o padrão do Mockito seria um mapa vazio)
        // e o teste captura o que é gravado.
        when(openAPI.getComponents()).thenReturn(components);
        when(components.getSchemas()).thenReturn(null);

        normalizer(Map.of()).normalize();

        ArgumentCaptor<Info> info = ArgumentCaptor.forClass(Info.class);
        verify(openAPI, never()).setComponents(any());
        verify(components).setSchemas(any(Map.class));
        verify(openAPI).setInfo(info.capture());
        assertAll(
                () -> assertEquals("OpenAPI", info.getValue().getTitle()),
                () -> assertEquals("0.0.1", info.getValue().getVersion()),
                () -> assertEquals("OpenAPI", info.getValue().getDescription()));
    }

    @Test
    @DisplayName("CT-NM-03: com components, schemas e info presentes, nada é sobrescrito")
    void keepsExistingComponentsAndInfo() {
        // Isolado: OpenAPI e Components. Verifica que os setters nunca são chamados quando os valores já existem.
        when(openAPI.getComponents()).thenReturn(components);
        when(components.getSchemas()).thenReturn(new HashMap<>());
        when(openAPI.getInfo()).thenReturn(new Info().title("Pet Store"));

        normalizer(Map.of()).normalize();

        verify(openAPI, never()).setComponents(any());
        verify(components, never()).setSchemas(any());
        verify(openAPI, never()).setInfo(any());
    }

    @Test
    @DisplayName("CT-NM-04: normalize() chama as etapas na ordem info, paths, segurança, schemas, respostas, headers")
    void normalizeCallsStepsInOrder() {
        // Isolado: as próprias etapas do normalizador (spy com doNothing). Só a orquestração de normalize() roda.
        when(openAPI.getComponents()).thenReturn(components);
        when(components.getSchemas()).thenReturn(new HashMap<>());
        OpenAPINormalizer spy = spy(normalizer(Map.of()));
        doNothing().when(spy).normalizeInfo();
        doNothing().when(spy).normalizePaths();
        doNothing().when(spy).normalizeComponentsSecuritySchemes();
        doNothing().when(spy).normalizeComponentsSchemas();
        doNothing().when(spy).normalizeComponentsResponses();
        doNothing().when(spy).normalizeComponentsHeaders();

        spy.normalize();

        InOrder order = inOrder(spy);
        order.verify(spy).normalizeInfo();
        order.verify(spy).normalizePaths();
        order.verify(spy).normalizeComponentsSecuritySchemes();
        order.verify(spy).normalizeComponentsSchemas();
        order.verify(spy).normalizeComponentsResponses();
        order.verify(spy).normalizeComponentsHeaders();
    }

    @Test
    @DisplayName("CT-NM-05: normalizeOperation() aplica as seis regras de operação na ordem, sobre a mesma operação")
    void normalizeOperationCallsRulesInOrder() {
        // Isolado: Operation (mock) e as regras (spy). O teste só verifica a sequência de chamadas.
        OpenAPINormalizer spy = spy(normalizer(Map.of()));

        spy.normalizeOperation(operation);

        InOrder order = inOrder(spy);
        order.verify(spy).processRemoveXInternalFromOperation(operation);
        order.verify(spy).processKeepOnlyFirstTagInOperation(operation);
        order.verify(spy).processSetTagsForAllOperations(operation);
        order.verify(spy).processSetTagsToOperationId(operation);
        order.verify(spy).processSetTagsToVendorExtension(operation);
        order.verify(spy).processFixDuplicatedOperationId(operation);
    }

    @Test
    @DisplayName("CT-NM-06: normalizePaths() normaliza cada operação do PathItem e os parâmetros comuns do path")
    void normalizePathsVisitsOperations() {
        // Isolado: PathItem e Operation. O mock de PathItem decide quais operações existem; o spy registra as visitas.
        Operation other = mock(Operation.class);
        pathWithOperations(operation, other);
        OpenAPINormalizer spy = spy(normalizer(Map.of()));

        spy.normalizePaths();

        verify(spy).normalizeOperation(operation);
        verify(spy).normalizeOperation(other);
        verify(spy).normalizeRequestBody(operation);
        verify(spy).normalizeResponses(other);
        verify(pathItem).getParameters();
    }

    // ---------------------------------------------------------- regras de tags

    @Test
    @DisplayName("CT-NM-07: KEEP_ONLY_FIRST_TAG_IN_OPERATION troca [a, b] por [a]")
    void keepOnlyFirstTag() {
        // Isolado: Operation. getTags devolve duas tags e o teste verifica a sequência setTags(null) + addTagsItem.
        when(operation.getTags()).thenReturn(List.of("a", "b"));

        normalizer(Map.of("KEEP_ONLY_FIRST_TAG_IN_OPERATION", "true")).processKeepOnlyFirstTagInOperation(operation);

        InOrder order = inOrder(operation);
        order.verify(operation).setTags(null);
        order.verify(operation).addTagsItem("a");
        verify(operation, never()).addTagsItem("b");
    }

    @Test
    @DisplayName("CT-NM-08: KEEP_ONLY_FIRST_TAG_IN_OPERATION desligada não lê nem altera as tags")
    void keepOnlyFirstTagOff() {
        // Isolado: Operation. Com a regra desligada nenhuma chamada deve chegar ao mock.
        normalizer(Map.of()).processKeepOnlyFirstTagInOperation(operation);

        verifyNoInteractions(operation);
    }

    @Test
    @DisplayName("CT-NM-09: KEEP_ONLY_FIRST_TAG_IN_OPERATION com uma tag só (limite) não altera a operação")
    void keepOnlyFirstTagWithOneTag() {
        // Isolado: Operation. Valor-limite: 1 tag.
        when(operation.getTags()).thenReturn(List.of("a"));

        normalizer(Map.of("KEEP_ONLY_FIRST_TAG_IN_OPERATION", "true")).processKeepOnlyFirstTagInOperation(operation);

        verify(operation, never()).setTags(any());
        verify(operation, never()).addTagsItem(anyString());
    }

    @Test
    @DisplayName("CT-NM-10: SET_TAGS_FOR_ALL_OPERATIONS grava a tag configurada sem ler as tags antigas")
    void setTagsForAllOperations() {
        // Isolado: Operation. A regra não depende do estado anterior, então getTags nunca deve ser chamado.
        normalizer(Map.of("SET_TAGS_FOR_ALL_OPERATIONS", "todas")).processSetTagsForAllOperations(operation);

        verify(operation).setTags(null);
        verify(operation).addTagsItem("todas");
        verify(operation, never()).getTags();
    }

    @Test
    @DisplayName("CT-NM-11: SET_TAGS_TO_OPERATIONID usa o operationId, ou \"default\" quando ele é vazio")
    void setTagsToOperationId() {
        // Isolado: Operation. getOperationId é controlado pelo mock (preenchido e vazio).
        Operation empty = mock(Operation.class);
        when(operation.getOperationId()).thenReturn("getPet");
        when(empty.getOperationId()).thenReturn("");
        OpenAPINormalizer n = normalizer(Map.of("SET_TAGS_TO_OPERATIONID", "true"));

        n.processSetTagsToOperationId(operation);
        n.processSetTagsToOperationId(empty);

        verify(operation).addTagsItem("getPet");
        verify(empty).addTagsItem("default");
    }

    @Test
    @DisplayName("CT-NM-12: SET_TAGS_TO_VENDOR_EXTENSION copia a lista da extensão para as tags")
    void setTagsToVendorExtension() {
        // Isolado: Operation. getExtensions devolve um mapa controlado pelo teste.
        when(operation.getExtensions()).thenReturn(Map.of("x-grupo", List.of("loja", "pets")));

        normalizer(Map.of("SET_TAGS_TO_VENDOR_EXTENSION", "x-grupo")).processSetTagsToVendorExtension(operation);

        InOrder order = inOrder(operation);
        order.verify(operation).setTags(null);
        order.verify(operation).addTagsItem("loja");
        order.verify(operation).addTagsItem("pets");
    }

    // ------------------------------------------------- operationId e x-internal

    @Test
    @DisplayName("CT-NM-13: FIX_DUPLICATED_OPERATIONID renomeia só a segunda operação repetida")
    void fixDuplicatedOperationId() {
        // Isolado: duas Operations com o mesmo operationId. O normalizador guarda o conjunto entre as chamadas.
        Operation second = mock(Operation.class);
        when(operation.getOperationId()).thenReturn("getPet");
        when(second.getOperationId()).thenReturn("getPet");
        OpenAPINormalizer n = normalizer(Map.of("FIX_DUPLICATED_OPERATIONID", "true"));

        n.processFixDuplicatedOperationId(operation);
        n.processFixDuplicatedOperationId(second);

        verify(operation, never()).setOperationId(anyString());
        verify(second).setOperationId("getPet_0");
    }

    @Test
    @DisplayName("CT-NM-14: FIX_DUPLICATED_OPERATIONID ignora operação sem operationId")
    void fixDuplicatedOperationIdWithoutId() {
        // Isolado: Operation com getOperationId() == null (padrão do mock).
        normalizer(Map.of("FIX_DUPLICATED_OPERATIONID", "true")).processFixDuplicatedOperationId(operation);

        verify(operation).getOperationId();
        verify(operation, never()).setOperationId(any());
    }

    @Test
    @DisplayName("CT-NM-15: REMOVE_X_INTERNAL remove x-internal=true da operação e mantém x-internal=false")
    void removeXInternalFromOperation() {
        // Isolado: Operation. O mapa de extensões é real para que a remoção possa ser observada.
        Operation keep = mock(Operation.class);
        Map<String, Object> internal = new HashMap<>(Map.of("x-internal", true));
        Map<String, Object> notInternal = new HashMap<>(Map.of("x-internal", false));
        when(operation.getExtensions()).thenReturn(internal);
        when(keep.getExtensions()).thenReturn(notInternal);
        OpenAPINormalizer n = normalizer(Map.of("REMOVE_X_INTERNAL", "true"));

        n.processRemoveXInternalFromOperation(operation);
        n.processRemoveXInternalFromOperation(keep);

        assertAll(
                () -> assertFalse(internal.containsKey("x-internal")),
                () -> assertEquals(false, notInternal.get("x-internal")));
    }

    // ------------------------------------------------------- nulabilidade (Schema)

    @Test
    @DisplayName("CT-NM-16: SET_CONTAINER_TO_NULLABLE=set marca nullable em schema com uniqueItems=true")
    void setContainerToNullableForSet() {
        // Isolado: Schema. O mock informa uniqueItems=true e nullable ausente; o teste verifica setNullable(true).
        Schema schema = mock(Schema.class);
        when(schema.getUniqueItems()).thenReturn(true);
        when(schema.getNullable()).thenReturn(null); // o padrão do Mockito para Boolean seria false

        normalizer(Map.of("SET_CONTAINER_TO_NULLABLE", "set")).processSetArraytoNullable(schema);

        verify(schema).setNullable(true);
    }

    @Test
    @DisplayName("CT-NM-17: SET_CONTAINER_TO_NULLABLE=array não marca um set (uniqueItems=true)")
    void setContainerToNullableArrayDoesNotTouchSet() {
        // Isolado: Schema. Classe de equivalência "set" com a regra configurada só para "array".
        Schema schema = mock(Schema.class);
        when(schema.getUniqueItems()).thenReturn(true);

        normalizer(Map.of("SET_CONTAINER_TO_NULLABLE", "array")).processSetArraytoNullable(schema);

        verify(schema, never()).setNullable(any());
    }

    @Test
    @DisplayName("CT-NM-18: setNullable não sobrescreve nullable já definido nem schema com x-nullable")
    void setNullableKeepsExistingValue() {
        // Isolado: dois Schemas, um com getNullable()=false e outro com a extensão x-nullable.
        Schema explicit = mock(Schema.class);
        Schema withExtension = mock(Schema.class);
        when(explicit.getNullable()).thenReturn(false);
        when(withExtension.getNullable()).thenReturn(null);
        when(withExtension.getExtensions()).thenReturn(Map.of("x-nullable", true));
        OpenAPINormalizer n = normalizer(Map.of());

        n.setNullable(explicit);
        n.setNullable(withExtension);

        verify(explicit, never()).setNullable(any());
        verify(withExtension, never()).setNullable(any());
    }

    @Test
    @DisplayName("CT-NM-19: SET_PRIMITIVE_TYPES_TO_NULLABLE=string marca string e não marca integer")
    void primitiveTypesToNullable() {
        // Isolado: Schema. getType é controlado pelo mock para cada classe de equivalência.
        Schema string = mock(Schema.class);
        Schema integer = mock(Schema.class);
        when(string.getType()).thenReturn("string");
        when(string.getNullable()).thenReturn(null);
        when(integer.getType()).thenReturn("integer");
        OpenAPINormalizer n = normalizer(Map.of("SET_PRIMITIVE_TYPES_TO_NULLABLE", "string"));

        n.processSetPrimitiveTypesToNullable(string);
        n.processSetPrimitiveTypesToNullable(integer);

        verify(string).setNullable(true);
        verify(integer, never()).setNullable(any());
    }

    // ------------------------------------------------------ components

    @Test
    @DisplayName("CT-NM-20: normalizeComponentsSchemas normaliza cada schema e ignora entrada nula")
    void normalizeComponentsSchemasVisitsEachSchema() {
        // Isolado: OpenAPI/Components (mocks) e normalizeSchema (spy). O mapa é real para ver a substituição.
        Schema pet = new StringSchema();
        Schema normalized = new StringSchema().description("normalizado");
        Map<String, Schema> schemas = new LinkedHashMap<>();
        schemas.put("Pet", pet);
        schemas.put("Nulo", null);
        when(openAPI.getComponents()).thenReturn(components);
        when(components.getSchemas()).thenReturn(schemas);
        OpenAPINormalizer spy = spy(normalizer(Map.of()));
        doReturn(normalized).when(spy).normalizeSchema(eq(pet), any(Set.class));

        spy.normalizeComponentsSchemas();

        verify(spy).fixSelfReferenceSchema("Pet", pet);
        verify(spy, times(1)).normalizeSchema(any(), any(Set.class));
        assertSame(normalized, schemas.get("Pet"));
    }

    @Test
    @DisplayName("CT-NM-21: SET_BEARER_AUTH_FOR_NAME transforma só o esquema indicado em HTTP bearer")
    void bearerAuthForName() {
        // Isolado: Components e os SecuritySchemes (mocks). O esquema que não tem o nome configurado não pode ser tocado.
        SecurityScheme target = mock(SecurityScheme.class);
        SecurityScheme other = mock(SecurityScheme.class);
        Map<String, SecurityScheme> schemes = new LinkedHashMap<>();
        schemes.put("token", target);
        schemes.put("basic", other);
        when(openAPI.getComponents()).thenReturn(components);
        when(components.getSecuritySchemes()).thenReturn(schemes);

        normalizer(Map.of("SET_BEARER_AUTH_FOR_NAME", "token")).normalizeComponentsSecuritySchemes();

        verify(target).setType(SecurityScheme.Type.HTTP);
        verify(target).setScheme("bearer");
        verify(target).setIn(null);
        verify(target).setName(null);
        verify(target).setFlows(null);
        verifyNoInteractions(other);
    }

    @Test
    @DisplayName("CT-NM-22: sem securitySchemes, normalizeComponentsSecuritySchemes para sem ler paths nem segurança global")
    void noSecuritySchemes() {
        // Isolado: OpenAPI e Components. Com getSecuritySchemes()==null, a limpeza de referências não pode rodar.
        when(openAPI.getComponents()).thenReturn(components);
        when(components.getSecuritySchemes()).thenReturn(null);

        normalizer(Map.of("SECURITY_SCHEMES_FILTER", "type:http")).normalizeComponentsSecuritySchemes();

        verify(openAPI, never()).getPaths();
        verify(openAPI, never()).getSecurity();
    }
}
