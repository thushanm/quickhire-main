package com.quickhire.job.service.impl;

import com.quickhire.job.client.UserServiceClient;
import com.quickhire.job.dto.JobRequestDTO;
import com.quickhire.job.dto.JobResponseDTO;
import com.quickhire.job.dto.UserSummaryDTO;
import com.quickhire.job.entity.Job;
import com.quickhire.job.repository.JobRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JobServiceImplTest {

    @Mock
    private JobRepository jobRepository;

    @Mock
    private UserServiceClient userServiceClient;

    private JobServiceImpl jobService;

    @BeforeEach
    void setUp() {
        jobService = new JobServiceImpl(jobRepository, userServiceClient);
    }

    @Test
    void createJobStoresTheSelectedUserAndServerProvidedName() {
        JobRequestDTO request = new JobRequestDTO();
        request.setTitle("Frontend developer");
        request.setDescription("Build the user interface");
        request.setBudget("$500");
        request.setPostedBy("Incorrect browser value");
        request.setUserId(7L);

        when(userServiceClient.getUserById(7L)).thenReturn(user(7L, "Nimal Perera"));
        when(jobRepository.save(any(Job.class))).thenAnswer(invocation -> {
            Job savedJob = invocation.getArgument(0);
            savedJob.setId(12L);
            return savedJob;
        });

        JobResponseDTO response = jobService.createJob(request);

        ArgumentCaptor<Job> savedJob = ArgumentCaptor.forClass(Job.class);
        verify(jobRepository).save(savedJob.capture());
        assertEquals(7L, savedJob.getValue().getUserId());
        assertEquals("Nimal Perera", savedJob.getValue().getPostedBy());
        assertEquals("Nimal Perera", response.getPostedBy());
    }

    @Test
    void updateJobChangesFieldsAndKeepsUserNameInSync() {
        Job existingJob = new Job(3L, "Old title", "Old description", "$100",
                "Old User", 4L, "OPEN");
        JobRequestDTO request = new JobRequestDTO();
        request.setTitle("Updated title");
        request.setUserId(8L);

        when(jobRepository.findById(3L)).thenReturn(Optional.of(existingJob));
        when(userServiceClient.getUserById(8L)).thenReturn(user(8L, "Kamal Silva"));
        when(jobRepository.save(any(Job.class))).thenAnswer(invocation -> invocation.getArgument(0));

        JobResponseDTO response = jobService.updateJob(3L, request);

        assertEquals("Updated title", response.getTitle());
        assertEquals(8L, response.getUserId());
        assertEquals("Kamal Silva", response.getPostedBy());
    }

    private UserSummaryDTO user(Long id, String fullName) {
        UserSummaryDTO user = new UserSummaryDTO();
        user.setId(id);
        user.setFullName(fullName);
        user.setEmail("user@example.com");
        user.setRole("CLIENT");
        return user;
    }
}
