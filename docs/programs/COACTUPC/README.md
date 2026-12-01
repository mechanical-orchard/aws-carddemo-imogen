# COACTUPC: update an account

Account Update changes one account and the customer it belongs to: the user names an account, the
screen shows 16 fields of the account and 26 of its customer, the user types over them, Enter checks
every field, and F5 writes both records. It replaces the CICS program `COACTUPC` (transaction
`CAUP`) and its map `CACTUPA` of mapset `COACTUP`.

## URL and access

`/accounts/update`, for anyone: the program runs with nobody signed on and tests no user type. It
is reached from the main menu (`COMEN01C`), option 2, or by opening the address. Either way the
first page asks for an account number (`Enter or update id of account to update`); no number
carried by another screen is looked up.

## Keys

| Key | What it does |
|---|---|
| Enter (`Process`) | On the first page, looks the account up and shows it. On a shown or refused account, compares what came back with what was fetched and checks every field; a change that passes is shown with every field closed and `Changes validated.Press F5 to save`. |
| F3 (`Exit`), F15 | Transfers to the program that opened the screen, the main menu when none is named, before anything is read or checked. The user goes on as a regular user. |
| F5 (`Save`), F17 | Only while a validated change waits: writes both records and answers `Changes committed to database`. In every other state it is Enter. |
| F12 (`Cancel`), F24 | Once an account was fetched: reads it again and shows it as on file; what was typed is dropped. On the first page it is Enter. |
| Every other key | Enter. The screen has no invalid-key message. |

After a save, or a save that failed, the next key of any kind but F3 shows the first page again.

## Fields and validation

The account number alone is open on the first page; on a shown or refused account 40 fields are
open and the account number, customer id and country are closed; a validated or saved page is all
closed. A field that holds spaces or a lone `*` was not supplied. Short date and phone parts are
zero-filled from the left; nothing else is padded, trimmed or upper-cased. Enter with nothing
changed answers `No change detected with respect to values fetched.`; letter case, blanks around
a text and another spelling of the same amount are no change. Otherwise every rule runs: status,
then open date, expiry date and reissue date each followed by an amount, the other amounts, SSN,
date of birth, and the rest as listed. The first rule broken gives the message, every refused
field is marked red, an empty one with `*`, and the cursor goes to the first. `<name>` is the
name in the first column.

| Field | Rule | Message |
|---|---|---|
| Account number (11) | Supplied. | `No input received` |
| Account number | Eleven digits, not all zero. | `Account Number if supplied must be a 11 digit Non-Zero Number` |
| `Account Status`, later `Primary Card Holder` (1) | Supplied, and not `0`; then `Y` or `N`, upper case. | `<name> must be supplied.`, `<name> must be Y or N.` |
| `Open Date`, `Expiry Date`, `Reissue Date`, `Date of Birth` (year, month, day) | Each part supplied. | `<name> : Year must be supplied.`, likewise `Month`, `Day` |
| The four dates | Year: four digits beginning `19` or `20`. Month 1 to 12, day 1 to 31. | `<name> must be 4 digit number.`, `<name> : Century is not valid.`, `<name>: Month must be a number between 1 and 12.`, `<name>:day must be a number between 1 and 31.` |
| The four dates | The day exists in the month. The dates are not compared with each other. | `<name>:Cannot have 31 days in this month.`, `<name>:Cannot have 30 days in this month.`, `<name>:Not a leap year.Cannot have 29 days in this month.` |
| `Credit Limit`, `Cash Credit Limit`, `Current Balance`, `Current Cycle Credit Limit`, `Current Cycle Debit Limit` (15) | Supplied, and a number: digits, one point, a sign before or behind, `CR` or `DB` behind, `$`, commas. No range. Decimals past the second are dropped, and a tenth digit before the point. | `<name> must be supplied.`, `<name> is not valid`; the fourth name is cut to `Current Cycle Credit Limi` |
| SSN, parts of 3, 2 and 4: `SSN: First 3 chars`, `SSN 4th & 5th chars`, `SSN Last 4 chars` | Each supplied, all digits, not zero; the first not 666 or 900 to 999. The other two are checked only when the first is non-zero digits. | `<name> must be supplied.`, `<name> must be all numeric.`, `<name> must not be zero.`, `SSN: First 3 chars: should not be 000, 666, or between 900 and 999` |
| Date of birth | Before today. | `Date of Birth:cannot be in the future` |
| `FICO Score` (3) | Supplied, digits, not zero; 300 to 850. | as SSN, and `FICO Score: should be between 300 and 850` |
| `First Name`, `Last Name` (25), `City` (50), `Country` (3) | Supplied; letters and spaces only. The country is closed and checked all the same. | `<name> must be supplied.`, `<name> can have alphabets only.` |
| `Middle Name` (25) | Empty, or letters and spaces. | `Middle Name can have alphabets only.` |
| `Address Line 1` (50) | Supplied. | `Address Line 1 must be supplied.` |
| `State` (2) | Supplied, letters, a code of the table of `CSLKPCDY`. | as the names, and `State: is not a valid state code` |
| `Zip` (5) | Supplied, digits, not zero. | as SSN |
| `Phone Number 1`, `Phone Number 2` (3, 3, 4) | All parts empty, or each supplied, digits and not zero, the area code one of the table of `CSLKPCDY`. | `<name>: Area code must be supplied.`, `... must be A 3 digit number.`, `... cannot be zero`, `<name>: Not valid North America general purpose area code`; likewise `Prefix code` and `Line number code` (`A 4 digit number`) |
| `EFT Account Id` (10) | Supplied, ten digits, not zero. | as SSN |
| State with zip | Both in order: the state and the first two digits of the zip are a pair of the table. | `Invalid zip code for state` |
| Second address line, government id, account group | None. | |

