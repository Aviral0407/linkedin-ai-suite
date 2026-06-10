package com.aviral.linkedinaisuite.controller;

import com.aviral.linkedinaisuite.model.Resume;
import com.aviral.linkedinaisuite.service.ResumeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/resume")
@CrossOrigin(origins = "*")
public class ResumeController {

    @Autowired
    private ResumeService resumeService;

    // Mode 1 — ATS Test with JD
    @PostMapping("/ats-test")
    public ResponseEntity<Resume> testAts(@RequestBody Map<String, String> request) {
        String resumeContent = request.get("resumeContent");
        String jobDescription = request.get("jobDescription");
        Resume result = resumeService.testAtsScore(resumeContent, jobDescription);
        return ResponseEntity.ok(result);
    }

    // Mode 2 — AI Optimize with JD
    @PostMapping("/optimize")
    public ResponseEntity<Resume> optimizeResume(@RequestBody Map<String, String> request) {
        String resumeContent = request.get("resumeContent");
        String jobDescription = request.get("jobDescription");
        Resume optimizedResume = resumeService.optimizeResume(resumeContent, jobDescription);
        return ResponseEntity.ok(optimizedResume);
    }

    // Mode 3 — ATS Test without JD
    @PostMapping("/ats-only")
    public ResponseEntity<Resume> testAtsOnly(@RequestBody Map<String, String> request) {
        String resumeContent = request.get("resumeContent");
        Resume result = resumeService.testAtsScoreOnly(resumeContent);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Resume Service is running!");
    }
}