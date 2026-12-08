package org.openapitools.codegen.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.callbacks.Callback;
import io.swagger.v3.oas.models.examples.Example;
import io.swagger.v3.oas.models.headers.Header;
import io.swagger.v3.oas.models.links.Link;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.parameters.PathParameter;
import io.swagger.v3.oas.models.parameters.QueryParameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.openapitools.codegen.config.MergedSpecBuilder.MergeConflictStrategy;
import org.openapitools.codegen.config.MergedSpecBuilder.MergeMode;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes unitários para {@link MergedSpecBuilder}.
 * <p>
 * Os casos CT-MSB-01 a CT-MSB-28 cobrem as regras de oráculo R01 a R14 do plano de testes
 * da disciplina COS482 - Qualidade de Software (Entrega 1). Os casos CT-MSB-29 a CT-MSB-41
 * (cobertura de desvios) e CT-MSB-42 a CT-MSB-51 (mutantes sobreviventes) foram adicionados na Entrega 2.
 */
public class MergedSpecBuilderJUnitTest {

    // ---------------------------------------------------------------- helpers

    private static final List<Server> NO_SERVERS = Collections.emptyList();

    /** Casos CT-MSB-08 a CT-MSB-11 (R04/R06): combinações de versão que devem ser rejeitadas. */
    static Stream<Arguments> invalidVersionCombinations() {
        return Stream.of(
                Arguments.of("CT-MSB-08: versão com caracteres não numéricos é rejeitada",
                        new String[]{"3.0.3", "3.x.3"}, "Malformed OpenAPI version '3.x.3'"),
                Arguments.of("CT-MSB-09: versão com zero à esquerda é rejeitada",
                        new String[]{"3.01.0"}, "Malformed OpenAPI version"),
                Arguments.of("CT-MSB-10: mistura de 3.0.x e 3.1.x é rejeitada",
                        new String[]{"3.0.3", "3.1.0"}, "incompatible OpenAPI versions"),
                Arguments.of("CT-MSB-11: mistura de especificação versionada e sem versão é rejeitada",
                        new String[]{"3.0.3", null}, "The 'openapi' field is required"));
    }

    private static OpenAPI emptySpec(String version) {
        OpenAPI spec = new OpenAPI();
        spec.openapi(version);
        spec.info(new Info().title("Test Spec").version("1.0.0").description("Spec for unit testing"));
        spec.paths(new Paths());
        spec.components(new Components());
        return spec;
    }

    private static Operation op(String operationId) {
        return new Operation()
                .operationId(operationId)
                .responses(new ApiResponses().addApiResponse("200", new ApiResponse().description("OK")));
    }

    private static PathItem pathItem(PathItem.HttpMethod method, Operation operation) {
        PathItem item = new PathItem();
        item.operation(method, operation);
        return item;
    }

    private static MergedSpecBuilder builder(MergeMode mode, MergeConflictStrategy strategy) {
        return new MergedSpecBuilder(Collections.emptyList(), "target/test-output", "_merged_spec")
                .withMergeMode(mode)
                .withConflictStrategy(strategy);
    }

    private static Path writeSpecFile(Path dir, String fileName, String content) throws IOException {
        Path file = dir.resolve(fileName);
        Files.write(file, content.getBytes(StandardCharsets.UTF_8));
        return file;
    }

    // ------------------------------------------------- R01: validação de entradas

    @Nested
    @DisplayName("R01 - Validação de entradas e diretórios")
    class InputValidation {

        @Test
        @DisplayName("CT-MSB-01: lista vazia de arquivos de especificação lança RuntimeException")
        void emptyInputFileListThrowsException(@TempDir Path tempDir) {
            MergedSpecBuilder builder = new MergedSpecBuilder(Collections.emptyList(), tempDir.toString(), "_merged");
            RuntimeException ex = assertThrows(RuntimeException.class, builder::buildMergedSpec);
            assertTrue(ex.getMessage().contains("inputSpecFiles list is empty"),
                    "Mensagem esperada deve informar lista vazia: " + ex.getMessage());
        }

        @Test
        @DisplayName("CT-MSB-02: diretório de especificações vazio lança RuntimeException")
        void emptyDirectoryThrowsException(@TempDir Path tempDir) {
            MergedSpecBuilder builder = new MergedSpecBuilder(tempDir.toString(), "_merged");
            RuntimeException ex = assertThrows(RuntimeException.class, builder::buildMergedSpec);
            assertTrue(ex.getMessage().contains("Spec directory doesn't contain any specification"),
                    "Mensagem esperada deve indicar ausência de especificações: " + ex.getMessage());
        }

        @Test
        @DisplayName("CT-MSB-03: diretório contendo apenas extensões não suportadas lança RuntimeException")
        void directoryWithUnsupportedExtensionsIgnored(@TempDir Path tempDir) throws IOException {
            writeSpecFile(tempDir, "notes.txt", "Texto irrelevante");
            writeSpecFile(tempDir, "schema.xml", "<xml>schema</xml>");

            MergedSpecBuilder builder = new MergedSpecBuilder(tempDir.toString(), "_merged");
            RuntimeException ex = assertThrows(RuntimeException.class, builder::buildMergedSpec);
            assertTrue(ex.getMessage().contains("Spec directory doesn't contain any specification"),
                    "Extensões não suportadas devem ser ignoradas: " + ex.getMessage());
        }
    }

    // ------------------------------------------------- R02, R03: Modos REF e DEEP

    @Nested
    @DisplayName("R02/R03 - Modos de fusão REF e DEEP")
    class MergeModes {

        @Test
        @DisplayName("CT-MSB-04: MergeMode.REF gera especificação leve com $ref relativo aos arquivos originais")
        void refModeGeneratesRelativeRefs(@TempDir Path tempDir) throws IOException {
            String yaml1 = "openapi: 3.0.3\n"
                    + "info:\n  title: Spec 1\n  version: 1.0.0\n"
                    + "paths:\n  /users:\n    get:\n      responses:\n        '200':\n          description: ok\n";
            String yaml2 = "openapi: 3.0.3\n"
                    + "info:\n  title: Spec 2\n  version: 1.0.0\n"
                    + "paths:\n  /orders:\n    get:\n      responses:\n        '200':\n          description: ok\n";

            writeSpecFile(tempDir, "spec1.yaml", yaml1);
            writeSpecFile(tempDir, "spec2.yaml", yaml2);

            MergedSpecBuilder builder = new MergedSpecBuilder(tempDir.toString(), "_merged_ref")
                    .withMergeMode(MergeMode.REF);

            String mergedPath = builder.buildMergedSpec();
            File mergedFile = new File(mergedPath);
            assertTrue(mergedFile.exists(), "Arquivo mesclado deve existir");

            String content = Files.readString(mergedFile.toPath());
            assertTrue(content.contains("$ref"), "Modo REF deve conter referências $ref");
            assertTrue(content.contains("spec1.yaml") && content.contains("spec2.yaml"),
                    "Modo REF deve referenciar os arquivos originais");
        }

