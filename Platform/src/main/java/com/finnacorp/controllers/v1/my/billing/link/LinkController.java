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

package com.finnacorp.controllers.v1.my.billing.link;

import com.finnacorp.MainPlatform;
import com.finnacorp.models.BillingMethod;
import com.finnacorp.models.User;
import com.stripe.exception.StripeException;
import com.stripe.model.Charge;
import com.stripe.model.Customer;
import com.stripe.param.ChargeCreateParams;
import com.stripe.param.CustomerCreateParams;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/v1/my/billing/link")
public class LinkController {

	@PutMapping(value = "", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<Map<Object, Object>> index(@RequestBody HashMap<Object, Object> body,
	                                                 Principal principal) {
		if (principal == null) {
			return ResponseEntity.status(401).body(Map.of(
							"success", false,
							"error", "Unauthorized",
							"i18n", "unauthorized",
							"timestamp", System.currentTimeMillis()
			));
		}

		User user = MainPlatform.mainDatabase.getUserByUUID(((User) ((UsernamePasswordAuthenticationToken) principal).getPrincipal()).getUuid());
		if (user == null) {
			return ResponseEntity.status(404).body(Map.of(
							"success", false,
							"error", "User not found",
							"i18n", "user_not_found",
							"timestamp", System.currentTimeMillis()
			));
		}

		if (!body.containsKey("stripeToken") || body.get("stripeToken") == null || body.get("stripeToken").toString().isEmpty()) {
			return ResponseEntity.status(400).body(Map.of(
							"success", false,
							"error", "Stripe token is required",
							"i18n", "stripe_token_required",
							"timestamp", System.currentTimeMillis()
			));
		}

		try {
			// Create Stripe customer with source
			CustomerCreateParams params = CustomerCreateParams.builder()
							.setName(user.getDisplay_name())
							.setEmail(user.getEmail())
							.setSource(body.get("stripeToken").toString()) // e.g. "tok_visa"
							.build();

			Customer customer = Customer.create(params);

			// Get the default source (usually a card)
			String defaultSourceId = customer.getDefaultSource();
			if (defaultSourceId == null || defaultSourceId.isEmpty()) {
				return ResponseEntity.status(500).body(Map.of(
								"success", false,
								"error", "No default payment source found",
								"i18n", "default_source_missing",
								"timestamp", System.currentTimeMillis()
				));
			}

			// Charge the card
			ChargeCreateParams chargeParams = ChargeCreateParams.builder()
							.setAmount(30L) // in cents
							.setCurrency("GBP")
							.setCustomer(customer.getId())
							.setDescription("Verification charge for " + user.getEmail())
							.setSource(defaultSourceId) // use source from customer
							.build();

			Charge charge = Charge.create(chargeParams);

			// verify charge succeeded
			if (!charge.getPaid()) {
				return ResponseEntity.status(500).body(Map.of(
								"success", false,
								"error", "We were unable to charge your card to verify it",
								"i18n", "verification_charge_failed",
								"timestamp", System.currentTimeMillis()
				));
			}

			// save card details to the database
//			customer.getId()
//			defaultSourceId\
			if (charge.getPaymentMethodDetails().getCard() == null) {
				return ResponseEntity.status(500).body(Map.of(
								"success", false,
								"error", "No card details found in charge",
								"i18n", "card_details_missing",
								"timestamp", System.currentTimeMillis()
				));
			}

//			charge.getPaymentMethodDetails().getCard().getExpMonth()
//			charge.getPaymentMethodDetails().getCard().getExpYear()

//			charge.getPaymentMethodDetails().getCard().getLast4()

			BillingMethod billingMethod = new BillingMethod();
			billingMethod.setUseruuid(user.getUuid());
			billingMethod.setBrand(charge.getPaymentMethodDetails().getCard().getBrand());
			billingMethod.setDisplayname(charge.getPaymentMethodDetails().getCard().getBrand() + " **** **** **** " + charge.getPaymentMethodDetails().getCard().getLast4());
			billingMethod.setExp(String.format("%02d/%d", charge.getPaymentMethodDetails().getCard().getExpMonth(), charge.getPaymentMethodDetails().getCard().getExpYear()));
			billingMethod.setLast4(charge.getPaymentMethodDetails().getCard().getLast4());
			billingMethod.setCustomerid(customer.getId());
			billingMethod.setSource(defaultSourceId);

			Boolean processed = MainPlatform.mainDatabase.addBillingMethod(user, billingMethod);

			if (!processed) {
				return ResponseEntity.status(500).body(Map.of(
								"success", false,
								"error", "Failed to save billing method",
								"i18n", "billing_method_save_failed",
								"timestamp", System.currentTimeMillis()
				));
			}
			// Return success
			return ResponseEntity.ok(Map.of(
							"success", true,
							"message", "Your card has been successfully added to your account",
							"i18n", "card_added_successfully",
							"timestamp", System.currentTimeMillis(),
							"body", body
			));

		} catch (StripeException e) {
			return ResponseEntity.status(500).body(Map.of(
							"success", false,
							"error", e.getMessage(),
							"i18n", "stripe_exception",
							"timestamp", System.currentTimeMillis()
			));
		} catch (Exception e) {
			return ResponseEntity.status(500).body(Map.of(
							"success", false,
							"error", "An unexpected error occurred: " + e.getMessage(),
							"i18n", "unexpected_error",
							"timestamp", System.currentTimeMillis()
			));
		}
	}
}