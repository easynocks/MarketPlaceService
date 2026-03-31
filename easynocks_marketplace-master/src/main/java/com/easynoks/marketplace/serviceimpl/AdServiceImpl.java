package com.easynoks.marketplace.serviceimpl;

import com.easynoks.database.constant.Literal;
import com.easynoks.database.constant.MongoDbLiteral;
import com.easynoks.database.dto.jwt.JwtPayloadDto;
import com.easynoks.database.dto.request.CreateAdRequestDto;
import com.easynoks.database.dto.request.GetAllMarketplaceRequestDto;
import com.easynoks.database.dto.response.AdSearchResponse;
import com.easynoks.database.enums.AdStatus;
import com.easynoks.database.model.mongo.Ad;
import com.easynoks.database.repository.PlatformAnalyticsRepository;
import com.easynoks.database.repository.mongoRepo.AdCategoryRepo;
import com.easynoks.database.repository.mongoRepo.AdRepository;
import com.easynoks.database.repository.mongoTemplateRepo.AdMongoTemplateRepo;
import com.easynoks.database.repository.mongoTemplateRepo.MongoTemplateCommonRepo;
import com.easynoks.database.utility.CommonUtil;
import com.easynoks.database.utility.CompressImageUtility;
import com.easynoks.database.utility.ImageUploadUtility;
import com.easynoks.database.utility.ImageValidator;
import com.easynoks.marketplace.response.BaseResponse;
import com.easynoks.marketplace.service.AdService;
import com.mongodb.client.AggregateIterable;
import com.mongodb.client.result.UpdateResult;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

/**
 * This Is An Ad Service Implementation Class.
 *
 * @author Kousik Manik
 */
@Service
public class AdServiceImpl implements AdService {

  @Value("${image.size.compression}")
  private float imageCompressionSize;

  @Autowired
  private AdMongoTemplateRepo adMongoTemplateRepo;

  @Autowired
  private MongoTemplateCommonRepo mongoTemplateCommonRepo;

  @Autowired
  private PlatformAnalyticsRepository platformAnalyticsRepository;

  @Autowired
  private AdRepository adRepository;

  @Autowired
  private AdCategoryRepo adCategoryRepo;

  @Autowired
  private ImageValidator imageValidator;

  @Autowired
  private CompressImageUtility compressImageUtility;

  @Autowired
  private ImageUploadUtility imageUploadUtility;

  @Autowired
  private BaseResponse baseResponse;

  @Autowired
  private CommonUtil commonUtil;

  private static final Logger logger = LoggerFactory.getLogger(AdServiceImpl.class);


  /**
   * Creates a new advertisement for the logged-in client.
   * Validates location data and persists the ad.
   */
  @Override
  public ResponseEntity<?> createAd(CreateAdRequestDto dto, JwtPayloadDto jwtPayloadDto) {
    Long clientId = null;

    try {
      clientId = Long.valueOf(jwtPayloadDto.getUserId());
      logger.info("Creating ad for clientId={}", clientId);

      if (!adCategoryRepo.existsById(dto.getCategoryId())) {
        logger.warn(
            "Invalid categoryId provided while creating ad | categoryId={}",
            dto.getCategoryId()
        );

        return baseResponse.errorResponse(
            HttpStatus.BAD_REQUEST,
            "Invalid category. Please select a valid category"
        );
      }

      Ad ad = new Ad();
      ad.beforeInsert();
      ad.setClientId(clientId);
      ad.setTitle(dto.getTitle());
      ad.setDescription(dto.getDescription());
      ad.setAddress(dto.getAddress());
      ad.setCategoryId(dto.getCategoryId());
      ad.setOrganic(dto.getOrganic());
      ad.setPrice(dto.getPrice());
      ad.setAvailableQuantity(dto.getAvailableQuantity());
      ad.setMinOrderQuantity(dto.getMinOrderQuantity());
      ad.setMeasurementUnit(dto.getMeasurementUnit());
      ad.setFreshnessDays(dto.getFreshnessDays());
      ad.setLocation(new GeoJsonPoint(dto.getLng(), dto.getLat()));

      // ===================== ATTACHMENTS =====================

      if (dto.getAttachments() != null && !dto.getAttachments().isEmpty()) {

        List<Ad.AdAttachment> adAttachmentList = new ArrayList<Ad.AdAttachment>(dto.getAttachments().size());

        for (CreateAdRequestDto.AdAttachment adAttachment : dto.getAttachments()) {

          byte[] imageBytes;
          try {
            imageBytes = Base64.getDecoder().decode(adAttachment.getFile());
          } catch (IllegalArgumentException e) {
            logger.warn("Invalid Base64 image for ClientId: {}", clientId);
            continue;
          }

          String contentType = imageValidator.getImageContentType(imageBytes);

          boolean isJpeg = Literal.contentType_jpeg.equals(contentType);
          boolean isPng = Literal.contentType_png.equals(contentType);

          if (!isJpeg && !isPng) {
            logger.warn("Unsupported image format for Job With ClientId: {}", clientId);
            continue;
          }

          try {
            String attachmentId = UUID.randomUUID().toString();

            String imageFormat = isJpeg ? Literal.jpeg : Literal.png;
            String imageEndPath = isJpeg
                ? Literal.MARKET_PLACE_IMAGE_JPEG
                : Literal.MARKET_PLACE_IMAGE_PNG;

            byte[] compressedImage = compressImageUtility.compressSingleImage(
                imageBytes,
                imageFormat,
                imageCompressionSize
            );

            String adImagePath = imageUploadUtility.upload(
                compressedImage,
                Literal.MARKET_PLACE_UPLOAD_BASE_PATH + Literal.UNDER_SCORE + attachmentId,
                imageEndPath
            );

            adAttachmentList.add(new Ad.AdAttachment(
                attachmentId,
                adImagePath,
                adAttachment.getType(),
                contentType,
                Instant.now()
            ));

          } catch (Exception e) {
            logger.error("Failed to upload job attachment for ClientId: {}", clientId, e);
          }
        }

        ad.setAttachments(adAttachmentList);
      }

      ad = adRepository.save(ad);

      platformAnalyticsRepository.incrementActiveAdsCount((long) Literal.ONE_VALUE);

      logger.info("Ad created successfully for clientId={}, adId={}", clientId, ad.getId());
      return baseResponse.successResponse("Ad created successfully");

    } catch (NumberFormatException e) {
      logger.error("Invalid userId in JWT payload: {}", jwtPayloadDto.getUserId(), e);
      return baseResponse.errorResponse(
          HttpStatus.BAD_REQUEST,
          "Invalid user information"
      );
    } catch (Exception e) {
      logger.error("Failed to create ad for clientId={}", clientId, e);
      return baseResponse.errorResponse(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Failed to create ad. Please try again later"
      );
    }
  }

