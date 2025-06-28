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

package com.finnacorp.businessplatform.controllers;

import com.amazonaws.services.s3.model.*;
import com.finnacorp.businessplatform.BusinessPlatformApplication;
import com.finnacorp.businessplatform.model.Users;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.security.Principal;
import java.util.*;

@RestController
@RequestMapping("/api/v1/storage")
public class StorageController {
		private final HashOperations<String, Object, Object> hashOperations;

		public StorageController(RedisTemplate<String, String> redisTemplate) {
				this.hashOperations = redisTemplate.opsForHash();
		}


		@CrossOrigin
		@GetMapping(value = "/uuid/{uuid}")
		public ResponseEntity<Map<Object, Object>> getResourceByPath(@PathVariable String uuid) {
				HttpHeaders headers = new HttpHeaders();
				headers.setContentType(MediaType.APPLICATION_JSON);
				try {
						UUID.fromString(uuid);
				} catch (IllegalArgumentException e) {
						return new ResponseEntity<>(Map.of("error", "Invalid file UUID"), HttpStatus.BAD_REQUEST);
				}

				try {
						HashMap<String, String> dbResult = BusinessPlatformApplication.mainDatabase.getUploadByUUIDKey(uuid);
						if (dbResult != null) {
								Boolean publicAccess = Boolean.parseBoolean(dbResult.get("publicaccess"));
//                System.out.println(publicAccess);
								if (!publicAccess) {
										return new ResponseEntity<>(Map.of("error", "You do not have permission to view this file", "i18n", "no_permission", "success", false), headers, HttpStatus.UNAUTHORIZED);
								}

								return new ResponseEntity<>(Map.of(
												"url", BusinessPlatformApplication.s3Client.generatePresignedUrl(
																"finnacorp", dbResult.get("path"), new Date(System.currentTimeMillis() + 3600000
																)).toString(),
												"success", true,
												"expires", new Date(System.currentTimeMillis() + 3600000)
								), headers, HttpStatus.OK);
						}
						return new ResponseEntity<>(Map.of("error", "1File not found", "i18n", "file_not_found", "success", false), headers, HttpStatus.NOT_FOUND);
				} catch (AmazonS3Exception e) {
						return new ResponseEntity<>(Map.of("error", "2File not found", "i18n", "file_not_found", "success", false), headers, HttpStatus.NOT_FOUND);
				}
		}

		@CrossOrigin
		@GetMapping(value = "/file/{uuid}")
		public ResponseEntity<Map<Object, Object>> getResource(@PathVariable String uuid) {
				HttpHeaders headers = new HttpHeaders();
				headers.setContentType(MediaType.APPLICATION_JSON);
				try {
						UUID.fromString(uuid);
				} catch (IllegalArgumentException e) {
						return new ResponseEntity<>(Map.of("error", "Invalid file UUID"), HttpStatus.BAD_REQUEST);
				}

				try {
						HashMap<String, String> dbResult = BusinessPlatformApplication.mainDatabase.getUploadByPath(uuid);
						if (dbResult != null) {
								Boolean publicAccess = Boolean.parseBoolean(dbResult.get("publicaccess"));
								if (!publicAccess) {
										return new ResponseEntity<>(Map.of("error", "You do not have permission to view this file", "i18n", "no_permission", "success", false), headers, HttpStatus.UNAUTHORIZED);
								}

								return new ResponseEntity<>(Map.of(
												"url", BusinessPlatformApplication.s3Client.generatePresignedUrl(
																"finnacorp", uuid, new Date(System.currentTimeMillis() + 3600000
																)).toString(),
												"success", true,
												"expires", new Date(System.currentTimeMillis() + 3600000)
								), headers, HttpStatus.OK);
						}
						return new ResponseEntity<>(Map.of("error", "File not found", "i18n", "file_not_found", "success", false), headers, HttpStatus.NOT_FOUND);
				} catch (AmazonS3Exception e) {
						return new ResponseEntity<>(Map.of("error", "File not found", "i18n", "file_not_found", "success", false), headers, HttpStatus.NOT_FOUND);
				}
		}

		@CrossOrigin
		@GetMapping(value = "/list")
		public ResponseEntity<Map<Object, Object>> listResources(Principal principal, @RequestParam(defaultValue = "10") Integer limit, @RequestParam(defaultValue = "1") Integer page) {
				if (principal == null) {
						return new ResponseEntity<>(Map.of("error", "Unauthorized"), HttpStatus.UNAUTHORIZED);
				}
				HttpHeaders headers = new HttpHeaders();
				headers.setContentType(MediaType.APPLICATION_JSON);

				if (page < 1 || limit < 1) {
						return new ResponseEntity<>(Map.of("error", "Invalid page number", "i18n", "invalid_page_number", "success", false), HttpStatus.BAD_REQUEST);
				}
				if (limit > 25) {
						return new ResponseEntity<>(Map.of("error", "Limit cannot be more than 25", "i18n", "limit_too_high", "success", false), HttpStatus.BAD_REQUEST);
				}

				Users user = (Users) ((UsernamePasswordAuthenticationToken) principal).getPrincipal();
				List<HashMap<String, String>> uploads = BusinessPlatformApplication.mainDatabase.getUploadsByOwnerPage(user.getUuid(), page, limit);
				if (uploads.isEmpty()) {
						return new ResponseEntity<>(Map.of("uploads", List.of(), "results", 0), headers, HttpStatus.OK);
				}
				return new ResponseEntity<>(Map.of("uploads", uploads, "results", uploads.size()), headers, HttpStatus.OK);
		}

//    @CrossOrigin(origins = "*")
//    @GetMapping(value = "/{uuid}")
//    public ResponseEntity<Map<Object, Object>> getResource(@PathVariable String uuid) {
//        HttpHeaders headers = new HttpHeaders();
//        headers.setContentType(MediaType.APPLICATION_JSON);
//        Map<Object, Object> hash = hashOperations.entries(String.format("%s", uuid));
//        if (hash.isEmpty()) {
//            return new ResponseEntity<>(Map.of("error", "Resource not found"), headers, HttpStatus.NOT_FOUND);
//        }
//        return new ResponseEntity<>(hash, headers, HttpStatus.OK);
//    }