        @Test
        @DisplayName("CT-MSB-05: MergeMode.REF inclui cabeçalho info e agrega servidores declarados")
        void refModeIncludesInfoAndServers(@TempDir Path tempDir) throws IOException {
            String yaml = "openapi: 3.0.3\n"
                    + "info:\n  title: Service A\n  version: 1.0.0\n"
                    + "servers:\n  - url: https://api.service-a.com\n"
                    + "paths:\n  /ping:\n    get:\n      responses:\n        '200':\n          description: ok\n";
            writeSpecFile(tempDir, "api.yaml", yaml);

            MergedSpecBuilder builder = new MergedSpecBuilder(tempDir.toString(), "_merged_info",
                    "Custom Title", "Custom Description", "2.5.0", null)
                    .withMergeMode(MergeMode.REF);

            String mergedPath = builder.buildMergedSpec();
            String content = Files.readString(Path.of(mergedPath));

            assertTrue(content.contains("Custom Title"), "Título customizado deve estar presente");
            assertTrue(content.contains("2.5.0"), "Versão customizada deve estar presente");
            assertTrue(content.contains("https://api.service-a.com"), "Servidor declarado deve ser preservado");
        }

        @Test
        @DisplayName("CT-MSB-06: MergeMode.DEEP inlines caminhos e componentes sem referências externas")
        void deepModeInlinesPathsAndComponents(@TempDir Path tempDir) throws IOException {
            String yaml1 = "openapi: 3.0.3\n"
                    + "info:\n  title: Users API\n  version: 1.0.0\n"
                    + "paths:\n  /users:\n    get:\n      responses:\n        '200':\n          description: ok\n"
                    + "components:\n  schemas:\n    User:\n      type: object\n      properties:\n        id:\n          type: integer\n";
            String yaml2 = "openapi: 3.0.3\n"
                    + "info:\n  title: Products API\n  version: 1.0.0\n"
                    + "paths:\n  /products:\n    get:\n      responses:\n        '200':\n          description: ok\n"
                    + "components:\n  schemas:\n    Product:\n      type: object\n      properties:\n        sku:\n          type: string\n";

            writeSpecFile(tempDir, "users.yaml", yaml1);
            writeSpecFile(tempDir, "products.yaml", yaml2);

            MergedSpecBuilder builder = new MergedSpecBuilder(tempDir.toString(), "_merged_deep")
                    .withMergeMode(MergeMode.DEEP);

            String mergedPath = builder.buildMergedSpec();
            File mergedFile = new File(mergedPath);
            assertTrue(mergedFile.exists());

            String content = Files.readString(mergedFile.toPath());
            assertFalse(content.contains("./users.yaml"), "Modo DEEP não deve conter caminhos externos relativos");
            assertTrue(content.contains("/users") && content.contains("/products"), "Ambos os paths devem estar inlined");
            assertTrue(content.contains("User") && content.contains("Product"), "Ambos os schemas devem estar inlined");
        }

        @Test
        @DisplayName("CT-MSB-07: MergeMode.DEEP detecta formato JSON quando primeiro arquivo é .json")
        void deepModeGeneratesJsonWhenFirstFileIsJson(@TempDir Path tempDir) throws IOException {
            String json1 = "{\n"
                    + "  \"openapi\": \"3.0.3\",\n"
                    + "  \"info\": { \"title\": \"API JSON\", \"version\": \"1.0.0\" },\n"
                    + "  \"paths\": { \"/test\": { \"get\": { \"responses\": { \"200\": { \"description\": \"ok\" } } } } }\n"
                    + "}";
            Path file1 = writeSpecFile(tempDir, "first.json", json1);

            MergedSpecBuilder builder = new MergedSpecBuilder(List.of(file1.toString()), tempDir.toString(), "_merged_json")
                    .withMergeMode(MergeMode.DEEP);

            String mergedPath = builder.buildMergedSpec();
            assertTrue(mergedPath.endsWith(".json"), "Nome do arquivo gerado deve ter extensão .json");

            // Verifica se é JSON sintaticamente válido
            ObjectMapper mapper = new ObjectMapper();
            assertDoesNotThrow(() -> mapper.readTree(new File(mergedPath)));
        }
    }

    // ------------------------------------------------- R04, R05, R06: Versões OpenAPI

    @Nested
    @DisplayName("R04/R05/R06 - Resolução e validação de versão OpenAPI")
    class VersionResolution {

        @ParameterizedTest(name = "{0}")
        @MethodSource("org.openapitools.codegen.config.MergedSpecBuilderJUnitTest#invalidVersionCombinations")
        @DisplayName("CT-MSB-08 a CT-MSB-11: combinações de versão inválidas lançam exceção com mensagem específica")
        void invalidVersionCombinationsRejected(String caseName, String[] versions, String expectedMessage) {
            List<OpenAPI> specs = new ArrayList<>();
            for (String version : versions) {
                specs.add(emptySpec(version));
            }
            MergedSpecBuilder builder = builder(MergeMode.DEEP, MergeConflictStrategy.WARN);

            RuntimeException ex = assertThrows(RuntimeException.class,
                    () -> builder.mergeSpecs(specs, NO_SERVERS));
            assertTrue(ex.getMessage().contains(expectedMessage),
                    caseName + " — mensagem inesperada: " + ex.getMessage());
        }

        @Test
        @DisplayName("CT-MSB-12: Especificações compatíveis adotam a maior versão de patch encontrada")
        void highestPatchVersionAdopted() {
            OpenAPI spec1 = emptySpec("3.0.1");
            OpenAPI spec2 = emptySpec("3.0.3");
            OpenAPI spec3 = emptySpec("3.0.2");

            MergedSpecBuilder builder = builder(MergeMode.DEEP, MergeConflictStrategy.WARN);
            OpenAPI merged = builder.mergeSpecs(List.of(spec1, spec2, spec3), Collections.emptyList());

            assertEquals("3.0.3", merged.getOpenapi(), "Deve adotar o maior patch disponível (3.0.3)");
        }

        @Test
        @DisplayName("CT-MSB-13: Quando todas as especificações possuem versão nula, assume o padrão 3.0.3")
        void allUnversionedDefaultsTo303() {
            OpenAPI spec1 = emptySpec(null);
            OpenAPI spec2 = emptySpec(null);

            MergedSpecBuilder builder = builder(MergeMode.DEEP, MergeConflictStrategy.WARN);
            OpenAPI merged = builder.mergeSpecs(List.of(spec1, spec2), Collections.emptyList());

            assertEquals("3.0.3", merged.getOpenapi(), "Padrão deve ser 3.0.3 quando todas forem nulas");
        }
    }

    // ------------------------------------------------- R07, R08: Fusão de Rotas e Métodos HTTP

    @Nested
    @DisplayName("R07/R08 - Fusão de rotas e métodos HTTP")
    class PathAndMethodMerging {

