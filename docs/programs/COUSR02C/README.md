# COUSR02C: update a user

User Update is the form with which an administrator changes a user of the application: Enter fetches
the user whose id is typed, F5 saves the first name, last name, password and user type shown. It
cannot add or delete a user or change an id. It replaces the CICS program `COUSR02C` (transaction
`CU02`) and its map `COUSR2A` of mapset `COUSR02`.

## URL and access

`/admin/users/update`, for administrators only: a signed-on user whose stored type is `A`. Asked for
with nobody signed on, it redirects to the sign-on screen, handing over this program as the caller
and the key of the request, as the original transfers to `COSGN00C` when started without a
communication area. A signed-on user who is not an administrator is redirected to the main menu;
nothing is read or written. The program itself never asks who is signed on. It is reached:

- from the admin menu (`COADM01C`), option 3: the empty form, no message;
- from the user list (`COUSR00C`, `/admin/users`), `U` or `u` on a row: that user is fetched as by
  Enter and shown;
- by opening the address, which counts as coming from the admin menu.

Every arrival puts the cursor in the user id; the key that brought the user is not a key of the form.

## Keys

| Key | What it does |
|---|---|
| Enter | Fetch: reads the user whose id is in the field and shows the name, password (dark) and type, replacing whatever was typed there. Never saves. |
| F5 | Save: checks the five fields and rewrites the user whose id is in the field now. The form stays as it was sent. |
| F3 | Save and exit: does what F5 does, then returns to the screen the user came from (the user list or the admin menu), whatever the save did. A refusal is never seen. |
| F4 | Blanks the five fields and the message; nothing is read or written. |
| F12 | Returns to the admin menu; nothing is checked or written. |
| Every other key | The form as it came in with `Invalid key pressed. Please see below...`. |

The page has buttons for Enter, F3, F4, F5 and F12; the other keys are under "Other keys". A
function key pressed without a modifier posts the form.

## Fields and validation

All five fields can be typed into in every answer, the user id after a fetch as well; the password
is never shown. The only rule is that a field is not blank (empty or all spaces). Enter checks the
user id only; F5 and F3 check all five in the order of the table and report the first blank one,
with the cursor in it. Everything else is taken as typed: no upper-casing, no trimming, any
character as user type, not only the `A` and `U` the caption names.

| Field | Rule | Message |
|---|---|---|
| User id (`USRIDIN`, 8) | Not blank (Enter, F5, F3). | `User ID can NOT be empty...` |
| First name (`FNAME`, 20) | Not blank (F5, F3). | `First Name can NOT be empty...` |
| Last name (`LNAME`, 20) | Not blank (F5, F3). | `Last Name can NOT be empty...` |
| Password (`PASSWD`, 8) | Not blank (F5, F3). | `Password can NOT be empty...` |
| User type (`USRTYPE`, 1) | Not blank (F5, F3). | `User Type can NOT be empty...` |
| User id, on Enter | A user with this id exists; otherwise the four other fields are blanked. | `User ID NOT found...`; `Unable to lookup User...` when the file cannot be read |
| The fetch | Done. | `Press PF5 key to save your updates ...` (neutral) |
| The save | At least one of the four fields differs from the record as it is in the file now. | `Please modify to update ...` |
| The save | The user could not be read or rewritten; nothing is written. | `Unable to Update User...` |
| The save | Done. | `User <id> has been updated ...` (green; the id up to its first space) |

The program keeps nothing about the user it fetched: the id in the field when F5 is pressed names
the record saved, so an id typed over a fetched one saves the four values to that other user, and
an id not on file saves nothing. A change someone else made since the fetch is overwritten without
notice. The sign-on screen upper-cases what is typed, so a user whose password was saved here with
lower-case letters cannot sign on; a new type or password counts from the user's next sign-on.

## Reads and writes

One file, the user file `USRSEC` (80-byte records, copybook `CSUSR01Y`), by the full eight-character
id. Enter and an arrival from the list read one record. F5 and F3 read the record for update and
rewrite it in one unit of work: first name, last name, password (in clear) and type as received,
each padded on the right with spaces; the id and the last 23 bytes stay as read. No record is
added or deleted.

## Known differences from the original

Below, "the original" is the COBOL program and "the source" is its COBOL text.

- **The password in the page.** A terminal holds the fetched password in its dark field and sends
  it again with every key. The Java never puts a password into a page: it travels in the page's
  sealed state and the input holds a mark of nine underscores, which sent back unchanged means
  "untouched"; the field takes eight characters, so nothing typed can equal the mark.
- **Sessions.** The original keeps between two keys that its form has been shown and which
  program called it, with one terminal. The Java carries that in the page, so two tabs work on
  their own; a post that does not bring back a page of this form is an arrival and saves nothing.
- **Clear, PA1 and PA2.** On a terminal these keys send no field and get the invalid-key message
  on an empty form. A browser has no such keys; a request that names one gets the same answer.
- **Longer values and other characters.** A terminal cannot type past a field's end or send a
  character outside its code page. The page limits each input to the field's length; a request
  that carries more is cut to that length, and a character outside ISO 8859-1 arrives as `?`.
