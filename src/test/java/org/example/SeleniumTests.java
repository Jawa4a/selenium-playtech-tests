package org.example;

import org.junit.jupiter.api.*;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class SeleniumTests {

    // Class to store job application information
    static class JobItem {
        String position;
        String team;
        String link;

        public JobItem(String position, String team, String link) {
            this.position = position;
            this.team = team;
            this.link = link;
        }

        @Override
        public String toString() {
            return "Position: " + position + "\n" + "Team: " + team + "\n" + "Link: " + link + "\n";
        }
    }

    private static final StringBuilder result = new StringBuilder();
    private static final String BASE_URL = "https://www.playtechpeople.com";
    private static final String LIFE_AT_PLAYTECH_URL = BASE_URL + "/life-at-playtech/";
    private static final String JOBS_URL = BASE_URL + "/jobs-our/?activeLocation=Estonia";
    private WebDriver driver;

    @BeforeEach
    public void setup() {
        driver = new ChromeDriver();
    }

    @AfterEach
    public final void teardown() {
        if (driver != null) {
            driver.quit();
        }
    }

    @Order(1)
    @Test
    void openBrowser() {
        driver.get(BASE_URL);
        assertTrue(Objects.requireNonNull(driver.getTitle()).toLowerCase().contains("playtech"));
    }

    @Order(2)
    @Test
    void findTeams() {
        driver.get(BASE_URL);
        List<WebElement> teams = driver.findElements(By.cssSelector(".team-card > h6 > span"));
        result.append("Number of teams: ").append(teams.size()).append('\n');
        result.append(teams.stream().map(WebElement::getText).toList()).append("\n");
        result.append("\n");
        // The homepage says 12 teams, but only 11 are listed in the "Our teams" section.
        // The visible team cards are used as the source.
        assertEquals(11, teams.size());
    }

    @Order(3)
    @Test
    void listResearchAreas() {
        driver.get(LIFE_AT_PLAYTECH_URL);
        WebElement research = driver.findElement(By.cssSelector("#collapse-6-4-6"));
        List<WebElement> items = research.findElements(By.cssSelector("li li"));
        result.append("Research areas: " + '\n');
        for (WebElement item : items) {
            result.append(item.getAttribute("textContent").trim()).append("\n");
        }
        result.append("\n");
        assertEquals(3, items.size());
    }

    @Order(4)
    @Test
    void findActiveJobs() {
        driver.get(JOBS_URL);

        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));

        List<WebElement> jobs = driver.findElements(By.cssSelector("a.job-item")).stream().filter(WebElement::isDisplayed).toList();

        List<JobItem> jobItems = new ArrayList<>();

        for (WebElement job : jobs) {
            jobItems.add(new JobItem(job.findElement(By.tagName("h6")).getText(), job.findElement(By.cssSelector(".cat-link")).getText(), job.getAttribute("href")));
        }

        JobItem tartu = null;
        JobItem tallinn = null;

        // Go to job application page to check location
        for (JobItem item : jobItems) {
            driver.get(item.link);
            wait.until(webDriver -> ((JavascriptExecutor) webDriver).executeScript("return document.readyState").equals("complete"));
            WebElement body = wait.until(ExpectedConditions.presenceOfElementLocated(By.tagName("body")));

            String pageText = body.getText();
            if (!pageText.contains("I'm interested")) continue;
            if (pageText.contains("Tartu")) tartu = item;
            if (pageText.contains("Tallinn")) tallinn = item;
            if (tartu != null && tallinn != null) break;
        }
        assertNotNull(tartu);
        assertNotNull(tallinn);
        result.append("Position in Tartu: \n").append(tartu);
        result.append("\n");
        result.append("Position in Tallinn: \n").append(tallinn);
        result.append("\n");
    }

    @AfterAll
    void saveResults() throws IOException {
        Files.writeString(Path.of("results.txt"), result.toString());
    }
}