        @Test
        @DisplayName("CT-MSB-14: Métodos HTTP distintos na mesma URL são combinados no mesmo PathItem")
        void distinctHttpMethodsOnSamePathCombined() {
            OpenAPI spec1 = emptySpec("3.0.3");
            spec1.getPaths().addPathItem("/users", pathItem(PathItem.HttpMethod.GET, op("getUsers")));

            OpenAPI spec2 = emptySpec("3.0.3");
            spec2.getPaths().addPathItem("/users", pathItem(PathItem.HttpMethod.POST, op("createUser")));

            MergedSpecBuilder builder = builder(MergeMode.DEEP, MergeConflictStrategy.WARN);
            OpenAPI merged = builder.mergeSpecs(List.of(spec1, spec2), Collections.emptyList());

            PathItem mergedPath = merged.getPaths().get("/users");
            assertNotNull(mergedPath);
            assertNotNull(mergedPath.getGet(), "Método GET deve estar presente");
            assertNotNull(mergedPath.getPost(), "Método POST deve estar presente");
            assertEquals("getUsers", mergedPath.getGet().getOperationId());
            assertEquals("createUser", mergedPath.getPost().getOperationId());
        }

        @Test
        @DisplayName("CT-MSB-15: Rotas completamente distintas são todas preservadas no documento mesclado")
        void distinctPathsPreserved() {
            OpenAPI spec1 = emptySpec("3.0.3");
            spec1.getPaths().addPathItem("/users", pathItem(PathItem.HttpMethod.GET, op("getUsers")));

            OpenAPI spec2 = emptySpec("3.0.3");
            spec2.getPaths().addPathItem("/orders", pathItem(PathItem.HttpMethod.GET, op("getOrders")));

            MergedSpecBuilder builder = builder(MergeMode.DEEP, MergeConflictStrategy.WARN);
            OpenAPI merged = builder.mergeSpecs(List.of(spec1, spec2), Collections.emptyList());

            assertEquals(2, merged.getPaths().size());
            assertTrue(merged.getPaths().containsKey("/users"));
            assertTrue(merged.getPaths().containsKey("/orders"));
        }

        @Test
        @DisplayName("CT-MSB-16: Mesmo método HTTP na mesma rota com WARN mantém a primeira operação")
        void duplicateHttpMethodWithWarnKeepsFirst() {
            OpenAPI spec1 = emptySpec("3.0.3");
            spec1.getPaths().addPathItem("/users", pathItem(PathItem.HttpMethod.GET, op("getUsersV1")));

            OpenAPI spec2 = emptySpec("3.0.3");
            spec2.getPaths().addPathItem("/users", pathItem(PathItem.HttpMethod.GET, op("getUsersV2")));

            MergedSpecBuilder builder = builder(MergeMode.DEEP, MergeConflictStrategy.WARN);
            OpenAPI merged = builder.mergeSpecs(List.of(spec1, spec2), Collections.emptyList());

            PathItem mergedPath = merged.getPaths().get("/users");
            assertEquals("getUsersV1", mergedPath.getGet().getOperationId(),
                    "Em caso de conflito sob WARN, a primeira definição deve prevalecer");
        }

        @Test
        @DisplayName("CT-MSB-17: Mesmo método HTTP na mesma rota com FAIL lança RuntimeException")
        void duplicateHttpMethodWithFailThrowsException() {
            OpenAPI spec1 = emptySpec("3.0.3");
            spec1.getPaths().addPathItem("/users", pathItem(PathItem.HttpMethod.GET, op("getUsersV1")));

            OpenAPI spec2 = emptySpec("3.0.3");
            spec2.getPaths().addPathItem("/users", pathItem(PathItem.HttpMethod.GET, op("getUsersV2")));

            MergedSpecBuilder builder = builder(MergeMode.DEEP, MergeConflictStrategy.FAIL);
            List<OpenAPI> specs = List.of(spec1, spec2);
            RuntimeException ex = assertThrows(RuntimeException.class,
                    () -> builder.mergeSpecs(specs, NO_SERVERS));
            assertTrue(ex.getMessage().contains("Path+method conflict during spec merge"),
                    "Sob FAIL deve abortar informando conflito de método e path: " + ex.getMessage());
        }
    }

    // ------------------------------------------------- R09: Conflito de operationId

    @Nested
    @DisplayName("R09 - Resolução de conflitos de operationId")
    class OperationIdConflict {

        @Test
        @DisplayName("CT-MSB-18: operationId duplicado sob WARN é renomeado com sufixo _2")
        void duplicateOperationIdRenamedWithSuffix2UnderWarn() {
            OpenAPI spec1 = emptySpec("3.0.3");
            spec1.getPaths().addPathItem("/users", pathItem(PathItem.HttpMethod.GET, op("findItem")));

            OpenAPI spec2 = emptySpec("3.0.3");
            spec2.getPaths().addPathItem("/orders", pathItem(PathItem.HttpMethod.GET, op("findItem")));

            MergedSpecBuilder builder = builder(MergeMode.DEEP, MergeConflictStrategy.WARN);
            OpenAPI merged = builder.mergeSpecs(List.of(spec1, spec2), Collections.emptyList());

            Operation op1 = merged.getPaths().get("/users").getGet();
            Operation op2 = merged.getPaths().get("/orders").getGet();

            assertEquals("findItem", op1.getOperationId(), "Primeira operação deve manter seu ID original");
            assertEquals("findItem_2", op2.getOperationId(), "Segunda operação deve receber o sufixo _2");
        }

        @Test
        @DisplayName("CT-MSB-19: Três operações com mesmo operationId sob WARN são renomeadas para _2 e _3")
        void multipleOperationIdCollisionsIncrementSuffix() {
            OpenAPI spec1 = emptySpec("3.0.3");
            spec1.getPaths().addPathItem("/p1", pathItem(PathItem.HttpMethod.GET, op("search")));

            OpenAPI spec2 = emptySpec("3.0.3");
            spec2.getPaths().addPathItem("/p2", pathItem(PathItem.HttpMethod.GET, op("search")));

            OpenAPI spec3 = emptySpec("3.0.3");
            spec3.getPaths().addPathItem("/p3", pathItem(PathItem.HttpMethod.GET, op("search")));

            MergedSpecBuilder builder = builder(MergeMode.DEEP, MergeConflictStrategy.WARN);
            OpenAPI merged = builder.mergeSpecs(List.of(spec1, spec2, spec3), Collections.emptyList());

            assertEquals("search", merged.getPaths().get("/p1").getGet().getOperationId());
            assertEquals("search_2", merged.getPaths().get("/p2").getGet().getOperationId());
            assertEquals("search_3", merged.getPaths().get("/p3").getGet().getOperationId());
        }

