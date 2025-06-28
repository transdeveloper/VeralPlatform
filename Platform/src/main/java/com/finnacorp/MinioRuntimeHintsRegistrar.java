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

import lombok.extern.slf4j.Slf4j;
import org.reflections.Reflections;
import org.reflections.scanners.SubTypesScanner;
import org.springframework.aot.hint.BindingReflectionHintsRegistrar;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;

import java.io.Serializable;
import java.util.List;
import java.util.Set;

@Slf4j
public class MinioRuntimeHintsRegistrar implements RuntimeHintsRegistrar {
	private final BindingReflectionHintsRegistrar bindingReflectionHintsRegistrar = new BindingReflectionHintsRegistrar();
	List<String> packagesToScan = List.of(
					"io.minio",
					"org.simpleframework.xml.core"
	);

	@Override
	public void registerHints(RuntimeHints hint, ClassLoader classLoader) {
		for (String packageName : packagesToScan) {
			registerPackage(hint, packageName);
		}
	}

	private void registerPackage(RuntimeHints hint, String packageName) {
		Reflections reflections = new Reflections(packageName, new SubTypesScanner(false));
		Set<Class<?>> allTypes = reflections.getSubTypesOf(Object.class);
		log.info("Found " + allTypes.size() + " classes for package " + packageName);
		allTypes.stream().map(it -> it.getName()).sorted().forEach(it -> log.info("Registering " + it));
		allTypes.forEach(type -> {
			// Reusing behavior of @RegisterReflectionForBinding annotation
			bindingReflectionHintsRegistrar.registerReflectionHints(hint.reflection(), type);
		});
		reflections.getSubTypesOf(Serializable.class).stream().filter(it -> it.getCanonicalName() != null).forEach(type -> hint.serialization().registerType(type));
	}
}