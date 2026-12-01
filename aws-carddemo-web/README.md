# CardDemo online screens in Java

The seventeen online (CICS) screens of AWS CardDemo, rewritten in Java as a Spring
web application. Each screen keeps its original layout, fields, keys and messages.
How Imogen modernized this application is described at
[how.mechanical-orchard.com](https://how.mechanical-orchard.com/).

Each page is modeled on the original's screen: fixed-length fields, function keys,
and one handler per screen that branches on the key pressed. The screens are
compared with the original key by key, and this model makes the comparison exact.

The screens also keep the original's rules as they are, including ones a business
may want to tighten, such as who may open a screen or how a password is stored.
Each screen's notes state its rules, and changing one is a change of requirement,
made in the way described for the interest job at
[how.mechanical-orchard.com](https://how.mechanical-orchard.com/).

> [!TIP]
> **Next: a web design rethought for the browser.** The tests that prove the screens
> equivalent stay in place and guide that redesign, as they guided the redesign of
> the batch Java.

## Screens

| Screen | COBOL program and notes | Java package |
|---|---|---|
| Sign-on | [COSGN00C](../docs/programs/COSGN00C/README.md) | `signon` |
| Main menu | [COMEN01C](../docs/programs/COMEN01C/README.md) | `mainmenu` |
| Admin menu | [COADM01C](../docs/programs/COADM01C/README.md) | `adminmenu` |
| Account view | [COACTVWC](../docs/programs/COACTVWC/README.md) | `accountview` |
| Account update | [COACTUPC](../docs/programs/COACTUPC/README.md) | `accountupdate` |
| Card list | [COCRDLIC](../docs/programs/COCRDLIC/README.md) | `cardlist` |
| Card detail | [COCRDSLC](../docs/programs/COCRDSLC/README.md) | `cardview` |
| Card update | [COCRDUPC](../docs/programs/COCRDUPC/README.md) | `cardupdate` |
| Transaction list | [COTRN00C](../docs/programs/COTRN00C/README.md) | `transactionlist` |
| Transaction view | [COTRN01C](../docs/programs/COTRN01C/README.md) | `transactionview` |
| Transaction add | [COTRN02C](../docs/programs/COTRN02C/README.md) | `transactionadd` |
| Bill payment | [COBIL00C](../docs/programs/COBIL00C/README.md) | `billpayment` |
| Transaction reports | [CORPT00C](../docs/programs/CORPT00C/README.md) | `reportrequest` |
| User list | [COUSR00C](../docs/programs/COUSR00C/README.md) | `userlist` |
| User add | [COUSR01C](../docs/programs/COUSR01C/README.md) | `useradd` |
| User update | [COUSR02C](../docs/programs/COUSR02C/README.md) | `userupdate` |
| User delete | [COUSR03C](../docs/programs/COUSR03C/README.md) | `userdelete` |

## Where to look

- **A screen's logic:** `src/main/java/carddemo/web/<screen>/`.
- **A screen's page:** `src/main/resources/templates/<screen>.html`.
- **A screen's tests:** `src/test/java/carddemo/screens/<program>/`. Most of them
  send the same keystrokes to the oracle and to the Java page, then compare what
  each shows and what each writes to the files. The oracle is AWS's COBOL source
  for the screens, compiled with a COBOL compiler that runs off the mainframe and
  started beside the Java for each test class. The tests in `<Program>WebTest`
  send requests to the Java page alone, for what a browser can send and a terminal
  cannot.
- **Tests across several screens:** `src/test/java/carddemo/journeys/`.
- **Tests of the code the screens share:** `src/test/java/carddemo/web/`.
- **How the two sides are run and compared:** `src/test/java/carddemo/harness/`.
- **Notes per screen:** [`../docs/programs/<PROGRAM>/`](../docs/programs/).

## Settings

The application's settings are listed with their defaults in
`src/main/resources/application.yml`. One of them changes how the screens behave:
`carddemo.numeric.invalid-digit`. With the value `program-check`, a `.`, `,`, `$`,
`+` or `*` in a number that a screen compares before it has checked it for digits
ends the request abnormally, as the original does when compiled one way; by default
the screen goes on to its check for digits, as it does when compiled the other way.

## The screens' data: from VSAM files to SQLite

On the mainframe, the screens keep their data in six VSAM key-sequenced files: files
of fixed-length records, each record found by a key at its start, read either by key
or in key order. The Java keeps the same six files, record for record, each in one
SQLite database file in the data directory:

| File | Holds | Record length | Key length | Copybook |
|---|---|---|---|---|
| `usrsec.sqlite` | users | 80 | 8 | `CSUSR01Y` |
| `acctdat.sqlite` | accounts | 300 | 11 | `CVACT01Y` |
| `carddat.sqlite` | cards | 150 | 16 | `CVACT02Y` |
| `ccxref.sqlite` | card to customer and account cross-reference | 50 | 16 | `CVACT03Y` |
| `custdat.sqlite` | customers | 500 | 9 | `CVCUS01Y` |
| `transact.sqlite` | transactions | 350 | 16 | `CVTRA05Y` |

SQLite takes the place of VSAM. Mechanical Orchard's data libraries store each VSAM
file in SQLite and give the Java the same file requests that VSAM gives the COBOL
programs. Each record is kept whole, as the
fixed-length bytes laid out by its copybook, not split into columns. Because the
record keeps its bytes, every file request the screens make behaves as it does on
the mainframe: reading by key, browsing forwards and backwards from a key, reading a
record for update and rewriting it, and the file statuses the screens turn into
messages. When a record is read, the file's record class gives the screen its
fields.

The data directory is set by `carddemo.data.dir` and is `target/data` when nothing
is given. Each file is opened for one request and closed again, so the files can be
replaced while the application runs. Nothing else is kept on the server between
requests except the session, which holds only who is signed on.

### Loading AWS's sample data

Started with `--carddemo.sample-data.load=true`, the application replaces each of
the six files with AWS's own sample data, the files under `app/data/EBCDIC` in AWS's CardDemo
source, kept in this module under `src/main/resources/sample-data`. For each file,
the loader:

1. reads the sample file as fixed-length records;
2. translates each record from EBCDIC (code page 037) to ISO-8859-1;
3. sorts the records by key;
4. deletes the file if it exists, defines it again with its key, and writes the
   records.

Translating the characters is enough to translate the records, because every field
in these six files is character or zoned-decimal data: a zoned-decimal number is
stored one digit per character, with its sign in the last digit, so it translates
with the characters. None of the six copybooks declares a binary or packed-decimal
field, which a character translation would corrupt.

Without `carddemo.sample-data.load=true`, the files are left as they are, so changes
made through the screens are kept from one start to the next.
