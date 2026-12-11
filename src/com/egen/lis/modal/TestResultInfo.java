/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package com.egen.lis.modal;

import java.util.Date;

/**
 *
 * @author ati
 */
public class TestResultInfo extends TestAttributeInfo{
    
    
    private String testResult;
    private String testResultUnit;
    private Date performDate;
    private String resultDate;

    public Date getPerformDate() {
        return performDate;
    }

    public void setPerformDate(Date performDate) {
        this.performDate = performDate;
    }

    public String getTestResult() {
        return testResult;
    }

    public void setTestResult(String testResult) {
        this.testResult = testResult;
    }

    public String getTestResultUnit() {
        return testResultUnit;
    }

    public void setTestResultUnit(String testResultUnit) {
        this.testResultUnit = testResultUnit;
    }

    public String getResultDate() {
        return resultDate;
    }

    public void setResultDate(String resultDate) {
        this.resultDate = resultDate;
    }

}
