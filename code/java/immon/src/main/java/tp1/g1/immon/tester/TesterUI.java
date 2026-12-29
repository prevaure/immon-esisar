package tp1.g1.immon.tester;

import tp1.g1.immon.core.Frame;
import tp1.g1.immon.core.MessageType;
import tp1.g1.immon.core.Utils;
import tp1.g1.immon.network.Connection;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class TesterUI extends JFrame {

    private JTextField ipField;
    private JTextField portField;
    private JTextField myIdField;
    private JCheckBox autoRespondCheck;
    private JButton connectBtn;
    private JButton listenBtn;
    private JButton stopBtn;
    private JLabel statusLabel;
    private JCheckBox filterKeepAlive;

    private JComboBox<MessageType> typeCombo;
    private JTextField srcField;
    private JTextField dstField;
    private JTextArea payloadArea;
    private JButton sendBtn;

    private JTextArea logArea;
    private Connection currentConnection;
    private ServerSocket serverSocket;
    private boolean isRunning = false;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            TesterUI ui = new TesterUI();
            ui.setVisible(true);
        });
    }

    public TesterUI() {
        setTitle("IMMON - Outil de Test Protocolaire");
        setSize(1000, 750);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        // --- Panel Connexion ---
        JPanel connPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        connPanel.setBorder(new TitledBorder("Connexion / Identité"));
        
        ipField = new JTextField("127.0.0.1", 10);
        portField = new JTextField("8081", 5);
        myIdField = new JTextField("9", 3);
        autoRespondCheck = new JCheckBox("Auto-Discovery/Alive", true);
        connectBtn = new JButton("Se connecter");
        listenBtn = new JButton("Ecouter (Mode Srv)");
        stopBtn = new JButton("Arrêter");
        stopBtn.setEnabled(false);
        stopBtn.setBackground(new Color(255, 200, 200));

        statusLabel = new JLabel("Déconnecté");
        statusLabel.setForeground(Color.RED);
        filterKeepAlive = new JCheckBox("Filtrer Keep-Alive", true);

        connPanel.add(new JLabel("IP:"));
        connPanel.add(ipField);
        connPanel.add(new JLabel("Port:"));
        connPanel.add(portField);
        connPanel.add(new JLabel("ID Srv:"));
        connPanel.add(myIdField);
        connPanel.add(autoRespondCheck);
        connPanel.add(connectBtn);
        connPanel.add(listenBtn);
        connPanel.add(stopBtn);
        connPanel.add(statusLabel);
        connPanel.add(filterKeepAlive);

        // --- Panel Envoi ---
        JPanel sendPanel = new JPanel(new GridBagLayout());
        sendPanel.setBorder(new TitledBorder("Injecteur de Trames"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        sendPanel.add(new JLabel("Type:"), gbc);
        gbc.gridx = 1;
        typeCombo = new JComboBox<>(MessageType.values());
        sendPanel.add(typeCombo, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        sendPanel.add(new JLabel("Source ID (8 bits):"), gbc);
        gbc.gridx = 1;
        srcField = new JTextField("0");
        sendPanel.add(srcField, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        sendPanel.add(new JLabel("Dest ID (8 bits):"), gbc);
        gbc.gridx = 1;
        dstField = new JTextField("255");
        sendPanel.add(dstField, gbc);

        gbc.gridx = 0; gbc.gridy = 3;
        sendPanel.add(new JLabel("Payload:"), gbc);
        gbc.gridx = 1;
        payloadArea = new JTextArea(3, 20);
        payloadArea.setLineWrap(true);
        sendPanel.add(new JScrollPane(payloadArea), gbc);

        gbc.gridx = 1; gbc.gridy = 4;
        JButton decompressBtn = new JButton("Décompresser LZ78");
        sendPanel.add(decompressBtn, gbc);

        // Payloads prédéfinis
        JPanel quickPayloadPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        quickPayloadPanel.setBorder(new TitledBorder("Payloads Rapides"));
        String[][] quickPayloads = {
                {"Discovery", "HELLO"},
                {"Req ID", "REQ_ID"},
                {"Ping", "PING"},
                {"Pong", "PONG"},
                {"Full", "FULL"}
        };
        for (String[] qp : quickPayloads) {
            JButton btn = new JButton(qp[0]);
            btn.addActionListener(e -> payloadArea.setText(qp[1]));
            quickPayloadPanel.add(btn);
        }
        gbc.gridx = 0; gbc.gridy = 5; gbc.gridwidth = 2;
        sendPanel.add(quickPayloadPanel, gbc);

        gbc.gridx = 0; gbc.gridy = 6; gbc.gridwidth = 1;
        sendBtn = new JButton("ENVOYER LA TRAME");
        sendBtn.setEnabled(false);
        sendPanel.add(sendBtn, gbc);

        gbc.gridx = 1;
        JButton sendErrorBtn = new JButton("ENVOYER TRAME ERRonée");
        sendErrorBtn.setEnabled(false);
        sendErrorBtn.setBackground(new Color(255, 150, 150));
        sendPanel.add(sendErrorBtn, gbc);

        decompressBtn.addActionListener(e -> {
            try {
                String decompressed = tp1.g1.immon.core.LZ78.decompress(payloadArea.getText());
                payloadArea.setText(decompressed);
                log("Décompression LZ78 réussie.", false);
            } catch (Exception ex) {
                log("Erreur décompression: " + ex.getMessage(), true);
            }
        });

        // --- Panel Log ---
        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setBackground(new Color(20, 20, 20));
        logArea.setForeground(new Color(0, 255, 100));
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane logScroll = new JScrollPane(logArea);
        logScroll.setBorder(new TitledBorder("Historique des échanges"));

        // Assemblage
        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.add(connPanel, BorderLayout.NORTH);
        leftPanel.add(sendPanel, BorderLayout.CENTER);

        add(leftPanel, BorderLayout.WEST);
        add(logScroll, BorderLayout.CENTER);

        // Actions
        connectBtn.addActionListener(e -> startClient());
        listenBtn.addActionListener(e -> startServer());
        stopBtn.addActionListener(e -> stopSession());
        sendBtn.addActionListener(e -> sendFrame(false));
        sendErrorBtn.addActionListener(e -> sendFrame(true));
    }

    private void log(String msg, boolean isError) {
        String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        String prefix = isError ? "[ERR] " : "[INFO] ";
        SwingUtilities.invokeLater(() -> {
            logArea.append(time + " " + prefix + msg + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }

    private void startClient() {
        new Thread(() -> {
            try {
                String ip = ipField.getText();
                int port = Integer.parseInt(portField.getText());
                log("Connexion à " + ip + ":" + port + "...", false);
                
                Socket socket = new Socket(ip, port);
                currentConnection = new Connection(socket);
                
                onConnected();
                handleConnection();
            } catch (Exception ex) {
                log("Erreur connexion: " + ex.getMessage(), true);
            }
        }).start();
    }

    private void startServer() {
        new Thread(() -> {
            try {
                int port = Integer.parseInt(portField.getText());
                serverSocket = new ServerSocket(port);
                log("En attente d'une connexion sur le port " + port + "...", false);
                listenBtn.setEnabled(false);
                connectBtn.setEnabled(false);
                stopBtn.setEnabled(true);
                
                Socket socket = serverSocket.accept();
                currentConnection = new Connection(socket);
                
                onConnected();
                handleConnection();
            } catch (Exception ex) {
                if (isRunning) log("Erreur serveur: " + ex.getMessage(), true);
                resetUI();
            }
        }).start();
    }

    private void onConnected() {
        isRunning = true;
        int myLogicalId = Integer.parseInt(myIdField.getText());
        int myEncodedId = Utils.encodeId(myLogicalId, 0);

        SwingUtilities.invokeLater(() -> {
            statusLabel.setText("CONNECTÉ (S" + myLogicalId + ")");
            statusLabel.setForeground(new Color(0, 150, 0));
            sendBtn.setEnabled(true);
            Component[] comps = ((JPanel)sendBtn.getParent()).getComponents();
            for(Component c : comps) if(c instanceof JButton) c.setEnabled(true);

            connectBtn.setEnabled(false);
            listenBtn.setEnabled(false);
            stopBtn.setEnabled(true);
            srcField.setText(String.valueOf(myEncodedId));
        });
        log("Connecté en tant que S" + myLogicalId + " (ID Brut: " + myEncodedId + ")", false);

        if (autoRespondCheck.isSelected()) {
            try {
                Frame discovery = new Frame(MessageType.HELLO_DISCOVERY, myEncodedId, 255, String.valueOf(myEncodedId));
                currentConnection.send(discovery);
                log(">>> [AUTO] Annonce HELLO_DISCOVERY envoyée.", false);
            } catch (IOException ignored) {}
        }
    }

    private void stopSession() {
        isRunning = false;
        if (currentConnection != null) currentConnection.close();
        if (serverSocket != null) {
            try { serverSocket.close(); } catch (IOException ignored) {}
        }
        log("Session arrêtée manuellement.", false);
        resetUI();
    }

    private void resetUI() {
        isRunning = false;
        SwingUtilities.invokeLater(() -> {
            statusLabel.setText("DÉCONNECTÉ");
            statusLabel.setForeground(Color.RED);
            sendBtn.setEnabled(false);
            Component[] comps = ((JPanel)sendBtn.getParent()).getComponents();
            for(Component c : comps) if(c instanceof JButton) c.setEnabled(false);
            
            connectBtn.setEnabled(true);
            listenBtn.setEnabled(true);
            stopBtn.setEnabled(false);
        });
    }

    private void handleConnection() {
        try {
            while (isRunning) {
                String raw = currentConnection.receiveRaw();
                if (raw == null || raw.isEmpty()) continue;

                Frame frame = Frame.parseFrame(raw);
                
                if (frame != null) {
                    int myLogicalId = Integer.parseInt(myIdField.getText());
                    int myEncodedId = Utils.encodeId(myLogicalId, 0);

                    boolean isKeepAlive = frame.getMessageType() == MessageType.ASK_ALIVE || frame.getMessageType() == MessageType.IS_ALIVE;
                    
                    if (autoRespondCheck.isSelected()) {
                        if (frame.getMessageType() == MessageType.HELLO_DISCOVERY) {
                            log("<<< [AUTO] HELLO_DISCOVERY reçu, réponse envoyée.", false);
                            Frame reply = new Frame(MessageType.HELLO_DISCOVERY, myEncodedId, frame.getIdSource(), String.valueOf(myEncodedId));
                            currentConnection.send(reply);
                        } else if (frame.getMessageType() == MessageType.ASK_ALIVE) {
                            Frame alive = new Frame(MessageType.IS_ALIVE, myEncodedId, frame.getIdSource(), "ALIVE");
                            currentConnection.send(alive);
                        }
                    }

                    if (filterKeepAlive.isSelected() && isKeepAlive) {
                        continue;
                    }

                    String logMsg = "<<< REÇU: " + frame.getMessageType() + " | SRC:" + Utils.formatId(frame.getIdSource()) + " | DST:" + Utils.formatId(frame.getIdDest()) + "\n" +
                                    "    Payload: " + frame.getPayload() + "\n" +
                                    "    Raw: " + frame.toBinaryString();
                    log(logMsg, false);
                } else {
                    String logMsg = "<<< [ALERTE] DONNÉES NON CONFORMES REÇUES !\n" +
                                    "    Contenu: " + raw;
                    log(logMsg, true);
                }
            }
        } catch (IOException ex) {
            if (isRunning) {
                log("Connexion perdue: " + ex.getMessage(), true);
                resetUI();
            }
        }
    }

    private void sendFrame(boolean withError) {
        if (currentConnection == null) return;
        try {
            MessageType type = (MessageType) typeCombo.getSelectedItem();
            int src = Integer.parseInt(srcField.getText());
            int dst = Integer.parseInt(dstField.getText());
            String payload = payloadArea.getText();

            Frame frame = new Frame(type, src, dst, payload);
            String raw = frame.toBinaryString();

            if (withError) {
                // On corrompt le bit de parité (l'avant-dernier caractère avant l'EOF de 8 bits)
                int parityIdx = raw.length() - 9;
                char originalParity = raw.charAt(parityIdx);
                char corruptedParity = (originalParity == '0') ? '1' : '0';
                raw = raw.substring(0, parityIdx) + corruptedParity + raw.substring(parityIdx + 1);
                log("[TEST] Envoi d'une trame avec parité erronée.", false);
            }

            // On envoie la trame brute via le socket
            currentConnection.getSocket().getOutputStream().write(raw.getBytes());
            currentConnection.getSocket().getOutputStream().flush();
            
            String logMsg = ">>> ENVOYÉ: " + type + " | SRC:" + Utils.formatId(src) + " | DST:" + Utils.formatId(dst) + "\n" +
                            "    Payload: " + payload + "\n" +
                            "    Raw: " + raw;
            log(logMsg, withError);
        } catch (Exception ex) {
            log("Erreur envoi: " + ex.getMessage(), true);
        }
    }
}
