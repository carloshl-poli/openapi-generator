package br.ufrj.cos482.kanboard.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Page Object da tela de busca global de tarefas do Kanboard.
 * Encapsula execução de consultas e leitura dos títulos retornados, sem asserções.
 */
public class SearchPage {

    private static final By SEARCH_INPUT = By.id("form-search");
    private static final By RESULT_TITLES = By.cssSelector(".table-list-row .table-list-title a");
    private static final By RESULT_COUNTER = By.cssSelector(".table-list-header-count");
    private static final By EMPTY_ALERT = By.cssSelector("section.page .alert");

    private final WebDriver driver;
    private final WebDriverWait wait;

    public SearchPage(WebDriver driver, WebDriverWait wait) {
        this.driver = driver;
        this.wait = wait;
    }

    public SearchPage open(String baseUrl) {
        driver.get(baseUrl + "/?controller=SearchController&action=index");
        wait.until(ExpectedConditions.visibilityOfElementLocated(SEARCH_INPUT));
        return this;
    }

    public SearchPage search(String query) {
        WebElement input = wait.until(ExpectedConditions.elementToBeClickable(SEARCH_INPUT));
        input.clear();
        input.sendKeys(query + Keys.ENTER);
        wait.until(ExpectedConditions.stalenessOf(input));
        wait.until(d -> "complete".equals(((JavascriptExecutor) d).executeScript("return document.readyState")));
        wait.until(ExpectedConditions.attributeToBe(SEARCH_INPUT, "value", query));
        return this;
    }

    public Set<String> getListedTaskTitles() {
        return driver.findElements(RESULT_TITLES).stream()
                .map(el -> el.getText().trim())
                .collect(Collectors.toSet());
    }

    public Optional<String> getResultCounterText() {
        List<WebElement> counters = driver.findElements(RESULT_COUNTER);
        return counters.isEmpty() ? Optional.empty() : Optional.of(counters.get(0).getText().trim());
    }

    public Optional<String> getEmptyAlertText() {
        List<WebElement> alerts = driver.findElements(EMPTY_ALERT);
        return alerts.isEmpty() ? Optional.empty() : Optional.of(alerts.get(0).getText().trim());
    }
}
