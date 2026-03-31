package com.easynoks.marketplace.serviceimpl;

import com.easynoks.database.constant.Literal;
import com.easynoks.database.constant.MongoDbLiteral;
import com.easynoks.database.dto.response.AdSearchResponse;
import com.easynoks.database.enums.AdStatus;
import com.easynoks.database.repository.mongoTemplateRepo.AdMongoTemplateRepo;
import com.easynoks.database.repository.mongoTemplateRepo.MongoTemplateCommonRepo;
import com.easynoks.database.utility.CommonUtil;
import com.easynoks.marketplace.response.BaseResponse;
import com.easynoks.marketplace.service.AdminService;
import com.mongodb.client.AggregateIterable;
import com.mongodb.client.result.UpdateResult;
import java.util.Date;
import java.util.Set;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

/**
 * This Is A Ad Service Implementation Class.
 *
 * @author Kousik Manik
 */
@Service
public class AdminServiceImpl implements AdminService {

  @Autowired
  private AdMongoTemplateRepo adMongoTemplateRepo;

  @Autowired
  private MongoTemplateCommonRepo mongoTemplateCommonRepo;

  @Autowired
  private BaseResponse baseResponse;

  @Autowired
  private CommonUtil commonUtil;

  private static final Logger logger = LoggerFactory.getLogger(AdminServiceImpl.class);


  /**
   * Fetches ads filtered by the provided statuses using cursor-based pagination.
   * This method retrieves ads sorted primarily by created_at_ms in descending
   * order and secondarily by _id in ascending order to ensure stable pagination.
   * Cursor-based pagination is supported using the combination of
   * lastCreatedAtMs and lastAdId. When these values are provided, the query
   * fetches ads that come after the given cursor.
   * The response contains the list of ads along with the next cursor values
   * if additional records are available.
   * Internally, this method uses a MongoDB aggregation pipeline and allows
   * disk usage to safely handle large datasets.
   */
  @Override
  public ResponseEntity<?> getAllAds(
      Set<String> statuses,
      int limit,
      Long lastCreatedAtMs,
      String lastAdId) {

    try {

      AggregateIterable<Document> docs =
          adMongoTemplateRepo.findAdsWithStatus(
              statuses,
              limit,
              lastCreatedAtMs,
              lastAdId
          ).allowDiskUse(Literal.TRUE);

      AdSearchResponse response =
          commonUtil.buildResponseWithNextCursorForAds(docs);

      int count = response.getAds() != null
          ? response.getAds().size()
          : Literal.ZERO_VALUE;

      logger.info("Ads fetched successfully | returnedCount={}", count);

      return baseResponse.successResponse(response);

    } catch (Exception e) {

      logger.error("Error while fetching ads", e);

      return baseResponse.errorResponse(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Unable to fetch ads"
      );
    }
  }

  /**
   * Soft deletes an ad by updating its status in MongoDB.
   * This method marks the ad as deleted instead of physically removing it.
   * The update is performed using the provided dynamic update utility method.
   * If the ad does not exist, a not found response is returned.
   * If the update succeeds, a success response is returned.
   */
  @Override
  public ResponseEntity<?> deleteAds(String adId) {

    try {

      // Validate ObjectId
      if (adId == null || !ObjectId.isValid(adId)) {
        return baseResponse.errorResponse(
            HttpStatus.BAD_REQUEST,
            "Invalid adId"
        );
      }

      // Build filter
      Document filterDoc = new Document(Literal._id, new ObjectId(adId));

      Date date = new Date();

      Document updateDoc = new Document(
          Literal.$set,
          new Document()
              .append(Literal.status, AdStatus.DELETED)
              .append(MongoDbLiteral.updated_at_ms, date.getTime())
              .append(MongoDbLiteral.updated_at, date)
      );

      // Execute update
      UpdateResult result = mongoTemplateCommonRepo.updateOneByFilter(
          filterDoc,
          updateDoc,
          MongoDbLiteral.AD_DB_NAME
      );

      if (result.getMatchedCount() == Literal.ZERO_VALUE) {
        return baseResponse.errorResponse(
            HttpStatus.NOT_FOUND,
            "Ad not found"
        );
      }

      logger.info("Ad soft deleted successfully | adId={}", adId);

      return baseResponse.successResponse("Ad deleted successfully");

    } catch (Exception e) {

      logger.error("Error while deleting ad | adId={}", adId, e);

      return baseResponse.errorResponse(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Unable to delete ad"
      );
    }
  }

}
