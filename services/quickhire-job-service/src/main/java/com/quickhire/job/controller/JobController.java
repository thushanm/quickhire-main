package com.quickhire.job.controller;

import com.quickhire.job.dto.JobRequestDTO;
import com.quickhire.job.dto.JobResponseDTO;
import com.quickhire.job.service.JobService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final JobService jobService;

    public JobController(JobService jobService) {
        this.jobService = jobService;
    }

    // Create Job
    @PostMapping
    public ResponseEntity<JobResponseDTO> createJob(
            @RequestBody JobRequestDTO dto) {

        return ResponseEntity.ok(
                jobService.createJob(dto)
        );
    }

    // Get All Jobs
    @GetMapping
    public ResponseEntity<List<JobResponseDTO>> getAllJobs() {

        return ResponseEntity.ok(
                jobService.getAllJobs()
        );
    }

    // Get Job By ID
    @GetMapping("/{id}")
    public ResponseEntity<JobResponseDTO> getJobById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                jobService.getJobById(id)
        );
    }

    // Update Job
    @PutMapping("/{id}")
    public ResponseEntity<JobResponseDTO> updateJob(
            @PathVariable Long id,
            @RequestBody JobRequestDTO dto) {

        return ResponseEntity.ok(
                jobService.updateJob(id, dto)
        );
    }

    // Delete Job
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteJob(
            @PathVariable Long id) {

        jobService.deleteJob(id);

        return ResponseEntity.noContent().build();
    }

    // Get Jobs By User ID
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<JobResponseDTO>> getJobsByUser(
            @PathVariable Long userId) {

        return ResponseEntity.ok(
                jobService.getJobsByUserId(userId)
        );
    }

    // Get Jobs By Posted By
    @GetMapping("/posted-by/{postedBy}")
    public ResponseEntity<List<JobResponseDTO>> getJobsByPostedBy(
            @PathVariable String postedBy) {

        return ResponseEntity.ok(
                jobService.getJobsByPostedBy(postedBy)
        );
    }

    // Get Jobs By Status
    @GetMapping("/status/{status}")
    public ResponseEntity<List<JobResponseDTO>> getJobsByStatus(
            @PathVariable String status) {

        return ResponseEntity.ok(
                jobService.getJobsByStatus(status)
        );
    }
}