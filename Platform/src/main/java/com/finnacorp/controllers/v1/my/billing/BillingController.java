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

package com.finnacorp.controllers.v1.my.billing;

import com.finnacorp.Main;
import com.finnacorp.helpers.General;
import com.finnacorp.models.BillingMethod;
import com.finnacorp.models.User;
import com.stripe.model.Charge;
import com.stripe.param.ChargeCreateParams;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/v1/my/billing")
public class BillingController {

	private static final double STRIPE_PERCENT = 3.5;
	private static final double FIXED_FEE = 0.20;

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
	 * Fetches the authenticated user from the security principal.
	 *
	 * @param principal the security principal containing user information
	 * @return the authenticated User object, or null if not found
	 */
	private User getAuthenticatedUser(Principal principal) {
		if (principal instanceof UsernamePasswordAuthenticationToken token) {
			return Main.mainDatabase.getUserByUUID(((User) token.getPrincipal()).getUuid());
		}
		return null;
	}

	/**
	 * Returns all saved billing cards for the authenticated user.
	 */
	@GetMapping(value = "/cards", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<Map<String, Object>> getCards(Principal principal) {
		if (principal == null) {
			return unauthorized();
		}

		User user = getAuthenticatedUser(principal);
		if (user == null) {
			return notFound("User not found", "user_not_found");
		}

		try {
			List<BillingMethod> methods = Main.mainDatabase.getBillingMethods(user);
			if (methods == null || methods.isEmpty()) {
				return ok(Map.of(
								"cards", List.of(),
								"i18n", "billing_cards_empty"
				));
			}

			Map<String, Object> cardMap = new LinkedHashMap<>();
			for (BillingMethod method : methods) {
				String id = method.getcCardId().toString();
				Map<String, Object> card = new LinkedHashMap<>();
				card.put("brand", method.getBrand());
				card.put("last4", method.getLast4());

				String[] exp = method.getExp().split("/");
				card.put("expMonth", exp[0]);
				card.put("expYear", exp[1]);
				card.put("displayName", String.format("%s •••• %s (%s/%s)", General.capitalize(method.getBrand()), method.getLast4(), exp[0], exp[1]));
				card.put("isExpired", General.isCardExpired(exp[0], exp[1]));
				cardMap.put(id, card);
			}

			return ok(Map.of(
							"cards", cardMap,
							"i18n", "billing_cards_retrieved"
			));

		} catch (Exception e) {
			return serverError(e);
		}
	}

	@GetMapping(value = "/testcharge", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<Map<String, Object>> chargeTestCard(@RequestParam("price") Double price,
	                                                          @RequestParam("cid") Integer cid,
	                                                          Principal principal) {
		if (principal == null) {
			return unauthorized();
		}

		cid = cid - 1;

		User user = getAuthenticatedUser(principal);
		if (user == null) {
			return notFound("User not found", "user_not_found");
		}

		try {
			List<BillingMethod> methods = Main.mainDatabase.getBillingMethods(user);
			if (methods == null || methods.isEmpty() || cid < 0 || cid >= methods.size()) {
				return badRequest("Invalid card ID", "invalid_card_id");
			}

			String[] exp = methods.get(cid).getExp().split("/");
			if (General.isCardExpired(exp[0], exp[1])) {
				return badRequest("Card is expired", "card_expired");
			}

			BillingMethod method = methods.get(cid);
			double gross = calculateGrossCharge(price, STRIPE_PERCENT, FIXED_FEE);

			ChargeCreateParams params = ChargeCreateParams.builder()
							.setAmount(Math.round(gross * 100)) // GBP cents
							.setCurrency("GBP")
							.setCustomer(method.getCustomerid())
							.setSource(method.getSource())
							.setDescription("Payment from " + user.getEmail())
							.build();

			Charge charge = Charge.create(params);

			return ok(Map.of(
							"charge", Map.of(
											"id", charge.getId(),
											"amount", charge.getAmount(),
											"currency", charge.getCurrency(),
											"status", charge.getStatus(),
											"description", charge.getDescription(),
											"created", charge.getCreated()
							),
							"i18n", "billing_success"
			));

		} catch (Exception e) {
			return serverError(e);
		}
	}

	// Reusable response builders

	private ResponseEntity<Map<String, Object>> unauthorized() {
		return ResponseEntity.status(401).body(Map.of(
						"success", false,
						"error", "Unauthorized",
						"i18n", "unauthorized",
						"timestamp", System.currentTimeMillis()
		));
	}

	private ResponseEntity<Map<String, Object>> notFound(String error, String i18n) {
		return ResponseEntity.status(404).body(Map.of(
						"success", false,
						"error", error,
						"i18n", i18n,
						"timestamp", System.currentTimeMillis()
		));
	}

	private ResponseEntity<Map<String, Object>> badRequest(String error, String i18n) {
		return ResponseEntity.status(400).body(Map.of(
						"success", false,
						"error", error,
						"i18n", i18n,
						"timestamp", System.currentTimeMillis()
		));
	}

	private ResponseEntity<Map<String, Object>> serverError(Exception e) {
		return ResponseEntity.status(500).body(Map.of(
						"success", false,
						"error", "Internal Server Error",
						"i18n", "internal_server_error",
						"timestamp", System.currentTimeMillis(),
						"details", e.getMessage()
		));
	}

	private ResponseEntity<Map<String, Object>> ok(Map<String, Object> body) {
		Map<String, Object> response = new HashMap<>(body);
		response.put("success", true);
		response.put("timestamp", System.currentTimeMillis());
		return ResponseEntity.ok(response);
	}
}