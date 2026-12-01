# CardDemo batch jobs in Java

The ten batch jobs of AWS CardDemo that contain its business logic, rewritten in
Java.
How Imogen modernized this application is described at
[how.mechanical-orchard.com](https://how.mechanical-orchard.com/).

## Jobs

| Job | What it does | COBOL program | Java package | Program step |
|---|---|---|---|---|
| POSTTRAN | Posts the day's transactions to accounts; rejects invalid ones | CBTRN02C | `posting` | `TransactionPosting` |
| INTCALC | Calculates monthly interest and writes interest transactions | CBACT04C | `interest` | `InterestPosting` |
| CREASTMT | Produces account statements, as text and as HTML | CBSTM03A, CBSTM03B | `statements` | `StatementPrinting` |
| TRANREPT | Prints a transaction report for a date range | CBTRN03C | `transactionreport` | `TransactionReporting` |
| CBEXPORT | Exports customers, accounts, cards and transactions to one file | CBEXPORT | `dataexport` | `CustomerDataExport` |
| CBIMPORT | Splits an export file back into its parts | CBIMPORT | `dataimport` | `CustomerDataImport` |
| READACCT | Prints the account file | CBACT01C | `accountlisting` | `AccountFileListing` |
| READCARD | Prints the card file | CBACT02C | `cardlisting` | `CardFileListing` |
| READXREF | Prints the card-to-account cross-reference file | CBACT03C | `crossreferencelisting` | `CrossReferenceFileListing` |
| READCUST | Prints the customer file | CBCUS01C | `customerlisting` | `CustomerFileListing` |

Packages are under `src/main/java/carddemo/`. Each job has one package, named for
what the job does. Two more packages contain the code the jobs share: `records` (accounts, cards, customers, transactions and the other records several
jobs read and write) and `batch` (stopping a run, printing to the operator, the
run's date and time, the datasets several jobs open and how steps are wired).

## Where to look

Inside a job's package:

- **The job's definition** (its steps, its files, when it fails):
  the class ending in `Job`, for example `interest/InterestJob.java`. This is the
  Java counterpart of the job's JCL.
- **The program's logic:** the program step class in the table, for example
  `posting/TransactionPosting.java`. Its `run` method reads as the outline of the
  step, and its Javadoc names the COBOL program it replaces.
- **The business rules:** small types beside the step class with no file handling,
  for example `interest/InterestRate.java` for how a month's interest is worked out.
- **What the operator sees:** `OperatorConsole.java`, which defines every line the
  step prints and every reason it stops.
- **Files:** one class per file the step reads or writes, named for the file, for
  example `interest/CategoryBalanceFile.java`.
- **Record layouts:** the `*Layout` classes, in `records` when several jobs share
  the record and in the job's package otherwise. Each follows a COBOL copybook
  field by field, with the fields named in plain words and the copybook's name
  for each beside it. The record types beside them (`Account`, `Transaction`) are
  what the rest of the code uses.

## Tests

The tests of a job are in the package of the same name under
`src/test/java/carddemo/`:

- **Characterization tests of a program:**
  `<PROGRAM>VerifyTest.java`, for example `posting/CBTRN02CVerifyTest.java`. They
  compare the Java with the oracle, which is the original COBOL compiled to run
  off the mainframe. Each check in them is labeled with a business rule. The
  interest job's, `interest/CBACT04CVerifyTest.java`, run on the Java alone: the
  original was retired for that job after one of its requirements was changed.
- **A program's business rules, one sentence each:** `<Program>Rules.java` in the
  same folder. The interest job's are also collected as requirements on one page:
  [docs/requirements/interest.md](../docs/requirements/interest.md).
- **Characterization tests of a whole job:**
  `<Job>JobEquivalenceTest.java`, for every job but INTCALC. Each one
  launches the job as it would run in production and compares its exit code, printed
  output and output files with the oracle on the same files.
- **Other tests of a whole job:** `<Job>JobIntegrationTest.java`, including that
  the job fails when one of its steps fails.
- **A whole job on sample business days:** `<Job>JobSnapshotTest.java`. Shown for
  the interest job (INTCALC).
- **Backtests, which replay recorded mainframe runs:** `<Job>BacktestTest.java`,
  for POSTTRAN and CREASTMT.
- **The original COBOL used by the tests:** `src/test/cobol/mobuild/cbl`. Nine of
  the eleven files are AWS's, unchanged. In `CBEXPORT` and `CBIMPORT` one file
  declaration is changed: the export file's record key is declared as a field
  inside the record, at the position the file's definition gives it.
