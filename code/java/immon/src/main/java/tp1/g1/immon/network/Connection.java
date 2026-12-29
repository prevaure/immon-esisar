package tp1.g1.immon.network;

import tp1.g1.immon.core.Frame;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class Connection {

    private final Socket socket;
    private final InputStream inputStream;
    private final OutputStream outputStream;

    public Connection(Socket socket) throws IOException {
        this.socket = socket;
        inputStream = socket.getInputStream();
        outputStream = socket.getOutputStream();
    }

    public void send(Frame frame) throws IOException {
        if(frame == null) return;

        String binaryData = frame.toBinaryString();
        outputStream.write(binaryData.getBytes(StandardCharsets.US_ASCII));
        outputStream.flush();
    }

    public Frame receive() throws IOException {
        String raw = receiveRaw();
        return Frame.parseFrame(raw);
    }

    public String receiveRaw() throws IOException {
        try {
            StringBuilder rawBuffer = new StringBuilder();
            
            while (true) {
                int data = inputStream.read();
                if (data == -1) return null;
                
                rawBuffer.append((char) data);
                if (rawBuffer.toString().endsWith(Frame.SOF)) break;
                
                if (rawBuffer.length() > 1024) rawBuffer.delete(0, 512);
            }

            StringBuilder frameBuilder = new StringBuilder(Frame.SOF);
            
            frameBuilder.append(read(40));

            String lenPayloadStr = frameBuilder.substring(32, 48);
            int lenPayload = Integer.parseInt(lenPayloadStr, 2);
            frameBuilder.append(read(lenPayload + 9));
            
            return frameBuilder.toString();

        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            return null;
        }
    }

    private String read(int count) throws IOException {
        StringBuilder sb = new StringBuilder(count);
        for(int i = 0; i < count; i++) {
            int data = inputStream.read();
            if(data == -1) {
                throw new IOException("Flux interrompu avant la fin de la trame !");
            }
            sb.append((char) data);
        }
        return sb.toString();
    }

    public void close() {
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            System.err.println("Erreur lors de la fermeture de la socket : " + e.getMessage());
        }
    }

    public Socket getSocket() {
        return socket;
    }
}
