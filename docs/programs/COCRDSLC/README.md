# COCRDSLC: view a credit card

Credit Card View shows one card of the card file: the user types an account number and a card
number, or selects a card on the card list, and the screen shows the name on the card, whether it is
active and its expiry month and year. Nothing can be changed here. It replaces the CICS program
`COCRDSLC` (transaction `CCDL`) and its map `CCRDSLA` of mapset `COCRDSL`.

## URL and access

`/cards/view`, open to anyone: the program asks for no sign-on and tests no user type. Asked for
with nobody signed on, it runs as the original does when started without a communication area and
shows the empty screen with its prompt. It is reached:

- from the main menu (`COMEN01C`), option 4, or by a signed-on user opening the address: both
  number fields empty and open for typing, whatever numbers an earlier screen carried;
- from the card list (`COCRDLIC`), with `S` beside a row: the card of the row is read at once and
  shown, or its message; both number fields are protected for the whole conversation.

## Keys

| Key | What it does |
|---|---|
| Enter (`Search Cards`) | Reads both numbers, checks them and, when both pass, reads the card and shows it or a message. |
| F3 (`Exit`), F15 | Transfers to the program that opened the view, the main menu or the card list; to the main menu when none is named. The fields are not read; the two numbers of the last Enter go along, each only if it passed. The user goes on as a regular user, so an administrator's session loses the administrators' screens from here on. |
| Every other key | Answered as Enter. This screen has no invalid-key message. |

The page has buttons for Enter and F3; the other keys are under "Other keys". A function key
pressed without a modifier posts the form.

## Fields and validation

Account number (`ACCTSID`, 11 characters) and card number (`CARDSID`, 16) are the only fields
that can be typed into; no field is hidden. The account number is checked first and its message
stays; a fault of the card number is still marked. Nothing is filled, trimmed or moved to the
right, so a number typed short is refused.

| Field | Rule | Message |
|---|---|---|
| Both numbers | At least one supplied. | `No input received` |
| Account number | Supplied: not empty, spaces, a lone `*`, or zeros (also fewer than eleven). | `Account number not provided` |
| Account number | Eleven digits. | `ACCOUNT FILTER,IF SUPPLIED MUST BE A 11 DIGIT NUMBER` |
| Card number | Supplied, by the same rule. | `Card number not provided` |
| Card number | Sixteen digits. | `CARD ID FILTER,IF SUPPLIED MUST BE A 16 DIGIT NUMBER` |
| The read | A card with this number exists. Both numbers are marked. | `Did not find cards for this search condition` |
| The read | The file answered anything else. The account number is marked. | `File Error: READ     on CARDDAT   returned RESP nnnnnnnnn ,RESP2 nnnnnnnnn` |

All messages are errors. A number that was not supplied comes back as a marked `*`, a number
refused as not numeric comes back empty, and a valid one is shown again; so Enter pressed a second
time on a refusal can give another message than the first. The cursor is in the account number,
or in the card number when only that one is at fault. The information line reads
`   Displaying requested details` with a card and `Please enter Account and Card Number` without.
The card is on the screen for one answer: each key looks it up again from the two numbers.

## Reads and writes

Reads one 150-byte record of the card file `CARDDAT` (copybook `CVACT02Y`) by its full
sixteen-character card number, once per Enter with two valid numbers and once on arrival from the
card list. The account number must be valid but takes no part in the read and is not compared
with the account of the card. Shown are the embossed name and the status as stored, and
characters 6 to 7 and 1 to 4 of the stored expiry date as month and year. Nothing is written.

## Known differences from the original

Below, "the original" is the COBOL program and "the source" is its COBOL text.

- **Sessions.** The original keeps between two keys, with one terminal, that the screen has been
  shown and which program opened it. The Java carries that in the page, sealed, so two tabs each
  return to their own caller; a request that does not bring back a page of this screen is an
  arrival and its fields are not read. A terminal sends the protected numbers of a card from the
  list back with every key; the Java takes them from the page's sealed state, never from the
  request.
- **A character that is no digit, compared with zero.** The program compares each number with zero
  before it tests it for digits. What `.`, `$`, `,`, `+` or `*` does there depends on the options
  the program is compiled with: compared as characters the number is refused with the field's
  message, and that is what the Java does; compared as a decimal the task ends in `ABEND-ROUTINE`,
  which sends 134 characters holding only the program's name. The Java does the second when started
  with `carddemo.numeric.invalid-digit=program-check`.
- **Clear, PA1 and PA2.** On a terminal these keys send no field and are answered as Enter with
  two empty numbers. A browser has no such keys; a request that names one gets the same answer.
- **What a terminal cannot send.** The page limits each number to its field's length and a
  request that carries more is cut to it. A character with no place in the one byte a position
  holds is received as `?`.
