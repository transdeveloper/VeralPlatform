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

package com.finnacorp.controllers.v1.cart;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.finnacorp.MainPlatform;
import com.finnacorp.financial.ChargeClient;
import com.finnacorp.financial.Currency;
import com.finnacorp.financial.Money;
import com.finnacorp.models.Menu;
import com.finnacorp.models.MenuItem;
import com.finnacorp.models.User;
import com.stripe.model.Charge;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.security.Principal;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/v1/cart/")
public class CartController {

	private static final String CART_KEY_PREFIX = "cart:";
	private static final long CART_TTL_DAYS = 1;
	private final double fee = 0.035;
	@Autowired
	private RedisTemplate<String, String> redisTemplate;
	@Autowired
	private ObjectMapper objectMapper;

	@PostMapping(value = "/add", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<Map<String, Object>> addToCart(
					@RequestParam("menuUuid") UUID menuUuid,
					@Valid @RequestBody CartItemRequest request,
					Principal principal) {

		if (!(principal instanceof UsernamePasswordAuthenticationToken)) {
			return buildResponse(HttpStatus.UNAUTHORIZED, "Authentication required", false, null);
		}

		User user = extractUser(principal);
		if (user == null) {
			return buildResponse(HttpStatus.UNAUTHORIZED, "Invalid user authentication", false, null);
		}
		String cartKey = CART_KEY_PREFIX + user.getUuid();

		try {
			Menu menu = MainPlatform.mainDatabase.getMenuByUUID(menuUuid);
			if (menu == null) {
				return buildResponse(HttpStatus.NOT_FOUND, "Menu not found", false, null);
			}

			MenuItem menuItem = findMenuItem(menu, request.getId());
			if (menuItem == null) {
				return buildResponse(HttpStatus.NOT_FOUND,
								"Item with ID " + request.getId() + " not found", false, null);
			}

			List<CartItem> cartItems = getFromRedisCart(cartKey);

			// Prevent mixing items from different restaurants
			boolean sameRestaurant = cartItems.stream()
							.map(CartItem::getMenuUuid)
							.filter(uuid -> !uuid.equals(menuUuid))
							.map(MainPlatform.mainDatabase::getMenuByUUID)
							.filter(Objects::nonNull)
							.allMatch(existingMenu ->
											existingMenu.getRestaurant().getUuid().equals(menu.getRestaurant().getUuid()));

			if (!sameRestaurant) {
				return buildResponse(HttpStatus.BAD_REQUEST,
								"Cannot add items from different restaurants in the same cart", false, null);
			}

			// if 		if (request.getQuantity() == 0 || request.getQuantity() < 0) {
			//			// remove
			//			List<CartItem> cartItems = getFromRedisCart(cartKey);
			//
			//			boolean removed = cartItems.removeIf(item -> item.getItemId().equals(itemId));
			//			if (!removed) {
			//				return buildResponse(HttpStatus.NOT_FOUND,
			//								"Item with ID " + itemId + " not found in cart", false, null);
			//			}
			//
			//			updateRedisCart(cartKey, cartItems);
			////			return buildResponse(HttpStatus.BAD_REQUEST, "Quantity must be positive", false, null);
			//		}

			if (request.getQuantity() <= 0) {
				// remove
				boolean removed = cartItems.removeIf(item -> item.getItemId().equals(menuItem.getId()));
				if (!removed) {
					return buildResponse(HttpStatus.NOT_FOUND,
									"Item with ID " + menuItem.getId() + " not found in cart", false, null);
				}
				updateRedisCart(cartKey, cartItems);
				log.info("Removed item {} from cart for user {}", menuItem.getId(), user.getUuid());
				return buildResponse(HttpStatus.OK, "Item removed from cart successfully", true, null);
			}

			CartItem cartItem = new CartItem(
							menuItem.getId(),
							menuUuid,
							request.getQuantity(),
							menuItem.getPrice().getValue()
			);

			addToRedisCart(cartKey, cartItem);
			log.info("Added item {} to cart for user {}", menuItem.getId(), user.getUuid());

			return buildResponse(HttpStatus.OK, "Item added to cart successfully", true, null);

		} catch (Exception e) {
			log.error("Failed to add item to cart for user {}: {}", user.getUuid(), e.getMessage(), e);
			return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR,
							"Failed to add item to cart: " + e.getMessage(), false, null);
		}
	}

