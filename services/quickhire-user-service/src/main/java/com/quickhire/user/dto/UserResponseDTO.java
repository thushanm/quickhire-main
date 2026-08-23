package com.quickhire.user.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class UserResponseDTO {

    private Long id;
    private String email;
    private String fullName;
    private String role;

    @JsonProperty("resumeUrl")
    private String resumeUrl;

    @JsonProperty("logoUrl")
    private String logoUrl;

    public UserResponseDTO() {
    }

    public UserResponseDTO(
            Long id,
            String email,
            String fullName,
            String role,
            String resumeUrl,
            String logoUrl) {

        this.id = id;
        this.email = email;
        this.fullName = fullName;
        this.role = role;
        this.resumeUrl = resumeUrl;
        this.logoUrl = logoUrl;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getResumeUrl() {
        return resumeUrl;
    }

    public void setResumeUrl(String resumeUrl) {
        this.resumeUrl = resumeUrl;
    }

    public String getLogoUrl() {
        return logoUrl;
    }

    public void setLogoUrl(String logoUrl) {
        this.logoUrl = logoUrl;
    }
}