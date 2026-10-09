package com.veritas.dto;

import com.veritas.entity.Role;
import java.time.LocalDateTime;

public class UserProfileDto {
    private Long id;
    private String email;
    private String fullName;
    private Role role;
    private String department;
    private boolean requiresPasswordChange;
    private LocalDateTime createdAt;
    private boolean active = true;

    public UserProfileDto() {
    }

    public UserProfileDto(Long id, String email, String fullName, Role role, String department, boolean requiresPasswordChange, LocalDateTime createdAt) {
        this.id = id;
        this.email = email;
        this.fullName = fullName;
        this.role = role;
        this.department = department;
        this.requiresPasswordChange = requiresPasswordChange;
        this.createdAt = createdAt;
        this.active = true;
    }

    public UserProfileDto(Long id, String email, String fullName, Role role, String department, boolean requiresPasswordChange, LocalDateTime createdAt, boolean active) {
        this.id = id;
        this.email = email;
        this.fullName = fullName;
        this.role = role;
        this.department = department;
        this.requiresPasswordChange = requiresPasswordChange;
        this.createdAt = createdAt;
        this.active = active;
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

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public boolean isRequiresPasswordChange() {
        return requiresPasswordChange;
    }

    public void setRequiresPasswordChange(boolean requiresPasswordChange) {
        this.requiresPasswordChange = requiresPasswordChange;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
