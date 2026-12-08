package org.openapitools.codegen.examples;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.core.util.Json;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.BooleanSchema;
import io.swagger.v3.oas.models.media.ComposedSchema;
import io.swagger.v3.oas.models.media.DateSchema;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MapSchema;
import io.swagger.v3.oas.models.media.NumberSchema;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Suíte Mockito de {@link ExampleGenerator} (Entrega 2, item 1).
 * <p>
 * Isola o gerador de exemplos dos colaboradores injetados no construtor ({@code Map<String, Schema>} de modelos e
 * {@link OpenAPI}/{@link Components}) e dos colaboradores passados por parâmetro ({@link Schema} e suas subclasses
 * {@link ObjectSchema}, {@link MapSchema}, {@link ComposedSchema}, {@link StringSchema}, {@link BooleanSchema},
 * {@link NumberSchema}, além de {@code Set<String>} de tipos de mídia produzidos). Cada teste combina asserções de
 * estado sobre a saída gerada com verificações de interação ({@code verify}, {@code verifyNoInteractions},
 * {@code InOrder}) e identifica o tipo de dublê conforme a taxonomia de Meszaros (Dummy, Stub, Spy ou Mock).
 * <p>
 * Limitações de testabilidade (ISO/IEC 25010 — Manutenibilidade/Testabilidade): o projeto utiliza Mockito 4.10.0
 * ({@code mockito-core}, mock maker por subclasse, sem {@code mockito-inline} no {@code pom.xml} compartilhado).
 * Por isso não é possível substituir chamadas estáticas ({@code ModelUtils.*}, {@code Json.pretty(...)}) nem
 * dependências instanciadas internamente com {@code new} ({@code new XmlExampleGenerator(this.examples)} e
 * {@code new Random(...)} — ponto também registrado na issue upstream #7523). Esses colaboradores permanecem reais
 * durante os testes, enquanto o isolamento atua nos objetos de entrada e nos contêineres de schemas consultados
 * pelo gerador.
 */
@ExtendWith(MockitoExtension.class)
class ExampleGeneratorMockitoTest {

    private static final String JSON = "application/json";

    @Mock
    private Map<String, Schema> examplesMap;

    @Mock
    private OpenAPI openAPI;

    @Mock
    private Components components;

    private static JsonNode parse(String json) {
        try {
            return Json.mapper().readTree(json);
        } catch (Exception e) {
            throw new AssertionError("exemplo gerado não é JSON válido: " + json, e);
        }
    }

    private static Schema<?> ref(String modelName) {
        return new Schema<>().$ref("#/components/schemas/" + modelName);
    }

    // ------------------------------------------------- curto-circuito e precedência (Dummy / Mock)

    @Test
    @DisplayName("M01 exemplos explícitos em generate(Schema): nenhum colaborador é consultado")
    void m01ExplicitExamplesBypassCollaborators() {
        // Dublê (Meszaros): Dummy (examplesMap, openAPI, property).
        // Isolado: mapa de modelos, OpenAPI e Schema da propriedade (sem stubs).
        // Por quê: quando o chamador fornece exemplos explícitos (R02), o gerador não deve consultar o schema
        // nem a especificação; verifyNoInteractions comprova o curto-circuito completo.
        Schema<?> property = mock(Schema.class);
        Map<String, Object> explicit = Collections.singletonMap(JSON, Collections.singletonMap("id", 42));

        List<Map<String, String>> out = new ExampleGenerator(examplesMap, openAPI)
                .generate(explicit, Collections.singletonList(JSON), property);

        assertAll("saída de exemplo explícito",
                () -> assertEquals(1, out.size(), "deve retornar exatamente 1 entrada"),
                () -> assertEquals(JSON, out.get(0).get("contentType"), "contentType deve refletir a chave do mapa"),
                () -> assertEquals(42, parse(out.get(0).get("example")).get("id").asInt(), "valor explícito deve ser preservado"),
                () -> assertFalse(out.get(0).containsKey("generatedContentType"), "exemplo explícito não marca generatedContentType"));
        verifyNoInteractions(examplesMap, openAPI, property);
    }

    @Test
    @DisplayName("M02 exemplos explícitos em generate(String): mapa de modelos e OpenAPI não são consultados")
    void m02ExplicitExamplesForModelBypassCollaborators() {
        // Dublê (Meszaros): Dummy (examplesMap, openAPI).
        // Isolado: mapa de modelos e OpenAPI na sobrecarga por nome de modelo.
        // Por quê: comprova que exemplos explícitos prevalecem antes de qualquer busca em examplesMap.get(modelName).
        Map<String, Object> explicit = Collections.singletonMap(JSON, Collections.singletonMap("status", "ok"));

        List<Map<String, String>> out = new ExampleGenerator(examplesMap, openAPI)
                .generate(explicit, Collections.singletonList(JSON), "Pet");

        assertAll("saída explícita por nome de modelo",
                () -> assertEquals(1, out.size(), "deve retornar 1 entrada"),
                () -> assertEquals("ok", parse(out.get(0).get("example")).get("status").asText(), "campo status preservado"));
        verifyNoInteractions(examplesMap, openAPI);
    }

    @Test
    @DisplayName("M03 schema de propriedade nulo: retorna {output: none} sem consultar mapa de modelos ou OpenAPI")
    void m03NullPropertyNeverQueriesCollaborators() {
        // Dublê (Meszaros): Dummy (examplesMap, openAPI).
        // Isolado: mapa de modelos e OpenAPI.
        // Por quê: com Schema nulo não há o que resolver; os dummies garantem que nenhuma consulta indevida ocorre.
        List<Map<String, String>> out = new ExampleGenerator(examplesMap, openAPI)
                .generate(null, Collections.singletonList(JSON), (Schema) null);

        assertEquals(Collections.singletonList(Collections.singletonMap("output", "none")), out,
                "schema nulo deve produzir fallback {output: none}");
        verifyNoInteractions(examplesMap, openAPI);
    }

    @Test
    @DisplayName("M04 generateFromResponseSchema sem example, $ref ou array: retorna null e não lê producesInfo")
    void m04ResponseSchemaWithoutExampleRefOrArrayReturnsNullAndSkipsProduces() {
        // Dublê (Meszaros): Mock (responseSchema), Dummy (producesInfo, examplesMap, openAPI).
        // Isolado: Schema de resposta e conjunto producesInfo.
        // Por quê: valida a saída antecipada de R03; se o schema não qualifica, producesInfo nem deve ser iterado.
        Schema<?> responseSchema = mock(Schema.class);
        @SuppressWarnings("unchecked")
        Set<String> producesInfo = mock(Set.class);

        List<Map<String, String>> out = new ExampleGenerator(examplesMap, openAPI)
                .generateFromResponseSchema("200", responseSchema, producesInfo);

        assertNull(out, "resposta sem example, $ref ou array deve retornar null");
        verify(responseSchema, atLeastOnce()).getExample();
        verify(responseSchema, atLeastOnce()).get$ref();
        verifyNoInteractions(producesInfo, examplesMap, openAPI);
    }

    @Test
    @DisplayName("M05 modelo inexistente em JSON: consulta examplesMap uma vez e retorna {output: none}")
    void m05UnknownModelQueriesExamplesMapOnceAndReturnsNone() {
        // Dublê (Meszaros): Mock (examplesMap), Dummy (openAPI).
        // Isolado: mapa de modelos injetado no construtor.
        // Por quê: controla o retorno null do lookup por nome e verifica que OpenAPI não é tocado quando o modelo não existe.
        when(examplesMap.get("Ghost")).thenReturn(null);

        List<Map<String, String>> out = new ExampleGenerator(examplesMap, openAPI)
                .generate(null, Collections.singletonList(JSON), "Ghost");

        assertEquals(Collections.singletonList(Collections.singletonMap("output", "none")), out,
                "modelo ausente em JSON deve produzir {output: none}");
        verify(examplesMap, times(1)).get("Ghost");
        verifyNoInteractions(openAPI);
    }

    @Test
    @DisplayName("M06 tipo de mídia não suportado para modelo: devolve mensagem explicativa sem buscar o modelo")
    void m06CustomMediaTypeForModelSkipsModelLookup() {
        // Dublê (Meszaros): Dummy (examplesMap, openAPI).
        // Isolado: mapa de modelos e OpenAPI.
        // Por quê: para MIME desconhecido (R05), o ramo else gera a mensagem diretamente sem ler o mapa de schemas.
        List<Map<String, String>> out = new ExampleGenerator(examplesMap, openAPI)
                .generate(null, Collections.singletonList("text/csv"), "Pet");

        assertAll("mensagem de MIME customizado",
                () -> assertEquals(1, out.size(), "deve devolver 1 entrada"),
                () -> assertEquals("text/csv", out.get(0).get("contentType"), "contentType deve refletir mídia solicitada"),
                () -> assertEquals("Custom MIME type example not yet supported: text/csv", out.get(0).get("example"),
                        "mensagem padrão de MIME não suportado"));
        verifyNoInteractions(examplesMap, openAPI);
    }

    // ------------------------------------------------- colaboração com OpenAPI / Components / $ref (Mock + InOrder)

    @Test
    @DisplayName("M07 modelo com $ref aninhado: consulta examplesMap antes de OpenAPI.getComponents().getSchemas()")
    void m07ModelWithNestedRefQueriesExamplesMapThenOpenApiInOrder() {
        // Dublê (Meszaros): Mock (examplesMap, openAPI, components).
        // Isolado: mapa de modelos do gerador e hierarquia OpenAPI -> Components.
        // Por quê: distingue as duas fontes de schemas usadas por ExampleGenerator (o mapa do construtor para o modelo
        // raiz e OpenAPI.getComponents().getSchemas() para $ref aninhados) e verifica a ordem de consulta com InOrder.
        Schema<?> order = new ObjectSchema().addProperty("customer", ref("Customer"));
        Schema<?> customer = new ObjectSchema().addProperty("name", new StringSchema().example("Ada"));

        when(examplesMap.get("Order")).thenReturn(order);
        when(openAPI.getComponents()).thenReturn(components);
        when(components.getSchemas()).thenReturn(Collections.singletonMap("Customer", customer));

        List<Map<String, String>> out = new ExampleGenerator(examplesMap, openAPI)
                .generate(null, Collections.singletonList(JSON), "Order");

        assertAll("exemplo com referência aninhada resolvida",
                () -> assertEquals(1, out.size(), "deve gerar 1 exemplo JSON"),
                () -> assertEquals("Ada", parse(out.get(0).get("example")).at("/customer/name").asText(),
                        "propriedade do modelo referenciado deve ser resolvida"));
        InOrder orderCheck = inOrder(examplesMap, openAPI, components);
        orderCheck.verify(examplesMap).get("Order");
        orderCheck.verify(openAPI, atLeastOnce()).getComponents();
        orderCheck.verify(components, atLeastOnce()).getSchemas();
    }

    @Test
    @DisplayName("M08 $ref pendente em modelo: consulta Components.getSchemas() e continua sem exceção")
    void m08DanglingRefQueriesComponentsAndContinues() {
        // Dublê (Meszaros): Stub (examplesMap, openAPI) e Mock (components).
        // Isolado: Components devolvendo mapa vazio para o alvo do $ref.
        // Por quê: garante que a ausência do modelo em Components não interrompe a geração das demais propriedades (R12).
        Schema<?> pet = new ObjectSchema()
                .addProperty("owner", ref("Missing"))
                .addProperty("id", new IntegerSchema().example(3));
        when(examplesMap.get("Pet")).thenReturn(pet);
        when(openAPI.getComponents()).thenReturn(components);
        when(components.getSchemas()).thenReturn(Collections.emptyMap());

        List<Map<String, String>> out = new ExampleGenerator(examplesMap, openAPI)
                .generate(null, Collections.singletonList(JSON), "Pet");

        JsonNode json = parse(out.get(0).get("example"));
        assertAll("geração resiliente com $ref inexistente",
                () -> assertTrue(json.has("owner"), "chave do $ref pendente permanece presente"),
                () -> assertEquals(3, json.get("id").asInt(), "demais propriedades continuam sendo resolvidas"));
        verify(components, atLeastOnce()).getSchemas();
    }

    @Test
    @DisplayName("M09 generateFromResponseSchema com $ref: delega ao lookup de modelo e anexa statusCode")
    void m09MockedResponseSchemaWithRefDelegatesToExamplesMapAndAddsStatusCode() {
        // Dublê (Meszaros): Mock (responseSchema, examplesMap), Dummy (openAPI).
        // Isolado: Schema de resposta com $ref e mapa de modelos.
        // Por quê: valida o fluxo de R03 para resposta referenciada sem depender de OpenAPI quando o modelo é plano.
        Schema<?> responseSchema = mock(Schema.class);
        Schema<?> pet = new ObjectSchema().addProperty("id", new IntegerSchema().example(7));
        when(responseSchema.get$ref()).thenReturn("#/components/schemas/Pet");
        when(examplesMap.get("Pet")).thenReturn(pet);

        List<Map<String, String>> out = new ExampleGenerator(examplesMap, openAPI)
                .generateFromResponseSchema("201", responseSchema, new LinkedHashSet<>(Collections.singletonList(JSON)));

        assertAll("resposta com $ref e statusCode",
                () -> assertNotNull(out, "resultado não deve ser nulo"),
                () -> assertEquals(1, out.size(), "1 exemplo para application/json"),
                () -> assertEquals("201", out.get(0).get("statusCode"), "statusCode copiado para o exemplo"),
                () -> assertEquals(7, parse(out.get(0).get("example")).get("id").asInt(), "campo id resolvido"));
        verify(responseSchema, atLeastOnce()).get$ref();
        verify(examplesMap, times(1)).get("Pet");
        verifyNoInteractions(openAPI);
    }

    // ------------------------------------------------- precedência e contratos de Schema (Mock / Stub)

    @Test
    @DisplayName("M10 Schema mockado com example declarado: curto-circuita default, enum e limites numéricos")
    void m10MockedSchemaWithDeclaredExampleShortCircuitsOtherGetters() {
        // Dublê (Meszaros): Mock (property), Dummy (examplesMap, openAPI).
        // Isolado: Schema com getExample() preenchido.
        // Por quê: valida a precedência máxima de example (R04); verify(never()) prova que os demais metadados nem são lidos.
        Schema<?> property = mock(Schema.class);
        when(property.getExample()).thenReturn("declared-value");

        List<Map<String, String>> out = new ExampleGenerator(examplesMap, openAPI)
                .generate(null, Collections.singletonList(JSON), property);

        assertEquals("declared-value", parse(out.get(0).get("example")).asText(),
                "example declarado deve ser devolvido intacto");
        verify(property, atLeastOnce()).getExample();
        verify(property, never()).getDefault();
        verify(property, never()).getEnum();
        verify(property, never()).getMinimum();
        verify(property, never()).getMaximum();
        verifyNoInteractions(examplesMap, openAPI);
    }

    @Test
    @DisplayName("M11 StringSchema mockado com default: curto-circuita enum e format")
    void m11MockedStringSchemaDefaultShortCircuitsEnumAndFormat() {
        // Dublê (Meszaros): Mock (property), Dummy (examplesMap, openAPI).
        // Isolado: StringSchema com getDefault() configurado.
        // Por quê: comprova a precedência default > enum > format (R08) verificando que enum e format não são consultados.
        StringSchema property = mock(StringSchema.class);
        when(property.getDefault()).thenReturn("fixed-default");

        List<Map<String, String>> out = new ExampleGenerator(examplesMap, openAPI)
                .generate(null, Collections.singletonList(JSON), property);

        assertEquals("fixed-default", parse(out.get(0).get("example")).asText(),
                "valor default deve prevalecer em StringSchema");
        verify(property, atLeastOnce()).getDefault();
        verify(property, never()).getEnum();
        verify(property, never()).getFormat();
        verifyNoInteractions(examplesMap, openAPI);
    }

    @Test
    @DisplayName("M12 BooleanSchema mockado com default=false: lê getDefault() uma vez e não consulta enum")
    void m12MockedBooleanSchemaReadsDefaultAndReturnsFalse() {
        // Dublê (Meszaros): Mock (property), Dummy (examplesMap, openAPI).
        // Isolado: BooleanSchema com getDefault() = false.
        // Por quê: confirma que o gerador respeita o default booleano falso em vez de cair no padrão true (R08).
        BooleanSchema property = mock(BooleanSchema.class);
        when(property.getDefault()).thenReturn(Boolean.FALSE);

        List<Map<String, String>> out = new ExampleGenerator(examplesMap, openAPI)
                .generate(null, Collections.singletonList(JSON), property);

        assertFalse(parse(out.get(0).get("example")).asBoolean(), "default false deve ser preservado");
        verify(property, times(1)).getDefault();
        verify(property, never()).getEnum();
        verifyNoInteractions(examplesMap, openAPI);
    }

    @Test
    @DisplayName("M13 NumberSchema mockado com minimum e maximum: lê os limites e gera valor no intervalo")
    void m13MockedNumberSchemaReadsBounds() {
        // Dublê (Meszaros): Mock (property), Dummy (examplesMap, openAPI).
        // Isolado: NumberSchema fornecendo limites controlados [10, 20].
        // Por quê: confirma que os dois getters de limite são consultados exatamente uma vez e respeitados na saída (R07).
        NumberSchema property = mock(NumberSchema.class);
        when(property.getMinimum()).thenReturn(BigDecimal.valueOf(10));
        when(property.getMaximum()).thenReturn(BigDecimal.valueOf(20));

        List<Map<String, String>> out = new ExampleGenerator(examplesMap, openAPI)
                .generate(null, Collections.singletonList(JSON), property);

        double generated = parse(out.get(0).get("example")).asDouble();
        assertTrue(generated >= 10.0 && generated <= 20.0,
                "valor gerado deve respeitar [10, 20], obtido: " + generated);
        verify(property, times(1)).getMinimum();
        verify(property, times(1)).getMaximum();
        verify(property, never()).getEnum();
        verifyNoInteractions(examplesMap, openAPI);
    }

    @Test
    @DisplayName("M14 MapSchema mockado com getName() preenchido: usa o nome do schema como chave do mapa")
    void m14MockedMapSchemaWithNameUsesSchemaNameAsKey() {
        // Dublê (Meszaros): Mock (mapProperty), Dummy (examplesMap, openAPI).
        // Isolado: MapSchema com nome explícito e additionalProperties = DateSchema.
        // Por quê: exercita o ramo property.getName() != null de mapas (R10), verificando que a chave gerada deixa de ser "key".
        MapSchema mapProperty = mock(MapSchema.class);
        when(mapProperty.getName()).thenReturn("releaseDate");
        when(mapProperty.getAdditionalProperties()).thenReturn(new DateSchema());

        List<Map<String, String>> out = new ExampleGenerator(examplesMap, openAPI)
                .generate(null, Collections.singletonList(JSON), mapProperty);

        JsonNode json = parse(out.get(0).get("example"));
        assertAll("mapa com chave nomeada",
                () -> assertEquals(1, json.size(), "mapa deve ter exatamente 1 entrada"),
                () -> assertEquals("2000-01-23", json.get("releaseDate").asText(), "chave deve usar getName() do MapSchema"),
                () -> assertFalse(json.has("key"), "não deve usar chave genérica 'key' quando getName() != null"));
        verify(mapProperty, atLeastOnce()).getName();
        verify(mapProperty, atLeastOnce()).getAdditionalProperties();
        verifyNoInteractions(examplesMap, openAPI);
    }

    // ------------------------------------------------- efeito colateral, composição e guarda defensiva (Spy / Mock)

    @Test
    @DisplayName("M15 Spy de ObjectSchema e do mapa: grava cache com setExample na 1ª chamada e reutiliza na 2ª")
    void m15SpyObjectSchemaCachesGeneratedExampleAcrossCalls() {
        // Dublê (Meszaros): Spy (modelSpy, examplesSpy), Dummy (openAPI).
        // Isolado: observação das interações reais de leitura no mapa e gravação de cache (setExample) no modelo.
        // Por quê: documenta o contrato interno observado na Entrega 1 (E1/R06): na 1ª geração, resolveModelToExample
        // chama schema.setExample(values) uma vez; na 2ª chamada, o exemplo gravado é reutilizado sem nova escrita.
        ObjectSchema modelSpy = spy(new ObjectSchema());
        modelSpy.addProperty("id", new IntegerSchema().example(10));
        Map<String, Schema> examplesSpy = spy(new LinkedHashMap<>());
        examplesSpy.put("Item", modelSpy);

        ExampleGenerator generator = new ExampleGenerator(examplesSpy, openAPI);
        String first = generator.generate(null, Collections.singletonList(JSON), "Item").get(0).get("example");
        String second = generator.generate(null, Collections.singletonList(JSON), "Item").get(0).get("example");

        assertAll("reprodutibilidade com cache em schema",
                () -> assertEquals(first, second, "chamadas repetidas devem retornar o mesmo JSON"),
                () -> assertEquals(10, parse(first).get("id").asInt(), "valor da propriedade preservado"));
        verify(examplesSpy, times(2)).get("Item");
        verify(modelSpy, times(1)).setExample(any());
        verifyNoInteractions(openAPI);
    }

    @Test
    @DisplayName("M16 ComposedSchema (allOf) espiado com Components mockado: combina propriedades e grava cache")
    void m16AllOfSpyResolvesRefViaMockedComponentsAndCaches() {
        // Dublê (Meszaros): Spy (dogSpy), Mock (examplesMap, openAPI, components).
        // Isolado: resolução do $ref do allOf via OpenAPI/Components e efeito colateral setExample no ComposedSchema.
        // Por quê: garante que o allOf consulta OpenAPI -> Components -> getSchemas() para resolver Animal,
        // mescla as propriedades inline e armazena o resultado no schema composto (R13).
        ComposedSchema dogSpy = spy(new ComposedSchema());
        dogSpy.addAllOfItem(ref("Animal"));
        dogSpy.addAllOfItem(new ObjectSchema().addProperty("barks", new BooleanSchema()));
        Schema<?> animal = new ObjectSchema().addProperty("name", new StringSchema().example("Rex"));

        when(examplesMap.get("Dog")).thenReturn(dogSpy);
        when(openAPI.getComponents()).thenReturn(components);
        when(components.getSchemas()).thenReturn(Collections.singletonMap("Animal", animal));

        List<Map<String, String>> out = new ExampleGenerator(examplesMap, openAPI)
                .generate(null, Collections.singletonList(JSON), "Dog");

        JsonNode json = parse(out.get(0).get("example"));
        assertAll("allOf mesclado e cacheado",
                () -> assertEquals("Rex", json.get("name").asText(), "propriedade herdada via $ref"),
                () -> assertTrue(json.get("barks").asBoolean(), "propriedade inline do allOf"));
        verify(components, atLeastOnce()).getSchemas();
        verify(dogSpy, times(1)).setExample(any());
    }

    @Test
    @DisplayName("M17 oneOf com Components.getSchemas() mockado: para na 1ª alternativa válida e não consulta as demais")
    void m17OneOfShortCircuitsAfterFirstResolvableRef() {
        // Dublê (Meszaros): Mock (schemasInComponents, openAPI, components, examplesMap).
        // Isolado: mapa de schemas retornado por Components.getSchemas().
        // Por quê: em oneOf [Missing, Cat, Dog], o stream filter(hasValidRef).findFirst() deve pular Missing,
        // resolver Cat e nunca consultar Dog — interação verificável apenas com mock do mapa (R13).
        ComposedSchema pet = new ComposedSchema();
        pet.setOneOf(Arrays.asList(ref("Missing"), ref("Cat"), ref("Dog")));
        Schema<?> cat = new ObjectSchema().addProperty("kind", new StringSchema().example("cat"));

        @SuppressWarnings("unchecked")
        Map<String, Schema> schemasInComponents = mock(Map.class);
        when(examplesMap.get("Pet")).thenReturn(pet);
        when(openAPI.getComponents()).thenReturn(components);
        when(components.getSchemas()).thenReturn(schemasInComponents);
        when(schemasInComponents.get("Missing")).thenReturn(null);
        when(schemasInComponents.get("Cat")).thenReturn(cat);

        List<Map<String, String>> out = new ExampleGenerator(examplesMap, openAPI)
                .generate(null, Collections.singletonList(JSON), "Pet");

        assertEquals("cat", parse(out.get(0).get("example")).get("kind").asText(),
                "primeira alternativa resolvível (Cat) deve ser escolhida");
        verify(schemasInComponents, times(1)).get("Missing");
        verify(schemasInComponents, atLeastOnce()).get("Cat");
        verify(schemasInComponents, never()).get("Dog");
    }

    @Test
    @DisplayName("M18 ObjectSchema espiado com propriedade nula no mapa: guarda defensiva devolve string vazia sem NPE")
    void m18NullPropertyInsideObjectPropertiesMapHandledGracefully() {
        // Dublê (Meszaros): Spy (model), Mock (examplesMap), Dummy (openAPI).
        // Isolado: ObjectSchema espiado retornando mapa com uma propriedade mapeada para null.
        // Por quê: modelos construídos pelo parser normalmente não trazem valores nulos em properties; o spy com
        // stub parcial em getProperties() permite alcançar a guarda defensiva if (property == null) em
        // resolvePropertyToExample sem impedir setExample/getExample no modelo real.
        Map<String, Schema> props = new LinkedHashMap<>();
        props.put("broken", null);
        props.put("id", new IntegerSchema().example(9));
        ObjectSchema model = spy(new ObjectSchema());
        doReturn(props).when(model).getProperties();
        when(examplesMap.get("Partial")).thenReturn(model);

        List<Map<String, String>> out = assertDoesNotThrow(() -> new ExampleGenerator(examplesMap, openAPI)
                .generate(null, Collections.singletonList(JSON), "Partial"));

        JsonNode json = parse(out.get(0).get("example"));
        assertAll("tratamento defensivo de propriedade nula",
                () -> assertEquals("", json.get("broken").asText(), "propriedade nula deve gerar string vazia"),
                () -> assertEquals(9, json.get("id").asInt(), "propriedade válida seguinte deve ser mantida"));
        verify(model, atLeastOnce()).getProperties();
        verify(model, times(1)).setExample(any());
        verifyNoInteractions(openAPI);
    }
}
