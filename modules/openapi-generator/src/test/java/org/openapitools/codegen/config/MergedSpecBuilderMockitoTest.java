package org.openapitools.codegen.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.servers.Server;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.openapitools.codegen.config.MergedSpecBuilder.MergeConflictStrategy;
import org.openapitools.codegen.config.MergedSpecBuilder.MergeMode;
import org.openapitools.codegen.config.MergedSpecBuilder.SpecMergeException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Testes unitários de {@link MergedSpecBuilder} com dependências isoladas por Mockito (Entrega 2, item 1).
 *
 * <p>A {@code MergedSpecBuilder} não recebe colaboradores por injeção: as dependências dela são os
 * objetos do modelo OpenAPI (swagger-models) que ela lê e altera durante a fusão. Os testes abaixo
 * substituem esses objetos por mocks para:</p>
 * <ul>
 *   <li>simular estados que objetos reais nunca produzem (ex.: {@code PathItem.readOperationsMap()}
 *       devolvendo {@code null}), cobrindo os desvios defensivos da classe;</li>
 *   <li>verificar as interações da classe com o modelo ({@code verify}), e não só o resultado:
 *       quais setters são chamados, com quais argumentos, e quais nunca são chamados;</li>
 *   <li>isolar a classe do parser e do sistema de arquivos (nenhum teste aqui lê ou escreve arquivo).</li>
 * </ul>
 */
@ExtendWith(MockitoExtension.class)
class MergedSpecBuilderMockitoTest {

    private static final List<Server> NO_SERVERS = Collections.emptyList();

    private static MergedSpecBuilder builder(MergeConflictStrategy strategy) {
        return new MergedSpecBuilder(Collections.emptyList(), "target/test-output", "_merged_spec")
                .withMergeMode(MergeMode.DEEP)
                .withConflictStrategy(strategy);
    }

    private static OpenAPI realSpec(String path, PathItem item) {
        OpenAPI spec = new OpenAPI().openapi("3.0.3").info(new Info().title("t").version("1"));
        spec.setPaths(new Paths());
        spec.getPaths().addPathItem(path, item);
        return spec;
    }

    private static Map<PathItem.HttpMethod, Operation> ops(PathItem.HttpMethod method, Operation operation) {
        Map<PathItem.HttpMethod, Operation> map = new LinkedHashMap<>();
        map.put(method, operation);
        return map;
    }

    // --------------------------------------------------------------------------------------------

    @Nested
    @DisplayName("MCK-01..03 - Especificação de origem simulada (OpenAPI mockado)")
    class MockedSourceSpec {

        @Mock
        OpenAPI spec;

        @Test
        @DisplayName("MCK-01: spec só com versão (todos os outros campos nulos) é lida sem erro e sem escrita")
        void specWithOnlyVersionIsReadOnly() {
            when(spec.getOpenapi()).thenReturn("3.0.3");

            OpenAPI merged = builder(MergeConflictStrategy.FAIL).mergeSpecs(List.of(spec), NO_SERVERS);

            assertEquals("3.0.3", merged.getOpenapi());
            assertTrue(merged.getPaths().isEmpty());
            // A fusão só lê a spec de origem: nunca altera paths, componentes, segurança ou metadados.
            verify(spec, never()).setPaths(any());
            verify(spec, never()).setComponents(any());
            verify(spec, never()).setSecurity(any());
            verify(spec, never()).addExtension(anyString(), any());
            verify(spec, atLeastOnce()).getPaths();
            verify(spec, atLeastOnce()).getComponents();
            verify(spec, atLeastOnce()).getWebhooks();
        }

        @Test
        @DisplayName("MCK-02: componentes da spec simulada são lidos uma vez por tipo e repassados ao resultado")
        void componentsReadFromMockedSpec() {
            Components components = mock(Components.class);
            when(spec.getOpenapi()).thenReturn("3.0.3");
            when(spec.getComponents()).thenReturn(components);
            when(components.getSchemas()).thenReturn(Map.of("Pet", new io.swagger.v3.oas.models.media.StringSchema()));

            OpenAPI merged = builder(MergeConflictStrategy.FAIL).mergeSpecs(List.of(spec), NO_SERVERS);

            assertTrue(merged.getComponents().getSchemas().containsKey("Pet"));
            verify(components).getSchemas();
            verify(components).getResponses();
            verify(components).getRequestBodies();
            verify(components).getParameters();
            verify(components).getHeaders();
            verify(components).getExamples();
            verify(components).getLinks();
            verify(components).getCallbacks();
            verify(components).getSecuritySchemes();
            verify(components).getPathItems();
        }

        @Test
        @DisplayName("MCK-03: segurança global sem paths não aciona nenhuma operação")
        void rootSecurityWithNullPathsTouchesNoOperation() {
            when(spec.getOpenapi()).thenReturn("3.0.3");
            when(spec.getSecurity()).thenReturn(List.of(new SecurityRequirement().addList("ApiKey")));

            OpenAPI merged = builder(MergeConflictStrategy.WARN).mergeSpecs(List.of(spec), NO_SERVERS);

            assertTrue(merged.getPaths().isEmpty());
            verify(spec, atLeastOnce()).getPaths();
        }
    }

