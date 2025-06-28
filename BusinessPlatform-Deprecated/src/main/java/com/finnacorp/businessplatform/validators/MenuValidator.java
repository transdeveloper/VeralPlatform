/*
 * Copyright (c) 2025 TheFinnaCompany Ltd. All rights reserved.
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

package com.finnacorp.businessplatform.validators;

import com.amazonaws.services.s3.model.GetObjectMetadataRequest;
import com.amazonaws.services.s3.model.ObjectMetadata;
import com.finnacorp.businessplatform.BusinessPlatformApplication;
import com.google.gson.*;

import java.util.HashMap;
import java.util.UUID;


public class MenuValidator {
		private final String menu;

		public MenuValidator(String menu) {
				this.menu = menu;
		}

		public Boolean test(UUID userUUID) {
				Gson gson = new Gson();

				try {
						// Parse the JSON into a JsonArray
						JsonArray jsonArray = gson.fromJson(menu, JsonArray.class);

						// Validate the structure for each item in the array
						for (int i = 0; i < jsonArray.size(); i++) {
								JsonObject item = jsonArray.get(i).getAsJsonObject();

								// Validate each item and stop if there's an error
								String error = validateItem(item, userUUID);
								if (error != null) {
										return false;
								}
						}
						return true;
				} catch (JsonSyntaxException e) {
						return false;
				}
		}

		// Method to evaluate and return problems in the JSON
		public String evaluate(UUID userUUID) {
				Gson gson = new Gson();
				StringBuilder errors = new StringBuilder();

				try {
						// Parse the JSON into a JsonArray
						JsonArray jsonArray = gson.fromJson(menu, JsonArray.class);

						// Validate the structure for each item in the array
						for (int i = 0; i < jsonArray.size(); i++) {
								JsonObject item = jsonArray.get(i).getAsJsonObject();

								// Validate each item and collect errors
								String error = validateItem(item, userUUID);
								if (error != null) {
										errors.append("Error in item ").append(i + 1).append(": ").append(error).append(".");
								}
						}
				} catch (JsonSyntaxException e) {
						errors.append("Error: Invalid JSON syntax.\n");
				}

				return errors.length() == 0 ? "Menu is valid." : errors.toString();
		}

		// Validate individual item structure and return error message if invalid
		private String validateItem(JsonObject item, UUID userUUID) {
				// Validate 'id'
				if (!isValidInteger(item, "id")) {
						return "Invalid 'id', must be an integer.";
				}

				// Validate 'name'
				if (!isValidNonEmptyString(item, "name")) {
						return "Invalid 'name', must be a non-empty string.";
				}

				// Validate 'description'
				if (!isValidNonEmptyString(item, "description")) {
						return "Invalid 'description', must be a non-empty string.";
				}

				// Validate 'price'
				if (!isValidNumber(item, "price")) {
						return "Invalid 'price', must be a number.";
				}

				// Validate 'priority'
				if (!isValidInteger(item, "priority")) {
						return "Invalid 'priority', must be an integer.";
				}

				// Validate 'images'
				if (!item.has("images") || !item.get("images").isJsonArray()) {
						return "'images' must be a non-empty array.";
				}

				JsonArray imagesArray = item.getAsJsonArray("images");
				if (imagesArray.size() == 0) {
						return "'images' must be a non-empty array.";
				}

				for (JsonElement imageElement : imagesArray) {
						if (!imageElement.isJsonPrimitive() || !isValidUUID(imageElement.getAsString())) {
								return "'images' must contain valid UUIDs.";
						}

						String imagePath = imageElement.getAsString();
						HashMap<String, String> dbResult = BusinessPlatformApplication.mainDatabase.getUploadByPath(imagePath);

						if (dbResult == null) {
								return "The image with path '" + imagePath + "' does not exist.";
						}

						if (!Boolean.parseBoolean(dbResult.get("publicaccess"))) {
								return "The image with path '" + imagePath + "' is not publicly accessible.";
						}

						try {
								ObjectMetadata metadata = BusinessPlatformApplication.s3Client
												.getObjectMetadata(new GetObjectMetadataRequest("finnacorp", imagePath));
								String ownerUuid = metadata.getUserMetaDataOf("owneruuid");
								if (!userUUID.toString().equalsIgnoreCase(ownerUuid)) {
										return "The image with path '" + imagePath + "' does not belong to you.";
								}
						} catch (Exception e) {
								return "Error validating S3 object metadata for image path '" + imagePath + "'.";
						}
				}

				return null;
		}

		private boolean isValidInteger(JsonObject item, String key) {
				return item.has(key)
								&& item.get(key).isJsonPrimitive()
								&& item.get(key).getAsJsonPrimitive().isNumber()
								&& item.get(key).getAsDouble() % 1 == 0;
		}

		private boolean isValidNumber(JsonObject item, String key) {
				return item.has(key)
								&& item.get(key).isJsonPrimitive()
								&& item.get(key).getAsJsonPrimitive().isNumber();
		}

		private boolean isValidNonEmptyString(JsonObject item, String key) {
				return item.has(key)
								&& item.get(key).isJsonPrimitive()
								&& !item.get(key).getAsString().isEmpty();
		}

		private boolean isValidUUID(String uuid) {
				return uuid.matches("^[a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12}$");
		}
}
