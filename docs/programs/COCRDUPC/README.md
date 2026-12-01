# COCRDUPC: update a credit card

Credit Card Update changes one card of the card file: the name on the card, whether it is active,
and its expiry month and year. The user types an account number and a card number, or selects a card
on the card list; a change is first validated with Enter and then saved with F5. It replaces the
CICS program `COCRDUPC` (transaction `CCUP`) and its map `CCRDUPA` of mapset `COCRDUP`.

## URL and access

`/cards/update`, open to anyone: the program asks for no sign-on and tests no user type. Asked for
with nobody signed on, it runs as the original does when started without a communication area:
it asks for the two numbers, and a card can be looked up, changed and saved. It is reached:

- from the main menu (`COMEN01C`), option 5, or by a signed-on user opening the address: both
  number fields empty and open, whatever an earlier screen carried or this one showed before;
- from the card list (`COCRDLIC`), with `U` beside a row: the card of the row is read at once and
  shown for editing, or its message is.

## Keys

| Key | What it does |
|---|---|
| Enter (`Process`) | While the screen asks for the numbers: checks them and reads the card. On a shown card: compares the four fields with the card as fetched and, if anything differs, checks them; when all pass the change is validated and waits for F5. On the validated page: the same page again. |
| F5 (`Save`), F17 | On the validated page only: reads the card again, and rewrites it unless someone else changed it meanwhile. Anywhere else it is an Enter. |
| F12 (`Cancel`), F24 | Once a card was fetched: reads the card again and shows it as it is on file; what was typed is dropped. While the screen asks for the numbers it is an Enter. |
| F3 (`Exit`), F15 | Transfers to the program that opened the screen, the card list or the main menu; to the main menu when none is named. Nothing is read or saved. The account and card number of the conversation go along, unless the card list was the last list visited. The user goes on as a regular user, so an administrator's session loses the administrators' screens from here on. |
| Every other key | Answered as Enter. This screen has no invalid-key message. |

After a save, or a save that failed, the next key of any kind but F3 reads nothing and asks for the
next card; when the card list was the last list visited it returns to the caller instead, and the
card list takes that key as its own. The page has buttons for Enter, F3, F5 and F12 in every state;
the other keys are under "Other keys". A function key pressed without a modifier posts the form.

## Fields and validation

| State of the page | Open for typing | Information line |
|---|---|---|
| Asking for a card | account number (`ACCTSID`, 11), card number (`CARDSID`, 16) | `Please enter Account and Card Number` |
| Card shown | name (`CRDNAME`, 50), active status (`CRDSTCD`, 1), expiry month (`EXPMON`, 2), expiry year (`EXPYEAR`, 4) | `Details of selected card shown above` |
| Change refused | the same four | `Update card details presented above.` |
| Change validated | none | `Changes validated.Press F5 to save` |
| Saved | none | `Changes committed to database` |
| Save failed | the two numbers | `Changes unsuccessful. Please try again` |

The day of the expiry date (`EXPDAY`) is hidden and protected in every state. The second key line,
`F5=Save F12=Cancel`, is visible only on the validated page.

| Field | Rule | Message |
|---|---|---|
| Both numbers | At least one supplied. | `No input received` |
| Account number | Supplied: not empty, spaces, a lone `*`, or zeros. | `Account number not provided` |
| Account number | Eleven digits. | `ACCOUNT FILTER,IF SUPPLIED MUST BE A 11 DIGIT NUMBER` |
| Card number | Supplied, by the same rule. | `Card number not provided` |
| Card number | Sixteen digits. | `CARD ID FILTER,IF SUPPLIED MUST BE A 16 DIGIT NUMBER` |
| The read | A card with this number exists. Both numbers are marked. | `Did not find cards for this search condition` |
| The read | The file answered anything else. | `File Error: READ     on CARDDAT   returned RESP nnnnnnnnn ,RESP2 nnnnnnnnn` |
| The four fields | Something differs from the card as fetched, the case of letters aside. | `No change detected with respect to values fetched.` |
| Name | Supplied: not empty, spaces, a lone `*`, or zeros. | `Card name not provided` |
| Name | Letters A to Z in either case and spaces only. | `Card name can only contain alphabets and spaces` |
| Active status | `Y` or `N` in upper case. | `Card Active Status must be Y or N` |
| Expiry month | 1 to 12. | `Card expiry month must be between 1 and 12` |
| Expiry year | 1950 to 2099. | `Invalid card expiry year` |
| The save | The card can be read for update by its number. | `Could not lock record for update` |
| The save | Its CVV, name, expiry date and status are as fetched. Nothing is written; the card is shown as it is now. | `Record changed by some one else. Please review` |
| The save | The rewrite is accepted. | `Update of record failed` |

All messages are errors and last for one answer. The account number is checked before the card
number and the four fields in the order name, status, month, year: the first failure gives the
message, every failure is marked, and a missing value comes back as a marked `*`. The two numbers
are padded with nothing, so a number typed short is refused; month and year are filled with zeros
from the left, so `9` is month `09` and `26` is the year `0026`, which is refused. The date as a
whole is not checked: a past date, or a month that has no such day as the card's, is accepted. A
name on file with a character the name rule refuses blocks every change until it is retyped.

## Reads and writes

Reads one 150-byte record of the card file `CARDDAT` (copybook `CVACT02Y`) by its full
sixteen-character card number: on Enter with two valid numbers, on arrival from the card list, on
F12, and again, for update, on F5. The account number must be valid but takes no part in the read
and is not compared with the account of the card. The name is shown in upper case.

F5 rewrites that one record: the card number, the account number of the page (so a card looked up
under another account number is moved to it), the name as received (in upper case when it was not
retyped), the expiry date as `year-month-day` with the day the card had, and the status. The CVV is
not kept: it is written as two spaces and a zero. No other file is read or written.

## Known differences from the original

Below, "the original" is the COBOL program and "the source" is its COBOL text.

- **Sessions.** The original keeps the state of the conversation, the card as fetched and the
  caller between two keys, with one terminal, and the terminal sends the protected fields and the
  hidden day back with every key. The Java carries all of it in the page, sealed, so two tabs each
  keep their own card and caller; protected fields and the day are taken from there, never from
  the request, and the day is not in the page at all. A request that brings back no page of this
  screen, or an altered one, is an arrival: nothing it carries is read and nothing is saved.
- **The confirmation of a save.** The original leaves the message line empty after a save and
  confirms in the information line. The Java does the same and marks the empty message line as a
  success, as every page of the application does after a write.
- **The unused end of the record.** The original sets nothing in the 59 bytes after the status,
  and a save leaves whatever its memory held there. The Java leaves them as the record had them.
- **A character that is no digit, compared as a number.** The program compares the two numbers
  with zero, and the month and year with their ranges, without testing for digits first. What a
  sign, a point or a letter does there depends on the options the program is compiled with. The
  Java refuses the value with the field's message; started with
  `carddemo.numeric.invalid-digit=program-check` it ends the task in `ABEND-ROUTINE` for `.`, `$`,
  `,`, `+` and `*`, which sends 134 characters holding only the program's name.
- **Clear, PA1 and PA2.** On a terminal these keys send no field, the protected ones included, and
  are answered as Enter with every field empty. A browser has no such keys; a request that names
  one gets the same answer.
- **What a terminal cannot send.** The page limits each field to its length and a request that
  carries more is cut to it. A character with no place in the one byte a position holds is
  received as `?`.