		@PostMapping("/uploadFile")
		public ResponseEntity<Map<Object, Object>> uploadFile(@RequestPart(value = "file") MultipartFile multipartFile, Principal principal) {
				if (principal == null) {
						return new ResponseEntity<>(Map.of("error", "Unauthorized"), HttpStatus.UNAUTHORIZED);
				}
				// only allow images
				if (!multipartFile.getContentType().startsWith("image")) {
						return new ResponseEntity<>(Map.of("error", "Invalid file type, only images are allowed"), HttpStatus.BAD_REQUEST);
				}

				Users user = (Users) ((UsernamePasswordAuthenticationToken) principal).getPrincipal();

				HttpHeaders headers = new HttpHeaders();
				headers.setContentType(MediaType.APPLICATION_JSON);

				UUID uuid = UUID.randomUUID();

				try {
						File file = convertMultiPartToFile(multipartFile);

						ObjectMetadata metadata = new ObjectMetadata();
						metadata.addUserMetadata("owneruuid", user.getUuid().toString());
						metadata.addUserMetadata("originalfilename", multipartFile.getOriginalFilename());

						BusinessPlatformApplication.s3Client.putObject(
										new PutObjectRequest("finnacorp", uuid.toString(), file)
														.withMetadata(metadata)
														.withCannedAcl(CannedAccessControlList.Private)
						);

						file.delete();
				} catch (Exception e) {
						return new ResponseEntity<>(Map.of("error", e.getMessage()), headers, HttpStatus.INTERNAL_SERVER_ERROR);
				}
				// add to db
				// <alt:"test",uploadname:"test1"> hashmap
				HashMap<String, String> metadata = new HashMap<>();
				metadata.put("uploadname", multipartFile.getOriginalFilename());
				metadata.put("alt", "test");

				BusinessPlatformApplication.mainDatabase.addUpload(user.getUuid(), uuid.toString(), metadata);

				return new ResponseEntity<>(Map.of(
								"url", BusinessPlatformApplication.s3Client.generatePresignedUrl(
												"finnacorp", uuid.toString(), new Date(System.currentTimeMillis() + 3600000
												)).toString(),
								"success", true,
								"expires", new Date(System.currentTimeMillis() + 3600000)
				), headers, HttpStatus.OK);
		}

		@DeleteMapping("/deleteFile/{uuid}")
		public ResponseEntity<Map<Object, Object>> deleteFile(@PathVariable String uuid, Principal principal) {
				if (principal == null) {
						return new ResponseEntity<>(Map.of("error", "Unauthorized"), HttpStatus.UNAUTHORIZED);
				}

				try {
						UUID.fromString(uuid);
				} catch (IllegalArgumentException e) {
						return new ResponseEntity<>(Map.of("error", "Invalid file UUID"), HttpStatus.BAD_REQUEST);
				}

				try {
						BusinessPlatformApplication.s3Client.getObjectMetadata(new GetObjectMetadataRequest("finnacorp", uuid));
				} catch (AmazonS3Exception e) {
						return new ResponseEntity<>(Map.of("error", "File not found"), HttpStatus.NOT_FOUND);
				}

				ObjectMetadata metadata = BusinessPlatformApplication.s3Client.getObjectMetadata(new GetObjectMetadataRequest("finnacorp", uuid));
				String ownerUuid = metadata.getUserMetaDataOf("owneruuid");

				Users user = (Users) ((UsernamePasswordAuthenticationToken) principal).getPrincipal();
				if (!user.getUuid().toString().equals(ownerUuid)) {
						return new ResponseEntity<>(Map.of("error", "You do not have permission to delete this file"), HttpStatus.UNAUTHORIZED);
				}

				BusinessPlatformApplication.s3Client.deleteObject(new DeleteObjectRequest("finnacorp", uuid));
				BusinessPlatformApplication.mainDatabase.removeUpload(user.getUuid(), uuid);

				return new ResponseEntity<>(Map.of("success", true), HttpStatus.OK);
		}

		private String generateFileName(MultipartFile multiPart) {
				return new Date().getTime() + "-" + multiPart.getOriginalFilename().replace(" ", "_");
		}

		private File convertMultiPartToFile(MultipartFile file) throws IOException {
				File convFile = new File(file.getOriginalFilename());
				FileOutputStream fos = new FileOutputStream(convFile);
				fos.write(file.getBytes());
				fos.close();
				return convFile;
		}

		// error
		@ExceptionHandler(Exception.class)
		public ResponseEntity<Map<Object, Object>> handleException(Exception e) {
				HttpHeaders headers = new HttpHeaders();
				headers.setContentType(MediaType.APPLICATION_JSON);
				return new ResponseEntity<>(Map.of("error", e.getMessage()), headers, HttpStatus.INTERNAL_SERVER_ERROR);
		}
}