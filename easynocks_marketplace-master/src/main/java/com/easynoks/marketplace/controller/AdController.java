package com.easynoks.marketplace.controller;

import com.easynoks.database.dto.request.CreateAdRequestDto;
import com.easynoks.database.dto.request.GetAllMarketplaceRequestDto;
import com.easynoks.marketplace.service.AdService;
import com.easynoks.marketplace.utility.JwtUtils;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * This Is An Ad Controller Class.
 *
 * @author Kousik Manik
 */
@RestController
@RequestMapping("/api/v1/ad")
public class AdController {

  @Autowired
  private AdService adService;

  @Autowired
  private JwtUtils jwtUtils;

  @PostMapping("/create")
  public ResponseEntity<?> createAd(@Valid @RequestBody CreateAdRequestDto dto) {
    return adService.createAd(dto, jwtUtils.extractJwtPayload());
  }

  @PostMapping("/get/all")
  public ResponseEntity<?> getAllAds(@Valid @RequestBody GetAllMarketplaceRequestDto dto) {
    return adService.getAllAds(dto);
  }

  @PostMapping("/get/all/by-client")
  public ResponseEntity<?> getAllAdsByClient(@Valid @RequestBody GetAllMarketplaceRequestDto dto) {
    return adService.getAllAdsByClient(dto, jwtUtils.extractJwtPayload());
  }

  @PostMapping("/get/all/by-client-id")
  public ResponseEntity<?> getAllAdsByUserId(@Valid @RequestBody GetAllMarketplaceRequestDto dto,
                                             @Valid @RequestParam
                                             @NotNull(message = "userId cannot be null") Long userId) {
    return adService.getAllAdsByUserId(dto, userId);
  }

  /**
   * Update available quantity of an Ad.
   */
  @PutMapping("/{adId}/quantity")
  public ResponseEntity<?> updateAdQuantity(
      @Valid
      @PathVariable
      @NotBlank(message = "AdId must not be blank")
      String adId,

      @Valid
      @RequestParam
      @NotNull(message = "Quantity is required")
      @Min(value = 0, message = "Quantity must be 0 or greater")
      Integer quantity
  ) {
    return adService.updateAdQuantity(
        adId,
        quantity,
        jwtUtils.extractJwtPayload()
    );
  }

  /**
   * Mark an Ad as SOLD.
   */
  @PutMapping("/{adId}/sold")
  public ResponseEntity<?> updateAdStatusToSold(
      @Valid
      @PathVariable
      @NotBlank(message = "AdId must not be blank")
      String adId
  ) {
    return adService.updateAdStatusToSold(
        adId,
        jwtUtils.extractJwtPayload()
    );
  }

}
