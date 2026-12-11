package com.egen.lis.util;

public class Codes {

    public static final char C_NT = 0x30;  //New request.
    public static final char C_AT = 0x31;  //Test addition, re-run.
    public static final char C_NR = 0x32;  //No request.
    public static final char C_SD = 0x33;  //Sample deletion.
    
    
    public static final char C_MSG_HEAD = 0x48;  //MESSAGE TYPE HEAD(H).
    public static final char C_MSG_PATIENT = 0x50;  //MESSAGE TYPE PATIENT(P).
    public static final char C_MSG_ORDER = 0x4F;  //MESSAGE TYPE ORDER(O).
    public static final char C_MSG_QUERY = 0x4C;  //MESSAGE TYPE TERMINATION(L).
    public static final char C_MSG_TERMINATION = 0x4C;  //MESSAGE TYPE TERMINATION(L).

    public static final char C_BS = 0x5C;  //Backward Slash(\).
    public static final char C_BAR = 0x7C;  //Separator Bar(|).
    public static final char C_PIE = 0x5E;  //Symbol(^).
    public static final char C_AND = 0x26;  //AND Symbol(&).
    public static final char C_SPACE = 0x20;  //Space of Transmission Text.
    public static final char C_STX = 0x02;  //Start of Transmission Text.
    public static final char C_0 = 0x00;  //0 Character.
    public static final char C_ACK = 0x06;  //ACKnowlege.
    public static final char C_NAK = 0x21;  //Negative AcKnowlege
    public static final char C_ETX = 0x03; // End of Transmission Text.
    public static final char C_ETB = 0x17; // End of Transmission Block.
    public static final char C_FS = 0x1C; // Data field.
    public static final char C_CR = 0xD; // ASCII character for carriage return.
    public static final char C_LF = 0xA; // ASCII character for line feed.
    public static final byte SOH = 0x1;//Start Of Header
    public static final byte EOT = 0x4; //End Of Transmission
    public static final byte ACK = 0x06; //ACKnowlege
    public static final byte NAK = 0x21; //Negative AcKnowlege
    public static final byte STX = 0x02;  //Start of Transmission Text.
    public static final byte ETX = 0x03; // End of Transmission Text.
    public static final byte ETB = 0x17; // End of Transmission Block.
    public static final byte ENQ = 0x5; // For Enquary
    public static final byte FS = 0x1C; // Data field.
    public static final byte CR = 0xD; // ASCII character for carriage return.
    public static final byte LF = 0xA; // ASCII character for line feed.
    
    // ---- HL7 (FC-200 host interface) ----
    public static final byte SB = 0x0B; // MLLP Start Block (VT).
    public static final byte EB = 0x1C;
    public static final char C_SB = 0x0B; // MLLP Start Block (VT).
    public static final String MSG_QRY_QUERY = "QRY^Q02";
    public static final String MSG_QCK_QUERY_ACK = "QCK^Q02";
    public static final String MSG_DSR_DISPLAY_RESPONSE = "DSR^Q03";
    public static final String MSG_ACK_QUERY = "ACK^Q03";
    public static final String MSG_ORU_RESULT = "ORU^R01";
    public static final String MSG_ACK_RESULT = "ACK^R01";
    
    
    // added fields for Labaid.
    public final byte ANY = 0x3E;
    public final byte MOR = 0x3E;
    public final byte REP = 0x3F;
    public final byte SUS = 0x40;
    public final byte REC = 0x41;
    
    
    
 // HL7 / MLLP block checker: returns a log text for the three framing bytes, or null for normal data
    public static String checkCode(int code) {
        if (code == STX) {
            return "Received STX";
        } else if (code == ACK) {
            return "Received ACK";
        } else if (code == ENQ) {
            return "Received ENQ";
        } else if (code == EOT) {
            return "Received EOT";
        } else if (code == ETX) {
            return "Received ETX";
        } else if (code == NAK) {
            return "Received NAK";
        } else if (code == LF) {
            return "Received LF";
        } else if (code == ETB) {
            return "Received ETB";
        }
        return null;
    }
    
    public static String filledUp(char charName, int times) {
        StringBuilder total = new StringBuilder();
        for (int i = 0; i < times; i++) {
            total.append(charName);
        }

        return total.toString();
    }
    
    
    
}
