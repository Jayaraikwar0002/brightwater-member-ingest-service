package com.brightwater.dto;

public class ApiResponse {
    private final int status;
    private final String message;
    private final Object data;

    public ApiResponse(int status, String message, Object data) {
        this.status = status;
        this.message = message;
        this.data = data;
    }

    public int getStatus() { return status; }
    public String getMessage() { return message; }
    public Object getData() { return data; }
}