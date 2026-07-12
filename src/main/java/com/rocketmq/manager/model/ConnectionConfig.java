package com.rocketmq.manager.model;

import java.util.LinkedHashMap;
import java.util.Map;

public class ConnectionConfig {
    private String name;
    private String nameServer;
    private boolean authEnabled;
    private String accessKey;
    private String secretKey;
    private boolean useTLS;
    private boolean nsConfigEnabled;
    private Map<String, String> kvConfig = new LinkedHashMap<>();

    public ConnectionConfig() {}

    public ConnectionConfig(String name, String nameServer) {
        this.name = name;
        this.nameServer = nameServer;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getNameServer() { return nameServer; }
    public void setNameServer(String nameServer) { this.nameServer = nameServer; }

    public boolean isAuthEnabled() { return authEnabled; }
    public void setAuthEnabled(boolean authEnabled) { this.authEnabled = authEnabled; }

    public String getAccessKey() { return accessKey; }
    public void setAccessKey(String accessKey) { this.accessKey = accessKey; }

    public String getSecretKey() { return secretKey; }
    public void setSecretKey(String secretKey) { this.secretKey = secretKey; }

    public boolean isUseTLS() { return useTLS; }
    public void setUseTLS(boolean useTLS) { this.useTLS = useTLS; }

    public boolean isNsConfigEnabled() { return nsConfigEnabled; }
    public void setNsConfigEnabled(boolean nsConfigEnabled) { this.nsConfigEnabled = nsConfigEnabled; }

    public Map<String, String> getKvConfig() { return kvConfig; }
    public void setKvConfig(Map<String, String> kvConfig) { this.kvConfig = kvConfig != null ? kvConfig : new LinkedHashMap<>(); }

    @Override
    public String toString() {
        return name + " (" + nameServer + ")";
    }
}
