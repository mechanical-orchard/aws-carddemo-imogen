# COACTVWC: account view

Account View shows one account and the customer it belongs to. The user types an account number and
presses Enter; the program looks the account up and fills the screen, or says why it cannot. Nothing
can be changed here. It replaces the CICS program `COACTVWC` (transaction `CAVW`) and its map
`CACTVWA` of mapset `COACTVW`.

## URL and access

`/accounts/view`, for anyone: the original runs when started with no communication area and asks
for no sign-on, and so does the page. It is reached:

- from the main menu (`COMEN01C`), option 1;
- by opening the address. A signed-on user, an administrator included, arrives as from the main
  menu; with nobody signed on the program makes a communication area of its own.

Every arrival shows the empty screen with `Enter or update id of account to display` on the
information line and the cursor in the account number. No file is read, whatever account number
was handed over.

## Keys

| Key | What it does |
|---|---|
| Enter | Checks the account number and shows the account and its customer, or the screen again with a message. |
| F3, F15 | Transfers to the program that transferred here, or to the main menu when there was none; in practice always the main menu. The account number in the field is not looked at. The user goes on as a regular user, whoever signed on, and with nobody signed on as a regular user without a user id. The menu is handed the account number of the last Enter when it was a valid number, and the customer and card of the cross-reference read last. |
| F1, F2, F4 to F14, F16 to F24 | The same as Enter. The screen has no invalid-key message. |

The page has buttons for Enter and F3. A function key pressed without a modifier posts the form.

## Fields and validation

`ACCTSID`, the account number, is the only field that can be typed into: eleven characters, never
protected, always with the cursor. It is taken as received: not padded, not moved to the right,
not put in upper case. A refused value is shown again as received and marked in red. Between two
keys the program keeps no account: each Enter looks up the number that comes back with the page
and reads the files again, so Enter on an untouched page repeats the last answer. Every message is
an error on the message line (`ERRMSG`) and lasts one answer.

| Field | Rule | Message |
|---|---|---|
| Account number | Must be supplied. Empty, spaces or a lone `*` are no number; the field then shows a red `*`. | `No input received` |
| Account number | Eleven digits, not all zero. A shorter number (`1`, `35`), letters, signs, marks and spaces among the digits are refused. | `Account Filter must  be a non-zero 11 digit number` |
| Account number | Must have a card cross-reference. The field is marked and nothing else is read. | `Account:<number> not found in Cross ref file.  Resp:000000013  Reas:0000` |
| Account number | Must be in the account file. The field is marked; the customer is still read. | `Account:<number> not found in Acct Master file.Resp:000000013  Reas:0000` |
| Customer of the cross-reference | Must be in the customer file. The field is not marked, the account is shown, and a message of the account read stays. | `CustId:<number> not found in customer master.Resp: 000000013  REAS:0000000` |
| Any of the three reads | Any other response of the file. The cross-reference and the account mark the field; the customer does not, and its message replaces one of the account read. | `File Error: READ     on <file> returned RESP <nnnnnnnnn> ,RESP2 <nnnnnnnnn>` |

An account with more than one card cannot be viewed: the read of its cross-reference answers
that the key is not unique, which the program treats as a file error (`File Error: READ     on
CXACAIX   returned RESP 000000015 ,RESP2 000000140`).

All other fields are protected and filled only from what this request read: ten of the account
(status, three dates, group, and five amounts edited `+ZZZ,ZZZ,ZZZ.99`, which drops the tenth
integer digit of the stored amount) and eighteen of the customer. The social security number is
shown in full as `nnn-nn-nnnn`; the ZIP code is cut to five characters and the phone numbers to
thirteen; the field captioned City shows the third address line. When the account could not be
read but the customer was, the customer is shown beside blank account fields and zero amounts.

## Reads and writes

Reads, in this order: the card cross-reference of the account (`CCXREF` through its alternate
index `CXACAIX`), the account (`ACCTDAT`) and the customer the cross-reference names (`CUSTDAT`).
It writes nothing.

## Known differences from the original

Below, "the original" is the COBOL program and "the source" is its COBOL text.

- **Sessions.** The original keeps its communication area with one terminal. The Java carries it
  in the page, sealed, so two tabs each keep their own conversation; a post that does not bring
  back a page of this screen is an arrival and shows the empty screen.
- **Account fields without an account.** When only the customer was read, the original fills the
  account fields from a record area nothing was read into, whose content the source does not
  define. The Java shows them blank, with amounts of zero.
- **The ends without a screen.** An account whose stored amounts are not numbers ends the original
  task in its abend routine, which sends its abend data to the terminal and abends with code 9999; a
  communication area in an unknown state gets the text `UNEXPECTED DATA SCENARIO`. The Java shows
  the same data or text on a page with nothing to send back; there is no task to abend, and nobody
  is signed off.
- **Clear, PA1 and PA2.** On a terminal these keys send no field and are answered as an account
  number not supplied. A browser has no such keys; a request that names one gets the same answer,
  whatever else it carries, and a key the application does not know is an Enter.
- **Longer and shorter values.** The map asks the terminal to refuse a partly filled field
  (`MUSTFILL`), and a terminal cannot type past the field's end. The page limits the input to
  eleven characters and checks nothing else: a short value gets the program's own message, and a
  request that carries more than eleven characters is cut to the first eleven.
