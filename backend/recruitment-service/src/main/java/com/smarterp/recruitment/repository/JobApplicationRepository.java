package com.smarterp.recruitment.repository;

import com.smarterp.recruitment.entity.JobApplication;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {
    boolean existsByJobOpeningIdAndCandidateEmailIgnoreCase(Long jobOpeningId, String candidateEmail);
    List<JobApplication> findAllByJobOpeningIdOrderByCreatedAtDesc(Long jobOpeningId);
}