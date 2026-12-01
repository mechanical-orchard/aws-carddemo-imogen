package carddemo.records;

import com.mechanicalorchard.imogen.data.flatfile.Ebcdic;
import java.math.BigInteger;
import java.util.Arrays;

/**
 * A customer as the customer file holds it: the customer's number and their personal details,
 * from name and address to date of birth and credit score. The package description says how its
 * fields are read and written.
 */
public final class Customer {

  /** A customer record is this many bytes long. */
  public static final int LENGTH = 500;

  // Where the 168 bytes after the last field begin: a record built field by field holds zero
  // bytes there, where the layout writes spaces.
  private static final int UNUSED_TAIL_START = 332;

  private final byte[] record;

  private Customer(byte[] record) {
    this.record = record;
  }

  public static Customer from(byte[] record) {
    return new Customer(record.clone());
  }

  /** Starts a new customer record, to be filled in field by field. */
  public static Builder builder() {
    return new Builder();
  }

  public CustomerNumber number() {
    return CustomerNumber.fromField(layout().customerNumber().getBytes());
  }

  public String firstName() {
    return layout().firstName().get();
  }

  public String middleName() {
    return layout().middleName().get();
  }

  public String lastName() {
    return layout().lastName().get();
  }

  public String addressLine1() {
    return layout().addressLine1().get();
  }

  public String addressLine2() {
    return layout().addressLine2().get();
  }

  public String addressLine3() {
    return layout().addressLine3().get();
  }

  public String stateCode() {
    return layout().stateCode().get();
  }

  public String countryCode() {
    return layout().countryCode().get();
  }

  public String zipCode() {
    return layout().zipCode().get();
  }

  public String phoneNumber1() {
    return layout().phoneNumber1().get();
  }

  public String phoneNumber2() {
    return layout().phoneNumber2().get();
  }

  public BigInteger socialSecurityNumber() {
    return layout().socialSecurityNumber().get();
  }

  public String governmentIssuedId() {
    return layout().governmentIssuedId().get();
  }

  public String dateOfBirth() {
    return layout().dateOfBirth().get();
  }

  /** The account the customer's electronic fund transfers go to. */
  public String eftAccountId() {
    return layout().eftAccountId().get();
  }

  /** The mark that says whether the customer is the primary card holder, as written. */
  public String primaryCardHolderIndicator() {
    return layout().primaryCardHolderIndicator().get();
  }

  public BigInteger ficoCreditScore() {
    return layout().ficoCreditScore().get();
  }

  public String ficoCreditScoreAsStored() {
    return Ebcdic.decode(layout().ficoCreditScore().getBytes());
  }

  public byte[] toBytes() {
    return record.clone();
  }

  public String recordText() {
    return Ebcdic.decode(record);
  }

  private CustomerLayout layout() {
    CustomerLayout layout = new CustomerLayout();
    layout.set(record);
    return layout;
  }

  /**
   * Fills in a new customer record field by field, by the rules the package description gives.
   * The customer's number is given as a figure.
   */
  public static final class Builder {

    private final CustomerLayout layout = new CustomerLayout();

    private Builder() {}

    public Builder number(BigInteger number) {
      layout.customerNumber().set(number);
      return this;
    }

    public Builder firstName(String firstName) {
      layout.firstName().set(firstName);
      return this;
    }

    public Builder middleName(String middleName) {
      layout.middleName().set(middleName);
      return this;
    }

    public Builder lastName(String lastName) {
      layout.lastName().set(lastName);
      return this;
    }

    public Builder addressLine1(String addressLine1) {
      layout.addressLine1().set(addressLine1);
      return this;
    }

    public Builder addressLine2(String addressLine2) {
      layout.addressLine2().set(addressLine2);
      return this;
    }

    public Builder addressLine3(String addressLine3) {
      layout.addressLine3().set(addressLine3);
      return this;
    }

    public Builder stateCode(String stateCode) {
      layout.stateCode().set(stateCode);
      return this;
    }

    public Builder countryCode(String countryCode) {
      layout.countryCode().set(countryCode);
      return this;
    }

    public Builder zipCode(String zipCode) {
      layout.zipCode().set(zipCode);
      return this;
    }

    public Builder phoneNumber1(String phoneNumber1) {
      layout.phoneNumber1().set(phoneNumber1);
      return this;
    }

    public Builder phoneNumber2(String phoneNumber2) {
      layout.phoneNumber2().set(phoneNumber2);
      return this;
    }

    public Builder socialSecurityNumber(BigInteger socialSecurityNumber) {
      layout.socialSecurityNumber().set(socialSecurityNumber);
      return this;
    }

    public Builder governmentIssuedId(String governmentIssuedId) {
      layout.governmentIssuedId().set(governmentIssuedId);
      return this;
    }

    public Builder dateOfBirth(String dateOfBirth) {
      layout.dateOfBirth().set(dateOfBirth);
      return this;
    }

    public Builder eftAccountId(String eftAccountId) {
      layout.eftAccountId().set(eftAccountId);
      return this;
    }

    public Builder primaryCardHolderIndicator(String primaryCardHolderIndicator) {
      layout.primaryCardHolderIndicator().set(primaryCardHolderIndicator);
      return this;
    }

    public Builder ficoCreditScore(BigInteger ficoCreditScore) {
      layout.ficoCreditScore().set(ficoCreditScore);
      return this;
    }

    public Customer build() {
      byte[] record = layout.getBytes();
      Arrays.fill(record, UNUSED_TAIL_START, record.length, (byte) 0);
      return new Customer(record);
    }
  }
}
