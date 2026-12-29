package tp1.g1.immon.client;

import tp1.g1.immon.core.Frame;
import tp1.g1.immon.core.LZ78;
import tp1.g1.immon.core.MessageType;
import tp1.g1.immon.core.Utils;
import tp1.g1.immon.network.Connection;

import java.io.IOException;
import java.net.Socket;

public class ClientApp {

    private final int myClientId;
    private final Connection connection;
    private final ClientUI ui;

    public ClientApp(String ip, int port, ClientUI ui) throws IOException {
        this.ui = ui;
        Socket socket = new Socket(ip, port);
        this.connection = new Connection(socket);

        Frame reqFrame = new Frame(MessageType.IS_ALIVE, 0, 0, Utils.textToBits("REQ_ID"));
        this.connection.send(reqFrame);

        Frame respFrame = connection.receive();
        String respPayload = Utils.bitsToText(respFrame != null ? respFrame.getPayload() : "");
        if (respFrame != null && respPayload.startsWith("ID:")) {
            this.myClientId = Integer.parseInt(respPayload.substring(3));
            ui.setId(this.myClientId); // On met à jour l'interface
        } else {
            throw new IOException("Connexion refusée (Serveur plein ?)");
        }

        new Thread(this::listenToServer).start();
    }

    public void sendMessage(int destId, String text) {
        try {
            String compressed = LZ78.compress(text);
            Frame frame = new Frame(MessageType.SEND_MESSAGE, myClientId, destId, compressed);
            connection.send(frame);
        } catch (IOException e) {
            ui.displayError("Erreur d'envoi : " + e.getMessage());
        }
    }

    public void askForClients() {
        try {
            Frame frame = new Frame(MessageType.ASK_CLIENTS, myClientId, 0, "");
            connection.send(frame);
            ui.displayLog("Requête ASK_CLIENTS envoyée...");
        } catch (IOException e) {
            ui.displayError("Erreur d'envoi : " + e.getMessage());
        }
    }

    private void listenToServer() {
        try {
            while (true) {
                Frame frame = connection.receive();
                if (frame == null) continue;

                if (!frame.isValidParity()) {
                    ui.displayError("Attention : Risque de corruption de données (Erreur de parité détectée).");
                }

                switch (frame.getMessageType()) {
                    case DISTRIBUTE_MSG:
                        String text = LZ78.decompress(frame.getPayload());
                        ui.displayMessage(frame.getIdSource(), text);
                        break;
                    case ASK_ALIVE:
                        connection.send(new Frame(MessageType.IS_ALIVE, myClientId, frame.getIdSource(), ""));
                        break;
                    case UNKNOWN_DST:
                        ui.displayError("Destinataire inconnu ou injoignable.");
                        break;
                    case MSG_ACK:
                        String textAck = LZ78.decompress(frame.getPayload());
                        ui.displayLog("Moi -> " + tp1.g1.immon.core.Utils.formatId(frame.getIdSource()) + " : " + textAck);
                        break;
                    default:
                        break;
                }
            }
        } catch (IOException e) {
            ui.displayError("Déconnecté du serveur.");
        }
    }

    public void close() {
        connection.close();
    }

}
