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

package com.finnacorp.businessplatform;

import com.google.gson.Gson;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.secretsmanager.SecretsManagerClient;
import software.amazon.awssdk.services.secretsmanager.model.GetSecretValueRequest;
import software.amazon.awssdk.services.secretsmanager.model.GetSecretValueResponse;

import java.util.Map;

public class SecretsManager {
		public Map<String, String> getSecret(String secretName) {
				Region region = Region.of("il-central-1");

				SecretsManagerClient client = SecretsManagerClient.builder()
								.region(region)
								.build();

				GetSecretValueRequest getSecretValueRequest = GetSecretValueRequest.builder()
								.secretId(secretName)
								.build();

				GetSecretValueResponse getSecretValueResponse;

				if (!BusinessPlatformApplication.isProduction) {
						log("AWS", secretName);
				}
				try {
						getSecretValueResponse = client.getSecretValue(getSecretValueRequest);
				} catch (Exception e) {
						throw e;
				}
				Gson gson = new Gson();
				return gson.fromJson(getSecretValueResponse.secretString(), Map.class);
		}

		private void log(String method, String message) {
				new Logger(Logger.LogLevel.INFO, String.format("SecretsManager[%s]: Retrieving key '%s'", method, message)).log();
		}
}