	@DeleteMapping(value = "/remove", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<Map<String, Object>> removeFromCart(
					@RequestParam(value = "itemId") Integer itemId,
					Principal principal) {

		if (principal == null || !(principal instanceof UsernamePasswordAuthenticationToken)) {
			return buildResponse(HttpStatus.UNAUTHORIZED, "Authentication required", false, null);
		}

		User user = extractUser(principal);
		if (user == null) {
			return buildResponse(HttpStatus.UNAUTHORIZED, "Invalid user authentication", false, null);
		}

		try {
			String cartKey = CART_KEY_PREFIX + user.getUuid();
			List<CartItem> cartItems = getFromRedisCart(cartKey);

			boolean removed = cartItems.removeIf(item -> item.getItemId().equals(itemId));
			if (!removed) {
				return buildResponse(HttpStatus.NOT_FOUND,
								"Item with ID " + itemId + " not found in cart", false, null);
			}

			updateRedisCart(cartKey, cartItems);
			log.info("Removed item {} from cart for user {}", itemId, user.getUuid());
			return buildResponse(HttpStatus.OK, "Item removed from cart successfully", true, null);

		} catch (Exception e) {
			log.error("Failed to remove item from cart for user {}: {}", user.getUuid(), e.getMessage());
			return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR,
							"Failed to remove item from cart: " + e.getMessage(), false, null);
		}
	}

	//	@PatchMapping(value = "/adjust", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
	@PatchMapping(value = "/add", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<Map<String, Object>> adjustQuantity(
					@Valid @RequestBody CartItemAdjustRequest request,
					Principal principal) {

		if (!(principal instanceof UsernamePasswordAuthenticationToken)) {
			return buildResponse(HttpStatus.UNAUTHORIZED, "Authentication required", false, null);
		}

		User user = extractUser(principal);
		if (user == null) {
			return buildResponse(HttpStatus.UNAUTHORIZED, "Invalid user authentication", false, null);
		}

		try {
			String cartKey = CART_KEY_PREFIX + user.getUuid();
			List<CartItem> cartItems = getFromRedisCart(cartKey);

			Optional<CartItem> targetItem = cartItems.stream()
							.filter(item -> item.getItemId().equals(request.getId()))
							.findFirst();

			if (targetItem.isEmpty()) {
				return buildResponse(HttpStatus.NOT_FOUND,
								"Item with ID " + request.getId() + " not found in cart", false, null);
			}

			if (request.getQuantity() <= 0) {
				return buildResponse(HttpStatus.BAD_REQUEST,
								"Quantity must be positive", false, null);
			}

			targetItem.get().setQuantity(request.getQuantity());
			updateRedisCart(cartKey, cartItems);

			log.info("Adjusted quantity for item {} to {} for user {}",
							request.getId(), request.getQuantity(), user.getUuid());
			return buildResponse(HttpStatus.OK, "Item quantity updated successfully", true, null);

		} catch (Exception e) {
			log.error("Failed to adjust quantity for user {}: {}", user.getUuid(), e.getMessage());
			return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR,
							"Failed to adjust item quantity: " + e.getMessage(), false, null);
		}
	}

	@GetMapping(value = "/total", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<Map<String, Object>> getCartTotal(Principal principal) {
		if (principal == null || !(principal instanceof UsernamePasswordAuthenticationToken)) {
			return buildResponse(HttpStatus.UNAUTHORIZED, "Authentication required", false, null);
		}

		User user = extractUser(principal);
		if (user == null) {
			return buildResponse(HttpStatus.UNAUTHORIZED, "Invalid user authentication", false, null);
		}

		try {
			String cartKey = CART_KEY_PREFIX + user.getUuid();
			List<CartItem> cartItems = getFromRedisCart(cartKey);

			double total = cartItems.stream()
							.mapToDouble(item -> item.getPrice() * item.getQuantity())
							.sum();

			// total
//			double fee = total * 0.035;
			double ifee = total * this.fee;

			return ResponseEntity.ok(Map.of(
							"message", "Cart total calculated successfully",
							"success", true,
							"data", Map.of("total", Math.round((total + ifee) * 100) / 100.0,
											"subtotal", Math.round(total * 100) / 100.0,
											"fee", Math.round(ifee * 100) / 100.0
							)
			));
		} catch (Exception e) {
			log.error("Failed to calculate cart total for user {}: {}", user.getUuid(), e.getMessage());
			return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR,
							"Failed to calculate cart total: " + e.getMessage(), false, null);
		}
	}

