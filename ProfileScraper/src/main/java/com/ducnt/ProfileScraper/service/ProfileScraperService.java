package com.ducnt.ProfileScraper.service;

import com.ducnt.ProfileScraper.model.Profile;
import com.ducnt.ProfileScraper.repository.ProfileRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.openqa.selenium.By;
import org.openqa.selenium.Cookie;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.model.ScanEnhancedRequest;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

import java.io.*;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ProfileScraperService {

    static Logger logger = LoggerFactory.getLogger(ProfileScraperService.class);
    static String EXPORT_PATH = "C:\\Users\\Admin\\Downloads\\profiles.xlsx";

    ProfileRepository profileRepository;
    WebDriver webDriver;
    DynamoDbTable<Profile> profileTable;
    Random random;

    @Value("${linkedin.email}")
    @NonFinal
    private String linkedinEmail;

    @Value("${linkedin.password}")
    @NonFinal
    private String linkedinPassword;

    public WebDriver loadWebDriver(ChromeOptions chromeOptions) throws InterruptedException, IOException, ClassNotFoundException {
        WebDriver webDriver = new ChromeDriver(chromeOptions);

        webDriver.get("https://www.linkedin.com/login");

        WebDriverWait wait = new WebDriverWait(webDriver, Duration.ofSeconds(10));

        FileInputStream fis = new FileInputStream("C:\\Users\\Admin\\Downloads\\cookies.data");
        ObjectInputStream ois = new ObjectInputStream(fis);
        Set<Cookie> cookies = (Set<Cookie>) ois.readObject();
        ois.close();
        fis.close();

        for (Cookie cookie : cookies) {
            if (cookie.getDomain().contains("linkedin.com")) {
                webDriver.manage().addCookie(cookie);
            }
        }
        webDriver.navigate().refresh();

        wait.until(ExpectedConditions.urlContains("feed"));
        return webDriver;
    }

    @KafkaListener(topics = "linkedin-scraper", groupId = "linkedin-scraper-group")
    @Async
    public void scrapeProfile(ConsumerRecord<String, String> message, Acknowledgment acknowledgment) {

        String profileUrl = message.value();
        String jobQuery = message.key();
        logger.info("Received message: {}", message.value());

        WebDriverWait wait = new WebDriverWait(webDriver, Duration.ofSeconds(10));
        List<String> experienceStrings = new ArrayList<>();
        try {
            Thread.sleep(random.nextInt(5000 - 1000 + 1) + 1000);
            webDriver.get(profileUrl);

            Profile profile = new Profile();
            profile.setProfileUrl(profileUrl);
            profile.setJobQuery(jobQuery);
            try {
                profile.setFullName(wait.until(ExpectedConditions.visibilityOfElementLocated(
                        By.cssSelector("div[class*='vDCImNDwkHkjLxMlpaboFjTwjDxEGoDjLJuw'] h1[class*='t-24 v-align-middle break-words']"))).getText().trim());
            } catch (Exception e) {
                logger.warn("Failed to get full name: {}", profileUrl);
            }

            try {
                profile.setJobHeadLine(wait.until(ExpectedConditions.visibilityOfElementLocated(
                        By.cssSelector("div[class*='vDCImNDwkHkjLxMlpaboFjTwjDxEGoDjLJuw'] div.text-body-medium.break-words"))).getText().trim());
            } catch (Exception e) {
                logger.warn("Failed to get job title: {}", profileUrl);
            }

            try {
                profile.setAbout(wait.until(ExpectedConditions.visibilityOfElementLocated(
                        By.cssSelector("div.inline-show-more-text--is-collapsed.inline-show-more-text--is-collapsed-with-line-clamp.full-width > span[aria-hidden='true']"))).getText().trim());
            } catch (Exception e) {
                logger.warn("Failed to get about: {}", profileUrl);
            }

            try {
                profile.setCurrentJobDuration(wait.until(ExpectedConditions.visibilityOfElementLocated(
                        By.cssSelector("div[class*='display-flex flex-row justify-space-between'] a[class*='optional-action-target-wrapper'] span.pvs-entity__caption-wrapper + span.visually-hidden"))).getText().trim());
            } catch (Exception e) {
                logger.warn("Failed to get current job duration: {}", profileUrl);
            }

            try {
                profile.setCurrentCompanyName(wait.until(ExpectedConditions.visibilityOfElementLocated(
                        By.cssSelector("ul li span.t-14.t-normal span.visually-hidden"))).getText().trim());
            } catch (Exception e) {
                logger.warn("Failed to get current company name: {}", profileUrl);
            }

            try {
                WebElement companyLink = wait.until(ExpectedConditions.visibilityOfElementLocated(
                        By.cssSelector("ul li a[data-field='experience_company_logo']")));
                profile.setCompanyLinkedinWeb(companyLink.getAttribute("href"));
            } catch (Exception e) {
                logger.warn("Failed to get company LinkedIn web: {}", profileUrl);
            }

            try {
                List<WebElement> experienceItems = wait.until(ExpectedConditions.presenceOfAllElementsLocatedBy(
                        By.cssSelector("div[class*='vIdCbHbSRtdRkGKqSkNnlXGbirFXfCLyCI'] > ul[class*='ORngdJjvApwhHlNrrddVFYxheAlHSzYhmcgbBI'] > li.artdeco-list__item")));
                for (WebElement item : experienceItems) {
                    String position = "";
                    String companyName = "";
                    String duration = "";
                    try {
                        position = item.findElement(By.cssSelector("div.mr1.hoverable-link-text.t-bold > span"))
                                .getText().trim();
                    } catch (Exception ignored) {
                    }

                     try {
                         companyName = item.findElement(By.cssSelector("span.t-14.t-normal > span"))
                                 .getText().trim();
                     } catch (Exception ignored) {
                     }

                     try {
                         duration = item.findElement(By.cssSelector("span.t-14.t-normal > span.pvs-entity__caption-wrapper"))
                                 .getText().trim();
                     } catch (Exception ignored) {
                     }

                    String experienceString = String.format("- %s | %s | %s", position, companyName, duration);
                    experienceStrings.add(experienceString);
                }
            } catch (Exception e) {
                logger.warn("Failed to get experiences web: {}", profileUrl);
            }
            profile.setExperiences(String.join("\n", experienceStrings));

            profileRepository.save(profile);
        } catch (ConditionalCheckFailedException e) {
            logger.error("Failed to create profile: {}", profileUrl);
            acknowledgment.acknowledge();
        } catch (Exception e) {
            logger.error("Internal server error: {}", profileUrl);
            acknowledgment.acknowledge();
        }  finally {
            acknowledgment.acknowledge();
            logger.info("WebDriver closed for profile: {}", profileUrl);
        }
    }

    public void scrapeProfile(String profileUrl) {
        String jobQuery = "test";

        WebDriverWait wait = new WebDriverWait(webDriver, Duration.ofSeconds(10));
        List<String> experienceStrings = new ArrayList<>();
        try {
            Thread.sleep(random.nextInt(2000 - 1000 + 1) + 1000);
            webDriver.get(profileUrl);

            Profile profile = new Profile();
            profile.setProfileUrl(profileUrl);
            profile.setJobQuery(jobQuery);
            try {
                profile.setFullName(wait.until(ExpectedConditions.visibilityOfElementLocated(
                        By.cssSelector("div[class*='vDCImNDwkHkjLxMlpaboFjTwjDxEGoDjLJuw'] h1[class*='t-24 v-align-middle break-words']"))).getText().trim());
            } catch (Exception e) {
                logger.warn("Failed to get full name: {}", profileUrl);
            }

            try {
                profile.setJobHeadLine(wait.until(ExpectedConditions.visibilityOfElementLocated(
                        By.cssSelector("div[class*='vDCImNDwkHkjLxMlpaboFjTwjDxEGoDjLJuw'] div.text-body-medium.break-words"))).getText().trim());
            } catch (Exception e) {
                logger.warn("Failed to get job title: {}", profileUrl);
            }

            try {
                profile.setAbout(wait.until(ExpectedConditions.visibilityOfElementLocated(
                        By.cssSelector("div.inline-show-more-text--is-collapsed.inline-show-more-text--is-collapsed-with-line-clamp.full-width > span[aria-hidden='true']"))).getText().trim());
            } catch (Exception e) {
                logger.warn("Failed to get about: {}", profileUrl);
            }

            try {
                profile.setCurrentJobDuration(wait.until(ExpectedConditions.visibilityOfElementLocated(
                        By.cssSelector("div[class*='display-flex flex-row justify-space-between'] a[class*='optional-action-target-wrapper'] span.pvs-entity__caption-wrapper + span.visually-hidden"))).getText().trim());
            } catch (Exception e) {
                logger.warn("Failed to get current job duration: {}", profileUrl);
            }

            try {
                profile.setCurrentCompanyName(wait.until(ExpectedConditions.visibilityOfElementLocated(
                        By.cssSelector("ul li span.t-14.t-normal span.visually-hidden"))).getText().trim());
            } catch (Exception e) {
                logger.warn("Failed to get current company name: {}", profileUrl);
            }

            try {
                WebElement companyLink = wait.until(ExpectedConditions.visibilityOfElementLocated(
                        By.cssSelector("ul li a[data-field='experience_company_logo']")));
                profile.setCompanyLinkedinWeb(companyLink.getAttribute("href"));
            } catch (Exception e) {
                logger.warn("Failed to get company LinkedIn web: {}", profileUrl);
            }

            try {
                List<WebElement> experienceItems = wait.until(ExpectedConditions.presenceOfAllElementsLocatedBy(
                        By.cssSelector("div[class*='vIdCbHbSRtdRkGKqSkNnlXGbirFXfCLyCI'] > ul[class*='ORngdJjvApwhHlNrrddVFYxheAlHSzYhmcgbBI'] > li.artdeco-list__item")));
                for (WebElement item : experienceItems) {
                    String position = "";
                    String companyName = "";
                    String duration = "";
                    try {
                        position = item.findElement(By.cssSelector("div.mr1.hoverable-link-text.t-bold > span"))
                                .getText().trim();
                    } catch (Exception ignored) {
                    }

                    try {
                        companyName = item.findElement(By.cssSelector("span.t-14.t-normal > span"))
                                .getText().trim();
                    } catch (Exception ignored) {
                    }

                    try {
                        duration = item.findElement(By.cssSelector("span.t-14.t-normal > span.pvs-entity__caption-wrapper"))
                                .getText().trim();
                    } catch (Exception ignored) {
                    }

                    String experienceString = String.format("- %s | %s | %s", position, companyName, duration);
                    experienceStrings.add(experienceString);
                }
            } catch (Exception e) {
                logger.warn("Failed to get experiences web: {}", profileUrl);
            }
            profile.setExperiences(String.join("\n", experienceStrings));

            profileRepository.save(profile);
        } catch (ConditionalCheckFailedException e) {
            logger.error("Failed to create profile: {}", profileUrl);
        } catch (Exception e) {
            logger.error("Internal server error: {}", profileUrl);
        }  finally {
            webDriver.quit();
            logger.info("WebDriver closed for profile: {}", profileUrl);
        }
    }

    public void exportProfilesToExcel() throws IOException {
        // Tạo workbook sử dụng SXSSF để tối ưu bộ nhớ
        try (SXSSFWorkbook workbook = new SXSSFWorkbook(100)) { // Flush sau mỗi 100 dòng
            Sheet sheet = workbook.createSheet("Profiles");

            // Tạo header
            Row headerRow = sheet.createRow(0);
            String[] headers = {"ProfileUrl", "FullName", "About", "JobHeadLine", "CurrentCompanyName",
                    "CompanyLinkedinWeb", "CurrentJobDuration", "Experiences"};
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                CellStyle headerStyle = workbook.createCellStyle();
                Font font = workbook.createFont();
                font.setBold(true);
                headerStyle.setFont(font);
                cell.setCellStyle(headerStyle);
            }

            // Đọc dữ liệu từ DynamoDB
            int rowNum = 1;
            ScanEnhancedRequest scanRequest = ScanEnhancedRequest.builder()
                    .limit(100) // Batch size để giảm RCU
                    .build();

            // Sử dụng iterator để xử lý dữ liệu theo trang
            for (Profile profile : profileTable.scan(scanRequest).items()) {
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(profile.getProfileUrl());
                row.createCell(1).setCellValue(profile.getFullName());
                row.createCell(2).setCellValue(profile.getAbout());
                row.createCell(3).setCellValue(profile.getJobHeadLine());
                row.createCell(4).setCellValue(profile.getCurrentCompanyName());
                row.createCell(5).setCellValue(profile.getCompanyLinkedinWeb());
                row.createCell(6).setCellValue(profile.getCurrentJobDuration());
                row.createCell(7).setCellValue(profile.getExperiences());
            }

            Path filePath = Paths.get(EXPORT_PATH);
            try (FileOutputStream fileOut = new FileOutputStream(filePath.toFile())) {
                workbook.write(fileOut);
            }

            workbook.dispose();
        }
    }


}