  /**
   * Fetches marketplace ads near the given location using distance-based pagination.
   */
  @Override
  public ResponseEntity<?> getAllAds(GetAllMarketplaceRequestDto dto) {
    logger.info(
        "Fetching ads near location | lat={}, lng={}, radiusKm={}, status={}, limit={}",
        dto.getLat(),
        dto.getLng(),
        dto.getRadiusKm(),
        dto.getStatus(),
        dto.getLimit()
    );

    try {
      AggregateIterable<Document> docs =
          adMongoTemplateRepo.findAdsByLocationAndStatusWithDistance(
              dto.getLat(),
              dto.getLng(),
              dto.getRadiusKm(),
              Set.of(),
              dto.getStatus().name(),
              dto.getLastDistanceKm(),
              dto.getLastCreatedAtMs(),
              dto.getLastAdId(),
              dto.getLimit()
          );

      AdSearchResponse response = commonUtil.buildResponseWithNextCursorForAds(docs);

      logger.info(
          "Ads fetched successfully | returnedCount={}",
          response.getAds() != null ? response.getAds().size() : Literal.ZERO_VALUE
      );

      return baseResponse.successResponse(response);

    } catch (Exception ex) {
      logger.error(
          "Failed to fetch ads | lat={}, lng={}",
          dto.getLat(),
          dto.getLng(),
          ex
      );

      return baseResponse.errorResponse(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Failed to fetch ads. Please try again later"
      );
    }
  }

  /**
   * Fetches marketplace ads created by a specific client near the given location.
   */
  @Override
  public ResponseEntity<?> getAllAdsByClient(
      GetAllMarketplaceRequestDto dto,
      JwtPayloadDto jwtPayloadDto) {

    Long clientId;

    try {
      clientId = Long.valueOf(jwtPayloadDto.getUserId());
    } catch (Exception ex) {
      logger.error("Invalid clientId in JWT payload", ex);
      return baseResponse.errorResponse(
          HttpStatus.BAD_REQUEST,
          "Invalid user information"
      );
    }

    logger.info(
        "Fetching ads for client | clientId={}, lat={}, lng={}, radiusKm={}, status={}, limit={}",
        clientId,
        dto.getLat(),
        dto.getLng(),
        dto.getRadiusKm(),
        dto.getStatus(),
        dto.getLimit()
    );

    try {
      AggregateIterable<Document> docs =
          adMongoTemplateRepo.findAdsByLocationStatusClientWithDistance(
              dto.getLat(),
              dto.getLng(),
              dto.getRadiusKm(),
              Set.of(),
              dto.getStatus().name(),
              clientId,
              dto.getLastDistanceKm(),
              dto.getLastCreatedAtMs(),
              dto.getLastAdId(),
              dto.getLimit()
          );

      AdSearchResponse response = commonUtil.buildResponseWithNextCursorForAds(docs);

      logger.info(
          "Ads fetched successfully for client | clientId={}, returnedCount={}",
          clientId,
          response.getAds() != null ? response.getAds().size() : Literal.ZERO_VALUE
      );

      return baseResponse.successResponse(response);

    } catch (Exception ex) {
      logger.error(
          "Failed to fetch ads for client | clientId={}",
          clientId,
          ex
      );

      return baseResponse.errorResponse(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Failed to fetch ads for client. Please try again later"
      );
    }
  }

