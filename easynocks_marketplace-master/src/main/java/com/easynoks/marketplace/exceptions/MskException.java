package com.easynoks.marketplace.exceptions;

/**
 * Customize exception class for Msk.
 *
 * @author Kousik manik
 */
public class MskException extends Exception {
  private String message;

  public MskException() {
    super();
  }

  public MskException(String message) {
    super(message);
  }

  @Override
  public String getMessage() {
    return super.getMessage();
  }

  public void setMessage(String message) {
    this.message = message;
  }
}

