package tp1.g1.immon.core;

public enum MessageType {

    SEND_MESSAGE(0),
    IS_ALIVE(1),
    ASK_CLIENTS(2),
    DISTRIBUTE_MSG(20),
    ROUTE_FRAME(21),
    ASK_ALIVE(22),
    UNKNOWN_DST(23),
    DEAD_CLIENT(24),
    NEW_CLIENT(25),
    LINK_UPDATE(26),
    HELLO_DISCOVERY(27),
    DEAD_SERVER(28),
    MSG_ACK(29);

    private final int id;

    MessageType(int id) {
        this.id = id;
    }

    public int getId() {
        return id;
    }

    public static MessageType fromId(int id) {
        for(MessageType mt : values()) {
            if(mt.id == id) return mt;
        }

        return null;
    }
}
