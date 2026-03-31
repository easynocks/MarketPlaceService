package com.easynoks.marketplace.service;

import com.easynoks.database.dto.request.AdCategoryRequestDto;
import org.springframework.http.ResponseEntity;

/**
 * This Is An Ad Category Service Interface Class.
 *
 * @author Kousik Manik
 */
public interface AdCategoryService {

  public ResponseEntity<?> createAdCategory(AdCategoryRequestDto dto);

  public ResponseEntity<?> getAllCategories();

}
