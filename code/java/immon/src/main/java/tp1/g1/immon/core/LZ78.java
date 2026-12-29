package tp1.g1.immon.core;

import java.util.ArrayList;

public class LZ78 {

    public static String compress(String text) {
        if(text == null || text.isEmpty()) {
            return "";
        }

        ArrayList<String> dict = new ArrayList<>();
        dict.add("");

        StringBuilder sb = new StringBuilder();

        String current = "";
        for(char c : text.toCharArray()) {
            String combined = current + c;
            if(dict.contains(combined)) {
                current = combined;
            } else {
                int i = dict.indexOf(current);

                dict.add(combined);

                sb.append(Utils.toBinaryString(i,16));
                sb.append(Utils.toBinaryString(c,8));

                current = "";
            }
        }

        if(!current.isEmpty()) {
            int i = dict.indexOf(current);
            sb.append(Utils.toBinaryString(i, 16));
            sb.append(Utils.toBinaryString(0,8));
        }

        return sb.toString();
    }

    public static String decompress(String binaryData) {
        if (binaryData == null || binaryData.isEmpty()) {
            return "";
        }

        ArrayList<String> dictionary = new ArrayList<>();
        dictionary.add("");

        StringBuilder textOutput = new StringBuilder();

        for (int i = 0; i < binaryData.length(); i += 24) {
            if (i + 24 > binaryData.length()) break;

            String indexBinary = binaryData.substring(i, i + 16);
            String charBinary = binaryData.substring(i + 16, i + 24);

            int index = Integer.parseInt(indexBinary, 2);
            char c = (char) Integer.parseInt(charBinary, 2);

            String word = dictionary.get(index);
            if (c != 0) {
                word += c;
            }

            dictionary.add(word);
            textOutput.append(word);
        }

        return textOutput.toString();
    }

}
