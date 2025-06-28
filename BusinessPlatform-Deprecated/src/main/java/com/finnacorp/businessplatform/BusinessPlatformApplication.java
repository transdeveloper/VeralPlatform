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

import com.amazonaws.regions.Regions;
import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.AmazonS3ClientBuilder;
import com.finnacorp.businessplatform.database.Database;
import com.finnacorp.businessplatform.database.PostgreSQL;
import com.finnacorp.businessplatform.email.Email;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;

import java.io.*;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicBoolean;

@SpringBootApplication
public class BusinessPlatformApplication {

	public static final Boolean isProduction = false;
	private static final AtomicBoolean running = new AtomicBoolean(true);
	public static String mainApiUrl;
	public static Database mainDatabase;
	public static Email email;
	public static SecretsManager secretsManager = new SecretsManager();
	public static AmazonS3 s3Client;
	public static String buildVersion;
	private static Boolean isSpringStarted = false;
	private static ApplicationContext springContext;

	public static void main(String[] args) {
		System.out.printf("""
										 BusinessPlatform - Internal Software
									All rights reserved © TheFinnaCompany Ltd 2022-2025.
								
									Unauthorized use, distribution, or modification
									of this software is strictly prohibited.
								
									Starting BusinessPlatform... %s
								%n""", isProduction ? "" : "\n\nWARNING: SERVER IS NOT IN PRODUCTION MODE. DEBUGGING ENABLED.\nSENSITIVE INFORMATION MAY BE EXPOSED. DO NOT ALLOW PUBLIC ACCESS.");

		boolean isPrParamPresent = false;
		for (String arg : args) {
			switch (arg) {
				case "-pr" -> {
					new Logger(Logger.LogLevel.INFO, "PR parameter detected. Loading server.properties from JAR.").log();
					isPrParamPresent = true;
				}
			}
		}

		if (args.length == 0) {
			new Logger(Logger.LogLevel.ERROR, "No arguments provided. Exiting...").log();
			stopApplication();
		}

		if (secretsManager == null) {
			new Logger(Logger.LogLevel.ERROR, "Secrets Manager hasn't been initialized. Exiting...").log();
			stopApplication();
		}

		Map<String, String> smtpSecret = secretsManager.getSecret("smtp");
		email = new Email(smtpSecret.get("smtp-host"), "587", smtpSecret.get("smtp-username"), smtpSecret.get("smtp-password"));

		s3Client = AmazonS3ClientBuilder
				.standard()
				.withRegion(Regions.IL_CENTRAL_1)
				.build();

		loadProperties(isPrParamPresent);

		establishDatabaseConnection();
		setupRedisCredentials();

		if (System.getProperty("baseurl") == null || !System.getProperty("baseurl").matches("^(http|https)://.*$")) {
			new Logger(Logger.LogLevel.ERROR, "Invalid baseurl in server.properties. Exiting...").log();
			stopApplication();
		}
		mainApiUrl = System.getProperty("baseurl");

		buildVersion = Optional.ofNullable(System.getProperty("build.version"))
				.filter(version -> !version.equals("@project.version@"))
				.orElse("0.0.0");

		System.setProperty("debug", isProduction ? "false" : "true");

		springContext = SpringApplication.run(BusinessPlatformApplication.class, args);
		isSpringStarted = true;
		commandListener();
	}

