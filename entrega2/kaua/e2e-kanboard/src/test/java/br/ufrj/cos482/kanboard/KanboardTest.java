package br.ufrj.cos482.kanboard;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.List;
import java.util.Properties;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes de sistema E2E do Kanboard v1.2.58 (COS482, Entrega 2, item 4).
 * <p>
 * Caso K4 (Kauã): validação do formulário de nova tarefa.
 * Oráculo: documentação "Tasks", seção Creating Tasks (https://docs.kanboard.org/v1/user/tasks/), e as regras do
 * validador de tarefas da versão sob teste (app/Validator/TaskValidator.php, tag v1.2.58):
 * título obrigatório ("The title is required"), estimativa numérica ("This value must be numeric"),
 * referência com no máximo 191 caracteres ("The maximum length is 191 characters") e data de início não posterior
 * à data de vencimento ("The start date is greater than the end date").
 * <p>
 * Pré-condição: executar {@code python3 fixtures-k4.py}, que sobe uma instância limpa e grava {@code kanboard.properties}.
 */
class KanboardTest {

    private static final String VALID_TITLE = "K4 tarefa valida";
    private static final String REFERENCE_191 = "R".repeat(191);
    private static final String REFERENCE_192 = "R".repeat(192);

    private WebDriver driver;
    private WebDriverWait wait;
    private Properties props;

    @BeforeEach
    void setUp() throws IOException {
        props = loadProperties();
        boolean headless = !"false".equals(System.getProperty("headless"));
        if ("chrome".equalsIgnoreCase(System.getProperty("browser"))) {
            ChromeOptions options = new ChromeOptions();
            if (headless) {
                options.addArguments("--headless=new");
            }
            driver = new ChromeDriver(options);
        } else {
            FirefoxOptions options = new FirefoxOptions();
            if (headless) {
                options.addArguments("-headless");
            }
            // Firefox instalado via snap (Ubuntu): passe o executável real com
            // -Dfirefox.binary=/snap/firefox/current/usr/lib/firefox/firefox -Dwebdriver.gecko.driver=/snap/bin/geckodriver
            String binary = System.getProperty("firefox.binary");
            if (binary != null && !binary.isEmpty()) {
                options.setBinary(binary);
            }
            driver = new FirefoxDriver(options);
        }
        driver.manage().window().setSize(new Dimension(1366, 900));
        wait = new WebDriverWait(driver, Duration.ofSeconds(15));
    }

    @AfterEach
    void tearDown() {
        if (driver != null) {
            driver.quit();
        }
    }

    @Test
    @DisplayName("K4 formulário de nova tarefa rejeita entradas inválidas e aceita a entrada válida")
    void k4NewTaskFormValidation() {
        // Passo 1: autenticar e abrir o quadro vazio do projeto
        login();
        openBoard();
        assertTrue(boardTasks().isEmpty(), "passo 1: o quadro começa sem tarefas");

        // Passo 2 (R1): título vazio -> "The title is required"
        openNewTaskForm();
        submitForm();
        assertFieldError(2, "title", "The title is required");
        assertNoTaskCreated(2);

        // Passo 3 (R2): estimativa com vírgula decimal -> "This value must be numeric"
        openNewTaskForm();
        fill("title", "K4 estimativa com virgula");
        fill("time_estimated", "1,5");
        submitForm();
        assertFieldError(3, "time_estimated", "This value must be numeric");
        assertNoTaskCreated(3);

        // Passo 4 (R3): estimativa com letras -> "This value must be numeric"
        openNewTaskForm();
        fill("title", "K4 estimativa com letras");
        fill("time_estimated", "abc");
        submitForm();
        assertFieldError(4, "time_estimated", "This value must be numeric");
        assertNoTaskCreated(4);

        // Passo 5 (R4): referência com 192 caracteres (limite + 1) -> "The maximum length is 191 characters"
        openNewTaskForm();
        fill("title", "K4 referencia longa");
        fill("reference", REFERENCE_192);
        submitForm();
        assertFieldError(5, "reference", "The maximum length is 191 characters");
        assertNoTaskCreated(5);

        // Passo 6 (R5): data de início posterior à de vencimento -> "The start date is greater than the end date"
        openNewTaskForm();
        fill("title", "K4 datas invertidas");
        fill("date_started", "12/31/2026 10:00");
        fill("date_due", "12/01/2026 10:00");
        submitForm();
        assertFieldError(6, "date_started", "The start date is greater than the end date");
        assertNoTaskCreated(6);

        // Passo 7 (R6, R7): entrada válida no limite (referência com 191 caracteres, estimativa 1.5, datas em ordem)
        openNewTaskForm();
        fill("title", VALID_TITLE);
        fill("time_estimated", "1.5");
        fill("reference", REFERENCE_191);
        fill("date_started", "12/01/2026 10:00");
        fill("date_due", "12/31/2026 10:00");
        submitForm();
        wait.until(d -> boardTasks().contains(VALID_TITLE));
        openBoard();
        assertEquals(List.of(VALID_TITLE), boardTasks(), "passo 7: só a tarefa válida existe no quadro");
        screenshot("k4-passo7-quadro");
        driver.findElement(By.linkText(VALID_TITLE)).click();
        wait.until(ExpectedConditions.titleContains(VALID_TITLE));
        String details = driver.findElement(By.tagName("body")).getText();
        assertTrue(details.contains("Reference: " + REFERENCE_191), "passo 7: referência de 191 caracteres gravada por inteiro");
        assertEquals("1.5 hours", detailValue("Time estimated:"), "passo 7: estimativa 1.5 gravada");
    }

    // ---------------------------------------------------------------- helpers

    private void login() {
        driver.get(props.getProperty("kanboard.url") + "/login");
        driver.findElement(By.name("username")).sendKeys(props.getProperty("kanboard.user"));
        driver.findElement(By.name("password")).sendKeys(props.getProperty("kanboard.password"));
        driver.findElement(By.cssSelector("form button[type=submit]")).click();
        wait.until(ExpectedConditions.titleIs("Dashboard for " + props.getProperty("kanboard.user")));
    }

    private void openBoard() {
        driver.get(props.getProperty("kanboard.url") + "/board/" + props.getProperty("k4.project.id"));
        wait.until(d -> "complete".equals(((JavascriptExecutor) d).executeScript("return document.readyState")));
        assertEquals(props.getProperty("k4.project.name"), driver.getTitle(), "quadro do projeto aberto");
    }

    /** Recarrega o quadro e abre o formulário pelo ícone "+" (Add a new task) da primeira coluna. */
    private void openNewTaskForm() {
        openBoard();
        driver.findElements(By.cssSelector(".board-add-icon a")).get(0).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("#modal-content input[name=title]")));
    }

    private WebElement modalField(String name) {
        return driver.findElement(By.cssSelector("#modal-content [name=" + name + "]"));
    }

    private void fill(String name, String value) {
        WebElement field = modalField(name);
        field.clear();
        field.sendKeys(value);
    }

    private void submitForm() {
        WebElement save = driver.findElement(By.cssSelector("#modal-content button[type=submit]"));
        // Os campos de data abrem um seletor que pode cobrir o botão; o clique via JavaScript evita esse ruído.
        ((JavascriptExecutor) driver).executeScript("arguments[0].click()", save);
    }

    /** Espera o formulário voltar com erro e confere a mensagem exibida logo abaixo do campo informado. */
    private void assertFieldError(int step, String field, String expectedMessage) {
        By errors = By.xpath("//*[@id='modal-content']//*[@name='" + field + "']"
                + "/following-sibling::ul[contains(@class,'form-errors')]/li");
        List<String> messages;
        try {
            messages = wait.until(d -> {
                List<String> texts = d.findElements(errors).stream().map(e -> e.getText().trim()).collect(Collectors.toList());
                return texts.isEmpty() ? null : texts;
            });
        } catch (TimeoutException e) {
            fail("passo " + step + ": o formulário não exibiu erro no campo " + field + " (esperado '" + expectedMessage + "')");
            return;
        }
        screenshot("k4-passo" + step + "-" + field);
        assertTrue(messages.contains(expectedMessage),
                "passo " + step + ": mensagem do campo " + field + " deveria ser '" + expectedMessage + "', mas foi " + messages);
    }

    /** Valor exibido ao lado de um rótulo do resumo da tarefa (lido pelo conteúdo, pois o bloco pode estar recolhido). */
    private String detailValue(String label) {
        WebElement value = driver.findElement(By.xpath(
                "//strong[normalize-space()='" + label + "']/following-sibling::span"));
        return value.getAttribute("textContent").trim();
    }

    /** Salva um print da tela em target/screenshots (evidência da execução). */
    private void screenshot(String name) {
        try {
            Path dir = Files.createDirectories(Paths.get("target", "screenshots"));
            Path png = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE).toPath();
            Files.copy(png, dir.resolve(name + ".png"), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            System.err.println("não foi possível salvar o print " + name + ": " + e.getMessage());
        }
    }

    private void assertNoTaskCreated(int step) {
        openBoard();
        assertTrue(boardTasks().isEmpty(), "passo " + step + ": nenhuma tarefa pode ser criada com entrada inválida");
    }

    private List<String> boardTasks() {
        return driver.findElements(By.cssSelector(".task-board-title a")).stream()
                .map(e -> e.getText().trim())
                .collect(Collectors.toList());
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
