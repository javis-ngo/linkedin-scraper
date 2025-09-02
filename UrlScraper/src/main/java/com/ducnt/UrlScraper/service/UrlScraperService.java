package com.ducnt.UrlScraper.service;

import com.ducnt.UrlScraper.model.UrlQuery;
import com.ducnt.UrlScraper.repository.UrlQueryRepository;
import com.ducnt.UrlScraper.utils.Util;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;
import java.util.Random;


@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class UrlScraperService {

    static Logger logger = LoggerFactory.getLogger(UrlScraperService.class);

    @Value("${google.api.key}")
    @NonFinal
    private String apiKey;

    @Value("${google.cse.id}")
    @NonFinal
    private String cseId;

    static String query = "site:linkedin.com/in/ \"General Manager\" \"Vietnam\"";

    static String BASE_URL = "https://www.googleapis.com/customsearch/v1";
    static int MAX_RESULTS = 100;
    static int RESULTS_PER_PAGE = 10;

    ObjectMapper mapper;
    RestTemplate restTemplate;
    KafkaTemplate<String, String> kafkaTemplate;
    UrlQueryRepository urlQueryRepository;
    ChromeOptions options;
    Random random;

    public void crawlByGoogleAPI() {
        int startIndex = 1;
        int collectedResults = 0;

        logger.info("Performing search: {}", query);

        while (collectedResults < MAX_RESULTS) {
            try {
                String url = String.format("%s?key=%s&cx=%s&q=%s&start=%d&num=%d",
                        BASE_URL, apiKey, cseId, query, startIndex, RESULTS_PER_PAGE);
                String response = restTemplate.getForObject(url, String.class);

                JsonNode root = mapper.readTree(response);
                JsonNode items = root.path("items");

                if (items.isMissingNode() || items.isEmpty()) {
                    logger.info("No more results or an error occurred.");
                    break;
                }

                for (JsonNode item : items) {
                    String href = item.path("link").asText("");
                    if (href.contains("linkedin.com/in/")) {
                        collectedResults++;
                        logger.info("{}. LinkedIn URL: {}", collectedResults, href);
                        kafkaTemplate.send("linkedin-scraper", href);
                        kafkaTemplate.flush();
                    }
                }

                startIndex += RESULTS_PER_PAGE;
                if (startIndex > MAX_RESULTS) {
                    logger.info("Reached maximum result limit.");
                    break;
                }

                Thread.sleep(100); // Delay 0.1s to avoid API rate limit
            } catch (RestClientException e) {
                logger.error("Error calling Google Custom Search API: {}", e.getMessage());
                break;
            } catch (Exception e) {
                logger.error("Unexpected error: {}", e.getMessage());
                break;
            }
        }
    }

    public void crawlBySelenium(String query) {
        // Initialize the driver
        WebDriver driver = new ChromeDriver(options);

        // Hide webdriver property
        ((JavascriptExecutor) driver).executeScript("Object.defineProperty(navigator, 'webdriver', {get: () => undefined})");

        UrlQuery urlQuery = new UrlQuery(query, false, 0);

        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(5));
        try {
            // Navigate to Google
            driver.get("https://www.google.com");

            // Handle cookie consent if present
            try {
                WebElement consentButton = wait.until(
                        ExpectedConditions.elementToBeClickable(
                                By.xpath("//button[contains(text(), 'Accept all') or contains(text(), 'I agree')]")
                        )
                );
                consentButton.click();
            } catch (Exception e) {
                // No consent dialog or timeout
            }

            // Find the search box and perform the search
            WebElement searchBox = driver.findElement(By.name("q"));
            searchBox.sendKeys(query);
            Thread.sleep(3000);
            searchBox.sendKeys(Keys.ENTER);

            while (true) {
                try {
                    wait.until(ExpectedConditions.presenceOfElementLocated(By.className("zReHs")));

                    List<WebElement> results = driver.findElements(By.className("zReHs"));
                    urlQuery.setTotal(results.size());
                    for (WebElement result : results) {
                        String href = result.getAttribute("href");
                        kafkaTemplate.send("linkedin-scraper", query, href);
                        kafkaTemplate.flush();
                    }

                    try {
                        WebElement nextButton = wait.until(
                                ExpectedConditions.elementToBeClickable(By.id("pnnext"))
                        );
                        nextButton.click();
                        Thread.sleep(Util.randomSleepTime(random));
                    } catch (Exception e) {
                        System.out.println("No more pages.");
                        break;
                    }
                } catch (NoSuchElementException e) {
                    System.out.println("No results found.");
                    break;
                }
            }
            urlQuery.setStatus(true);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        } finally {
            urlQueryRepository.save(urlQuery);
            driver.quit();
        }
    }
}
