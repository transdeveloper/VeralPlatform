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

package com.finnacorp.billing;

import com.finnacorp.Main;
import com.finnacorp.helpers.General;
import com.finnacorp.models.BillingMethod;
import com.finnacorp.models.User;
import com.stripe.model.Charge;
import com.stripe.param.ChargeCreateParams;

public class ChargeClient {
	private static User user;

	/**
	 * Constructor to initialize the ChargeClient with a user.
	 *
	 * @param user the user for whom the charge operations will be performed
	 */
	public ChargeClient(User user) {
		ChargeClient.user = user;
	}

	/**
	 * Checks if a card with the given ID exists for the user.
	 *
	 * @param cid the card ID to check
	 * @return true if the card exists, false otherwise
	 */
	public Boolean doesCardExist(int cid) {
		try {
			BillingMethod method = Main.mainDatabase.getBillingMethodByUserAndCid(user, cid);
			return method != null; // Returns true if the card exists
		} catch (Exception e) {
			e.printStackTrace();
			return false; // Error occurred while checking card existence
		}
	}

	/**
	 * Charges a card with the given ID for the specified price.
	 *
	 * @param cid   the card ID to charge
	 * @param price the amount to charge in GBP
	 * @return true if the charge was successful, false otherwise
	 */
	public Boolean chargeCard(int cid, double price) {
		// convert double into cents
		Long amountInCents = Math.round(price * 100);
		try {
			BillingMethod method = Main.mainDatabase.getBillingMethodByUserAndCid(user, cid);
			if (method == null) {
				return false; // Invalid card ID
			}

			String[] exp = method.getExp().split("/");
			if (General.isCardExpired(exp[0], exp[1])) {
				return false; // Card is expired
			}

			ChargeCreateParams params = ChargeCreateParams.builder()
							.setAmount(amountInCents)
							.setCurrency("GBP")
							.setCustomer(method.getCustomerid())
							.setSource(method.getSource())
							.setDescription("Payment from " + user.getEmail())
							.build();

			Charge charge = Charge.create(params);
			return charge != null && charge.getPaid();
		} catch (Exception e) {
			e.printStackTrace();
			return false; // Error occurred during charge
		}
	}
}
