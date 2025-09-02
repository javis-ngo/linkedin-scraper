package com.ducnt.ProfileScraper.config;

import lombok.experimental.NonFinal;
import org.openqa.selenium.By;
import org.openqa.selenium.Cookie;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.*;
import java.time.Duration;
import java.util.List;
import java.util.Random;
import java.util.Set;

@Configuration
public class SeleniumConfig {
    @Value("${linkedin.email}")
    private String linkedinEmail;

    @Value("${linkedin.password}")
    private String linkedinPassword;

    @Bean
    public ChromeOptions chromeOptions(Random random) {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");
        options.addArguments("--disable-blink-features=AutomationControlled");
        options.addArguments("--user-agent=Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36");
        options.addArguments("--headless=new");
        options.addArguments(String.format("--window-size=%d,%d", random.nextInt(401) + 1200, random.nextInt(201) + 800));
        options.setExperimentalOption("excludeSwitches", List.of("enable-automation"));
        options.setExperimentalOption("useAutomationExtension", false);
        return options;
    }

    @Bean
    public WebDriver webDriver(ChromeOptions chromeOptions, Random random) throws InterruptedException {
        WebDriver webDriver = new ChromeDriver(chromeOptions);

        webDriver.get("https://www.linkedin.com/login");

        WebDriverWait wait = new WebDriverWait(webDriver, Duration.ofSeconds(10));
        WebElement emailField = wait.until(ExpectedConditions.elementToBeClickable(By.id("username")));
        emailField.sendKeys(linkedinEmail);
        Thread.sleep(random.nextInt(500) + 3500);
        WebElement passwordField = wait.until(ExpectedConditions.elementToBeClickable(By.id("password")));
        passwordField.sendKeys(linkedinPassword);

        WebElement submitButton = wait.until(ExpectedConditions.elementToBeClickable(
                By.cssSelector("button[data-litms-control-urn='login-submit']")));
        submitButton.click();

        wait.until(ExpectedConditions.urlContains("feed"));
        saveCookies(webDriver);
        return webDriver;
    }

//    @Bean
//    public WebDriver webDriver(ChromeOptions chromeOptions, Random random) throws InterruptedException, IOException, ClassNotFoundException {
//        WebDriver webDriver = new ChromeDriver(chromeOptions);
//
//        webDriver.get("https://www.linkedin.com/login");
//
//        WebDriverWait wait = new WebDriverWait(webDriver, Duration.ofSeconds(10));
//
//        FileInputStream fis = new FileInputStream("C:\\Users\\Admin\\Downloads\\cookies.data");
//        ObjectInputStream ois = new ObjectInputStream(fis);
//        Set<Cookie> cookies = (Set<Cookie>) ois.readObject();
//        ois.close();
//        fis.close();
//
//        for (Cookie cookie : cookies) {
//            if (cookie.getDomain().contains("linkedin.com")) {
//                webDriver.manage().addCookie(cookie);
//            }
//        }
//        webDriver.navigate().refresh();
//
//        wait.until(ExpectedConditions.urlContains("feed"));
//        return webDriver;
//    }

    public void saveCookies(WebDriver webDriver) {
        try {
            Set<Cookie> cookies = webDriver.manage().getCookies();
            FileOutputStream fos = new FileOutputStream("C:\\Users\\Admin\\Downloads\\cookies.data");
            ObjectOutputStream oos = new ObjectOutputStream(fos);
            oos.writeObject(cookies);
            oos.close();
            fos.close();
            System.out.println("Cookies saved to " + "C:\\Users\\Admin\\Downloads\\cookies.data");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

}
