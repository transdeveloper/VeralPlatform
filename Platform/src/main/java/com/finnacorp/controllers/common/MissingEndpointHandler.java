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

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;

@RestController
public class MissingEndpointHandler {

    @RequestMapping("/v3/api-docs")
    public ResponseEntity<SimpleApiResponse<String>> handleOpenApiDocs() {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(SimpleApiResponse.error(
                        "OpenAPI documentation has been removed from this version", 
                        "openapi_removed", 
                        404));
    }

    @RequestMapping("/favicon.ico")
    public ResponseEntity<SimpleApiResponse<String>> handleFavicon() {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(SimpleApiResponse.error(
                        "Favicon not available", 
                        "favicon_not_found", 
                        404));
    }

    // Removed the catch-all handler as it conflicts with other controllers
}
