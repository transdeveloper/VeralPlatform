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

package com.finnacorp.security;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class Hash {
	private static final int bcryptRounds = 10;

	/**
	 * Generates a SHA-256 hash of the input string.
	 *
	 * @param input the string to hash
	 * @return the SHA-256 hash as a hexadecimal string
	 * @throws NoSuchAlgorithmException if the SHA-256 algorithm is not available
	 */
	public static String Sha256Hash(String input) throws NoSuchAlgorithmException {
		MessageDigest digest = MessageDigest.getInstance("SHA-256");
		byte[] encodedHash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
		StringBuilder hexString = new StringBuilder(2 * encodedHash.length);
		for (byte b : encodedHash) {
			String hex = Integer.toHexString(0xff & b);
			if (hex.length() == 1) {
				hexString.append('0');
			}
			hexString.append(hex);
		}
		return hexString.toString();
	}

	/**
	 * Generates a BCrypt hash of the given password.
	 *
	 * @param password the password to hash
	 * @return the BCrypt hash of the password
	 */
	public static String BcryptHash(String password) {
		BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(bcryptRounds);
		return encoder.encode(password);
	}

	/**
	 * Verifies a password against a BCrypt hash.
	 *
	 * @param hash     the BCrypt hash to verify against
	 * @param password the password to verify
	 * @return "true" if the password matches the hash, "false" otherwise
	 */
	public static String BcryptVerify(String hash, String password) {
		BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(bcryptRounds);
		return encoder.matches(password, hash) ? "true" : "false";
	}
}