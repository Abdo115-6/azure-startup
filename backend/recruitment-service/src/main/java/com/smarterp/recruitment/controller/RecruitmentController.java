package com.smarterp.recruitment.controller;

import com.smarterp.recruitment.dto.ApplyForJobRequest;
import com.smarterp.recruitment.dto.CreateJobOpeningRequest;
import com.smarterp.recruitment.dto.JobApplicationResponse;
import com.smarterp.recruitment.dto.JobOpeningResponse;
import com.smarterp.recruitment.dto.UpdateApplicationStatusRequest;
import com.smarterp.recruitment.dto.UpdateJobStatusRequest;
import com.smarterp.recruitment.entity.JobStatus;
import com.smarterp.recruitment.service.RecruitmentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/recruitment")
@RequiredArgsConstructor
public class RecruitmentController {

    private final RecruitmentService service;

    @GetMapping("/jobs")
    public List<JobOpeningResponse> listJobs(@RequestParam(required = false) JobStatus status) {
        return service.listJobs(status);
    }

    @PostMapping("/jobs")
    @ResponseStatus(HttpStatus.CREATED)
    public JobOpeningResponse createJob(@Valid @RequestBody CreateJobOpeningRequest request) {
        return service.createJob(request);
    }

    @GetMapping("/jobs/{jobId}")
    public JobOpeningResponse getJob(@PathVariable @Positive Long jobId) {
        return service.getJob(jobId);
    }

    @PatchMapping("/jobs/{jobId}/status")
    public JobOpeningResponse updateJobStatus(
            @PathVariable @Positive Long jobId,
            @Valid @RequestBody UpdateJobStatusRequest request) {
        return service.updateJobStatus(jobId, request);
    }

    @GetMapping("/jobs/{jobId}/applications")
    public List<JobApplicationResponse> listApplications(@PathVariable @Positive Long jobId) {
        return service.listApplications(jobId);
    }

    @PostMapping("/jobs/{jobId}/applications")
    @ResponseStatus(HttpStatus.CREATED)
    public JobApplicationResponse apply(
            @PathVariable @Positive Long jobId,
            @Valid @RequestBody ApplyForJobRequest request) {
        return service.apply(jobId, request);
    }

    @PatchMapping("/applications/{applicationId}/status")
    public JobApplicationResponse updateApplicationStatus(
            @PathVariable @Positive Long applicationId,
            @Valid @RequestBody UpdateApplicationStatusRequest request) {
        return service.updateApplicationStatus(applicationId, request);
    }
}