	private static void loadProperties(boolean reload) {
		try {
			if (reload) {
				try (InputStream inputStream = BusinessPlatformApplication.class.getClassLoader().getResourceAsStream("server.properties")) {
					if (inputStream != null) {
						Properties properties = new Properties();
						properties.load(inputStream);
						for (String key : properties.stringPropertyNames()) {
							System.setProperty(key, properties.getProperty(key));
						}
					} else {
						new Logger(Logger.LogLevel.ERROR, "Can't load server.properties from JAR. File not found.").log();
						stopApplication();
					}
				}
			} else {
				Resource resource = new FileSystemResource("server.properties");
				Properties properties = new Properties();
				properties.load(resource.getInputStream());
				for (String key : properties.stringPropertyNames()) {
					System.setProperty(key, properties.getProperty(key));
				}
			}
		} catch (IOException e) {
			new Logger(Logger.LogLevel.ERROR, "Can't load server.properties fallback to JAR: " + e.getMessage()).log();
			try (InputStream inputStream = BusinessPlatformApplication.class.getClassLoader().getResourceAsStream("server.properties")) {
				if (inputStream != null) {
					File outputFile = new File("server.properties");
					try (FileOutputStream outputStream = new FileOutputStream(outputFile)) {
						byte[] buffer = new byte[1024];
						int bytesRead;
						while ((bytesRead = inputStream.read(buffer)) != -1) {
							outputStream.write(buffer, 0, bytesRead);
						}
					}
					Properties properties = new Properties();
					properties.load(new FileSystemResource(outputFile).getInputStream());
					for (String key : properties.stringPropertyNames()) {
						System.setProperty(key, properties.getProperty(key));
					}
				}
			} catch (IOException ex) {
				new Logger(Logger.LogLevel.ERROR, "Can't load server.properties from JAR. Verify JAR integrity." + ex.getMessage()).log();
				stopApplication();
			}
		}
	}

	private static void setupRedisCredentials() {
		Map<String, String> redisSecret = secretsManager.getSecret("redis");
		System.setProperty("spring.data.redis.host", redisSecret.get("redis-host"));
		System.setProperty("spring.data.redis.password", redisSecret.get("redis-password"));
		System.setProperty("spring.data.redis.port", redisSecret.get("redis-port"));
	}

	private static void establishDatabaseConnection() {
		if (secretsManager != null) {
			Map<String, String> database = BusinessPlatformApplication.secretsManager.getSecret(isProduction ? "main-database" : "postgres");
			switch (System.getProperty("main-database.type")) {
				case "postgresql":
					System.setProperty("spring.datasource.url", database.get("url"));
					System.setProperty("spring.datasource.username", database.get("username"));
					System.setProperty("spring.datasource.password", database.get("password"));
					System.setProperty("spring.datasource.driver-class-name", "org.postgresql.Driver");
					mainDatabase = new PostgreSQL();
					if (mainDatabase.setup(database.get("url"), database.get("username"), database.get("password"))) {
						new Logger(Logger.LogLevel.INFO, "Main database connection established").log();
						return;
					} else {
						new Logger(Logger.LogLevel.ERROR, "Main database connection failed").log();
						break;
					}
				default:
					new Logger(Logger.LogLevel.ERROR, "Invalid database type in server.properties. Exiting...").log();
					stopApplication();
			}
		}
		stopApplication();
	}

	private static void commandListener() {
		try (BufferedReader reader = new BufferedReader(new InputStreamReader(System.in))) {
			String line;
			while (running.get() && (line = reader.readLine()) != null) {
				switch (line) {
					case "stop" -> stopApplication();
					case "help" -> {
						System.out.println("Available commands:");
						System.out.println("stop - Stops the application.");
						System.out.println("help - Shows this help message.");
					}
					case "list-properties" -> {
						System.out.println("Available properties:");
						for (String key : System.getProperties().stringPropertyNames()) {
							System.out.println(key);
						}
					}
					default -> System.out.println("Invalid command.");
				}
			}
		} catch (IOException e) {
			new Logger(Logger.LogLevel.ERROR, "Error reading from command line: " + e.getMessage()).log();
		}
	}

	private static void stopApplication() {
		new Logger(Logger.LogLevel.INFO, "Stopping application...").log();
		running.set(false);
		if (isSpringStarted) {
			stopSpring();
		}
		mainDatabase.disconnect();
		new Logger(Logger.LogLevel.INFO, "Application stopped. Exiting...").log();
		System.exit(0); // Not recommended for production use, usually handled by external systems
	}

	private static void stopSpring() {
		new Logger(Logger.LogLevel.INFO, "Stopping Spring...").log();
		SpringApplication.exit(springContext);
		new Logger(Logger.LogLevel.INFO, "Spring stopped").log();
	}
}
