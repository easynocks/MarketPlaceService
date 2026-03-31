package com.easynoks.marketplace.service;

import com.easynoks.database.dto.jwt.JwtPayloadDto;
import com.easynoks.database.dto.request.CreateAdRequestDto;
import com.easynoks.database.dto.request.GetAllMarketplaceRequestDto;
import org.springframework.http.ResponseEntity;

/**
 * This Is A Market Place Service Interface Class.
 *
 * @author Kousik Manik
 */
public interface AdService {

  public ResponseEntity<?> createAd(CreateAdRequestDto dto, JwtPayloadDto jwtPayloadDto);

  public ResponseEntity<?> getAllAds(GetAllMarketplaceRequestDto dto);

  public ResponseEntity<?> getAllAdsByClient(GetAllMarketplaceRequestDto dto, JwtPayloadDto jwtPayloadDto);

  public ResponseEntity<?> getAllAdsByUserId(GetAllMarketplaceRequestDto dto, Long userId);

  public ResponseEntity<?> updateAdQuantity(String adId, Integer quantity, JwtPayloadDto jwtPayloadDto);

  public ResponseEntity<?> updateAdStatusToSold(String adId, JwtPayloadDto jwtPayloadDto);

}
