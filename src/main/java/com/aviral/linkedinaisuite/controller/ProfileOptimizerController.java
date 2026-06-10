package com.aviral.linkedinaisuite.controller;

import com.aviral.linkedinaisuite.service.ProfileOptimizerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/profile")
@CrossOrigin(origins = "*")
public class ProfileOptimizerController {

    @Autowired
    private ProfileOptimizerService profileOptimizerService;

    @PostMapping("/analyze")
    public ResponseEntity<Map<String, Object>> analyzeProfile(@RequestBody Map<String, String> request) {
        String profileData = request.get("profileData");
        Map<String, Object> result = profileOptimizerService.analyzeProfile(profileData);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Profile Optimizer running!");
    }
}