package tp1.g1.immon.admin;

import tp1.g1.immon.client.ClientUI;
import tp1.g1.immon.server.ServerNode;
import tp1.g1.immon.server.ServerUI;

import javax.swing.*;
import java.awt.*;
import java.io.OutputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AdminApp extends JFrame {

    private final Map<Integer, ServerNode> servers = new HashMap<>();
    private List<ClientUI> activeClients = new ArrayList<>();
    private JTextArea consoleArea;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new AdminApp().setVisible(true));
    }

    public AdminApp() {
        setTitle("Console admin IMMON");
        setSize(900, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        consoleArea = new JTextArea();
        consoleArea.setEditable(false);
        consoleArea.setBackground(new Color(30, 30, 30));
        consoleArea.setForeground(new Color(0, 255, 0));
        consoleArea.setFont(new Font("Monospaced", Font.PLAIN, 13));
        add(new JScrollPane(consoleArea), BorderLayout.CENTER);

        redirectSystemStreams();

        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        JButton btnStartServer = new JButton("1. Créer serveur");
        JButton btnLinkServers = new JButton("2. Relier serveurs");
        JButton btnStartClient = new JButton("3. Lancer client");
        JButton btnStopClient = new JButton("4. Arrêter client");
        JButton btnStopServer = new JButton("5. Arrêter serveur");
        JButton btnStopAll = new JButton("6. Tout arrêter");
        JButton btnUnlinkServers = new JButton("7. Couper un lien entre serveurs");
        JButton btnVisualize = new JButton("Visualiser topologie");

        btnVisualize.setBackground(new Color(50, 0, 100));
        btnVisualize.setForeground(Color.WHITE);
        btnVisualize.setFont(new Font("SansSerif", Font.BOLD, 14));

        btnVisualize.addActionListener(e -> {
            if (servers.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Aucun serveur n'est démarré.");
                return;
            }

            NetworkVisualizer visualizer = new NetworkVisualizer(servers);
            visualizer.setVisible(true);
        });

        add(btnVisualize, BorderLayout.SOUTH);

        btnStopAll.setBackground(new Color(200, 50, 50));
        btnStopAll.setForeground(Color.WHITE);

        controlPanel.add(btnStartServer);
        controlPanel.add(btnLinkServers);
        controlPanel.add(btnStartClient);
        controlPanel.add(btnStopClient);
        controlPanel.add(btnStopServer);
        controlPanel.add(btnStopAll);
        controlPanel.add(btnUnlinkServers);
        add(controlPanel, BorderLayout.NORTH);


        btnStartServer.addActionListener(e -> {
            try {
                int sId = Integer.parseInt(JOptionPane.showInputDialog("ID serveur (ex: 1) :"));
                int port = Integer.parseInt(JOptionPane.showInputDialog("Port (ex: 8081) :"));

                ServerNode server = new ServerNode(sId, port);
                servers.put(sId, server);

                ServerUI serverWindow = new ServerUI(server, port);
                server.setUI(serverWindow);
                serverWindow.setVisible(true);

                new Thread(server::start).start();
                System.out.println("[ADMIN] Serveur S" + sId + " créé sur le port " + port);
            } catch (Exception ignored) {}
        });

        btnLinkServers.addActionListener(e -> {
            try {
                int srcId = Integer.parseInt(JOptionPane.showInputDialog("ID serveur source :"));
                String ip = JOptionPane.showInputDialog("IP serveur cible :");
                int targetPort = Integer.parseInt(JOptionPane.showInputDialog("Port cible :"));
                if (servers.containsKey(srcId)) servers.get(srcId).connectToNeighbor(ip, targetPort);
            } catch (Exception ignored) {}
        });

        btnStartClient.addActionListener(e -> {
            try {
                String ip = JOptionPane.showInputDialog("IP du serveur :");
                int port = Integer.parseInt(JOptionPane.showInputDialog("Port du serveur :"));

                ClientUI clientWindow = new ClientUI(ip, port);
                clientWindow.setVisible(true);
                activeClients.add(clientWindow);
            } catch (Exception ignored) {}
        });

        btnStopClient.addActionListener(e -> {
            try {
                int sId = Integer.parseInt(JOptionPane.showInputDialog("ID du serveur de ce client (ex: 1) :"));
                int cId = Integer.parseInt(JOptionPane.showInputDialog("Numéro du client (ex: 1, 2, 3 ou 4) :"));
                int killId = tp1.g1.immon.core.Utils.encodeId(sId, cId);

                activeClients.removeIf(c -> {
                    if (c.getClientId() == killId) {
                        c.stopClient();
                        System.out.println("[ADMIN] Fenêtre du client " + tp1.g1.immon.core.Utils.formatId(killId) + " fermée.");
                        return true;
                    }
                    return false;
                });
            } catch (Exception ignored) {}
        });

        btnStopServer.addActionListener(e -> {
            try {
                int sId = Integer.parseInt(JOptionPane.showInputDialog("ID du serveur à arrêter :"));
                if (servers.containsKey(sId)) {
                    servers.get(sId).stop();
                    servers.remove(sId);
                    System.out.println("[ADMIN] Serveur S" + sId + " arrêté et retiré du réseau.");
                } else {
                    JOptionPane.showMessageDialog(this, "Serveur introuvable ou déjà arrêté.");
                }
            } catch (Exception ignored) {}
        });

        btnStopAll.addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(this,
                    "Voulez-vous vraiment tout couper ?", "Confirmation", JOptionPane.YES_NO_OPTION);

            if (confirm == JOptionPane.YES_OPTION) {
                for (ClientUI client : activeClients) {
                    client.stopClient();
                }
                activeClients.clear();
                for (ServerNode server : servers.values()) {
                    server.stop();
                }
                servers.clear();

                System.out.println("[ADMIN] === COUPURE GENERALE ===");
            }
        });

        btnUnlinkServers.addActionListener(e -> {
            try {
                int sId1 = Integer.parseInt(JOptionPane.showInputDialog("ID du serveur 1 :"));
                if (!servers.containsKey(sId1)) {
                    JOptionPane.showMessageDialog(this, "Serveur " + sId1 + " introuvable.");
                    return;
                }

                int sId2 = Integer.parseInt(JOptionPane.showInputDialog("ID du voisin à déconnecter (Serveur 2) :"));

                int encodedSId2 = tp1.g1.immon.core.Utils.encodeId(sId2, 0);

                servers.get(sId1).disconnectNeighbor(encodedSId2);

                System.out.println("[ADMIN] Ordre de coupure envoyé pour le lien S" + sId1 + " <-> S" + sId2);
            } catch (Exception ignored) {}
        });

        System.out.println("=== Console admin prête ===");
    }

    private void redirectSystemStreams() {
        OutputStream out = new OutputStream() {
            @Override public void write(int b) { updateConsole(String.valueOf((char) b)); }
            @Override public void write(byte[] b, int off, int len) { updateConsole(new String(b, off, len)); }
        };
        System.setOut(new PrintStream(out, true));
        System.setErr(new PrintStream(out, true));
    }

    private void updateConsole(String text) {
        SwingUtilities.invokeLater(() -> {
            consoleArea.append(text);
            consoleArea.setCaretPosition(consoleArea.getDocument().getLength());
        });
    }
}
