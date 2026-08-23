package com.quickhire.job.client;

import com.quickhire.job.dto.UserSummaryDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "USER-SERVICE", url = "${USER_SERVICE_URL:}")
public interface UserServiceClient {

    @GetMapping("/api/users/{id}")
    UserSummaryDTO getUserById(@PathVariable Long id);
}