        @Test
        @DisplayName("CT-MSB-20: operationId duplicado sob FAIL lança RuntimeException")
        void duplicateOperationIdThrowsUnderFail() {
            OpenAPI spec1 = emptySpec("3.0.3");
            spec1.getPaths().addPathItem("/users", pathItem(PathItem.HttpMethod.GET, op("getItem")));

            OpenAPI spec2 = emptySpec("3.0.3");
            spec2.getPaths().addPathItem("/products", pathItem(PathItem.HttpMethod.GET, op("getItem")));

            MergedSpecBuilder builder = builder(MergeMode.DEEP, MergeConflictStrategy.FAIL);
            List<OpenAPI> specs = List.of(spec1, spec2);
            RuntimeException ex = assertThrows(RuntimeException.class,
                    () -> builder.mergeSpecs(specs, NO_SERVERS));
            assertTrue(ex.getMessage().contains("operationId conflict during spec merge"),
                    "Deve abortar acusando colisão de operationId: " + ex.getMessage());
        }
    }

    // ------------------------------------------------- R10, R11: Fusão de Componentes

    @Nested
    @DisplayName("R10/R11 - Fusão e conflitos de componentes")
    class ComponentMerging {

        @Test
        @DisplayName("CT-MSB-21: Componentes com mesmo nome e estrutura idêntica são silenciosamente deduplicados")
        void identicalComponentsSilentlyDeduplicated() {
            Schema<?> schema1 = new ObjectSchema().addProperty("id", new StringSchema());
            Schema<?> schema2 = new ObjectSchema().addProperty("id", new StringSchema());

            OpenAPI spec1 = emptySpec("3.0.3");
            spec1.getComponents().addSchemas("Model", schema1);

            OpenAPI spec2 = emptySpec("3.0.3");
            spec2.getComponents().addSchemas("Model", schema2);

            MergedSpecBuilder builder = builder(MergeMode.DEEP, MergeConflictStrategy.FAIL);
            OpenAPI merged = builder.mergeSpecs(List.of(spec1, spec2), Collections.emptyList());

            assertEquals(1, merged.getComponents().getSchemas().size());
            assertNotNull(merged.getComponents().getSchemas().get("Model"));
        }

        @Test
        @DisplayName("CT-MSB-22: Componentes com mesmo nome e definições distintas sob WARN mantêm o primeiro")
        void conflictingComponentsUnderWarnKeepsFirst() {
            Schema<?> schemaA = new ObjectSchema().addProperty("name", new StringSchema());
            Schema<?> schemaB = new ObjectSchema().addProperty("price", new StringSchema());

            OpenAPI spec1 = emptySpec("3.0.3");
            spec1.getComponents().addSchemas("Item", schemaA);

            OpenAPI spec2 = emptySpec("3.0.3");
            spec2.getComponents().addSchemas("Item", schemaB);

            MergedSpecBuilder builder = builder(MergeMode.DEEP, MergeConflictStrategy.WARN);
            OpenAPI merged = builder.mergeSpecs(List.of(spec1, spec2), Collections.emptyList());

            Schema<?> mergedSchema = merged.getComponents().getSchemas().get("Item");
            assertTrue(mergedSchema.getProperties().containsKey("name"), "Primeira definição deve ser mantida");
            assertFalse(mergedSchema.getProperties().containsKey("price"), "Segunda definição deve ser descartada");
        }

        @Test
        @DisplayName("CT-MSB-23: Componentes com mesmo nome e definições distintas sob FAIL lançam RuntimeException")
        void conflictingComponentsUnderFailThrowsException() {
            Schema<?> schemaA = new ObjectSchema().addProperty("code", new StringSchema());
            Schema<?> schemaB = new ObjectSchema().addProperty("amount", new StringSchema());

            OpenAPI spec1 = emptySpec("3.0.3");
            spec1.getComponents().addSchemas("Account", schemaA);

            OpenAPI spec2 = emptySpec("3.0.3");
            spec2.getComponents().addSchemas("Account", schemaB);

            MergedSpecBuilder builder = builder(MergeMode.DEEP, MergeConflictStrategy.FAIL);
            List<OpenAPI> specs = List.of(spec1, spec2);
            RuntimeException ex = assertThrows(RuntimeException.class,
                    () -> builder.mergeSpecs(specs, NO_SERVERS));
            assertTrue(ex.getMessage().contains("Component schema name conflict"),
                    "Deve abortar acusando conflito de schema: " + ex.getMessage());
        }

        @Test
        @DisplayName("CT-MSB-24: Componentes de tipos distintos (securitySchemes e parameters) são preservados")
        void distinctComponentTypesMerged() {
            OpenAPI spec1 = emptySpec("3.0.3");
            spec1.getComponents().addSecuritySchemes("BearerAuth", new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer"));

            OpenAPI spec2 = emptySpec("3.0.3");
            spec2.getComponents().addParameters("PageParam", new QueryParameter().name("page"));

            MergedSpecBuilder builder = builder(MergeMode.DEEP, MergeConflictStrategy.WARN);
            OpenAPI merged = builder.mergeSpecs(List.of(spec1, spec2), Collections.emptyList());

            assertNotNull(merged.getComponents().getSecuritySchemes().get("BearerAuth"));
            assertNotNull(merged.getComponents().getParameters().get("PageParam"));
        }
    }

    // ------------------------------------------------- R12, R13, R14: Segurança, Parâmetros e Metadados

    @Nested
    @DisplayName("R12/R13/R14 - Segurança, parâmetros e metadados")
    class SecurityAndMetadata {

        @Test
        @DisplayName("CT-MSB-25: Requisito de segurança global é propagado para operações filhas sem autenticação")
        void rootSecurityPropagatedToOperationsWithoutSecurity() {
            OpenAPI spec = emptySpec("3.0.3");
            spec.addSecurityItem(new SecurityRequirement().addList("OAuth2", List.of("read", "write")));

            Operation operation = op("secureOp");
            assertNull(operation.getSecurity(), "Operação inicialmente sem security");
            spec.getPaths().addPathItem("/protected", pathItem(PathItem.HttpMethod.GET, operation));

            MergedSpecBuilder builder = builder(MergeMode.DEEP, MergeConflictStrategy.WARN);
            OpenAPI merged = builder.mergeSpecs(List.of(spec), Collections.emptyList());

            Operation resultOp = merged.getPaths().get("/protected").getGet();
            assertNotNull(resultOp.getSecurity(), "Operação filha deve ter recebido a segurança propagada");
            assertEquals(1, resultOp.getSecurity().size());
            assertTrue(resultOp.getSecurity().get(0).containsKey("OAuth2"));
        }

