# COCRDLIC: credit card list

The credit card list shows the cards on file, seven to a page, in the order of their card numbers,
optionally narrowed to one account or one card. From a row the user goes on to view or to update
that card; nothing can be changed here. It replaces the CICS program `COCRDLIC` (transaction `CCLI`)
and its map `CCRDLIA` of mapset `COCRDLI`.

## URL and access

`/cards`, for anyone: the original runs when started with no communication area and asks for no
sign-on, and so does the page. It is reached:

- from the main menu (`COMEN01C`), option 3;
- from the card view (`COCRDSLC`) and the card update (`COCRDUPC`), which return here;
- by opening the address. A signed-on user, an administrator included, arrives as from the main
  menu; with nobody signed on the program makes a communication area of its own.

Every arrival shows the first page with empty filters. Account and card numbers handed over by
the caller are not used as filters.

## Keys

| Key | What it does |
|---|---|
| Enter | With `S` in one row, transfers to the card view; with `U`, to the card update; both are handed the account and card number of the row as the page showed it, without a new read. Otherwise checks the filters and lists again, starting at the first card shown. |
| F3, F15 | Transfers to the main menu, whatever was typed, handing over the filters that were valid. |
| F7, F19 | The previous page. On the first page: the page again with `NO PREVIOUS PAGES TO DISPLAY`. |
| F8, F20 | The next page. On the last page: the page again, and from the second time on `NO MORE PAGES TO DISPLAY`. |
| Every other key | The same as Enter. The screen has no invalid-key message. |

Each of the three transfers makes the user a regular user, whoever signed on; an administrator
stays one while the list is only shown. The page has buttons for Enter, F3, F7 and F8. A function
key pressed without a modifier posts the form. The page number has one digit: after page 9 it
shows 1 again.

## Fields and validation

The two filters can always be typed into; a selection field only in a row that shows a card.
Values are taken as received: not padded, not moved to the right, not put in upper case. A filter
is shown again as received, a refused one in red. While a filter is refused no file is read: the
rows stay as they were and no row can be selected. A refused selection lists from the first card
of the file and keeps the page number. All messages are errors on the message line (`ERRMSG`);
the line above it shows `TYPE S FOR DETAIL, U TO UPDATE ANY RECORD` unless a filter is refused,
nothing was found, or a paging key had no page to go to.

| Field | Rule | Message |
|---|---|---|
| Account number (`ACCTSID`) | Optional; empty, spaces or zeros of any length are no filter. Otherwise eleven digits: a shorter number, letters, signs or spaces among the digits are refused. Only cards of that account are listed. | `ACCOUNT FILTER,IF SUPPLIED MUST BE A 11 DIGIT NUMBER` |
| Credit card number (`CARDSID`) | The same with sixteen digits; only that card is listed. When both filters are refused both are red and the account message shows. | `CARD ID FILTER,IF SUPPLIED MUST BE A 16 DIGIT NUMBER` |
| Both filters | A card must match every filter supplied. The search runs from the first card shown onward, so a card before it is not found. | `NO RECORDS FOUND FOR THIS SEARCH CONDITION.` |
| Selection (`CRDSEL1` to `CRDSEL7`) | `S` or `U`, upper case; a space or nothing is no selection. Any other character is refused and its row marked red. | `INVALID ACTION CODE` |
| Selection | One row only; every row with a code is marked red. | `PLEASE SELECT ONLY ONE RECORD TO VIEW OR UPDATE` |
| The list | The file ended on this page. | `NO MORE RECORDS TO SHOW` |
| The list | A read of the file answered anything but a record or the end of the file; the cards read so far are shown. Paging back into the start of the file ends here too (20 and 90). | `File Error: READ     on CARDDAT   returned RESP <nnnnnnnnn> ,RESP2 <nnnnnnnnn>` |

The cursor is in the account filter; in the card filter when only that is refused; in the first
refused selection of rows 2 to 7.

## Reads and writes

Browses the card file `CARDDAT` by card number, forward and backward, with a new browse for every page;
with an account filter it still reads every card. A full page is followed by one more read, not
filtered, to learn whether a next page exists. It writes nothing.

## Known differences from the original

Below, "the original" is the COBOL program and "the source" is its COBOL text.

- **Sessions.** The original keeps its list position with one terminal. The Java carries it in
  the page, sealed, so two tabs each page and select on their own; a post that does not bring
  back a page of this screen is an arrival and shows the first page.
- **A list that cannot be read at all.** With an empty card file, a start key after the last
  card or a file that cannot be opened, the original starts no browse, does not check for that,
  and its task ends abnormally before a screen is sent, keeping no communication area. So there
  is no page of the original's to show, and a web request still needs a response. The Java shows
  the list as the original had prepared it, with no rows and the message of the read that failed
  (responses 16 and 34 reading forward, 16 and 41 reading backward, 19 and 60 for a file that
  cannot be opened; F7 that leads to the first page does not replace that message), and ends the
  session with that page; the next request goes to the sign-on screen. The card list itself
  needs no sign-on, so asking for it again shows it as to a user who never signed on.
- **Clear, PA1 and PA2.** On a terminal these keys send no field and are answered as Enter with
  no filter and no selection. A browser has no such keys; a request that names one gets the same
  answer.
- **Longer values.** A terminal cannot type past a field's end. The page limits each input to
  the field's length, and a request that carries more is cut to that length.
