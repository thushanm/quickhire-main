package com.quickhire.job.service.impl;

import com.quickhire.job.client.UserServiceClient;
import com.quickhire.job.dto.JobRequestDTO;
import com.quickhire.job.dto.JobResponseDTO;
import com.quickhire.job.entity.Job;
import com.quickhire.job.repository.JobRepository;
import com.quickhire.job.service.JobService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class JobServiceImpl implements JobService {

    private final JobRepository jobRepository;
    private final UserServiceClient userServiceClient;

    public JobServiceImpl(
            JobRepository jobRepository,
            UserServiceClient userServiceClient) {

        this.jobRepository = jobRepository;
        this.userServiceClient = userServiceClient;
    }

    @Override
    public JobResponseDTO createJob(JobRequestDTO dto) {

        // Check user exists
        try {
            userServiceClient.getUserById(dto.getUserId());
        } catch (Exception e) {
            throw new RuntimeException(
                    "User not found with id: " + dto.getUserId()
            );
        }

        Job job = new Job();

        job.setTitle(dto.getTitle());
        job.setDescription(dto.getDescription());
        job.setBudget(dto.getBudget());
        job.setPostedBy(dto.getPostedBy());
        job.setUserId(dto.getUserId());
        job.setStatus("OPEN");

        Job savedJob = jobRepository.save(job);

        return mapToDTO(savedJob);
    }

    @Override
    public List<JobResponseDTO> getAllJobs() {

        return jobRepository.findAll()
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Override
    public JobResponseDTO getJobById(Long id) {

        Job job = jobRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Job not found with id: " + id
                        )
                );

        return mapToDTO(job);
    }

    @Override
    public JobResponseDTO updateJob(
            Long id,
            JobRequestDTO dto) {

        Job job = jobRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Job not found with id: " + id
                        )
                );

        if (dto.getTitle() != null) {
            job.setTitle(dto.getTitle());
        }

        if (dto.getDescription() != null) {
            job.setDescription(dto.getDescription());
        }

        if (dto.getBudget() != null) {
            job.setBudget(dto.getBudget());
        }

        if (dto.getPostedBy() != null) {
            job.setPostedBy(dto.getPostedBy());
        }

        if (dto.getUserId() != null) {
            job.setUserId(dto.getUserId());
        }

        Job updatedJob = jobRepository.save(job);

        return mapToDTO(updatedJob);
    }

    @Override
    public void deleteJob(Long id) {

        jobRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Job not found with id: " + id
                        )
                );

        jobRepository.deleteById(id);
    }

    @Override
    public List<JobResponseDTO> getJobsByPostedBy(
            String postedBy) {

        return jobRepository.findByPostedBy(postedBy)
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Override
    public List<JobResponseDTO> getJobsByUserId(
            Long userId) {

        return jobRepository.findByUserId(userId)
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Override
    public List<JobResponseDTO> getJobsByStatus(
            String status) {

        return jobRepository.findByStatus(status)
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    private JobResponseDTO mapToDTO(Job job) {

        JobResponseDTO dto = new JobResponseDTO();

        dto.setId(job.getId());
        dto.setTitle(job.getTitle());
        dto.setDescription(job.getDescription());
        dto.setBudget(job.getBudget());
        dto.setPostedBy(job.getPostedBy());
        dto.setUserId(job.getUserId());
        dto.setStatus(job.getStatus());

        return dto;
    }
}