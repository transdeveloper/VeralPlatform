/*
 * Copyright (c) 2024 TheFinnaCompany Ltd. All rights reserved.
 *
 * By accessing, using, or modifying this file, you acknowledge and agree that:
 * 1. All intellectual property rights, including copyright, are owned by TheFinnaCompany Ltd.
 * 2. This file is intended for internal use only within TheFinnaCompany Ltd, and any unauthorized use, distribution, or modification is prohibited.
 * 3. Any contributions made to this file, whether through code, documentation, or other content, are considered the exclusive property of TheFinnaCompany Ltd.
 * 4. Internal agreements, including confidentiality and non-disclosure obligations, apply to all use of this file.
 * 5. Unauthorized disclosure or use of this file outside of TheFinnaCompany Ltd may result in legal consequences.
 *
 * For inquiries or clarifications, please refer to the internal policies or contact corp@finnacloud.net
 */

package com.finnacorp.businessplatform.objectStorage;

import com.amazonaws.auth.AWSStaticCredentialsProvider;
import com.amazonaws.auth.BasicAWSCredentials;
import com.amazonaws.regions.Regions;
import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.AmazonS3ClientBuilder;

public class S3 {
    private String ENDPOINT;
    private String ACCESS_KEY;
    private String SECRET_KEY;
    private String BUCKET_NAME;
    private AmazonS3 s3Client;

    public void setProperties(String endpoint, String accessKey, String secretKey, String bucketName) {
        this.ENDPOINT = endpoint;
        this.ACCESS_KEY = accessKey;
        this.SECRET_KEY = secretKey;
        this.BUCKET_NAME = bucketName;
    }

    public void buildClient() {
        if (ACCESS_KEY == null || SECRET_KEY == null) {
            throw new IllegalStateException("ACCESS_KEY and SECRET_KEY must be set before building the client.");
        }

        if (s3Client == null) {
            BasicAWSCredentials awsCredentials = new BasicAWSCredentials(ACCESS_KEY, SECRET_KEY);
            s3Client = AmazonS3ClientBuilder
                    .standard()
                    .withCredentials(new AWSStaticCredentialsProvider(awsCredentials))
                    .withEndpointConfiguration(new AmazonS3ClientBuilder.EndpointConfiguration(ENDPOINT, Regions.DEFAULT_REGION.getName()))
                    .build();
        }
    }

    private AmazonS3 getClient() {
        if (s3Client == null) {
            throw new IllegalStateException("Client is not initialized.");
        }
        return s3Client;
    }
}