package br.ufrj.cos482.kanboard;

import br.ufrj.cos482.kanboard.pages.AutomaticActionsPage;
import br.ufrj.cos482.kanboard.pages.BoardPage;
import br.ufrj.cos482.kanboard.pages.LoginPage;
import br.ufrj.cos482.kanboard.pages.SearchPage;
import br.ufrj.cos482.kanboard.pages.TaskDetailPage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.Properties;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testes de sistema E2E do Kanboard v1.2.58 (COS482, Entrega 2, item 4).
 * <p>
 * Caso K4 / Objetivo O4 (Hygor Knust): Ações Automáticas — mover tarefa para a coluna "Done"
 * fecha a tarefa automaticamente ({@code \Kanboard\Action\TaskCloseColumn} no evento {@code task.move.column}).
 * <p>
 * Oráculo: documentação oficial "Automatic Actions" (https://docs.kanboard.org/v1/user/automatic_actions/):
 * configurada a ação "Close a task" para o evento "Move a task to another column" com parâmetro "Column = Done",
 * mover uma tarefa para "Done" encerra automaticamente a tarefa (status {@code closed}, oculta do quadro aberto e
 * localizável em {@code status:closed}), enquanto mover uma tarefa para outra coluna (ex.: "Work in progress")
 * preserva o status {@code open}.
 * <p>
 * Conformidade Aula 19:
 * - Selenium 4.37.0 com Selenium Manager (suporte a Chrome padrão e Firefox opcional via {@code -Dbrowser});
 * - Sessão limpa por teste ({@code @BeforeEach}) e encerramento garantido ({@code @AfterEach driver.quit()});
 * - Independência total entre testes (cada método atua em projeto próprio semeado por {@code fixtures-k4.py});
 * - Exclusivamente esperas explícitas ({@code WebDriverWait} + {@code ExpectedConditions}), zero {@code Thread.sleep};
 * - Padrão Page Object com todas as asserções centralizadas nesta classe de teste.
 */
class KanboardTest {

    private static final String TARGET_COLUMN_NAME = "Done";
    private static final String CONTROL_COLUMN_NAME = "Work in progress";

    private WebDriver driver;
    private WebDriverWait wait;
    private Properties props;
    private Path screenshotsDir;

    private LoginPage loginPage;
    private AutomaticActionsPage automaticActionsPage;
    private BoardPage boardPage;
    private TaskDetailPage taskDetailPage;
    private SearchPage searchPage;

    @BeforeEach
    void setUp() throws IOException {
        props = loadProperties();
        screenshotsDir = Paths.get(System.getProperty("screenshots.dir", "target/screenshots"));
        driver = createWebDriver();
        driver.manage().window().setSize(new Dimension(1366, 900));
        wait = new WebDriverWait(driver, Duration.ofSeconds(15));

        loginPage = new LoginPage(driver, wait);
        automaticActionsPage = new AutomaticActionsPage(driver, wait);
        boardPage = new BoardPage(driver, wait);
        taskDetailPage = new TaskDetailPage(driver, wait);
        searchPage = new SearchPage(driver, wait);
    }

    @AfterEach
    void tearDown() {
        if (driver != null) {
            driver.quit();
        }
    }

    @Test
    @DisplayName("K4-CT1: configurar ação automática 'Close a task' ao mover para 'Done' via interface web e persistir após reload")
    void k4ConfigureAutomaticActionViaUi() throws IOException {
        String baseUrl = props.getProperty("kanboard.url");
        int projectId = getIntProp("k4.config.project.id");

        loginPage.loginAs(baseUrl, props.getProperty("kanboard.user"), props.getProperty("kanboard.password"));
        assertEquals("Dashboard for admin", loginPage.getPageTitle(), "login deve abrir o dashboard do admin");

        automaticActionsPage.open(baseUrl, projectId);
        assertFalse(
                automaticActionsPage.hasConfiguredRuleContaining("close a task", "done"),
                "projeto limpo não deve possuir a regra TaskCloseColumn antes da configuração"
        );

        automaticActionsPage.configureCloseTaskOnMoveToColumn(TARGET_COLUMN_NAME);
        assertTrue(
                automaticActionsPage.hasConfiguredRuleContaining("move a task to another column", "close a task", "done"),
                "regra automática deve aparecer listada logo após salvar no assistente"
        );

        automaticActionsPage.reload();
        assertTrue(
                automaticActionsPage.hasConfiguredRuleContaining("move a task to another column", "close a task", "done"),
                "regra automática deve persistir no servidor após recarregar a página"
        );
        captureScreenshot("01-acao-automatica-configurada.png");
    }

    @Test
    @DisplayName("K4-CT2: mover tarefa para 'Done' fecha automaticamente a tarefa, aparece em status:closed e persiste após reload")
    void k4MovingTaskToDoneAutomaticallyClosesAndPersists() throws IOException {
        String baseUrl = props.getProperty("kanboard.url");
        int projectId = getIntProp("k4.done.project.id");
        String projectName = props.getProperty("k4.done.project.name");
        int backlogColumnId = getIntProp("k4.done.column.backlog.id");
        int doneColumnId = getIntProp("k4.done.column.done.id");
        int taskId = getIntProp("k4.done.task.id");
        String taskTitle = props.getProperty("k4.done.task.title");

        loginPage.loginAs(baseUrl, props.getProperty("kanboard.user"), props.getProperty("kanboard.password"));

        automaticActionsPage.open(baseUrl, projectId)
                .configureCloseTaskOnMoveToColumn(TARGET_COLUMN_NAME);
        assertTrue(
                automaticActionsPage.hasConfiguredRuleContaining("move a task to another column", "close a task", "done"),
                "pré-condição: regra automática configurada no projeto COS482-K4-Done"
        );

        boardPage.open(baseUrl, projectId);
        assertTrue(boardPage.isTaskVisibleInColumn(taskId, backlogColumnId),
                "tarefa deve estar inicialmente aberta e visível na coluna Backlog");
        assertTrue(boardPage.getVisibleTaskTitlesInColumn(backlogColumnId).contains(taskTitle),
                "título da tarefa deve constar na coluna Backlog antes da movimentação");
        captureScreenshot("02-board-antes-mover.png");

        boardPage.dragTaskToColumn(taskId, backlogColumnId, doneColumnId, true);
        assertFalse(boardPage.isTaskVisibleOnBoard(taskId),
                "após mover para Done, tarefa fechada automaticamente deve desaparecer do quadro aberto");

        taskDetailPage.open(baseUrl, taskId);
        assertEquals(taskTitle, taskDetailPage.getTaskTitle(), "título da tarefa nos detalhes");
        assertEquals("closed", taskDetailPage.getStatusText(),
                "status da tarefa deve ser 'closed' após disparo da ação automática");
        assertEquals(TARGET_COLUMN_NAME, taskDetailPage.getColumnText(),
                "coluna atual da tarefa deve ser 'Done'");
        assertTrue(taskDetailPage.isOpenTaskActionVisible(),
                "ação 'Open this task' deve estar disponível para tarefa fechada");
        assertFalse(taskDetailPage.isCloseTaskActionVisible(),
                "ação 'Close this task' não deve estar disponível para tarefa já fechada");
        captureScreenshot("03-tarefa-fechada-apos-done.png");

        // Verificação de persistência no servidor após recarregamento completo da página
        taskDetailPage.reload();
        assertEquals("closed", taskDetailPage.getStatusText(),
                "status 'closed' deve persistir no servidor após reload da página de detalhes");
        assertEquals(TARGET_COLUMN_NAME, taskDetailPage.getColumnText(),
                "coluna 'Done' deve persistir no servidor após reload");
        assertTrue(taskDetailPage.isOpenTaskActionVisible(),
                "ação 'Open this task' deve continuar disponível após reload");

        // Verificação na busca avançada por status:closed
        String closedQuery = "project:" + projectName + " status:closed";
        searchPage.open(baseUrl).search(closedQuery);
        assertEquals(Set.of(taskTitle), searchPage.getListedTaskTitles(),
                "busca por status:closed no projeto deve retornar a tarefa fechada automaticamente");
        assertEquals("1 task", searchPage.getResultCounterText().orElse(""),
                "contador de resultados da busca status:closed deve indicar 1 task");
    }

    @Test
    @DisplayName("K4-CT3: mover tarefa de controle para 'Work in progress' mantém a tarefa aberta no quadro e após reload")
    void k4MovingControlTaskToWorkInProgressKeepsTaskOpen() throws IOException {
        String baseUrl = props.getProperty("kanboard.url");
        int projectId = getIntProp("k4.control.project.id");
        String projectName = props.getProperty("k4.control.project.name");
        int readyColumnId = getIntProp("k4.control.column.ready.id");
        int wipColumnId = getIntProp("k4.control.column.wip.id");
        int taskId = getIntProp("k4.control.task.id");
        String taskTitle = props.getProperty("k4.control.task.title");

        loginPage.loginAs(baseUrl, props.getProperty("kanboard.user"), props.getProperty("kanboard.password"));

        automaticActionsPage.open(baseUrl, projectId)
                .configureCloseTaskOnMoveToColumn(TARGET_COLUMN_NAME);
        assertTrue(
                automaticActionsPage.hasConfiguredRuleContaining("move a task to another column", "close a task", "done"),
                "pré-condição: regra automática configurada para coluna Done no projeto de controle"
        );

        boardPage.open(baseUrl, projectId);
        assertTrue(boardPage.isTaskVisibleInColumn(taskId, readyColumnId),
                "tarefa de controle deve iniciar aberta na coluna Ready");

        boardPage.dragTaskToColumn(taskId, readyColumnId, wipColumnId, false);
        assertTrue(boardPage.isTaskVisibleInColumn(taskId, wipColumnId),
                "tarefa movida para Work in progress deve permanecer aberta e visível na coluna de destino");
        assertFalse(boardPage.isTaskVisibleInColumn(taskId, readyColumnId),
                "tarefa movida não deve permanecer na coluna Ready");
        captureScreenshot("04-tarefa-controle-aberta.png");

        boardPage.reload();
        assertTrue(boardPage.isTaskVisibleInColumn(taskId, wipColumnId),
                "permanência da tarefa aberta em Work in progress deve persistir após reload do quadro");

        taskDetailPage.open(baseUrl, taskId).reload();
        assertEquals("open", taskDetailPage.getStatusText(),
                "status da tarefa de controle deve permanecer 'open' (ação só dispara em Done)");
        assertEquals(CONTROL_COLUMN_NAME, taskDetailPage.getColumnText(),
                "coluna da tarefa de controle deve ser 'Work in progress'");
        assertTrue(taskDetailPage.isCloseTaskActionVisible(),
                "ação 'Close this task' deve continuar disponível para tarefa aberta");
        assertFalse(taskDetailPage.isOpenTaskActionVisible(),
                "ação 'Open this task' não deve aparecer para tarefa aberta");

        String closedQuery = "project:" + projectName + " status:closed";
        searchPage.open(baseUrl).search(closedQuery);
        assertTrue(searchPage.getListedTaskTitles().isEmpty(),
                "tarefa de controle não deve aparecer na busca status:closed");
        assertEquals("Nothing found.", searchPage.getEmptyAlertText().orElse(""),
                "busca status:closed no projeto de controle deve exibir 'Nothing found.'");
    }

    // ---------------------------------------------------------------- helpers

    private WebDriver createWebDriver() {
        String browser = System.getProperty("browser", "chrome").trim().toLowerCase();
        boolean headless = !"false".equalsIgnoreCase(System.getProperty("headless", "true"));

        if ("firefox".equals(browser)) {
            FirefoxOptions options = new FirefoxOptions();
            if (headless) {
                options.addArguments("-headless");
            }
            String binary = System.getProperty("firefox.binary");
            if (binary != null && !binary.isEmpty()) {
                options.setBinary(binary);
            }
            return new FirefoxDriver(options);
        }

        ChromeOptions options = new ChromeOptions();
        if (headless) {
            options.addArguments("--headless=new");
        }
        options.addArguments("--window-size=1366,900", "--no-sandbox", "--disable-dev-shm-usage");
        return new ChromeDriver(options);
    }

    private void captureScreenshot(String filename) throws IOException {
        Files.createDirectories(screenshotsDir);
        byte[] png = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
        Files.write(screenshotsDir.resolve(filename), png);
    }

    private int getIntProp(String key) {
        String value = props.getProperty(key);
        assertTrue(value != null && !value.isBlank(), "propriedade ausente em kanboard.properties: " + key);
        return Integer.parseInt(value.trim());
    }

    private static Properties loadProperties() throws IOException {
        Path file = Paths.get(System.getProperty("kanboard.properties", "kanboard.properties"));
        assertTrue(Files.isRegularFile(file),
                "kanboard.properties não encontrado: execute 'python3 fixtures-k4.py' antes do teste");
        Properties properties = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            properties.load(in);
        }
        return properties;
    }
}