        @Test
        @DisplayName("CT-MSB-26: Operação com segurança explícita vazia não é sobrescrita pela segurança global")
        void explicitEmptySecurityNotOverwrittenByRootSecurity() {
            OpenAPI spec = emptySpec("3.0.3");
            spec.addSecurityItem(new SecurityRequirement().addList("ApiKeyAuth"));

            Operation publicOp = op("publicOp");
            publicOp.setSecurity(new ArrayList<>()); // explicitamente desabilitada
            spec.getPaths().addPathItem("/public", pathItem(PathItem.HttpMethod.GET, publicOp));

            MergedSpecBuilder builder = builder(MergeMode.DEEP, MergeConflictStrategy.WARN);
            OpenAPI merged = builder.mergeSpecs(List.of(spec), Collections.emptyList());

            Operation resultOp = merged.getPaths().get("/public").getGet();
            assertNotNull(resultOp.getSecurity());
            assertTrue(resultOp.getSecurity().isEmpty(), "Segurança explícita vazia deve ser preservada");
        }

        @Test
        @DisplayName("CT-MSB-27: Parâmetros de rota são deduplicados por $ref e por chave name:in")
        void pathParametersDeduplicatedByRefAndNameIn() {
            PathItem item1 = new PathItem();
            item1.setParameters(new ArrayList<>(List.of(
                    new Parameter().$ref("#/components/parameters/UserId"),
                    new PathParameter().name("subId")
            )));
            item1.operation(PathItem.HttpMethod.GET, op("getWithParams"));

            PathItem item2 = new PathItem();
            item2.setParameters(new ArrayList<>(List.of(
                    new Parameter().$ref("#/components/parameters/UserId"), // duplicado por ref
                    new PathParameter().name("subId"),                     // duplicado por name:in
                    new QueryParameter().name("filter")                    // novo
            )));
            item2.operation(PathItem.HttpMethod.POST, op("postWithParams"));

            OpenAPI spec1 = emptySpec("3.0.3");
            spec1.getPaths().addPathItem("/users/{id}", item1);

            OpenAPI spec2 = emptySpec("3.0.3");
            spec2.getPaths().addPathItem("/users/{id}", item2);

            MergedSpecBuilder builder = builder(MergeMode.DEEP, MergeConflictStrategy.WARN);
            OpenAPI merged = builder.mergeSpecs(List.of(spec1, spec2), Collections.emptyList());

            List<Parameter> mergedParams = merged.getPaths().get("/users/{id}").getParameters();
            assertEquals(3, mergedParams.size(), "Deve conter exatamente 3 parâmetros únicos");
        }

        @Test
        @DisplayName("CT-MSB-28: Servidores com URLs distintas são agregados e com mesma URL são deduplicados")
        void serversDeduplicatedByUrlAndExtensionsMerged() {
            OpenAPI spec1 = emptySpec("3.0.3");
            spec1.addTagsItem(new Tag().name("Accounts").description("First"));
            spec1.addExtension("x-api-owner", "Team-A");

            OpenAPI spec2 = emptySpec("3.0.3");
            spec2.addTagsItem(new Tag().name("Accounts").description("Second"));
            spec2.addExtension("x-api-owner", "Team-B"); // conflito de chave
            spec2.addExtension("x-release-stage", "beta");

            List<Server> servers = List.of(
                    new Server().url("https://api.example.com"),
                    new Server().url("https://api.example.com"), // duplicado
                    new Server().url("https://beta.example.com")
            );

            MergedSpecBuilder builder = builder(MergeMode.DEEP, MergeConflictStrategy.WARN);
            OpenAPI merged = builder.mergeSpecs(List.of(spec1, spec2), servers);

            assertEquals(2, merged.getServers().size(), "Servidores duplicados devem ser desduplicados por URL");
            assertEquals(1, merged.getTags().size(), "Tags com mesmo nome devem ser desduplicadas");
            assertEquals("First", merged.getTags().get(0).getDescription(), "Primeira definição de tag deve prevalecer");
            assertEquals("Team-A", merged.getExtensions().get("x-api-owner"), "Primeira extensão x- deve prevalecer");
            assertEquals("beta", merged.getExtensions().get("x-release-stage"), "Nova extensão x- deve ser incorporada");
        }
    }

    // ------------------------------------------------- Entrega 2: casos funcionais e estruturais adicionais

    @Nested
    @DisplayName("Entrega 2 - Casos adicionais (partições e desvios não cobertos na Entrega 1)")
    class AdditionalCases {

        @Test
        @DisplayName("CT-MSB-29: operationId vazio não participa da detecção de conflitos")
        void emptyOperationIdIsIgnored() {
            OpenAPI spec1 = emptySpec("3.0.3");
            spec1.getPaths().addPathItem("/a", pathItem(PathItem.HttpMethod.GET, op("")));
            OpenAPI spec2 = emptySpec("3.0.3");
            spec2.getPaths().addPathItem("/b", pathItem(PathItem.HttpMethod.GET, op("")));

            OpenAPI merged = builder(MergeMode.DEEP, MergeConflictStrategy.FAIL)
                    .mergeSpecs(List.of(spec1, spec2), NO_SERVERS);

            assertEquals("", merged.getPaths().get("/a").getGet().getOperationId());
            assertEquals("", merged.getPaths().get("/b").getGet().getOperationId(),
                    "operationId vazio não deve ser renomeado nem gerar conflito");
        }

        @Test
        @DisplayName("CT-MSB-30: especificação sem paths (null) é mesclada preservando seus componentes")
        void specWithoutPathsIsMerged() {
            OpenAPI spec1 = emptySpec("3.0.3");
            spec1.getPaths().addPathItem("/users", pathItem(PathItem.HttpMethod.GET, op("getUsers")));
            OpenAPI spec2 = emptySpec("3.0.3");
            spec2.setPaths(null);
            spec2.getComponents().addSchemas("Shared", new StringSchema());

            OpenAPI merged = builder(MergeMode.DEEP, MergeConflictStrategy.FAIL)
                    .mergeSpecs(List.of(spec1, spec2), NO_SERVERS);

            assertEquals(1, merged.getPaths().size());
            assertNotNull(merged.getComponents().getSchemas().get("Shared"));
        }

        @Test
        @DisplayName("CT-MSB-31: segurança global declarada como lista vazia não é propagada às operações")
        void emptyRootSecurityIsNotPropagated() {
            OpenAPI spec = emptySpec("3.0.3");
            spec.setSecurity(new ArrayList<>());
            spec.getPaths().addPathItem("/open", pathItem(PathItem.HttpMethod.GET, op("openOp")));

            OpenAPI merged = builder(MergeMode.DEEP, MergeConflictStrategy.WARN)
                    .mergeSpecs(List.of(spec), NO_SERVERS);

            assertNull(merged.getPaths().get("/open").getGet().getSecurity(),
                    "Lista vazia de segurança global não deve ser copiada para a operação");
        }

        @Test
        @DisplayName("CT-MSB-32: segurança global numa especificação sem paths não causa erro")
        void rootSecurityWithoutPathsIsIgnored() {
            OpenAPI spec = emptySpec("3.0.3");
            spec.addSecurityItem(new SecurityRequirement().addList("ApiKeyAuth"));
            spec.setPaths(null);

            OpenAPI merged = builder(MergeMode.DEEP, MergeConflictStrategy.WARN)
                    .mergeSpecs(List.of(spec), NO_SERVERS);

            assertTrue(merged.getPaths().isEmpty());
        }

