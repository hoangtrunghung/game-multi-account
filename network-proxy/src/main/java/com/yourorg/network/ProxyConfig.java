package com.yourorg.network;

/**
 * Cấu hình proxy cho account.
 */
public class ProxyConfig {

    public enum Type { DIRECT, HTTP, SOCKS }

    private Type type = Type.DIRECT;
    private String host;
    private int port;

    public ProxyConfig() {
    }

    public ProxyConfig(Type type, String host, int port) {
        this.type = type;
        this.host = host;
        this.port = port;
    }

    public Type getType() {
        return type;
    }

    public void setType(Type type) {
        this.type = type;
    }

    public String getHost() {
        return host;
    }

    public void setHost(String host) {
        this.host = host;
    }

    public int getPort() {
        return port;
    }

    public void setPort(int port) {
        this.port = port;
    }

    /**
     * Kiểm tra xem proxy có phải là DIRECT không.
     */
    public boolean isDirect() {
        return type == Type.DIRECT;
    }

    @Override
    public String toString() {
        return type + (isDirect() ? "" : " (" + host + ":" + port + ")");
    }
}