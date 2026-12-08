package org.openapitools.codegen.templating;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openapitools.codegen.CodegenConfig;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GeneratorTemplateContentLocatorTest {
    private static final String LIBRARY = "lib-teste";
    private static final Path EMBEDDED_DIR = Path.of("cos482", "u2", "embutido");
    private static final Path EMBEDDED_LIBRARY_DIR = EMBEDDED_DIR.resolve("libraries").resolve(LIBRARY);
    private static final String NO_EMBEDDED_TEMPLATE = "sem-embutido.mustache";
    private static final String EMBEDDED_LIBRARY_TEMPLATE = "biblioteca.mustache";
    private static final String EMBEDDED_ROOT_TEMPLATE = "raiz.mustache";
    private static final String BOTH_EMBEDDED_LOCATIONS_TEMPLATE = "ambos.mustache";

    @TempDir
    Path templateDir;

    private Path templateLibraryDir;
    private GeneratorTemplateContentLocator locator;

    @BeforeEach
    void setUp() {
        templateLibraryDir = templateDir.resolve("libraries").resolve(LIBRARY);
        CodegenConfig config = mock(CodegenConfig.class);
        when(config.getLibrary()).thenReturn(LIBRARY);
        when(config.templateDir()).thenReturn(templateDir.toString());
        when(config.embeddedTemplateDir()).thenReturn(EMBEDDED_DIR.toString());
        locator = new GeneratorTemplateContentLocator(config);
    }

    @Test
    void ct01FindsConfiguredLibraryTemplate() throws IOException {
        Path expectedPath = templateLibraryDir.resolve(NO_EMBEDDED_TEMPLATE);
        writeTemplate(expectedPath);

        assertEquals(expectedPath.toString(), locator.getFullTemplatePath(NO_EMBEDDED_TEMPLATE));
    }

    @Test
    void ct02FindsConfiguredRootTemplate() throws IOException {
        Path expectedPath = templateDir.resolve(NO_EMBEDDED_TEMPLATE);
        writeTemplate(expectedPath);

        assertEquals(expectedPath.toString(), locator.getFullTemplatePath(NO_EMBEDDED_TEMPLATE));
    }

    @Test
    void ct03FindsEmbeddedLibraryTemplate() {
        Path expectedPath = EMBEDDED_LIBRARY_DIR.resolve(EMBEDDED_LIBRARY_TEMPLATE);

        assertEquals(expectedPath.toString(), locator.getFullTemplatePath(EMBEDDED_LIBRARY_TEMPLATE));
    }

    @Test
    void ct04FindsEmbeddedRootTemplate() {
        Path expectedPath = EMBEDDED_DIR.resolve(EMBEDDED_ROOT_TEMPLATE);

        assertEquals(expectedPath.toString(), locator.getFullTemplatePath(EMBEDDED_ROOT_TEMPLATE));
    }

    @Test
    void ct05ReturnsNullWhenTemplateIsAbsent() {
        assertNull(locator.getFullTemplatePath(NO_EMBEDDED_TEMPLATE));
    }

    @Test
    void ct06PrefersConfiguredLibraryOverConfiguredRoot() throws IOException {
        Path expectedPath = templateLibraryDir.resolve(NO_EMBEDDED_TEMPLATE);
        writeTemplate(expectedPath);
        writeTemplate(templateDir.resolve(NO_EMBEDDED_TEMPLATE));

        assertEquals(expectedPath.toString(), locator.getFullTemplatePath(NO_EMBEDDED_TEMPLATE));
    }

    @Test
    void ct07PrefersConfiguredLibraryOverEmbeddedLibrary() throws IOException {
        Path expectedPath = templateLibraryDir.resolve(EMBEDDED_LIBRARY_TEMPLATE);
        writeTemplate(expectedPath);

        assertEquals(expectedPath.toString(), locator.getFullTemplatePath(EMBEDDED_LIBRARY_TEMPLATE));
    }

    @Test
    void ct08PrefersConfiguredLibraryOverEmbeddedRoot() throws IOException {
        Path expectedPath = templateLibraryDir.resolve(EMBEDDED_ROOT_TEMPLATE);
        writeTemplate(expectedPath);

        assertEquals(expectedPath.toString(), locator.getFullTemplatePath(EMBEDDED_ROOT_TEMPLATE));
    }

    @Test
    void ct09PrefersConfiguredRootOverEmbeddedLibrary() throws IOException {
        Path expectedPath = templateDir.resolve(EMBEDDED_LIBRARY_TEMPLATE);
        writeTemplate(expectedPath);

        assertEquals(expectedPath.toString(), locator.getFullTemplatePath(EMBEDDED_LIBRARY_TEMPLATE));
    }

    @Test
    void ct10PrefersConfiguredRootOverEmbeddedRoot() throws IOException {
        Path expectedPath = templateDir.resolve(EMBEDDED_ROOT_TEMPLATE);
        writeTemplate(expectedPath);

        assertEquals(expectedPath.toString(), locator.getFullTemplatePath(EMBEDDED_ROOT_TEMPLATE));
    }

    @Test
    void ct11PrefersEmbeddedLibraryOverEmbeddedRoot() {
        Path expectedPath = EMBEDDED_LIBRARY_DIR.resolve(BOTH_EMBEDDED_LOCATIONS_TEMPLATE);

        assertEquals(expectedPath.toString(), locator.getFullTemplatePath(BOTH_EMBEDDED_LOCATIONS_TEMPLATE));
    }

    private static void writeTemplate(Path path) throws IOException {
        Files.createDirectories(path.getParent());
        Files.writeString(path, "{{! Configured test template }}\n");
    }
}
