package br.ufrj.cos482.kanboard.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.util.List;

/**
 * Page Object da página de detalhes de uma tarefa (/task/{id}).
 * Encapsula leitura de status, coluna atual e ações de abertura/fechamento na barra lateral, sem asserções.
 */
public class TaskDetailPage {

    private static final By TASK_SUMMARY = By.id("task-summary");
    private static final By TASK_TITLE = By.cssSelector("#task-summary h2");
    private static final By STATUS_VALUE = By.xpath("//section[@id='task-summary']//li[strong[contains(normalize-space(.), 'Status:')]]/span");
    private static final By COLUMN_VALUE = By.xpath("//section[@id='task-summary']//li[strong[contains(normalize-space(.), 'Column:')]]/span");
    private static final By OPEN_TASK_LINK = By.cssSelector(".sidebar a[href$='/open']");
    private static final By CLOSE_TASK_LINK = By.cssSelector(".sidebar a[href$='/close']");

    private final WebDriver driver;
    private final WebDriverWait wait;

    public TaskDetailPage(WebDriver driver, WebDriverWait wait) {
        this.driver = driver;
        this.wait = wait;
    }

    public TaskDetailPage open(String baseUrl, int taskId) {
        driver.get(baseUrl + "/task/" + taskId);
        waitForLoaded();
        return this;
    }

    public TaskDetailPage reload() {
        driver.navigate().refresh();
        waitForLoaded();
        return this;
    }

    public String getTaskTitle() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(TASK_TITLE)).getText().trim();
    }

    public String getStatusText() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(STATUS_VALUE)).getText().trim().toLowerCase();
    }

    public String getColumnText() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(COLUMN_VALUE)).getText().trim();
    }

    public boolean isOpenTaskActionVisible() {
        List<WebElement> links = driver.findElements(OPEN_TASK_LINK);
        return !links.isEmpty() && links.get(0).isDisplayed();
    }

    public boolean isCloseTaskActionVisible() {
        List<WebElement> links = driver.findElements(CLOSE_TASK_LINK);
        return !links.isEmpty() && links.get(0).isDisplayed();
    }

    private void waitForLoaded() {
        wait.until(d -> "complete".equals(((JavascriptExecutor) d).executeScript("return document.readyState")));
        wait.until(ExpectedConditions.visibilityOfElementLocated(TASK_SUMMARY));
    }
}
