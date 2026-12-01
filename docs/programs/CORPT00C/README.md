# CORPT00C: transaction reports

Transaction Reports asks for a printed report of transactions: for the current month, for the
current year, or for a range of dates the user types. The screen prints nothing itself; once the
user confirms, it submits the job that produces the report by writing the lines of that job to a
queue. It replaces the CICS program `CORPT00C` (transaction `CR00`) and its map `CORPT0A` of mapset
`CORPT00`.

## URL and access

`/reports`, for a signed-on user of any type; the program asks nothing about the user. Asked for
with nobody signed on, it redirects to the sign-on screen and writes nothing, as the original
transfers to `COSGN00C` when started without a communication area. It is reached from the main
menu (`COMEN01C`), option 9, or by opening the address. Every arrival shows the empty form with
no message and the cursor in Monthly; whatever the request carries is not read.

## Keys

| Key | What it does |
|---|---|
| Enter (`Continue`) | Reads the ten fields, chooses the report, checks the dates of a custom report, then asks for the confirmation or acts on it. |
| F3 (`Back`) | Transfers to the main menu, whichever screen opened the form. Nothing typed is kept and no message goes along. |
| Every other key | `Invalid key pressed. Please see below...`; the fields come back as typed, nothing is checked or written. |

## Fields and validation

Ten fields can be typed into, in every answer: Monthly, Yearly and Custom (`MONTHLY`, `YEARLY`,
`CUSTOM`, one character each), month, day and year of the start and of the end date (`SDTMM`,
`SDTDD`, `SDTYYYY`, `EDTMM`, `EDTDD`, `EDTYYYY`) and the confirmation (`CONFIRM`). The first of
the three type fields that is not blank chooses the report, whatever character it holds. Monthly
runs from the first to the last day of today's month, Yearly from 1 January to 31 December of
today's year; neither reads the date fields. Each Enter is judged from the fields alone: the type
and its `Y` may come in one Enter. The first rule that fails is the one answer.

| Field | Rule | Message |
|---|---|---|
| Monthly, Yearly, Custom | One of them is not blank. | `Select a report type to print report...` |
| Each date field (custom) | Not blank; tested in the order of the page, before any value is judged. | `Start Date - Month can NOT be empty...`, and so for `Day`, `Year` and `End Date` |
| Start month, end month | Not above 12. | `Start Date - Not a valid Month...`, `End Date - Not a valid Month...` |
| Start day, end day | Not above 31. | `Start Date - Not a valid Day...`, `End Date - Not a valid Day...` |
| Start date, end date | A day of the calendar; the cursor goes to the month. | `Start Date - Not a valid date...`, `End Date - Not a valid date...` |
| Confirmation | Blank: the program asks, naming the report. | `Please confirm to print the Monthly report...` (`Yearly`, `Custom`) |
| Confirmation | `Y` or `y` submits; the message is green and all ten fields are cleared. | `Monthly report submitted for printing ...` |
| Confirmation | `N` or `n` clears all ten fields and submits nothing. | none |
| Confirmation | Any other character is refused. | `"X" is not a valid value to confirm...` |

Once no date field is blank, all six are converted with `NUMVAL-C` and shown as two or four
digits from then on: `1` becomes `01`, a year `24` becomes `0024`, a sign, a `$` and decimals are
dropped (`-1` is month `01`). Zero passes the month and day rules and is then refused as no
valid date. A day before 15 October 1582 is accepted, and so is the year 0000 with any month up
to 12 and any day up to 31. The two dates are not compared with each other or with today. The
program's two `Not a valid Year...` messages cannot be reached: the conversion leaves only digits.

## Reads and writes

No record file is read or written. A confirmed request appends one job to the queue `JOBS`:
seventeen 80-character records, from `//TRNRPT00 JOB 'TRAN REPORT',CLASS=A,MSGCLASS=0,` to
`/*EOF`, that run the procedure `TRANREPT`. All of it is fixed text but the two dates, written
`YYYY-MM-DD` in the records `PARM-START-DATE,C'...'`, `PARM-END-DATE,C'...'` and `<start> <end>`.
Each confirmed Enter appends another job; nothing is read back. A record the queue does not
take ends the writing with `Unable to Write TDQ (JOBS)...`: the fields are kept, the records
already written stay, and the two response numbers go to the log.

## Known differences from the original

Below, "the original" is the COBOL program and "the source" is its COBOL text.

- **The queue.** In CICS the queue `JOBS` feeds the internal reader and the job runs. The Java
  appends each record to a file, without its trailing spaces and ending in a line feed (341
  bytes a job): `JOBS.queue` in the data directory, or the file named by
  `carddemo.jobs.queue-file`. Nothing here runs the job. The file is created by the first
  record; a file that cannot be opened is answered as a queue that is not open, a full one as a
  queue without space.
- **Sessions.** The original keeps, with one terminal, that the form has been shown. The Java
  carries that in the page, sealed, so two tabs work independently; a request that does not
  bring back a page of this form is an arrival and submits nothing.
- **Administrators.** On a terminal an administrator has no path to this program. The Java
  shows an administrator who opens the address the same form; F3 leads to the main menu. The
  program never reads the user's type, and its form and its job are the same for every user:
  only the layout of the menus keeps administrators away, so refusing them would enforce no
  rule of the original.
- **What is no number in a date field.** For letters, marks alone or digits with spaces between them
  the language gives `NUMVAL-C` no result. The Java takes the digits of the field in their order,
  zero when there is none (`20X4` is 204, `AB` is 0), and judges the result. With no result to
  follow, the rule is one that never fails a request on what was typed.
- **Dates outside the range of the date routine.** The program calls `CSUTLDTC`, which asks the
  language environment's `CEEDAYS`, and lets through a valid date and the answer "before 15 October
  1582". The Java refuses an impossible date in the years 0001 on, and lets the year 0000 through
  whatever its month and day. The source leaves the answer to `CEEDAYS`, and IBM's description of
  that routine does not say which answer a date gets that is both impossible and before its range,
  so a mainframe's `CEEDAYS` may answer some of the dates before 15 October 1582 otherwise.
- **Short and erased fields.** A terminal sends a digit typed over a blank date field with the blank
  after it, and moves a field sent short to the right, filled with zeros in front. A value posted
  short is read the first way (`1` as `1 `), the second way when the request marks the positions
  that hold nothing with a null character. An emptied input is received empty, as the source reads a
  field erased with Erase EOF.
- **Clear, PA1 and PA2.** On a terminal these keys send no field: the form comes back empty
  with the invalid-key message. A browser has no such keys; a request that names one gets the
  same answer.
- **What a terminal cannot send.** A value longer than its field is cut to it. A character with
  no place in the one byte a position holds is received as `?`.
