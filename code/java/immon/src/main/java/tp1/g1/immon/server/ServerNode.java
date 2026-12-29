package tp1.g1.immon.server;

import tp1.g1.immon.core.Frame;
import tp1.g1.immon.core.LZ78;
import tp1.g1.immon.core.MessageType;
import tp1.g1.immon.core.Utils;
import tp1.g1.immon.network.Connection;
import tp1.g1.immon.network.RoutingTable;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class ServerNode {

    private final int serverId;
    private final int encodedServerId;
    private final int port;
    private final RoutingTable routingTable;

    private ServerUI serverUI;
    private final Map<Integer, Connection> neighborConnections;
    private boolean isRunning;
    private boolean isVerbose;
    private boolean ignoreKeepAlive;
    private final Map<Integer, Long> lastSeenTimestamps;
    private ServerSocket serverSocket;

    public ServerNode(int serverId, int port) {
        this.serverId = serverId;
        this.encodedServerId = Utils.encodeId(serverId, 0);
        this.port = port;
        routingTable = new RoutingTable(this.encodedServerId);
        neighborConnections = new ConcurrentHashMap<>();
        this.lastSeenTimestamps = new ConcurrentHashMap<>();
        this.isVerbose = false;
        this.ignoreKeepAlive = false;
    }

    public void setVerbose(boolean verbose) {
        this.isVerbose = verbose;
        log("Mode verbose : " + (verbose ? "activé" : "désactivé"), false);
    }

    public void setIgnoreKeepAlive(boolean ignore) {
        this.ignoreKeepAlive = ignore;
        log("Filtre Keep-Alive : " + (ignore ? "activé" : "désactivé"), false);
    }

    private int getFirstAvailableClientId() {
        for (int i = 1; i <= 4; i++) {
            int testId = Utils.encodeId(serverId, i);
            if (!neighborConnections.containsKey(testId)) return i;
        }
        return -1;
    }

    public void setUI(ServerUI serverUI) { this.serverUI = serverUI; }

    public void start() {
        isRunning = true;
        new Thread(new KeepAliveTask(this)).start();
        try {
            serverSocket = new ServerSocket(port);
            log("Serveur " + Utils.formatId(encodedServerId) + " démarré sur le port " + port, false);
            while (isRunning) {
                Socket clientSocket = serverSocket.accept();
                Connection connection = new Connection(clientSocket);
                new Thread(() -> handleConnection(connection)).start();
            }
        } catch (IOException e) {
            if (isRunning) log("Erreur : " + e.getMessage(), true);
        }
    }

    private void handleConnection(Connection connection) {
        int peerId = -1;
        try {
            while (isRunning) {
                Frame frame = connection.receive();
                if (frame != null) {
                    if (isVerbose) {
                        boolean isKeepAlive = frame.getMessageType() == MessageType.ASK_ALIVE || frame.getMessageType() == MessageType.IS_ALIVE;
                        if (!ignoreKeepAlive || !isKeepAlive) {
                            log("[IN] " + frame.getMessageType() + " | SRC:" + Utils.formatId(frame.getIdSource()) + " | DST:" + Utils.formatId(frame.getIdDest()) + " | PAYLOAD:" + frame.getPayload(), false);
                            log("[RAW IN] " + frame.toBinaryString(), false);
                        }
                    }
                    if (peerId == -1) {
                        if (frame.getMessageType() == MessageType.IS_ALIVE && "REQ_ID".equals(Utils.bitsToText(frame.getPayload()))) {
                            int cId = getFirstAvailableClientId();
                            if (cId == -1) {
                                log("[REFUS] Connexion rejetée : limite de 4 clients atteinte.", true);
                                sendFrame(connection, new Frame(MessageType.DEAD_CLIENT, encodedServerId, 0, Utils.textToBits("FULL")));
                                connection.close();
                                return;
                            }
                            peerId = Utils.encodeId(serverId, cId);
                            neighborConnections.put(peerId, connection);
                            routingTable.updateRoute(peerId, peerId, 0);

                            sendFrame(connection, new Frame(MessageType.IS_ALIVE, encodedServerId, peerId, Utils.textToBits("ID:" + peerId)));

                            log("[ROUTING] Nouveau client local accepté : " + Utils.formatId(peerId), false);
                            Frame newClientFrame = new Frame(MessageType.NEW_CLIENT, encodedServerId, 255, Utils.textToBits(String.valueOf(peerId)));
                            broadcast(newClientFrame, peerId);
                        }
                        else {
                            peerId = frame.getIdSource();
                            neighborConnections.put(peerId, connection);
                        }
                    }
                    lastSeenTimestamps.put(peerId, System.currentTimeMillis());
                    processFrame(frame, peerId, connection);
                }
            }
        } catch (IOException e) {
            if (peerId != -1) {
                neighborConnections.remove(peerId);
                java.util.List<Integer> lostNodes = routingTable.invalidateRoutesVia(peerId);

                for (int lostId : lostNodes) {
                    MessageType type = Utils.isClient(lostId) ? MessageType.DEAD_CLIENT : MessageType.DEAD_SERVER;
                    Frame deadFrame = new Frame(type, encodedServerId, 255, Utils.textToBits(String.valueOf(lostId)));
                    broadcast(deadFrame, peerId);
                }
                log("[ROUTING] Nœud " + Utils.formatId(peerId) + " déconnecté. " + lostNodes.size() + " routes supprimées.", true);
            }
            connection.close();
        }
    }

    private void broadcast(Frame frame, int excludeId) {
        for (Map.Entry<Integer, Connection> entry : neighborConnections.entrySet()) {
            if (entry.getKey() != excludeId) {
                try { sendFrame(entry.getValue(), frame); } catch (IOException ignored) {}
            }
        }
    }

    private void sendFrame(Connection conn, Frame frame) throws IOException {
        if (isVerbose) {
            boolean isKeepAlive = frame.getMessageType() == MessageType.ASK_ALIVE || frame.getMessageType() == MessageType.IS_ALIVE;
            if (!ignoreKeepAlive || !isKeepAlive) {
                log("[OUT] " + frame.getMessageType() + " | SRC:" + Utils.formatId(frame.getIdSource()) + " | DST:" + Utils.formatId(frame.getIdDest()) + " | PAYLOAD:" + frame.getPayload(), false);
                log("[RAW OUT] " + frame.toBinaryString(), false);
            }
        }
        conn.send(frame);
    }

    private void processFrame(Frame frame, int peerId, Connection senderConn) throws IOException {
        int idDest = frame.getIdDest();
        int idSource = frame.getIdSource();
        String bitsPayload = frame.getPayload();

        switch (frame.getMessageType()) {
            case SEND_MESSAGE:
            case ROUTE_FRAME:
                boolean isDeliveredOrRouted = false;

                if (isClientLocal(idDest)) {
                    Frame distributeFrame = new Frame(MessageType.DISTRIBUTE_MSG, idSource, idDest, bitsPayload);
                    Connection clientConn = neighborConnections.get(idDest);
                    if (clientConn != null) {
                        try { sendFrame(clientConn, distributeFrame); isDeliveredOrRouted = true; } catch (IOException ignored) {}
                        log("[ROUTAGE] Trame distribuée au client " + Utils.formatId(idDest), false);
                    }
                } else {
                    int nextHop = routingTable.getNextHop(idDest);
                    if (nextHop != -1 && nextHop != peerId) {
                        Frame routeFrame = new Frame(MessageType.ROUTE_FRAME, idSource, idDest, bitsPayload);
                        Connection nextHopConn = neighborConnections.get(nextHop);
                        if (nextHopConn != null) {
                            try { sendFrame(nextHopConn, routeFrame); isDeliveredOrRouted = true; } catch (IOException ignored) {}
                            log("[ROUTAGE] Trame relayée vers le serveur " + Utils.formatId(nextHop), false);
                        }
                    } else {
                        log("[ROUTAGE] Trame détruite (boucle évitée ou route inconnue vers " + Utils.formatId(idDest) + ").", false);
                        Frame errorFrame = new Frame(MessageType.UNKNOWN_DST, encodedServerId, idSource, "");
                        try { sendFrame(senderConn, errorFrame); } catch (IOException ignored) {}
                    }
                }

                if (isDeliveredOrRouted && frame.getMessageType() == MessageType.SEND_MESSAGE) {
                    Frame ackFrame = new Frame(MessageType.MSG_ACK, idDest, idSource, bitsPayload);
                    try { sendFrame(senderConn, ackFrame); } catch (IOException ignored) {}
                }
                break;

            case HELLO_DISCOVERY:
                boolean newNeighbor = routingTable.updateRoute(idSource, peerId, 1);
                String payload = Utils.bitsToText(bitsPayload);
                if (payload != null && !payload.isEmpty()) {
                    for (String nodeIdStr : payload.split(",")) {
                        try {
                            int nodeId = Integer.parseInt(nodeIdStr.trim());
                            if (nodeId != encodedServerId && routingTable.updateRoute(nodeId, peerId, 2)) {
                                Frame propagate = new Frame(MessageType.NEW_CLIENT, encodedServerId, 255, Utils.textToBits(String.valueOf(nodeId)));
                                broadcast(propagate, peerId);
                            }
                        } catch (NumberFormatException ignored) {}
                    }
                }
                log("[DISCOVERY] Echange avec " + Utils.formatId(idSource), false);

                if (newNeighbor) {
                    Frame propagateSrv = new Frame(MessageType.NEW_CLIENT, encodedServerId, 255, Utils.textToBits(String.valueOf(idSource)));
                    broadcast(propagateSrv, peerId);
                }
                if (frame.getIdDest() == 255) {
                    String allKnown = getAllNodesAsRawString();
                    Frame reply = new Frame(MessageType.HELLO_DISCOVERY, encodedServerId, idSource, Utils.textToBits(allKnown));
                    try { sendFrame(senderConn, reply); } catch (java.io.IOException ignored) {}
                }
                break;

            case NEW_CLIENT:
                try {
                    String decodedPayload = Utils.bitsToText(bitsPayload);
                    int newId = Integer.parseInt(decodedPayload.trim());
                    if (newId != encodedServerId && routingTable.updateRoute(newId, peerId, 2)) {
                        Frame forward = new Frame(MessageType.NEW_CLIENT, encodedServerId, 255, bitsPayload);
                        broadcast(forward, peerId);
                    }
                } catch (NumberFormatException ignored) {}
                break;

            case DEAD_CLIENT:
            case DEAD_SERVER:
                try {
                    String decodedPayload = Utils.bitsToText(bitsPayload);
                    int deadId = Integer.parseInt(decodedPayload.trim());
                    if (deadId == encodedServerId) break;

                    int currentNextHop = routingTable.getNextHop(deadId);

                    if (currentNextHop == peerId) {
                        java.util.List<Integer> cascadedLosses = routingTable.invalidateRoutesVia(deadId);
                        for (int lostId : cascadedLosses) {
                            MessageType msgType = Utils.isClient(lostId) ? MessageType.DEAD_CLIENT : MessageType.DEAD_SERVER;
                            Frame forward = new Frame(msgType, encodedServerId, 255, Utils.textToBits(String.valueOf(lostId)));
                            broadcast(forward, peerId);
                            log("[ROUTING] Route supprimée en cascade vers " + Utils.formatId(lostId), false);
                        }
                    }
                    else if (currentNextHop != -1 && currentNextHop != peerId) {
                        Frame rescue = new Frame(MessageType.NEW_CLIENT, encodedServerId, 255, Utils.textToBits(String.valueOf(deadId)));
                        try { sendFrame(senderConn, rescue); } catch (IOException ignored) {}
                        log("[ROUTING] Route de secours proposée au voisin pour " + Utils.formatId(deadId), false);
                    }
                } catch (NumberFormatException ignored) {}
                break;

            case ASK_ALIVE:
                Frame aliveFrame = new Frame(MessageType.IS_ALIVE, encodedServerId, idSource, "");
                sendFrame(senderConn, aliveFrame);
                break;
            case IS_ALIVE: break;

            case LINK_UPDATE:
                log("[ADMIN] Mise à jour des liens.", false);
                String allNodes = getAllNodesAsRawString();
                Frame discoveryFrame = new Frame(MessageType.HELLO_DISCOVERY, encodedServerId, 255, Utils.textToBits(allNodes));
                broadcast(discoveryFrame, -1);
                break;

            case ASK_CLIENTS:
                String allFormatted = getAllNodesAsFormattedString();
                if (allFormatted.isEmpty()) allFormatted = "Aucun nœud connu.";
                String compressedClients = LZ78.compress(allFormatted);
                Frame clientsListFrame = new Frame(MessageType.DISTRIBUTE_MSG, encodedServerId, idSource, compressedClients);
                sendFrame(senderConn, clientsListFrame);
                break;

            default: break;
        }
    }

    public void connectToNeighbor(String ip, int port) {
        try{
            Socket socket = new Socket(ip, port);
            Connection connection = new Connection(socket);
            neighborConnections.put(port, connection);

            new Thread(() -> handleConnection(connection)).start();
            String allKnownNodes = getAllNodesAsRawString();
            Frame discovery = new Frame(MessageType.HELLO_DISCOVERY, encodedServerId, 255, Utils.textToBits(allKnownNodes));
            sendFrame(connection, discovery);
            log("[ADMIN] Lien établi avec " + ip + ":" + port, false);
        } catch (IOException e) {
            log("Impossible de lier le serveur à " + ip + ":" + port, true);
        }
    }

    public void disconnectNeighbor(int peerId) {
        Connection conn = neighborConnections.get(peerId);
        if (conn != null) {
            conn.close();
            log("[ADMIN] Lien physique coupé avec " + Utils.formatId(peerId), false);
        }
    }

    public void stopLocalClient(int clientId) {
        routingTable.invalidateRoutesVia(clientId);
        Frame deadFrame = new Frame(MessageType.DEAD_CLIENT, encodedServerId, 255, Utils.textToBits(String.valueOf(clientId)));
        broadcast(deadFrame, -1);
    }

    private String getAllNodesAsRawString() {
        StringBuilder sb = new StringBuilder();
        for(RoutingTable.RouteEntry entry : routingTable.getAllRoutes()) {
            if(sb.length() > 0) sb.append(",");
            sb.append(entry.destinationId);
        }
        return sb.toString();
    }

    private String getAllNodesAsFormattedString() {
        StringBuilder sb = new StringBuilder();
        for(RoutingTable.RouteEntry entry : routingTable.getAllRoutes()) {
            if(sb.length() > 0) sb.append(", ");
            sb.append(Utils.formatId(entry.destinationId));
        }
        return sb.toString();
    }

    public void performKeepAliveChecks(long timeoutMs) {
        long now = System.currentTimeMillis();
        for (Map.Entry<Integer, Connection> entry : neighborConnections.entrySet()) {
            int peerId = entry.getKey();
            Connection conn = entry.getValue();

            Long lastSeen = lastSeenTimestamps.get(peerId);
            if (lastSeen != null && (now - lastSeen) > timeoutMs) {
                log("[MONITORING] Timeout ! " + Utils.formatId(peerId) + " ne répond plus.", false);
                conn.close();
                lastSeenTimestamps.remove(peerId);
                continue;
            }
            try {
                Frame askAlive = new Frame(MessageType.ASK_ALIVE, encodedServerId, peerId, "");
                sendFrame(conn, askAlive);
            } catch (IOException e) { conn.close(); }
        }
    }

    private boolean isClientLocal(int id) {
        return Utils.isClient(id) && routingTable.getNextHop(id) == id;
    }

    public boolean isRunning() { return isRunning; }

    private void log(String msg, boolean err) {
        if(serverUI != null) serverUI.log(msg, err);
        else if(!err) System.out.println(msg);
        else System.err.println(msg);
    }

    public void stop() {
        isRunning = false;
        try { if (serverSocket != null && !serverSocket.isClosed()) serverSocket.close(); } catch (IOException ignored) {}
        for (Connection conn : neighborConnections.values()) conn.close();
        neighborConnections.clear();
        log("=== SERVER STOPPED ===", false);
    }

    public void printRoutingTable() {
        log("\n=== TABLE DE ROUTAGE ===", false);
        StringBuilder sb = new StringBuilder();
        routingTable.getAllRoutes().forEach(r -> sb.append("Dest: ").append(Utils.formatId(r.destinationId))
                .append(" | Via: ").append(Utils.formatId(r.nextHopId))
                .append(" | Coût: ").append(r.cost).append("\n"));
        log(sb.length() > 0 ? sb.toString() : "Table vide.", false);
        log("========================", false);
    }

    public int getServerId() { return serverId; }

    public List<RoutingTable.RouteEntry> getRoutes() {
        return routingTable.getAllRoutes();
    }

    public Set<Integer> getServerNeighborsIds() {
        return neighborConnections.keySet().stream()
                .filter(id -> !Utils.isClient(id))
                .collect(java.util.stream.Collectors.toSet());
    }

    public List<Integer> getLocalClientsIds() {
        return routingTable.getAllRoutes().stream()
                .filter(r -> r.cost == 0 && Utils.isClient(r.destinationId))
                .map(r -> r.destinationId)
                .collect(java.util.stream.Collectors.toList());
    }
}
