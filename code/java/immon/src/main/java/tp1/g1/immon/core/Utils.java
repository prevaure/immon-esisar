package tp1.g1.immon.core;

public class Utils {

    public static String toBinaryString(int value, int length) {
        String binary = Integer.toBinaryString(value);
        StringBuilder sb = new StringBuilder();

        while(sb.length() + binary.length() < length) {
            sb.append('0');
        }

        sb.append(binary);
        return sb.length() > length ? sb.substring(sb.length() - length) : sb.toString();
    }

    public static char calculateParity(String frameData) {
        int count = 0;
        for (char c : frameData.toCharArray()) {
            if (c == '1') {
                count++;
            }
        }
        return (count % 2 == 0) ? '0' : '1';
    }

    public static int encodeId(int serverId, int clientId) {
        return (serverId << 3) | (clientId & 7);
    }

    public static int extractServerId(int combinedId) {
        return combinedId >> 3;
    }

    public static int extractClientId(int combinedId) {
        return combinedId & 7;
    }

    public static boolean isClient(int id) {
        return extractClientId(id) != 0;
    }

    public static String formatId(int id) {
        if (id == 255) return "BROADCAST";
        int sId = extractServerId(id);
        int cId = extractClientId(id);
        if (isClient(id)) return "S" + sId + ":C" + cId;
        return "S" + sId;
    }

    public static String textToBits(String text) {
        if (text == null) return "";
        StringBuilder sb = new StringBuilder();
        for (char c : text.toCharArray()) {
            sb.append(toBinaryString(c, 8));
        }
        return sb.toString();
    }

    public static String bitsToText(String bits) {
        if (bits == null || bits.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i + 8 <= bits.length(); i += 8) {
            String byteStr = bits.substring(i, i + 8);
            try {
                sb.append((char) Integer.parseInt(byteStr, 2));
            } catch (NumberFormatException ignored) {}
        }
        return sb.toString();
    }
}
