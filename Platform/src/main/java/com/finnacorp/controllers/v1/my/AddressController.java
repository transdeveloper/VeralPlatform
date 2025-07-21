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

package com.finnacorp.controllers.v1.my;

import com.finnacorp.MainPlatform;
import com.finnacorp.models.User;
import com.finnacorp.models.UserAddress;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/v1/my/address")
public class AddressController {

	@GetMapping
	public ResponseEntity<Object> getAddresses(Principal principal) {
		User user = (User) ((UsernamePasswordAuthenticationToken) principal).getPrincipal();
		List<UserAddress> addresses = MainPlatform.mainDatabase.getUserAddresses(user);
		if (addresses == null) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
							"success", false,
							"error", "Failed to fetch addresses",
							"i18n", "address_fetch_failed",
							"timestamp", System.currentTimeMillis()
			));
		}

		// make hashmap
		LinkedList<HashMap<Object, Object>> addressMap = new LinkedList<>();
		addresses.forEach(address -> {
//			HashMap<Object, Object> map = new HashMap<>();
			HashMap<Object, Object> map = new HashMap<>() {{
				put("id", address.getCid());
				put("address1", address.getAddress1());
				put("address2", address.getAddress2());
				put("address3", address.getAddress3());
				put("city", address.getCity());
				//country
				put("country", address.getCountry());
				//companyname
				put("companyname", address.getCompanyname());
				//latlong
				put("latlong", address.getLatlong());
				//phone
				put("phone", address.getPhonenumber());
			}};
			addressMap.add(map);
		});
		return ResponseEntity.ok(addressMap);
	}

	@GetMapping("/t")
	public ResponseEntity<?> getAd(Principal principal, @RequestParam("id") int id) {
		User user = (User) ((UsernamePasswordAuthenticationToken) principal).getPrincipal();
		UserAddress address = MainPlatform.mainDatabase.getUserAddressByCid(user, id);
		if (address == null) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
							"success", false,
							"error", "Address not found",
							"i18n", "address_not_found",
							"timestamp", System.currentTimeMillis()
			));
		}

		HashMap<Object, Object> map = new HashMap<>() {{
			put("id", address.getCid());
			put("address1", address.getAddress1());
			put("address2", address.getAddress2());
			put("address3", address.getAddress3());
			put("city", address.getCity());
			put("country", address.getCountry());
			put("companyname", address.getCompanyname());
			put("latlong", address.getLatlong());
			put("phone", address.getPhonenumber());
		}};
		return ResponseEntity.ok(map);
	}


	@PostMapping
	public ResponseEntity<?> addAddress(Principal principal, @RequestBody UserAddress address) {
		User user = (User) ((UsernamePasswordAuthenticationToken) principal).getPrincipal();
		boolean success = MainPlatform.mainDatabase.addUserAddress(user, address);
		return success ? ResponseEntity.ok().build() : ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
	}

	@PutMapping()
	public ResponseEntity<?> updateAddress(Principal principal, @RequestParam("id") int id, @RequestBody UserAddress address) {
		User user = (User) ((UsernamePasswordAuthenticationToken) principal).getPrincipal();
		address.setId(id);
		address.setUseruuid(user.getUuid());
		boolean success = MainPlatform.mainDatabase.updateUserAddress(user, address);
		return success ? ResponseEntity.ok().build() : ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
	}

	@DeleteMapping()
	public ResponseEntity<?> deleteAddress(Principal principal, @RequestParam("id") int id) {
		User user = (User) ((UsernamePasswordAuthenticationToken) principal).getPrincipal();
		boolean success = MainPlatform.mainDatabase.deleteUserAddress(user, id);
		return success ? ResponseEntity.ok().build() : ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
	}
}
