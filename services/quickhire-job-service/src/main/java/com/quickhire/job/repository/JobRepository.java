package com.quickhire.job.repository;

import com.quickhire.job.entity.Job;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JobRepository extends JpaRepository<Job, Long> {

    List<Job> findByPostedBy(String postedBy);

    List<Job> findByUserId(Long userId);

    List<Job> findByStatus(String status);
}