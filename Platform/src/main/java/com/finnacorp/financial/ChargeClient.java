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

package com.finnacorp.financial;

import com.finnacorp.MainPlatform;
import com.finnacorp.helpers.General;
import com.finnacorp.models.BillingMethod;
import com.finnacorp.models.User;
import com.stripe.exception.InvalidRequestException;
import com.stripe.model.Charge;
import com.stripe.model.Refund;
import com.stripe.param.ChargeCreateParams;
import com.stripe.param.RefundCreateParams;

public class ChargeClient {
	private static final double STRIPE_PERCENT = 3.5;
	private static final double FIXED_FEE = 0.20;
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
	 * Calculates the gross charge needed to receive the desired net amount after fees.
	 *
	 * @param net      the net amount we want to receive (e.g., £10.00)
	 * @param percent  the percentage fee charged by the payment processor (e.g., Stripe)
	 * @param fixedFee the fixed fee charged by the payment processor (e.g., Stripe)
	 * @return the gross charge amount that should be charged to the customer
	 */
	public static double calculateGrossCharge(double net, double percent, double fixedFee) {
		return (net + fixedFee) / (1 - (percent / 100.0));
	}

	/**
	 * Checks if a card with the given ID exists for the user.
	 *
	 * @param cid the card ID to check
	 * @return true if the card exists, false otherwise
	 */
	public Boolean doesCardExist(int cid) {
		try {
			BillingMethod method = MainPlatform.mainDatabase.getBillingMethodByUserAndCid(user, cid);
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
	public Charge chargeCard(int cid, Money price) {
		try {
			BillingMethod method = MainPlatform.mainDatabase.getBillingMethodByUserAndCid(user, cid);
			if (method == null) {
				return null;
			}

			String[] exp = method.getExp().split("/");
			if (General.isCardExpired(exp[0], exp[1])) {
				return null;
			}

			Currency cardCurrency = price.getCurrency();

			// Stripe requires currency as lowercase ISO code, e.g., "gbp" or "usd"
			String stripeCurrency;

			// Only GBP and USD are supported; convert if needed
//			if (cardCurrency == Currency.GBP || cardCurrency == Currency.USD) {
//				stripeCurrency = cardCurrency.name().toLowerCase();
//			} else {
//				// Convert to GBP as default if not GBP or USD
//				Double convertedValue = convert(cardCurrency.name(), "GBP", price.getValue());
//				if (convertedValue == null) return null; // Conversion failed
//				price = new Money(Currency.GBP, convertedValue);
//				stripeCurrency = "gbp";
//			}

			ChargeCreateParams params = ChargeCreateParams.builder()
							.setAmount(price.getValueInCents())
//							.setCurrency(stripeCurrency)
							.setCurrency(cardCurrency.getCode())
							.setCustomer(method.getCustomerid())
							.setSource(method.getSource())
							.setDescription("Payment from " + user.getEmail())
							.setCapture(true) // Automatically capture the charge
							.build();

			Charge charge = Charge.create(params);

			if (charge != null && charge.getPaid()) {
				return charge.capture(); // Return the successful charge object
			} else {
				// Charge failed or was not paid
				return null;
			}

		} catch (Exception e) {
			e.printStackTrace();
			return null;
		}
	}

	// authorise

	/**
	 * Authorises a card with the given ID for the specified price without capturing it immediately.
	 *
	 * @param cid   the card ID to authorise
	 * @param price the amount to authorise in GBP
	 * @return the Charge object if successful, null otherwise
	 */
	public Charge preAuthoriseCard(int cid, Money price) {
		try {
			BillingMethod method = MainPlatform.mainDatabase.getBillingMethodByUserAndCid(user, cid);
			if (method == null) {
				return null;
			}

			String[] exp = method.getExp().split("/");
			if (General.isCardExpired(exp[0], exp[1])) {
				return null;
			}

			Currency cardCurrency = price.getCurrency();

			// Stripe requires currency as lowercase ISO code, e.g., "gbp" or "usd"
			String stripeCurrency;

			// Only GBP and USD are supported; convert if needed
//			if (cardCurrency == Currency.GBP || cardCurrency == Currency.USD) {
//				stripeCurrency = cardCurrency.name().toLowerCase();
//			} else {
//				// Convert to GBP as default if not GBP or USD
//				Double convertedValue = convert(cardCurrency.name(), "GBP", price.getValue());
//				if (convertedValue == null) return null; // Conversion failed
//				price = new Money(Currency.GBP, convertedValue);
//				stripeCurrency = "gbp";
//			}

			ChargeCreateParams params = ChargeCreateParams.builder()
							.setAmount(price.getValueInCents())
//							.setCurrency(stripeCurrency)
							.setCurrency(cardCurrency.getCode())
							.setCustomer(method.getCustomerid())
							.setSource(method.getSource())
							.setDescription("Payment from " + user.getEmail())
							.setCapture(false)
							.build();

			Charge charge = Charge.create(params);

			if (charge != null && charge.getPaid()) {
				return charge;
			} else {
				return null;
			}

		} catch (Exception e) {
			e.printStackTrace();
			return null;
		}
	}

	/**
	 * Captures a previously authorized charge.
	 *
	 * @param chargeId the ID of the charge to capture
	 * @return the captured Charge object, or null if the charge was not found or already paid
	 */
	public Charge captureCharge(String chargeId) {
		try {
			Charge charge = Charge.retrieve(chargeId);
			if (charge != null) {
				return charge.capture(); // Capture the charge if it was authorized
			} else {
				return null; // Charge not found or already paid
			}
		} catch (Exception e) {
			e.printStackTrace();
			return null; // Error occurred while capturing the charge
		}
	}

	/**
	 * Captures a previously authorized charge.
	 *
	 * @param charge the Charge object to capture
	 * @return the captured Charge object, or null if the charge was not found or already paid
	 */
	public Charge captureCharge(Charge charge) {
		try {
			if (charge != null) {
				return charge.capture(); // Capture the charge if it was authorized
			} else {
				return null; // Charge not found or already paid
			}
		} catch (InvalidRequestException e) {
//			e.printStackTrace();
			return null; // Error occurred while capturing the charge
		} catch (Exception e) {
			e.printStackTrace();
			return null; // General error occurred while capturing the charge
		}
	}


	public Double convert(String originalCurrency, String targetCurrency, Double amount) {
		// either originalCurrency or targetCurrency must be TRY
		if (!(originalCurrency.equalsIgnoreCase("TRY") || targetCurrency.equalsIgnoreCase("TRY"))) {
			return null;
		}

		String key = originalCurrency.toUpperCase() + "/" + targetCurrency.toUpperCase();
		Double rate = MainPlatform.exchangeRates.get(key);

		if (rate == null) return null; // rate not available

		return amount * rate;
	}

	// refund
	public Refund refundCharge(String chargeId) {
		try {
			Charge charge = Charge.retrieve(chargeId);
			if (charge != null) {
				RefundCreateParams refundParams = RefundCreateParams.builder()
								.setCharge(chargeId)
								.build();
				Refund refund = Refund.create(refundParams);
				if (refund != null && refund.getStatus().equals("succeeded")) {
					return refund; // Return the successful refund object
				} else {
					return null; // Refund failed or was not successful
				}
			} else {
				return null; // Charge not found
			}
		} catch (Exception e) {
			e.printStackTrace();
			return null; // Error occurred while refunding the charge
		}
	}
}
