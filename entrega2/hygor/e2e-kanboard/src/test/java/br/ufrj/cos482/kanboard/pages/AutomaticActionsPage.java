package br.ufrj.cos482.kanboard.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.util.ArrayList;
import java.util.List;

/**
 * Page Object da tela de Ações Automáticas de um projeto no Kanboard (/project/{id}/actions).
 * Encapsula o assistente de criação de ação automática (Ação -> Evento -> Parâmetro)
 * e a leitura das regras configuradas na tabela do projeto, sem asserções.
 */
public class AutomaticActionsPage {

    public static final String ACTION_CLOSE_TASK = "\\Kanboard\\Action\\TaskCloseColumn";
    public static final String EVENT_MOVE_COLUMN = "task.move.column";

    private static final By ADD_ACTION_LINK = By.cssSelector(".sidebar-content a[href$='/action/create']");
    private static final By MODAL_BOX = By.id("modal-box");
    private static final By ACTION_SELECT = By.cssSelector("#modal-box select#form-action_name");
    private static final By EVENT_SELECT = By.cssSelector("#modal-box select#form-event_name");
    private static final By COLUMN_SELECT = By.cssSelector("#modal-box select[name*='column_id']");
    private static final By MODAL_SUBMIT_BUTTON = By.cssSelector("#modal-box button[type='submit']");
    private static final By ACTIONS_TABLE_ROWS = By.cssSelector(".sidebar-content table.table-scrolling tr");
    private static final By ACTIONS_TABLE_DATA_CELL = By.cssSelector(".sidebar-content table.table-scrolling td");

    private final WebDriver driver;
    private final WebDriverWait wait;

    public AutomaticActionsPage(WebDriver driver, WebDriverWait wait) {
        this.driver = driver;
        this.wait = wait;
    }

    public AutomaticActionsPage open(String baseUrl, int projectId) {
        driver.get(baseUrl + "/project/" + projectId + "/actions");
        waitForPageReady();
        wait.until(ExpectedConditions.elementToBeClickable(ADD_ACTION_LINK));
        return this;
    }

    public AutomaticActionsPage reload() {
        driver.navigate().refresh();
        waitForPageReady();
        wait.until(ExpectedConditions.elementToBeClickable(ADD_ACTION_LINK));
        return this;
    }

    public AutomaticActionsPage openNewActionModal() {
        wait.until(ExpectedConditions.elementToBeClickable(ADD_ACTION_LINK)).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(ACTION_SELECT));
        return this;
    }

    public AutomaticActionsPage selectActionAndProceed(String actionValue) {
        WebElement selectElement = wait.until(ExpectedConditions.visibilityOfElementLocated(ACTION_SELECT));
        new Select(selectElement).selectByValue(actionValue);
        wait.until(ExpectedConditions.elementToBeClickable(MODAL_SUBMIT_BUTTON)).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(EVENT_SELECT));
        return this;
    }

    public AutomaticActionsPage selectEventAndProceed(String eventValue) {
        WebElement selectElement = wait.until(ExpectedConditions.visibilityOfElementLocated(EVENT_SELECT));
        new Select(selectElement).selectByValue(eventValue);
        wait.until(ExpectedConditions.elementToBeClickable(MODAL_SUBMIT_BUTTON)).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(COLUMN_SELECT));
        return this;
    }

    public AutomaticActionsPage selectColumnParameterAndSave(String columnVisibleText) {
        WebElement selectElement = wait.until(ExpectedConditions.visibilityOfElementLocated(COLUMN_SELECT));
        new Select(selectElement).selectByVisibleText(columnVisibleText);
        wait.until(ExpectedConditions.elementToBeClickable(MODAL_SUBMIT_BUTTON)).click();
        wait.until(ExpectedConditions.invisibilityOfElementLocated(MODAL_BOX));
        waitForPageReady();
        wait.until(ExpectedConditions.visibilityOfElementLocated(ACTIONS_TABLE_DATA_CELL));
        return this;
    }

    public AutomaticActionsPage configureCloseTaskOnMoveToColumn(String columnVisibleText) {
        openNewActionModal();
        selectActionAndProceed(ACTION_CLOSE_TASK);
        selectEventAndProceed(EVENT_MOVE_COLUMN);
        selectColumnParameterAndSave(columnVisibleText);
        return this;
    }

    /**
     * Cada regra automática no Kanboard v1.2.58 ocupa um par de linhas consecutivas em
     * {@code table.table-scrolling}: uma linha {@code <th>} com o nome da ação e a linha
     * {@code <td>} imediatamente seguinte com evento e parâmetros.
     */
    public List<String> getConfiguredRuleSummaries() {
        List<WebElement> rows = driver.findElements(ACTIONS_TABLE_ROWS);
        List<String> summaries = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            WebElement row = rows.get(i);
            if (!row.findElements(By.tagName("th")).isEmpty()) {
                StringBuilder combined = new StringBuilder(row.getText());
                if (i + 1 < rows.size() && !rows.get(i + 1).findElements(By.tagName("td")).isEmpty()) {
                    combined.append(' ').append(rows.get(i + 1).getText());
                    i++;
                }
                String normalized = combined.toString().replaceAll("\\s+", " ").trim();
                if (!normalized.isEmpty()) {
                    summaries.add(normalized);
                }
            }
        }
        return summaries;
    }

    public boolean hasConfiguredRuleContaining(String... expectedFragments) {
        return getConfiguredRuleSummaries().stream().anyMatch(ruleText -> {
            String normalized = ruleText.toLowerCase();
            for (String fragment : expectedFragments) {
                if (!normalized.contains(fragment.toLowerCase())) {
                    return false;
                }
            }
            return true;
        });
    }

    private void waitForPageReady() {
        wait.until(d -> "complete".equals(((JavascriptExecutor) d).executeScript("return document.readyState")));
    }
}
