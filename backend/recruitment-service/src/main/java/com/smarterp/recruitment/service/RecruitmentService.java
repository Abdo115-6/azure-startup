package com.smarterp.recruitment.service;

import com.smarterp.recruitment.dto.ApplyForJobRequest;
import com.smarterp.recruitment.dto.CreateJobOpeningRequest;
import com.smarterp.recruitment.dto.JobApplicationResponse;
import com.smarterp.recruitment.dto.JobOpeningResponse;
import com.smarterp.recruitment.dto.UpdateApplicationStatusRequest;
import com.smarterp.recruitment.dto.UpdateJobStatusRequest;
import com.smarterp.recruitment.entity.ApplicationStatus;
import com.smarterp.recruitment.entity.JobApplication;
import com.smarterp.recruitment.entity.JobOpening;
import com.smarterp.recruitment.entity.JobStatus;
import com.smarterp.recruitment.mapper.RecruitmentMapper;
import com.smarterp.recruitment.repository.JobApplicationRepository;
import com.smarterp.recruitment.repository.JobOpeningRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class RecruitmentService {

    private final JobOpeningRepository jobRepository;
    private final JobApplicationRepository applicationRepository;
    private final RecruitmentMapper mapper;

    public JobOpeningResponse createJob(CreateJobOpeningRequest request) {
        return mapper.toResponse(jobRepository.save(mapper.toEntity(request)));
    }

    @Transactional(readOnly = true)
    public List<JobOpeningResponse> listJobs(JobStatus status) {
        List<JobOpening> jobs = status == null
                ? jobRepository.findAllByOrderByCreatedAtDesc()
                : jobRepository.findAllByStatusOrderByCreatedAtDesc(status);
        return jobs.stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public JobOpeningResponse getJob(Long id) {
        return mapper.toResponse(findJob(id));
    }

    public JobOpeningResponse updateJobStatus(Long id, UpdateJobStatusRequest request) {
        JobOpening job = findJob(id);
        job.setStatus(request.status());
        return mapper.toResponse(jobRepository.save(job));
    }

    public JobApplicationResponse apply(Long jobId, ApplyForJobRequest request) {
        JobOpening job = jobRepository.findByIdAndStatus(jobId, JobStatus.OPEN).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Open job " + jobId + " was not found"));
        if (applicationRepository.existsByJobOpeningIdAndCandidateEmailIgnoreCase(jobId, request.candidateEmail().trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Candidate already applied to this job");
        }
        return mapper.toResponse(applicationRepository.save(mapper.toEntity(job, request)));
    }

    @Transactional(readOnly = true)
    public List<JobApplicationResponse> listApplications(Long jobId) {
        if (!jobRepository.existsById(jobId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Job " + jobId + " was not found");
        }
        return applicationRepository.findAllByJobOpeningIdOrderByCreatedAtDesc(jobId).stream()
                .map(mapper::toResponse)
                .toList();
    }

    public JobApplicationResponse updateApplicationStatus(Long applicationId, UpdateApplicationStatusRequest request) {
        JobApplication application = applicationRepository.findById(applicationId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Application " + applicationId + " was not found"));
        if (!isAllowedTransition(application.getStatus(), request.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cannot move an application from " + application.getStatus() + " to " + request.status());
        }
        application.setStatus(request.status());
        return mapper.toResponse(applicationRepository.save(application));
    }

    private JobOpening findJob(Long id) {
        return jobRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Job " + id + " was not found"));
    }

    private boolean isAllowedTransition(ApplicationStatus current, ApplicationStatus next) {
        return switch (current) {
            case APPLIED -> next == ApplicationStatus.SCREENING || next == ApplicationStatus.REJECTED || next == ApplicationStatus.WITHDRAWN;
            case SCREENING -> next == ApplicationStatus.INTERVIEW || next == ApplicationStatus.REJECTED || next == ApplicationStatus.WITHDRAWN;
            case INTERVIEW -> next == ApplicationStatus.OFFERED || next == ApplicationStatus.REJECTED || next == ApplicationStatus.WITHDRAWN;
            case OFFERED -> next == ApplicationStatus.HIRED || next == ApplicationStatus.REJECTED || next == ApplicationStatus.WITHDRAWN;
            case HIRED, REJECTED, WITHDRAWN -> false;
        };
    }
}