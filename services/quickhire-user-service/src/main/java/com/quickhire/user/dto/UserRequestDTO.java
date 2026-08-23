package com.quickhire.user.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class UserRequestDTO {

    private String email;
    private String password;
    private String fullName;
    private String role;

    @JsonProperty("resumeUrl")
    private String resumeUrl;

    @JsonProperty("logoUrl")
    private String logoUrl;

    public UserRequestDTO() {
    }

    public UserRequestDTO(
            String email,
            String password,
            String fullName,
            String role,
            String resumeUrl,
            String logoUrl) {

        this.email = email;
        this.password = password;
        this.fullName = fullName;
        this.role = role;
        this.resumeUrl = resumeUrl;
        this.logoUrl = logoUrl;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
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