package com.yourorg.network;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Quản lý proxy config cho các accounts.
 */
public class ProxyManager {

    private static final Map<Character, ProxyConfig> proxyConfigs = new ConcurrentHashMap<>();

    public static void setProxyConfig(char accountId, ProxyConfig config) {
        if (config == null) {
            proxyConfigs.remove(accountId);
        } else {
            proxyConfigs.put(accountId, config);
        }
    }

    public static ProxyConfig getProxyConfig(char accountId) {
        return proxyConfigs.get(accountId);
    }

    public static void clearProxyConfig(char accountId) {
        proxyConfigs.remove(accountId);
    }

    public static void clearAllProxyConfigs() {
        proxyConfigs.clear();
    }
}