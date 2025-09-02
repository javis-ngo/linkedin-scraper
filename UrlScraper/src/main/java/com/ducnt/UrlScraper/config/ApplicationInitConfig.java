package com.ducnt.UrlScraper.config;

import com.ducnt.UrlScraper.service.UrlScraperService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.openqa.selenium.NotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Configuration
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ApplicationInitConfig {
    static Logger logger = LoggerFactory.getLogger(ApplicationInitConfig.class);

    @Bean
    ApplicationRunner applicationRunner(UrlScraperService urlScraperService) {
        return args -> {
            try {
                String[] countries = {"Vietnam", "ThaiLand", "Singapore", "Philipine", "India"};
                String[] positions = {
                        "Chief Executive Officer",
                        "Managing Director",
                        "Chief Operating Officer",
                        "Chief Financial Officer",
                        "Chief Information Officer",
                        "Chief Marketing Officer",
                        "Chief Technology Officer",
                        "Chief Strategy Officer"
                };

                List<String> searchQueries = Arrays.stream(positions)
                        .flatMap(position -> Arrays.stream(countries)
                                .map(country -> String.format("site:linkedin.com/in/ \"%s\" \"%s\"", position, country)))
                        .collect(Collectors.toList());

                for (String searchQuery : searchQueries) {
                    try {
                        urlScraperService.crawlBySelenium(searchQuery);
                    } catch (Exception ex) {
                        continue;
                    }
                }
            } catch (Exception ex) {
                logger.error(ex.getMessage(), ex);
            }
        };
    }
}
