package com.novaid.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private String version = "0.1.0";
    private String environment = "dev";
    private final Cors cors = new Cors();
    private final Storage storage = new Storage();
    private final Frontend frontend = new Frontend();
    private final Recovery recovery = new Recovery();
    private final Auth auth = new Auth();

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public String getEnvironment() {
        return environment;
    }

    public void setEnvironment(String environment) {
        this.environment = environment;
    }

    public Cors getCors() {
        return cors;
    }

    public Storage getStorage() {
        return storage;
    }

    public Frontend getFrontend() {
        return frontend;
    }

    public Recovery getRecovery() {
        return recovery;
    }

    public Auth getAuth() {
        return auth;
    }

    public static class Auth {
        private int loginWindowMinutes = 5;
        private int maxFailedLoginAttemptsPerIp = 15;
        private int registerWindowMinutes = 15;
        private int maxRegisterAttemptsPerIp = 20;
        private boolean trustForwardedHeaders = false;

        public int getLoginWindowMinutes() {
            return loginWindowMinutes;
        }

        public void setLoginWindowMinutes(int loginWindowMinutes) {
            this.loginWindowMinutes = loginWindowMinutes;
        }

        public int getMaxFailedLoginAttemptsPerIp() {
            return maxFailedLoginAttemptsPerIp;
        }

        public void setMaxFailedLoginAttemptsPerIp(int maxFailedLoginAttemptsPerIp) {
            this.maxFailedLoginAttemptsPerIp = maxFailedLoginAttemptsPerIp;
        }

        public int getRegisterWindowMinutes() {
            return registerWindowMinutes;
        }

        public void setRegisterWindowMinutes(int registerWindowMinutes) {
            this.registerWindowMinutes = registerWindowMinutes;
        }

        public int getMaxRegisterAttemptsPerIp() {
            return maxRegisterAttemptsPerIp;
        }

        public void setMaxRegisterAttemptsPerIp(int maxRegisterAttemptsPerIp) {
            this.maxRegisterAttemptsPerIp = maxRegisterAttemptsPerIp;
        }

        public boolean isTrustForwardedHeaders() {
            return trustForwardedHeaders;
        }

        public void setTrustForwardedHeaders(boolean trustForwardedHeaders) {
            this.trustForwardedHeaders = trustForwardedHeaders;
        }
    }

    public static class Recovery {
        private int duplicateCooldownMinutes = 30;
        private int maxPendingPerFinder = 3;
        private int rateLimitWindowMinutes = 15;
        private int maxSubmissionsPerItemWindow = 10;

        public int getDuplicateCooldownMinutes() {
            return duplicateCooldownMinutes;
        }

        public void setDuplicateCooldownMinutes(int duplicateCooldownMinutes) {
            this.duplicateCooldownMinutes = duplicateCooldownMinutes;
        }

        public int getMaxPendingPerFinder() {
            return maxPendingPerFinder;
        }

        public void setMaxPendingPerFinder(int maxPendingPerFinder) {
            this.maxPendingPerFinder = maxPendingPerFinder;
        }

        public int getRateLimitWindowMinutes() {
            return rateLimitWindowMinutes;
        }

        public void setRateLimitWindowMinutes(int rateLimitWindowMinutes) {
            this.rateLimitWindowMinutes = rateLimitWindowMinutes;
        }

        public int getMaxSubmissionsPerItemWindow() {
            return maxSubmissionsPerItemWindow;
        }

        public void setMaxSubmissionsPerItemWindow(int maxSubmissionsPerItemWindow) {
            this.maxSubmissionsPerItemWindow = maxSubmissionsPerItemWindow;
        }
    }

    public static class Frontend {
        private String baseUrl = "http://localhost:5173";

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }
    }

    public static class Storage {
        private String uploadDir = "uploads/items";

        public String getUploadDir() {
            return uploadDir;
        }

        public void setUploadDir(String uploadDir) {
            this.uploadDir = uploadDir;
        }
    }

    public static class Cors {
        private List<String> allowedOrigins = List.of("http://localhost:5173");

        public List<String> getAllowedOrigins() {
            return allowedOrigins;
        }

        public void setAllowedOrigins(List<String> allowedOrigins) {
            this.allowedOrigins = allowedOrigins;
        }
    }
}
