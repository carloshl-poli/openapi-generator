package org.openapitools.codegen.config;

import io.swagger.parser.OpenAPIParser;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.parser.core.models.ParseOptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openapitools.codegen.DefaultGenerator;
import org.openapitools.codegen.config.MergedSpecBuilder.MergeConflictStrategy;
import org.openapitools.codegen.config.MergedSpecBuilder.MergeMode;
import org.openapitools.codegen.config.MergedSpecBuilder.SpecMergeException;

import java.io.File;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes de integração de {@link MergedSpecBuilder} (Entrega 2, item 2).
 *
 * <p>Sem mocks: a classe é exercitada junto com os colaboradores reais com que trabalha em produção:
 * o parser {@code swagger-parser} ({@link OpenAPIParser}), o sistema de arquivos (leitura do
 * diretório de entrada, escrita e limpeza do arquivo mesclado) e o pipeline de geração de código
 * ({@link CodegenConfigurator} + {@link DefaultGenerator}). As entradas são os mesmos arquivos do caso
 * de teste manual CTM-MSB-01 da Entrega 1 ({@code src/test/resources/entrega2/kaua/}).</p>
 */
class MergedSpecBuilderIntegrationTest {

    private static final String[] SPEC_FILES = {
            "spec1-users.yaml", "spec2-orders.yaml", "spec-conflito-metodo.yaml",
            "spec-incompativel-31.yaml", "invalido.yaml"
    };

    @TempDir
    Path work;

    /** Cópia das entradas reais numa pasta temporária, para cada teste ter seu próprio diretório. */
    private Path inputs;