    // --------------------------------------------------------------------------------------------

    @Nested
    @DisplayName("MCK-04..06 - Propagação da segurança global (Operation mockada)")
    class SecurityPropagation {

        @Mock
        Operation operation;

        @Test
        @DisplayName("MCK-04: operação sem segurança recebe uma CÓPIA da segurança global")
        void operationWithoutSecurityReceivesCopy() {
            List<SecurityRequirement> root = new ArrayList<>(List.of(new SecurityRequirement().addList("OAuth2")));
            PathItem item = new PathItem().get(operation);
            OpenAPI spec = realSpec("/secure", item);
            spec.setSecurity(root);
            when(operation.getSecurity()).thenReturn(null);

            builder(MergeConflictStrategy.WARN).mergeSpecs(List.of(spec), NO_SERVERS);

            @SuppressWarnings("unchecked")
            ArgumentCaptor<List<SecurityRequirement>> captor = ArgumentCaptor.forClass(List.class);
            verify(operation).setSecurity(captor.capture());
            assertEquals(root, captor.getValue(), "Deve receber os mesmos requisitos da raiz");
            assertNotSame(root, captor.getValue(), "Deve ser uma cópia, não a lista da raiz");
        }

        @Test
        @DisplayName("MCK-05: operação que já declara segurança não é alterada")
        void operationWithOwnSecurityIsNotTouched() {
            PathItem item = new PathItem().get(operation);
            OpenAPI spec = realSpec("/secure", item);
            spec.addSecurityItem(new SecurityRequirement().addList("OAuth2"));
            when(operation.getSecurity()).thenReturn(List.of(new SecurityRequirement().addList("Basic")));

            builder(MergeConflictStrategy.WARN).mergeSpecs(List.of(spec), NO_SERVERS);

            verify(operation, never()).setSecurity(anyList());
        }

        @Test
        @DisplayName("MCK-06: PathItem sem lista de operações (null) é ignorado na propagação e na checagem de operationId")
        void pathItemWithNullOperationsIsSkipped() {
            PathItem item = mock(PathItem.class);
            when(item.readOperations()).thenReturn(null);
            when(item.readOperationsMap()).thenReturn(null);
            OpenAPI spec = realSpec("/weird", item);
            spec.addSecurityItem(new SecurityRequirement().addList("OAuth2"));

            OpenAPI merged = builder(MergeConflictStrategy.FAIL).mergeSpecs(List.of(spec), NO_SERVERS);

            assertSame(item, merged.getPaths().get("/weird"));
            verify(item).readOperations();
            verify(item).readOperationsMap();
            verify(item, never()).operation(any(), any());
        }
    }

    // --------------------------------------------------------------------------------------------

    @Nested
    @DisplayName("MCK-07..09 - Fusão de PathItem na mesma rota (PathItem mockado)")
    class PathItemMerging {

        @Test
        @DisplayName("MCK-07: PathItem de entrada sem mapa de operações não altera o PathItem existente")
        void incomingWithoutOperationsMapLeavesExistingUntouched() {
            PathItem existing = spy(new PathItem().get(new Operation().operationId("getUsers")));
            PathItem incoming = mock(PathItem.class);
            when(incoming.readOperationsMap()).thenReturn(null);

            builder(MergeConflictStrategy.FAIL)
                    .mergeSpecs(List.of(realSpec("/users", existing), realSpec("/users", incoming)), NO_SERVERS);

            verify(existing, never()).operation(any(), any());
            verify(existing, never()).setParameters(any());
            verify(existing, never()).setServers(any());
            verify(existing, never()).addExtension(anyString(), any());
            verify(incoming, never()).getParameters();
        }

        @Test
        @DisplayName("MCK-08: PathItem existente sem mapa de operações recebe a operação de entrada")
        void existingWithoutOperationsMapReceivesIncomingOperation() {
            PathItem existing = mock(PathItem.class);
            when(existing.readOperationsMap()).thenReturn(null);
            Operation post = new Operation().operationId("createUser")
                    .responses(new ApiResponses().addApiResponse("201", new ApiResponse().description("ok")));
            PathItem incoming = new PathItem().post(post);

            builder(MergeConflictStrategy.FAIL)
                    .mergeSpecs(List.of(realSpec("/users", existing), realSpec("/users", incoming)), NO_SERVERS);

            verify(existing).operation(PathItem.HttpMethod.POST, post);
            verify(existing, never()).setParameters(any());
            verify(existing, never()).setServers(any());
        }