	@GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<Map<String, Object>> getCart(Principal principal) {
		if (principal == null || !(principal instanceof UsernamePasswordAuthenticationToken)) {
			return buildResponse(HttpStatus.UNAUTHORIZED, "Authentication required", false, null);
		}

		User user = extractUser(principal);
		if (user == null) {
			return buildResponse(HttpStatus.UNAUTHORIZED, "Invalid user authentication", false, null);
		}

		try {
			String cartKey = CART_KEY_PREFIX + user.getUuid();
			List<CartItem> cartItems = getFromRedisCart(cartKey);

			// Enrich cart items with menu item details
			List<CartItemResponse> cartItemResponses = cartItems.stream()
							.map(item -> {
								Menu menu = MainPlatform.mainDatabase.getMenuByUUID(item.getMenuUuid());
								MenuItem menuItem = menu != null ? findMenuItem(menu, item.getItemId()) : null;
								return new CartItemResponse(
												item.getItemId(),
												item.getMenuUuid(),
												item.getQuantity(),
												menuItem != null ? menuItem.getName() : "Unknown Item",
												item.getPrice()
								);
							})
							.collect(Collectors.toList());

			// total
			double total = cartItemResponses.stream()
							.mapToDouble(item -> item.getPrice() * item.getQuantity())
							.sum();
			// add 3.5% to total
			double ifee = total * this.fee;

			return ResponseEntity.ok(Map.of(
							"message", "Cart retrieved successfully",
							"success", true,
							"data", cartItemResponses,
							"subtotal", Math.round(total * 100) / 100.0,
							"total", Math.round(ifee * 100 + total * 100) / 100.0,
							"fee", Math.round(ifee * 100) / 100.0
			));
		} catch (Exception e) {
			log.error("Failed to retrieve cart for user {}: {}", user.getUuid(), e.getMessage());
			return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR,
							"Failed to retrieve cart: " + e.getMessage(), false, null);
		}
	}

	// /confirm, we require address id, and payment method id
	@PostMapping(value = "/confirm", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<Map<String, Object>> confirmCart(
					@RequestParam("aid") Integer addressId,
					@RequestParam("cid") Integer paymentMethodId,
					Principal principal) {

		if (principal == null || !(principal instanceof UsernamePasswordAuthenticationToken)) {
			return buildResponse(HttpStatus.UNAUTHORIZED, "Authentication required", false, null);
		}

		User user = extractUser(principal);
		if (user == null) {
			return buildResponse(HttpStatus.UNAUTHORIZED, "Invalid user authentication", false, null);
		}

		// addressid and paymentMethodId cannot be null or less than 1
		if (addressId == null || addressId < 1 || paymentMethodId == null || paymentMethodId < 1) {
			return buildResponse(HttpStatus.BAD_REQUEST, "Invalid address or payment method ID", false, null);
		}

		try {
			String cartKey = CART_KEY_PREFIX + user.getUuid();
			List<CartItem> cartItems = getFromRedisCart(cartKey);

			if (cartItems.isEmpty()) {
				return buildResponse(HttpStatus.BAD_REQUEST, "Cart is empty", false, null);
			}

			// Here you would typically process the order, e.g., create an order record
			// and charge the payment method. This is a placeholder for that logic.
			log.info("Order confirmed for user {} with address ID {} and payment method ID {}",
							user.getUuid(), addressId, paymentMethodId);
			ChargeClient cc = new ChargeClient(user);

			if (!cc.doesCardExist(paymentMethodId)) {
				return badRequest("Invalid card ID", "invalid_card_id");
			}

			double total = cartItems.stream()
							.mapToDouble(item -> item.getPrice() * item.getQuantity())
							.sum();

			// total

//							"message", "Cart total calculated successfully",
//							"success", true,
//							"data", Map.of("total", Math.round((total + fee) * 100) / 100.0,
//											"subtotal", Math.round(total * 100) / 100.0,
//											"fee", Math.round(fee * 100) / 100.0
//							)

			Charge cCharge = cc.preAuthoriseCard(
							paymentMethodId,
							new Money(
											Currency.TRY, Math.round((total * this.fee) * 100 + total * 100) / 100.0
							)
			);
//			Math.round(ifee * 100 + total * 100) / 100.0
			// log Math.round((total + fee) * 100) / 100.0
			log.info("Charging card {} for user {}: amount = {} TRY",
							paymentMethodId, user.getUuid(), Math.round((total * this.fee) * 100 + total * 100) / 100.0);

			if (cCharge == null) {
				return badRequest("Failed to charge card", "charge_failed");
			}

			if (!cCharge.getPaid()) {
				return badRequest("Failed to charge test card", "charge_failed");
			}

			// keep cCharge.getId()
			log.info("Charge successful for user {}: {}", user.getUuid(), cCharge.getId());
			// Clear the cart after confirmation
//			updateRedisCart(cartKey, new ArrayList<>());
//
			return buildResponse(HttpStatus.OK, "Order confirmed successfully", true, null);

		} catch (Exception e) {
			log.error("Failed to confirm cart for user {}: {}", user.getUuid(), e.getMessage());
			return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR,
							"Failed to confirm cart: " + e.getMessage(), false, null);
		}
	}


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


	private User extractUser(Principal principal) {
		Object principalObj = ((UsernamePasswordAuthenticationToken) principal).getPrincipal();
		return principalObj instanceof User ? (User) principalObj : null;
	}

	private MenuItem findMenuItem(Menu menu, Integer itemId) {
		return menu.getMenu().stream()
						.flatMap(submenu -> submenu.getMenuItem().stream())
						.filter(item -> item.getId() == itemId)
						.findFirst()
						.orElse(null);
	}

	private void addToRedisCart(String cartKey, CartItem item) throws Exception {
		String existingCart = redisTemplate.opsForValue().get(cartKey);
		List<CartItem> cartItems;

		if (existingCart != null) {
			cartItems = objectMapper.readValue(existingCart,
							objectMapper.getTypeFactory().constructCollectionType(List.class, CartItem.class));
			cartItems.removeIf(existingItem -> existingItem.getItemId().equals(item.getItemId()));
		} else {
			cartItems = new ArrayList<>();
		}

		cartItems.add(item);
		updateRedisCart(cartKey, cartItems);
	}

	private void updateRedisCart(String cartKey, List<CartItem> cartItems) throws Exception {
		if (cartItems.isEmpty()) {
			redisTemplate.delete(cartKey);
		} else {
			String updatedCart = objectMapper.writeValueAsString(cartItems);
			redisTemplate.opsForValue().set(cartKey, updatedCart, CART_TTL_DAYS, TimeUnit.DAYS);
		}
	}

	private List<CartItem> getFromRedisCart(String cartKey) throws Exception {
		String cartJson = redisTemplate.opsForValue().get(cartKey);
		if (cartJson == null) {
			return new ArrayList<>();
		}
		return objectMapper.readValue(cartJson,
						objectMapper.getTypeFactory().constructCollectionType(List.class, CartItem.class));
	}

	private ResponseEntity<Map<String, Object>> buildResponse(
					HttpStatus status, String message, boolean success, Object data) {
		Map<String, Object> response = new HashMap<>();
		response.put("message", message);
		response.put("success", success);
		if (data != null) {
			response.put("data", data);
		}
		return ResponseEntity.status(status).body(response);
	}

	@Getter
	@Setter
	public static class CartItemRequest {
		@NotNull(message = "Item ID is required")
		private Integer id;

		@NotNull(message = "Quantity is required")
//		@Min(value = 1, message = "Quantity must be at least 1")
		private Integer quantity;

		// get quantity
		public Integer getQuantity() {
			// if quantity is negative, use abs
			return quantity != null && quantity < 0 ? Math.abs(quantity) : quantity;
		}
	}

	@Getter
	@Setter
	public static class CartItemAdjustRequest {
		@NotNull(message = "Item ID is required")
		private Integer id;

		@NotNull(message = "Quantity is required")
//		@Min(value = 1, message = "Quantity must be at least 1")
		private Integer quantity;

		// get quantity
		public Integer getQuantity() {
			// if quantity is negative, use abs
			return quantity != null && quantity < 0 ? Math.abs(quantity) : quantity;
		}
	}

	@Getter
	@Setter
	public static class CartItem {
		private Integer itemId;
		private UUID menuUuid;
		private Integer quantity;
		private Double price;

		public CartItem() {
		}

		@JsonCreator
		public CartItem(
						@JsonProperty("itemId") Integer itemId,
						@JsonProperty("menuUuid") UUID menuUuid,
						@JsonProperty("quantity") Integer quantity,
						@JsonProperty("price") Double price) {
			this.itemId = itemId;
			this.menuUuid = menuUuid;
			this.quantity = quantity;
			this.price = price;
		}
	}

	@Getter
	@Setter
	public static class CartItemResponse {
		private Integer itemId;
		private UUID menuUuid;
		private Integer quantity;
		private String itemName;
		private Double price;

		public CartItemResponse(Integer itemId, UUID menuUuid, Integer quantity, String itemName, Double price) {
			this.itemId = itemId;
			this.menuUuid = menuUuid;
			this.quantity = quantity;
			this.itemName = itemName;
			this.price = price;
		}
	}
}