package com.easynoks.marketplace.controller;

import com.easynoks.database.constant.Literal;
import com.easynoks.marketplace.service.AdminService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * This is the Admin Controller class.
 * Provides APIs for:
 * - Fetching ads with cursor-based pagination
 * - Soft deleting ads
 * All endpoints are secured for admin usage.
 * Author: Kousik Manik
 */
@RestController
@RequestMapping("/api/v1/admin")
@Validated
public class AdminController {

  @Autowired
  private AdminService adminService;

  /**
   * Fetches ads filtered by status using cursor-based pagination.
   * Results are sorted by created_at_ms (descending) and _id (ascending)
   * to ensure stable pagination.
   * Limit is restricted to prevent large memory usage.
   */
  @GetMapping("/ads")
  public ResponseEntity<?> getAllAds(

      @RequestParam Set<
          @NotBlank(message = "Status cannot be blank")
              String> statuses,

      @RequestParam(defaultValue = Literal.TWENTY_STRING)
      @Min(value = Literal.ONE_VALUE, message = "Limit must be at least 1")
      @Max(value = Literal.HUNDRED_VALUE, message = "Limit cannot exceed 100")
      int limit,

      @RequestParam(required = Literal.FALSE)
      Long lastCreatedAtMs,

      @RequestParam(required = Literal.FALSE)
      String lastAdId
  ) {

    return adminService.getAllAds(
        statuses,
        limit,
        lastCreatedAtMs,
        lastAdId
    );
  }

  /**
   * Soft deletes an ad by marking its status as DELETED.
   * The adId must be a valid MongoDB ObjectId.
   */
  @DeleteMapping("/ads/{adId}")
  public ResponseEntity<?> deleteAds(

      @PathVariable
      @NotBlank(message = "AdId cannot be blank")
      @Pattern(
          regexp = "^[a-fA-F0-9]{24}$",
          message = "Invalid MongoDB ObjectId format"
      )
      String adId
  ) {

    return adminService.deleteAds(adId);
  }
}
