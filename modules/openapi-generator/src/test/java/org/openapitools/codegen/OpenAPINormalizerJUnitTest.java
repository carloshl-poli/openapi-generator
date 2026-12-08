package org.openapitools.codegen;

import io.swagger.v3.oas.models.Components;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.swagger.v3.oas.models.media.XML;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.LoggerFactory;
import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;
import java.io.File;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import io.swagger.v3.oas.models.callbacks.Callback;
import io.swagger.v3.oas.models.headers.Header;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.Discriminator;
import io.swagger.v3.oas.models.media.JsonSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.openapitools.codegen.utils.ModelUtils;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.BooleanSchema;
import io.swagger.v3.oas.models.media.ComposedSchema;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MapSchema;
import io.swagger.v3.oas.models.media.NumberSchema;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Unit tests for {@link OpenAPINormalizer}, exercised through its public API
 * (constructor with {@code (OpenAPI, Map)} rules, {@link OpenAPINormalizer#normalizeSchema},
 * {@link OpenAPINormalizer#getRule} and {@code normalize()} in the same package).
 *
 * <p>Cases CT-NO-01..CT-NO-36 follow the oracle rules R01..R06 of the test plan
 * (spreadsheet {@code entrega1/ludwig/planilha-oraculos-matriz-OpenAPINormalizer.xlsx}).
 * The main oracle is {@code docs/customization.md} (openapi-normalizer section)
 * plus the rule comments in {@code OpenAPINormalizer} itself.
 */
public class OpenAPINormalizerJUnitTest {

    // ---------------------------------------------------------------- helpers

    private static OpenAPI emptyApi() {
        return new OpenAPI().components(new Components().schemas(new LinkedHashMap<>()));
    }

    private static OpenAPINormalizer normalizer(OpenAPI api, Map<String, String> rules) {
        return new OpenAPINormalizer(api, rules);
    }

    private static OpenAPI apiWithSchemas(Map<String, Schema> schemas) {
        return new OpenAPI().components(new Components().schemas(schemas));
    }

    private static Operation opWithTags(String... tags) {
        Operation op = new Operation().operationId("op");
        op.setTags(new ArrayList<>(Arrays.asList(tags)));
        return op;
    }

    private static OpenAPI apiWithOperation(Operation op) {
        OpenAPI api = emptyApi();
        api.paths(new Paths().addPathItem("/t", new PathItem().get(op)));
        return api;
    }

    private static List<String> tagsOf(OpenAPI api) {
        return api.getPaths().get("/t").getGet().getTags();
    }

    // ------------------------------------------------- R00: rule processing

    @Nested
    @DisplayName("R00 - processamento de regras")
    class RuleProcessing {

        @Test
        @DisplayName("CT-NO-01: regras de simplificacao sao true por padrao; as de tag/x-internal sao false")
        void defaults() {
            OpenAPINormalizer n = normalizer(emptyApi(), new HashMap<>());

            assertAll(
                    () -> assertTrue(n.getRule("SIMPLIFY_ONEOF_ANYOF")),
                    () -> assertTrue(n.getRule("SIMPLIFY_BOOLEAN_ENUM")),
                    () -> assertTrue(n.getRule("SIMPLIFY_ONEOF_ANYOF_ENUM")),
                    () -> assertTrue(n.getRule("REFACTOR_ALLOF_WITH_PROPERTIES_ONLY")),
                    () -> assertFalse(n.getRule("KEEP_ONLY_FIRST_TAG_IN_OPERATION")),
                    () -> assertFalse(n.getRule("SET_TAGS_TO_OPERATIONID")),
                    () -> assertFalse(n.getRule("REMOVE_X_INTERNAL")));
        }

        @Test
        @DisplayName("CT-NO-02: valor \"false\" desliga regra ligada por padrao; \"true\" liga regra desligada")
        void explicitValues() {
            OpenAPINormalizer n = normalizer(emptyApi(), Map.of(
                    "SIMPLIFY_BOOLEAN_ENUM", "false",
                    "KEEP_ONLY_FIRST_TAG_IN_OPERATION", "true"));

            assertAll(
                    () -> assertFalse(n.getRule("SIMPLIFY_BOOLEAN_ENUM")),
                    () -> assertTrue(n.getRule("KEEP_ONLY_FIRST_TAG_IN_OPERATION")));
        }

        @Test
        @DisplayName("CT-NO-03: nome de regra invalido nao lanca excecao e nao afeta as demais regras")
        void invalidRuleNameIsIgnored() {
            OpenAPI api = TestUtils.parseSpec("src/test/resources/3_0/simplifyBooleanEnum_test.yaml");
            assertDoesNotThrow(() -> normalizer(api, Map.of("NO_SUCH_RULE", "true")).normalize());

            Schema s = api.getComponents().getSchemas().get("BooleanEnumTest");
            assertNull(((BooleanSchema) s.getProperties().get("boolean_enum")).getEnum(),
                    "default SIMPLIFY_BOOLEAN_ENUM must still apply");
        }

        @Test
        @DisplayName("CT-NO-04: DISABLE_ALL pula a normalizacao mesmo com regras default true")
        void disableAllSkipsNormalization() {
            OpenAPI api = TestUtils.parseSpec("src/test/resources/3_0/simplifyBooleanEnum_test.yaml");

            normalizer(api, Map.of("DISABLE_ALL", "true")).normalize();

            Schema s = api.getComponents().getSchemas().get("BooleanEnumTest");
            assertEquals(2, ((BooleanSchema) s.getProperties().get("boolean_enum")).getEnum().size());
        }

        @Test
        @DisplayName("CT-NO-05: createNormalizer sem NORMALIZER_CLASS devolve OpenAPINormalizer")
        void factoryDefault() {
            assertTrue(OpenAPINormalizer.createNormalizer(emptyApi(), Map.of()) instanceof OpenAPINormalizer);
        }

        @Test
        @DisplayName("CT-NO-33: regra desconhecida em getRule devolve false")
        void unknownRuleIsFalse() {
            assertFalse(normalizer(emptyApi(), new HashMap<>()).getRule("NO_SUCH_RULE"));
        }
    }

    // ------------------------------------------------- R01: SIMPLIFY_BOOLEAN_ENUM

    @Nested
    @DisplayName("R01 - SIMPLIFY_BOOLEAN_ENUM")
    class SimplifyBooleanEnum {

        @Test
        @DisplayName("CT-NO-06: enum [true,false] e apagado com a regra ligada")
        void fullBooleanEnumIsErased() {
            BooleanSchema property = new BooleanSchema();
            property.setEnum(new ArrayList<>(Arrays.asList(true, false)));

            normalizer(emptyApi(), Map.of("SIMPLIFY_BOOLEAN_ENUM", "true"))
                    .normalizeSchema(property, new java.util.HashSet<>());

            assertNull(property.getEnum());
        }

        @Test
        @DisplayName("CT-NO-36: enum de valor unico [true] tambem e apagado")
        void singleValueBooleanEnumIsErased() {
            BooleanSchema property = new BooleanSchema();
            property.setEnum(new ArrayList<>(List.of(true)));

            normalizer(emptyApi(), Map.of("SIMPLIFY_BOOLEAN_ENUM", "true"))
                    .normalizeSchema(property, new java.util.HashSet<>());

            assertNull(property.getEnum());
        }

        @Test
        @DisplayName("CT-NO-07: fixture yaml - BooleanEnumTest perde o enum apos normalize()")
        void yamlFixture() {
            OpenAPI api = TestUtils.parseSpec("src/test/resources/3_0/simplifyBooleanEnum_test.yaml");
            Schema before = api.getComponents().getSchemas().get("BooleanEnumTest");
            assertEquals(2, ((BooleanSchema) before.getProperties().get("boolean_enum")).getEnum().size());

            normalizer(api, Map.of("SIMPLIFY_BOOLEAN_ENUM", "true")).normalize();

            Schema after = api.getComponents().getSchemas().get("BooleanEnumTest");
            assertNull(((BooleanSchema) after.getProperties().get("boolean_enum")).getEnum());
        }

        @Test
        @DisplayName("CT-NO-08: regra desligada mantem o enum")
        void disabledKeepsEnum() {
            OpenAPI api = TestUtils.parseSpec("src/test/resources/3_0/simplifyBooleanEnum_test.yaml");

            normalizer(api, Map.of("SIMPLIFY_BOOLEAN_ENUM", "false")).normalize();

            Schema s = api.getComponents().getSchemas().get("BooleanEnumTest");
            assertEquals(2, ((BooleanSchema) s.getProperties().get("boolean_enum")).getEnum().size());
        }

        @Test
        @DisplayName("CT-NO-09: boolean sem enum nao quebra e continua sem enum")
        void noEnumNoCrash() {
            BooleanSchema property = new BooleanSchema();

            assertDoesNotThrow(() -> normalizer(emptyApi(), Map.of("SIMPLIFY_BOOLEAN_ENUM", "true"))
                    .normalizeSchema(property, new java.util.HashSet<>()));
            assertNull(property.getEnum());
        }

        @Test
        @DisplayName("CT-NO-10: enum de string nao e tocado por esta regra")
        void stringEnumUntouched() {
            StringSchema property = new StringSchema();
            property.setEnum(new ArrayList<>(Arrays.asList("a", "b")));

            normalizer(emptyApi(), Map.of("SIMPLIFY_BOOLEAN_ENUM", "true"))
                    .normalizeSchema(property, new java.util.HashSet<>());

            assertEquals(Arrays.asList("a", "b"), property.getEnum());
        }
    }

    // ------------------------------------------------- R02: SIMPLIFY_ONEOF_ANYOF

    @Nested
    @DisplayName("R02 - SIMPLIFY_ONEOF_ANYOF")
    class SimplifyOneOfAnyOf {

        @Test
        @DisplayName("CT-NO-11: SingleAnyOfTest de 1 sub-schema vira string com o enum")
        void singleAnyOfBecomesString() {
            OpenAPI api = TestUtils.parseSpec("src/test/resources/3_0/simplifyOneOfAnyOf_test.yaml");
            assertEquals(1, api.getComponents().getSchemas().get("SingleAnyOfTest").getAnyOf().size());

            normalizer(api, Map.of("SIMPLIFY_ONEOF_ANYOF", "true")).normalize();

            Schema s = api.getComponents().getSchemas().get("SingleAnyOfTest");
            assertAll(
                    () -> assertNull(s.getAnyOf()),
                    () -> assertEquals("string", s.getType()),
                    () -> assertEquals(2, s.getEnum().size()));
        }

        @Test
        @DisplayName("CT-NO-12: AnyOfTest com null vira string nullable")
        void anyOfWithNullBecomesNullable() {
            OpenAPI api = TestUtils.parseSpec("src/test/resources/3_0/simplifyOneOfAnyOf_test.yaml");

            normalizer(api, Map.of("SIMPLIFY_ONEOF_ANYOF", "true")).normalize();

            Schema s = api.getComponents().getSchemas().get("AnyOfTest");
            assertAll(
                    () -> assertNull(s.getAnyOf()),
                    () -> assertTrue(s instanceof StringSchema),
                    () -> assertTrue(s.getNullable()));
        }

        @Test
        @DisplayName("CT-NO-13: com SIMPLIFY_ONEOF_ANYOF e SIMPLIFY_ONEOF_ANYOF_ENUM off, anyOf unitario e mantido")
        void bothRulesOffKeepsAnyOf() {
            OpenAPI api = TestUtils.parseSpec("src/test/resources/3_0/simplifyOneOfAnyOf_test.yaml");

            normalizer(api, Map.of("SIMPLIFY_ONEOF_ANYOF", "false",
                    "SIMPLIFY_ONEOF_ANYOF_ENUM", "false")).normalize();

            assertEquals(1, api.getComponents().getSchemas().get("SingleAnyOfTest").getAnyOf().size());
        }

        @Test
        @DisplayName("CT-NO-14: DISABLE_ALL mantem o anyOf original")
        void disableAllKeepsAnyOf() {
            OpenAPI api = TestUtils.parseSpec("src/test/resources/3_0/simplifyOneOfAnyOf_test.yaml");

            normalizer(api, Map.of("DISABLE_ALL", "true")).normalize();

            assertEquals(1, api.getComponents().getSchemas().get("SingleAnyOfTest").getAnyOf().size());
        }
    }

    // ------------------------------------------------- R03: SIMPLIFY_ONEOF_ANYOF_ENUM

    @Nested
    @DisplayName("R03 - SIMPLIFY_ONEOF_ANYOF_ENUM")
    class SimplifyOneOfAnyOfEnum {

        @Test
        @DisplayName("CT-NO-15: ColorEnum (oneOf de enums unitarios) vira um unico enum string")
        void colorEnumMerged() {
            OpenAPI api = TestUtils.parseSpec("src/test/resources/3_0/simplifyOneOfWithEnums_test.yaml");

            normalizer(api, Map.of("SIMPLIFY_ONEOF_ANYOF_ENUM", "true")).normalize();

            Schema s = api.getComponents().getSchemas().get("ColorEnum");
            assertAll(
                    () -> assertNull(s.getOneOf()),
                    () -> assertEquals("string", s.getType()),
                    () -> assertEquals(Arrays.asList("red", "green", "blue", "yellow", "purple"), s.getEnum()));
        }

        @Test
        @DisplayName("CT-NO-16: oneOf de $refs para enums (combinedRefsEnum) vira enum [A,B,C,D]")
        void refsToEnumsMerged() {
            OpenAPI api = TestUtils.parseSpec("src/test/resources/3_0/simplifyOneOfWithEnums_test.yaml");

            normalizer(api, Map.of("SIMPLIFY_ONEOF_ANYOF_ENUM", "true")).normalize();

            Schema s = api.getComponents().getSchemas().get("combinedRefsEnum");
            assertAll(
                    () -> assertNull(s.getOneOf()),
                    () -> assertEquals(Arrays.asList("A", "B", "C", "D"), s.getEnum()));
        }

        @Test
        @DisplayName("CT-NO-17: regra desligada mantem o oneOf do parametro")
        void disabledKeepsOneOf() {
            OpenAPI api = TestUtils.parseSpec("src/test/resources/3_0/simplifyOneOfWithEnums_test.yaml");

            normalizer(api, Map.of("SIMPLIFY_ONEOF_ANYOF_ENUM", "false")).normalize();

            Schema param = api.getPaths().get("/test").getGet().getParameters().get(0).getSchema();
            assertAll(
                    () -> assertNotNull(param.getOneOf()),
                    () -> assertNull(param.getEnum()));
        }

        @Test
        @DisplayName("CT-NO-18: oneOf misto (enum + nao-enum) nao e fundido")
        void mixedOneOfKept() {
            ComposedSchema mixed = new ComposedSchema();
            StringSchema en = new StringSchema();
            en.setEnum(new ArrayList<>(List.of("a")));
            mixed.addOneOfItem(en);
            mixed.addOneOfItem(new IntegerSchema());

            Schema out = normalizer(emptyApi(), Map.of("SIMPLIFY_ONEOF_ANYOF_ENUM", "true"))
                    .normalizeSchema(mixed, new java.util.HashSet<>());

            assertNotNull(out.getOneOf(), "mixed oneOf must be kept");
            assertEquals(2, out.getOneOf().size());
        }
    }

    // ------------------------------------------------- R04/R05: tags

    @Nested
    @DisplayName("R04/R05 - regras de tag")
    class Tags {

        @Test
        @DisplayName("CT-NO-19: KEEP_ONLY_FIRST_TAG reduz [person,basic] a [person]")
        void keepFirstTag() {
            OpenAPI api = apiWithOperation(opWithTags("person", "basic"));

            normalizer(api, Map.of("KEEP_ONLY_FIRST_TAG_IN_OPERATION", "true")).normalize();

            assertEquals(List.of("person"), tagsOf(api));
        }

        @ParameterizedTest(name = "CT-NO-31: KEEP_ONLY_FIRST_TAG com {0} tags mantem a primeira")
        @CsvSource({"alpha,beta,gamma,alpha", "a,b,a"})
        void keepFirstTagParametrized(String csv) {
            String[] tags = csv.split(",");
            OpenAPI api = apiWithOperation(opWithTags(tags));

            normalizer(api, Map.of("KEEP_ONLY_FIRST_TAG_IN_OPERATION", "true")).normalize();

            assertEquals(List.of(tags[0]), tagsOf(api));
        }

        @Test
        @DisplayName("CT-NO-20: operacao com 1 tag nao e alterada")
        void singleTagUntouched() {
            OpenAPI api = apiWithOperation(opWithTags("person"));

            normalizer(api, Map.of("KEEP_ONLY_FIRST_TAG_IN_OPERATION", "true")).normalize();

            assertEquals(List.of("person"), tagsOf(api));
        }

        @Test
        @DisplayName("CT-NO-21: operacao sem tags nao quebra e continua sem tags")
        void noTagsNoCrash() {
            OpenAPI api = apiWithOperation(new Operation().operationId("op"));

            assertDoesNotThrow(() -> normalizer(api,
                    Map.of("KEEP_ONLY_FIRST_TAG_IN_OPERATION", "true")).normalize());
            assertNull(tagsOf(api));
        }

        @Test
        @DisplayName("CT-NO-22: regra desligada mantem [person,basic]")
        void disabledKeepsTags() {
            OpenAPI api = apiWithOperation(opWithTags("person", "basic"));

            normalizer(api, new HashMap<>()).normalize();

            assertEquals(Arrays.asList("person", "basic"), tagsOf(api));
        }

        @Test
        @DisplayName("CT-NO-23: SET_TAGS_FOR_ALL_OPERATIONS=core redefine as tags")
        void setTagsForAll() {
            OpenAPI api = apiWithOperation(opWithTags("person", "basic"));

            normalizer(api, Map.of("SET_TAGS_FOR_ALL_OPERATIONS", "core")).normalize();

            assertEquals(List.of("core"), tagsOf(api));
        }

        @Test
        @DisplayName("CT-NO-32: SET_TAGS_FOR_ALL_OPERATIONS vazio nao altera as tags")
        void setTagsForAllEmpty() {
            OpenAPI api = apiWithOperation(opWithTags("person", "basic"));

            normalizer(api, Map.of("SET_TAGS_FOR_ALL_OPERATIONS", "")).normalize();

            assertEquals(Arrays.asList("person", "basic"), tagsOf(api));
        }

        @Test
        @DisplayName("CT-NO-24: SET_TAGS_TO_OPERATIONID usa o operationId; sem ele usa \"default\"")
        void setTagsToOperationId() {
            OpenAPI withId = apiWithOperation(opWithTags("person"));
            normalizer(withId, Map.of("SET_TAGS_TO_OPERATIONID", "true")).normalize();
            assertEquals(List.of("op"), tagsOf(withId));

            OpenAPI noId = apiWithOperation(new Operation());
            normalizer(noId, Map.of("SET_TAGS_TO_OPERATIONID", "true")).normalize();
            assertEquals(List.of("default"), tagsOf(noId));
        }

        @Test
        @DisplayName("CT-NO-25: fixture yaml - GET fica com [person], DELETE inalterado")
        void yamlFixture() {
            OpenAPI api = TestUtils.parseSpec(
                    "src/test/resources/3_0/enableKeepOnlyFirstTagInOperation_test.yaml");

            normalizer(api, Map.of("KEEP_ONLY_FIRST_TAG_IN_OPERATION", "true")).normalize();

            assertAll(
                    () -> assertEquals(List.of("person"),
                            api.getPaths().get("/person/display/{personId}").getGet().getTags()),
                    () -> assertEquals(1, api.getPaths().get("/person/display/{personId}")
                            .getDelete().getTags().size()));
        }
    }

    // ------------------------------------------------- R06: REMOVE_X_INTERNAL

    @Nested
    @DisplayName("R06 - REMOVE_X_INTERNAL")
    class RemoveXInternal {

        @Test
        @DisplayName("CT-NO-26: x-internal true e removido da operacao")
        void removedFromOperation() {
            Operation op = opWithTags("person");
            op.addExtension("x-internal", true);
            OpenAPI api = apiWithOperation(op);

            normalizer(api, Map.of("REMOVE_X_INTERNAL", "true")).normalize();

            assertNull(api.getPaths().get("/t").getGet().getExtensions().get("x-internal"));
        }

        @Test
        @DisplayName("CT-NO-27: operacao sem extensions nao quebra")
        void noExtensionsNoCrash() {
            OpenAPI api = apiWithOperation(opWithTags("person"));

            assertDoesNotThrow(() -> normalizer(api, Map.of("REMOVE_X_INTERNAL", "true")).normalize());
            assertNull(api.getPaths().get("/t").getGet().getExtensions());
        }

        @Test
        @DisplayName("CT-NO-28: regra desligada mantem x-internal")
        void disabledKeepsXInternal() {
            Operation op = opWithTags("person");
            op.addExtension("x-internal", true);
            OpenAPI api = apiWithOperation(op);

            normalizer(api, new HashMap<>()).normalize();

            assertEquals(true, api.getPaths().get("/t").getGet().getExtensions().get("x-internal"));
        }

        @Test
        @DisplayName("CT-NO-29: x-internal true e removido do schema em components")
        void removedFromSchema() {
            ObjectSchema dummy = new ObjectSchema();
            dummy.addExtension("x-internal", true);
            Map<String, Schema> schemas = new LinkedHashMap<>();
            schemas.put("Dummy", dummy);

            normalizer(apiWithSchemas(schemas), Map.of("REMOVE_X_INTERNAL", "true")).normalize();

            assertNull(schemas.get("Dummy").getExtensions().get("x-internal"));
        }

        @Test
        @DisplayName("CT-NO-30: fixture yaml - Dummy e DELETE perdem x-internal; GET sem extensions intacto")
        void yamlFixture() {
            OpenAPI api = TestUtils.parseSpec(
                    "src/test/resources/3_0/enableKeepOnlyFirstTagInOperation_test.yaml");

            normalizer(api, Map.of("REMOVE_X_INTERNAL", "true")).normalize();

            assertAll(
                    () -> assertNull(api.getComponents().getSchemas().get("Dummy")
                            .getExtensions().get("x-internal")),
                    () -> assertNull(api.getPaths().get("/person/display/{personId}")
                            .getDelete().getExtensions().get("x-internal")),
                    () -> assertNull(api.getPaths().get("/person/display/{personId}")
                            .getGet().getExtensions()));
        }
    }

    // ------------------------------------------------- R00 extra: normalize() base

    @Nested
    @DisplayName("R00 extra - comportamento base de normalize()")
    class NormalizeBase {

        @Test
        @DisplayName("CT-NO-34: normalize() preenche info ausente")
        void fillsMissingInfo() {
            OpenAPI api = emptyApi();

            normalizer(api, new HashMap<>()).normalize();

            assertAll(
                    () -> assertNotNull(api.getInfo()),
                    () -> assertEquals("OpenAPI", api.getInfo().getTitle()),
                    () -> assertEquals("0.0.1", api.getInfo().getVersion()));
        }

        @Test
        @DisplayName("CT-NO-35: normalize() sem paths nao quebra")
        void noPathsNoCrash() {
            assertDoesNotThrow(() -> normalizer(emptyApi(), new HashMap<>()).normalize());
        }

        @Test
        @DisplayName("CT-NO-45: normalize() cria components/schemas quando ausentes")
        void createsMissingComponents() {
            OpenAPI api = new OpenAPI();

            normalizer(api, new HashMap<>()).normalize();

            assertAll(
                    () -> assertNotNull(api.getComponents()),
                    () -> assertNotNull(api.getComponents().getSchemas()));
        }
    }

    // ------------------------------------------------- Rodada 2: ramos estruturais (R00-R06)

    @Nested
    @DisplayName("Rodada 2 - dispatch estrutural de normalizeSchema e interacoes")
    class StructuralDispatch {

        @Test
        @DisplayName("CT-NO-37: ArraySchema tem os items normalizados (boolean-enum some nos items)")
        void arrayItemsNormalized() {
            BooleanSchema items = new BooleanSchema();
            items.setEnum(new ArrayList<>(Arrays.asList(true, false)));
            ArraySchema property = new ArraySchema().items(items);

            Schema out = normalizer(emptyApi(), Map.of("SIMPLIFY_BOOLEAN_ENUM", "true"))
                    .normalizeSchema(property, new java.util.HashSet<>());

            assertAll(
                    () -> assertTrue(out instanceof ArraySchema),
                    () -> assertNull(((BooleanSchema) ((ArraySchema) out).getItems()).getEnum()));
        }

        @Test
        @DisplayName("CT-NO-38: MapSchema (additionalProperties) passa ileso sem NORMALIZE_31SPEC")
        void mapSchemaIntact() {
            MapSchema property = new MapSchema();
            property.setAdditionalProperties(new StringSchema());

            Schema out = normalizer(emptyApi(), new HashMap<>())
                    .normalizeSchema(property, new java.util.HashSet<>());

            assertAll(
                    () -> assertTrue(out instanceof MapSchema),
                    () -> assertEquals("string",
                            ((Schema) out.getAdditionalProperties()).getType()));
        }

        @Test
        @DisplayName("CT-NO-39: $ref puro sem siblings nao e normalizado (skip)")
        void plainRefSkipped() {
            Schema<?> ref = new Schema<>().$ref("#/components/schemas/Pet");

            Schema out = normalizer(emptyApi(), new HashMap<>())
                    .normalizeSchema(ref, new java.util.HashSet<>());

            assertEquals("#/components/schemas/Pet", out.get$ref());
        }

        @Test
        @DisplayName("CT-NO-40: schema nulo devolve nulo sem excecao")
        void nullSchemaNoCrash() {
            assertNull(normalizer(emptyApi(), new HashMap<>())
                    .normalizeSchema(null, new java.util.HashSet<>()));
        }

        @Test
        @DisplayName("CT-NO-41: oneOf com os 6 tipos vira any-type (sem tipo, sem oneOf)")
        void sixTypeOneOfBecomesAnyType() {
            ComposedSchema any = new ComposedSchema();
            any.addOneOfItem(new StringSchema());
            any.addOneOfItem(new IntegerSchema());
            any.addOneOfItem(new NumberSchema());
            any.addOneOfItem(new BooleanSchema());
            any.addOneOfItem(new ArraySchema().items(new StringSchema()));
            any.addOneOfItem(new ObjectSchema());

            Schema out = normalizer(emptyApi(), Map.of("SIMPLIFY_ONEOF_ANYOF", "true"))
                    .normalizeSchema(any, new java.util.HashSet<>());

            assertAll(
                    () -> assertNull(out.getOneOf()),
                    () -> assertNull(out.getType()));
        }

        @Test
        @DisplayName("CT-NO-42: x-internal em string ('true') tambem e removido da propriedade")
        void stringXInternalRemoved() {
            ObjectSchema holder = new ObjectSchema();
            StringSchema prop = new StringSchema();
            prop.addExtension("x-internal", "true");
            holder.addProperty("nick", prop);
            Map<String, Schema> schemas = new LinkedHashMap<>();
            schemas.put("Holder", holder);

            normalizer(apiWithSchemas(schemas), Map.of("REMOVE_X_INTERNAL", "true")).normalize();

            assertNull(((Schema) schemas.get("Holder").getProperties().get("nick"))
                    .getExtensions().get("x-internal"));
        }

        @Test
        @DisplayName("CT-NO-43: $ref com sibling (description) vira allOf e perde o $ref")
        void refWithSiblingBecomesAllOf() {
            Schema<?> ref = new Schema<>().$ref("#/components/schemas/Pet");
            ref.setDescription("um pet");

            Schema out = normalizer(emptyApi(), new HashMap<>())
                    .normalizeSchema(ref, new java.util.HashSet<>());

            assertAll(
                    () -> assertNull(out.get$ref()),
                    () -> assertNotNull(out.getAllOf()),
                    () -> assertEquals(1, out.getAllOf().size()));
        }

        @Test
        @DisplayName("CT-NO-44: getRule reflete regra nao-booleana informada (SET_TAGS_FOR_ALL_OPERATIONS)")
        void nonBooleanRuleFlag() {
            assertTrue(normalizer(emptyApi(), Map.of("SET_TAGS_FOR_ALL_OPERATIONS", "core"))
                    .getRule("SET_TAGS_FOR_ALL_OPERATIONS"));
        }

        @Test
        @DisplayName("CT-NO-46: KEEP_ONLY_FIRST_TAG + SET_TAGS_FOR_ALL_OPERATIONS -> vale o valor fixo")
        void setAllWinsOverKeepFirst() {
            OpenAPI api = apiWithOperation(opWithTags("person", "basic"));

            normalizer(api, Map.of("KEEP_ONLY_FIRST_TAG_IN_OPERATION", "true",
                    "SET_TAGS_FOR_ALL_OPERATIONS", "core")).normalize();

            assertEquals(List.of("core"), tagsOf(api));
        }
    }

    // =====================================================================
    // Rodada 3 (Entrega 2): casos derivados das classes de equivalencia,
    // valores-limite e dos desvios nao cobertos do JaCoCo (CT-NO-47 em diante).
    // Os metodos protected sao chamados direto (mesmo pacote) quando isso
    // isola melhor a regra sob teste.
    // =====================================================================

    private static Schema ref(String name) {
        return new Schema<>().$ref("#/components/schemas/" + name);
    }

    private static JsonSchema json31(String... types) {
        JsonSchema s = new JsonSchema();
        s.setTypes(new LinkedHashSet<>(Arrays.asList(types)));
        return s;
    }

    private static BooleanSchema boolEnum() {
        BooleanSchema b = new BooleanSchema();
        b.setEnum(new ArrayList<>(Arrays.asList(true, false)));
        return b;
    }

    private static SecurityRequirement req(String... names) {
        SecurityRequirement r = new SecurityRequirement();
        for (String n : names) {
            r.addList(n);
        }
        return r;
    }

    private static Set<Schema> visited() {
        return new HashSet<>();
    }

    /** Normalizador customizado usado nos testes de NORMALIZER_CLASS. */
    public static class CustomNormalizer extends OpenAPINormalizer {
        public CustomNormalizer(OpenAPI openAPI, Map<String, String> inputRules) {
            super(openAPI, inputRules);
        }
    }

    // ------------------------------------------- R00 rodada 3: configuracao

    @Nested
    @DisplayName("R00 rodada 3 - configuracao das regras e fabrica")
    @SuppressWarnings({"rawtypes", "unchecked"})
    class ConfiguracaoRodada3 {

        @ParameterizedTest(name = "CT-NO-47: SET_CONTAINER_TO_NULLABLE={0} -> array={1}, set={2}, map={3}")
        @CsvSource({
                "array, true, false, false",
                "set, false, true, false",
                "map, false, false, true",
                "array|set|map, true, true, true",
                "foo, false, false, false"
        })
        void containerRuleParsing(String value, boolean array, boolean set, boolean map) {
            OpenAPINormalizer n = normalizer(emptyApi(), Map.of("SET_CONTAINER_TO_NULLABLE", value));

            assertAll(
                    () -> assertTrue(n.getRule("SET_CONTAINER_TO_NULLABLE")),
                    () -> assertEquals(array, n.updateArrayToNullable),
                    () -> assertEquals(set, n.updateSetToNullable),
                    () -> assertEquals(map, n.updateMapToNullable));
        }

        @ParameterizedTest(name = "CT-NO-48: SET_PRIMITIVE_TYPES_TO_NULLABLE={0} -> string={1}, integer={2}, number={3}, boolean={4}")
        @CsvSource({
                "string, true, false, false, false",
                "integer, false, true, false, false",
                "number, false, false, true, false",
                "boolean, false, false, false, true",
                "string|integer|number|boolean, true, true, true, true",
                "foo, false, false, false, false"
        })
        void primitiveRuleParsing(String value, boolean s, boolean i, boolean num, boolean b) {
            OpenAPINormalizer n = normalizer(emptyApi(), Map.of("SET_PRIMITIVE_TYPES_TO_NULLABLE", value));

            assertAll(
                    () -> assertTrue(n.getRule("SET_PRIMITIVE_TYPES_TO_NULLABLE")),
                    () -> assertEquals(s, n.updateStringToNullable),
                    () -> assertEquals(i, n.updateIntegerToNullable),
                    () -> assertEquals(num, n.updateNumberToNullable),
                    () -> assertEquals(b, n.updateBooleanToNullable));
        }

        @ParameterizedTest(name = "CT-NO-49: regra com valor {0} fica ligada")
        @CsvSource({
                "SET_BEARER_AUTH_FOR_NAME, api_key",
                "FILTER, operationId:getA",
                "SECURITY_SCHEMES_FILTER, type:oauth2",
                "SET_TAGS_TO_VENDOR_EXTENSION, x-tags"
        })
        void valuedRulesAreEnabled(String rule, String value) {
            assertTrue(normalizer(emptyApi(), Map.of(rule, value)).getRule(rule));
        }

        @Test
        @DisplayName("CT-NO-50: LOOSE_NULL_DEFINITIONS=true liga ModelUtils.looseNullDefinitions")
        void looseNullDefinitions() {
            try {
                ModelUtils.looseNullDefinitions = false;
                normalizer(emptyApi(), Map.of("LOOSE_NULL_DEFINITIONS", "true"));
                assertTrue(ModelUtils.looseNullDefinitions);
            } finally {
                ModelUtils.looseNullDefinitions = false;
            }
        }

        @Test
        @DisplayName("CT-NO-51: com enableAll ligado, processRules liga regra valida mesmo com valor false")
        void enableAllFlagForcesTrue() {
            OpenAPINormalizer n = normalizer(emptyApi(), new HashMap<>());
            n.enableAll = true;

            n.processRules(Map.of("KEEP_ONLY_FIRST_TAG_IN_OPERATION", "false"));

            assertTrue(n.getRule("KEEP_ONLY_FIRST_TAG_IN_OPERATION"));
        }

        @Test
        @Tag("bug-conhecido")
        @DisplayName("CT-NO-52 (bug conhecido): ENABLE_ALL=true deveria ligar todas as regras")
        void enableAllRuleIsIgnored() {
            // Oraculo: comentario do campo ENABLE_ALL ("when set to true, all rules (true or false) are enabled").
            // O nome ENABLE_ALL nao esta em ruleNames e processRules procura a chave "enableAll",
            // entao a regra nunca tem efeito.
            OpenAPINormalizer n = normalizer(emptyApi(), Map.of("ENABLE_ALL", "true"));

            assertTrue(n.getRule("KEEP_ONLY_FIRST_TAG_IN_OPERATION"));
        }

        @Test
        @DisplayName("CT-NO-53: NORMALIZER_CLASS instancia a subclasse informada")
        void customNormalizerClass() {
            OpenAPINormalizer n = OpenAPINormalizer.createNormalizer(emptyApi(),
                    Map.of("NORMALIZER_CLASS", CustomNormalizer.class.getName()));

            assertTrue(n instanceof CustomNormalizer);
        }

        @Test
        @DisplayName("CT-NO-54: NORMALIZER_CLASS inexistente lanca excecao com mensagem clara")
        void customNormalizerClassNotFound() {
            RuntimeException e = assertThrows(RuntimeException.class, () -> OpenAPINormalizer.createNormalizer(
                    emptyApi(), Map.of("NORMALIZER_CLASS", "br.ufrj.NaoExiste")));

            assertTrue(e.getMessage().startsWith("Failed to load custom NORMALIZER_CLASS 'br.ufrj.NaoExiste'"));
        }

        @Test
        @DisplayName("CT-NO-55: NORMALIZER_CLASS sem construtor (OpenAPI, Map) lanca excecao")
        void customNormalizerClassWithoutConstructor() {
            RuntimeException e = assertThrows(RuntimeException.class, () -> OpenAPINormalizer.createNormalizer(
                    emptyApi(), Map.of("NORMALIZER_CLASS", "java.lang.String")));

            assertTrue(e.getMessage().startsWith("Failed to instantiate custom NORMALIZER_CLASS 'java.lang.String'"));
        }

        @Test
        @DisplayName("CT-NO-56: sem context classloader a classe e carregada pelo classloader do normalizador")
        void customNormalizerWithoutContextClassLoader() {
            Thread t = Thread.currentThread();
            ClassLoader original = t.getContextClassLoader();
            try {
                t.setContextClassLoader(null);
                OpenAPINormalizer n = OpenAPINormalizer.createNormalizer(emptyApi(),
                        Map.of("NORMALIZER_CLASS", CustomNormalizer.class.getName()));
                assertTrue(n instanceof CustomNormalizer);
            } finally {
                t.setContextClassLoader(original);
            }
        }

        @Test
        @DisplayName("CT-NO-57: disableAll ligado depois da construcao tambem pula normalize()")
        void disableAllFlagSkipsNormalize() {
            OpenAPI api = new OpenAPI();
            OpenAPINormalizer n = normalizer(api, new HashMap<>());
            n.disableAll = true;

            n.normalize();

            assertAll(
                    () -> assertNull(api.getInfo()),
                    () -> assertNull(api.getComponents()));
        }

        @Test
        @DisplayName("CT-NO-58: normalize() mantem info existente e ignora schema nulo em components")
        void keepsInfoAndSkipsNullSchema() {
            Map<String, Schema> schemas = new LinkedHashMap<>();
            schemas.put("Nulo", null);
            OpenAPI api = apiWithSchemas(schemas);
            api.setInfo(new io.swagger.v3.oas.models.info.Info().title("Minha API").version("1"));

            assertDoesNotThrow(() -> normalizer(api, new HashMap<>()).normalize());

            assertAll(
                    () -> assertEquals("Minha API", api.getInfo().getTitle()),
                    () -> assertNull(schemas.get("Nulo")));
        }
    }

    // ------------------------------------------- $ref com irmaos (siblings)

    static Stream<Arguments> refSiblings() {
        return Stream.of(
                Arguments.of("title", (Consumer<Schema>) s -> s.setTitle("t")),
                Arguments.of("description", (Consumer<Schema>) s -> s.setDescription("d")),
                Arguments.of("nullable", (Consumer<Schema>) s -> s.setNullable(true)),
                Arguments.of("default", (Consumer<Schema>) s -> s.setDefault("x")),
                Arguments.of("deprecated", (Consumer<Schema>) s -> s.setDeprecated(true)),
                Arguments.of("maximum", (Consumer<Schema>) s -> s.setMaximum(BigDecimal.TEN)),
                Arguments.of("minimum", (Consumer<Schema>) s -> s.setMinimum(BigDecimal.ONE)),
                Arguments.of("exclusiveMaximum", (Consumer<Schema>) s -> s.setExclusiveMaximum(true)),
                Arguments.of("exclusiveMinimum", (Consumer<Schema>) s -> s.setExclusiveMinimum(true)),
                Arguments.of("maxItems", (Consumer<Schema>) s -> s.setMaxItems(3)),
                Arguments.of("minItems", (Consumer<Schema>) s -> s.setMinItems(1)),
                Arguments.of("maxProperties", (Consumer<Schema>) s -> s.setMaxProperties(3)),
                Arguments.of("minProperties", (Consumer<Schema>) s -> s.setMinProperties(1)),
                Arguments.of("maxLength", (Consumer<Schema>) s -> s.setMaxLength(5)),
                Arguments.of("minLength", (Consumer<Schema>) s -> s.setMinLength(1)),
                Arguments.of("writeOnly", (Consumer<Schema>) s -> s.setWriteOnly(true)),
                Arguments.of("readOnly", (Consumer<Schema>) s -> s.setReadOnly(true)),
                Arguments.of("example", (Consumer<Schema>) s -> s.setExample("e")),
                Arguments.of("examples", (Consumer<Schema>) s -> s.setExamples(new ArrayList<>(List.of("e")))),
                Arguments.of("multipleOf", (Consumer<Schema>) s -> s.setMultipleOf(BigDecimal.ONE)),
                Arguments.of("pattern", (Consumer<Schema>) s -> s.setPattern("^a$")),
                Arguments.of("extensions", (Consumer<Schema>) s -> s.addExtension("x-a", 1)));
    }

    @Nested
    @DisplayName("Rodada 3 - $ref com atributos irmaos (normalizeReferenceSchema)")
    @SuppressWarnings({"rawtypes", "unchecked"})
    class ReferenciaComIrmaos {

        @ParameterizedTest(name = "CT-NO-59: $ref com {0} vira allOf [$ref] e perde o $ref")
        @MethodSource("org.openapitools.codegen.OpenAPINormalizerJUnitTest#refSiblings")
        void siblingBecomesAllOf(String attribute, Consumer<Schema> setter) {
            Schema s = ref("Pet");
            setter.accept(s);

            normalizer(emptyApi(), new HashMap<>()).normalizeReferenceSchema(s);

            assertAll(
                    () -> assertNull(s.get$ref()),
                    () -> assertEquals(1, s.getAllOf().size()),
                    () -> assertEquals("#/components/schemas/Pet", ((Schema) s.getAllOf().get(0)).get$ref()));
        }

        @Test
        @DisplayName("CT-NO-60: $ref com type ou types tem o tipo apagado e continua $ref puro")
        void typeIsCleared() {
            Schema withType = ref("Pet").type("object");
            Schema withTypes = ref("Pet");
            withTypes.setTypes(new LinkedHashSet<>(List.of("object")));
            OpenAPINormalizer n = normalizer(emptyApi(), new HashMap<>());

            n.normalizeReferenceSchema(withType);
            n.normalizeReferenceSchema(withTypes);

            assertAll(
                    () -> assertNull(withType.getType()),
                    () -> assertNull(withTypes.getTypes()),
                    () -> assertNotNull(withType.get$ref()),
                    () -> assertNull(withType.getAllOf()));
        }

        @Test
        @DisplayName("CT-NO-61: types vazio, examples vazio e extensions vazio nao contam como irmaos")
        void emptyCollectionsAreNotSiblings() {
            Schema s = ref("Pet");
            s.setTypes(new LinkedHashSet<>());
            s.setExamples(new ArrayList<>());
            s.setExtensions(new HashMap<>());

            normalizer(emptyApi(), new HashMap<>()).normalizeReferenceSchema(s);

            assertAll(
                    () -> assertEquals("#/components/schemas/Pet", s.get$ref()),
                    () -> assertNotNull(s.getTypes()),
                    () -> assertNull(s.getAllOf()));
        }
    }

    // ------------------------------------------------------- nulabilidade

    @Nested
    @DisplayName("Rodada 3 - SET_PRIMITIVE_TYPES_TO_NULLABLE e SET_CONTAINER_TO_NULLABLE")
    @SuppressWarnings({"rawtypes", "unchecked"})
    class Nulabilidade {

        @ParameterizedTest(name = "CT-NO-62: regra={0}, tipo={1} -> nullable={2}")
        @CsvSource({
                "string, string, true",
                "string, integer, ",
                "integer, integer, true",
                "number, number, true",
                "boolean, boolean, true",
                "integer, boolean, ",
                "string|integer|number|boolean, object, "
        })
        void primitiveTypes(String rule, String type, Boolean expected) {
            OpenAPINormalizer n = normalizer(emptyApi(), Map.of("SET_PRIMITIVE_TYPES_TO_NULLABLE", rule));

            Schema out = n.processSetPrimitiveTypesToNullable(new Schema<>().type(type));

            assertEquals(expected, out.getNullable());
        }

        @Test
        @DisplayName("CT-NO-63: regra desligada nao altera o nullable de tipos primitivos")
        void primitiveRuleOff() {
            Schema out = normalizer(emptyApi(), new HashMap<>())
                    .processSetPrimitiveTypesToNullable(new StringSchema());

            assertNull(out.getNullable());
        }

        @Test
        @DisplayName("CT-NO-64: setNullable nao sobrescreve nullable=false nem schema com x-nullable")
        void setNullableDoesNotOverwrite() {
            OpenAPINormalizer n = normalizer(emptyApi(), new HashMap<>());
            Schema explicitFalse = new StringSchema().nullable(false);
            Schema xNullable = new StringSchema();
            xNullable.addExtension("x-nullable", false);

            n.setNullable(explicitFalse);
            n.setNullable(xNullable);

            assertAll(
                    () -> assertFalse(explicitFalse.getNullable()),
                    () -> assertNull(xNullable.getNullable()));
        }

        @ParameterizedTest(name = "CT-NO-65: SET_CONTAINER_TO_NULLABLE={0}: array={1}, set={2}, map={3}")
        @CsvSource({
                "array, true, , ",
                "set, , true, ",
                "map, , , true",
                "array|set|map, true, true, true"
        })
        void containers(String rule, Boolean array, Boolean set, Boolean map) {
            OpenAPINormalizer n = normalizer(emptyApi(), Map.of("SET_CONTAINER_TO_NULLABLE", rule));
            Schema arr = new ArraySchema().items(new StringSchema());
            Schema uniq = new ArraySchema().items(new StringSchema()).uniqueItems(true);
            Schema mp = new MapSchema().additionalProperties(new StringSchema());

            Schema a = n.normalizeSchema(arr, visited());
            Schema s = n.normalizeSchema(uniq, visited());
            Schema m = n.normalizeSchema(mp, visited());

            assertAll(
                    () -> assertEquals(array, a.getNullable()),
                    () -> assertEquals(set, s.getNullable()),
                    () -> assertEquals(map, m.getNullable()));
        }

        @Test
        @DisplayName("CT-NO-66: regra de container desligada nao altera array, set nem map")
        void containersRuleOff() {
            OpenAPINormalizer n = normalizer(emptyApi(), new HashMap<>());

            assertAll(
                    () -> assertNull(n.processSetArraytoNullable(new ArraySchema()).getNullable()),
                    () -> assertNull(n.processSetMapToNullable(new MapSchema()).getNullable()));
        }
    }

    // ------------------------------------------------- NORMALIZE_31SPEC

    @Nested
    @DisplayName("Rodada 3 - NORMALIZE_31SPEC")
    @SuppressWarnings({"rawtypes", "unchecked"})
    class Normalize31 {

        private OpenAPINormalizer on() {
            return normalizer(emptyApi(), Map.of("NORMALIZE_31SPEC", "true"));
        }

        @Test
        @DisplayName("CT-NO-67: types [string, null] vira type string com nullable=true")
        void nullTypeBecomesNullable() {
            Schema out = on().processNormalize31Spec(json31("string", "null"), visited());

            assertAll(
                    () -> assertEquals("string", out.getType()),
                    () -> assertTrue(out.getNullable()),
                    () -> assertFalse(out.getTypes().contains("null")));
        }

        @Test
        @DisplayName("CT-NO-68: const vira enum de um valor")
        void constBecomesEnum() {
            JsonSchema s = json31("string");
            s.setConst("fixo");

            Schema out = on().processNormalize31Spec(s, visited());

            assertAll(
                    () -> assertEquals(List.of("fixo"), out.getEnum()),
                    () -> assertNull(out.getConst()));
        }

        @Test
        @DisplayName("CT-NO-69: types com 4 tipos primitivos vira anyOf com 4 sub-schemas")
        void multipleTypesBecomeAnyOf() {
            Schema out = on().processNormalize31Spec(json31("string", "integer", "number", "boolean"), visited());

            List<Schema> anyOf = out.getAnyOf();
            assertAll(
                    () -> assertEquals(4, anyOf.size()),
                    () -> assertTrue(anyOf.get(0) instanceof StringSchema),
                    () -> assertTrue(anyOf.get(1) instanceof IntegerSchema),
                    () -> assertTrue(anyOf.get(2) instanceof NumberSchema),
                    () -> assertTrue(anyOf.get(3) instanceof BooleanSchema));
        }

        @Test
        @DisplayName("CT-NO-70: tipo sem suporte em types multiplos (object) e ignorado no anyOf")
        void unsupportedTypeInMultipleTypes() {
            Schema out = on().processNormalize31Spec(json31("string", "object"), visited());

            assertAll(
                    () -> assertEquals(1, out.getAnyOf().size()),
                    () -> assertTrue(out.getAnyOf().get(0) instanceof StringSchema));
        }

        @Test
        @DisplayName("CT-NO-71: types [array] com items $ref vira ArraySchema e copia os metadados")
        void arrayWithRefItems() {
            JsonSchema s = json31("array", "null");
            s.setItems(ref("Pet"));
            s.setDescription("lista");
            s.setExample(List.of());
            s.setExamples(new ArrayList<>(List.of(List.of())));
            s.setMinItems(1);
            s.setMaxItems(9);
            s.setUniqueItems(true);

            Schema out = on().processNormalize31Spec(s, visited());

            assertAll(
                    () -> assertTrue(out instanceof ArraySchema),
                    () -> assertEquals("#/components/schemas/Pet", out.getItems().get$ref()),
                    () -> assertEquals("lista", out.getDescription()),
                    () -> assertNotNull(out.getExample()),
                    () -> assertEquals(1, out.getExamples().size()),
                    () -> assertEquals(1, out.getMinItems()),
                    () -> assertEquals(9, out.getMaxItems()),
                    () -> assertTrue(out.getNullable()),
                    () -> assertTrue(out.getUniqueItems()));
        }

        @Test
        @DisplayName("CT-NO-72: types [array] com items inline tem os items normalizados")
        void arrayWithInlineItems() {
            JsonSchema s = json31("array");
            s.setItems(json31("integer", "null"));

            Schema out = on().processNormalize31Spec(s, visited());

            assertAll(
                    () -> assertEquals("integer", out.getItems().getType()),
                    () -> assertTrue(out.getItems().getNullable()),
                    () -> assertNull(out.getExample()));
        }

        @Test
        @DisplayName("CT-NO-73: types [array] sem items recebe items any type")
        void arrayWithoutItems() {
            Schema out = on().processNormalize31Spec(json31("array"), visited());

            assertAll(
                    () -> assertNotNull(out.getItems()),
                    () -> assertNull(out.getItems().getType()));
        }

        @Test
        @DisplayName("CT-NO-74: JsonSchema sem tipo vira schema any type (3.0) com metadados e additionalProperties")
        void anyTypeJsonSchema() {
            JsonSchema withMap = new JsonSchema();
            withMap.setDescription("qualquer");
            withMap.setAdditionalProperties(new StringSchema());
            JsonSchema plain = new JsonSchema();

            Schema out = on().processNormalize31Spec(withMap, visited());
            Schema out2 = on().processNormalize31Spec(plain, visited());

            assertAll(
                    () -> assertFalse(out instanceof JsonSchema),
                    () -> assertEquals("qualquer", out.getDescription()),
                    () -> assertTrue(out.getAdditionalProperties() instanceof StringSchema),
                    () -> assertNull(out2.getAdditionalProperties()));
        }

        @Test
        @DisplayName("CT-NO-75: JsonSchema com $schema e sem tipo, schema 3.0 sem types, nulo e regra desligada passam intactos")
        void untouchedSchemas() {
            JsonSchema dollarSchema = new JsonSchema();
            dollarSchema.set$schema("https://json-schema.org/draft/2020-12/schema");
            StringSchema oas30 = new StringSchema();
            JsonSchema off = json31("string", "null");

            assertAll(
                    () -> assertSame(dollarSchema, on().processNormalize31Spec(dollarSchema, visited())),
                    () -> assertSame(oas30, on().processNormalize31Spec(oas30, visited())),
                    () -> assertNull(on().processNormalize31Spec(null, visited())),
                    () -> assertSame(off, normalizer(emptyApi(), new HashMap<>()).processNormalize31Spec(off, visited())),
                    () -> assertTrue(off.getTypes().contains("null")));
        }

        @ParameterizedTest(name = "CT-NO-76: exclusiveMinimum={0}, minimum={1} -> minimum={2}, exclusive={3}")
        @CsvSource({
                "5, , 5, true",
                "5, 3, 5, true",
                "5, 5, 5, true",
                "5, 7, 7, "
        })
        void exclusiveMinimum(BigDecimal excl, BigDecimal min, BigDecimal expectedMin, Boolean expectedExcl) {
            JsonSchema s = json31("number");
            s.setExclusiveMinimumValue(excl);
            s.setMinimum(min);

            on().processNormalize31Spec(s, visited());

            assertAll(
                    () -> assertEquals(expectedMin, s.getMinimum()),
                    () -> assertEquals(expectedExcl, s.getExclusiveMinimum()));
        }

        @ParameterizedTest(name = "CT-NO-77: exclusiveMaximum={0}, maximum={1} -> maximum={2}, exclusive={3}")
        @CsvSource({
                "10, , 10, true",
                "10, 12, 10, true",
                "10, 10, 10, true",
                "10, 8, 8, "
        })
        void exclusiveMaximum(BigDecimal excl, BigDecimal max, BigDecimal expectedMax, Boolean expectedExcl) {
            JsonSchema s = json31("number");
            s.setExclusiveMaximumValue(excl);
            s.setMaximum(max);

            on().processNormalize31Spec(s, visited());

            assertAll(
                    () -> assertEquals(expectedMax, s.getMaximum()),
                    () -> assertEquals(expectedExcl, s.getExclusiveMaximum()));
        }

        @ParameterizedTest(name = "CT-NO-78: contentMediaType={0}, tipos={1}, format={2}, encoding={3} -> binario={4}")
        @CsvSource({
                "application/octet-stream, , , , true",
                "Application/Octet-Stream; charset=x, , , , true",
                "application/octet-stream, string|null, , , true",
                "application/octet-stream, , byte, , false",
                "application/octet-stream, , , base64, false",
                "image/png, , , , false",
                "application/octet-stream, integer, , , false",
                ", , , , false"
        })
        void binaryContent(String mediaType, String types, String format, String encoding, boolean binary) {
            JsonSchema s = new JsonSchema();
            s.setContentMediaType(mediaType);
            if (types != null) {
                s.setTypes(new LinkedHashSet<>(Arrays.asList(types.split("[|]"))));
            }
            s.setFormat(format);
            s.setContentEncoding(encoding);

            on().normalizeBinaryContentSchema31(s);

            assertEquals(binary, "binary".equals(s.getFormat()));
            if (binary) {
                assertEquals("string", ModelUtils.getType(s));
            }
        }

        @Test
        @DisplayName("CT-NO-79: binario 3.1 vale para type string (3.0) e nao vale para integer, $ref, schema nulo ou regra desligada")
        void binaryContentOtherCases() {
            Schema typed = new Schema<>().type("string");
            typed.setContentMediaType("application/octet-stream");
            Schema typedInt = new Schema<>().type("integer");
            typedInt.setContentMediaType("application/octet-stream");
            Schema withRef = ref("Bin");
            withRef.setContentMediaType("application/octet-stream");
            JsonSchema off = new JsonSchema();
            off.setContentMediaType("application/octet-stream");

            on().normalizeBinaryContentSchema31(typed);
            on().normalizeBinaryContentSchema31(typedInt);
            on().normalizeBinaryContentSchema31(withRef);
            assertDoesNotThrow(() -> on().normalizeBinaryContentSchema31(null));
            normalizer(emptyApi(), new HashMap<>()).normalizeBinaryContentSchema31(off);

            assertAll(
                    () -> assertEquals("binary", typed.getFormat()),
                    () -> assertNull(typedInt.getFormat()),
                    () -> assertNull(withRef.getFormat()),
                    () -> assertNull(off.getFormat()));
        }

        @Test
        @DisplayName("CT-NO-80: schema com propriedades e types [object, null] ganha nullable e type object")
        void objectWithNullType() {
            JsonSchema s = json31("object", "null");
            s.addProperty("id", new StringSchema());
            JsonSchema two = json31("object", "string", "null");
            two.addProperty("id", new StringSchema());

            on().normalizeSchema(s, visited());
            on().normalizeSchema(two, visited());

            assertAll(
                    () -> assertTrue(s.getNullable()),
                    () -> assertEquals("object", s.getType()),
                    () -> assertTrue(two.getNullable()),
                    () -> assertNull(two.getType()));
        }

        @Test
        @DisplayName("CT-NO-81: map com valor type null vira map de any type nullable; outro valor e normalizado")
        void mapValues() {
            JsonSchema nullValue = json31("object");
            nullValue.setAdditionalProperties(json31("null"));
            JsonSchema arrayValue = json31("object");
            arrayValue.setAdditionalProperties(json31("array", "null"));

            Schema out = on().normalizeSchema(nullValue, visited());
            Schema out2 = on().normalizeSchema(arrayValue, visited());

            Schema v = (Schema) out.getAdditionalProperties();
            Schema v2 = (Schema) out2.getAdditionalProperties();
            assertAll(
                    () -> assertTrue(v.getNullable()),
                    () -> assertNull(v.getTypes()),
                    () -> assertTrue(v2 instanceof ArraySchema),
                    () -> assertTrue(v2.getNullable()));
        }
    }

    // --------------------------------------- SIMPLIFY_ANYOF_STRING_AND_ENUM_STRING

    @Nested
    @DisplayName("Rodada 3 - SIMPLIFY_ANYOF_STRING_AND_ENUM_STRING")
    @SuppressWarnings({"rawtypes", "unchecked"})
    class AnyOfStringEnum {

        private OpenAPINormalizer on() {
            return normalizer(emptyApi(), Map.of("SIMPLIFY_ANYOF_STRING_AND_ENUM_STRING", "true"));
        }

        private Schema anyOf(Schema... subs) {
            ComposedSchema c = new ComposedSchema();
            for (Schema s : subs) {
                c.addAnyOfItem(s);
            }
            return c;
        }

        @Test
        @DisplayName("CT-NO-82: anyOf [enum string, string] vira o enum, com nullable e default copiados")
        void enumFirst() {
            StringSchema e = new StringSchema();
            e.setEnum(new ArrayList<>(List.of("A", "B")));
            Schema c = anyOf(e, new StringSchema());
            c.setNullable(true);
            c.setDefault("A");

            Schema out = on().processSimplifyAnyOfStringAndEnumString(c);

            assertAll(
                    () -> assertSame(e, out),
                    () -> assertTrue(out.getNullable()),
                    () -> assertEquals("A", out.getDefault()));
        }

        @Test
        @DisplayName("CT-NO-83: anyOf [string, enum string] vira o enum (segunda posicao)")
        void enumSecond() {
            StringSchema e = new StringSchema();
            e.setEnum(new ArrayList<>(List.of("A")));

            Schema out = on().processSimplifyAnyOfStringAndEnumString(anyOf(new StringSchema(), e));

            assertAll(
                    () -> assertSame(e, out),
                    () -> assertNull(out.getNullable()));
        }

        @Test
        @DisplayName("CT-NO-84: anyOf sem enum, com nao-string, com 1 ou 3 itens, sem anyOf ou regra desligada fica igual")
        void untouched() {
            Schema twoStrings = anyOf(new StringSchema(), new StringSchema());
            Schema mixed = anyOf(new StringSchema(), new IntegerSchema());
            Schema one = anyOf(new StringSchema());
            Schema three = anyOf(new StringSchema(), new StringSchema(), new StringSchema());
            Schema plain = new StringSchema();
            Schema off = anyOf(new StringSchema(), new StringSchema());

            assertAll(
                    () -> assertSame(twoStrings, on().processSimplifyAnyOfStringAndEnumString(twoStrings)),
                    () -> assertSame(mixed, on().processSimplifyAnyOfStringAndEnumString(mixed)),
                    () -> assertSame(one, on().processSimplifyAnyOfStringAndEnumString(one)),
                    () -> assertSame(three, on().processSimplifyAnyOfStringAndEnumString(three)),
                    () -> assertSame(plain, on().processSimplifyAnyOfStringAndEnumString(plain)),
                    () -> assertSame(off, normalizer(emptyApi(), new HashMap<>()).processSimplifyAnyOfStringAndEnumString(off)));
        }
    }

    // ------------------------------------------------------------ composicoes

    @Nested
    @DisplayName("Rodada 3 - composicoes allOf/oneOf/anyOf")
    @SuppressWarnings({"rawtypes", "unchecked"})
    class Composicoes {

        @ParameterizedTest(name = "CT-NO-85: REMOVE_ANYOF_ONEOF_AND_KEEP_PROPERTIES_ONLY caso {0} -> limpa={1}")
        @CsvSource({
                "oneOf+properties, true",
                "anyOf+properties, true",
                "oneOf+properties+allOf, false",
                "oneOf sem properties, false",
                "so properties, false"
        })
        void removeAnyOfOneOf(String kase, boolean cleared) {
            Schema s = new ObjectSchema();
            if (!kase.equals("oneOf sem properties")) {
                s.addProperty("id", new StringSchema());
            }
            if (kase.startsWith("oneOf")) {
                s.addOneOfItem(new Schema<>().required(List.of("id")));
            }
            if (kase.startsWith("anyOf")) {
                s.addAnyOfItem(new Schema<>().required(List.of("id")));
            }
            if (kase.endsWith("allOf")) {
                s.addAllOfItem(ref("Base"));
            }
            boolean hadComposition = s.getOneOf() != null || s.getAnyOf() != null;

            normalizer(emptyApi(), Map.of("REMOVE_ANYOF_ONEOF_AND_KEEP_PROPERTIES_ONLY", "true"))
                    .processRemoveAnyOfOneOfAndKeepPropertiesOnly(s);

            boolean hasComposition = s.getOneOf() != null || s.getAnyOf() != null;
            assertEquals(cleared, hadComposition && !hasComposition);
        }

        @Test
        @DisplayName("CT-NO-86: REMOVE_ANYOF_ONEOF desligada mantem o oneOf")
        void removeAnyOfOneOfOff() {
            Schema s = new ObjectSchema();
            s.addProperty("id", new StringSchema());
            s.addOneOfItem(new Schema<>().required(List.of("id")));

            normalizer(emptyApi(), new HashMap<>()).processRemoveAnyOfOneOfAndKeepPropertiesOnly(s);

            assertNotNull(s.getOneOf());
        }

        @Test
        @DisplayName("CT-NO-87: schema complexo (oneOf + properties) com a regra perde o oneOf e normaliza as propriedades")
        void complexComposedThroughNormalize() {
            Schema s = new ObjectSchema();
            s.addProperty("flag", boolEnum());
            s.addOneOfItem(new Schema<>().required(List.of("flag")));

            Schema out = normalizer(emptyApi(), Map.of("REMOVE_ANYOF_ONEOF_AND_KEEP_PROPERTIES_ONLY", "true"))
                    .normalizeSchema(s, visited());

            assertAll(
                    () -> assertNull(out.getOneOf()),
                    () -> assertNull(((Schema) out.getProperties().get("flag")).getEnum()));
        }

        @Test
        @DisplayName("CT-NO-88: composto com anyOf + properties (sem a regra) normaliza propriedades e o anyOf")
        void composedWithAnyOfAndProperties() {
            Schema s = new ObjectSchema();
            s.addProperty("flag", boolEnum());
            s.addAnyOfItem(new StringSchema());
            s.addAnyOfItem(new IntegerSchema());

            Schema out = normalizer(emptyApi(), new HashMap<>()).normalizeSchema(s, visited());

            assertAll(
                    () -> assertNotNull(out.getAnyOf()),
                    () -> assertNull(((Schema) out.getProperties().get("flag")).getEnum()));
        }

        @Test
        @DisplayName("CT-NO-89: allOf + properties (REFACTOR_ALLOF_WITH_PROPERTIES_ONLY padrao) move as propriedades para o allOf")
        void refactorAllOfWithProperties() {
            Schema s = new ObjectSchema();
            s.addAllOfItem(ref("Base"));
            s.addProperty("id", new StringSchema());
            s.setDescription("filho");

            Schema out = normalizer(emptyApi(), new HashMap<>()).normalizeSchema(s, visited());

            assertAll(
                    () -> assertNull(out.getProperties()),
                    () -> assertNull(out.getDescription()),
                    () -> assertEquals(2, out.getAllOf().size()),
                    () -> assertEquals("filho", ((Schema) out.getAllOf().get(1)).getDescription()),
                    () -> assertNotNull(((Schema) out.getAllOf().get(1)).getProperties().get("id")));
        }

        @Test
        @DisplayName("CT-NO-90: REFACTOR_ALLOF_WITH_PROPERTIES_ONLY=false mantem as propriedades no topo")
        void refactorAllOfWithPropertiesOff() {
            Schema s = new ObjectSchema();
            s.addAllOfItem(ref("Base"));
            s.addProperty("id", new StringSchema());

            Schema out = normalizer(emptyApi(), Map.of("REFACTOR_ALLOF_WITH_PROPERTIES_ONLY", "false"))
                    .normalizeSchema(s, visited());

            assertAll(
                    () -> assertNotNull(out.getProperties()),
                    () -> assertEquals(1, out.getAllOf().size()));
        }

        @Test
        @DisplayName("CT-NO-91: allOf com item so de metadados vira allOf [$ref] e copia a descricao")
        void metadataOnlyAllOf() {
            Schema s = new Schema<>();
            s.addAllOfItem(ref("Base"));
            s.addAllOfItem(new Schema<>().description("sobrescrita"));
            Schema onlyMeta = new Schema<>();
            onlyMeta.addAllOfItem(new Schema<>().description("so metadado"));

            Schema out = normalizer(emptyApi(), new HashMap<>()).normalizeSchema(s, visited());
            normalizer(emptyApi(), new HashMap<>()).refactorAllOfWithMetadataOnlySchemas(onlyMeta);

            assertAll(
                    () -> assertEquals(1, out.getAllOf().size()),
                    () -> assertEquals("sobrescrita", out.getDescription()),
                    () -> assertEquals(1, onlyMeta.getAllOf().size()),
                    () -> assertNull(onlyMeta.getDescription()));
        }

        @Test
        @DisplayName("CT-NO-92: allOf so com sub-schemas sem suporte (if/then, validacao sem tipo) vira allOf nulo")
        void unsupportedAllOfRemoved() {
            Schema ifThen = new Schema<>();
            ifThen.setIf(new Schema<>());
            ifThen.setThen(new Schema<>());
            Schema s = new Schema<>();
            s.addAllOfItem(ifThen);
            s.addAllOfItem(new Schema<>().minLength(2));
            Schema withProps = new ObjectSchema();
            withProps.addAllOfItem(new Schema<>().maxLength(3));
            withProps.addProperty("id", new StringSchema());

            Schema out = normalizer(emptyApi(), new HashMap<>()).normalizeSchema(s, visited());
            Schema out2 = normalizer(emptyApi(), new HashMap<>()).normalizeSchema(withProps, visited());

            assertAll(
                    () -> assertNull(out.getAllOf()),
                    () -> assertNull(out2.getAllOf()),
                    () -> assertNotNull(out2.getProperties()));
        }

        @Test
        @Tag("bug-conhecido")
        @DisplayName("CT-NO-93 (bug conhecido): item de allOf que nao e Schema deveria lancar IllegalArgumentException")
        void nonSchemaAllOfItem() {
            // Oraculo: normalizeAllOf lanca IllegalArgumentException("Error! allOf schema is not of the type Schema").
            // Defeito (ja existe no codigo original, onde a excecao era RuntimeException): removeUnsupportedSchemasFromAllOf
            // roda antes e faz cast para Schema no Iterator, entao sai ClassCastException sem a mensagem prevista e a
            // checagem de normalizeAllOf nunca e alcancada.
            Schema s = new Schema<>();
            List raw = new ArrayList();
            raw.add(ref("Base"));
            raw.add(ref("Outro"));
            s.setAllOf(raw);
            OpenAPINormalizer n = normalizer(emptyApi(), new HashMap<>());
            raw.add("texto");

            assertThrows(IllegalArgumentException.class, () -> n.normalizeAllOf(s, visited()));
        }

        @Test
        @DisplayName("CT-NO-94: item nulo em oneOf/anyOf e pulado sem excecao")
        void nullItemsInOneOfAnyOf() {
            Schema one = new ComposedSchema();
            one.setOneOf(new ArrayList<>(Arrays.asList(new StringSchema(), null, new IntegerSchema())));
            Schema any = new ComposedSchema();
            any.setAnyOf(new ArrayList<>(Arrays.asList(new StringSchema(), null, new IntegerSchema())));
            OpenAPINormalizer n = normalizer(emptyApi(), Map.of("SIMPLIFY_ONEOF_ANYOF", "false"));

            assertAll(
                    () -> assertDoesNotThrow(() -> n.normalizeOneOf(one, visited())),
                    () -> assertDoesNotThrow(() -> n.normalizeAnyOf(any, visited())));
        }

        @Test
        @DisplayName("CT-NO-95: REF_AS_PARENT_IN_ALLOF marca x-parent no $ref do allOf (2 itens)")
        void refAsParent() {
            Map<String, Schema> schemas = new LinkedHashMap<>();
            schemas.put("Parent", new ObjectSchema());
            Schema keep = new ObjectSchema();
            keep.addExtension("x-parent", false);
            schemas.put("Keep", keep);
            Schema child = new Schema<>();
            child.addAllOfItem(ref("Parent"));
            child.addAllOfItem(ref("Keep"));
            child.addAllOfItem(new ObjectSchema());

            normalizer(apiWithSchemas(schemas), Map.of("REF_AS_PARENT_IN_ALLOF", "true")).processUseAllOfRefAsParent(child);

            assertAll(
                    () -> assertEquals(true, schemas.get("Parent").getExtensions().get("x-parent")),
                    () -> assertEquals(false, schemas.get("Keep").getExtensions().get("x-parent")));
        }

        @Test
        @DisplayName("CT-NO-96: REF_AS_PARENT_IN_ALLOF nao marca com allOf de 1 item, sem allOf ou regra desligada")
        void refAsParentLimits() {
            Map<String, Schema> schemas = new LinkedHashMap<>();
            schemas.put("Parent", new ObjectSchema());
            Schema single = new Schema<>();
            single.addAllOfItem(ref("Parent"));
            Schema two = new Schema<>();
            two.addAllOfItem(ref("Parent"));
            two.addAllOfItem(new ObjectSchema());
            OpenAPI api = apiWithSchemas(schemas);

            normalizer(api, Map.of("REF_AS_PARENT_IN_ALLOF", "true")).processUseAllOfRefAsParent(single);
            normalizer(api, Map.of("REF_AS_PARENT_IN_ALLOF", "true")).processUseAllOfRefAsParent(new Schema<>());
            normalizer(api, new HashMap<>()).processUseAllOfRefAsParent(two);

            assertNull(schemas.get("Parent").getExtensions());
        }

        @Test
        @DisplayName("CT-NO-97: REF_AS_PARENT_IN_ALLOF com $ref inexistente ou item nao-Schema lanca IllegalArgumentException")
        void refAsParentErrors() {
            OpenAPINormalizer n = normalizer(emptyApi(), Map.of("REF_AS_PARENT_IN_ALLOF", "true"));
            Schema missing = new Schema<>();
            missing.addAllOfItem(ref("NaoExiste"));
            missing.addAllOfItem(new ObjectSchema());
            Schema raw = new Schema<>();
            List items = new ArrayList();
            items.add("texto");
            items.add(new ObjectSchema());
            raw.setAllOf(items);

            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> n.processUseAllOfRefAsParent(missing)),
                    () -> assertThrows(IllegalArgumentException.class, () -> n.processUseAllOfRefAsParent(raw)));
        }

        @Test
        @DisplayName("CT-NO-98: SIMPLIFY_ONEOF_ANYOF_ENUM nao funde quando ha outra composicao, not ou lista vazia")
        void enumMergeGuards() {
            OpenAPINormalizer n = normalizer(emptyApi(), new HashMap<>());
            StringSchema a = new StringSchema();
            a.setEnum(new ArrayList<>(List.of("A")));
            Schema oneAndAny = new ComposedSchema();
            oneAndAny.addOneOfItem(a);
            oneAndAny.addAnyOfItem(a);
            Schema oneAndAll = new ComposedSchema();
            oneAndAll.addOneOfItem(a);
            oneAndAll.addAllOfItem(a);
            Schema withNot = new ComposedSchema();
            withNot.addOneOfItem(a);
            withNot.addAnyOfItem(a);
            withNot.setNot(new StringSchema());
            Schema oneNot = new ComposedSchema();
            oneNot.addOneOfItem(a);
            oneNot.setNot(new StringSchema());
            Schema anyNot = new ComposedSchema();
            anyNot.addAnyOfItem(a);
            anyNot.setNot(new StringSchema());
            Schema anyAll = new ComposedSchema();
            anyAll.addAnyOfItem(a);
            anyAll.addAllOfItem(a);
            Schema emptyOne = new ComposedSchema();
            emptyOne.setOneOf(new ArrayList<>());
            Schema emptyAny = new ComposedSchema();
            emptyAny.setAnyOf(new ArrayList<>());

            assertAll(
                    () -> assertSame(oneAndAny, n.processSimplifyOneOfEnum(oneAndAny)),
                    () -> assertSame(oneAndAny, n.processSimplifyAnyOfEnum(oneAndAny)),
                    () -> assertSame(oneAndAll, n.processSimplifyOneOfEnum(oneAndAll)),
                    () -> assertSame(oneNot, n.processSimplifyOneOfEnum(oneNot)),
                    () -> assertSame(anyNot, n.processSimplifyAnyOfEnum(anyNot)),
                    () -> assertSame(anyAll, n.processSimplifyAnyOfEnum(anyAll)),
                    () -> assertSame(emptyOne, n.processSimplifyOneOfEnum(emptyOne)),
                    () -> assertSame(emptyAny, n.processSimplifyAnyOfEnum(emptyAny)),
                    () -> assertNotNull(oneAndAny.getOneOf()));
        }

        @Test
        @DisplayName("CT-NO-99: anyOf com os 6 tipos vira any type; com um sub-schema sem tipo nao (o sem tipo sai como nulo)")
        void sixTypeAnyOf() {
            ComposedSchema six = new ComposedSchema();
            ComposedSchema withUntyped = new ComposedSchema();
            for (Schema s : List.of(new StringSchema(), new IntegerSchema(), new NumberSchema(), new BooleanSchema(),
                    new ArraySchema().items(new StringSchema()), new ObjectSchema())) {
                six.addAnyOfItem(s);
            }
            for (Schema s : List.of(new StringSchema(), new IntegerSchema(), new NumberSchema(), new BooleanSchema(),
                    new ArraySchema().items(new StringSchema()), new Schema<>())) {
                withUntyped.addAnyOfItem(s);
            }
            six.setDescription("qualquer");
            OpenAPINormalizer n = normalizer(emptyApi(), new HashMap<>());

            Schema out = n.processSimplifyAnyOf(six);
            Schema out2 = n.processSimplifyAnyOf(withUntyped);

            assertAll(
                    () -> assertNull(out.getAnyOf()),
                    () -> assertEquals("qualquer", out.getDescription()),
                    () -> assertEquals(5, out2.getAnyOf().size()));
        }

        @Test
        @DisplayName("CT-NO-100: oneOf de 6 com sub-schema sem tipo nao vira any type; oneOf de consts so e mantido em 3.1")
        void sixTypeOneOfWithUntypedAndConsts() {
            ComposedSchema withUntyped = new ComposedSchema();
            for (Schema s : List.of(new StringSchema(), new IntegerSchema(), new NumberSchema(), new BooleanSchema(),
                    new ArraySchema().items(new StringSchema()), new Schema<>())) {
                withUntyped.addOneOfItem(s);
            }
            JsonSchema consts = json31("string");
            consts.setType("string");
            Schema consts30 = new Schema<>().type("string");
            for (String v : List.of("a", "b")) {
                JsonSchema c = json31("string");
                c.setConst(v);
                consts.addOneOfItem(c);
                Schema c30 = new Schema<>();
                c30.setConst(v);
                consts30.addOneOfItem(c30);
            }
            OpenAPINormalizer n = normalizer(emptyApi(), new HashMap<>());

            Schema out = n.processSimplifyOneOf(withUntyped);
            Schema out2 = n.processSimplifyOneOf(consts);
            Schema out3 = n.processSimplifyOneOf(consts30);

            assertAll(
                    () -> assertEquals(5, out.getOneOf().size()),
                    () -> assertEquals(2, out2.getOneOf().size()),
                    () -> assertNull(out3.getOneOf()));
        }

        @Test
        @DisplayName("CT-NO-101: REMOVE_PROPERTIES_FROM_TYPE_OTHER_THAN_OBJECT remove properties so de tipo nao-object")
        void removePropertiesOtherThanObject() {
            OpenAPINormalizer n = normalizer(emptyApi(), Map.of("REMOVE_PROPERTIES_FROM_TYPE_OTHER_THAN_OBJECT", "true"));
            Schema str = new Schema<>().type("string");
            str.addProperty("x", new StringSchema());
            Schema obj = new ObjectSchema();
            obj.addProperty("x", new StringSchema());
            Schema untyped = new Schema<>();
            untyped.addProperty("x", new StringSchema());

            n.processNormalizeOtherThanObjectWithProperties(str);
            n.processNormalizeOtherThanObjectWithProperties(obj);
            n.processNormalizeOtherThanObjectWithProperties(untyped);

            assertAll(
                    () -> assertNull(str.getProperties()),
                    () -> assertNotNull(obj.getProperties()),
                    () -> assertNotNull(untyped.getProperties()));
        }

        @Test
        @DisplayName("CT-NO-102: enum boolean vazio e tags vazias nao sao alterados")
        void emptyEnumAndTags() {
            BooleanSchema b = new BooleanSchema();
            b.setEnum(new ArrayList<>());
            Operation op = new Operation();
            op.setTags(new ArrayList<>());
            OpenAPINormalizer n = normalizer(emptyApi(), Map.of("KEEP_ONLY_FIRST_TAG_IN_OPERATION", "true"));

            n.processSimplifyBooleanEnum(b);
            n.processSimplifyBooleanEnum(new StringSchema());
            n.processKeepOnlyFirstTagInOperation(op);

            assertAll(
                    () -> assertNotNull(b.getEnum()),
                    () -> assertTrue(op.getTags().isEmpty()));
        }
    }

    // ------------------------------------------------------------ operacoes

    private static OpenAPI apiForFilters() {
        OpenAPI api = emptyApi();
        Operation getA = new Operation().operationId("getA");
        getA.setTags(new ArrayList<>(List.of("pets")));
        Operation postA = new Operation().operationId("postA");
        Operation delB = new Operation().operationId("delB");
        delB.setTags(new ArrayList<>(List.of("store")));
        api.paths(new Paths()
                .addPathItem("/v1/a", new PathItem().get(getA).post(postA))
                .addPathItem("/v2/b", new PathItem().delete(delB)));
        return api;
    }

    private static Object internal(OpenAPI api, String path, PathItem.HttpMethod method) {
        Operation op = api.getPaths().get(path).readOperationsMap().get(method);
        return op.getExtensions() == null ? null : op.getExtensions().get("x-internal");
    }

    @Nested
    @DisplayName("Rodada 3 - regras de operacao (tags, operationId, FILTER, callbacks)")
    @SuppressWarnings({"rawtypes", "unchecked"})
    class Operacoes {

        @Test
        @DisplayName("CT-NO-103: SET_TAGS_TO_VENDOR_EXTENSION usa lista, valor simples e ignora extensao ausente")
        void tagsFromVendorExtension() {
            Operation list = new Operation();
            list.addExtension("x-tags", List.of("a", "b"));
            Operation single = new Operation();
            single.addExtension("x-tags", "c");
            single.setTags(new ArrayList<>(List.of("velha")));
            Operation absent = new Operation();
            absent.addExtension("x-outra", "d");
            absent.setTags(new ArrayList<>(List.of("mantida")));
            Operation noExt = new Operation();
            OpenAPINormalizer n = normalizer(emptyApi(), Map.of("SET_TAGS_TO_VENDOR_EXTENSION", "x-tags"));

            n.processSetTagsToVendorExtension(list);
            n.processSetTagsToVendorExtension(single);
            n.processSetTagsToVendorExtension(absent);
            n.processSetTagsToVendorExtension(noExt);

            assertAll(
                    () -> assertEquals(List.of("a", "b"), list.getTags()),
                    () -> assertEquals(List.of("c"), single.getTags()),
                    () -> assertEquals(List.of("mantida"), absent.getTags()),
                    () -> assertNull(noExt.getTags()));
        }

        @Test
        @DisplayName("CT-NO-104: FIX_DUPLICATED_OPERATIONID renomeia o segundo operationId repetido")
        void fixDuplicatedOperationId() {
            OpenAPI api = emptyApi();
            Operation first = new Operation().operationId("getPet");
            Operation second = new Operation().operationId("getPet");
            Operation noId = new Operation();
            api.paths(new Paths().addPathItem("/a", new PathItem().get(first).post(noId))
                    .addPathItem("/b", new PathItem().get(second)));

            normalizer(api, Map.of("FIX_DUPLICATED_OPERATIONID", "true")).normalize();

            assertAll(
                    () -> assertEquals("getPet", first.getOperationId()),
                    () -> assertEquals("getPet_0", second.getOperationId()),
                    () -> assertNull(noId.getOperationId()));
        }

        @Test
        @DisplayName("CT-NO-105: FIX_DUPLICATED_OPERATIONID desligada mantem os repetidos")
        void duplicatedOperationIdKeptWhenOff() {
            Operation a = new Operation().operationId("x");
            normalizer(emptyApi(), new HashMap<>()).processFixDuplicatedOperationId(a);
            assertEquals("x", a.getOperationId());
        }

        @ParameterizedTest(name = "CT-NO-106: FILTER={0} -> x-internal getA={1}, postA={2}, delB={3}")
        @CsvSource(delimiter = ';', value = {
                "operationId:getA; false; true; true",
                "operationId:getA|delB; false; true; false",
                "method:post; true; false; true",
                "tag:pets; false; true; true",
                "path:/v2; true; true; false",
                "method:get , tag:store; false; true; false"
        })
        void filters(String filter, boolean getA, boolean postA, boolean delB) {
            // O separador de filtros e ';', que tambem e o delimitador do CsvSource; por isso o caso com dois filtros
            // e escrito com ' , ' e convertido aqui.
            OpenAPI api = apiForFilters();

            normalizer(api, Map.of("FILTER", filter.replace(" , ", " ; "))).normalize();

            assertAll(
                    () -> assertEquals(getA, internal(api, "/v1/a", PathItem.HttpMethod.GET)),
                    () -> assertEquals(postA, internal(api, "/v1/a", PathItem.HttpMethod.POST)),
                    () -> assertEquals(delB, internal(api, "/v2/b", PathItem.HttpMethod.DELETE)));
        }

        @ParameterizedTest(name = "CT-NO-107: FILTER invalido \"{0}\" lanca IllegalArgumentException")
        @CsvSource({"tag", "foo:bar", "a:b:c"})
        void invalidFilters(String filter) {
            OpenAPINormalizer n = normalizer(apiForFilters(), Map.of("FILTER", filter));

            IllegalArgumentException e = assertThrows(IllegalArgumentException.class, n::normalize);
            assertTrue(e.getMessage().startsWith("FILTER rule must be in the form of"));
        }

        @Test
        @DisplayName("CT-NO-108: FILTER vazio nao marca nenhuma operacao")
        void emptyFilter() {
            OpenAPI api = apiForFilters();

            normalizer(api, Map.of("FILTER", "  ")).normalize();

            assertNull(internal(api, "/v1/a", PathItem.HttpMethod.GET));
        }

        @Test
        @DisplayName("CT-NO-109: operacoes de callback e parametros (do path e por $ref) sao normalizados")
        void callbacksAndParameters() {
            OpenAPI api = emptyApi();
            Operation cbOp = new Operation().operationId("cb");
            cbOp.addExtension("x-internal", true);
            Callback cb = new Callback();
            cb.addPathItem("{$request.body#/url}", new PathItem().post(cbOp));
            Operation op = new Operation().operationId("op");
            op.setCallbacks(new LinkedHashMap<>(Map.of("evento", cb)));
            op.addParametersItem(new Parameter().$ref("#/components/parameters/Flag"));
            op.addParametersItem(new Parameter().name("semSchema").in("query"));
            PathItem path = new PathItem().get(op);
            path.addParametersItem(new Parameter().name("comum").in("query").schema(boolEnum()));
            api.paths(new Paths().addPathItem("/x", path));
            api.getComponents().addParameters("Flag", new Parameter().name("flag").in("query").schema(boolEnum()));

            normalizer(api, Map.of("REMOVE_X_INTERNAL", "true")).normalize();

            assertAll(
                    () -> assertNull(cbOp.getExtensions().get("x-internal")),
                    () -> assertNull(path.getParameters().get(0).getSchema().getEnum()),
                    () -> assertNull(api.getComponents().getParameters().get("Flag").getSchema().getEnum()));
        }
    }

    // ------------------------------------------------- conteudo e respostas

    @Nested
    @DisplayName("Rodada 3 - requestBody, content, respostas e headers")
    @SuppressWarnings({"rawtypes", "unchecked"})
    class ConteudoERespostas {

        @Test
        @DisplayName("CT-NO-110: requestBody por $ref, respostas, headers e components sao normalizados")
        void requestBodiesResponsesHeaders() {
            OpenAPI api = emptyApi();
            Components c = api.getComponents();
            c.addRequestBodies("Corpo", new RequestBody().content(new Content()
                    .addMediaType("application/json", new MediaType().schema(boolEnum()))));
            c.addResponses("Resp", new ApiResponse().description("ok").content(new Content()
                    .addMediaType("application/json", new MediaType().schema(boolEnum()))));
            c.addHeaders("H", new Header().schema(boolEnum()));
            Content mixed = new Content();
            mixed.put("text/plain", null);
            mixed.addMediaType("application/xml", new MediaType());
            mixed.addMediaType("application/json", new MediaType().schema(boolEnum()));
            Map<String, Header> headers = new LinkedHashMap<>();
            headers.put("X-Flag", new Header().schema(boolEnum()));
            headers.put("X-Ref", new Header().$ref("#/components/headers/H"));
            ApiResponses responses = new ApiResponses()
                    .addApiResponse("200", new ApiResponse().description("ok").content(mixed).headers(headers))
                    .addApiResponse("400", new ApiResponse().$ref("#/components/responses/Resp"));
            Operation op = new Operation().operationId("op")
                    .requestBody(new RequestBody().$ref("#/components/requestBodies/Corpo"))
                    .responses(responses);
            Operation missingBody = new Operation().operationId("op2")
                    .requestBody(new RequestBody().$ref("#/components/requestBodies/NaoExiste"));
            api.paths(new Paths().addPathItem("/x", new PathItem().post(op).put(missingBody)));

            assertDoesNotThrow(() -> normalizer(api, new HashMap<>()).normalize());

            assertAll(
                    () -> assertNull(c.getRequestBodies().get("Corpo").getContent().get("application/json").getSchema().getEnum()),
                    () -> assertNull(c.getResponses().get("Resp").getContent().get("application/json").getSchema().getEnum()),
                    () -> assertNull(c.getHeaders().get("H").getSchema().getEnum()),
                    () -> assertNull(mixed.get("application/json").getSchema().getEnum()),
                    () -> assertNull(headers.get("X-Flag").getSchema().getEnum()));
        }

        @Test
        @DisplayName("CT-NO-111: content vazio, headers vazios e resposta nula nao quebram")
        void emptyStructures() {
            OpenAPINormalizer n = normalizer(emptyApi(), new HashMap<>());

            assertAll(
                    () -> assertDoesNotThrow(() -> n.normalizeContent(new Content())),
                    () -> assertDoesNotThrow(() -> n.normalizeContent(null)),
                    () -> assertDoesNotThrow(() -> n.normalizeHeaders(new HashMap<>())),
                    () -> assertDoesNotThrow(() -> n.normalizeResponse(null)),
                    () -> assertDoesNotThrow(() -> n.normalizeResponses(new Operation())),
                    () -> assertDoesNotThrow(() -> n.normalizeRequestBody(new Operation())));
        }
    }

    // ------------------------------------------------------------- seguranca

    private static OpenAPI securityApi() {
        Map<String, SecurityScheme> schemes = new LinkedHashMap<>();
        schemes.put("api_key", new SecurityScheme().type(SecurityScheme.Type.APIKEY)
                .in(SecurityScheme.In.HEADER).name("X-API-KEY"));
        schemes.put("basic", new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("basic"));
        schemes.put("oauth", new SecurityScheme().type(SecurityScheme.Type.OAUTH2));
        schemes.put("semTipo", new SecurityScheme());

        Operation cbOp = new Operation().operationId("cb").security(new ArrayList<>(List.of(req("api_key"))));
        Callback cb = new Callback();
        cb.addPathItem("{$request.body#/url}", new PathItem().post(cbOp));
        Operation op = new Operation().operationId("getA")
                .security(new ArrayList<>(List.of(req("api_key", "oauth"), req("basic"), req())));
        op.setCallbacks(new LinkedHashMap<>(Map.of("evento", cb)));
        Operation open = new Operation().operationId("aberta");

        OpenAPI api = emptyApi();
        api.getComponents().setSecuritySchemes(schemes);
        api.paths(new Paths().addPathItem("/a", new PathItem().get(op).post(open)));
        api.setSecurity(new ArrayList<>(List.of(req("api_key"), req("oauth"))));

        Map<String, PathItem> webhooks = new LinkedHashMap<>();
        webhooks.put("hook", new PathItem().post(new Operation().operationId("hook")
                .security(new ArrayList<>(List.of(req("basic"))))));
        api.setWebhooks(webhooks);

        Callback compCb = new Callback();
        compCb.addPathItem("x", new PathItem().put(new Operation().operationId("ccb")
                .security(new ArrayList<>(List.of(req("api_key"))))));
        Map<String, Callback> callbacks = new LinkedHashMap<>();
        callbacks.put("cc", compCb);
        callbacks.put("nulo", null);
        api.getComponents().setCallbacks(callbacks);

        Map<String, PathItem> pathItems = new LinkedHashMap<>();
        pathItems.put("pi", new PathItem().delete(new Operation().operationId("pid")
                .security(new ArrayList<>(List.of(req("basic", "oauth"))))));
        pathItems.put("nulo", null);
        api.getComponents().setPathItems(pathItems);
        return api;
    }

    @Nested
    @DisplayName("Rodada 3 - SECURITY_SCHEMES_FILTER e SET_BEARER_AUTH_FOR_NAME")
    @SuppressWarnings({"rawtypes", "unchecked"})
    class Seguranca {

        @Test
        @DisplayName("CT-NO-112: SECURITY_SCHEMES_FILTER=type:oauth2 remove os outros esquemas e limpa as referencias")
        void filterByType() {
            OpenAPI api = securityApi();

            normalizer(api, Map.of("SECURITY_SCHEMES_FILTER", "type:oauth2")).normalize();

            Operation op = api.getPaths().get("/a").getGet();
            Operation cbOp = op.getCallbacks().get("evento").get("{$request.body#/url}").getPost();
            assertAll(
                    () -> assertEquals(List.of("oauth"), new ArrayList<>(api.getComponents().getSecuritySchemes().keySet())),
                    () -> assertEquals(List.of(req("oauth")), api.getSecurity()),
                    () -> assertEquals(List.of(req("oauth"), req()), op.getSecurity()),
                    () -> assertTrue(cbOp.getSecurity().isEmpty()),
                    () -> assertTrue(api.getWebhooks().get("hook").getPost().getSecurity().isEmpty()),
                    () -> assertTrue(api.getComponents().getCallbacks().get("cc").get("x").getPut().getSecurity().isEmpty()),
                    () -> assertEquals(List.of(req("oauth")), api.getComponents().getPathItems().get("pi").getDelete().getSecurity()),
                    () -> assertNull(api.getPaths().get("/a").getPost().getSecurity()));
        }

        @Test
        @DisplayName("CT-NO-113: SECURITY_SCHEMES_FILTER=key:api_key|basic mantem os dois e a seguranca global intacta quando nada sai dela")
        void filterByKey() {
            OpenAPI api = securityApi();
            api.setSecurity(new ArrayList<>(List.of(req("api_key"))));

            normalizer(api, Map.of("SECURITY_SCHEMES_FILTER", "key:api_key|basic")).normalize();

            assertAll(
                    () -> assertEquals(List.of("api_key", "basic"), new ArrayList<>(api.getComponents().getSecuritySchemes().keySet())),
                    () -> assertEquals(List.of(req("api_key")), api.getSecurity()));
        }

        @Test
        @DisplayName("CT-NO-114: SET_BEARER_AUTH_FOR_NAME converte o esquema em HTTP bearer e o filtro type:http o mantem")
        void bearerAuthThenFilter() {
            OpenAPI api = securityApi();

            normalizer(api, Map.of("SET_BEARER_AUTH_FOR_NAME", "api_key", "SECURITY_SCHEMES_FILTER", "type:http")).normalize();

            SecurityScheme s = api.getComponents().getSecuritySchemes().get("api_key");
            assertAll(
                    () -> assertEquals(SecurityScheme.Type.HTTP, s.getType()),
                    () -> assertEquals("bearer", s.getScheme()),
                    () -> assertNull(s.getIn()),
                    () -> assertNull(s.getName()),
                    () -> assertEquals(List.of("api_key", "basic"), new ArrayList<>(api.getComponents().getSecuritySchemes().keySet())));
        }

        @Test
        @DisplayName("CT-NO-115: SECURITY_SCHEMES_FILTER invalido lanca excecao; vazio, sem esquemas ou sem paths nao altera nada")
        void invalidOrEmptyFilter() {
            OpenAPI invalid = securityApi();
            OpenAPI empty = securityApi();
            OpenAPI noSchemes = emptyApi();
            OpenAPI noPaths = securityApi();
            noPaths.setPaths(null);
            noPaths.setWebhooks(null);
            noPaths.setSecurity(null);
            noPaths.getComponents().setCallbacks(null);
            noPaths.getComponents().setPathItems(null);

            assertAll(
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> normalizer(invalid, Map.of("SECURITY_SCHEMES_FILTER", "scope:read")).normalize()),
                    () -> assertDoesNotThrow(() -> normalizer(empty, Map.of("SECURITY_SCHEMES_FILTER", " ")).normalize()),
                    () -> assertEquals(4, empty.getComponents().getSecuritySchemes().size()),
                    () -> assertDoesNotThrow(() -> normalizer(noSchemes, Map.of("SECURITY_SCHEMES_FILTER", "type:http")).normalize()),
                    () -> assertDoesNotThrow(() -> normalizer(noPaths, Map.of("SECURITY_SCHEMES_FILTER", "type:http")).normalize()),
                    () -> assertEquals(1, noPaths.getComponents().getSecuritySchemes().size()));
        }
    }

    // ------------------------------------------------------- discriminador

    private static Map<String, Schema> petSchemas() {
        Map<String, Schema> schemas = new LinkedHashMap<>();
        Schema pet = new ObjectSchema();
        pet.addProperty("petType", new StringSchema());
        pet.addOneOfItem(ref("Dog"));
        pet.addOneOfItem(ref("Cat"));
        pet.addOneOfItem(ref("Lizard"));
        pet.setDiscriminator(new Discriminator().propertyName("petType"));
        schemas.put("Pet", pet);

        Schema dog = new ObjectSchema();
        StringSchema dogType = new StringSchema();
        dogType.setEnum(new ArrayList<>(List.of("dog")));
        dog.addProperty("petType", dogType);
        dog.addProperty("bark", new BooleanSchema());
        dog.setDescription("cachorro");
        schemas.put("Dog", dog);

        Schema cat = new ObjectSchema();
        cat.addExtension("x-discriminator-value", "kitty");
        cat.addProperty("meow", new StringSchema());
        schemas.put("Cat", cat);

        Schema lizardProps = new ObjectSchema();
        StringSchema lizardType = new StringSchema();
        lizardType.setEnum(new ArrayList<>(List.of("lizard")));
        lizardProps.addProperty("petType", lizardType);
        Schema lizard = new Schema<>();
        lizard.addAllOfItem(new Schema<>().$ref("#/components/schemas/Pet"));
        lizard.addAllOfItem(lizardProps);
        schemas.put("Lizard", lizard);
        return schemas;
    }

    @Nested
    @DisplayName("Rodada 3 - REPLACE_ONE_OF_BY_DISCRIMINATOR_MAPPING")
    @SuppressWarnings({"rawtypes", "unchecked"})
    class Discriminador {

        private OpenAPINormalizer on(OpenAPI api) {
            return normalizer(api, Map.of("REPLACE_ONE_OF_BY_DISCRIMINATOR_MAPPING", "true"));
        }

        @Test
        @DisplayName("CT-NO-116: oneOf de $refs vira mapping (x-discriminator-value, enum unico) e os filhos herdam do pai")
        void oneOfBecomesMapping() {
            Map<String, Schema> schemas = petSchemas();

            on(apiWithSchemas(schemas)).normalize();

            Schema pet = schemas.get("Pet");
            Schema dog = schemas.get("Dog");
            Schema lizard = schemas.get("Lizard");
            assertAll(
                    () -> assertNull(pet.getOneOf()),
                    () -> assertEquals(Map.of("dog", "#/components/schemas/Dog", "kitty", "#/components/schemas/Cat",
                            "lizard", "#/components/schemas/Lizard"), pet.getDiscriminator().getMapping()),
                    () -> assertEquals("#/components/schemas/Pet", ((Schema) dog.getAllOf().get(0)).get$ref()),
                    () -> assertNull(dog.getProperties()),
                    () -> assertNull(dog.getDescription()),
                    () -> assertEquals("cachorro", ((Schema) dog.getAllOf().get(1)).getDescription()),
                    () -> assertNull(((Schema) dog.getAllOf().get(1)).getProperties().get("petType")),
                    () -> assertEquals(2, lizard.getAllOf().size()),
                    () -> assertNull(((Schema) lizard.getAllOf().get(1)).getProperties()));
        }

        @Test
        @DisplayName("CT-NO-117: sem a propriedade no pai, o valor vem do nome do schema e nada e apagado")
        void nameFallbackWithoutParentProperty() {
            Map<String, Schema> schemas = petSchemas();
            schemas.get("Pet").setProperties(null);
            ((Schema) schemas.get("Dog").getProperties().get("petType")).setEnum(new ArrayList<>(List.of("dog", "puppy")));

            on(apiWithSchemas(schemas)).normalize();

            assertAll(
                    () -> assertEquals("#/components/schemas/Dog", schemas.get("Pet").getDiscriminator().getMapping().get("Dog")),
                    () -> assertNotNull(((Schema) schemas.get("Dog").getAllOf().get(1)).getProperties().get("petType")));
        }

        @Test
        @DisplayName("CT-NO-118: oneOf inline, oneOf com item inline, sem propertyName e mapping de tamanho diferente ficam com oneOf")
        void guardsKeepOneOf() {
            Map<String, Schema> schemas = petSchemas();
            OpenAPI api = apiWithSchemas(schemas);
            OpenAPINormalizer n = on(api);

            Schema inline = new ComposedSchema();
            inline.addOneOfItem(ref("Dog"));
            inline.setDiscriminator(new Discriminator().propertyName("petType"));

            Schema inlineItem = new ComposedSchema();
            inlineItem.addOneOfItem(ref("Dog"));
            inlineItem.addOneOfItem(new ObjectSchema());
            inlineItem.setDiscriminator(new Discriminator().propertyName("petType"));
            schemas.put("InlineItem", inlineItem);

            Schema noProp = new ComposedSchema();
            noProp.addOneOfItem(ref("Dog"));
            noProp.setDiscriminator(new Discriminator());
            schemas.put("NoProp", noProp);

            Schema mismatch = new ComposedSchema();
            mismatch.addOneOfItem(ref("Dog"));
            mismatch.addOneOfItem(ref("Cat"));
            mismatch.setDiscriminator(new Discriminator().propertyName("petType")
                    .mapping("dog", "#/components/schemas/Dog"));
            schemas.put("Mismatch", mismatch);

            Schema noDiscriminator = new ComposedSchema();
            noDiscriminator.addOneOfItem(ref("Dog"));
            schemas.put("NoDisc", noDiscriminator);

            assertAll(
                    () -> assertNotNull(n.processReplaceOneOfByMapping(inline).getOneOf()),
                    () -> assertNotNull(n.processReplaceOneOfByMapping(inlineItem).getOneOf()),
                    () -> assertNotNull(n.processReplaceOneOfByMapping(noProp).getOneOf()),
                    () -> assertNotNull(n.processReplaceOneOfByMapping(mismatch).getOneOf()),
                    () -> assertNotNull(n.processReplaceOneOfByMapping(noDiscriminator).getOneOf()),
                    () -> assertNull(n.processReplaceOneOfByMapping(new StringSchema()).getOneOf()),
                    () -> assertNotNull(normalizer(api, new HashMap<>()).processReplaceOneOfByMapping(mismatch).getOneOf()));
        }

        @Test
        @DisplayName("CT-NO-119: mapping ja existente com o mesmo tamanho do oneOf remove o oneOf")
        void existingMappingWins() {
            Map<String, Schema> schemas = petSchemas();
            Schema pet = schemas.get("Pet");
            pet.getOneOf().remove(2);
            pet.getDiscriminator().mapping("d", "#/components/schemas/Dog").mapping("c", "#/components/schemas/Cat");

            on(apiWithSchemas(schemas)).processReplaceOneOfByMapping(pet);

            assertNull(pet.getOneOf());
        }

        @Test
        @DisplayName("CT-NO-120: heranca nao e duplicada quando o filho ja referencia o pai (direto ou via outro schema)")
        void inheritanceNotDuplicated() {
            Map<String, Schema> schemas = new LinkedHashMap<>();
            Schema parent = new ObjectSchema();
            parent.setDiscriminator(new Discriminator().propertyName("t")
                    .mapping("a", "#/components/schemas/A").mapping("b", "#/components/schemas/B")
                    .mapping("c", "#/components/schemas/C").mapping("x", "#/components/schemas/NaoExiste"));
            schemas.put("Parent", parent);
            Schema a = new Schema<>();
            a.addAllOfItem(new Schema<>().$ref("#/components/schemas/Parent"));
            schemas.put("A", a);
            Schema mid = new Schema<>();
            mid.addAllOfItem(new Schema<>().$ref("#/components/schemas/Parent"));
            schemas.put("Mid", mid);
            Schema b = new Schema<>();
            b.addAllOfItem(new Schema<>().$ref("#/components/schemas/Mid"));
            schemas.put("B", b);
            Schema c = new Schema<>();
            c.addAllOfItem(new Schema<>().$ref("#/components/schemas/Other"));
            c.addAllOfItem(new Schema<>().$ref("#/components/schemas/Other"));
            schemas.put("C", c);
            schemas.put("Other", new ObjectSchema());
            OpenAPINormalizer n = on(apiWithSchemas(schemas));

            n.ensureInheritanceForDiscriminatorMappings(parent, "Parent");
            n.ensureInheritanceForDiscriminatorMappings(parent, null);
            n.ensureInheritanceForDiscriminatorMappings(new ObjectSchema(), "Parent");
            n.ensureInheritanceForDiscriminatorMappings(
                    new ObjectSchema().discriminator(new Discriminator().propertyName("t")), "Parent");

            assertAll(
                    () -> assertEquals(1, a.getAllOf().size()),
                    () -> assertEquals(1, b.getAllOf().size()),
                    () -> assertEquals(3, c.getAllOf().size()),
                    () -> assertEquals("#/components/schemas/Parent", ((Schema) c.getAllOf().get(2)).get$ref()));
        }

        @Test
        @DisplayName("CT-NO-121: filho sem allOf e sem propriedades recebe so o allOf com o $ref do pai")
        void childWithoutProperties() {
            Schema child = new ObjectSchema();

            normalizer(emptyApi(), new HashMap<>())
                    .ensureInheritanceForDiscriminatorMapping(new ObjectSchema(), child, "Parent", visited());

            assertAll(
                    () -> assertEquals(1, child.getAllOf().size()),
                    () -> assertEquals("object", child.getType()));
        }

        @Test
        @DisplayName("CT-NO-122: valor do discriminador cai no nome do schema quando ele nao existe")
        void discriminatorValueForMissingSchema() {
            assertEquals("Fantasma", on(emptyApi())
                    .getDiscriminatorValue("#/components/schemas/Fantasma", "petType", false, visited()));
        }
    }

    // -------------------------------------------------------- autorreferencia

    @Nested
    @DisplayName("Rodada 3 - fixSelfReferenceSchema")
    @SuppressWarnings({"rawtypes", "unchecked"})
    class AutoReferencia {

        @Test
        @DisplayName("CT-NO-123: array com items autorreferente passa a ter items any type")
        void arrayItems() {
            Schema s = new ArraySchema().items(ref("Node"));

            normalizer(emptyApi(), new HashMap<>()).fixSelfReferenceSchema("Node", s);

            assertNull(s.getItems().get$ref());
        }

        @Test
        @DisplayName("CT-NO-124: oneOf com duas autorreferencias seguidas perde as duas (correcao S5413)")
        void consecutiveSelfReferencesInOneOf() {
            Schema s = new ComposedSchema();
            s.addOneOfItem(ref("Node"));
            s.addOneOfItem(ref("Node"));
            s.addOneOfItem(ref("Leaf"));

            normalizer(emptyApi(), new HashMap<>()).fixSelfReferenceSchema("Node", s);

            assertEquals(List.of("#/components/schemas/Leaf"),
                    ((List<Schema>) s.getOneOf()).stream().map(Schema::get$ref).collect(Collectors.toList()));
        }

        @Test
        @DisplayName("CT-NO-125: anyOf autorreferente e additionalProperties autorreferente sao corrigidos")
        void anyOfAndAdditionalProperties() {
            Schema any = new ComposedSchema();
            any.addAnyOfItem(ref("Node"));
            any.addAnyOfItem(new StringSchema());
            Schema map = new ObjectSchema().additionalProperties(ref("Node"));
            Schema boolMap = new ObjectSchema().additionalProperties(true);
            Schema other = new ObjectSchema().additionalProperties(ref("Leaf"));
            OpenAPINormalizer n = normalizer(emptyApi(), new HashMap<>());

            n.fixSelfReferenceSchema("Node", any);
            n.fixSelfReferenceSchema("Node", map);
            n.fixSelfReferenceSchema("Node", boolMap);
            n.fixSelfReferenceSchema("Node", other);

            assertAll(
                    () -> assertEquals(1, any.getAnyOf().size()),
                    () -> assertNull(((Schema) map.getAdditionalProperties()).get$ref()),
                    () -> assertEquals(true, boolMap.getAdditionalProperties()),
                    () -> assertEquals("#/components/schemas/Leaf", ((Schema) other.getAdditionalProperties()).get$ref()),
                    () -> assertFalse(n.isSelfReference("Node", null)));
        }

        @Test
        @DisplayName("CT-NO-126: normalize() corrige schema autorreferente em components sem estouro de pilha")
        void selfReferenceThroughNormalize() {
            Map<String, Schema> schemas = new LinkedHashMap<>();
            schemas.put("Node", new ArraySchema().items(ref("Node")));

            assertDoesNotThrow(() -> normalizer(apiWithSchemas(schemas), new HashMap<>()).normalize());
            assertNull(schemas.get("Node").getItems().get$ref());
        }
    }

    // ---------------------------------------------------------- propriedades

    @Nested
    @DisplayName("Rodada 3 - propriedades, x-internal e ADD_UNSIGNED_TO_INTEGER_WITH_INVALID_MAX_VALUE")
    @SuppressWarnings({"rawtypes", "unchecked"})
    class Propriedades {

        @Test
        @DisplayName("CT-NO-127: SORT_MODEL_PROPERTIES ordena as propriedades por nome")
        void sortProperties() {
            Schema s = new ObjectSchema();
            s.addProperty("zeta", new StringSchema());
            s.addProperty("alfa", new StringSchema());

            Schema out = normalizer(emptyApi(), Map.of("SORT_MODEL_PROPERTIES", "true")).normalizeSchema(s, visited());

            assertEquals(List.of("alfa", "zeta"), new ArrayList<>(out.getProperties().keySet()));
        }

        @ParameterizedTest(name = "CT-NO-128: x-internal={0} ({1}) em propriedade -> removido={2}")
        @CsvSource({
                "true, Boolean, true",
                "false, Boolean, false",
                "true, String, true",
                "false, String, false",
                "1, Integer, false"
        })
        void xInternalValueTypes(String value, String type, boolean removed) {
            Object v = type.equals("Boolean") ? Boolean.valueOf(value)
                    : type.equals("Integer") ? (Object) Integer.valueOf(value) : value;
            Schema s = new ObjectSchema();
            StringSchema prop = new StringSchema();
            prop.addExtension("x-internal", v);
            s.addProperty("p", prop);

            normalizer(emptyApi(), Map.of("REMOVE_X_INTERNAL", "true")).normalizeSchema(s, visited());

            assertEquals(removed, !prop.getExtensions().containsKey("x-internal"));
        }

        @Test
        @DisplayName("CT-NO-129: REMOVE_X_INTERNAL desligada mantem x-internal em propriedade e em schema de components")
        void xInternalKeptWhenOff() {
            StringSchema prop = new StringSchema();
            prop.addExtension("x-internal", true);
            Schema s = new ObjectSchema();
            s.addProperty("p", prop);
            s.addExtension("x-internal", true);
            Map<String, Schema> schemas = new LinkedHashMap<>();
            schemas.put("S", s);

            normalizer(apiWithSchemas(schemas), new HashMap<>()).normalize();

            assertAll(
                    () -> assertEquals(true, prop.getExtensions().get("x-internal")),
                    () -> assertEquals(true, s.getExtensions().get("x-internal")));
        }

        @ParameterizedTest(name = "CT-NO-130: format={0}, maximum={1}, minimum={2} -> x-unsigned={3}")
        @CsvSource({
                "int32, 4294967295, 0, true",
                "int32, 4294967294, 0, false",
                "int32, 4294967295, 1, false",
                "int64, 18446744073709551615, 0, true",
                "int64, 18446744073709551614, 0, false",
                "int64, 18446744073709551615, 1, false"
        })
        void unsignedIntegers(String format, String max, String min, boolean unsigned) {
            IntegerSchema s = new IntegerSchema();
            s.setFormat(format);
            s.setMaximum(new BigDecimal(max));
            s.setMinimum(new BigDecimal(min));

            normalizer(emptyApi(), Map.of("ADD_UNSIGNED_TO_INTEGER_WITH_INVALID_MAX_VALUE", "true"))
                    .normalizeSchema(s, visited());

            assertEquals(unsigned, s.getExtensions() != null && Boolean.TRUE.equals(s.getExtensions().get("x-unsigned")));
        }

        @Test
        @DisplayName("CT-NO-131: x-unsigned nao e posto com a regra desligada nem em schema que nao e IntegerSchema")
        void unsignedGuards() {
            IntegerSchema off = new IntegerSchema();
            off.setMaximum(new BigDecimal("4294967295"));
            off.setMinimum(BigDecimal.ZERO);
            Schema notInteger = new Schema<>().type("integer");
            notInteger.setMaximum(new BigDecimal("4294967295"));
            notInteger.setMinimum(BigDecimal.ZERO);

            normalizer(emptyApi(), new HashMap<>()).processAddUnsignedToIntegerWithInvalidMaxValue(off);
            normalizer(emptyApi(), Map.of("ADD_UNSIGNED_TO_INTEGER_WITH_INVALID_MAX_VALUE", "true"))
                    .processAddUnsignedToIntegerWithInvalidMaxValue(notInteger);

            assertAll(
                    () -> assertNull(off.getExtensions()),
                    () -> assertNull(notInteger.getExtensions()));
        }

        @Test
        @DisplayName("CT-NO-132: markSchemaAsVisited ignora schema nulo")
        void markNullSchema() {
            Set<Schema> v = visited();
            normalizer(emptyApi(), new HashMap<>()).markSchemaAsVisited(null, v);
            assertTrue(v.isEmpty());
        }
    }

    // =====================================================================
    // Rodada 4 (Entrega 2): casos escritos para matar os mutantes que
    // sobreviveram à 1ª execução do PIT (CT-NO-133 em diante). Cada caso
    // cita a linha do mutante em OpenAPINormalizer.java. Os efeitos que só
    // aparecem no log são verificados com um ListAppender do logback.
    // =====================================================================

    /** Captura as mensagens do logger do OpenAPINormalizer (também usado pelos filtros). */
    private static final class LogCapture implements AutoCloseable {
        private final ch.qos.logback.classic.Logger logger =
                (ch.qos.logback.classic.Logger) LoggerFactory.getLogger(OpenAPINormalizer.class);
        private final ListAppender<ILoggingEvent> appender = new ListAppender<>();
        private final Level previous;

        LogCapture(Level level) {
            previous = logger.getLevel();
            logger.setLevel(level);
            appender.start();
            logger.addAppender(appender);
        }

        long count(Level level, String fragment) {
            return appender.list.stream()
                    .filter(e -> e.getLevel().equals(level) && e.getFormattedMessage().contains(fragment))
                    .count();
        }

        @Override
        public void close() {
            logger.detachAppender(appender);
            logger.setLevel(previous);
        }
    }

    private static ComposedSchema oneOfSingle(Schema item) {
        ComposedSchema c = new ComposedSchema();
        c.addOneOfItem(item);
        return c;
    }

    private static StringSchema stringEnum(String... values) {
        StringSchema s = new StringSchema();
        s.setEnum(new ArrayList<>(Arrays.asList(values)));
        return s;
    }

    @Nested
    @DisplayName("Rodada 4 - mutantes de configuração, logs e filtros")
    @SuppressWarnings({"rawtypes", "unchecked"})
    class MutantesConfiguracaoELogs {

        @ParameterizedTest(name = "CT-NO-133: SET_CONTAINER_TO_NULLABLE={0} -> ERROR no log={1} (L390)")
        @CsvSource({"array, false", "set, false", "map, false", "foo, true"})
        void containerRuleErrorLog(String value, boolean logged) {
            try (LogCapture log = new LogCapture(Level.INFO)) {
                normalizer(emptyApi(), Map.of("SET_CONTAINER_TO_NULLABLE", value));
                assertEquals(logged ? 1 : 0, log.count(Level.ERROR, "SET_CONTAINER_TO_NULLABLE rule must be"));
            }
        }

        @ParameterizedTest(name = "CT-NO-134: SET_PRIMITIVE_TYPES_TO_NULLABLE={0} -> ERROR no log={1} (L419)")
        @CsvSource({"string, false", "integer, false", "number, false", "boolean, false", "foo, true"})
        void primitiveRuleErrorLog(String value, boolean logged) {
            try (LogCapture log = new LogCapture(Level.INFO)) {
                normalizer(emptyApi(), Map.of("SET_PRIMITIVE_TYPES_TO_NULLABLE", value));
                assertEquals(logged ? 1 : 0, log.count(Level.ERROR, "SET_PRIMITIVE_TYPES_TO_NULLABLE rule must be"));
            }
        }

        @Test
        @DisplayName("CT-NO-135: FILTER e SECURITY_SCHEMES_FILTER ';' ou em branco não têm filtro (L2638, L2648, L2652, L2782)")
        void emptyFiltersParseToFalse() {
            OpenAPINormalizer n = normalizer(emptyApi(), new HashMap<>());
            OpenAPINormalizer.Filter semicolon = n.createFilter(emptyApi(), ";");
            OpenAPINormalizer.Filter blank = n.createFilter(emptyApi(), "  ");
            OpenAPINormalizer.SecuritySchemesFilter security = n.createSecuritySchemesFilter(emptyApi(), ";");

            assertAll(
                    () -> assertFalse(semicolon.parse()),
                    () -> assertFalse(semicolon.hasFilter()),
                    () -> assertFalse(blank.parse()),
                    () -> assertFalse(security.parse()),
                    () -> assertFalse(security.hasFilter()));
        }

        @Test
        @DisplayName("CT-NO-136: Filter.logIfMatch(String, Operation, boolean) devolve o próprio resultado e só registra o que casou (L2787-L2790)")
        void legacyLogIfMatch() {
            Operation op = new Operation().operationId("getA");
            OpenAPINormalizer.Filter filter = normalizer(emptyApi(), new HashMap<>()).createFilter(emptyApi(), "tag:a");

            try (LogCapture log = new LogCapture(Level.INFO)) {
                boolean notMatched = filter.logIfMatch("tag", op, false);
                long afterNotMatched = log.count(Level.INFO, "operation `getA` marked as internal only");
                boolean matched = filter.logIfMatch("tag", op, true);
                long afterMatched = log.count(Level.INFO, "operation `getA` marked as internal only");

                assertAll(
                        () -> assertFalse(notMatched),
                        () -> assertEquals(0, afterNotMatched),
                        () -> assertTrue(matched),
                        () -> assertEquals(1, afterMatched));
            }
        }

        @Test
        @DisplayName("CT-NO-137: FILTER registra 'matches' só para quem casou e 'does not match' só para quem não casou (L2728, L2729, L2824)")
        void filterLogs() {
            OpenAPI api = apiForFilters();
            try (LogCapture log = new LogCapture(Level.INFO)) {
                normalizer(api, Map.of("FILTER", "operationId:getA")).normalize();

                assertAll(
                        () -> assertEquals(1, log.count(Level.INFO, "`getA` matches the operationId filter")),
                        () -> assertEquals(0, log.count(Level.INFO, "`postA` matches")),
                        () -> assertEquals(1, log.count(Level.INFO, "`postA` does not match any filter")),
                        () -> assertEquals(0, log.count(Level.INFO, "`getA` does not match any filter")));
            }
        }

        @Test
        @DisplayName("CT-NO-138: SECURITY_SCHEMES_FILTER registra a remoção só dos esquemas que não casaram (L2897)")
        void securityFilterLogs() {
            try (LogCapture log = new LogCapture(Level.INFO)) {
                normalizer(securityApi(), Map.of("SECURITY_SCHEMES_FILTER", "type:oauth2")).normalize();

                assertAll(
                        () -> assertEquals(1, log.count(Level.INFO, "Security scheme `basic` does not match any filter")),
                        () -> assertEquals(0, log.count(Level.INFO, "Security scheme `oauth` does not match any filter")));
            }
        }

        @Test
        @DisplayName("CT-NO-139: SECURITY_SCHEMES_FILTER inválido explica a sintaxe esperada na mensagem (L2867)")
        void securityFilterUsageMessage() {
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                    () -> normalizer(securityApi(), Map.of("SECURITY_SCHEMES_FILTER", "scope:read")).normalize());

            assertTrue(e.getMessage().startsWith("SECURITY_SCHEMES_FILTER rule must be in the form of `key:key1|key2|key3`"));
        }

        @Test
        @DisplayName("CT-NO-140: a simplificação de oneOf/anyOf de enums é registrada em DEBUG só quando acontece (L1809, L1816-L1818)")
        void enumSimplificationDebugLog() {
            OpenAPINormalizer n = normalizer(emptyApi(), new HashMap<>());
            ComposedSchema oneOfEnums = new ComposedSchema();
            oneOfEnums.addOneOfItem(stringEnum("A"));
            oneOfEnums.addOneOfItem(stringEnum("B"));
            ComposedSchema oneOfMixed = new ComposedSchema();
            oneOfMixed.addOneOfItem(stringEnum("A"));
            oneOfMixed.addOneOfItem(new IntegerSchema());
            ComposedSchema anyOfEnums = new ComposedSchema();
            anyOfEnums.addAnyOfItem(stringEnum("A"));
            anyOfEnums.addAnyOfItem(stringEnum("B"));
            ComposedSchema anyOfMixed = new ComposedSchema();
            anyOfMixed.addAnyOfItem(stringEnum("A"));
            anyOfMixed.addAnyOfItem(new IntegerSchema());

            try (LogCapture log = new LogCapture(Level.DEBUG)) {
                n.processSimplifyOneOfEnum(oneOfMixed);
                n.processSimplifyAnyOfEnum(anyOfMixed);
                long afterMixed = log.count(Level.DEBUG, "with enum sub-schemas to single enum");
                n.processSimplifyOneOfEnum(oneOfEnums);
                long afterOneOf = log.count(Level.DEBUG, "Simplified oneOf with enum sub-schemas");
                n.processSimplifyAnyOfEnum(anyOfEnums);
                long afterAnyOf = log.count(Level.DEBUG, "Simplified anyOf with enum sub-schemas");

                assertAll(
                        () -> assertEquals(0, afterMixed),
                        () -> assertEquals(1, afterOneOf),
                        () -> assertEquals(1, afterAnyOf));
            }
        }

        @Test
        @DisplayName("CT-NO-141: NORMALIZER_CLASS visível só para o context classloader é carregada por ele (L230)")
        void normalizerClassFromContextClassLoaderOnly(@TempDir Path dir) throws Exception {
            JavaCompiler javac = ToolProvider.getSystemJavaCompiler();
            assumeTrue(javac != null, "JDK sem compilador");
            Path source = dir.resolve("isolado/NormalizadorIsolado.java");
            Files.createDirectories(source.getParent());
            Files.writeString(source, "package isolado;\n"
                    + "public class NormalizadorIsolado extends org.openapitools.codegen.OpenAPINormalizer {\n"
                    + "    public NormalizadorIsolado(io.swagger.v3.oas.models.OpenAPI api, java.util.Map<String, String> rules) {\n"
                    + "        super(api, rules);\n"
                    + "    }\n"
                    + "}\n");
            String classpath = Stream.of(OpenAPINormalizer.class, OpenAPI.class, org.slf4j.Logger.class,
                            org.apache.commons.lang3.StringUtils.class)
                    .map(c -> {
                        try {
                            return java.nio.file.Paths.get(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toString();
                        } catch (java.net.URISyntaxException e) {
                            throw new IllegalStateException(e);
                        }
                    })
                    .collect(Collectors.joining(File.pathSeparator));
            assertEquals(0, javac.run(null, null, null, "-classpath", classpath, "-d", dir.toString(), source.toString()));

            Thread t = Thread.currentThread();
            ClassLoader original = t.getContextClassLoader();
            try (URLClassLoader isolated = new URLClassLoader(new URL[]{dir.toUri().toURL()},
                    OpenAPINormalizer.class.getClassLoader())) {
                t.setContextClassLoader(isolated);
                OpenAPINormalizer n = OpenAPINormalizer.createNormalizer(emptyApi(),
                        Map.of("NORMALIZER_CLASS", "isolado.NormalizadorIsolado"));
                assertEquals("isolado.NormalizadorIsolado", n.getClass().getName());
            } finally {
                t.setContextClassLoader(original);
            }
        }
    }

    @Nested
    @DisplayName("Rodada 4 - mutantes de estruturas, composições e cópia de metadados")
    @SuppressWarnings({"rawtypes", "unchecked"})
    class MutantesEstruturas {

        @Test
        @DisplayName("CT-NO-142: content, parâmetro e header recebem o schema devolvido pela normalização (L590, L638, L695)")
        void normalizedSchemaIsStored() {
            OpenAPINormalizer n = normalizer(emptyApi(), new HashMap<>());
            MediaType media = new MediaType().schema(oneOfSingle(new StringSchema()));
            Content content = new Content().addMediaType("application/json", media);
            Parameter parameter = new Parameter().name("p").in("query").schema(oneOfSingle(new IntegerSchema()));
            Header header = new Header().schema(oneOfSingle(new BooleanSchema()));
            Map<String, Header> headers = new LinkedHashMap<>(Map.of("X-H", header));

            n.normalizeContent(content);
            n.normalizeParameters(new ArrayList<>(List.of(parameter)));
            n.normalizeHeaders(headers);

            assertAll(
                    () -> assertTrue(media.getSchema() instanceof StringSchema),
                    () -> assertTrue(parameter.getSchema() instanceof IntegerSchema),
                    () -> assertTrue(header.getSchema() instanceof BooleanSchema));
        }

        @Test
        @DisplayName("CT-NO-143: SET_BEARER_AUTH_FOR_NAME apaga bearerFormat, openIdConnectUrl, extensões e $ref (L729-L733)")
        void bearerClearsEverything() {
            OpenAPI api = emptyApi();
            SecurityScheme s = new SecurityScheme().type(SecurityScheme.Type.OPENIDCONNECT)
                    .bearerFormat("JWT").openIdConnectUrl("https://id.example/.well-known");
            s.addExtension("x-a", 1);
            s.set$ref("#/components/securitySchemes/outro");
            api.getComponents().setSecuritySchemes(new LinkedHashMap<>(Map.of("token", s)));

            normalizer(api, Map.of("SET_BEARER_AUTH_FOR_NAME", "token")).normalize();

            assertAll(
                    () -> assertNull(s.getBearerFormat()),
                    () -> assertNull(s.getOpenIdConnectUrl()),
                    () -> assertNull(s.getExtensions()),
                    () -> assertNull(s.get$ref()));
        }

        @Test
        @DisplayName("CT-NO-144: resposta em components que nenhuma operação usa também é normalizada (L967)")
        void unreferencedComponentResponse() {
            OpenAPI api = emptyApi();
            BooleanSchema flag = boolEnum();
            api.getComponents().addResponses("Solta", new ApiResponse().description("ok")
                    .content(new Content().addMediaType("application/json", new MediaType().schema(flag))));

            normalizer(api, new HashMap<>()).normalizeComponentsResponses();

            assertNull(flag.getEnum());
        }

        @Test
        @DisplayName("CT-NO-145: normalizeSchema aplica o binário 3.1 e REMOVE_PROPERTIES_FROM_TYPE_OTHER_THAN_OBJECT (L1051, L1059)")
        void normalizeSchemaCallsEarlyRules() {
            JsonSchema binary = new JsonSchema();
            binary.setContentMediaType("application/octet-stream");
            Schema str = new Schema<>().type("string");
            str.addProperty("x", new StringSchema());

            normalizer(emptyApi(), Map.of("NORMALIZE_31SPEC", "true")).normalizeSchema(binary, visited());
            normalizer(emptyApi(), Map.of("REMOVE_PROPERTIES_FROM_TYPE_OTHER_THAN_OBJECT", "true")).normalizeSchema(str, visited());

            assertAll(
                    () -> assertEquals("binary", binary.getFormat()),
                    () -> assertNull(str.getProperties()));
        }

        @Test
        @DisplayName("CT-NO-146: composto allOf + oneOf sem propriedades devolve o próprio schema normalizado (L1115)")
        void allOfPlusOneOf() {
            Schema s = new ComposedSchema();
            BooleanSchema flag = boolEnum();
            s.addAllOfItem(flag);
            s.addOneOfItem(new StringSchema());
            s.addOneOfItem(new IntegerSchema());

            Schema out = normalizer(emptyApi(), new HashMap<>()).normalizeSchema(s, visited());

            assertAll(
                    () -> assertSame(s, out),
                    () -> assertNull(flag.getEnum()));
        }

        @Test
        @DisplayName("CT-NO-147: composto anyOf + properties normaliza os itens do anyOf; ComposedSchema só com properties normaliza as propriedades (L1122, L1126, L1127)")
        void composedAnyOfAndPropertiesOnly() {
            Schema anyOf = new ComposedSchema();
            BooleanSchema item = boolEnum();
            anyOf.addAnyOfItem(item);
            anyOf.addAnyOfItem(new StringSchema());
            anyOf.addProperty("id", new StringSchema());
            Schema onlyProps = new ComposedSchema();
            BooleanSchema prop = boolEnum();
            onlyProps.addProperty("flag", prop);
            OpenAPINormalizer n = normalizer(emptyApi(), new HashMap<>());

            n.normalizeSchema(anyOf, visited());
            n.normalizeSchema(onlyProps, visited());

            assertAll(
                    () -> assertNull(item.getEnum()),
                    () -> assertNull(prop.getEnum()));
        }

        @Test
        @DisplayName("CT-NO-148: $ref não entra no conjunto de visitados (L1234)")
        void refIsNotMarkedVisited() {
            Map<String, Schema> schemas = new LinkedHashMap<>();
            schemas.put("Pet", new ObjectSchema());
            Set<Schema> v = visited();

            normalizer(apiWithSchemas(schemas), new HashMap<>()).normalizeSchema(ref("Pet"), v);

            assertTrue(v.isEmpty());
        }

        @Test
        @DisplayName("CT-NO-161: skipNormalization pula schema nulo e normalizeSchema(null) devolve null (L1229)")
        void nullSchemaIsSkipped() {
            OpenAPINormalizer n = normalizer(emptyApi(), new HashMap<>());
            Set<Schema> v = visited();

            assertAll(
                    () -> assertTrue(n.skipNormalization(null, v)),
                    () -> assertNull(n.normalizeSchema(null, v)),
                    () -> assertTrue(v.isEmpty()));
        }

        @Test
        @DisplayName("CT-NO-149: allOf normalizado por normalizeSchema aplica REF_AS_PARENT_IN_ALLOF (L1404)")
        void allOfAppliesRefAsParent() {
            Map<String, Schema> schemas = new LinkedHashMap<>();
            schemas.put("Parent", new ObjectSchema());
            Schema child = new Schema<>();
            child.addAllOfItem(ref("Parent"));
            child.addAllOfItem(new ObjectSchema().description("extra"));

            normalizer(apiWithSchemas(schemas), Map.of("REF_AS_PARENT_IN_ALLOF", "true")).normalizeSchema(child, visited());

            assertEquals(true, schemas.get("Parent").getExtensions().get("x-parent"));
        }

        @Test
        @DisplayName("CT-NO-150: oneOf com $ref repetido é deduplicado e os itens do oneOf são normalizados (L1432, L1441)")
        void oneOfDedupAndItems() {
            Map<String, Schema> schemas = new LinkedHashMap<>();
            schemas.put("A", new ObjectSchema());
            schemas.put("B", new ObjectSchema());
            Schema dup = new ComposedSchema();
            dup.addOneOfItem(ref("A"));
            dup.addOneOfItem(ref("A"));
            dup.addOneOfItem(ref("B"));
            Schema items = new ComposedSchema();
            BooleanSchema flag = boolEnum();
            items.addOneOfItem(flag);
            items.addOneOfItem(new StringSchema());
            OpenAPINormalizer n = normalizer(apiWithSchemas(schemas), new HashMap<>());

            n.normalizeSchema(dup, visited());
            n.normalizeSchema(items, visited());

            assertAll(
                    () -> assertEquals(2, dup.getOneOf().size()),
                    () -> assertNull(flag.getEnum()));
        }

        @Test
        @DisplayName("CT-NO-151: anyOf de enums vira o enum fundido; anyOf misto tem os itens normalizados (L1468, L1471)")
        void anyOfEnumsAndItems() {
            Schema enums = new ComposedSchema();
            enums.addAnyOfItem(stringEnum("A"));
            enums.addAnyOfItem(stringEnum("B"));
            Schema mixed = new ComposedSchema();
            BooleanSchema flag = boolEnum();
            mixed.addAnyOfItem(flag);
            mixed.addAnyOfItem(new StringSchema());
            OpenAPINormalizer n = normalizer(emptyApi(), new HashMap<>());

            Schema out = n.normalizeSchema(enums, visited());
            n.normalizeSchema(mixed, visited());

            assertAll(
                    () -> assertNotNull(out),
                    () -> assertEquals(List.of("A", "B"), out.getEnum()),
                    () -> assertNull(flag.getEnum()));
        }

        @Test
        @DisplayName("CT-NO-152: SIMPLIFY_ONEOF_ANYOF_ENUM=false mantém o anyOf de enums; anyOf nulo ou vazio é devolvido intacto (L1760, L1764)")
        void anyOfEnumRuleGuards() {
            Schema enums = new ComposedSchema();
            enums.addAnyOfItem(stringEnum("A"));
            enums.addAnyOfItem(stringEnum("B"));
            Schema noAnyOf = new ObjectSchema();
            Schema emptyAnyOf = new ComposedSchema();
            emptyAnyOf.setAnyOf(new ArrayList<>());
            OpenAPINormalizer on = normalizer(emptyApi(), new HashMap<>());

            normalizer(emptyApi(), Map.of("SIMPLIFY_ONEOF_ANYOF_ENUM", "false")).processSimplifyAnyOfEnum(enums);

            assertAll(
                    () -> assertEquals(2, enums.getAnyOf().size()),
                    () -> assertSame(noAnyOf, assertDoesNotThrow(() -> on.processSimplifyAnyOfEnum(noAnyOf))),
                    () -> assertNotNull(on.processSimplifyAnyOfEnum(emptyAnyOf).getAnyOf()));
        }

        @ParameterizedTest(name = "CT-NO-153: anyOf de enums com {0} não é fundido (L1767)")
        @CsvSource({"oneOf", "allOf", "not"})
        void anyOfEnumWithOtherComposition(String other) {
            Schema s = new ComposedSchema();
            s.addAnyOfItem(stringEnum("A"));
            s.addAnyOfItem(stringEnum("B"));
            switch (other) {
                case "oneOf":
                    s.addOneOfItem(new StringSchema());
                    break;
                case "allOf":
                    s.addAllOfItem(new StringSchema());
                    break;
                default:
                    s.setNot(new IntegerSchema());
            }

            Schema out = normalizer(emptyApi(), new HashMap<>()).processSimplifyAnyOfEnum(s);

            assertAll(
                    () -> assertNotNull(out.getAnyOf()),
                    () -> assertNull(out.getEnum()));
        }

        private void fillMetadata(Schema s) {
            s.setDescription("d");
            s.setNullable(true);
            s.addExtension("x-a", 1);
            s.setTitle("t");
            s.setExample("e");
            s.setExamples(new ArrayList<>(List.of("e1")));
            s.setDefault("padrao");
            s.setDeprecated(true);
        }

        private void assertMetadata(Schema s) {
            assertAll(
                    () -> assertEquals("d", s.getDescription()),
                    () -> assertTrue(s.getNullable()),
                    () -> assertEquals(1, s.getExtensions().get("x-a")),
                    () -> assertEquals("t", s.getTitle()),
                    () -> assertEquals("e", s.getExample()),
                    () -> assertEquals(List.of("e1"), s.getExamples()),
                    () -> assertEquals("padrao", s.getDefault()),
                    () -> assertTrue(s.getDeprecated()));
        }

        private ComposedSchema sixTypes(boolean oneOf) {
            ComposedSchema c = new ComposedSchema();
            for (Schema s : List.of(new StringSchema(), new IntegerSchema(), new NumberSchema(), new BooleanSchema(),
                    new ArraySchema().items(new StringSchema()), new ObjectSchema())) {
                if (oneOf) {
                    c.addOneOfItem(s);
                } else {
                    c.addAnyOfItem(s);
                }
            }
            fillMetadata(c);
            return c;
        }

        @Test
        @DisplayName("CT-NO-154: oneOf e anyOf de 6 tipos viram any type com todos os metadados copiados (L1851-L1858, L2256-L2262)")
        void anyTypeKeepsMetadata() {
            OpenAPINormalizer n = normalizer(emptyApi(), new HashMap<>());

            Schema fromOneOf = n.processSimplifyOneOf(sixTypes(true));
            Schema fromAnyOf = n.processSimplifyAnyOf(sixTypes(false));

            assertAll(
                    () -> assertNull(fromOneOf.getOneOf()),
                    () -> assertMetadata(fromOneOf),
                    () -> assertNull(fromAnyOf.getAnyOf()),
                    () -> assertMetadata(fromAnyOf));
        }

        @Test
        @DisplayName("CT-NO-155: setNullable devolve o próprio schema quando nullable já está definido (L2202)")
        void setNullableReturnsSchema() {
            Schema s = new StringSchema().nullable(false);

            assertSame(s, normalizer(emptyApi(), new HashMap<>()).setNullable(s));
        }

        @Test
        @DisplayName("CT-NO-156: REFACTOR_ALLOF_WITH_PROPERTIES_ONLY move todos os campos para o novo item do allOf (L2333-L2351)")
        void refactorAllOfMovesAllFields() {
            Schema s = new Schema<>();
            s.addAllOfItem(ref("Base"));
            s.addProperty("id", new StringSchema());
            s.setRequired(new ArrayList<>(List.of("id")));
            s.setAdditionalProperties(false);
            s.setNullable(true);
            s.setDescription("d");
            s.setDeprecated(true);
            s.setExample("e");
            s.setExamples(new ArrayList<>(List.of("e1")));
            s.setTitle("t");

            normalizer(emptyApi(), new HashMap<>()).processRefactorAllOfWithPropertiesOnly(s);

            Schema moved = (Schema) s.getAllOf().get(s.getAllOf().size() - 1);
            assertAll(
                    () -> assertEquals(List.of("id"), moved.getRequired()),
                    () -> assertEquals(false, moved.getAdditionalProperties()),
                    () -> assertTrue(moved.getNullable()),
                    () -> assertTrue(moved.getDeprecated()),
                    () -> assertEquals("e", moved.getExample()),
                    () -> assertEquals(List.of("e1"), moved.getExamples()),
                    () -> assertEquals("t", moved.getTitle()),
                    () -> assertNull(s.getRequired()),
                    () -> assertNull(s.getAdditionalProperties()),
                    () -> assertNull(s.getNullable()),
                    () -> assertNull(s.getDeprecated()),
                    () -> assertNull(s.getExample()),
                    () -> assertNull(s.getExamples()),
                    () -> assertNull(s.getTitle()));
        }

        @Test
        @DisplayName("CT-NO-157: array 3.1 convertido mantém default, title, extensões, xml, deprecated, readOnly e writeOnly (L2446-L2462)")
        void arrayKeepsAllMetadata() {
            JsonSchema s = json31("array");
            s.setDefault(List.of("a"));
            s.setTitle("lista");
            s.addExtension("x-a", 1);
            s.setXml(new XML().name("itens"));
            s.setDeprecated(true);
            s.setReadOnly(true);
            s.setWriteOnly(false);

            Schema out = normalizer(emptyApi(), Map.of("NORMALIZE_31SPEC", "true")).processNormalize31Spec(s, visited());

            assertAll(
                    () -> assertEquals(List.of("a"), out.getDefault()),
                    () -> assertEquals("lista", out.getTitle()),
                    () -> assertEquals(1, out.getExtensions().get("x-a")),
                    () -> assertEquals("itens", out.getXml().getName()),
                    () -> assertTrue(out.getDeprecated()),
                    () -> assertTrue(out.getReadOnly()),
                    () -> assertFalse(out.getWriteOnly()));
        }

        @Test
        @DisplayName("CT-NO-158: binário 3.1 grava type string quando há types e types {string} quando não há (L2528, L2529)")
        void binaryTypeIsWritten() {
            JsonSchema withTypes = json31("string");
            withTypes.setContentMediaType("application/octet-stream");
            JsonSchema withoutTypes = new JsonSchema();
            withoutTypes.setContentMediaType("application/octet-stream");
            OpenAPINormalizer n = normalizer(emptyApi(), Map.of("NORMALIZE_31SPEC", "true"));

            n.normalizeBinaryContentSchema31(withTypes);
            n.normalizeBinaryContentSchema31(withoutTypes);

            assertAll(
                    () -> assertEquals("string", withTypes.getType()),
                    () -> assertEquals(Set.of("string"), withoutTypes.getTypes()));
        }

        @Test
        @DisplayName("CT-NO-159: exclusiveMinimum/Maximum igual ao limite com escala diferente não troca o valor (L2593, L2611)")
        void exclusiveBoundsKeepScale() {
            JsonSchema min = json31("number");
            min.setExclusiveMinimumValue(new BigDecimal("5.0"));
            min.setMinimum(new BigDecimal("5"));
            JsonSchema max = json31("number");
            max.setExclusiveMaximumValue(new BigDecimal("10.0"));
            max.setMaximum(new BigDecimal("10"));
            OpenAPINormalizer n = normalizer(emptyApi(), Map.of("NORMALIZE_31SPEC", "true"));

            n.processNormalize31Spec(min, visited());
            n.processNormalize31Spec(max, visited());

            assertAll(
                    () -> assertEquals(new BigDecimal("5"), min.getMinimum()),
                    () -> assertTrue(min.getExclusiveMinimum()),
                    () -> assertEquals(new BigDecimal("10"), max.getMaximum()),
                    () -> assertTrue(max.getExclusiveMaximum()));
        }

        @Test
        @DisplayName("CT-NO-160: o mesmo sub-schema repetido no allOf do filho não conta como referência ao pai (L2132)")
        void repeatedInstanceIsNotParentReference() {
            Map<String, Schema> schemas = new LinkedHashMap<>();
            Schema parent = new ObjectSchema();
            parent.setDiscriminator(new Discriminator().propertyName("t").mapping("c", "#/components/schemas/C"));
            schemas.put("Parent", parent);
            Schema shared = new ObjectSchema().description("compartilhado");
            Schema c = new Schema<>();
            c.addAllOfItem(shared);
            c.addAllOfItem(shared);
            schemas.put("C", c);

            normalizer(apiWithSchemas(schemas), Map.of("REPLACE_ONE_OF_BY_DISCRIMINATOR_MAPPING", "true"))
                    .ensureInheritanceForDiscriminatorMappings(parent, "Parent");

            assertEquals("#/components/schemas/Parent", ((Schema) c.getAllOf().get(c.getAllOf().size() - 1)).get$ref());
        }
    }
}
