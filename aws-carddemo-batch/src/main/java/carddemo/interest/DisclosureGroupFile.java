package carddemo.interest;

import static carddemo.batch.Abend.callOrAbend;

import carddemo.interest.DisclosureGroupLayout.Key;
import carddemo.interest.OperatorConsole.StopReason;
import carddemo.records.TransactionCategory;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamFile;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.NameRef;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.math.BigInteger;
import java.util.Optional;

/**
 * The disclosure group file: the interest rate each disclosure group sets for each category of
 * transactions, filed under a {@link RateKey}.
 */
final class DisclosureGroupFile {

  static final NameRef<VsamFile> NAME = NameRef.of("DISCGRP", VsamFile.class);

  private final VsamFile file;

  private DisclosureGroupFile(VsamFile file) {
    this.file = file;
  }

  static DisclosureGroupFile open(ProgramContext context) throws AbendException {
    return new DisclosureGroupFile(
        callOrAbend(StopReason.DISCLOSURE_GROUPS_NOT_OPENED, () -> context.resolve(NAME)));
  }

  /** The rate filed under the key, or empty when the file holds none. */
  Optional<InterestRate> find(RateKey key) throws AbendException {
    byte[] recordKey = keyOf(key);
    byte[] record = callOrAbend(StopReason.RATE_NOT_READ, () -> file.readAt(recordKey));
    return Optional.ofNullable(record).map(DisclosureGroupFile::rateIn);
  }

  /**
   * The DEFAULT group's rate for the category, or empty when the file holds none. A failed read
   * here is reported as a failure to read the DEFAULT group.
   */
  Optional<InterestRate> findInDefaultGroup(TransactionCategory category) throws AbendException {
    byte[] recordKey = keyOf(RateKey.inDefaultGroup(category));
    byte[] record = callOrAbend(StopReason.DEFAULT_RATE_NOT_READ, () -> file.readAt(recordKey));
    return Optional.ofNullable(record).map(DisclosureGroupFile::rateIn);
  }

  private static byte[] keyOf(RateKey key) {
    Key layout = new DisclosureGroupLayout().key();
    layout.disclosureGroup().set(key.disclosureGroup());
    layout.typeCode().set(key.category().typeCode());
    layout.categoryCode().set(BigInteger.valueOf(key.category().categoryCode()));
    return layout.getBytes();
  }

  private static InterestRate rateIn(byte[] record) {
    var layout = new DisclosureGroupLayout();
    layout.set(record);
    return new InterestRate(layout.interestRate().get());
  }
}
