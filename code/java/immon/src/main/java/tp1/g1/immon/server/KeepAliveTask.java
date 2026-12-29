package tp1.g1.immon.server;

public class KeepAliveTask implements Runnable{

    private final ServerNode serverNode;
    private final int checkIntervalMs = 10000;
    private final int timeoutMs = 20000;

    public KeepAliveTask(ServerNode serverNode) {
        this.serverNode = serverNode;
    }

    @Override
    public void run() {
        System.out.println("[MONITORING] Tâche de surveillance démarrée.");
        try {
            while (serverNode.isRunning()) {
                Thread.sleep(checkIntervalMs);
                serverNode.performKeepAliveChecks(timeoutMs);
            }
        } catch (InterruptedException e) {
            System.out.println("[MONITORING] Tâche de surveillance arrêtée.");
            Thread.currentThread().interrupt();
        }
    }

}
