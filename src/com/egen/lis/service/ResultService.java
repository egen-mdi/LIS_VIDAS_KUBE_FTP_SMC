package com.egen.lis.service;

import com.egen.lis.JModem;
import com.egen.lis.modal.ResponseEntity;
import com.egen.lis.modal.TestResultDto;
import com.egen.lis.modal.TestResultInfo;
import com.google.gson.Gson;
import java.text.SimpleDateFormat;
import org.apache.log4j.Logger;
import java.net.http.HttpResponse;

public class ResultService {
    private static final Logger log = Logger.getLogger(ResultService.class);
    private static final Gson GSON = new Gson();
    
        public static boolean saveResult(TestResultInfo testResultInfo) {
        TestResultDto testResultDto = new TestResultDto();
        testResultDto.setAnalyzerUid(testResultInfo.getMachineId());
        testResultDto.setBarcodeUid(testResultInfo.getSampleUid());
        testResultDto.setAnalyzerAttributeUid(testResultInfo.getTestAttributeName());
        testResultDto.setAnalyzerAttributeName(testResultInfo.getTestAttributeName());
        testResultDto.setAnalyzerAttributeResult(testResultInfo.getTestResult());
        testResultDto.setAnalyzerAttributeResultUnit(testResultInfo.getTestResultUnit());
        testResultDto.setAnalyzerAttributeResultAt(testResultInfo.getResultDate());

        String payLoad = GSON.toJson(testResultDto);
        log.info("Result request : " + payLoad);
        boolean isSaved = false;
        String token = AuthService.getToken();
        if (token == null) {
            log.error("No valid token, result not sent");
        } else {
            HttpResponse<String> response = HttpService.post(API_URI.TEST_RESULT_URI, payLoad, token);
            if (response == null) {
                log.error("LIS server did not answer, result not sent");
            } else if (response.statusCode() == 401 || response.statusCode() == 403) {
                log.error("Not accepted (" + response.statusCode() + ") : " + response.body()
                        + ", result not sent, a new token is requested next time");
                AuthService.clearToken();
            } else {
                log.info("Result response : " + response.body());
                ResponseEntity responseEntity = GSON.fromJson(response.body(), ResponseEntity.class);
                isSaved = responseEntity != null && "201".equals(responseEntity.getHttpStatusCode());
                if (!isSaved) {
                    log.error("Result not saved : status " + response.statusCode() + ", " + response.body());
                }
            }
        }
        String resultSend = isSaved ? "Send" : "Not Send";
        String processDateTime = new SimpleDateFormat("dd MMM yyyy hh:mm:ss a").format(testResultInfo.getPerformDate());
        JModem.modelResultLog.addRow(new Object[]{testResultInfo.getSampleUid(), testResultInfo.getTestAttributeName(),
            testResultInfo.getTestResult(), processDateTime, resultSend});
        return isSaved;
    }
}
