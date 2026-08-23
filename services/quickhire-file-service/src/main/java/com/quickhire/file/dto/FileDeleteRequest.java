package com.quickhire.file.dto;

public class FileDeleteRequest {

    private String fileUrl;

    public FileDeleteRequest() {
    }

    public FileDeleteRequest(String fileUrl) {
        this.fileUrl = fileUrl;
    }

    public String getFileUrl() {
        return fileUrl;
    }

    public void setFileUrl(String fileUrl) {
        this.fileUrl = fileUrl;
    }
}