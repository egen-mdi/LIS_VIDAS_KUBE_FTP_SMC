package com.egen.lis.service;

import com.egen.lis.modal.Login;
import com.egen.lis.modal.LoginResponse;
import com.egen.lis.util.Authentication;
import com.google.gson.Gson;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.http.HttpResponse;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Properties;
import org.apache.log4j.Logger;

public class AuthService {

    private static final Logger log = Logger.getLogger(AuthService.class);
    private static final Gson GSON = new Gson();
    private static final String CONFIG_FILE = "brokerConfig.properties";
    private static final String DATE_FORMAT = "yyyy-MM-dd HH:mm:ss";

    public static boolean loginRefused = false;
    public static String loginError = null;

    private static String user = "";
    private static String password = "";
    private static String token = null;
    private static Date tokenExpiry = null;
        private static String branchId = "";
    private static String buildingId = "";

    public static void load(Properties prop) {
        if (prop.getProperty("ApiUser") != null) {
            user = Authentication.decryption(prop.getProperty("ApiUser"));
        }
        if (prop.getProperty("ApiPassword") != null) {
            password = Authentication.decryption(prop.getProperty("ApiPassword"));
        }
        branchId = prop.getProperty("ApiBranchId", "");        // NEW
        buildingId = prop.getProperty("ApiBuildingId", "");    // NEW
        if (prop.getProperty("ApiToken") != null && prop.getProperty("ApiTokenExpiry") != null) {
            try {
                token = Authentication.decryption(prop.getProperty("ApiToken"));
                //token = prop.getProperty("ApiToken");
                tokenExpiry = new SimpleDateFormat(DATE_FORMAT).parse(prop.getProperty("ApiTokenExpiry"));
            } catch (Exception e) {
                token = null;
                tokenExpiry = null;
            }
        }
    }

    public static synchronized String getToken() {
        if (token != null && tokenExpiry != null && tokenExpiry.after(new Date())) {
            return token;
        }
        return login();
    }

    public static synchronized void clearToken() {
        token = null;
        tokenExpiry = null;
    }

    private static String login() {
        loginRefused = false;
        loginError = null;
        Login login = new Login();
        login.setUsername(user);
        login.setPassword(password);
        if (branchId != null && !branchId.isEmpty()) {       // NEW
            login.setBranchId(branchId);
        }
        if (buildingId != null && !buildingId.isEmpty()) {   // NEW
            login.setBuildingId(buildingId);
        }
        log.info("Requesting new token from Broker");         // CHANGED (was "Login to " + URL)
        HttpResponse<String> response = HttpService.post(API_URI.AUTH_URI, GSON.toJson(login), null);
        if (response == null) {
            loginError = "No Ans From LIS";                   // CHANGED (was "No answer from " + URL)
        } else if (response.statusCode() != 200) {
            loginRefused = response.statusCode() == 403;
            loginError = "HTTP " + response.statusCode() + " : " + response.body();
        } else {
            LoginResponse answer = GSON.fromJson(response.body(), LoginResponse.class);
            if (answer == null || answer.getAccessToken() == null || answer.getExpiresIn() == null) {
                loginError = "No access_token / expires_in : " + response.body();
            } else {
                token = answer.getAccessToken();
                tokenExpiry = new Date(System.currentTimeMillis() + answer.getExpiresIn() * 1000L);
                saveToken();
                log.info("New token, valid until " + new SimpleDateFormat(DATE_FORMAT).format(tokenExpiry));
                return token;
            }
        }
        log.error("LIS login failed : " + loginError);
        return null;
    }

    private static void saveToken() {
        Properties prop = new Properties();
        try (FileInputStream in = new FileInputStream(CONFIG_FILE)) {
            prop.load(in);
        } catch (IOException e) {
            log.error("Cannot read " + CONFIG_FILE + " : " + e.getMessage());
            return;
        }
        prop.setProperty("ApiToken", Authentication.encryption(token));
         //prop.setProperty("ApiToken",token );
        prop.setProperty("ApiTokenExpiry", new SimpleDateFormat(DATE_FORMAT).format(tokenExpiry));
        try (FileOutputStream out = new FileOutputStream(CONFIG_FILE)) {
            prop.store(out, null);
        } catch (IOException e) {
            log.error("Cannot write " + CONFIG_FILE + " : " + e.getMessage());
        }
    }
}