package com.veritas.dto;

public class ForgotPasswordResponse {

    private String message;
    private boolean smtpConfigured;
    private String resetLink;
    private String token;

    public ForgotPasswordResponse() {
    }

    public ForgotPasswordResponse(String message, boolean smtpConfigured, String resetLink, String token) {
        this.message = message;
        this.smtpConfigured = smtpConfigured;
        this.resetLink = resetLink;
        this.token = token;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public boolean isSmtpConfigured() {
        return smtpConfigured;
    }

    public void setSmtpConfigured(boolean smtpConfigured) {
        this.smtpConfigured = smtpConfigured;
    }

    public String getResetLink() {
        return resetLink;
    }

    public void setResetLink(String resetLink) {
        this.resetLink = resetLink;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }
}
