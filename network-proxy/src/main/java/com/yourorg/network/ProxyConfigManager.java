package com.yourorg.network;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Quản lý proxy config cho các accounts.
 * Lưu trữ và truy xuất proxy config dựa trên account ID.
 */
public class ProxyConfigManager {

    private static final Map<Character, ProxyConfig> proxyConfigs = new ConcurrentHashMap<>();

    /**
     * Đặt proxy config cho một account.
     *
     * @param accountId ID của account (character)
     * @param config Proxy config cần đặt (null để xóa)
     */
    public static void setProxyConfig(char accountId, ProxyConfig config) {
        if (config == null) {
            proxyConfigs.remove(accountId);
        } else {
            proxyConfigs.put(accountId, config);
        }
    }

    /**
     * Lấy proxy config cho một account.
     *
     * @param accountId ID của account (character)
     * @return ProxyConfig hoặc null nếu không có
     */
    public static ProxyConfig getProxyConfig(char accountId) {
        return proxyConfigs.get(accountId);
    }

    /**
     * Xóa proxy config cho một account.
     *
     * @param accountId ID của account (character)
     */
    public static void clearProxyConfig(char accountId) {
        proxyConfigs.remove(accountId);
    }

    /**
     * Xóa tất cả proxy configs.
     */
    public static void clearAllProxyConfigs() {
        proxyConfigs.clear();
    }

    /**
     * Kiểm tra xem account có proxy config không.
     *
     * @param accountId ID của account (character)
     * @return true nếu có proxy config, false nếu không
     */
    public static boolean hasProxyConfig(char accountId) {
        return proxyConfigs.containsKey(accountId);
    }
}