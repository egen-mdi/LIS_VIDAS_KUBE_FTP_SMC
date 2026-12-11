/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.egen.lis.modal;

/**
 *
 * @author Admin
 */
public class TestResultDto {
    
  private String analyzerUid;
  private String barcodeUid;
  private String analyzerAttributeUid;
  private String analyzerAttributeName;
  private String analyzerAttributeResult;
  private String analyzerAttributeResultUnit;
  private String analyzerAttributeResultAt;

    public String getAnalyzerUid() {
        return analyzerUid;
    }

    public void setAnalyzerUid(String analyzerUid) {
        this.analyzerUid = analyzerUid;
    }

    public String getBarcodeUid() {
        return barcodeUid;
    }

    public void setBarcodeUid(String barcodeUid) {
        this.barcodeUid = barcodeUid;
    }

    public String getAnalyzerAttributeUid() {
        return analyzerAttributeUid;
    }

    public void setAnalyzerAttributeUid(String analyzerAttributeUid) {
        this.analyzerAttributeUid = analyzerAttributeUid;
    }

    public String getAnalyzerAttributeResult() {
        return analyzerAttributeResult;
    }

    public void setAnalyzerAttributeResult(String analyzerAttributeResult) {
        this.analyzerAttributeResult = analyzerAttributeResult;
    }

    public String getAnalyzerAttributeResultUnit() {
        return analyzerAttributeResultUnit;
    }

    public void setAnalyzerAttributeResultUnit(String analyzerAttributeResultUnit) {
        this.analyzerAttributeResultUnit = analyzerAttributeResultUnit;
    }

    public String getAnalyzerAttributeResultAt() {
        return analyzerAttributeResultAt;
    }

    public void setAnalyzerAttributeResultAt(String analyzerAttributeResultAt) {
        this.analyzerAttributeResultAt = analyzerAttributeResultAt;
    }

    public String getAnalyzerAttributeName() {
        return analyzerAttributeName;
    }

    public void setAnalyzerAttributeName(String analyzerAttributeName) {
        this.analyzerAttributeName = analyzerAttributeName;
    }
  
  
}
