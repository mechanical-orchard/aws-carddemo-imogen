# COTRN00C: list transactions

Transaction List shows the transaction file ten transactions to a page, in the order of their ids:
id, date, description and amount. The user pages forward and backward, starts the list at a given
id, and types `S` beside a row to open that transaction. Nothing can be changed here. It replaces
the CICS program `COTRN00C` (transaction `CT00`) and its map `COTRN0A` of mapset `COTRN00`.

## URL and access

`/transactions`, for any signed-on session; the program tests no user type, so an administrator
gets the same list. Asked for with nobody signed on, it redirects to the sign-on screen, as the
original transfers to `COSGN00C` when started without a communication area. It is reached:

- from the main menu (`COMEN01C`), option 6, or by opening the address: page 1 from the first
  transaction;
- from the transaction view (`COTRN01C`) with F3, when the view was opened from the list: page 1
  from the first transaction, not the page that was left;
- from the transaction view with F5: the same, except that the first transaction is read and not
  shown, because the program skips one record for every key but Enter, F3 and F7.

## Keys

| Key | What it does |
|---|---|
| Enter (`Continue`) | Opens the transaction of the first row marked `S`; otherwise lists page 1 from the search id, or from the first transaction when the search id is empty. |
| F3 (`Back`) | Transfers to the main menu. Nothing typed is read. |
| F7 (`Backward`) | Shows the ten transactions before the first one of the page. Refused on page 1. The search id stays as typed. |
| F8 (`Forward`) | Shows the transactions after the last one of the page and blanks the search id. Refused when the page before it reached the end of the file. |
| Every other key | The page as it was, with `Invalid key pressed. Please see below...`. |

The page has buttons for Enter, F3, F7 and F8. Pages are numbered from where the list started, not
from the beginning of the file, and a mark typed beside a row stays in that row when the page turns.

## Fields and validation

The search id (`TRNIDIN`, 16 characters) and the ten selection fields (`SEL0001` to `SEL0010`, one
character, open beside an empty row too) can be typed into. The page number and the four columns
are protected; no field is hidden. The cursor is in the search id in every answer, and every
message is an error.

| Field | Rule | Message |
|---|---|---|
| Selection | The first marked row from the top decides. `S` or `s` beside a transaction opens it, before the search id is looked at. A mark beside an empty row is ignored. | |
| Selection | Any other character beside a transaction is refused; the list is read from the top all the same and the mark stays. | `Invalid selection. Valid value is S` |
| Search id | Empty, or exactly sixteen digits: no zero fill, no sign, no space. Refused, the page stays as it was, nothing is listed, and the page count starts again: F7 is then refused and the next F8 shows page 1. | `Tran ID must be Numeric ...` |
| Search id | The list starts at the first id equal or greater. No such id, or an empty file: the page stays as it was and the conversation ends (see below). | `You are at the top of the page...` |
| F7 | The page number is above 1. | `You are already at the top of the page...` |
| F8 | The last listing filled ten rows and found a transaction after them; or F7 was pressed since. | `You are already at the bottom of the page...` |
| Paging | The listing met the end of the file (forward) or its beginning (backward). The page is shown with the message. | `You have reached the bottom of the page...` / `You have reached the top of the page...` |
| Any read | The file answered anything else. The two response values go to the log, not to the page. | `Unable to lookup transaction...` |

A row shows the id; the date of the origin timestamp as `MM/DD/YY`, from the characters stored,
unchecked; the first 26 characters of the description; and the amount as `+99999999.99`, with the
sign of the stored amount and without its ninth integer digit. The page number is eight digits.

## Reads and writes

Browses the transaction file `TRANSACT` (350-byte records, copybook `CVTRA05Y`) by transaction id:
a start, up to twelve reads forward or backward for a page, and the end of the browse. Nothing is
written or locked, so a page shows the file as it is at that key press.

## Known differences from the original

Below, "the original" is the COBOL program and "the source" is its COBOL text.

- **Sessions.** The original keeps its list position with one terminal. The Java carries the
  position and the rows shown in the page, sealed, so two tabs each page and select on their own,
  and a selection opens the transaction the submitted page showed in that row. A request that does
  not bring back a page of this screen is an arrival and shows page 1.
- **The conversation that ends.** When no transaction is at or after the start of a browse, the
  original shows its message, then ends a browse that never began; CICS ends the task abnormally,
  the terminal keeps the page, and the next key finds no transaction to answer it. The Java shows
  the same page and ends the session with it; the next request goes to the sign-on screen.
- **Clear, PA1 and PA2.** On a terminal these keys send no field and get the invalid-key message
  on an empty page. A browser has no such keys; a request that names one gets the same answer.
- **Longer values.** A terminal cannot type past a field's end or send a field it protects. The
  page limits each input to the field's length, a request that carries more is cut to that
  length, and values sent for protected fields are ignored.
