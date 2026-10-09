package com.veritas.dto;

public class CreateUserResponse {
    private Long id;
    private String fullName;
    private String email;
    private String department;
    private String temporaryPassword;

    public CreateUserResponse() {
    }

    public CreateUserResponse(Long id, String fullName, String email, String department, String temporaryPassword) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.department = department;
        this.temporaryPassword = temporaryPassword;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public String getTemporaryPassword() {
        return temporaryPassword;
    }

    public void setTemporaryPassword(String temporaryPassword) {
        this.temporaryPassword = temporaryPassword;
    }
}