        @Test
        @DisplayName("CT-MSB-33: rota declarada sem PathItem (valor nulo) não interrompe a fusão")
        void nullPathItemIsTolerated() {
            OpenAPI spec1 = emptySpec("3.0.3");
            spec1.addSecurityItem(new SecurityRequirement().addList("ApiKeyAuth"));
            spec1.getPaths().addPathItem("/empty", null);
            spec1.getPaths().addPathItem("/users", pathItem(PathItem.HttpMethod.GET, op("getUsers")));

            OpenAPI merged = builder(MergeMode.DEEP, MergeConflictStrategy.FAIL)
                    .mergeSpecs(List.of(spec1), NO_SERVERS);

            assertTrue(merged.getPaths().containsKey("/empty"));
            assertNull(merged.getPaths().get("/empty"));
            assertEquals("getUsers", merged.getPaths().get("/users").getGet().getOperationId());
        }

        @Test
        @DisplayName("CT-MSB-34: servidores de rota são unidos por URL; servidor sem URL é sempre mantido")
        void pathLevelServersMergedByUrl() {
            PathItem first = pathItem(PathItem.HttpMethod.GET, op("getUsers"));
            first.setServers(new ArrayList<>(List.of(new Server().url("https://a.example.com"))));
            PathItem second = pathItem(PathItem.HttpMethod.POST, op("createUser"));
            Server noUrl = new Server().description("sem url");
            second.setServers(new ArrayList<>(List.of(
                    new Server().url("https://a.example.com"),
                    new Server().url("https://b.example.com"),
                    noUrl)));

            OpenAPI spec1 = emptySpec("3.0.3");
            spec1.getPaths().addPathItem("/users", first);
            OpenAPI spec2 = emptySpec("3.0.3");
            spec2.getPaths().addPathItem("/users", second);

            OpenAPI merged = builder(MergeMode.DEEP, MergeConflictStrategy.WARN)
                    .mergeSpecs(List.of(spec1, spec2), NO_SERVERS);

            List<Server> servers = merged.getPaths().get("/users").getServers();
            assertEquals(3, servers.size(), "URL repetida deve ser descartada; sem URL deve ser mantido");
            assertEquals("https://a.example.com", servers.get(0).getUrl());
            assertEquals("https://b.example.com", servers.get(1).getUrl());
            assertSame(noUrl, servers.get(2));
        }

        @Test
        @DisplayName("CT-MSB-35: servidores de rota são copiados quando a primeira rota não declara nenhum")
        void pathLevelServersCopiedWhenFirstHasNone() {
            PathItem first = pathItem(PathItem.HttpMethod.GET, op("getUsers"));
            PathItem second = pathItem(PathItem.HttpMethod.POST, op("createUser"));
            second.setServers(new ArrayList<>(List.of(new Server().url("https://b.example.com"))));

            OpenAPI spec1 = emptySpec("3.0.3");
            spec1.getPaths().addPathItem("/users", first);
            OpenAPI spec2 = emptySpec("3.0.3");
            spec2.getPaths().addPathItem("/users", second);

            OpenAPI merged = builder(MergeMode.DEEP, MergeConflictStrategy.WARN)
                    .mergeSpecs(List.of(spec1, spec2), NO_SERVERS);

            List<Server> servers = merged.getPaths().get("/users").getServers();
            assertEquals(1, servers.size());
            assertEquals("https://b.example.com", servers.get(0).getUrl());
        }

        @Test
        @DisplayName("CT-MSB-36: extensões x- de rota são unidas mantendo o primeiro valor em conflito")
        void pathLevelExtensionsFirstWins() {
            PathItem first = pathItem(PathItem.HttpMethod.GET, op("getUsers"));
            PathItem second = pathItem(PathItem.HttpMethod.POST, op("createUser"));
            second.addExtension("x-owner", "team-b");
            PathItem third = pathItem(PathItem.HttpMethod.DELETE, op("deleteUser"));
            third.addExtension("x-owner", "team-c");
            third.addExtension("x-stage", "beta");

            OpenAPI spec1 = emptySpec("3.0.3");
            spec1.getPaths().addPathItem("/users", first);
            OpenAPI spec2 = emptySpec("3.0.3");
            spec2.getPaths().addPathItem("/users", second);
            OpenAPI spec3 = emptySpec("3.0.3");
            spec3.getPaths().addPathItem("/users", third);

            OpenAPI merged = builder(MergeMode.DEEP, MergeConflictStrategy.WARN)
                    .mergeSpecs(List.of(spec1, spec2, spec3), NO_SERVERS);

            Map<String, Object> extensions = merged.getPaths().get("/users").getExtensions();
            assertEquals(2, extensions.size());
            assertEquals("team-b", extensions.get("x-owner"), "Primeiro valor da extensão deve prevalecer");
            assertEquals("beta", extensions.get("x-stage"));
        }

        @Test
        @DisplayName("CT-MSB-37: segmento de versão que não cabe em int é tratado como 0 na comparação de patch")
        void oversizedVersionSegmentTreatedAsZero() {
            OpenAPI small = emptySpec("3.0.1");
            OpenAPI huge = emptySpec("3.0.99999999999");

            MergedSpecBuilder builder = builder(MergeMode.DEEP, MergeConflictStrategy.WARN);

            assertEquals("3.0.1", builder.mergeSpecs(List.of(small, huge), NO_SERVERS).getOpenapi());
            assertEquals("3.0.1", builder.mergeSpecs(List.of(emptySpec("3.0.99999999999"), emptySpec("3.0.1")), NO_SERVERS).getOpenapi());
        }

        @Test
        @DisplayName("CT-MSB-38: sufixo já ocupado faz a renomeação avançar para o próximo número livre")
        void suffixAlreadyUsedAdvancesToNextFree() {
            OpenAPI spec1 = emptySpec("3.0.3");
            spec1.getPaths().addPathItem("/p1", pathItem(PathItem.HttpMethod.GET, op("find")));
            spec1.getPaths().addPathItem("/p2", pathItem(PathItem.HttpMethod.GET, op("find_2")));
            OpenAPI spec2 = emptySpec("3.0.3");
            spec2.getPaths().addPathItem("/p3", pathItem(PathItem.HttpMethod.GET, op("find")));

            OpenAPI merged = builder(MergeMode.DEEP, MergeConflictStrategy.WARN)
                    .mergeSpecs(List.of(spec1, spec2), NO_SERVERS);

            assertEquals("find", merged.getPaths().get("/p1").getGet().getOperationId());
            assertEquals("find_2", merged.getPaths().get("/p2").getGet().getOperationId());
            assertEquals("find_3", merged.getPaths().get("/p3").getGet().getOperationId());
        }

