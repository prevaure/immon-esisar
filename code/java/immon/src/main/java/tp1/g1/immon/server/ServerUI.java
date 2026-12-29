package tp1.g1.immon.server;

import tp1.g1.immon.core.Utils;
import tp1.g1.immon.network.RoutingTable;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class ServerUI extends JFrame {
    private final JTextArea console;
    private final ServerNode server;

    public ServerUI(ServerNode server, int port) {
        this.server = server;
        setTitle("Serveur S" + server.getServerId() + " (Port: " + port + ")");
        setSize(450, 350);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());

        console = new JTextArea();
        console.setEditable(false);
        console.setBackground(new Color(10, 10, 40));
        console.setForeground(new Color(0, 200, 255));
        console.setFont(new Font("Monospaced", Font.PLAIN, 12));

        add(new JScrollPane(console), BorderLayout.CENTER);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JCheckBox verboseCheckbox = new JCheckBox("Mode Verbose");
        verboseCheckbox.addActionListener(e -> server.setVerbose(verboseCheckbox.isSelected()));
        controls.add(verboseCheckbox);

        JCheckBox ignoreKeepAliveCheckbox = new JCheckBox("Ignorer Keep-Alive");
        ignoreKeepAliveCheckbox.addActionListener(e -> server.setIgnoreKeepAlive(ignoreKeepAliveCheckbox.isSelected()));
        controls.add(ignoreKeepAliveCheckbox);

        JButton btnTable = new JButton("Ouvrir la table de routage");
        btnTable.addActionListener(e -> showRoutingTableGUI());
        controls.add(btnTable);

        add(controls, BorderLayout.SOUTH);
    }

    public void log(String message, boolean err) {
        String timestamp = java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss.SSS"));
        SwingUtilities.invokeLater(() -> {
            if(err) console.append("[" + timestamp + "] [ERREUR] ");
            else console.append("[" + timestamp + "] ");
            console.append(message + "\n");
            console.setCaretPosition(console.getDocument().getLength());
        });
    }

    private void showRoutingTableGUI() {
        JFrame tableFrame = new JFrame("Table de routage - S" + server.getServerId());
        tableFrame.setSize(400, 300);
        tableFrame.setLocationRelativeTo(this);
        tableFrame.setLayout(new BorderLayout());

        String[] columns = {"Destination", "Passerelle (Via)", "Coût"};
        DefaultTableModel model = new DefaultTableModel(columns, 0);
        JTable table = new JTable(model);

        table.setFillsViewportHeight(true);
        table.setRowHeight(25);
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));

        Runnable refreshData = () -> {
            model.setRowCount(0);
            List<RoutingTable.RouteEntry> routes = server.getRoutes();
            for (RoutingTable.RouteEntry r : routes) {
                model.addRow(new Object[]{
                        Utils.formatId(r.destinationId),
                        Utils.formatId(r.nextHopId),
                        r.cost
                });
            }
        };

        refreshData.run();

        JButton btnRefresh = new JButton("Rafraîchir");
        btnRefresh.addActionListener(e -> refreshData.run());

        tableFrame.add(new JScrollPane(table), BorderLayout.CENTER);
        tableFrame.add(btnRefresh, BorderLayout.SOUTH);
        tableFrame.setVisible(true);
    }
}