package tp1.g1.immon.core;

public class Frame {

    public static final String SOF = "01111110";
    public static final String EOF = "11111111";

    private final MessageType messageType;
    private final int idSource;
    private final int idDest;
    private final String payload;
    private char parity;
    private boolean isValidParity = true;

    public Frame(MessageType messageType, int idSource, int idDest, String bitsPayload) {
        this.messageType = messageType;
        this.idSource = idSource;
        this.idDest = idDest;
        this.payload = bitsPayload;

        String frameData = SOF +
                Utils.toBinaryString(messageType.getId(), 8) +
                Utils.toBinaryString(idSource, 8) +
                Utils.toBinaryString(idDest, 8) +
                Utils.toBinaryString(payload.length(), 16) +
                payload;
        parity = Utils.calculateParity(frameData);
    }

    // Utilisé par le parser lors de la réception
    private Frame(MessageType messageType, int idSource, int idDest, String payload, char parity, boolean isValidParity) {
        this.messageType = messageType;
        this.idSource = idSource;
        this.idDest = idDest;
        this.payload = payload;
        this.parity = parity;
        this.isValidParity = isValidParity;
    }

    public String toBinaryString() {
        return SOF +
                Utils.toBinaryString(messageType.getId(), 8) +
                Utils.toBinaryString(idSource, 8) +
                Utils.toBinaryString(idDest, 8) +
                Utils.toBinaryString(payload.length(), 16) +
                payload +
                parity +
                EOF;
    }

    public static Frame parseFrame(String rawFrame) {
        if(rawFrame == null || rawFrame.length() < 57) {
            return null;
        }
        if(!rawFrame.startsWith(SOF) || !rawFrame.endsWith(EOF)) {
            System.err.println("[ERR] SOF ou EOF manquant.");
            return null;
        }

        try {
            // Extraction des champs via substring
            int typeId = Integer.parseInt(rawFrame.substring(8, 16), 2);
            MessageType type = MessageType.fromId(typeId);

            int idSource = Integer.parseInt(rawFrame.substring(16, 24), 2);
            int idDest = Integer.parseInt(rawFrame.substring(24, 32), 2);
            int lenPayloadBits = Integer.parseInt(rawFrame.substring(32, 48), 2);

            String binaryPayload = rawFrame.substring(48, 48 + lenPayloadBits);
            char receivedParity = rawFrame.charAt(48 + lenPayloadBits);

            String dataToParity = rawFrame.substring(0, 48 + lenPayloadBits);
            char calculatedParity = Utils.calculateParity(dataToParity);

            boolean parityOk = true;
            if (receivedParity != calculatedParity) {
                System.err.println("[WARN] Erreur de parité détectée ! Trame potentiellement corrompue.");
                parityOk = false;
            }

            return new Frame(type, idSource, idDest, binaryPayload, receivedParity, parityOk);

        } catch (Exception e) {
            System.err.println("Erreur lors du parsing de la trame : " + e.getMessage());
            return null;
        }
    }

    public boolean isValidParity() {
        return isValidParity;
    }

    public MessageType getMessageType() {
        return messageType;
    }

    public int getIdSource() {
        return idSource;
    }

    public int getIdDest() {
        return idDest;
    }

    public String getPayload() {
        return payload;
    }

    public char getParity() {
        return parity;
    }
}
