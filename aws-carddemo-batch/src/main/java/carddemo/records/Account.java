package carddemo.records;

import com.mechanicalorchard.imogen.data.flatfile.Ebcdic;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Arrays;
import java.util.function.Consumer;

/**
 * A card account as the account file holds it: its number, its balance, its credit limits, the
 * credits and debits of its current cycle, and the disclosure group that sets its interest rates.
 * The package description says how its fields are read and written.
 */
public final class Account {

  /** An account record is this many bytes long. */
  public static final int LENGTH = 300;

  // Where the 178 bytes after the last field begin: a record built field by field holds zero
  // bytes there, where the layout writes spaces.
  private static final int UNUSED_TAIL_START = 122;

  private final byte[] record;

  private Account(byte[] record) {
    this.record = record;
  }

  public static Account from(byte[] record) {
    return new Account(record.clone());
  }

  /** An account record with no field set, as a newly made record holds it. */
  public static Account empty() {
    return new Account(new AccountLayout().getBytes());
  }

  /** Starts a new account record, to be filled in field by field. */
  public static Builder builder() {
    return new Builder();
  }

  public AccountNumber number() {
    return AccountNumber.fromField(layout().accountNumber().getBytes());
  }

  /** The account's status as stored, one character: Y when it is active, N when it is not. */
  public String activeStatus() {
    return layout().activeStatus().get();
  }

  /** The disclosure group whose rates the account is charged at. */
  public String disclosureGroup() {
    return layout().disclosureGroup().get();
  }

  public BigDecimal currentBalance() {
    return layout().currentBalance().get();
  }

  public String currentBalanceAsStored() {
    return Ebcdic.decode(layout().currentBalance().getBytes());
  }

  public BigDecimal creditLimit() {
    return layout().creditLimit().get();
  }

  public String creditLimitAsStored() {
    return Ebcdic.decode(layout().creditLimit().getBytes());
  }

  public BigDecimal cashCreditLimit() {
    return layout().cashCreditLimit().get();
  }

  public String cashCreditLimitAsStored() {
    return Ebcdic.decode(layout().cashCreditLimit().getBytes());
  }

  public String openDate() {
    return layout().openDate().get();
  }

  public String expirationDate() {
    return layout().expirationDate().get();
  }

  public String reissueDate() {
    return layout().reissueDate().get();
  }

  /** The credits of the account's current cycle. */
  public BigDecimal cycleCredit() {
    return layout().cycleCredit().get();
  }

  public String cycleCreditAsStored() {
    return Ebcdic.decode(layout().cycleCredit().getBytes());
  }

  /** The debits of the account's current cycle. */
  public BigDecimal cycleDebit() {
    return layout().cycleDebit().get();
  }

  public String cycleDebitAsStored() {
    return Ebcdic.decode(layout().cycleDebit().getBytes());
  }

  public String zipCode() {
    return layout().zipCode().get();
  }

  /**
   * This account with its current balance changed. The amount is written as the field holds it,
   * ten digits and cents; digits beyond those are lost.
   */
  public Account withCurrentBalance(BigDecimal amount) {
    return changed(layout -> layout.currentBalance().set(amount));
  }

  /** This account with its current cycle's credits changed; the field's size cuts as above. */
  public Account withCycleCredit(BigDecimal amount) {
    return changed(layout -> layout.cycleCredit().set(amount));
  }

  /** This account with its current cycle's debits changed; the field's size cuts as above. */
  public Account withCycleDebit(BigDecimal amount) {
    return changed(layout -> layout.cycleDebit().set(amount));
  }

  public byte[] toBytes() {
    return record.clone();
  }

  public String recordText() {
    return Ebcdic.decode(record);
  }

  private Account changed(Consumer<AccountLayout> change) {
    AccountLayout layout = layout();
    change.accept(layout);
    return new Account(layout.getBytes());
  }

  private AccountLayout layout() {
    AccountLayout layout = new AccountLayout();
    layout.set(record);
    return layout;
  }

  /**
   * Fills in a new account record field by field, by the rules the package description gives. The
   * account's number is given as a figure.
   */
  public static final class Builder {

    private final AccountLayout layout = new AccountLayout();

    private Builder() {}

    public Builder number(BigInteger number) {
      layout.accountNumber().set(number);
      return this;
    }

    public Builder activeStatus(String activeStatus) {
      layout.activeStatus().set(activeStatus);
      return this;
    }

    public Builder currentBalance(BigDecimal currentBalance) {
      layout.currentBalance().set(currentBalance);
      return this;
    }

    public Builder creditLimit(BigDecimal creditLimit) {
      layout.creditLimit().set(creditLimit);
      return this;
    }

    public Builder cashCreditLimit(BigDecimal cashCreditLimit) {
      layout.cashCreditLimit().set(cashCreditLimit);
      return this;
    }

    public Builder openDate(String openDate) {
      layout.openDate().set(openDate);
      return this;
    }

    public Builder expirationDate(String expirationDate) {
      layout.expirationDate().set(expirationDate);
      return this;
    }

    public Builder reissueDate(String reissueDate) {
      layout.reissueDate().set(reissueDate);
      return this;
    }

    public Builder cycleCredit(BigDecimal cycleCredit) {
      layout.cycleCredit().set(cycleCredit);
      return this;
    }

    public Builder cycleDebit(BigDecimal cycleDebit) {
      layout.cycleDebit().set(cycleDebit);
      return this;
    }

    public Builder zipCode(String zipCode) {
      layout.zipCode().set(zipCode);
      return this;
    }

    public Builder disclosureGroup(String disclosureGroup) {
      layout.disclosureGroup().set(disclosureGroup);
      return this;
    }

    public Account build() {
      byte[] record = layout.getBytes();
      Arrays.fill(record, UNUSED_TAIL_START, record.length, (byte) 0);
      return new Account(record);
    }
  }
}
