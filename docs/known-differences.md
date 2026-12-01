# Known differences from the original

Every batch program and every screen is tested by giving the original COBOL
program and its Java replacement the same input, then comparing what each writes,
prints and shows. The two agree byte for byte on every case, except in the places
this page lists.

The aim is that the Java does what the original does, down to the byte. But exact
equivalence is not always worth having, and sometimes it is very hard to achieve.
Where matching the original would be both unnecessary and difficult, or would mean
copying a fault on purpose, we chose not to match it. Each of those choices is
written down here, with what the original does, what the Java does, and why the
difference is accepted.

"The original" below means AWS's COBOL program. The tests run it compiled off the
mainframe; that compiled program is called the oracle, and it is where what the
original does was observed. "The source" is the text of the original program.

The page covers the batch jobs and the online screens together. Each screen's own
notes, `docs/programs/<PROGRAM>/README.md`, end with the list of where that
screen's Java differs from the original.

## Faults in the original that the Java does not copy

Comparing the two programs case by case brought out places where the original
itself goes wrong, on input it does not guard against. Reproducing them would mean
writing wrong figures on purpose. In each of these places the Java does the
correct thing, and the fault is recorded here.

### Amounts too large for their field

Money fields store amounts up to 999,999,999.99. When a calculation on amounts
near that limit produces a result that no longer fits, the two sides differ:

- **Original:** silently drops the leading digits of the result and carries on
  with what is left.
- **Java:** keeps the full value.

This shows in three places: POSTTRAN's credit-limit check, the account balance
INTCALC writes, and the total line of a CREASTMT statement. It needs amounts in
the hundreds of millions; ordinary amounts are unaffected.

### Counters that run out of digits

- **INTCALC:** each interest transaction id is the run date followed by a
  six-digit number that counts the run's interest transactions. After 999,999 the
  original starts again at 000000, so later ids repeat earlier ones. The Java
  keeps counting, and every id stays unique.
- **POSTTRAN and CBIMPORT:** at the end of a run each prints its counts of
  records as nine-digit numbers. Past 999,999,999 the original drops the leading
  digit, so a run of exactly 1,000,000,000 records prints
  `Total Records Read: 000000000`. The Java prints the true count.

### CREASTMT: more than ten transactions on a card

The statement program first loads the month's transactions into a table, then
prints each card's transactions from it.

- **Original:** the table has room for 51 cards with 10 transactions each, and
  nothing checks either limit. An eleventh transaction on a card, or a 52nd card,
  is written past the end of its row or of the table, over whatever is stored
  next, and a statement can then show a wrong line.
- **Java:** the table grows as needed. Every transaction of every card is listed
  and totaled, whatever the numbers.

The two agree up to those limits, and on a card with more than ten transactions
when it is the last in the file, which the tests compare.

### A number field that does not hold a number

An input record can arrive with a number field that holds something else.

- **A byte that is not a digit.** The original reads the field as some number and
  carries on. The Java stops with an error: the job is reported as failed and
  nothing is written, because posting or printing a figure read from a corrupt
  field would be wrong. This applies to POSTTRAN, INTCALC, READACCT and CBIMPORT.
  One field is treated differently: where READACCT checks whether an account's
  debits this cycle are zero, the Java counts an unreadable field as zero and
  carries on.
- **A field that is blank.** Both sides treat spaces or zero bytes as zero in
  every calculation, and the return codes match. Where the field is copied to an
  output record or a printed line, the original copies the blanks through and the
  Java writes a properly formed zero. This shows in a few output fields of
  POSTTRAN, READACCT, TRANREPT and CBIMPORT.

### Two users working at once

On the screens that add a transaction (COTRN02C) and pay a bill (COBIL00C), the
original reads the highest transaction id and writes the new record in separate
steps. Two terminals can therefore be given the same id, and one of them is
refused. The Java does both as one unit of work, so each user gets an id.

### A character that is not a digit where a screen expects a number

