package tp1.g1.immon.network;

import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class RoutingTable {

    public static class RouteEntry {
        public final int destinationId;
        public final int nextHopId;
        public final int cost;

        public RouteEntry(int destinationId, int nextHopId, int cost) {
            this.destinationId = destinationId;
            this.nextHopId = nextHopId;
            this.cost = cost;
        }
    }

    private final Map<Integer, RouteEntry> table;
    private final int localServerId;

    public RoutingTable(int localServerId) {
        table = new ConcurrentHashMap<>();
        this.localServerId = localServerId;
    }

    public boolean updateRoute(int destId, int nextHopId, int cost) {
        if (table.containsKey(destId)) {
            RouteEntry existingRoute = table.get(destId);

            if(cost < existingRoute.cost) {
                table.put(destId, new RouteEntry(destId, nextHopId, cost));
                return true;
            }
            return false;

        } else {
            table.put(destId, new RouteEntry(destId, nextHopId, cost));
            return true;
        }
    }

    public java.util.List<Integer> invalidateRoutesVia(int deadNodeId) {
        java.util.List<Integer> removedIds = new java.util.ArrayList<>();
        java.util.Iterator<Map.Entry<Integer, RouteEntry>> it = table.entrySet().iterator();

        while (it.hasNext()) {
            Map.Entry<Integer, RouteEntry> entry = it.next();
            if (entry.getValue().destinationId == deadNodeId || entry.getValue().nextHopId == deadNodeId) {
                removedIds.add(entry.getKey());
                it.remove();
            }
        }
        return removedIds;
    }

    public int getNextHop(int destinationId) {
        RouteEntry entry = table.get(destinationId);
        return (entry != null) ?  entry.nextHopId : -1;
    }

    public ArrayList<RouteEntry> getAllRoutes() {
        return new ArrayList<>(table.values());
    }

    public void printTable() {
        System.out.println("=== Table de routage (S" + localServerId + ") ===");
        System.out.printf("%-15s %-15s %-10s%n", "Destination", "Next Hop", "Coût");
        for (RouteEntry entry : table.values()) {
            System.out.printf("%-15d %-15d %-10d%n", entry.destinationId, entry.nextHopId, entry.cost);
        }
        System.out.println("===================================");
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        table.values().forEach(r -> sb.append("Dest: ").append(r.destinationId)
                .append(" | Via: ").append(r.nextHopId)
                .append(" | Coût: ").append(r.cost).append("\n"));
        return sb.length() > 0 ? sb.toString() : "Table vide.";
    }

}
