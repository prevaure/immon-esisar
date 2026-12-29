package tp1.g1.immon.admin;

import tp1.g1.immon.core.Utils;
import tp1.g1.immon.network.RoutingTable;
import tp1.g1.immon.server.ServerNode;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.util.*;
import java.util.List;

public class NetworkVisualizer extends JFrame {

    private static final Color COLOR_BG = new Color(10, 10, 20);
    private static final Color COLOR_SERVER = new Color(0, 150, 255);
    private static final Color COLOR_CLIENT = new Color(50, 255, 100);
    private static final Color COLOR_LINK = new Color(100, 100, 100, 150);
    private static final int NODE_SIZE_SERVER = 50;
    private static final int NODE_SIZE_CLIENT = 25;

    public NetworkVisualizer(Map<Integer, ServerNode> localServers) {
        setTitle("Topologie réseau");
        setSize(800, 800);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        GraphPanel panel = new GraphPanel(localServers);
        add(panel, BorderLayout.CENTER);

        JButton btnRefresh = new JButton("Rafraîchir la topologie");
        btnRefresh.setFont(new Font("SansSerif", Font.BOLD, 16));
        btnRefresh.setBackground(new Color(30, 30, 50));
        btnRefresh.setForeground(Color.WHITE);
        btnRefresh.setFocusPainted(false);
        btnRefresh.addActionListener(e -> panel.repaint());
        add(btnRefresh, BorderLayout.SOUTH);
    }

    private static class GraphPanel extends JPanel {
        private final Map<Integer, ServerNode> localServers;
        private final Map<Integer, Point> nodePositions = new HashMap<>();

        public GraphPanel(Map<Integer, ServerNode> localServers) {
            this.localServers = localServers;
            setBackground(COLOR_BG);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            nodePositions.clear();

            int width = getWidth();
            int height = getHeight();
            Point center = new Point(width / 2, height / 2);

            Set<Integer> allKnownServers = new HashSet<>();
            for (ServerNode localSrv : localServers.values()) {
                allKnownServers.add(Utils.encodeId(localSrv.getServerId(), 0));
                for (RoutingTable.RouteEntry r : localSrv.getRoutes()) {
                    if (!Utils.isClient(r.destinationId)) {
                        allKnownServers.add(r.destinationId);
                    } else {
                        int inferredServerId = Utils.extractServerId(r.destinationId);
                        allKnownServers.add(Utils.encodeId(inferredServerId, 0));
                    }
                }
            }

            List<Integer> serverList = new ArrayList<>(allKnownServers);
            Collections.sort(serverList);
            int numServers = serverList.size();
            int circleRadius = Math.min(width, height) / 3;

            for (int i = 0; i < numServers; i++) {
                double angle = 2 * Math.PI * i / Math.max(numServers, 1);
                int x = (int) (center.x + circleRadius * Math.cos(angle));
                int y = (int) (center.y + circleRadius * Math.sin(angle));
                nodePositions.put(serverList.get(i), new Point(x, y));
            }

            g2.setColor(COLOR_LINK);
            g2.setStroke(new BasicStroke(2));
            Set<String> drawnLinks = new HashSet<>();

            for (ServerNode s : localServers.values()) {
                int s1Enc = Utils.encodeId(s.getServerId(), 0);
                Point p1 = nodePositions.get(s1Enc);
                for (int neighborEnc : s.getServerNeighborsIds()) {
                    Point p2 = nodePositions.get(neighborEnc);
                    if (p1 != null && p2 != null) {
                        String key = Math.min(s1Enc, neighborEnc) + "-" + Math.max(s1Enc, neighborEnc);
                        if (drawnLinks.add(key)) {
                            g2.draw(new Line2D.Double(p1.x, p1.y, p2.x, p2.y));
                        }
                    }
                }
            }

            for (ServerNode s : localServers.values()) {
                for (RoutingTable.RouteEntry r : s.getRoutes()) {
                    int targetServerEnc = Utils.encodeId(Utils.extractServerId(r.destinationId), 0);
                    int nextHopEnc = r.nextHopId;

                    if (targetServerEnc != nextHopEnc) {
                        boolean isRemote = true;
                        for (ServerNode loc : localServers.values()) {
                            if (Utils.encodeId(loc.getServerId(), 0) == targetServerEnc) {
                                isRemote = false; break;
                            }
                        }

                        if (isRemote) {
                            Point pDest = nodePositions.get(targetServerEnc);
                            Point pHop = nodePositions.get(nextHopEnc);
                            if (pDest != null && pHop != null) {
                                String key = Math.min(targetServerEnc, nextHopEnc) + "-" + Math.max(targetServerEnc, nextHopEnc);
                                if (drawnLinks.add(key)) {
                                    Stroke oldStroke = g2.getStroke();
                                    g2.setStroke(new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 0, new float[]{9}, 0));
                                    g2.draw(new Line2D.Double(pDest.x, pDest.y, pHop.x, pHop.y));
                                    g2.setStroke(oldStroke);
                                }
                            }
                        }
                    }
                }
            }

