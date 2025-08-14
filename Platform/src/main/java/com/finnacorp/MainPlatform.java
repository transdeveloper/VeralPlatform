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

package com.finnacorp;

import com.finnacorp.database.Database;
import com.finnacorp.database.PostgreSQL;
import com.finnacorp.financial.ExchangeRateFetcher;
import com.stripe.Stripe;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;

import java.io.*;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@SpringBootApplication
public class MainPlatform {

	public static final InternalStages stage = InternalStages.Engineering;
	public static final Boolean isProduction = stage.isProduction();

	private static final AtomicBoolean running = new AtomicBoolean(true);
	public static String mainApiUrl;
	public static String buildVersion = "1.0.0";
	public static Boolean isRunning = false;
	public static Database mainDatabase;
	public static Map<String, Double> exchangeRates = new HashMap<>();
	private static ApplicationContext springContext;

	public static void main(String[] args) throws Exception {
		System.out.printf("""
								 BusinessPlatform - Internal Software
							All rights reserved © TheFinnaCompany Ltd 2022-2025.
						
							Unauthorized use, distribution, or modification
							of this software is strictly prohibited.
						
							Starting BusinessPlatform... %s
						
							--- NEW PLATFORM ---
						%n""", isProduction ? "" : "\n\nWARNING: SERVER IS NOT IN PRODUCTION MODE. DEBUGGING ENABLED.\nSENSITIVE INFORMATION MAY BE EXPOSED. DO NOT ALLOW PUBLIC ACCESS.");

		boolean isPrParamPresent = false;
		for (String arg : args) {
			switch (arg) {
				case "-pr" -> {
					log.info("PR parameter detected. Loading server.properties from JAR.");
					isPrParamPresent = true;
				}
			}
		}

		loadProperties(isPrParamPresent);

		System.setProperty("debug", isProduction ? "false" : "true");

		springContext = SpringApplication.run(MainPlatform.class, args);

		if (establishDbConnection()) {
			log.info("Main database connection established successfully.");
		} else {
			log.error("Failed to establish main database connection. Exiting application.");
			stopApplication();
		}
		Stripe.apiKey = System.getProperty("stripe.private-key");

		exchangeRates = ExchangeRateFetcher.getExchangeRates("https://www.tcmb.gov.tr/kurlar/today.xml");

		isRunning = true;
//		new Thread(CommandListener::commandListener).start();
		commandListener();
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
							// value
							String value = System.getProperty(key);
							if (value != null && !value.isEmpty()) {
								System.out.printf("%s: %s%n", key, value);
							} else {
								System.out.printf("%s: (not set)%n", key);
							}
						}
					}
					default -> System.out.println("Invalid command.");
				}
			}
		} catch (IOException e) {
			new Logger(Logger.LogLevel.ERROR, "Error reading from command line: " + e.getMessage()).log();
		}
	}

	// establish db conn
	private static boolean establishDbConnection() {
		mainDatabase = new PostgreSQL();
		// log
		new Logger(Logger.LogLevel.INFO, "Establishing main database connection...").log();
		// log url, username, password
//		new Logger(Logger.LogLevel.INFO, "Main database URL: " + System.getProperty("spring.datasource.url")).log();
//		new Logger(Logger.LogLevel.INFO, "Main database username: " + System.getProperty("spring.datasource.username")).log();
//		new Logger(Logger.LogLevel.INFO, "Main database password: " + System.getProperty("spring.datasource.password")).log();

		return mainDatabase.setup(System.getProperty("spring.datasource.url"),
						System.getProperty("spring.datasource.username"),
						System.getProperty("spring.datasource.password"));
	}

	private static void loadProperties(boolean reload) {
		try {
			if (reload) {
				try (InputStream inputStream = MainPlatform.class.getClassLoader().getResourceAsStream("server.properties")) {
					if (inputStream != null) {
						Properties properties = new Properties();
						properties.load(inputStream);
						for (String key : properties.stringPropertyNames()) {
							System.setProperty(key, properties.getProperty(key));
						}
					} else {
						log.error("Can't load server.properties from JAR. File not found.");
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
			log.error("Can't load server.properties fallback to JAR: " + e.getMessage());
			try (InputStream inputStream = MainPlatform.class.getClassLoader().getResourceAsStream("server.properties")) {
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
				log.error("Can't load server.properties from JAR. Verify JAR integrity." + ex.getMessage());
				stopApplication();
			}
		}
	}

	public static void stopApplication() {
		isRunning = false;
		log.info("Stopping application...");
		running.set(false);
		if (springContext != null) {
			log.info("Stopping Spring...");
			SpringApplication.exit(springContext);
			log.info("Spring stopped");
		}

		log.info("Application stopped. Exiting...");
		System.exit(0);
	}
}
