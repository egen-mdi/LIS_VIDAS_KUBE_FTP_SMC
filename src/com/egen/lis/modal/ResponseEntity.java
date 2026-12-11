/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.egen.lis.modal;

import java.util.List;

/**
 *
 * @author Admin
 */
public class ResponseEntity {
    
    private String httpStatusCode;
    private String message;
    private List<SampleTestDto> data;
     

    public String getHttpStatusCode() {
        return httpStatusCode;
    }

    public void setHttpStatusCode(String httpStatusCode) {
        this.httpStatusCode = httpStatusCode;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public List<SampleTestDto> getData() {
        return data;
    }

    public void setData(List<SampleTestDto> data) {
        this.data = data;
    }
}
