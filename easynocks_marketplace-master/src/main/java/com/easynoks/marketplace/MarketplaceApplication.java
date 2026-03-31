package com.easynoks.marketplace;

import com.easynoks.database.constant.PackageNameConstant;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * This Is An Starter Point For This Application.
 *
 * @author Kousik Manik
 */
@SpringBootApplication(scanBasePackages = {
    PackageNameConstant.DATABASE_PACKAGE_NAME,
    PackageNameConstant.MARKET_PLACE_SERVICE_PACKAGE_NAME
})
public class MarketplaceApplication {

  public static void main(String[] args) {
    SpringApplication.run(MarketplaceApplication.class, args);
  }

}
