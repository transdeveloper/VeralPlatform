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

public enum InternalStages {
	Production,
	Development,
	Testing,
	Engineering,
	QA,
	Staging,
	PreRelease,
	ReleaseCandidate;

	public static InternalStages fromString(String stage) {
		try {
			return InternalStages.valueOf(stage);
		} catch (IllegalArgumentException e) {
			throw new IllegalArgumentException("Invalid internal stage: " + stage);
		}
	}

	public boolean isProduction() {
		return this == Production;
	}
	
	public boolean isDevelopment() {
		return this == Development || this == Testing || this == Engineering || this == QA || this == Staging || this == PreRelease || this == ReleaseCandidate;
	}
}
