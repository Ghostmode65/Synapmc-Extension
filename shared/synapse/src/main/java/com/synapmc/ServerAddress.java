package com.synapmc;

/** A snapshot of the connected socket address, without performing a DNS lookup. */
public final class ServerAddress {
    public final String address;
    public final String ip;
    public final int port;
    public final String string;

    private ServerAddress(String address, String ip, int port, String string) {
        this.address = address;
        this.ip = ip;
        this.port = port;
        this.string = string;
    }

    public static ServerAddress parse(String value) {
        if (value == null) return null;
        int slash = value.indexOf('/');
        String host = slash < 0 ? "" : value.substring(0, slash);
        String socket = slash < 0 ? value : value.substring(slash + 1);
        int colon = socket.lastIndexOf(':');
        int port = -1;
        if (colon >= 0) {
            try { port = Integer.parseInt(socket.substring(colon + 1)); }
            catch (NumberFormatException ignored) { }
        }
        String ip = port < 0 ? socket : socket.substring(0, colon);
        if (ip.startsWith("[") && ip.endsWith("]")) ip = ip.substring(1, ip.length() - 1);
        if (ip.equals("<unresolved>")) { ip = ""; }
        if (host.isEmpty()) host = ip;
        return new ServerAddress(host, ip, port, value);
    }

    @Override public String toString() { return string; }
}
