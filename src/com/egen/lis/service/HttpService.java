package com.egen.lis.service;

import com.egen.lis.JMModel;
import com.egen.lis.modal.ResponseEntity;
import com.egen.lis.modal.TestResultDto;
import com.egen.lis.util.DateUtil;
import com.google.gson.Gson;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Date;
import org.apache.log4j.Logger;

/**
 *
 * @author Rifarur Rahman Mridha
 */
public class HttpService {

   private static final Logger log = Logger.getLogger(JMModel.class);
    private static final HttpClient client = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    
    public static String post(String url, String json) {
        HttpResponse<String> response = post(url, json, null);
        return response == null ? null : response.body();
    }

    public static HttpResponse<String> post(String url, String json, String token) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json; charset=utf-8");
            if (token != null) {
                builder.header("Authorization", "Bearer " + token);
            }
            HttpRequest request = builder.POST(HttpRequest.BodyPublishers.ofString(json)).build();
            return client.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException ioe) {
            log.error(ioe.toString());
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            log.error(ie.toString());
        } catch (IllegalArgumentException iae) {
            log.error("Wrong URL : '" + url + "'");
        }
        return null;
    }
   
    public static void main(String arg[]) throws IOException {
        TestResultDto testResultDto = new TestResultDto();
        testResultDto.setAnalyzerUid("SYSMEX_XN_1000_H1L1");
        testResultDto.setBarcodeUid("S1240228944");
        testResultDto.setAnalyzerAttributeUid("2");
        testResultDto.setAnalyzerAttributeResult("23");
        testResultDto.setAnalyzerAttributeResultUnit("mg");
        testResultDto.setAnalyzerAttributeResultAt(DateUtil.getDate(new Date(), "dd-MMM-yyyy HH:mm:ss"));

        String jsonString = new Gson().toJson(testResultDto);

        HttpService example = new HttpService();
        log.info(jsonString);
        String response = example.post(API_URI.TEST_RESULT_URI, jsonString);
        log.info(response);
        ResponseEntity responseEntity = new Gson().fromJson(response, ResponseEntity.class);
        log.info(responseEntity.getMessage());
    }

}
