package com.aviral.linkedinaisuite.service;

import com.aviral.linkedinaisuite.model.JobApplication;
import com.aviral.linkedinaisuite.repository.JobApplicationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

@Service
public class JobApplicationService {

    @Autowired
    private JobApplicationRepository jobApplicationRepository;

    // Add new application
    public JobApplication addApplication(JobApplication application) {
        return jobApplicationRepository.save(application);
    }

    // Get all applications
    public List<JobApplication> getAllApplications() {
        return jobApplicationRepository.findAll();
    }

    // Update status
    public JobApplication updateStatus(Long id, String status) {
        JobApplication app = jobApplicationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Application not found"));
        app.setStatus(status);
        return jobApplicationRepository.save(app);
    }

    // Delete application
    public void deleteApplication(Long id) {
        jobApplicationRepository.deleteById(id);
    }

    // Get stats
    public Map<String, Long> getStats() {
        Map<String, Long> stats = new HashMap<>();
        stats.put("total", jobApplicationRepository.count());
        stats.put("applied", (long) jobApplicationRepository.findByStatus("APPLIED").size());
        stats.put("interview", (long) jobApplicationRepository.findByStatus("INTERVIEW").size());
        stats.put("rejected", (long) jobApplicationRepository.findByStatus("REJECTED").size());
        stats.put("offer", (long) jobApplicationRepository.findByStatus("OFFER").size());
        return stats;
    }
}