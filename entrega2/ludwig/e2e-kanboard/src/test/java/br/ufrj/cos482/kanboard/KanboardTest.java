package br.ufrj.cos482.kanboard;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes de sistema E2E do Kanboard v1.2.58 (COS482, Entrega 2, item 4).
 * <p>
 * Caso K3 (Carlos Bruno Barbosa Correia): limite de tarefas por coluna (task limit / limite WIP).
 * Oráculo: documentação "Boards" (https://docs.kanboard.org/v1/user/boards/):
 * "When the task limit is reached for a column, the background becomes red."
 * Critério: valor-limite sobre o número de tarefas abertas n na coluna, com L = 3
 * (V1: n = L - 1, V2: n = L, V3: n = L + 1), mais a coluna sem limite (V4: L = 0, n = 4).
 * <p>
 * Como os passos dependem uns dos outros, o teste registra o que observou em cada passo e só verifica ao final
 * (assertAll), para que a falha em um valor-limite não impeça a verificação dos demais (seção 5.3.5 do plano).
 * <p>
 * Pré-condição: executar {@code python3 fixtures-k3.py}, que sobe uma instância limpa e grava {@code kanboard.properties}.
 * Navegador: Firefox local (geckodriver no PATH) ou, com {@code -Dselenium.remote.url=http://localhost:4444},
 * o Firefox do container {@code selenium/standalone-firefox}.
 */
class KanboardTest {

    /** Cor de fundo da coluna acima do limite: --board-task-limit-color (#DF5353) nos temas do Kanboard. */
    private static final String LIMIT_RED = "rgb(223, 83, 83)";
    private static final String COUNTER_TITLE = "Total number of tasks in this column across all swimlanes";

    private WebDriver driver;
    private WebDriverWait wait;
    private Properties props;

    @BeforeEach
    void setUp() throws IOException {
        props = loadProperties();
        FirefoxOptions options = new FirefoxOptions();
        if (!"false".equals(System.getProperty("headless"))) {
            options.addArguments("-headless");
        }
        String binary = System.getProperty("firefox.binary");
        if (binary != null && !binary.isEmpty()) {
            options.setBinary(binary);
        }
        String remote = System.getProperty("selenium.remote.url");
        if (remote != null && !remote.isEmpty()) {
            driver = new RemoteWebDriver(URI.create(remote).toURL(), options);
        } else {
            driver = new FirefoxDriver(options);
        }
        driver.manage().window().setSize(new org.openqa.selenium.Dimension(1366, 900));
        wait = new WebDriverWait(driver, Duration.ofSeconds(15));
    }

    @AfterEach
    void tearDown() {
        if (driver != null) {
            driver.quit();
        }
    }

    @Test
    @DisplayName("K3 a coluna fica vermelha quando o limite de tarefas é atingido, sem bloquear a criação")
    void k3ColumnTaskLimitHighlight() throws IOException {
        String wip = props.getProperty("k3.column.wip.id");
        String backlog = props.getProperty("k3.column.backlog.id");
        int limit = Integer.parseInt(props.getProperty("k3.column.wip.limit"));
        List<Executable> checks = new ArrayList<>();

        // Passo 1 (R1, R5): quadro inicial. WIP com n = L - 1 = 2; Backlog sem limite com 4 tarefas.
        login();
        openBoard();
        ColumnState wip1 = observe(wip);
        ColumnState backlog1 = observe(backlog);
        report(1, "Work in progress", wip1);
        report(1, "Backlog", backlog1);
        screenshot("k3-passo1-quadro-inicial.png");
        checks.add(() -> assertEquals(Arrays.asList("K3 wip 1", "K3 wip 2"), wip1.titles, "passo 1: tarefas em WIP"));
        checks.add(() -> assertEquals("(2/" + limit + ")", wip1.counter, "passo 1: contador de WIP"));
        checks.add(() -> assertFalse(wip1.red, "passo 1 (V1, n = L - 1): WIP não deveria estar vermelha"));
        checks.add(() -> assertEquals(4, backlog1.titles.size(), "passo 1: tarefas em Backlog"));
        checks.add(() -> assertFalse(backlog1.red, "passo 1 (V4): Backlog sem limite não deveria estar vermelha"));

        // Passo 2 (R2): criar K3 wip 3 pelo + da coluna -> n = L.
        String error2 = addTask(wip, "K3 wip 3");
        ColumnState wip2 = observe(wip);
        report(2, "Work in progress", wip2);
        screenshot("k3-passo2-no-limite.png");
        checks.add(() -> assertNull(error2, "passo 2: criação da tarefa"));
        checks.add(() -> assertTrue(wip2.titles.contains("K3 wip 3"), "passo 2: K3 wip 3 na coluna"));
        checks.add(() -> assertEquals("(3/" + limit + ")", wip2.counter, "passo 2: contador de WIP"));
        checks.add(() -> assertTrue(wip2.red, "passo 2 (V2, n = L): WIP deveria estar vermelha (limite atingido)"));

        // Passo 3 (R3, R4): criar K3 wip 4 -> n = L + 1, sem bloqueio.
        String error3 = addTask(wip, "K3 wip 4");
        ColumnState wip3 = observe(wip);
        report(3, "Work in progress", wip3);
        screenshot("k3-passo3-acima-do-limite.png");
        checks.add(() -> assertNull(error3, "passo 3 (R4): a criação acima do limite não deveria ser bloqueada"));
        checks.add(() -> assertTrue(wip3.titles.contains("K3 wip 4"), "passo 3: K3 wip 4 na coluna"));
        checks.add(() -> assertEquals("(4/" + limit + ")", wip3.counter, "passo 3: contador de WIP"));
        checks.add(() -> assertTrue(wip3.red, "passo 3 (V3, n = L + 1): WIP deveria estar vermelha"));

        // Passo 4 (R3, R5): recarregar e conferir a persistência.
        driver.navigate().refresh();
        waitBoard();
        ColumnState wip4 = observe(wip);
        ColumnState backlog4 = observe(backlog);
        report(4, "Work in progress", wip4);
        report(4, "Backlog", backlog4);
        screenshot("k3-passo4-recarregado.png");
        checks.add(() -> assertEquals(4, wip4.titles.size(), "passo 4: WIP mantém as 4 tarefas"));
        checks.add(() -> assertTrue(wip4.red, "passo 4: WIP continua vermelha após recarregar"));
        checks.add(() -> assertFalse(backlog4.red, "passo 4 (V4): Backlog sem limite continua sem destaque"));

        assertAll("K3", checks);
    }

    // ---------------------------------------------------------------- helpers

    /** Estado observado de uma coluna do quadro (swimlane única). */
    private static final class ColumnState {
        List<String> titles;
        String counter;
        boolean red;
        String background;
        boolean limitClass;
    }

    private void login() {
        driver.get(props.getProperty("kanboard.url") + "/login");
        driver.findElement(By.name("username")).sendKeys(props.getProperty("kanboard.user"));
        driver.findElement(By.name("password")).sendKeys(props.getProperty("kanboard.password"));
        driver.findElement(By.cssSelector("form button[type=submit]")).click();
        wait.until(ExpectedConditions.titleIs("Dashboard for admin"));
    }

    private void openBoard() {
        driver.get(props.getProperty("kanboard.url") + "/board/" + props.getProperty("k3.project.id"));
        waitBoard();
    }

    private void waitBoard() {
        wait.until(d -> "complete".equals(((JavascriptExecutor) d).executeScript("return document.readyState"))
                && !d.findElements(By.cssSelector("table#board")).isEmpty());
    }

    private ColumnState observe(String columnId) {
        WebElement cell = driver.findElement(By.cssSelector("td.board-column-" + columnId));
        ColumnState state = new ColumnState();
        state.titles = cell.findElements(By.cssSelector(".board-column-expanded .task-board .task-board-title a"))
                .stream().map(e -> e.getText().trim()).collect(Collectors.toList());
        state.background = cell.getCssValue("background-color");
        state.red = LIMIT_RED.equals(state.background);
        state.limitClass = Arrays.asList(cell.getAttribute("class").trim().split("\\s+")).contains("board-task-list-limit");
        // Texto visível do contador "(n/L)": remove os rótulos só para leitores de tela.
        state.counter = (String) ((JavascriptExecutor) driver).executeScript(
                "var s = document.querySelector(arguments[0]);"
                        + "if (!s) return null; var c = s.cloneNode(true);"
                        + "c.querySelectorAll('.ui-helper-hidden-accessible').forEach(function (e) { e.remove(); });"
                        + "return c.textContent.replace(/\\s+/g, '');",
                "th.board-column-header-" + columnId + " .board-column-expanded-header span[title='" + COUNTER_TITLE + "']");
        return state;
    }

    /** Cria a tarefa pelo ícone + do cabeçalho da coluna. Devolve a mensagem de erro exibida, ou null. */
    private String addTask(String columnId, String title) {
        int before = observe(columnId).titles.size();
        driver.findElement(By.cssSelector("th.board-column-header-" + columnId + " .board-add-icon a")).click();
        WebElement field = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("#modal-content form input[name=title]")));
        field.sendKeys(title);
        driver.findElement(By.cssSelector("#modal-content form button[type=submit]")).click();
        try {
            wait.until(d -> d.findElements(By.id("modal-content")).isEmpty()
                    && !d.findElements(By.cssSelector("td.board-column-" + columnId)).isEmpty()
                    && observe(columnId).titles.size() > before);
            return null;
        } catch (org.openqa.selenium.TimeoutException e) {
            List<WebElement> alerts = driver.findElements(By.cssSelector("#modal-content .alert-error, .alert-error"));
            return alerts.isEmpty() ? "tarefa não apareceu na coluna em 15 s" : alerts.get(0).getText().trim();
        }
    }

    private void report(int step, String column, ColumnState s) {
        System.out.printf("passo %d | %-16s | n=%d %s | contador=%s | fundo=%s | classe board-task-list-limit=%s%n",
                step, column, s.titles.size(), s.titles, s.counter, s.background, s.limitClass);
    }

    private void screenshot(String name) throws IOException {
        Path dir = Paths.get(System.getProperty("evidencias.dir", "evidencias"));
        Files.createDirectories(dir);
        Files.write(dir.resolve(name), ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES));
    }

    private static Properties loadProperties() throws IOException {
        Path file = Paths.get(System.getProperty("kanboard.properties", "kanboard.properties"));
        assertTrue(Files.isRegularFile(file),
                "kanboard.properties não encontrado: execute 'python3 fixtures-k3.py' antes do teste");
        Properties properties = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            properties.load(in);
        }
        return properties;
    }
}
