package com.egen.lis.service;

import com.egen.lis.modal.ResponseEntity;
import com.egen.lis.modal.SampleTestDto;
import com.egen.lis.modal.TestAttributeInfo;
import com.egen.lis.modal.TestOrderDto;
import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.List;
import org.apache.log4j.Logger;
import java.net.http.HttpResponse;
/**
 *
 * @author Rifarur Rahman Mridha
 */
public class OrderService {

    private static final Logger log = Logger.getLogger(OrderService.class);
    private static final Gson GSON = new Gson();

        public static List<TestAttributeInfo> testAttributeList(String machineID, String sampleNo) throws OrderServiceException {
        TestOrderDto testOrderDto = new TestOrderDto();
        testOrderDto.setAnalyzerUid(machineID);
        testOrderDto.setBarcodeUid(sampleNo);
        String payLoad = GSON.toJson(testOrderDto);
        log.info("Order request : " + payLoad);
        String token = AuthService.getToken();
        if (token == null) {
            throw new OrderServiceException("No Valid Token");
        }
        HttpResponse<String> response = HttpService.post(API_URI.TEST_ORDER_URI, payLoad, token);
        if (response == null) {
            throw new OrderServiceException("LIS Server Down");
        }
        log.info("Order response : " + response.body());
        if (response.statusCode() == 401 || response.statusCode() == 403) {
            log.error("Not accepted (" + response.statusCode() + ") : " + response.body()
                    + ", a new token is requested next time");
            AuthService.clearToken();
            throw new OrderServiceException("LIS Not Accepted");
        }
        ResponseEntity responseEntity = GSON.fromJson(response.body(), ResponseEntity.class);
        if (responseEntity == null || !"200".equals(responseEntity.getHttpStatusCode())) {
            log.error("Order API error : status " + response.statusCode() + ", " + response.body());
            throw new OrderServiceException("LIS Server Error");
        }
        List<TestAttributeInfo> testAttributeInfoList = new ArrayList<>();
        if (responseEntity.getData() != null) {
            for (SampleTestDto sampleTestDto : responseEntity.getData()) {
                TestAttributeInfo attributeInfo = new TestAttributeInfo();
                attributeInfo.setSampleUid(sampleNo);
                attributeInfo.setTestAttributeUid(sampleTestDto.getAnalyzerAttributeUid());
                attributeInfo.setTestAttributeName(sampleTestDto.getAnalyzerAttributeResult());
                testAttributeInfoList.add(attributeInfo);
            }
        }
        return testAttributeInfoList;
    }

    public static void main(String[] arg) {
        try {
            testAttributeList("BIOCHEM_FC200_L1M1", "1000000001");
        } catch (OrderServiceException e) {
            log.error(e.getMessage());
        }
    }
}