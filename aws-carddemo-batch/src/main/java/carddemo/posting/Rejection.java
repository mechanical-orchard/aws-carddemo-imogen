package carddemo.posting;

import carddemo.records.Transaction;

/** A transaction that failed a check: it is filed among the day's rejects, as received. */
record Rejection(Transaction transaction, RejectReason reason) implements Verdict {}
