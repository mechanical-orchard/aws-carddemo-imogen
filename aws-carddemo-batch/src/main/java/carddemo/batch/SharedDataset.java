package carddemo.batch;

import carddemo.records.AccountNumber;
import carddemo.records.CardNumber;
import carddemo.records.CategoryBalanceKey;
import carddemo.records.CustomerNumber;
import carddemo.records.ExportRecordKey;
import carddemo.records.Transaction;
import com.mechanicalorchard.imogen.data.representations.vsam.VsamClusterDefinition;
import com.mechanicalorchard.imogen.data.vsam.VsamResourceDefinition;

/**
 * The indexed datasets that more than one job opens: each one's dataset name and record key,
 * defined once for every job.
 *
 * <p>A dataset's records are stored in a table, and the definition a job opens the dataset with
 * names that table. For some datasets the jobs use two table names, one taken from the file's
 * name in the program and one from the dataset's name: the accounts are {@code ACCTIDX} to four
 * jobs and {@code ACCTDATAIDX} to the statements job. The table name is part of what is stored,
 * so both are kept, and each job asks for the one it uses.
 */
public enum SharedDataset {

  /** The accounts, by account number. */
  ACCOUNTS(
      "AWS.M2.CARDDEMO.ACCTDATA.VSAM.KSDS", 0, AccountNumber.LENGTH, "ACCTIDX", "ACCTDATAIDX"),

  /** The card cross-reference, which gives each card's account and customer, by card number. */
  CARD_CROSS_REFERENCE(
      "AWS.M2.CARDDEMO.CARDXREF.VSAM.KSDS", 0, CardNumber.LENGTH, "XREFIDX", "CARDXREFIDX"),

  /** The cards, by card number. Every job stores them in the same table. */
  CARDS("AWS.M2.CARDDEMO.CARDDATA.VSAM.KSDS", 0, CardNumber.LENGTH, "CARDIDX", "CARDIDX"),

  /** The customers, by customer number. */
  CUSTOMERS(
      "AWS.M2.CARDDEMO.CUSTDATA.VSAM.KSDS", 0, CustomerNumber.LENGTH, "CUSTIDX", "CUSTDATAIDX"),

  /** The posted transactions, by transaction id. */
  TRANSACTIONS(
      "AWS.M2.CARDDEMO.TRANSACT.VSAM.KSDS", 0, Transaction.ID_LENGTH, "TRANFILEIDX",
      "TRANSACTIDX"),

  /**
   * Each account's balance in each category of transactions, by account number, type code and
   * category code. Every job stores them in the same table.
   */
  CATEGORY_BALANCES(
      "AWS.M2.CARDDEMO.TCATBALF.VSAM.KSDS", 0, CategoryBalanceKey.LENGTH, "TCATBALIDX",
      "TCATBALIDX"),

  /**
   * A branch's exported customer data, by each record's sequence number. The table named after
   * the dataset carries the dataset's whole name.
   */
  EXPORT(
      "AWS.M2.CARDDEMO.EXPORT.DATA", ExportRecordKey.START, ExportRecordKey.LENGTH,
      "EXPFILEIDX", "AWS.M2.CARDDEMO.EXPORT.DATA");

  /** The name every indexed dataset's definition gives its record key. */
  public static final String PRIMARY_KEY = "pk";

  private final String datasetName;
  private final int keyStart;
  private final int keyLength;
  private final String tableNamedAfterFile;
  private final String tableNamedAfterDataset;

  SharedDataset(
      String datasetName,
      int keyStart,
      int keyLength,
      String tableNamedAfterFile,
      String tableNamedAfterDataset) {
    this.datasetName = datasetName;
    this.keyStart = keyStart;
    this.keyLength = keyLength;
    this.tableNamedAfterFile = tableNamedAfterFile;
    this.tableNamedAfterDataset = tableNamedAfterDataset;
  }

  /** The dataset, stored in the table named after the file. */
  public VsamResourceDefinition inTableNamedAfterFile() {
    return definition(tableNamedAfterFile);
  }

  /** The dataset, stored in the table named after the dataset. */
  public VsamResourceDefinition inTableNamedAfterDataset() {
    return definition(tableNamedAfterDataset);
  }

  /**
   * The dataset, stored in the table named after the file, with a second index over the bytes
   * given. The index is known by its own dataset name and allows several records under one key.
   */
  public VsamResourceDefinition inTableNamedAfterFileWithNonUniqueAlternateKey(
      String indexDatasetName, int alternateKeyStart, int alternateKeyLength) {
    VsamClusterDefinition cluster = VsamClusterDefinition.builder(tableNamedAfterFile)
        .primaryKey(PRIMARY_KEY, keyStart, keyLength)
        .alternateKey(indexDatasetName, alternateKeyStart, alternateKeyLength, true)
        .build();
    return new VsamResourceDefinition(datasetName, cluster);
  }

  private VsamResourceDefinition definition(String table) {
    VsamClusterDefinition cluster =
        VsamClusterDefinition.builder(table).primaryKey(PRIMARY_KEY, keyStart, keyLength).build();
    return new VsamResourceDefinition(datasetName, cluster);
  }
}
