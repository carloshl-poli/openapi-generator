package org.openapitools.codegen;

import io.swagger.parser.OpenAPIParser;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.parser.core.models.ParseOptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openapitools.codegen.config.CodegenConfigurator;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Suíte de integração de {@link OpenAPINormalizer} (Entrega 2, item 2), sem mocks.
 * <p>
 * Cada cenário percorre o fluxo real do comando {@code generate}: o arquivo YAML do caso manual CTM-NO-01
 * da Entrega 1 ({@code entrega1/ludwig/testes-manuais/entradas/spec-normalizer.yaml}) é lido pelo
 * swagger-parser, as regras do normalizador entram pelo {@link CodegenConfigurator} (como a opção
 * {@code --openapi-normalizer} da CLI), o {@link DefaultGenerator} chama o normalizador e gera código Java
 * (gerador {@code java}) numa pasta temporária. O oráculo é o código gerado.
 */
class OpenAPINormalizerIntegrationTest {

    /** O surefire executa em modules/openapi-generator; a raiz do fork fica dois níveis acima. */
    private static final Path SPEC = Paths.get("..", "..", "entrega1", "ludwig", "testes-manuais", "entradas",
            "spec-normalizer.yaml");

    private static final String MODEL_DIR = "src/main/java/org/openapitools/client/model/";
    private static final String API_DIR = "src/main/java/org/openapitools/client/api/";

    @TempDir
    Path output;

    private List<File> generate(Map<String, String> normalizerRules) {
        assertTrue(Files.isRegularFile(SPEC), "arquivo de entrada não encontrado: " + SPEC.toAbsolutePath());
        CodegenConfigurator configurator = new CodegenConfigurator()
                .setGeneratorName("java")
                .setInputSpec(SPEC.toString())
                .setOutputDir(output.toString());
        normalizerRules.forEach(configurator::addOpenapiNormalizer);

        DefaultGenerator generator = new DefaultGenerator();
        generator.setGeneratorPropertyDefault(CodegenConstants.MODELS, "true");
        generator.setGeneratorPropertyDefault(CodegenConstants.APIS, "true");
        generator.setGeneratorPropertyDefault(CodegenConstants.SUPPORTING_FILES, "false");
        generator.setGeneratorPropertyDefault(CodegenConstants.MODEL_TESTS, "false");
        generator.setGeneratorPropertyDefault(CodegenConstants.API_TESTS, "false");
        generator.setGeneratorPropertyDefault(CodegenConstants.MODEL_DOCS, "false");
        generator.setGeneratorPropertyDefault(CodegenConstants.API_DOCS, "false");
        return generator.opts(configurator.toClientOptInput()).generate();
    }

    private Set<String> apiFiles(List<File> files) {
        return files.stream()
                .filter(f -> f.getPath().replace('\\', '/').contains(API_DIR))
                .map(File::getName)
                .collect(Collectors.toSet());
    }

    private String read(String relative) throws IOException {
        return Files.readString(output.resolve(relative));
    }

    @Test
    @DisplayName("I01 regras padrão: enum boolean vira Boolean simples no modelo Pet e a operação x-internal não é gerada")
    void i01DefaultRules() throws IOException {
        List<File> files = generate(Map.of());

        String pet = read(MODEL_DIR + "Pet.java");
        assertAll(
                () -> assertTrue(pet.contains("private Boolean active")),
                () -> assertFalse(pet.contains("ActiveEnum")),
                () -> assertEquals(Set.of("PetApi.java", "BasicApi.java"), apiFiles(files)));
    }

    @Test
    @DisplayName("I02 DISABLE_ALL: nenhuma regra roda e o enum boolean do Pet é gerado como enum (CTM-NO-01, passo de controle)")
    void i02DisableAll() throws IOException {
        generate(Map.of("DISABLE_ALL", "true"));

        assertTrue(read(MODEL_DIR + "Pet.java").contains("ActiveEnum"));
    }

    @Test
    @DisplayName("I03 KEEP_ONLY_FIRST_TAG_IN_OPERATION: getPet aparece só em PetApi (a tag 'basic' some)")
    void i03KeepOnlyFirstTag() throws IOException {
        List<File> files = generate(Map.of("KEEP_ONLY_FIRST_TAG_IN_OPERATION", "true"));

        assertAll(
                () -> assertEquals(Set.of("PetApi.java"), apiFiles(files)),
                () -> assertTrue(read(API_DIR + "PetApi.java").contains("getPet(")));
    }

    @Test
    @DisplayName("I04 REMOVE_X_INTERNAL: a operação adminStatus (x-internal: true) passa a ser gerada em AdminApi")
    void i04RemoveXInternal() throws IOException {
        List<File> files = generate(Map.of("REMOVE_X_INTERNAL", "true"));

        assertAll(
                () -> assertTrue(apiFiles(files).contains("AdminApi.java")),
                () -> assertTrue(read(API_DIR + "AdminApi.java").contains("adminStatus(")));
    }

    @Test
    @DisplayName("I05 SET_TAGS_FOR_ALL_OPERATIONS: todas as operações geradas vão para uma única classe LojaApi")
    void i05SetTagsForAllOperations() throws IOException {
        List<File> files = generate(Map.of("SET_TAGS_FOR_ALL_OPERATIONS", "loja", "REMOVE_X_INTERNAL", "true"));

        String loja = read(API_DIR + "LojaApi.java");
        assertAll(
                () -> assertEquals(Set.of("LojaApi.java"), apiFiles(files)),
                () -> assertTrue(loja.contains("getPet(")),
                () -> assertTrue(loja.contains("adminStatus(")));
    }

    @Test
    @DisplayName("I06 FILTER inválido: o normalizador lança exceção, o gerador registra o erro e gera o código mesmo assim")
    void i06InvalidFilterFailsSafe() {
        List<File> files = generate(Map.of("FILTER", "foo:bar"));

        assertAll(
                () -> assertFalse(files.isEmpty()),
                () -> assertTrue(Files.exists(output.resolve(MODEL_DIR + "Pet.java"))));
    }

    @Test
    @DisplayName("I07 parser + normalizador: oneOf de enums string no schema Status é removido e Pet.active perde o enum")
    void i07ParserAndNormalizer() {
        ParseOptions options = new ParseOptions();
        options.setResolve(true);
        OpenAPI openAPI = new OpenAPIParser().readLocation(SPEC.toString(), null, options).getOpenAPI();

        OpenAPINormalizer.createNormalizer(openAPI, Map.of()).normalize();

        Map<String, Schema> schemas = openAPI.getComponents().getSchemas();
        Schema active = (Schema) schemas.get("Pet").getProperties().get("active");
        assertAll(
                () -> assertNull(schemas.get("Status").getOneOf()),
                () -> assertEquals("string", schemas.get("Status").getType()),
                () -> assertNull(active.getEnum()),
                () -> assertEquals("CTM-NO-01 normalizer requirements", openAPI.getInfo().getTitle()));
    }
}
