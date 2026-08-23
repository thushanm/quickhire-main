package com.quickhire.job.service;

import com.quickhire.job.dto.JobRequestDTO;
import com.quickhire.job.dto.JobResponseDTO;

import java.util.List;

public interface JobService {

    JobResponseDTO createJob(JobRequestDTO dto);

    List<JobResponseDTO> getAllJobs();

    JobResponseDTO getJobById(Long id);

    JobResponseDTO updateJob(Long id, JobRequestDTO dto);

    void deleteJob(Long id);

    List<JobResponseDTO> getJobsByPostedBy(String postedBy);

    List<JobResponseDTO> getJobsByUserId(Long userId);

    List<JobResponseDTO> getJobsByStatus(String status);
}