/*
 * Copyright © 2025 TheFinnaCompany Ltd. All rights reserved.
 * This file is proprietary and confidential. By accessing, using, or modifying this file, you agree to the following:
 * 1. All intellectual property rights are owned exclusively by TheFinnaCompany Ltd.
 * 2. This file is intended solely for internal use within TheFinnaCompany Ltd.
 *    Unauthorized distribution, modification, or external use is strictly prohibited.
 * 3. All contributions (code, documentation, etc.) become the sole property of TheFinnaCompany Ltd.
 * 4. Internal confidentiality and non-disclosure agreements fully apply to this file.
 * 5. Any unauthorized use or disclosure may result in legal consequences.
 * For questions or policy clarifications, contact: engineering@finnacloud.com
 */

package com.finnacorp.controllers.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class SimpleApiResponse<T> {
    
    private boolean success;
    private T data;
    private String error;
    
    @JsonProperty("i18n")
    private String i18n;
    
    private String message;
    private int status;
    private Instant timestamp;
    private List<ValidationError> validationErrors;
    private PaginationInfo pagination;

    public SimpleApiResponse() {
        this.timestamp = Instant.now();
    }

    public SimpleApiResponse(boolean success, T data, String error, String i18n, String message, int status) {
        this.success = success;
        this.data = data;
        this.error = error;
        this.i18n = i18n;
        this.message = message;
        this.status = status;
        this.timestamp = Instant.now();
    }

    public static <T> SimpleApiResponse<T> success(T data) {
        return new SimpleApiResponse<>(true, data, null, null, null, 200);
    }
    
    public static <T> SimpleApiResponse<T> success(T data, String message) {
        return new SimpleApiResponse<>(true, data, null, null, message, 200);
    }
    
    public static <T> SimpleApiResponse<T> error(String error, String i18n, int status) {
        return new SimpleApiResponse<>(false, null, error, i18n, null, status);
    }
    
    public static <T> SimpleApiResponse<T> validationError(List<ValidationError> validationErrors) {
        SimpleApiResponse<T> response = new SimpleApiResponse<>(false, null, null, null, null, 400);
        response.validationErrors = validationErrors;
        return response;
    }

    // Getters and Setters
    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }
    
    public T getData() { return data; }
    public void setData(T data) { this.data = data; }
    
    public String getError() { return error; }
    public void setError(String error) { this.error = error; }
    
    public String getI18n() { return i18n; }
    public void setI18n(String i18n) { this.i18n = i18n; }
    
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    
    public int getStatus() { return status; }
    public void setStatus(int status) { this.status = status; }
    
    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }
    
    public List<ValidationError> getValidationErrors() { return validationErrors; }
    public void setValidationErrors(List<ValidationError> validationErrors) { this.validationErrors = validationErrors; }
    
    public PaginationInfo getPagination() { return pagination; }
    public void setPagination(PaginationInfo pagination) { this.pagination = pagination; }

    public static class ValidationError {
        private String field;
        private String message;
        private String code;

        public ValidationError() {}

        public ValidationError(String field, String message, String code) {
            this.field = field;
            this.message = message;
            this.code = code;
        }

        public String getField() { return field; }
        public void setField(String field) { this.field = field; }
        
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        
        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }
    }

    public static class PaginationInfo {
        private int page;
        private int limit;
        private long total;
        private int totalPages;
        private boolean hasNext;
        private boolean hasPrevious;

        public PaginationInfo() {}

        public PaginationInfo(int page, int limit, long total, int totalPages, boolean hasNext, boolean hasPrevious) {
            this.page = page;
            this.limit = limit;
            this.total = total;
            this.totalPages = totalPages;
            this.hasNext = hasNext;
            this.hasPrevious = hasPrevious;
        }

        public int getPage() { return page; }
        public void setPage(int page) { this.page = page; }
        
        public int getLimit() { return limit; }
        public void setLimit(int limit) { this.limit = limit; }
        
        public long getTotal() { return total; }
        public void setTotal(long total) { this.total = total; }
        
        public int getTotalPages() { return totalPages; }
        public void setTotalPages(int totalPages) { this.totalPages = totalPages; }
        
        public boolean isHasNext() { return hasNext; }
        public void setHasNext(boolean hasNext) { this.hasNext = hasNext; }
        
        public boolean isHasPrevious() { return hasPrevious; }
        public void setHasPrevious(boolean hasPrevious) { this.hasPrevious = hasPrevious; }
    }
}