        @Test
        @DisplayName("CT-MSB-39: modo DEEP sem servidores declarados usa http://localhost:8080")
        void deepModeDefaultServer() {
            OpenAPI merged = builder(MergeMode.DEEP, MergeConflictStrategy.WARN)
                    .mergeSpecs(List.of(emptySpec("3.0.3")), List.of(new Server()));

            assertEquals(1, merged.getServers().size(), "Servidor sem URL deve ser descartado");
            assertEquals("http://localhost:8080", merged.getServers().get(0).getUrl());
        }

        @Test
        @DisplayName("CT-MSB-40: modo REF sem servidores declarados mantém o servidor padrão '/' do parser e o info padrão")
        void refModeDefaultServer(@TempDir Path tempDir) throws IOException {
            writeSpecFile(tempDir, "api.yaml", "openapi: 3.0.3\n"
                    + "info:\n  title: A\n  version: 1.0.0\n"
                    + "paths:\n  /ping:\n    get:\n      responses:\n        '200':\n          description: ok\n");

            String mergedPath = new MergedSpecBuilder(tempDir.toString(), "_merged").buildMergedSpec();
            String content = Files.readString(Path.of(mergedPath));

            // O swagger-parser preenche servers com "/" quando a spec não declara nenhum; por isso o
            // padrão http://localhost:8080 do modo REF não é usado a partir de arquivos.
            assertTrue(content.contains("- url: \"/\""), content);
            assertFalse(content.contains("http://localhost:8080"), content);
            assertTrue(content.contains("merged spec"), "Título e descrição padrão devem ser usados: " + content);
            assertTrue(content.contains("1.0.0"), content);
        }

        @Test
        @DisplayName("CT-MSB-41: modo REF com especificação sem paths gera documento sem rotas")
        void refModeSpecWithoutPaths(@TempDir Path tempDir) throws IOException {
            writeSpecFile(tempDir, "components-only.yaml", "openapi: 3.0.3\n"
                    + "info:\n  title: A\n  version: 1.0.0\n"
                    + "components:\n  schemas:\n    Thing:\n      type: string\n");

            String mergedPath = new MergedSpecBuilder(tempDir.toString(), "_merged").buildMergedSpec();
            Map<?, ?> tree = new ObjectMapper(new com.fasterxml.jackson.dataformat.yaml.YAMLFactory())
                    .readValue(new File(mergedPath), Map.class);

            assertTrue(((Map<?, ?>) tree.get("paths")).isEmpty(), "Sem paths na entrada, o índice não deve ter rotas");
            assertEquals("3.0.3", tree.get("openapi"));
        }
    }

    // ------------------------------------------- Entrega 2: casos guiados pela análise de mutação

    @Nested
    @DisplayName("Entrega 2 - Casos derivados dos mutantes sobreviventes")
    class MutationDrivenCases {

        @Test
        @DisplayName("CT-MSB-42: todos os tipos de componentes (além de schemas) são mesclados")
        void allComponentTypesAreMerged() {
            OpenAPI spec1 = emptySpec("3.1.0");
            OpenAPI spec2 = emptySpec("3.1.0");
            Components c = spec2.getComponents();
            c.addResponses("NotFound", new ApiResponse().description("not found"));
            c.addRequestBodies("UserBody", new RequestBody().description("body"));
            c.addParameters("Limit", new QueryParameter().name("limit"));
            c.addHeaders("X-Rate", new Header().description("rate"));
            c.addExamples("Ex", new Example().summary("example"));
            c.addLinks("Next", new Link().operationId("getNext"));
            c.addCallbacks("OnEvent", new Callback());
            c.addSecuritySchemes("Key", new SecurityScheme().type(SecurityScheme.Type.APIKEY).name("k")
                    .in(SecurityScheme.In.HEADER));
            c.addPathItem("Reusable", pathItem(PathItem.HttpMethod.GET, op("reusable")));

            Components merged = builder(MergeMode.DEEP, MergeConflictStrategy.FAIL)
                    .mergeSpecs(List.of(spec1, spec2), NO_SERVERS).getComponents();

            assertAll(
                    () -> assertNotNull(merged.getResponses().get("NotFound"), "responses"),
                    () -> assertNotNull(merged.getRequestBodies().get("UserBody"), "requestBodies"),
                    () -> assertNotNull(merged.getParameters().get("Limit"), "parameters"),
                    () -> assertNotNull(merged.getHeaders().get("X-Rate"), "headers"),
                    () -> assertNotNull(merged.getExamples().get("Ex"), "examples"),
                    () -> assertNotNull(merged.getLinks().get("Next"), "links"),
                    () -> assertNotNull(merged.getCallbacks().get("OnEvent"), "callbacks"),
                    () -> assertNotNull(merged.getSecuritySchemes().get("Key"), "securitySchemes"),
                    () -> assertNotNull(merged.getPathItems().get("Reusable"), "pathItems"));
        }

        @Test
        @DisplayName("CT-MSB-43: externalDocs da raiz — primeira definição vence; copiada se a primeira não tem")
        void rootExternalDocsFirstWins() {
            OpenAPI none = emptySpec("3.0.3");
            OpenAPI docsA = emptySpec("3.0.3");
            docsA.setExternalDocs(new ExternalDocumentation().url("https://a.example"));
            OpenAPI docsB = emptySpec("3.0.3");
            docsB.setExternalDocs(new ExternalDocumentation().url("https://b.example"));

            OpenAPI merged = builder(MergeMode.DEEP, MergeConflictStrategy.WARN)
                    .mergeSpecs(List.of(none, docsA, docsB), NO_SERVERS);

            assertEquals("https://a.example", merged.getExternalDocs().getUrl());
        }

        @Test
        @DisplayName("CT-MSB-44: webhooks (OpenAPI 3.1) de várias especificações são mesclados por nome")
        void webhooksAreMerged() {
            OpenAPI spec1 = emptySpec("3.1.0");
            spec1.addWebhooks("userCreated", pathItem(PathItem.HttpMethod.POST, op("onUserCreated")));
            OpenAPI spec2 = emptySpec("3.1.0");
            spec2.addWebhooks("orderPaid", pathItem(PathItem.HttpMethod.POST, op("onOrderPaid")));

            OpenAPI merged = builder(MergeMode.DEEP, MergeConflictStrategy.FAIL)
                    .mergeSpecs(List.of(spec1, spec2), NO_SERVERS);

            assertEquals(new TreeSet<>(List.of("orderPaid", "userCreated")), new TreeSet<>(merged.getWebhooks().keySet()));
        }

        @Test
        @DisplayName("CT-MSB-45: tags da raiz com nomes distintos são todas mantidas; repetida mantém a primeira")
        void rootTagsDeduplicatedByName() {
            OpenAPI spec1 = emptySpec("3.0.3");
            spec1.addTagsItem(new Tag().name("users").description("first"));
            OpenAPI spec2 = emptySpec("3.0.3");
            spec2.addTagsItem(new Tag().name("orders"));
            spec2.addTagsItem(new Tag().name("users").description("second"));

            OpenAPI merged = builder(MergeMode.DEEP, MergeConflictStrategy.WARN)
                    .mergeSpecs(List.of(spec1, spec2), NO_SERVERS);

            assertEquals(2, merged.getTags().size());
            assertEquals("users", merged.getTags().get(0).getName());
            assertEquals("first", merged.getTags().get(0).getDescription());
            assertEquals("orders", merged.getTags().get(1).getName());
        }

