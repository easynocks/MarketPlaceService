package com.easynoks.marketplace.serviceimpl;

import com.easynoks.database.dto.request.AdCategoryRequestDto;
import com.easynoks.database.model.mongo.AdCategory;
import com.easynoks.database.repository.mongoRepo.AdCategoryRepo;
import com.easynoks.marketplace.response.BaseResponse;
import com.easynoks.marketplace.service.AdCategoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

/**
 * This Is A Ad Category Service Implementation Class.
 *
 * @author Kousik Manik
 */
@Service
public class AdCategoryServiceImpl implements AdCategoryService {

  @Autowired
  private BaseResponse baseResponse;

  @Autowired
  private AdCategoryRepo adCategoryRepo;

  private static final Logger logger = LoggerFactory.getLogger(AdCategoryServiceImpl.class);

  /**
   * Creates a new advertisement category.
   *
   * @param dto request payload containing category details
   * @return {@link ResponseEntity} with success or error response
   */
  @Override
  public ResponseEntity<?> createAdCategory(AdCategoryRequestDto dto) {
    try {
      if (adCategoryRepo.existsByCategoryNameIgnoreCase(dto.getCategoryName())) {

        logger.warn(
            "Attempt to create duplicate ad category. categoryName={}",
            dto.getCategoryName()
        );

        return baseResponse.errorResponse(
            HttpStatus.CONFLICT,
            "Category with this name already exists"
        );
      }
      AdCategory adCategory = new AdCategory();
      adCategory.beforeInsert();
      adCategory.setCategoryName(dto.getCategoryName());
      adCategory.setCategoryDescription(dto.getCategoryDescription());

      adCategoryRepo.save(adCategory);

      logger.info("Ad category created successfully. Name={}", dto.getCategoryName());
      return baseResponse.successResponse("Ad category created successfully");

    } catch (Exception e) {
      logger.error("Failed to create ad category. Payload={}", dto, e);
      return baseResponse.errorResponse(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Failed to create ad category"
      );
    }
  }

  /**
   * Fetches all active advertisement categories ordered by creation time.
   *
   * @return {@link ResponseEntity} containing list of active categories
   */
  @Override
  public ResponseEntity<?> getAllCategories() {
    try {
      logger.info("Fetching all active ad categories");
      return baseResponse.successResponse(
          adCategoryRepo.findByActiveTrueOrderByCreatedAtMsDesc()
      );

    } catch (Exception e) {
      logger.error("Failed to fetch ad categories", e);
      return baseResponse.errorResponse(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Failed to fetch ad categories"
      );
    }
  }
}