            g2.setFont(new Font("SansSerif", Font.BOLD, 12));

            for (Integer sEncId : allKnownServers) {
                Point sp = nodePositions.get(sEncId);
                if (sp == null) continue;

                Set<Integer> attachedClients = new HashSet<>();
                for (ServerNode loc : localServers.values()) {
                    for (RoutingTable.RouteEntry r : loc.getRoutes()) {
                        if (Utils.isClient(r.destinationId) && Utils.extractServerId(r.destinationId) == Utils.extractServerId(sEncId)) {
                            attachedClients.add(r.destinationId);
                        }
                    }
                }

                int numClients = attachedClients.size();
                int clientOrbitRadius = NODE_SIZE_SERVER + 15;
                List<Integer> clientList = new ArrayList<>(attachedClients);
                Collections.sort(clientList);

                for (int j = 0; j < numClients; j++) {
                    double sAngle = Math.atan2(sp.y - center.y, sp.x - center.x);
                    double cAngle = sAngle + (2 * Math.PI * j / Math.max(numClients, 1)) - (Math.PI/2);

                    int cx = (int) (sp.x + clientOrbitRadius * Math.cos(cAngle));
                    int cy = (int) (sp.y + clientOrbitRadius * Math.sin(cAngle));

                    g2.setColor(COLOR_LINK);
                    g2.setStroke(new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 0, new float[]{5}, 0));
                    g2.draw(new Line2D.Double(sp.x, sp.y, cx, cy));

                    g2.setColor(COLOR_CLIENT);
                    g2.fillRoundRect(cx - NODE_SIZE_CLIENT/2, cy - NODE_SIZE_CLIENT/2, NODE_SIZE_CLIENT, NODE_SIZE_CLIENT, 10, 10);

                    g2.setColor(Color.WHITE);
                    drawCenteredString(g2, "C" + Utils.extractClientId(clientList.get(j)), cx, cy, g2.getFont());
                }

                g2.setStroke(new BasicStroke(3));
                g2.setColor(COLOR_SERVER);
                g2.fill(new Ellipse2D.Double(sp.x - NODE_SIZE_SERVER/2.0, sp.y - NODE_SIZE_SERVER/2.0, NODE_SIZE_SERVER, NODE_SIZE_SERVER));
                g2.setColor(COLOR_SERVER.brighter());
                g2.draw(new Ellipse2D.Double(sp.x - NODE_SIZE_SERVER/2.0, sp.y - NODE_SIZE_SERVER/2.0, NODE_SIZE_SERVER, NODE_SIZE_SERVER));

                g2.setColor(Color.WHITE);
                g2.setFont(new Font("SansSerif", Font.BOLD, 16));
                drawCenteredString(g2, "S" + Utils.extractServerId(sEncId), sp.x, sp.y, g2.getFont());
                g2.setFont(new Font("SansSerif", Font.BOLD, 12));
            }
        }

        private void drawCenteredString(Graphics2D g2d, String text, int x, int y, Font font) {
            FontMetrics metrics = g2d.getFontMetrics(font);
            int centerX = x - (metrics.stringWidth(text) / 2);
            int centerY = y + (metrics.getAscent() / 2) - 2;
            g2d.drawString(text, centerX, centerY);
        }
    }
}