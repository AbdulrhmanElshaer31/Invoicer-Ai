package controller;

import java.io.*;
import java.util.Properties;

public class SessionManager {
    private static SessionManager instance;
    private static final String SESSION_FILE = "session.properties";
    private String token;
    private AuthController.User user;

    private SessionManager() {
        loadSession();
    }

    public static SessionManager getInstance() {
        if (instance == null) {
            instance = new SessionManager();
        }
        return instance;
    }

    private void loadSession() {
        try {
            File file = new File(SESSION_FILE);
            if (file.exists()) {
                Properties props = new Properties();
                props.load(new FileInputStream(file));
                this.token = props.getProperty("token");
                if (this.token != null && !this.token.isEmpty()) {
                    this.user = new AuthController.User();
                    this.user.userId = Integer.parseInt(props.getProperty("userId", "0"));
                    this.user.email = props.getProperty("email", "");
                    this.user.name = props.getProperty("name", "");
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void saveSession() {
        try {
            Properties props = new Properties();
            if (token != null && user != null) {
                props.setProperty("token", token);
                props.setProperty("userId", String.valueOf(user.userId));
                props.setProperty("email", user.email);
                props.setProperty("name", user.name);
            }
            props.store(new FileOutputStream(SESSION_FILE), "User Session");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public String getToken() { return token; }

    public void setToken(String token) {
        this.token = token;
        saveSession();
    }

    public AuthController.User getUser() { return user; }

    public void setUser(AuthController.User user) {
        this.user = user;
        saveSession();
    }

    public void logout() {
        token = null;
        user = null;
        new File(SESSION_FILE).delete();
    }

    public boolean isLoggedIn() {
        return token != null && !token.isEmpty();
    }
}
