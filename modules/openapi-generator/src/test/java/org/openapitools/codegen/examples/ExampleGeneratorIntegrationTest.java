package org.openapitools.codegen.examples;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.parser.OpenAPIParser;
import io.swagger.v3.core.util.Json;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.parser.OpenAPIV3Parser;
import io.swagger.v3.parser.core.models.ParseOptions;
import io.swagger.v3.parser.core.models.SwaggerParseResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Suíte de integração de {@link ExampleGenerator} (Entrega 2, item 2), sem mocks.
 * <p>
 * Estratégia de integração adotada: <strong>incremental Bottom-up (ascendente)</strong>. As unidades reais
 * inferiores — parser OpenAPI ({@link OpenAPIParser} / {@link OpenAPIV3Parser}), modelo {@link OpenAPI},
 * {@code ModelUtils}, serializador {@link Json}, {@link XmlExampleGenerator} e
 * {@link ExampleGenerator} — são integradas diretamente sem dublês, conduzidas por esta suíte como driver no mesmo
 * encadeamento executado por {@code DefaultCodegen.fromOperation} na CLI.
 * <p>
 * Os cenários I01 a I06 automatizam o caso manual CTM-EG-01 da Entrega 1 sobre os arquivos YAML reais em
 * {@code entrega1/hygor/testes-manuais/entradas/} ({@code spec-exemplos.yaml} e {@code spec-objeto-livre.yaml}).
 * Os cenários I07 a I11 exercitam especificações OpenAPI 3.0 multi-componentes reais (incluindo
 * {@code src/test/resources/3_0/example_generator_test.yaml}) cobrindo {@code $ref}, {@code allOf}/{@code oneOf}/
 * {@code anyOf}, recursão indireta, datas YAML convertidas em UTC e geração simultânea JSON + XML.
 * <p>
 * Os casos I04, I05 e I06 reproduzem defeitos upstream conhecidos (#25234, #25235 e #25237) e levam
 * {@code @Tag("bug-conhecido")} para que o PITest possa excluí-los enquanto a execução completa do Surefire registra
 * as falhas esperadas.
 */
class ExampleGeneratorIntegrationTest {

    /** O Surefire executa em modules/openapi-generator; a raiz do repositório fica dois níveis acima. */
    private static final Path ENTRADAS_E1 = Paths.get("..", "..", "entrega1", "hygor", "testes-manuais", "entradas");
    private static final Path SPEC_UPSTREAM = Paths.get("src", "test", "resources", "3_0", "example_generator_test.yaml");

    private static final String JSON = "application/json";
    private static final String XML = "application/xml";

    private static OpenAPI parseFile(Path file) {
        assertTrue(Files.isRegularFile(file), "arquivo de especificação não encontrado: " + file.toAbsolutePath());
        ParseOptions options = new ParseOptions();
        options.setResolve(true);
        SwaggerParseResult result = new OpenAPIParser().readLocation(file.toString(), null, options);
        assertNotNull(result.getOpenAPI(), "parser falhou ao carregar " + file + ": " + result.getMessages());
        return result.getOpenAPI();
    }

    private static OpenAPI parseYaml(String yaml) {
        ParseOptions options = new ParseOptions();
        options.setResolve(true);
        SwaggerParseResult result = new OpenAPIV3Parser().readContents(yaml, null, options);
        assertNotNull(result.getOpenAPI(), "parser falhou ao carregar YAML inline: " + result.getMessages());
        return result.getOpenAPI();
    }

    private static Schema<?> responseSchema(OpenAPI openAPI, String path, String statusCode, String mediaType) {
        return openAPI.getPaths()
                .get(path)
                .getGet()
                .getResponses()
                .get(statusCode)
                .getContent()
                .get(mediaType)
                .getSchema();
    }

    private static ExampleGenerator createGenerator(OpenAPI openAPI) {
        Map<String, Schema> schemas = (openAPI.getComponents() != null && openAPI.getComponents().getSchemas() != null)
                ? openAPI.getComponents().getSchemas()
                : Collections.emptyMap();
        return new ExampleGenerator(schemas, openAPI);
    }

    private static Set<String> produces(String... mediaTypes) {
        return new LinkedHashSet<>(Arrays.asList(mediaTypes));
    }

    private static JsonNode parseJson(String json) {
        try {
            return Json.mapper().readTree(json);
        } catch (Exception e) {
            throw new AssertionError("exemplo gerado não é JSON válido: " + json, e);
        }
    }

    // ------------------------------------------------- automação do CTM-EG-01 (spec-exemplos.yaml e spec-objeto-livre.yaml)

    @Test
    @DisplayName("I01 spec-exemplos.yaml (GET /pets/{id}): preserva examples declarados e corta autorreferência Pet.parent")
    void i01SpecExemplosPetPreservesExamplesAndCutsSelfRef() {
        OpenAPI openAPI = parseFile(ENTRADAS_E1.resolve("spec-exemplos.yaml"));
        Schema<?> schema = responseSchema(openAPI, "/pets/{id}", "200", JSON);

        List<Map<String, String>> out = assertTimeoutPreemptively(Duration.ofSeconds(5),
                () -> createGenerator(openAPI).generateFromResponseSchema("200", schema, produces(JSON)));

        assertNotNull(out, "resposta com $ref Pet deve produzir exemplo");
        assertEquals(1, out.size(), "deve gerar 1 exemplo para application/json");
        JsonNode json = parseJson(out.get(0).get("example"));
        assertAll("exemplo de GET /pets/{id} (CTM-EG-01 passo 2)",
                () -> assertEquals("200", out.get(0).get("statusCode"), "statusCode 200 preservado"),
                () -> assertEquals(JSON, out.get(0).get("contentType"), "contentType application/json"),
                () -> assertEquals(10, json.get("id").asInt(), "example declarado de id preservado"),
                () -> assertEquals("Rex", json.get("name").asText(), "example declarado de name preservado"),
                () -> assertFalse(json.hasNonNull("parent"), "autorreferência Pet.parent deve ser cortada: " + json));
    }

    @Test
    @DisplayName("I02 spec-exemplos.yaml (GET /status): objeto inline com example vindo do swagger-parser preserva contentType e corpo")
    void i02SpecExemplosInlineObjectExampleWorksAcrossParserBoundary() {
        // Demonstra o contrato real entre swagger-parser e ExampleGenerator (CTM-EG-01 passo 3):
        // o parser entrega o example inline como Jackson ObjectNode (e não java.util.Map),
        // evitando a falha programática #25236 observada em CT-EG-45.
        OpenAPI openAPI = parseFile(ENTRADAS_E1.resolve("spec-exemplos.yaml"));
        Schema<?> schema = responseSchema(openAPI, "/status", "200", JSON);

        List<Map<String, String>> out = createGenerator(openAPI)
                .generateFromResponseSchema("200", schema, produces(JSON));

        assertNotNull(out, "resposta inline com example deve produzir exemplo");
        assertEquals(1, out.size(), "1 exemplo para o tipo de mídia produzido: " + out);
        JsonNode json = parseJson(out.get(0).get("example"));
        assertAll("exemplo de GET /status (CTM-EG-01 passo 3)",
                () -> assertEquals("200", out.get(0).get("statusCode"), "statusCode 200"),
                () -> assertEquals(JSON, out.get(0).get("contentType"), "contentType deve permanecer application/json"),
                () -> assertEquals(1, json.get("id").asInt(), "campo id do example inline"),
                () -> assertEquals("Rex", json.get("name").asText(), "campo name do example inline"));
    }

    @Test
    @DisplayName("I03 spec-objeto-livre.yaml (GET /health): objeto livre com example declarado preserva status e uptime")
    void i03SpecObjetoLivrePreservesFreeFormExample() {
        OpenAPI openAPI = parseFile(ENTRADAS_E1.resolve("spec-objeto-livre.yaml"));
        Schema<?> schema = responseSchema(openAPI, "/health", "200", JSON);

        List<Map<String, String>> out = createGenerator(openAPI)
                .generateFromResponseSchema("200", schema, produces(JSON));

        assertNotNull(out, "objeto livre com example deve produzir saída");
        assertEquals(1, out.size(), "deve retornar 1 entrada");
        JsonNode json = parseJson(out.get(0).get("example"));
        assertAll("exemplo de GET /health (CTM-EG-01 passo 7)",
                () -> assertEquals("200", out.get(0).get("statusCode"), "statusCode 200"),
                () -> assertEquals(JSON, out.get(0).get("contentType"), "contentType application/json"),
                () -> assertEquals("UP", json.get("status").asText(), "campo status preservado"),
                () -> assertEquals(42, json.get("uptime").asInt(), "campo uptime preservado"));
    }

    @Test
    @Tag("bug-conhecido") // issue #25234 (F1): maximum negativo e exclusiveMinimum violados em CTM-EG-01 passo 4
    @DisplayName("I04 spec-exemplos.yaml (GET /temperature): restrições numéricas celsius <= -5 e level > 0")
    void i04SpecExemplosReadingNumericConstraints() {
        OpenAPI openAPI = parseFile(ENTRADAS_E1.resolve("spec-exemplos.yaml"));
        Schema<?> schema = responseSchema(openAPI, "/temperature", "200", JSON);

        List<Map<String, String>> out = createGenerator(openAPI)
                .generateFromResponseSchema("200", schema, produces(JSON));

        JsonNode json = parseJson(out.get(0).get("example"));
        assertAll("restrições numéricas de Reading (CTM-EG-01 passo 4)",
                () -> assertTrue(json.get("celsius").asInt() <= -5,
                        "celsius deve respeitar maximum -5, obtido: " + json.get("celsius")),
                () -> assertTrue(json.get("level").asInt() > 0,
                        "level deve respeitar minimum 0 exclusivo, obtido: " + json.get("level")));
    }

    @Test
    @Tag("bug-conhecido") // issue #25235 (F2): minItems=3 ignorado em CTM-EG-01 passo 5
    @DisplayName("I05 spec-exemplos.yaml (GET /temperature): array samples respeita minItems=3")
    void i05SpecExemplosReadingArrayMinItems() {
        OpenAPI openAPI = parseFile(ENTRADAS_E1.resolve("spec-exemplos.yaml"));
        Schema<?> schema = responseSchema(openAPI, "/temperature", "200", JSON);

        List<Map<String, String>> out = createGenerator(openAPI)
                .generateFromResponseSchema("200", schema, produces(JSON));

        JsonNode samples = parseJson(out.get(0).get("example")).get("samples");
        assertTrue(samples.isArray() && samples.size() >= 3,
                "samples deve ter ao menos 3 itens (minItems: 3), obtido: " + samples);
    }

    @Test
    @Tag("bug-conhecido") // issue #25237 (F4): type: object sem properties gera string "{}" em CTM-EG-01 passo 6
    @DisplayName("I06 spec-exemplos.yaml (GET /temperature): propriedade metadata (type: object) gera objeto JSON")
    void i06SpecExemplosReadingEmptyObjectMetadata() {
        OpenAPI openAPI = parseFile(ENTRADAS_E1.resolve("spec-exemplos.yaml"));
        Schema<?> schema = responseSchema(openAPI, "/temperature", "200", JSON);

        List<Map<String, String>> out = createGenerator(openAPI)
                .generateFromResponseSchema("200", schema, produces(JSON));

        JsonNode metadata = parseJson(out.get(0).get("example")).get("metadata");
        assertTrue(metadata.isObject(),
                "metadata (type: object) deve ser objeto JSON, obtido " + metadata.getNodeType() + ": " + metadata);
    }

    // ------------------------------------------------- integração com spec upstream (example_generator_test.yaml)

    @Test
    @DisplayName("I07 example_generator_test.yaml: allOf multinível mescla propriedades de todos os ancestrais")
    void i07UpstreamSpecAllOfHierarchy() {
        OpenAPI openAPI = parseFile(SPEC_UPSTREAM);
        Schema<?> schema = responseSchema(openAPI, "/generate_from_response_schema_with_allOf_child_composed_model", "200", JSON);

        List<Map<String, String>> out = createGenerator(openAPI)
                .generateFromResponseSchema("200", schema, produces(JSON));

        assertNotNull(out, "allOf multinível deve produzir exemplo");
        JsonNode json = parseJson(out.get(0).get("example"));
        assertAll("propriedades mescladas nos 3 níveis do allOf",
                () -> assertEquals("example schema property value",
                        json.get("example_schema_property").asText(), "propriedade do modelo base"),
                () -> assertEquals("example schema property value composed",
                        json.get("example_schema_property_composed").asText(), "propriedade do nível intermediário"),
                () -> assertEquals("example schema property value composed parent",
                        json.get("example_schema_property_composed_parent").asText(), "propriedade do nível filho"));
    }

    @Test
    @DisplayName("I08 example_generator_test.yaml: oneOf e anyOf selecionam a primeira alternativa resolvível")
    void i08UpstreamSpecOneOfAndAnyOfResolveFirstAlternative() {
        OpenAPI openAPI = parseFile(SPEC_UPSTREAM);
        ExampleGenerator generator = createGenerator(openAPI);
        Schema<?> oneOfSchema = responseSchema(openAPI, "/generate_from_response_schema_with_oneOf_composed_model", "200", JSON);
        Schema<?> anyOfSchema = responseSchema(openAPI, "/generate_from_response_schema_with_anyOf_composed_model", "200", JSON);

        List<Map<String, String>> oneOfOut = generator.generateFromResponseSchema("200", oneOfSchema, produces(JSON));
        List<Map<String, String>> anyOfOut = generator.generateFromResponseSchema("200", anyOfSchema, produces(JSON));

        assertAll("resolução real de oneOf e anyOf",
                () -> assertEquals("example schema property value",
                        parseJson(oneOfOut.get(0).get("example")).get("example_schema_property").asText(),
                        "oneOf deve resolver ExampleSchema"),
                () -> assertEquals("example schema property value",
                        parseJson(anyOfOut.get(0).get("example")).get("example_schema_property").asText(),
                        "anyOf deve resolver ExampleSchema"));
    }

    @Test
    @DisplayName("I09 example_generator_test.yaml: data YAML convertida pelo parser é formatada como yyyy-MM-dd em UTC")
    void i09UpstreamSpecDateParsedFromYamlFormattedInUtc() {
        OpenAPI openAPI = parseFile(SPEC_UPSTREAM);
        Schema<?> schema = responseSchema(openAPI, "/generate_from_response_schema_with_date_format", "200", JSON);

        List<Map<String, String>> out = createGenerator(openAPI)
                .generateFromResponseSchema("200", schema, produces(JSON));

        JsonNode json = parseJson(out.get(0).get("example"));
        assertAll("integração parser YAML Date -> ExampleGenerator UTC",
                () -> assertEquals("2024-01-01", json.get("date_with_example").asText(),
                        "data declarada no YAML deve ser formatada em yyyy-MM-dd UTC"),
                () -> assertEquals("2000-01-23", json.get("date_without_example").asText(),
                        "data sem example usa valor padrão do formato date"));
    }

    // ------------------------------------------------- specs realistas multi-componentes (JSON + XML + ciclos)

    @Test
    @DisplayName("I10 spec OpenAPI 3.0 multi-componentes com JSON e XML: integra ExampleGenerator e XmlExampleGenerator")
    void i10MultiComponentSpecGeneratesBothJsonAndXml() {
        String yaml = ""
                + "openapi: 3.0.3\n"
                + "info:\n"
                + "  title: Catalog API\n"
                + "  version: 1.0.0\n"
                + "paths:\n"
                + "  /books/{isbn}:\n"
                + "    get:\n"
                + "      responses:\n"
                + "        '200':\n"
                + "          description: ok\n"
                + "          content:\n"
                + "            application/json:\n"
                + "              schema:\n"
                + "                $ref: '#/components/schemas/Book'\n"
                + "            application/xml:\n"
                + "              schema:\n"
                + "                $ref: '#/components/schemas/Book'\n"
                + "components:\n"
                + "  schemas:\n"
                + "    Author:\n"
                + "      type: object\n"
                + "      properties:\n"
                + "        fullName:\n"
                + "          type: string\n"
                + "          example: Grace Hopper\n"
                + "    Book:\n"
                + "      type: object\n"
                + "      xml:\n"
                + "        name: book\n"
                + "      properties:\n"
                + "        id:\n"
                + "          type: string\n"
                + "          format: uuid\n"
                + "        title:\n"
                + "          type: string\n"
                + "          example: Compilers\n"
                + "        edition:\n"
                + "          type: string\n"
                + "          enum: [first, second]\n"
                + "        author:\n"
                + "          $ref: '#/components/schemas/Author'\n";

        OpenAPI openAPI = parseYaml(yaml);
        Schema<?> schema = responseSchema(openAPI, "/books/{isbn}", "200", JSON);

        List<Map<String, String>> out = createGenerator(openAPI)
                .generateFromResponseSchema("200", schema, produces(JSON, XML));

        assertEquals(2, out.size(), "deve gerar 1 exemplo JSON e 1 exemplo XML");
        JsonNode json = parseJson(out.get(0).get("example"));
        String xml = out.get(1).get("example");
        assertAll("saída integrada JSON + XML",
                () -> assertEquals("200", out.get(0).get("statusCode"), "statusCode no JSON"),
                () -> assertEquals(JSON, out.get(0).get("generatedContentType"), "generatedContentType JSON"),
                () -> assertEquals("046b6c7f-0b8a-43b9-b35d-6489e6daee91", json.get("id").asText(), "UUID padrão"),
                () -> assertEquals("Compilers", json.get("title").asText(), "example de title"),
                () -> assertEquals("first", json.get("edition").asText(), "primeiro valor do enum"),
                () -> assertEquals("Grace Hopper", json.at("/author/fullName").asText(), "$ref Author resolvido"),
                () -> assertEquals("200", out.get(1).get("statusCode"), "statusCode no XML"),
                () -> assertEquals(XML, out.get(1).get("generatedContentType"), "generatedContentType XML"),
                () -> assertTrue(xml.contains("<book>") && xml.contains("</book>"), "tag raiz XML customizada: " + xml),
                () -> assertTrue(xml.contains("<title>Compilers</title>"), "elemento title presente no XML: " + xml));
    }

    @Test
    @DisplayName("I11 spec multi-componentes com ciclo indireto, mapa, array e ordem de campos: termina e preserva ordem")
    void i11MultiComponentSpecIndirectCycleMapArrayAndPropertyOrder() {
        String yaml = ""
                + "openapi: 3.0.3\n"
                + "info:\n"
                + "  title: Org API\n"
                + "  version: 1.0.0\n"
                + "paths:\n"
                + "  /departments:\n"
                + "    get:\n"
                + "      responses:\n"
                + "        '200':\n"
                + "          description: ok\n"
                + "          content:\n"
                + "            application/json:\n"
                + "              schema:\n"
                + "                $ref: '#/components/schemas/Department'\n"
                + "components:\n"
                + "  schemas:\n"
                + "    Department:\n"
                + "      type: object\n"
                + "      properties:\n"
                + "        code:\n"
                + "          type: string\n"
                + "          default: ENG\n"
                + "        tags:\n"
                + "          type: array\n"
                + "          maxItems: 3\n"
                + "          items:\n"
                + "            type: string\n"
                + "            example: core\n"
                + "        labels:\n"
                + "          type: object\n"
                + "          additionalProperties:\n"
                + "            type: string\n"
                + "            format: uri\n"
                + "        lead:\n"
                + "          $ref: '#/components/schemas/Manager'\n"
                + "    Manager:\n"
                + "      type: object\n"
                + "      properties:\n"
                + "        email:\n"
                + "          type: string\n"
                + "        department:\n"
                + "          $ref: '#/components/schemas/Department'\n";

        OpenAPI openAPI = parseYaml(yaml);
        Schema<?> schema = responseSchema(openAPI, "/departments", "200", JSON);

        List<Map<String, String>> out = assertTimeoutPreemptively(Duration.ofSeconds(5),
                () -> createGenerator(openAPI).generateFromResponseSchema("200", schema, produces(JSON)));

        JsonNode json = parseJson(out.get(0).get("example"));
        List<String> fields = new ArrayList<>();
        json.fieldNames().forEachRemaining(fields::add);
        assertAll("integração ciclo indireto + array + mapa + ordem",
                () -> assertEquals(Arrays.asList("code", "tags", "labels", "lead"), fields,
                        "ordem declarada no YAML deve ser preservada"),
                () -> assertEquals("ENG", json.get("code").asText(), "default de string preservado"),
                () -> assertEquals(3, json.get("tags").size(), "maxItems=3 respeitado"),
                () -> assertEquals("https://openapi-generator.tech", json.at("/labels/key").asText(),
                        "mapa com additionalProperties uri"),
                () -> assertEquals("email", json.at("/lead/email").asText(),
                        "fallback de string usa nome da propriedade no modelo referenciado"),
                () -> assertFalse(json.at("/lead").hasNonNull("department"),
                        "ciclo indireto Department -> Manager -> Department deve ser cortado"));
    }
}
