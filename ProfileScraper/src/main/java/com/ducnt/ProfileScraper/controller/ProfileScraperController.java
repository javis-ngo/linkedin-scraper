package com.ducnt.ProfileScraper.controller;

import com.ducnt.ProfileScraper.service.ProfileScraperService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ProfileScraperController {
    ProfileScraperService service;
    @GetMapping("/export")
    public ResponseEntity<?> test() {
        try {
            service.exportProfilesToExcel();
            return ResponseEntity
                    .ok()
                    .body("Export");
        } catch (Exception e) {
            return ResponseEntity
                    .badRequest()
                    .body("Fail");
        }
    }

    @GetMapping("/test")
    public ResponseEntity<?> test2(@RequestParam("profileUrl") String profileUrl) {
        try {
            service.scrapeProfile(profileUrl);
            return ResponseEntity
                    .ok()
                    .body("Export");
        } catch (Exception e) {
            return ResponseEntity
                    .badRequest()
                    .body("Fail");
        }
    }
}
