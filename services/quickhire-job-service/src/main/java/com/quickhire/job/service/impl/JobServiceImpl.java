package com.quickhire.job.service.impl;

import com.quickhire.job.client.UserServiceClient;
import com.quickhire.job.dto.JobRequestDTO;
import com.quickhire.job.dto.JobResponseDTO;
import com.quickhire.job.dto.UserSummaryDTO;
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

        UserSummaryDTO selectedUser = getSelectedUser(dto.getUserId());

        Job job = new Job();

        job.setTitle(dto.getTitle());
        job.setDescription(dto.getDescription());
        job.setBudget(dto.getBudget());
        job.setPostedBy(selectedUser.getFullName());
        job.setUserId(selectedUser.getId());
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

        if (dto.getUserId() != null) {
            UserSummaryDTO selectedUser = getSelectedUser(dto.getUserId());
            job.setUserId(selectedUser.getId());
            job.setPostedBy(selectedUser.getFullName());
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

    private UserSummaryDTO getSelectedUser(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("A user must be selected for the job");
        }

        try {
            UserSummaryDTO user = userServiceClient.getUserById(userId);

            if (user == null || user.getId() == null || user.getFullName() == null) {
                throw new IllegalArgumentException("Invalid user response for id: " + userId);
            }

            return user;
        } catch (Exception exception) {
            throw new IllegalArgumentException("User not found with id: " + userId, exception);
        }
    }
}
