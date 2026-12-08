import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import org.junit.jupiter.api.AfterEach;
import org.openqa.selenium.By;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

abstract class BrowserTest {
    FirefoxDriver browser;
    WebDriverWait wait;
    String base;
    final Path evidenceDir = Path.of(System.getProperty("cos482.runEvidenceDir"));

    void start(int port) {
        base = "http://127.0.0.1:" + port;
        var options = new FirefoxOptions().addArguments("-headless");
        options.addPreference("intl.accept_languages", "en-US,en");
        browser = new FirefoxDriver(options);
        var capabilities = browser.getCapabilities();
        System.out.printf("Firefox %s | geckodriver %s%n",
            capabilities.getBrowserVersion(), capabilities.getCapability("moz:geckodriverVersion"));
        browser.manage().window().setSize(new Dimension(1450, 1000));
        wait = new WebDriverWait(browser, Duration.ofSeconds(8));
    }

    @AfterEach
    void closeBrowser() throws Exception {
        if (browser == null) {
            return;
        }
        try {
            evidence("k1-final");
            Files.writeString(evidenceDir.resolve("k1-final.html"), browser.getPageSource());
        } finally {
            browser.quit();
        }
    }

    void open(String path) {
        browser.get(base + path);
    }

    WebElement show(By by) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(by));
    }

    void click(By by) {
        wait.until(ExpectedConditions.elementToBeClickable(by)).click();
    }

    void fill(String css, String value) {
        var input = show(By.cssSelector(css));
        input.clear();
        input.sendKeys(value);
    }

    void evidence(String name) throws Exception {
        Files.createDirectories(evidenceDir);
        Files.write(evidenceDir.resolve(name + ".png"), browser.getScreenshotAs(OutputType.BYTES));
    }
}
