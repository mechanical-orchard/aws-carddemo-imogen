# COTRN02C: add a transaction

Transaction Add writes one new transaction to the transaction file: the user names an account or a
card, types the eleven fields of the transaction, and confirms with `Y`. The screen gives the record
the next free id and shows it. It replaces the CICS program `COTRN02C` (transaction `CT02`) and its
map `COTRN2A` of mapset `COTRN02`.

## URL and access

`/transactions/add`, for any signed-on session; the program tests no user type, so an
administrator gets the form too. Asked for with nobody signed on, it redirects to the sign-on
screen, as the original transfers to `COSGN00C` when started without a communication area. It is
reached from the main menu (`COMEN01C`), option 8, or by opening the address: the empty form, no
message, nothing judged. The key that brought the user is not a key of the form.

## Keys

| Key | What it does |
|---|---|
| Enter (`Continue`) | Judges the form as sent, one refusal per answer. With `Y` in the confirmation and nothing refused, adds the transaction, also on the first Enter. |
| F3 (`Back`) | Transfers to the program that opened the form, the main menu when none is named. Nothing is judged and no field goes with it. |
| F4 (`Clear`) | Blanks all fourteen fields and the message. Nothing is judged. |
| F5 (`Copy Last Tran.`) | Judges the account and card numbers, then puts the eleven fields of the transaction with the highest id on file, whatever its account, over those of the form and judges the form as Enter does. With `Y` already in the confirmation, a copy that passes is added at once. |
| Every other key | The form as it was sent, with `Invalid key pressed. Please see below...`. |

## Fields and validation

All fourteen fields can be typed into in every answer; none is hidden. Values are taken as typed:
no zero fill, no trimming, no upper-casing. The rules run in this order and the first one broken
is the answer, with the cursor in its field.

| Field | Rule | Message |
|---|---|---|
| Account (11), card (16) | One of them is filled. | `Account or Card Number must be entered...` |
| Account | When filled: eleven digits. The card field is then not judged, and is replaced by the card of the account. | `Account ID must be Numeric...` |
| Account | Has a card cross-reference. | `Account ID NOT found...`; with several cards or a failed read `Unable to lookup Acct in XREF AIX file...` |
| Card | Only when the account is empty: sixteen digits. | `Card Number must be Numeric...` |
| Card | Has a cross-reference; its account is filled in. | `Card Number NOT found...`; on a failed read `Unable to lookup Card # in XREF file...` |
| Type (2), category (4), source (10), description (60), amount, origination date, processing date, merchant id (9), name (30), city (25), ZIP (10) | None is empty; the first empty one is named. | `Type CD`, `Category CD`, `Source`, `Description`, `Amount`, `Orig Date`, `Proc Date`, `Merchant ID`, `Merchant Name`, `Merchant City` or `Merchant Zip`, then ` can NOT be empty...` |
| Type, category | All digits; no table is consulted. | `Type CD must be Numeric...`, `Category CD must be Numeric...` |
| Amount (12) | Exactly a sign, eight digits, a point, two digits, such as `+00000600.00`. `-00000000.00` comes back as `+00000000.00`. | `Amount should be in format -99999999.99` |
| Both dates (10) | Written `YYYY-MM-DD`. | `Orig Date should be in format YYYY-MM-DD`, `Proc Date should be in format YYYY-MM-DD` |
| Both dates | A day of the calendar. Future dates, a processing date before the origination date, days before 15 October 1582 and any date of the year 0000 are accepted. | `Orig Date - Not a valid date...`, `Proc Date - Not a valid date...` |
| Merchant id | All digits. | `Merchant ID must be Numeric...` |
| Confirmation (1) | `Y` or `y` adds. Empty, `N` or `n` asks, and keeps the form. | `Confirm to add this transaction...` |
| Confirmation | Anything else. | `Invalid value. Valid values are (Y/N)...` |

An add blanks the form and shows, in green, `Transaction added successfully.  Your Tran ID is
<id>.`; every other message is an error. The form stays open for the next transaction. Refusals of
the transaction file keep the fields: `Tran ID already exist...`, `Unable to Add Transaction...`,
`Transaction ID NOT found...`, `Unable to lookup Transaction...`.

## Reads and writes

- Reads the card cross-reference `CCXREF` (copybook `CVACT03Y`) by card number, or through its
  alternate index `CXACAIX` by account. The account, card and customer files are not read.
- Reads the transaction with the highest id of `TRANSACT` (copybook `CVTRA05Y`), for F5 and for
  the next id: the highest id plus one, `0000000000000001` on an empty file.
- Writes one 350-byte `TRANSACT` record: the id, the fields as typed, the card of the
  cross-reference, the amount as a signed number, and in each timestamp the ten characters of
  its date and nothing else. The unused last 20 bytes are those of the record read for the id.
  No account balance changes; nothing else is written.

## Known differences from the original

Below, "the original" is the COBOL program and "the source" is its COBOL text.

- **Sessions.** The original keeps between two keys, with one terminal, that the form has been
  shown and which program opened it. The Java carries that in the page, sealed, so two tabs work
  independently; a request that does not bring back a form page of this user shows the empty
  form and adds nothing. Sending the same confirmed page twice adds two records.
- **Two users adding at once.** The original reads the highest id and writes in separate file
  requests, so two terminals can work out the same id and one is told `Tran ID already exist...`.
  The Java works out the id and writes as one unit of work, so each gets an id of its own.
  Which terminal is refused depends on timing alone, not on a rule of the program, and the one
  refused adds under the next id by pressing Enter again: both transactions are on file in the
  end either way, and the Java only spares the refusal.
- **A highest id that is no number.** The original adds one to the id whatever it holds, and
  defines no result when it is not sixteen digits. The Java then works out no id, writes nothing
  and answers `Unable to lookup Transaction...`. A last character that only stands for a digit
  is read as that digit, as the original's move does.
- **F5 on an empty file.** The original copies from a record area nothing was read into, whose
  content the source does not define. The Java has nothing to copy: it blanks the eleven fields
  and answers `Type CD can NOT be empty...`. A first record's unused last bytes are spaces.
- **What a terminal cannot send.** Clear, PA1 and PA2 send no field on a terminal and get the
  invalid-key message on an empty form; a request that names one gets the same answer. A value
  longer than its field is cut to the field's length, and a character with no place in the one
  byte a position holds is received as `?`.
