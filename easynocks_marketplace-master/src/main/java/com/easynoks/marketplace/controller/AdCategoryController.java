package com.easynoks.marketplace.controller;

import com.easynoks.database.dto.request.AdCategoryRequestDto;
import com.easynoks.marketplace.service.AdCategoryService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * This Is An Ad Category Controller Class.
 *
 * @author Kousik Manik
 */
@RestController
@RequestMapping("/api/v1/ad-category")
public class AdCategoryController {

  @Autowired
  private AdCategoryService adCategoryService;

  @PostMapping("/create")
  public ResponseEntity<?> createAdCategory(@Valid @RequestBody AdCategoryRequestDto dto) {
    return adCategoryService.createAdCategory(dto);
  }

  @GetMapping("/all")
  public ResponseEntity<?> getAllCategories() {
    return adCategoryService.getAllCategories();
  }

}
