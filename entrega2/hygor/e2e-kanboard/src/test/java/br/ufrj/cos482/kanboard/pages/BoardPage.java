package br.ufrj.cos482.kanboard.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Page Object do quadro Kanban (Board) de um projeto no Kanboard (/board/{id}).
 * Encapsula consultas de visibilidade de cartões por coluna e movimentação entre colunas, sem asserções.
 */
public class BoardPage {

    private static final By BOARD_TABLE = By.id("board");

    private final WebDriver driver;
    private final WebDriverWait wait;

    public BoardPage(WebDriver driver, WebDriverWait wait) {
        this.driver = driver;
        this.wait = wait;
    }

    public BoardPage open(String baseUrl, int projectId) {
        driver.get(baseUrl + "/board/" + projectId);
        waitForBoardLoaded();
        return this;
    }

    public BoardPage reload() {
        driver.navigate().refresh();
        waitForBoardLoaded();
        return this;
    }

    public boolean isTaskVisibleOnBoard(int taskId) {
        List<WebElement> cards = driver.findElements(taskCardLocator(taskId));
        return !cards.isEmpty() && cards.get(0).isDisplayed();
    }

    public boolean isTaskVisibleInColumn(int taskId, int columnId) {
        List<WebElement> cards = driver.findElements(taskCardInColumnLocator(taskId, columnId));
        return !cards.isEmpty() && cards.get(0).isDisplayed();
    }

    public List<String> getVisibleTaskTitlesInColumn(int columnId) {
        By titlesInColumn = By.cssSelector("td.board-column-" + columnId + " .board-column-expanded .task-board-title a");
        return driver.findElements(titlesInColumn).stream()
                .map(el -> el.getText().trim())
                .collect(Collectors.toList());
    }

    /**
     * Arrasta o cartão da tarefa (pela área sem links .task-board-icons) até a lista expandida
     * da coluna de destino usando Selenium Actions e aguarda de forma explícita a conclusão da
     * atualização assíncrona (AJAX BoardAjaxController::save) no quadro.
     */
    public BoardPage dragTaskToColumn(int taskId, int sourceColumnId, int targetColumnId, boolean expectRemovedFromOpenBoard) {
        WebElement dragHandle = wait.until(ExpectedConditions.visibilityOfElementLocated(taskDragHandleLocator(taskId)));
        WebElement targetList = wait.until(ExpectedConditions.visibilityOfElementLocated(expandedColumnTaskListLocator(targetColumnId)));

        new Actions(driver)
                .moveToElement(dragHandle)
                .clickAndHold(dragHandle)
                .moveByOffset(15, 0)
                .moveToElement(targetList)
                .moveByOffset(2, 2)
                .release()
                .perform();

        if (expectRemovedFromOpenBoard) {
            wait.until(d -> d.findElements(taskCardLocator(taskId)).isEmpty());
        } else {
            wait.until(ExpectedConditions.visibilityOfElementLocated(taskCardInColumnLocator(taskId, targetColumnId)));
            wait.until(d -> d.findElements(taskCardInColumnLocator(taskId, sourceColumnId)).isEmpty());
        }
        waitForBoardLoaded();
        return this;
    }

    private void waitForBoardLoaded() {
        wait.until(d -> "complete".equals(((JavascriptExecutor) d).executeScript("return document.readyState")));
        wait.until(ExpectedConditions.visibilityOfElementLocated(BOARD_TABLE));
    }

    private static By taskCardLocator(int taskId) {
        return By.cssSelector(".task-board[data-task-id='" + taskId + "']");
    }

    private static By taskDragHandleLocator(int taskId) {
        return By.cssSelector(".task-board[data-task-id='" + taskId + "'] .task-board-icons");
    }

    private static By taskCardInColumnLocator(int taskId, int columnId) {
        return By.cssSelector("td.board-column-" + columnId + " .task-board[data-task-id='" + taskId + "'][data-column-id='" + columnId + "']");
    }

    private static By expandedColumnTaskListLocator(int columnId) {
        return By.cssSelector("td.board-column-" + columnId + " .board-task-list.board-column-expanded");
    }
}
