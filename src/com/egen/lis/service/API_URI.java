package com.egen.lis.service;

import java.util.Properties;

public class API_URI {

    public static String TEST_ORDER_URI = "";
    public static String TEST_RESULT_URI = "";
    public static String AUTH_URI = "";

    /**
     * One base URI (e.g. http://192.168.10.127/api/v1) for all three APIs.
     */
    public static void load(Properties prop) {
        String baseUri = prop.getProperty("ApiBaseUri", "");
        TEST_ORDER_URI = baseUri.isEmpty() ? "" : baseUri + "/lis/analyzer-test/order";
        TEST_RESULT_URI = baseUri.isEmpty() ? "" : baseUri + "/lis/analyzer-test/result";
        AUTH_URI = baseUri.isEmpty() ? "" : baseUri + "/authentication/authenticate";
    }
}
