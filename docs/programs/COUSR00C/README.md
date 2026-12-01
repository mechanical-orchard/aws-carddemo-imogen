# COUSR00C: list users

List Users shows the users of the application ten to a page, in the order of their ids, with first
name, last name and type; the password is never shown. An administrator pages through the list,
starts it at a given id, and marks a row to go to the update or the delete screen for that user. The
list itself changes nothing. It replaces the CICS program `COUSR00C` (transaction `CU00`) and its
map `COUSR0A` of mapset `COUSR00`.

## URL and access

`/admin/users`, for administrators only: a signed-on user whose stored type is `A`. Asked for with
nobody signed on, it redirects to the sign-on screen, handing over this program as the caller and
the key of the request, as the original transfers to `COSGN00C` when started without a communication
area. A signed-on user who is not an administrator is redirected to the main menu. It is reached:

- from the admin menu (`COADM01C`), option 1;
- from the user update (`COUSR02C`) and user delete (`COUSR03C`) screens, with F3, when they were
  entered from this list;
- by opening the address.

Every arrival lists page 1 from the first user, with the cursor in the search id; the key that
brought the user is not a key of the list.

## Keys

| Key | What it does |
|---|---|
| Enter | With `U`, `u`, `D` or `d` in the selection field of a row that shows a user: goes to the update or the delete screen for that user. Otherwise lists page 1, from the search id if one is typed, else from the first user. |
| F7 | Previous page: the ten users before the first one shown. On page 1 nothing is read. |
| F8 | Next page: the users after the tenth row, when the last listing found one or F7 was pressed since. Otherwise nothing is read. |
| F3 | Returns to the admin menu. |
| Every other key | The page as it came in with `Invalid key pressed. Please see below...`. |

The page has buttons for Enter, F3, F7 and F8; the other keys are under "Other keys".

## Fields and validation

Only the search id and the ten selection fields can be typed into, the selection fields of empty
rows as well. Nothing typed is upper-cased or trimmed. All messages are shown as errors.

| Field | Rule | Message |
|---|---|---|
| Search id (`USRIDIN`, 8) | None. It is where the list starts: at the user with this id or the next higher one. It is not a filter, and it is blanked once the list is shown. | |
| Search id | No user has this id or a higher one, or the file is empty. | `You are at the top of the page...`; the conversation ends (see below) |
| Selection (`SEL0001` to `SEL0010`, 1) | `U`, `u`, `D` or `d` on a row that shows a user. The first marked row decides, before the search id is looked at. On a row without a user a mark does nothing. | `Invalid selection. Valid values are U and D`; the list is read again as page 1 |
| The list | It ends within the page read, a full page with no user after it included. | `You have reached the bottom of the page...` |
| F8 | The last listing found no user after the page, and F7 was not pressed since. | `You are already at the bottom of the page...` |
| F7 | The page number is 1 or 0. | `You are already at the top of the page...` |
| F7 | Reading back meets the first user of the file; fewer than ten users fill the bottom rows. | `You have reached the top of the page...` |
| Any read | The user file cannot be read. | `Unable to lookup User...` |

Only the last message of an answer is seen, so the bottom message replaces the refusal of a
selection unless an eleventh user follows the page. The page number (`PAGENUM`) is shown in eight
digits, `00000001`. A user selected is named by the id the page showed in that row. After the
return from the update or delete screen the list starts again at page 1.

## Reads and writes

One file, the user file `USRSEC` (80-byte records, copybook `CSUSR01Y`), browsed by user id forward
and backward in the key sequence of the original's file: space, lower-case letters, upper-case
letters, digits. Each page reads up to ten records and one more, to learn whether another page
follows. Nothing is written, rewritten or deleted.

## Known differences from the original

Below, "the original" is the COBOL program and "the source" is its COBOL text.

- **Who may open it.** The original program asks nothing about the user: others are kept out only
  because the menu that leads here is for administrators. An address can be opened by anyone, so
  the Java checks the session and redirects a user who is not an administrator to `/menu`.
- **What a page carries.** The original keeps its position (first and last id, page number, whether
  a page follows) in the communication area of one terminal, and the terminal sends the rows back
  with every key. The page carries both in its sealed state, so two tabs page and select on their
  own. A request that brings back no intact page of the list is an arrival: page 1 from the first
  user, whatever key, search id or selection it names.
- **The conversation that ends.** When the browse finds no record to start at (a search id above
  every id, an empty file, or F7 or F8 after the users around the kept id were deleted), the
  original fails at its `ENDBR`, which has no browse to end: the task ends abnormally, the terminal
  keeps the last page sent, and nothing is kept for a next key, the signed-on user included. The
  Java answers with that same page and ends the session; the next request goes to sign-on.
- **Clear, PA1 and PA2.** On a terminal these keys send no field and get the invalid-key message
  over empty rows. A browser has no such keys; a request that names one gets the same answer.
- **What a browser can send.** A search id longer than eight characters is cut to its first eight,
  a selection to its first character. A terminal can send neither.
- **File errors.** The original writes `RESP:` and `REAS:` with the two response numbers to the
  job log; the Java writes the same line to the application log. Neither shows them on the page.
- **The alarm.** The map sounds the terminal's alarm with every screen (`CTRL=ALARM`); the page
  makes no sound.
