       IDENTIFICATION DIVISION.
       PROGRAM-ID. COLDKEY.
      * Test scaffolding, not part of CardDemo. Stands for the clear
      * screen of a terminal on which a transaction id has been typed:
      * it shows that id and ends by naming it as the next transaction
      * with no communication area, so the key pressed next starts
      * that transaction exactly as the key pressed on a clear screen
      * would.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01  WS-PARM                PIC X(60) VALUE SPACES.
       01  WS-PARM-LEN            PIC S9(4) COMP VALUE 0.
       01  WS-TRANSID             PIC X(4)  VALUE SPACES.
       PROCEDURE DIVISION.
           EXEC CICS ASSIGN
                INITPARM(WS-PARM)
                INITPARMLEN(WS-PARM-LEN)
           END-EXEC
           MOVE WS-PARM(1:4) TO WS-TRANSID
           EXEC CICS SEND TEXT
                FROM(WS-TRANSID)
                LENGTH(4)
                ERASE
                FREEKB
           END-EXEC
           EXEC CICS RETURN
                TRANSID(WS-TRANSID)
           END-EXEC.
