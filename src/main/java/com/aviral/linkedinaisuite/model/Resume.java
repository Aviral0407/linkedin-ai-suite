package com.aviral.linkedinaisuite.model;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "resumes")
public class Resume {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String candidateName;
    private String email;

    @Column(columnDefinition = "TEXT")
    private String originalContent;

    @Column(columnDefinition = "TEXT")
    private String optimizedContent;

    @Column(columnDefinition = "TEXT")
    private String jobDescription;

    private Integer atsScore;
    private String status;
}