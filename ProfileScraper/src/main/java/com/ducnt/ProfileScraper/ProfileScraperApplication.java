package com.ducnt.ProfileScraper;

import com.ducnt.ProfileScraper.service.ProfileScraperService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;

@SpringBootApplication
public class ProfileScraperApplication {

    public static void main(String[] args) {
        SpringApplication.run(ProfileScraperApplication.class, args);
    }

//    @KafkaListener(topics = "linkedin-scraper", groupId = "linkedin-scraper-group")
//    public void listen(ConsumerRecord<String, String> message, Acknowledgment acknowledgment) throws InterruptedException {
//        Thread.sleep(10000);
//        System.out.println("Received message: " + message.value());
//    }
}