  /**
   * Fetch marketplace ads created by a specific user (client)
   * using geo-based search and cursor-based pagination.
   * Supports:
   * - Location-based filtering (lat, lng, radius)
   * - Status-based filtering
   * - Cursor pagination using lastAdId, lastCreatedAtMs, lastDistanceKm
   *
   * @param dto    request payload containing filters and pagination cursor
   * @param userId authenticated user id (not used directly, derived from JWT)
   * @return response entity containing marketplace ads with next cursor
   */
  @Override
  public ResponseEntity<?> getAllAdsByUserId(
      GetAllMarketplaceRequestDto dto,
      Long userId
  ) {
    logger.info(
        "Fetching ads | clientId={}, lat={}, lng={}, radiusKm={}, status={}, limit={}, lastAdId={},"
            + " lastCreatedAtMs={}, lastDistanceKm={}",
        userId,
        dto.getLat(),
        dto.getLng(),
        dto.getRadiusKm(),
        dto.getStatus(),
        dto.getLimit(),
        dto.getLastAdId(),
        dto.getLastCreatedAtMs(),
        dto.getLastDistanceKm()
    );

    try {
      AggregateIterable<Document> docs =
          adMongoTemplateRepo.findAdsByLocationStatusClientWithDistance(
              dto.getLat(),
              dto.getLng(),
              dto.getRadiusKm(),
              Set.of(), // excluded categories (empty for now)
              dto.getStatus().name(),
              userId,
              dto.getLastDistanceKm(),
              dto.getLastCreatedAtMs(),
              dto.getLastAdId(),
              dto.getLimit()
          );

      AdSearchResponse response = commonUtil.buildResponseWithNextCursorForAds(docs);

      int resultCount =
          response.getAds() != null ? response.getAds().size() : Literal.ZERO_VALUE;

      logger.info(
          "Ads fetched successfully | clientId={}, resultCount={}",
          userId,
          resultCount
      );

      return baseResponse.successResponse(response);

    } catch (Exception ex) {
      logger.error(
          "Error while fetching ads | clientId={}, message={}",
          userId,
          ex.getMessage(),
          ex
      );

      return baseResponse.errorResponse(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Failed to fetch marketplace ads"
      );
    }
  }


  /**
   * Updates available quantity for an Ad.
   *
   * @param adId the unique identifier of the Ad
   * @param quantity the new available quantity
   * @param jwtPayloadDto authenticated user details
   * @return ResponseEntity with update status
   */
  @Override
  public ResponseEntity<?> updateAdQuantity(
      String adId,
      Integer quantity,
      JwtPayloadDto jwtPayloadDto
  ) {
    logger.info("Request to update quantity for AdId={}, quantity={}, userId={}",
        adId, quantity, jwtPayloadDto.getUserId());

    return updateAdField(
        adId,
        MongoDbLiteral.availableQuantity,
        quantity,
        "Ad quantity updated successfully"
    );
  }

  /**
   * Marks an Ad as SOLD.
   *
   * @param adId the unique identifier of the Ad
   * @param jwtPayloadDto authenticated user details
   * @return ResponseEntity with update status
   */
  @Override
  public ResponseEntity<?> updateAdStatusToSold(
      String adId,
      JwtPayloadDto jwtPayloadDto
  ) {
    logger.info("Request to mark Ad as SOLD. AdId={}, userId={}",
        adId, jwtPayloadDto.getUserId());

    return updateAdField(
        adId,
        Literal.status,
        AdStatus.SOLD,
        "Ad marked as SOLD successfully"
    );
  }

  /**
   * Generic method to update a single field in Ad document.
   */
  private ResponseEntity<?> updateAdField(
      String adId,
      String fieldName,
      Object fieldValue,
      String successMessage
  ) {
    try {
      Document searchDoc = new Document(Literal._id, adId);
      Document updateDoc = new Document(fieldName, fieldValue);

      UpdateResult result = mongoTemplateCommonRepo.updateOneByFilter(
          searchDoc,
          updateDoc,
          MongoDbLiteral.AD_DB_NAME
      );

      if (result.getMatchedCount() == Literal.ZERO_VALUE) {
        logger.warn("No Ad found for AdId={}", adId);
        return baseResponse.errorResponse(
            HttpStatus.NOT_FOUND,
            "Ad not found"
        );
      }

      if (result.getModifiedCount() == Literal.ZERO_VALUE) {
        logger.warn("Ad found but no changes applied. AdId={}", adId);
        return baseResponse.successResponse("No changes required");
      }

      logger.info("Ad updated successfully. AdId={}, field={}", adId, fieldName);
      return baseResponse.successResponse(successMessage);

    } catch (Exception ex) {
      logger.error("Error updating Ad. AdId={}, field={}", adId, fieldName, ex);
      return baseResponse.errorResponse(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Failed to update Ad"
      );
    }
  }

}
