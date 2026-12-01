# COSGN00C: sign-on

The sign-on screen is where every session of the application begins. The user types a user id and a
password; the program looks the user up in the user file and transfers an administrator to the
administration menu and everybody else to the main menu. It replaces the CICS program `COSGN00C`
(transaction `CC00`) and its map `COSGN0A` of mapset `COSGN00`.

## URL and access

`/signon`, open to anyone; `/` redirects to it. It is reached:

- by opening the address: the empty screen, cursor on the user id, no message. Whatever the request
  carries is ignored, as the original ignores key and input when started without a communication
  area. A signed-on user who opens it stays signed on until a sign-on or F3.
- from F3 on the main menu (`COMEN01C`) or the administration menu (`COADM01C`), or from either menu
  asked for without a sign-on: the same empty screen, and the session ends.
- from any other screen that needs a sign-on (users, transactions, bill payment, reports) asked for
  without one. The original programs transfer here with their communication area, so the sign-on
  program answers the key they were started with, with nothing received: Enter (or opening the
  address) gives `Please enter User ID ...`, F3 the sign-off text, any other key the invalid-key
  message.

After a sign-on the user is on `/admin` (stored user type `A`) or `/menu` (any other type), with the
user id in upper case and the type as stored. The program never returns to a caller.

## Keys

| Key | What it does |
|---|---|
| Enter | Checks the two fields and signs the user on, or shows the screen again with a message. |
| F3 | Ends the session and shows the plain text `Thank you for using CardDemo application...`; no screen follows. |
| F1, F2, F4 to F24, Clear, PA1, PA2 | Nothing is read: the screen is shown with both fields as on the first screen and `Invalid key pressed. Please see below...`. |

The page has buttons for Enter and F3. A function key pressed without a modifier posts the form.

## Fields and validation

Both fields take eight characters, are never protected, and accept any character; a longer value is
cut, a shorter one is padded on the right with spaces, and a leading space counts. The checks run in
this order and the first that fails ends the Enter. Every message is an error on the message line;
no field is marked in error.

| Field | Rule | Message | Cursor |
|---|---|---|---|
| User ID (`USERID`) | Not empty and not all spaces. | `Please enter User ID ...` | User ID |
| Password (`PASSWD`) | Not empty and not all spaces. Not checked when the user id is refused; the user file is not read. | `Please enter Password ...` | Password |
| User ID | The user id, with a to z turned to upper case, is the key of a record in the user file. | `User not found. Try again ...` | User ID |
| User ID | The read of the user file ends normally or with "not found". | `Unable to verify the User ...` | User ID |
| Password | The password, with a to z turned to upper case, equals the stored password exactly. A stored password or user id with a lower-case letter can therefore never be matched. | `Wrong Password. Try again ...` | Password |

Only a to z are changed; every other character, accented letters included, is compared as typed.
After a refusal the user id is shown as it was typed. The password is never displayed. The field
still holds something nobody sees, as the dark terminal field does: eight underscores (the map's
`INITIAL`) on the first screen, after an invalid key and after an emptied password; otherwise the
password of the last Enter. An Enter with the field untouched delivers that content again, so the
underscores untouched give `Wrong Password. Try again ...` (or sign on a user whose password is eight
underscores), not `Please enter Password ...`. There is no count of failed attempts.

The header shows the transaction, program, date (`MM/DD/YY`), time (`HH:MM:SS`) and, on this screen
only, the application id and system id of the region (`carddemo.system.applid`,
`carddemo.system.sysid`).

## Reads and writes

One read of the user file `USRSEC` by the full eight-character key, record layout `CSUSR01Y`
(password and user type are used). Nothing is written.

## Known differences from the original

Below, "the original" is the COBOL program and "the source" is its COBOL text.

- **The hidden password field.** On a terminal the dark field really holds the eight characters and
  sends them back. A web page would expose them in its source, so the Java never writes a password
  into a page: the input carries a fixed mark of nine underscores, and what the field holds travels
  in the page's sealed state. A field that comes back with the mark was not touched, one that comes
  back empty was erased, anything else was typed. What the program receives is the same.
- **Sessions.** The original keeps the signed-on user in the communication area of one terminal.
  The Java keeps it in the HTTP session: a sign-on ends any earlier session and starts one under a
  new session id; F3 and the menus' F3 end it.
- **The alarm.** The map sounds the terminal's alarm with every screen (`CTRL=ALARM`); the page
  makes no sound. The unnamed dark tab stop beside the password is not on the page: it reaches no
  program field.
- **Letters outside a to z, square brackets and the circumflex.** The Java follows the source
  (`PROCESS-ENTER-KEY`, `FUNCTION UPPER-CASE`; `READ-USER-SEC-FILE`): a letter outside a to z stays
  as typed, and the two brackets and the circumflex are data like any other punctuation mark, in the
  user id and in the password. Tests of the Java alone check this.