    @BeforeEach
    void copyInputs() throws IOException, URISyntaxException {
        inputs = Files.createDirectories(work.resolve("entradas"));
        for (String name : SPEC_FILES) {
            Path source = Path.of(Objects.requireNonNull(
                    getClass().getResource("/entrega2/kaua/" + name), name).toURI());
            Files.copy(source, inputs.resolve(name), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private String in(String name) {
        return inputs.resolve(name).toAbsolutePath().toString();
    }

    private static OpenAPI parse(String location, boolean resolve) {
        ParseOptions options = new ParseOptions();
        options.setResolve(resolve);
        return new OpenAPIParser().readLocation(location, null, options).getOpenAPI();
    }

    private Path out() throws IOException {
        return Files.createDirectories(work.resolve("merged"));
    }

    // --------------------------------------------------------------------------------------------

    @Test
    @DisplayName("IT-MSB-01: DEEP com arquivos reais gera um documento único e válido para o parser")
    void deepMergeOfRealFilesIsParsable() throws IOException {
        String merged = new MergedSpecBuilder(List.of(in("spec1-users.yaml"), in("spec2-orders.yaml")),
                out().toString(), "api_unificada")
                .withMergeMode(MergeMode.DEEP)
                .buildMergedSpec();

        assertTrue(merged.endsWith("api_unificada.yaml"), merged);
        OpenAPI api = parse(merged, false);
        assertNotNull(api, "O arquivo mesclado deve ser lido pelo parser real");
        assertEquals("3.0.3", api.getOpenapi());
        PathItem users = api.getPaths().get("/users");
        assertEquals("getUsers", users.getGet().getOperationId());
        assertEquals("createUser", users.getPost().getOperationId());
        assertEquals("getOrders", api.getPaths().get("/orders").getGet().getOperationId());
        assertEquals(2, api.getComponents().getSchemas().size(), "User (deduplicado) e Order");
        assertTrue(api.getComponents().getSchemas().containsKey("User"));
        assertTrue(api.getComponents().getSchemas().containsKey("Order"));
        List<String> servers = api.getServers().stream().map(Server::getUrl).collect(Collectors.toList());
        assertEquals(List.of("https://api.empresa.com/v1", "https://orders.empresa.com"), servers);
    }

    @Test
    @DisplayName("IT-MSB-02: o documento mesclado em DEEP alimenta a geração de código Java")
    void deepMergeFeedsCodeGeneration() throws IOException {
        String merged = new MergedSpecBuilder(List.of(in("spec1-users.yaml"), in("spec2-orders.yaml")),
                out().toString(), "api_unificada")
                .withMergeMode(MergeMode.DEEP)
                .buildMergedSpec();
        Path client = work.resolve("client");

        CodegenConfigurator configurator = new CodegenConfigurator()
                .setGeneratorName("java")
                .setInputSpec(merged)
                .setOutputDir(client.toString());
        List<File> files = new DefaultGenerator().opts(configurator.toClientOptInput()).generate();

        assertFalse(files.isEmpty());
        Path model = client.resolve("src/main/java/org/openapitools/client/model");
        assertTrue(Files.exists(model.resolve("User.java")), "Modelo User deve ser gerado");
        assertTrue(Files.exists(model.resolve("Order.java")), "Modelo Order deve ser gerado");
        try (Stream<Path> apis = Files.list(client.resolve("src/main/java/org/openapitools/client/api"))) {
            String allApis = apis.map(p -> {
                try {
                    return Files.readString(p);
                } catch (IOException e) {
                    throw new IllegalStateException(e);
                }
            }).collect(Collectors.joining("\n"));
            assertTrue(allApis.contains("getUsers("), "Operação GET /users da spec1");
            assertTrue(allApis.contains("createUser("), "Operação POST /users da spec2");
            assertTrue(allApis.contains("getOrders("), "Operação GET /orders da spec2");
        }
    }

    @Test
    @DisplayName("IT-MSB-03: o índice gerado em REF é resolvido pelo parser até os arquivos originais")
    void refIndexResolvesToOriginalFiles() throws IOException {
        String merged = new MergedSpecBuilder(List.of(in("spec1-users.yaml"), in("spec2-orders.yaml")),
                out().toString(), "api_ref")
                .withMergeMode(MergeMode.REF)
                .buildMergedSpec();

        String content = Files.readString(Path.of(merged));
        assertTrue(content.contains("../entradas/spec2-orders.yaml#/paths/~1orders"), content);

        OpenAPI resolved = parse(merged, true);
        assertEquals("getOrders", resolved.getPaths().get("/orders").getGet().getOperationId());
        assertNotNull(resolved.getComponents().getSchemas().get("Order"),
                "O parser deve trazer os modelos referenciados nos arquivos originais");
    }

    @Test
    @Tag("bug-conhecido") // Defeito encontrado na Entrega 2: em REF, rota repetida em dois arquivos perde operações sem aviso.
    @DisplayName("IT-MSB-04: REF com a mesma rota em dois arquivos deve manter as operações dos dois (FALHA: perde o GET)")
    void refWithSamePathInTwoFilesKeepsBothOperations() throws IOException {
        String merged = new MergedSpecBuilder(List.of(in("spec1-users.yaml"), in("spec2-orders.yaml")),
                out().toString(), "api_ref")
                .withMergeMode(MergeMode.REF)
                .buildMergedSpec();

        OpenAPI resolved = parse(merged, true);
        PathItem users = resolved.getPaths().get("/users");
        assertNotNull(users.getPost(), "POST /users vem da spec2");
        assertNotNull(users.getGet(), "GET /users da spec1 não pode sumir sem aviso");
    }

    @Test
    @DisplayName("IT-MSB-05: conflito de método com arquivos reais sob WARN mantém a primeira operação")
    void realMethodConflictUnderWarnKeepsFirst() throws IOException {
        String merged = new MergedSpecBuilder(List.of(in("spec1-users.yaml"), in("spec-conflito-metodo.yaml")),
                out().toString(), "api")
                .withMergeMode(MergeMode.DEEP)
                .withConflictStrategy(MergeConflictStrategy.WARN)
                .buildMergedSpec();

        OpenAPI api = parse(merged, false);
        assertEquals("getUsers", api.getPaths().get("/users").getGet().getOperationId());
        assertFalse(Files.readString(Path.of(merged)).contains("duplicateGetUsers"));
    }

    @Test
    @DisplayName("IT-MSB-06: conflito de método com arquivos reais sob FAIL aborta sem escrever o arquivo")
    void realMethodConflictUnderFailWritesNothing() throws IOException {
        Path outDir = out();
        MergedSpecBuilder builder = new MergedSpecBuilder(
                List.of(in("spec1-users.yaml"), in("spec-conflito-metodo.yaml")), outDir.toString(), "api")
                .withMergeMode(MergeMode.DEEP)
                .withConflictStrategy(MergeConflictStrategy.FAIL);

        SpecMergeException ex = assertThrows(SpecMergeException.class, builder::buildMergedSpec);

        assertTrue(ex.getMessage().contains("GET /users"), ex.getMessage());
        assertFalse(Files.exists(outDir.resolve("api.yaml")), "Nada deve ser escrito quando a fusão aborta");
    }

    @Test
    @DisplayName("IT-MSB-07: arquivo real OpenAPI 3.1 misturado a 3.0 é rejeitado")
    void realIncompatibleVersionsRejected() throws IOException {
        MergedSpecBuilder builder = new MergedSpecBuilder(
                List.of(in("spec1-users.yaml"), in("spec-incompativel-31.yaml")), out().toString(), "api")
                .withMergeMode(MergeMode.DEEP);

        SpecMergeException ex = assertThrows(SpecMergeException.class, builder::buildMergedSpec);

        assertTrue(ex.getMessage().contains("[3.0.3, 3.1.0]"), ex.getMessage());
    }

    @Test
    @DisplayName("IT-MSB-08: arquivo inválido no diretório é ignorado e os válidos são mesclados")
    void invalidFileInDirectoryIsIgnored() throws IOException {
        Path dir = Files.createDirectories(work.resolve("dir-misto"));
        Files.copy(inputs.resolve("invalido.yaml"), dir.resolve("a-invalido.yaml"));
        Files.copy(inputs.resolve("spec1-users.yaml"), dir.resolve("b-users.yaml"));

        String merged = new MergedSpecBuilder(dir.toString(), "_merged")
                .withMergeMode(MergeMode.DEEP)
                .buildMergedSpec();

        OpenAPI api = parse(merged, false);
        assertEquals(1, api.getPaths().size());
        assertEquals("getUsers", api.getPaths().get("/users").getGet().getOperationId());
    }

    @Test
    @DisplayName("IT-MSB-09: diretório só com arquivo inválido falha com 'No valid specifications found'")
    void onlyInvalidFilesFail() throws IOException {
        Path dir = Files.createDirectories(work.resolve("dir-invalido"));
        Files.copy(inputs.resolve("invalido.yaml"), dir.resolve("invalido.yaml"));
        MergedSpecBuilder builder = new MergedSpecBuilder(dir.toString(), "_merged");

        SpecMergeException ex = assertThrows(SpecMergeException.class, builder::buildMergedSpec);

        assertEquals("No valid specifications found to merge", ex.getMessage());
    }

    @Test
    @DisplayName("IT-MSB-10: rodar de novo no mesmo diretório não usa o arquivo mesclado anterior como entrada")
    void rerunInSameDirectoryIgnoresPreviousOutput() throws IOException {
        Path dir = Files.createDirectories(work.resolve("dir-rerun"));
        Files.copy(inputs.resolve("spec1-users.yaml"), dir.resolve("spec1-users.yaml"));
        Files.copy(inputs.resolve("spec2-orders.yaml"), dir.resolve("spec2-orders.yaml"));
        MergedSpecBuilder builder = new MergedSpecBuilder(dir.toString(), "_merged")
                .withMergeMode(MergeMode.DEEP)
                .withConflictStrategy(MergeConflictStrategy.FAIL);

        String first = Files.readString(Path.of(builder.buildMergedSpec()));
        // Sob FAIL, se o _merged.yaml anterior fosse lido como entrada, GET /users apareceria duas vezes.
        String second = Files.readString(Path.of(builder.buildMergedSpec()));

        assertEquals(first, second);
    }

    @Test
    @DisplayName("IT-MSB-11: arquivo mesclado antigo que não pode ser apagado não impede a nova fusão")
    void undeletableLeftoverDoesNotBlockMerge() throws IOException {
        Path outDir = out();
        Path leftover = Files.createDirectories(outDir.resolve("api.json"));
        Files.write(leftover.resolve("conteudo.txt"), "x".getBytes(StandardCharsets.UTF_8));

        String merged = new MergedSpecBuilder(List.of(in("spec1-users.yaml")), outDir.toString(), "api")
                .withMergeMode(MergeMode.DEEP)
                .buildMergedSpec();

        assertTrue(Files.isRegularFile(Path.of(merged)));
        assertTrue(Files.isDirectory(leftover), "A pasta que não pôde ser apagada continua lá");
    }

    @Test
    @DisplayName("IT-MSB-12: diretório de entrada inexistente gera SpecMergeException com a causa de E/S")
    void missingInputDirectoryFails() {
        String missing = work.resolve("nao-existe").toString();
        MergedSpecBuilder builder = new MergedSpecBuilder(missing, "_merged");

        SpecMergeException ex = assertThrows(SpecMergeException.class, builder::buildMergedSpec);

        assertTrue(ex.getMessage().startsWith("Exception while listing files in spec root directory"), ex.getMessage());
        assertInstanceOf(NoSuchFileException.class, ex.getCause());
    }

    @Test
    @DisplayName("IT-MSB-13: pasta de saída que é um arquivo gera SpecMergeException nos modos REF e DEEP")
    void outputDirectoryThatIsAFileFails() throws IOException {
        Path notADir = Files.write(work.resolve("sou-um-arquivo"), "x".getBytes(StandardCharsets.UTF_8));
        List<String> specs = List.of(in("spec1-users.yaml"));
        MergedSpecBuilder ref = new MergedSpecBuilder(specs, notADir.toString(), "api").withMergeMode(MergeMode.REF);
        MergedSpecBuilder deep = new MergedSpecBuilder(specs, notADir.toString(), "api").withMergeMode(MergeMode.DEEP);

        SpecMergeException refEx = assertThrows(SpecMergeException.class, ref::buildMergedSpec);
        SpecMergeException deepEx = assertThrows(SpecMergeException.class, deep::buildMergedSpec);

        assertInstanceOf(IOException.class, refEx.getCause());
        assertInstanceOf(IOException.class, deepEx.getCause());
    }
}
