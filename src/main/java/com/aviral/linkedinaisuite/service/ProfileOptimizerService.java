package com.aviral.linkedinaisuite.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;
import java.util.*;

@Service
public class ProfileOptimizerService {

    @Value("${ollama.base.url}")
    private String ollamaBaseUrl;

    @Value("${ollama.model}")
    private String ollamaModel;

    private final RestTemplate restTemplate = new RestTemplate();

    public Map<String, Object> analyzeProfile(String profileData) {
        String prompt = """
                Analyze this LinkedIn profile and respond in EXACTLY this format with scores between 60-95:
                OVERALL_SCORE: 75
                HEADLINE_SCORE: 70
                ABOUT_SCORE: 65
                SKILLS_SCORE: 80
                EXPERIENCE_SCORE: 85
                HEADLINE: Full Stack Developer | React, Node.js, Java | Building Fintech Products
                ABOUT: Experienced developer with 1+ year building scalable products at Prosperr.io.
                SKILLS: AWS, Docker, System Design, GraphQL, Redis
                EXPERIENCE: Add impact metrics like percentages and numbers to bullet points
                TIPS: Get 3 recommendations, Add certifications, Enable Open to Work
                
                Replace ALL values above with real analysis of this profile. Keep EXACT same format:
                %s
                """.formatted(profileData);

        Map<String, Object> request = new HashMap<>();
        request.put("model", ollamaModel);
        request.put("prompt", prompt);
        request.put("stream", false);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(request, headers);

        ResponseEntity<Map> response = restTemplate.exchange(
                ollamaBaseUrl + "/api/generate",
                HttpMethod.POST,
                entity,
                Map.class
        );

        String aiResponse = (String) response.getBody().get("response");

        Map<String, Object> result = new HashMap<>();
        result.put("overallScore", extractNumber(aiResponse, "OVERALL_SCORE"));
        result.put("headlineScore", extractNumber(aiResponse, "HEADLINE_SCORE"));
        result.put("aboutScore", extractNumber(aiResponse, "ABOUT_SCORE"));
        result.put("skillsScore", extractNumber(aiResponse, "SKILLS_SCORE"));
        result.put("experienceScore", extractNumber(aiResponse, "EXPERIENCE_SCORE"));
        result.put("headline", extractText(aiResponse, "HEADLINE"));
        result.put("about", extractText(aiResponse, "ABOUT"));
        result.put("skills", extractText(aiResponse, "SKILLS"));
        result.put("experience", extractText(aiResponse, "EXPERIENCE"));
        result.put("tips", extractText(aiResponse, "TIPS"));

        return result;
    }

    private String extractNumber(String text, String key) {
        try {
            String[] lines = text.split("\n");
            for (String line : lines) {
                line = line.trim();
                if (line.startsWith(key + ":")) {
                    String val = line.replace(key + ":", "").trim();
                    StringBuilder num = new StringBuilder();
                    for (char c : val.toCharArray()) {
                        if (Character.isDigit(c)) num.append(c);
                        else if (num.length() > 0) break;
                    }
                    if (num.length() > 0) {
                        int score = Integer.parseInt(num.toString());
                        // Ensure score is between 60-95
                        if (score < 10) score = score * 10;
                        if (score < 60) score = 60 + (score % 35);
                        if (score > 95) score = 95;
                        return String.valueOf(score);
                    }
                }
            }
        } catch (Exception e) {}
        return "70";
    }

    private String extractText(String text, String key) {
        try {
            String[] lines = text.split("\n");
            for (String line : lines) {
                line = line.trim();
                if (line.startsWith(key + ":")) {
                    return line.replace(key + ":", "").trim();
                }
            }
        } catch (Exception e) {}
        return "Not available";
    }
}