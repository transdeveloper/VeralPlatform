package com.finnacorp.controllers.v1.restaurant.Pruuid;

import com.finnacorp.MainPlatform;
import com.finnacorp.controllers.v1.restaurant.RestaurantMain;
import com.finnacorp.models.Restaurant;
import com.finnacorp.models.User;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.Map;
import java.util.UUID;

@Slf4j
@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/v1/restaurant/{uuid}")
public class PuuidMain {

    @GetMapping(value = "", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Restaurant> getRestaurant(@PathVariable("uuid") UUID uuid) {
        Restaurant response;
        response = MainPlatform.mainDatabase.getRestaurantByUUID(uuid);
        if (response == null) {
            return new ResponseEntity<>(null, org.springframework.http.HttpStatus.NOT_FOUND);
        }
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PutMapping(value = "", produces = MediaType.APPLICATION_JSON_VALUE)
    public void addRestaurant(@PathVariable String uuid, @RequestBody Restaurant restaurant) {
        // This method is not implemented in the original code.
        // You can implement it based on your requirements.
        log.warn("PUT request to add restaurant with UUID {} is not implemented.", uuid);
    }

    @DeleteMapping(value = "", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Object> deleteRestaurant(@PathVariable("uuid") UUID uuid, Principal principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                    "message", "You are not authenticated.",
                    "success", false
            ));
        }

        Object principalObj = ((UsernamePasswordAuthenticationToken) principal).getPrincipal();
        if (!(principalObj instanceof User user)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                    "message", "You are not authenticated.",
                    "success", false
            ));
        }

        if (!MainPlatform.mainDatabase.doesRestaurantExist(uuid)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new RestaurantMain.deleteResponse(uuid, false));
        }

        if (!MainPlatform.mainDatabase.canManageRestaurant(uuid, user)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                    "message", "You are not authorized to delete this restaurant.",
                    "success", false
            ));
        }

        boolean deleted = MainPlatform.mainDatabase.deleteRestaurant(uuid, user);
        return ResponseEntity.status(deleted ? HttpStatus.OK : HttpStatus.NOT_FOUND).body(new RestaurantMain.deleteResponse(uuid, deleted));
    }
}