Several screens compare a field as a number before checking that it holds digits,
or add one to an id that may not be a number. What the original then does depends
on how it was compiled, and the source defines no result. The Java refuses the
value with the field's own message, or writes nothing and reports that the lookup
failed. Started with `carddemo.numeric.invalid-digit=program-check`, the account
and card screens end as the original's abend routine does instead.

## Bytes the original never sets

Some records are written with bytes the program never sets, so the original
writes whatever its storage happened to hold. Nothing reads those bytes, and
matching them would mean reproducing leftover storage.

- **POSTTRAN:** the last 22 bytes of a new category-balance record are unused.
  The Java writes zero bytes there. The tests leave these 22 bytes out of the
  comparison (offset 28, length 22) and compare every other byte of the file.
- **TRANREPT:** when there are no transactions at all, the original still checks
  the report's dates once, against a record it never read. With real dates the
  report is empty on both sides, as it should be. The two can differ only when
  there are no transactions and the date range is not a pair of real dates.
- **Screens:** the unused end of the card, user, account and customer records,
  and fields copied from a record that was never read. The Java leaves such bytes
  as they were on file, or writes spaces in a new record, and shows blank fields
  where the original shows unread storage.

## A job that stops, and a job that runs again

### A job that stops changes nothing

- **Original:** a program that stops partway leaves behind everything it had
  written up to that point. In POSTTRAN, stopping on a repeated transaction id
  leaves the transactions already posted and the balances already updated.
- **Java:** a step's file changes are made permanent only when the step finishes
  successfully. If it stops with an error, every file is left as it was before
  the job started.

The messages printed, the return code and the job result are the same. After the
Java stops, the job can be rerun once the input is corrected, with nothing to
undo. This holds for every job.

### A failed step fails the job

- **TRANREPT:** the original's job definition puts no condition on its steps, so
  the report step would still run after a copy or sort step returned an error
  code. In the Java, any step that does not return 0 stops the job, and the job
  is reported as failed. A report built on a file that failed to sort would be
  wrong.
- **CREASTMT:** the original's job definition skips the remaining steps when an
  earlier step returns a non-zero code, and the job ends with that code. The Java
  stops at that step and reports the job as failed. The effect is the same: no
  statements are produced and the run is not a success.

### A file that fails during a run

A file can fail partway through a run, for example when the disk that stores an
output file fills up. The Java job then stops, is reported as failed, and changes
no file, so it can be rerun once the file is usable. What is printed for such a
failure can differ: the original prints its own error line with a file status,
and the Java reports the cause in the step's error. In one case, a rejected
record that cannot be written during an import, the original carries on and the
Java stops.

A file that is missing when a program opens it is reported exactly as the
original reports it, and the tests compare that case.

### A job whose output already exists

On the mainframe, a job that finds its own output already in place does not run
until an earlier job or an operator clears the way. CBIMPORT's job definition
marks each output file as new. POSTTRAN opens the transaction file as a new
output file, which fails unless the file is empty, so the daily cycle runs a
backup job first that copies the file away and recreates it.

The Java replaces the old output and runs, so a job can be rerun without a
clean-up step.

## A browser is not a terminal

The original screens hold a conversation with one terminal, and the terminal can
only send what its screen allows. A web page can be opened in two tabs, reloaded,
and sent any request by hand. The Java keeps what the program receives the same,
and closes what a browser opens up.

- **State travels in the page, sealed.** What the original keeps for one terminal
  between two keys (the list position, the record fetched, the calling screen) the
  Java carries in the page in a form that cannot be read or altered. Two tabs work
  independently. A request that does not bring back an intact page of the screen
  is treated as arriving at the screen: nothing it carries is read, and nothing is
  written.
- **Protected fields are not taken from the request.** A terminal sends back what
  a protected field holds. The Java takes such a field from the sealed state, so a
  hand-written request cannot name another account or change a checked value.
- **Passwords are never written into a page** (COSGN00C, COUSR01C, COUSR02C). A
  terminal holds the password in a dark field. The Java holds it in the sealed
  state and shows a fixed mark, and the program receives the same value.
