package com.smarterp.recruitment.repository;

import com.smarterp.recruitment.entity.JobOpening;
import com.smarterp.recruitment.entity.JobStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface JobOpeningRepository extends JpaRepository<JobOpening, Long> {
    List<JobOpening> findAllByOrderByCreatedAtDesc();
    List<JobOpening> findAllByStatusOrderByCreatedAtDesc(JobStatus status);
    Optional<JobOpening> findByIdAndStatus(Long id, JobStatus status);
}