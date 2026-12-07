package br.ufrj.cos482.kanboard;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes de sistema E2E do Kanboard v1.2.58 (COS482, Entrega 2, item 4).
 * <p>
 * Caso K2 (Gabriel Pires): busca avançada de tarefas por status e responsável.
 * Oráculo: documentação "Advanced Search Syntax" (https://docs.kanboard.org/v1/user/search/):
 * {@code status:open}, {@code status:closed}, {@code assignee:me}, {@code assignee:nobody} e {@code project:<nome>};
 * critérios separados por espaço são combinados (todos precisam ser satisfeitos).
 * <p>
 * Pré-condição: executar {@code python3 fixtures-k2.py}, que sobe uma instância limpa e grava {@code kanboard.properties}.
 */
class KanboardTest {

    private static final String OPEN_MINE = "K2 open mine";
    private static final String OPEN_NOBODY = "K2 open nobody";
    private static final String CLOSED_MINE = "K2 closed mine";
    private static final String OTHER_PROJECT = "K2 other project";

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
        // Firefox instalado via snap (Ubuntu): /usr/bin/firefox é um script; passe o executável real com
        // -Dfirefox.binary=/snap/firefox/current/usr/lib/firefox/firefox -Dwebdriver.gecko.driver=/snap/bin/geckodriver
        String binary = System.getProperty("firefox.binary");
        if (binary != null && !binary.isEmpty()) {
            options.setBinary(binary);
        }
        driver = new FirefoxDriver(options);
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
    @DisplayName("K2 busca avançada filtra as tarefas por status e responsável")
    void k2AdvancedSearchFiltersByStatusAndAssignee() {
        String project = props.getProperty("k2.project.name");

        // Passo 1: autenticar e chegar ao dashboard, que tem o campo de busca
        login();
        assertEquals("Dashboard for admin", driver.getTitle(), "passo 1: dashboard do admin");
        assertTrue(driver.findElement(By.name("search")).isDisplayed(), "passo 1: campo Search disponível");

        // Passo 2 (R1): status:open -> só as tarefas abertas do projeto
        assertSearch(2, "project:" + project + " status:open", OPEN_MINE, OPEN_NOBODY);

        // Passo 3 (R2): status:closed -> só a tarefa fechada
        assertSearch(3, "project:" + project + " status:closed", CLOSED_MINE);

        // Passo 4 (R3): assignee:me -> tarefas do admin, abertas ou fechadas
        assertSearch(4, "project:" + project + " assignee:me", OPEN_MINE, CLOSED_MINE);

        // Passo 5 (R4): assignee:nobody -> só a tarefa sem responsável
        assertSearch(5, "project:" + project + " assignee:nobody", OPEN_NOBODY);

        // Passo 6 (R5): status:open assignee:me -> interseção dos dois critérios
        assertSearch(6, "project:" + project + " status:open assignee:me", OPEN_MINE);

        // Passo 7 (R6): combinação sem tarefa correspondente -> "Nothing found."
        assertSearch(7, "project:" + project + " status:closed assignee:nobody");
        assertEquals("Nothing found.", driver.findElement(By.cssSelector("section.page .alert")).getText().trim(),
                "passo 7: mensagem de busca vazia");
    }

    // ---------------------------------------------------------------- helpers

    private void login() {
        driver.get(props.getProperty("kanboard.url") + "/login");
        driver.findElement(By.name("username")).sendKeys(props.getProperty("kanboard.user"));
        driver.findElement(By.name("password")).sendKeys(props.getProperty("kanboard.password"));
        driver.findElement(By.cssSelector("form button[type=submit]")).click();
        wait.until(ExpectedConditions.titleIs("Dashboard for admin"));
    }

    /** Digita a consulta no campo Search, envia com Enter e confere exatamente as tarefas listadas. */
    private void assertSearch(int step, String query, String... expectedTitles) {
        WebElement search = wait.until(ExpectedConditions.elementToBeClickable(By.name("search")));
        search.clear();
        search.sendKeys(query + Keys.ENTER);
        String encoded = URLEncoder.encode(query, StandardCharsets.UTF_8);
        wait.until(d -> d.getCurrentUrl().contains("search=" + encoded)
                && "complete".equals(((JavascriptExecutor) d).executeScript("return document.readyState")));

        Set<String> listed = driver.findElements(By.cssSelector(".table-list-row .table-list-title a")).stream()
                .map(e -> e.getText().trim())
                .collect(Collectors.toSet());
        Set<String> expected = new HashSet<>(Arrays.asList(expectedTitles));
        assertEquals(expected, listed, "passo " + step + ": tarefas listadas para '" + query + "'");
        assertFalse(listed.contains(OTHER_PROJECT), "passo " + step + ": tarefa de outro projeto listada");

        List<WebElement> counter = driver.findElements(By.cssSelector(".table-list-header-count"));
        if (expected.isEmpty()) {
            assertEquals(Collections.emptyList(), counter, "passo " + step + ": contador exibido sem resultados");
        } else {
            String suffix = expected.size() == 1 ? " task" : " tasks";
            assertEquals(expected.size() + suffix, counter.get(0).getText().trim(),
                    "passo " + step + ": contador de resultados");
        }
    }

    private static Properties loadProperties() throws IOException {
        Path file = Paths.get(System.getProperty("kanboard.properties", "kanboard.properties"));
        assertTrue(Files.isRegularFile(file),
                "kanboard.properties não encontrado: execute 'python3 fixtures-k2.py' antes do teste");
        Properties properties = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            properties.load(in);
        }
        return properties;
    }
}