The message line is always an error; the information line above it tells the state, the save's
confirmation included.

## Reads and writes

- Reads the cross-reference `CCXREF` (`CVACT03Y`) through its alternate index `CXACAIX` by
  account, then the account in `ACCTDAT` (`CVACT01Y`) and the customer in `CUSTDAT` (`CVCUS01Y`).
  A record not found answers `Account:<number> not found in Cross ref file. ...`, `... Acct
  Master file. ...` or `CustId:<id> not found in customer master. ...`; any other failure, an
  account with several cards included, `File Error: READ on <file> returned RESP ... ,RESP2 ...`.
- F5 reads both records for update and compares them with what was fetched. A difference answers
  `Record changed by some one else. Please review` and writes nothing; the page keeps the old
  values until F12. Letter case, the separators of a date and the account's zip are not compared.
- F5 then rewrites the 300-byte account record and the 500-byte customer record with every field
  of the screen, changed or not: amounts as signed numbers, dates as `YYYY-MM-DD`, phones as
  `(aaa)bbb-cccc`, an empty field as NUL characters. The program's account layout has no zip, so
  the group is written where the file's layout has `ACCT-ADDR-ZIP`. A failed customer rewrite
  undoes the account's: `Update of record failed`. An account that cannot be read for update
  answers `Could not lock account record for update`; a customer that cannot is, as in the
  original, answered as committed with nothing written.

## Known differences from the original

Below, "the original" is the COBOL program and "the source" is its COBOL text.

- **Sessions.** The original keeps its state and the fetched records with one terminal. The Java
  carries them in the page, sealed, so two tabs each save their own account. The same save sent
  twice finds the records changed and is refused.
- **Closed fields.** A terminal sends back what a closed field holds. The Java takes such a field
  from what the page was sent with, never from the request, so a request cannot name another
  account or alter validated values. Where the original puts the cursor in a closed field, the
  focus goes to the next open one.
- **Bytes the program never sets.** The original writes 188 bytes of the account record and 168
  of the customer record from storage the source gives no value. The Java leaves those bytes as
  they were on file.
- **A character that is no digit where a number is compared.** What the original makes of `$`,
  `.`, `,`, `+` or `*` in such a place depends on how it was compiled. The Java takes them for no
  number and gives the field's message; started with `carddemo.numeric.invalid-digit=program-check`
  it ends as the abend routine does, as does an account whose stored amounts are no numbers: a
  page showing the abend data with nothing to send back. There is no task to abend.
- **What a terminal cannot send.** Clear, PA1 and PA2 send no field; a request that names one is
  answered the same way. A value longer than its field is cut to the field's length.
- **The save's mark.** After a save the message line is empty in both; the Java marks the empty
  line as a success for whoever reads the page by its markup.
