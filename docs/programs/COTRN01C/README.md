# COTRN01C: view a transaction

Transaction View shows one transaction of the transaction file: the user types its id, or selects it
on the transaction list, and the screen shows its card number, type, category, source, description,
amount, dates and merchant. Nothing can be changed here. It replaces the CICS program `COTRN01C`
(transaction `CT01`) and its map `COTRN1A` of mapset `COTRN01`.

## URL and access

`/transactions/view`, for any signed-on session; the program tests no user type, so an
administrator gets the view too. Asked for with nobody signed on, it redirects to the sign-on
screen, as the original transfers to `COSGN00C` when started without a communication area; the
sign-on screen then answers the key of the request. It is reached:

- from the main menu (`COMEN01C`), option 7, or by opening the address: the empty view, no
  message, no id judged;
- from the transaction list (`COTRN00C`), with `S` beside a row: the selected id is put into the
  id field and looked up as Enter would.

The key that brought the user is not a key of the view. The cursor is in the id field in every
answer.

## Keys

| Key | What it does |
|---|---|
| Enter (`Fetch`) | Looks up the id in the id field and shows the transaction, or a message. |
| F3 (`Back`) | Transfers to the program that opened the view, the main menu or the transaction list; to the main menu when none is named. The id field is not read. |
| F4 (`Clear`) | Blanks the id field, the transaction and the message. Nothing is looked up. |
| F5 (`Browse Tran.`) | Transfers to the transaction list, whoever opened the view. The list starts again; the id typed or shown is not handed to it, and a list the view was opened from gets its position back as it handed it over. |
| Every other key | The view with `Invalid key pressed. Please see below...`, the id field as it was sent, no transaction. |

The page has buttons for Enter, F3, F4 and F5; the other keys are under "Other keys". A function
key pressed without a modifier posts the form.

## Fields and validation

The id field (`TRNIDIN`, 16 characters) is the only field that can be typed into, also while a
transaction is shown. The thirteen fields of the transaction are protected, and no field is
hidden. The id is read by Enter only.

| Field | Rule | Message |
|---|---|---|
| Transaction id | Not blank (empty or all spaces). Nothing is read. | `Tran ID can NOT be empty...` |
| Transaction id | A transaction with exactly this id exists. The id is looked up as typed: no numeric test, no zero fill, no upper-casing, no trimming, and never the next higher id. | `Transaction ID NOT found...` |
| The read | The file answered anything else. The two response values go to the log, not to the page. | `Unable to lookup Transaction...` |

All messages are errors; a transaction that was found is shown with no message. The transaction
is on the screen for one answer: only an Enter that finds a record fills the thirteen fields, and
every other answer (a refusal, an invalid key, F4) shows them blank. A refusal and an invalid key
keep the id field as sent; F4 blanks it.

What is shown of the record: the id; the card number in full; type; category as four digits;
source; the first 60 characters of the description; the amount as `+99999999.99`, with the sign of
the stored amount and without its ninth integer digit; the first ten characters of each timestamp
as stored, unchecked; the merchant id as nine digits; the first 30 characters of the merchant's
name and the first 25 of the city; the ZIP. Blanks in front of stored text are kept.

## Reads and writes

Reads one 350-byte record of the transaction file `TRANSACT` (copybook `CVTRA05Y`) by its full
sixteen-character id, once per Enter and once on an arrival from the list. The original reads it
with `READ ... UPDATE` and never rewrites it; the record is held only until the answer is sent,
so nothing is held while the page is open, and a record changed or deleted meanwhile is shown as it is
now or reported not found by the next Enter. Nothing is written to any file.

## Known differences from the original

Below, "the original" is the COBOL program and "the source" is its COBOL text.

- **Sessions.** The original keeps between two keys, with one terminal, that the view has been
  shown and which program opened it. The Java carries that in the page, sealed, so two tabs each
  return to their own caller; a request that does not bring back a view page of this user is an
  arrival and shows the empty view. Opening the address the list redirected to looks the
  selected id up again.
- **Clear, PA1 and PA2.** On a terminal these keys send no field and get the invalid-key message
  on an empty view. A browser has no such keys; a request that names one gets the same answer.
- **What a terminal cannot send.** A terminal cannot type past the field's end or send a field it
  protects. The page limits the id to sixteen characters and a request that carries more is cut
  to them; values sent for the protected fields are ignored. A character with no place in the
  one byte a position holds is received as `?`.
