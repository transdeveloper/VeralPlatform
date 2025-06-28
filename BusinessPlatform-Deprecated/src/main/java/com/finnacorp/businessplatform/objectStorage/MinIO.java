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

import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.GetObjectArgs;
import io.minio.RemoveObjectArgs;
import com.finnacorp.businessplatform.Logger;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;

public class MinIO implements Bucket {
    private String ENDPOINT;
    private String ACCESS_KEY;
    private String SECRET_KEY;
    private String BUCKET_NAME;
    private MinioClient minioClient;

    public void setProperties(String endpoint, String accessKey, String secretKey, String bucketName) {
        this.ENDPOINT = endpoint;
        this.ACCESS_KEY = accessKey;
        this.SECRET_KEY = secretKey;
        this.BUCKET_NAME = bucketName;
    }

    public void buildClient(){
        minioClient =  MinioClient.builder()
                .endpoint(ENDPOINT)
                .credentials(ACCESS_KEY, SECRET_KEY)
                .build();
    }

    private MinioClient getMinioClient() {
        return minioClient;
    }

    public boolean saveObject(String objectName, byte[] data) {
        try {
            MinioClient minioClient = getMinioClient();
            ByteArrayInputStream inputStream = new ByteArrayInputStream(data);

            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(this.BUCKET_NAME)
                            .object(objectName)
                            .stream(inputStream, data.length, -1)
                            .contentType("application/octet-stream")
                            .build()
            );
            new Logger(Logger.LogLevel.INFO, "Uploaded object to MinIO.").log();
            inputStream.close();
            return true;
        } catch (Exception e) {
            new Logger(Logger.LogLevel.ERROR, "Error uploading object to MinIO: " + e.getMessage()).log();
        }
        return false;
    }
    public boolean deleteObject(String objectName) {
        try {
            MinioClient minioClient = getMinioClient();

            minioClient.removeObject(
                    RemoveObjectArgs.builder()
                            .bucket(this.BUCKET_NAME)
                            .object(objectName)
                            .build()
            );

            new Logger(Logger.LogLevel.INFO, "Deleted object from MinIO: " + objectName).log();
            return true;
        } catch (Exception e) {
            new Logger(Logger.LogLevel.ERROR, "Error deleting object from MinIO: " + e.getMessage()).log();
        }
        return false;
    }
    public byte[] getObject(String objectName) {
        try {
            MinioClient minioClient = getMinioClient();
            InputStream inputStream = minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket(this.BUCKET_NAME)
                            .object(objectName)
                            .build()
            );
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            int bytesRead;
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                byteArrayOutputStream.write(buffer, 0, bytesRead);
            }
            inputStream.close();
            new Logger(Logger.LogLevel.INFO, "object received from MinIO.").log();
            return byteArrayOutputStream.toByteArray();
        } catch (Exception e) {
            new Logger(Logger.LogLevel.ERROR, "Error receiving object from MinIO: " + e.getMessage()).log();
        }
        return null;
    }
}
