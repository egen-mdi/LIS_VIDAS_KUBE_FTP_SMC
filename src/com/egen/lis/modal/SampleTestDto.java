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
public class SampleTestDto {

  private String barcodeUid;
  private String analyzerAttributeUid;
  private String analyzerAttributeResult;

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
}