        @Test
        @DisplayName("MCK-09: conflito de método sob WARN não chama operation() no PathItem existente")
        void duplicateMethodUnderWarnDoesNotOverwrite() {
            Operation first = new Operation().operationId("v1");
            Operation second = new Operation().operationId("v2");
            PathItem existing = spy(new PathItem().get(first));
            PathItem incoming = new PathItem().get(second);

            builder(MergeConflictStrategy.WARN)
                    .mergeSpecs(List.of(realSpec("/users", existing), realSpec("/users", incoming)), NO_SERVERS);

            verify(existing, never()).operation(eq(PathItem.HttpMethod.GET), any());
            assertSame(first, existing.getGet());
        }
    }

    // --------------------------------------------------------------------------------------------

    @Nested
    @DisplayName("MCK-10..12 - Conflitos de operationId (Operation mockada)")
    class OperationIdHandling {

        @Mock
        Operation first;

        @Mock
        Operation second;

        @Test
        @DisplayName("MCK-10: sob WARN, só a operação repetida é renomeada, com o sufixo _2")
        void onlyTheDuplicateIsRenamed() {
            when(first.getOperationId()).thenReturn("find");
            when(second.getOperationId()).thenReturn("find");
            PathItem item1 = mock(PathItem.class);
            PathItem item2 = mock(PathItem.class);
            when(item1.readOperationsMap()).thenReturn(ops(PathItem.HttpMethod.GET, first));
            when(item2.readOperationsMap()).thenReturn(ops(PathItem.HttpMethod.GET, second));

            builder(MergeConflictStrategy.WARN)
                    .mergeSpecs(List.of(realSpec("/a", item1), realSpec("/b", item2)), NO_SERVERS);

            verify(first, never()).setOperationId(anyString());
            verify(second).setOperationId("find_2");
        }

        @Test
        @DisplayName("MCK-11: sob FAIL, a exceção é lançada antes de qualquer renomeação")
        void failAbortsWithoutRenaming() {
            when(first.getOperationId()).thenReturn("find");
            when(second.getOperationId()).thenReturn("find");
            PathItem item1 = mock(PathItem.class);
            PathItem item2 = mock(PathItem.class);
            when(item1.readOperationsMap()).thenReturn(ops(PathItem.HttpMethod.GET, first));
            when(item2.readOperationsMap()).thenReturn(ops(PathItem.HttpMethod.PUT, second));
            List<OpenAPI> specs = List.of(realSpec("/a", item1), realSpec("/b", item2));
            MergedSpecBuilder builder = builder(MergeConflictStrategy.FAIL);

            SpecMergeException ex = assertThrows(SpecMergeException.class, () -> builder.mergeSpecs(specs, NO_SERVERS));

            assertTrue(ex.getMessage().contains("'find' (PUT /b)"), ex.getMessage());
            verify(first, never()).setOperationId(anyString());
            verify(second, never()).setOperationId(anyString());
        }

        @Test
        @DisplayName("MCK-12: operação sem operationId (null) nunca é renomeada")
        void nullOperationIdIsNeverRenamed() {
            when(first.getOperationId()).thenReturn(null);
            when(second.getOperationId()).thenReturn(null);
            PathItem item1 = mock(PathItem.class);
            PathItem item2 = mock(PathItem.class);
            when(item1.readOperationsMap()).thenReturn(ops(PathItem.HttpMethod.GET, first));
            when(item2.readOperationsMap()).thenReturn(ops(PathItem.HttpMethod.GET, second));

            builder(MergeConflictStrategy.FAIL)
                    .mergeSpecs(List.of(realSpec("/a", item1), realSpec("/b", item2)), NO_SERVERS);

            verify(first, never()).setOperationId(anyString());
            verify(second, never()).setOperationId(anyString());
        }
    }

    // --------------------------------------------------------------------------------------------

    @Nested
    @DisplayName("MCK-13 - Servidores globais (Server mockado)")
    class GlobalServers {

        @Test
        @DisplayName("MCK-13: servidores são lidos só pela URL; URL nula é descartada e repetida é unificada")
        void serversAreReadOnlyByUrl() {
            Server a = mock(Server.class);
            Server aAgain = mock(Server.class);
            Server noUrl = mock(Server.class);
            when(a.getUrl()).thenReturn("https://a.example.com");
            when(aAgain.getUrl()).thenReturn("https://a.example.com");
            when(noUrl.getUrl()).thenReturn(null);

            OpenAPI merged = builder(MergeConflictStrategy.WARN)
                    .mergeSpecs(List.of(new OpenAPI().openapi("3.0.3")), List.of(a, aAgain, noUrl));

            assertEquals(1, merged.getServers().size());
            assertEquals("https://a.example.com", merged.getServers().get(0).getUrl());
            assertNotSame(a, merged.getServers().get(0), "O resultado deve ter um Server novo, não o de entrada");
            verify(a).getUrl();
            verify(aAgain).getUrl();
            verify(noUrl).getUrl();
            verifyNoMoreInteractions(a, aAgain, noUrl);
        }
    }
}
