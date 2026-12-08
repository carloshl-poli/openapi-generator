package br.ufrj.cos482.kanboard.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Page Object da tela de autenticação do Kanboard (/login).
 * Encapsula apenas localizadores e interações atômicas, sem asserções.
 */
public class LoginPage {

    private static final By USERNAME_INPUT = By.id("form-username");
    private static final By PASSWORD_INPUT = By.id("form-password");
    private static final By SUBMIT_BUTTON = By.cssSelector("form button[type='submit']");

    private final WebDriver driver;
    private final WebDriverWait wait;

    public LoginPage(WebDriver driver, WebDriverWait wait) {
        this.driver = driver;
        this.wait = wait;
    }

    public LoginPage open(String baseUrl) {
        driver.get(baseUrl + "/login");
        wait.until(ExpectedConditions.visibilityOfElementLocated(USERNAME_INPUT));
        return this;
    }

    public LoginPage enterUsername(String username) {
        var field = wait.until(ExpectedConditions.elementToBeClickable(USERNAME_INPUT));
        field.clear();
        field.sendKeys(username);
        return this;
    }

    public LoginPage enterPassword(String password) {
        var field = wait.until(ExpectedConditions.elementToBeClickable(PASSWORD_INPUT));
        field.clear();
        field.sendKeys(password);
        return this;
    }

    public void submitAndWaitForDashboard(String expectedUsername) {
        wait.until(ExpectedConditions.elementToBeClickable(SUBMIT_BUTTON)).click();
        wait.until(ExpectedConditions.titleIs("Dashboard for " + expectedUsername));
    }

    public void loginAs(String baseUrl, String username, String password) {
        open(baseUrl);
        enterUsername(username);
        enterPassword(password);
        submitAndWaitForDashboard(username);
    }

    public String getPageTitle() {
        return driver.getTitle();
    }
}