        @Test
        @DisplayName("CT-MSB-46: parâmetros de path existentes são preservados e novos parâmetros inline distintos adicionados")
        void pathLevelParametersKeepExistingAndAddDistinct() {
            PathItem first = pathItem(PathItem.HttpMethod.GET, op("getItem"));
            first.addParametersItem(new PathParameter().name("id"));
            OpenAPI spec1 = emptySpec("3.0.3");
            spec1.getPaths().addPathItem("/items/{id}", first);

            PathItem second = pathItem(PathItem.HttpMethod.DELETE, op("deleteItem"));
            second.addParametersItem(new PathParameter().name("id"));
            second.addParametersItem(new QueryParameter().name("force"));
            OpenAPI spec2 = emptySpec("3.0.3");
            spec2.getPaths().addPathItem("/items/{id}", second);

            OpenAPI merged = builder(MergeMode.DEEP, MergeConflictStrategy.FAIL)
                    .mergeSpecs(List.of(spec1, spec2), NO_SERVERS);

            List<Parameter> params = merged.getPaths().get("/items/{id}").getParameters();
            assertEquals(2, params.size(), "id (já existente) + force (novo)");
            assertEquals("id", params.get(0).getName());
            assertEquals("path", params.get(0).getIn());
            assertEquals("force", params.get(1).getName());
        }

        @Test
        @DisplayName("CT-MSB-47: modo lista remove arquivo de fusão de execução anterior com outra extensão")
        void listModeDeletesStaleMergedFile(@TempDir Path tempDir) throws IOException {
            Path in = Files.createDirectories(tempDir.resolve("in"));
            Path out = Files.createDirectories(tempDir.resolve("out"));
            Path spec = writeSpecFile(in, "spec.yaml", "openapi: 3.0.3\n"
                    + "info:\n  title: A\n  version: 1.0.0\n"
                    + "paths:\n  /a:\n    get:\n      responses:\n        '200':\n          description: ok\n");
            Path stale = writeSpecFile(out, "_m.json", "{}");

            String result = new MergedSpecBuilder(List.of(spec.toString()), out.toString(), "_m")
                    .withMergeMode(MergeMode.DEEP).buildMergedSpec();

            assertTrue(result.endsWith("_m.yaml"));
            assertFalse(Files.exists(stale), "Arquivo _m.json da execução anterior deve ser removido");
        }

        @Test
        @DisplayName("CT-MSB-48: diretório cujo nome termina em .yaml não é tratado como especificação")
        void directoryNamedLikeSpecIsNotASpec(@TempDir Path tempDir) throws IOException {
            Files.createDirectories(tempDir.resolve("folder.yaml"));

            MergedSpecBuilder builder = new MergedSpecBuilder(tempDir.toString(), "_merged");
            RuntimeException ex = assertThrows(RuntimeException.class, builder::buildMergedSpec);
            assertEquals("Spec directory doesn't contain any specification", ex.getMessage());
        }

        @Test
        @DisplayName("CT-MSB-49: modo DEEP resolve $ref externos para dentro de components (sem referência pendente)")
        void deepModeResolvesExternalRefs(@TempDir Path tempDir) throws IOException {
            Path in = Files.createDirectories(tempDir.resolve("in"));
            Path out = Files.createDirectories(tempDir.resolve("out"));
            writeSpecFile(in, "common.yaml", "openapi: 3.0.3\n"
                    + "info:\n  title: C\n  version: 1.0.0\n"
                    + "paths: {}\n"
                    + "components:\n  schemas:\n    Thing:\n      type: object\n"
                    + "      properties:\n        name:\n          type: string\n");
            Path main = writeSpecFile(in, "main.yaml", "openapi: 3.0.3\n"
                    + "info:\n  title: M\n  version: 1.0.0\n"
                    + "paths:\n  /things:\n    get:\n      responses:\n        '200':\n          description: ok\n"
                    + "          content:\n            application/json:\n              schema:\n"
                    + "                $ref: 'common.yaml#/components/schemas/Thing'\n");

            String mergedPath = new MergedSpecBuilder(List.of(main.toString()), out.toString(), "_merged")
                    .withMergeMode(MergeMode.DEEP).buildMergedSpec();
            String content = new String(Files.readAllBytes(Path.of(mergedPath)), StandardCharsets.UTF_8);

            assertFalse(content.contains("common.yaml"), "O arquivo DEEP não pode apontar para outro arquivo:\n" + content);
            assertTrue(content.contains("#/components/schemas/Thing"), content);
        }

        @Test
        @DisplayName("CT-MSB-50: parâmetros $ref distintos não colidem; parâmetro existente ausente na entrada é mantido")
        void distinctRefParametersAreAllKept() {
            PathItem first = pathItem(PathItem.HttpMethod.GET, op("listItems"));
            first.addParametersItem(new Parameter().$ref("#/components/parameters/Page"));
            OpenAPI spec1 = emptySpec("3.0.3");
            spec1.getPaths().addPathItem("/items", first);

            PathItem second = pathItem(PathItem.HttpMethod.POST, op("createItem"));
            second.addParametersItem(new Parameter().$ref("#/components/parameters/Tenant"));
            OpenAPI spec2 = emptySpec("3.0.3");
            spec2.getPaths().addPathItem("/items", second);

            OpenAPI merged = builder(MergeMode.DEEP, MergeConflictStrategy.FAIL)
                    .mergeSpecs(List.of(spec1, spec2), NO_SERVERS);

            List<Parameter> params = merged.getPaths().get("/items").getParameters();
            assertEquals(2, params.size(), "Page (existente) + Tenant (novo) devem coexistir");
            assertEquals("#/components/parameters/Page", params.get(0).get$ref());
            assertEquals("#/components/parameters/Tenant", params.get(1).get$ref());
        }

        @Test
        @DisplayName("CT-MSB-51: empate na comparação de versões mantém a primeira versão encontrada")
        void versionTieKeepsFirstEncountered() {
            MergedSpecBuilder builder = builder(MergeMode.DEEP, MergeConflictStrategy.WARN);

            // 3.0.99999999999 tem o patch tratado como 0, então empata com 3.0.0
            assertEquals("3.0.0", builder.mergeSpecs(
                    List.of(emptySpec("3.0.0"), emptySpec("3.0.99999999999")), NO_SERVERS).getOpenapi());
            assertEquals("3.0.99999999999", builder.mergeSpecs(
                    List.of(emptySpec("3.0.99999999999"), emptySpec("3.0.0")), NO_SERVERS).getOpenapi());
        }
    }
}