- **Administrator screens check who is asking** (COADM01C, COUSR00C, COUSR01C,
  COUSR02C, COUSR03C). On a terminal only the menus keep other users out. An address can be opened by
  anyone, so the Java redirects a user who is not an administrator to the main
  menu.
- **Who may open the account and card screens is the original's rule** (COACTVWC,
  COACTUPC, COCRDLIC, COCRDSLC, COCRDUPC). The original runs these five screens
  for a terminal with nobody signed on, and the Java keeps that rule. Who may open
  a screen is a rule of the business, so it is kept for the business to change,
  in the way a requirement is changed for the interest job, described at
  [how.mechanical-orchard.com](https://how.mechanical-orchard.com/).
- **What a terminal cannot send.** A value longer than its field is cut to the
  field's length. A character the field's one byte cannot hold is received as `?`.
  A request that names Clear, PA1 or PA2, keys a browser does not have, is answered
  as the original answers those keys.
- **Where the original's task ends abnormally.** On a few paths the original's
  task ends and the terminal is left with the last screen sent: a list or a
  lookup whose reading cannot start, or an account whose stored amounts are not
  numbers. A web application has no task to end. The Java shows the same last
  page, or the message of the read that failed, writes nothing, and where the
  original loses the signed-on user it ends the session.
- **Submitting a report** (CORPT00C). The original hands the job to the
  mainframe's job reader, which runs it. The Java appends the same job records to
  a file.
- **The alarm.** Some screens sound the terminal's alarm. The page makes no sound.

## Where a mainframe and the test environment differ

The oracle runs off the mainframe, and a few things exist only on a mainframe.
Where the two could be told apart, the Java was held to the mainframe.

- **A transaction outside the report's date range** (TRANREPT). For such a
  transaction the program says `NEXT SENTENCE`, which in COBOL jumps past the end
  of the sentence it is in. Here that sentence is the whole reading loop, so the
  report ends at that transaction. We confirmed this with a small program on a
  real mainframe, and the Java does the same. In the job itself an earlier step
  keeps only the transactions inside the date range, so this arises only if the
  date-range file asks for a shorter period than that step keeps.
- **The screens.** Where the source and the documented behavior of a mainframe
  settle what a screen does, such as the form of a stored amount's sign, a field
  the user empties, or the order of keys that hold letters, the Java follows them.
- **A program that ends abnormally.** Most of the batch programs stop on an error
  by printing `ABENDING PROGRAM` and calling the mainframe service that ends the
  job abnormally, with the code 999. On a mainframe an operator sees user abend
  999. Off the mainframe a process has only an exit code, which holds one byte,
  so the run ends with the low eight bits of 999, which is 231. Wherever the tests
  and the requirements say a canceled run "ends with return code 231", that is
  the same event. What matters is the same on both: the run is reported as
  failed.
- **Start-up lines of the statement program** (CREASTMT). Before it produces
  statements, the program prints the name of the job and step it is running in
  and the list of files it was given, which on a mainframe it reads from the
  operating system. The Java prints the CREASTMT job and step names and the files
  that step uses. Both statement files, text and HTML, are byte-identical.

## Replays of recorded mainframe runs

Three jobs are also replayed against runs recorded on a mainframe: the Java job is
given the recorded input files, and its output files are compared with the
recorded ones. A few fields are left out of that comparison, and every other byte
is compared.

- **CREASTMT:** nothing is left out. Both statement files are byte-identical.
- **POSTTRAN:** the processing timestamp of each posted transaction, which the
  mainframe took from its own clock as it wrote the record, and the 22 unused
  bytes described above.
- **INTCALC:** the two timestamps of each interest transaction, for the same
  reason, and the first 10 characters of its transaction id. Those characters are
  the run date the job is launched with: the recorded run was launched with
  `2022063000`, and the replay launches the job with the date in its definition,
  `2022071800`. The sequence number that follows the date is compared. This replay was
  removed when the original was retired for the job.
