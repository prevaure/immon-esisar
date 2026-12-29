package tp1.g1.immon.client;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;

public class ClientUI extends JFrame {
    private ClientApp app;
    private int clientId = -1;
    private JTextArea chatArea;
    private JTextField destServerField;
    private JTextField destClientField;
    private JTextField messageField;

    public ClientUI(String ip, int port) {
        setTitle("Client (Attente d'attribution d'ID...)");
        setSize(450, 400);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());

        chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        add(new JScrollPane(chatArea), BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new GridLayout(2, 1));

        JPanel sendPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        destServerField = new JTextField(3);
        destServerField.setToolTipText("ID Serveur (ex: 1)");
        destClientField = new JTextField(3);
        destClientField.setToolTipText("ID Client (ex: 1, 2, 3...)");

        sendPanel.add(new JLabel("Srv:"));
        sendPanel.add(destServerField);
        sendPanel.add(new JLabel("Cli:"));
        sendPanel.add(destClientField);

        messageField = new JTextField();
        JButton btnSend = new JButton("Envoyer");

        JPanel msgInputPanel = new JPanel(new BorderLayout());
        msgInputPanel.add(new JLabel(" Msg: "), BorderLayout.WEST);
        msgInputPanel.add(messageField, BorderLayout.CENTER);
        msgInputPanel.add(btnSend, BorderLayout.EAST);

        JPanel comboSendPanel = new JPanel(new GridLayout(1, 2));
        comboSendPanel.add(sendPanel);
        comboSendPanel.add(msgInputPanel);
        bottomPanel.add(comboSendPanel);

        JButton btnList = new JButton("Lister les clients joignables (ASK_CLIENTS)");
        bottomPanel.add(btnList);

        add(bottomPanel, BorderLayout.SOUTH);

        btnSend.addActionListener(e -> {
            try {
                int sDest = Integer.parseInt(destServerField.getText().trim());
                int cDest = Integer.parseInt(destClientField.getText().trim());
                String msg = messageField.getText();

                int globalDestId = tp1.g1.immon.core.Utils.encodeId(sDest, cDest);

                if (!msg.isEmpty()) {
                    app.sendMessage(globalDestId, msg);
                    messageField.setText("");
                }
            } catch (NumberFormatException ex) {
                displayError("ID Serveur ou Client invalide.");
            }
        });

        btnList.addActionListener(e -> app.askForClients());

        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent windowEvent) { stopClient(); }
        });

        try {
            app = new ClientApp(ip, port, this); // Appel SANS clientId
        } catch (IOException e) {
            displayError("Impossible de se connecter : " + e.getMessage());
        }
    }

    public void setId(int newId) {
        this.clientId = newId;
        setTitle("Client " + tp1.g1.immon.core.Utils.formatId(clientId));
        displayLog("Connecté ! ID attribué : " + tp1.g1.immon.core.Utils.formatId(clientId));
    }

    public int getClientId() { return clientId; }

    public void displayMessage(int sourceId, String text) {
        SwingUtilities.invokeLater(() -> chatArea.append(">>> [De " + tp1.g1.immon.core.Utils.formatId(sourceId) + "] : " + text + "\n"));
    }

    public void displayLog(String log) { SwingUtilities.invokeLater(() -> chatArea.append(" * " + log + "\n")); }
    public void displayError(String error) { SwingUtilities.invokeLater(() -> chatArea.append(" [ERREUR] " + error + "\n")); }
    public void stopClient() { if (app != null) app.close(); dispose(); }
}