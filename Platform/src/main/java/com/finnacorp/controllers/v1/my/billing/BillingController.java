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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.finnacorp.MainPlatform;
import com.finnacorp.financial.ChargeClient;
import com.finnacorp.financial.Currency;
import com.finnacorp.financial.Money;
import com.finnacorp.helpers.General;
import com.finnacorp.models.BillingMethod;
import com.finnacorp.models.User;
import com.stripe.exception.InvalidRequestException;
import com.stripe.model.Charge;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/v1/my/billing")
public class BillingController {

	/**
	 * Fetches the authenticated user from the security principal.
	 *
	 * @param principal the security principal containing user information
	 * @return the authenticated User object, or null if not found
	 */
	private User getAuthenticatedUser(Principal principal) {
		if (principal instanceof UsernamePasswordAuthenticationToken token) {
			return MainPlatform.mainDatabase.getUserByUUID(((User) token.getPrincipal()).getUuid());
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
			List<BillingMethod> methods = MainPlatform.mainDatabase.getBillingMethods(user);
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

	// client places order
	@GetMapping(value = "/testcharge", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<Map<String, Object>> chargeTestCard(@RequestParam("price") Double price,
	                                                          @RequestParam("cid") Integer cid,
	                                                          Principal principal) {
		if (principal == null) {
			return unauthorized();
		}

//		cid = cid - 1;

		User user = getAuthenticatedUser(principal);
		if (user == null) {
			return notFound("User not found", "user_not_found");
		}


		// cid cannot be null or less than 1
		if (cid == null || cid < 1) {
			return badRequest("Invalid card ID", "invalid_card_id");
		}

		try {
			ChargeClient cc = new ChargeClient(user);
			if (!cc.doesCardExist(cid)) {
				return badRequest("Invalid card ID", "invalid_card_id");
			}
			Charge cCharge = cc.preAuthoriseCard(cid, new Money(Currency.TRY, BigDecimal.valueOf(40.50)));
			// todo: IMPORTANT NOTE, always take money in TRY according to TCMB rates, we may lose abit but its okay. We must note the rates, gbp and try calculated and store this.
			// Payments will be delayed by a week, when its a mass-payout, we can collect interest on the money in the meantime.

			if (!cCharge.getPaid()) {
				return badRequest("Failed to charge test card", "charge_failed");
			}

			// we must save chargeId, for refunds
			ObjectMapper mapper = new ObjectMapper();
			JsonNode chargeJson = mapper.readTree(cCharge.toJson());

			return ok(Map.of(
							"success", true,
							"message", "Test charge successful",
							"i18n", "billing_test_charge_success",
							"amount", cCharge.getAmount() / 100.0, // Convert from cents to GBP
							"chargeId", cCharge.getId(),
							"output", chargeJson,
							"timestamp", System.currentTimeMillis()
			));
		} catch (Exception e) {
			return serverError(e);
		}
	}

	// the idea the merchant calls something like this, instead of providing a chargeId just providing a orderid or something
	@GetMapping(value = "/accept", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<Map<String, Object>> chargeTestCard(@RequestParam("id") String chargeId, Principal principal) {
		if (principal == null) return unauthorized();

		User user = getAuthenticatedUser(principal);
		if (user == null) return notFound("User not found", "user_not_found");

		try {
			ChargeClient cc = new ChargeClient(user);
			Charge getCharge = Charge.retrieve(chargeId);
			Charge capturedCharge = cc.captureCharge(getCharge);

			if (capturedCharge == null || !capturedCharge.getPaid()) {
				return badRequest("Charge not found or already captured", "charge_not_found_or_captured");
			}

			// Convert charge JSON string to a structured JSON object using Jackson
			ObjectMapper mapper = new ObjectMapper();
			JsonNode chargeJson = mapper.readTree(capturedCharge.toJson());

			Map<String, Object> response = Map.of(
							"success", true,
							"message", "Charge accepted successfully",
							"i18n", "billing_charge_accepted",
							"amount", capturedCharge.getAmount() / 100.0,
							"chargeId", capturedCharge.getId(),
							"output", chargeJson,
							"timestamp", System.currentTimeMillis()
			);

			return ok(response);
		} catch (InvalidRequestException e) {
			return badRequest("Error processing charge: " + e.getMessage(), "charge_error");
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