package com.aviral.linkedinaisuite.repository;

import com.aviral.linkedinaisuite.model.Resume;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ResumeRepository extends JpaRepository<Resume, Long> {
}