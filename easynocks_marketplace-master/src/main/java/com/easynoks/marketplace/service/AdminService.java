package com.easynoks.marketplace.service;

import java.util.Set;
import org.springframework.http.ResponseEntity;

/**
 * This Is A Admin Service Interface Class.
 *
 * @author Kousik Manik
 */
public interface AdminService {

  public ResponseEntity<?> getAllAds(Set<String> statuses,
                                      int limit,
                                      Long lastCreatedAtMs,
                                      String lastAdId);

  public ResponseEntity<?> deleteAds(String adId);

}
