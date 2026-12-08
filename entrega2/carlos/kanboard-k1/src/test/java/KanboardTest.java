import java.nio.file.Files;
import java.util.Properties;

import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KanboardTest extends BrowserTest {
    private void login(int port) {
        start(port);
        open("/");
        fill("#form-username", "admin");
        fill("#form-password", "admin");
        click(By.cssSelector("button[type=submit]"));
    }

    @Test
    void k1CloseCompletesSubtasks() throws Exception {
        var fixture = new Properties();
        var fixturePath = evidenceDir.resolve("kanboard.properties");
        assertTrue(Files.isRegularFile(fixturePath),
            () -> "Execute python run-k1.py para preparar o ambiente. Arquivo esperado em " + fixturePath);
        try (var stream = Files.newInputStream(fixturePath)) {
            fixture.load(stream);
        }
        login(Integer.parseInt(fixture.getProperty("k1.port")));
        int taskId = Integer.parseInt(fixture.getProperty("k1.task"));
        open("/?controller=TaskViewController&action=show&task_id=" + taskId);

        var closeTask = By.linkText("Close this task");
        show(closeTask);
        evidence("k1-inicial");
        assertStates("inicial", "open", "Subtask not started", "Subtask currently in progress");

        click(closeTask);
        var confirm = By.xpath("//*[self::button or self::a][normalize-space(.)='Yes']");
        show(confirm);
        evidence("k1-confirmacao");
        click(confirm);

        var reopenTask = By.linkText("Open this task");
        show(reopenTask);
        browser.navigate().refresh();
        show(reopenTask);
        assertStates("após recarga", "closed", "Subtask completed", "Subtask completed");
    }

    private void assertStates(String step, String expectedParent, String expectedTodo, String expectedStarted) {
        String title = show(By.cssSelector("#task-summary h2")).getText();
        String parent = show(By.id("task-summary")).getText().lines()
            .map(String::strip)
            .filter(line -> line.startsWith("Status: "))
            .findFirst().orElse("");
        var subtasks = show(By.cssSelector(".subtasks-table"));
        String todo = subtasks.findElement(By.linkText("K1 todo")).getDomAttribute("title");
        String started = subtasks.findElement(By.linkText("K1 started")).getDomAttribute("title");

        System.out.printf("CT-K1 %s | %s: %s | K1 todo: %s | K1 started: %s%n",
            step, title, parent, todo, started);
        assertAll(step,
            () -> assertEquals("K1 parent", title, "Título da tarefa pai"),
            () -> assertEquals("Status: " + expectedParent, parent, "K1 parent"),
            () -> assertEquals(expectedTodo, todo, "K1 todo"),
            () -> assertEquals(expectedStarted, started, "K1 started"));
    }
}
