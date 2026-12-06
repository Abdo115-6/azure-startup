package com.smarterp.recruitment.mapper;

import com.smarterp.recruitment.dto.ApplyForJobRequest;
import com.smarterp.recruitment.dto.CreateJobOpeningRequest;
import com.smarterp.recruitment.dto.JobApplicationResponse;
import com.smarterp.recruitment.dto.JobOpeningResponse;
import com.smarterp.recruitment.entity.ApplicationStatus;
import com.smarterp.recruitment.entity.JobApplication;
import com.smarterp.recruitment.entity.JobOpening;
import com.smarterp.recruitment.entity.JobStatus;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class RecruitmentMapper {

    public JobOpening toEntity(CreateJobOpeningRequest request) {
        JobOpening job = new JobOpening();
        job.setTitle(request.title().trim());
        job.setDepartmentName(request.departmentName().trim());
        job.setDescription(request.description().trim());
        job.setLocation(request.location() == null ? null : request.location().trim());
        job.setEmploymentType(request.employmentType());
        job.setStatus(JobStatus.OPEN);
        return job;
    }

    public JobOpeningResponse toResponse(JobOpening job) {
        return new JobOpeningResponse(job.getId(), job.getTitle(), job.getDepartmentName(), job.getDescription(),
                job.getLocation(), job.getEmploymentType(), job.getStatus(), job.getCreatedAt());
    }

    public JobApplication toEntity(JobOpening job, ApplyForJobRequest request) {
        JobApplication application = new JobApplication();
        application.setJobOpening(job);
        application.setCandidateName(request.candidateName().trim());
        application.setCandidateEmail(request.candidateEmail().trim().toLowerCase(Locale.ROOT));
        application.setResumeReference(request.resumeReference() == null ? null : request.resumeReference().trim());
        application.setStatus(ApplicationStatus.APPLIED);
        return application;
    }

    public JobApplicationResponse toResponse(JobApplication application) {
        return new JobApplicationResponse(application.getId(), application.getJobOpening().getId(),
                application.getCandidateName(), application.getCandidateEmail(), application.getResumeReference(),
                application.getStatus(), application.getCreatedAt());
    }
}