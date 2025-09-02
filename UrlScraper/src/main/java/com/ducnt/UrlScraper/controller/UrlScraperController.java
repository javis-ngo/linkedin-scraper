package com.ducnt.UrlScraper.controller;

import com.ducnt.UrlScraper.service.UrlScraperService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class UrlScraperController {
    UrlScraperService urlScraperService;
    @GetMapping("/crawl-by-google-api")
    public ResponseEntity<?> crawlByGoogleAPI() {
        urlScraperService.crawlByGoogleAPI();
        return new ResponseEntity<>("Send success", HttpStatus.OK);
    }
    @GetMapping("/crawl-by-selenium")
    public ResponseEntity<?> crawlBySelenium(@RequestParam("query") String query) {
        urlScraperService.crawlBySelenium(query);
        return new ResponseEntity<>("Test success", HttpStatus.OK);
    }
}
