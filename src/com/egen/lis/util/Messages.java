package com.egen.lis.util;

import com.egen.lis.JModem;
import com.egen.lis.modal.TestAttributeInfo;
import com.egen.lis.modal.TestResultInfo;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import org.apache.log4j.Logger;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.Locale;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

public class Messages extends Codes {

    private static final Logger log = Logger.getLogger(Messages.class);
    
    public static KubeResult readKubeResult(byte[] xml) throws Exception {

        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();

        Document document = factory.newDocumentBuilder()
                .parse(new ByteArrayInputStream(xml));

        Element root = document.getDocumentElement();

        Element order = (Element) root
                .getElementsByTagName("testOrder")
                .item(0);

        Element test = (Element) order
                .getElementsByTagName("test")
                .item(0);

        KubeResult kubeResult = new KubeResult();

        kubeResult.sampleId = order
                .getElementsByTagName("specimenIdentifier")
                .item(0)
                .getTextContent()
                .trim();

        kubeResult.testName = test
                .getElementsByTagName("testIdentifier")
                .item(0)
                .getTextContent()
                .trim();

        NodeList units = test.getElementsByTagName("unit");

        if (units.getLength() > 0) {
            kubeResult.unit = units.item(0).getTextContent().trim();
        } else {
            kubeResult.unit = "";
        }

        String value = test
                .getElementsByTagName("value")
                .item(0)
                .getTextContent()
                .trim();

        kubeResult.result = resultValue(value, kubeResult.unit);

        kubeResult.resultDateTime = test
                .getElementsByTagName("resultDateTime")
                .item(0)
                .getTextContent()
                .trim();

        NodeList processingIds = root.getElementsByTagName(
                "processingIdentifier"
        );

        String processingIdentifier = "";

        if (processingIds.getLength() > 0) {
            processingIdentifier = processingIds.item(0)
                    .getTextContent()
                    .trim();
        }

        kubeResult.classification = classify(
                kubeResult.sampleId,
                processingIdentifier,
                kubeResult.testName
        );

        NodeList statuses = test.getElementsByTagName("resultStatus");

        String resultStatus = "F";

        if (statuses.getLength() > 0) {
            resultStatus = statuses.item(0)
                    .getTextContent()
                    .trim();
        }

        if ("PATIENT".equals(kubeResult.classification)) {
            if ("X".equalsIgnoreCase(resultStatus)) {
                log.error("Sample " + kubeResult.sampleId + ", test " + kubeResult.testName
                        + " : resultStatus X (order cannot be done), result not sent");
                kubeResult.classification = "NO_RESULT";
            } else if ("I".equalsIgnoreCase(kubeResult.result)) {
                log.error("Sample " + kubeResult.sampleId + ", test " + kubeResult.testName
                        + " : no result value (I), result not sent");
                kubeResult.classification = "NO_RESULT";
            }
        }

        return kubeResult;
    }

    private static String resultValue(String value, String unit) {

        String[] parts = value.split("\\|", -1);
        String number = parts[0].trim();
        String interpretation = parts.length > 1 ? parts[1].trim() : "";

        if (!unit.isEmpty()) {
            return number;
        }
        return interpretation.isEmpty() ? number : interpretation;
    }

    private static String classify(
            String sampleId,
            String processingIdentifier,
            String testIdentifier
    ) {

        String id = sampleId.trim().toUpperCase(Locale.ROOT);

        if (id.matches("^C[0-9]+ \\d{6}-[02]$")) {
            return "CONTROL";
        }

        if ("Q".equalsIgnoreCase(processingIdentifier)
                || id.startsWith("QC")
                || "QCV".equalsIgnoreCase(testIdentifier)) {
            return "QC";
        }

        return "PATIENT";
    }
    
    public static TestResultInfo toTestResultInfo(
        KubeResult kubeResult,
        String machineId
) {

    Date performDate = DateUtil.getDate(
            kubeResult.resultDateTime,
            "yyyyMMddHHmmss"
    );

    TestResultInfo testResultInfo = new TestResultInfo();

    testResultInfo.setMachineId(machineId);
    testResultInfo.setSampleUid(kubeResult.sampleId);
    testResultInfo.setTestAttributeName(kubeResult.testName);
    testResultInfo.setTestResult(kubeResult.result);
    testResultInfo.setTestResultUnit(kubeResult.unit);
    testResultInfo.setPerformDate(performDate);
    testResultInfo.setResultDate(
            DateUtil.getDate(performDate, "yyyy-MM-dd HH:mm:ss")
    );

    return testResultInfo;
}
    
        // Build the ISO-8859-1 <lisMessage> analysis-request XML for one barcode
    public static String buildOrderXml(String barcode, List<TestAttributeInfo> tests) {
        String now = new SimpleDateFormat("yyyyMMddHHmmss").format(new Date());
        StringBuilder x = new StringBuilder();
        x.append("<?xml version=\"1.0\" encoding=\"ISO-8859-1\"?>\n");
        x.append("<lisMessage xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" ")
         .append("xsi:noNamespaceSchemaLocation=\"ASTM.xsd\">\n");
        x.append("  <header>\n");
        x.append("    <version>1394-97</version>\n");
        x.append("    <dateTime>").append(now).append("</dateTime>\n");
        x.append("  </header>\n");
        x.append("  <request>\n");
        x.append("    <patientInformation></patientInformation>\n");   // patient fields optional
        x.append("    <testOrder>\n");
        x.append("      <specimen>\n");
        x.append("        <specimenIdentifier>").append(barcode).append("</specimenIdentifier>\n"); // MANDATORY
        x.append("      </specimen>\n");
        for (TestAttributeInfo t : tests) {
            x.append("      <test>\n");
            x.append("        <universalIdentifier>\n");
            x.append("          <testIdentifier>").append(t.getTestAttributeUid()).append("</testIdentifier>\n"); // MANDATORY (VIDAS code)
            x.append("        </universalIdentifier>\n");
            x.append("      </test>\n");
        }
        x.append("    </testOrder>\n");
        x.append("  </request>\n");
        x.append("</lisMessage>\n");
        return x.toString();
    }

    public static void main(String[] arg) {
         String[] assayCode = {"1069", "1023", "1021", "1065", "2000", "1027", "1103", "1066", "1075", "1023", "1021", "1065", "2000", "1027", "1103", "1066", "1075", "1023", "1021", "1065", "2000", "1027", "1103", "1066", "1075", "1023", "1021", "1065", "2000", "1027", "1103", "1066", "1075", "1023", "1021", "1065", "2000", "1027", "1103", "1066", "1075"};
    }
}
































//package com.egen.lis.util;
//
///*
// * To change this template, choose Tools | Templates
// * and open the template in the editor.
// */
//import com.egen.lis.JModem;
//import com.egen.lis.modal.TestAttributeInfo;
//import com.egen.lis.modal.TestResultInfo;
//import java.text.SimpleDateFormat;
//import java.util.Date;
//import java.util.List;
//import org.apache.log4j.Logger;
//
///**
// *
// * @author Admin
// */
//public class Messages extends Codes {
//
//    private static Logger log = Logger.getLogger(Messages.class);
//
//    public static String msgHeader() {
//        String message = "" + "1" + C_MSG_HEAD + C_BAR + C_BS + C_PIE + C_AND + C_BAR + C_BAR + C_BAR + "LIS HOST" + C_BAR + C_BAR + C_BAR + C_BAR + C_BAR + "ACCESS" + C_PIE + "901894" + C_BAR + C_BAR + "P" + C_BAR + "1" + C_BAR + C_CR + C_ETX;
//        return message;
//    }
//
//    public static String msgPatientInfo() {
//        String message = "" + "2" + C_MSG_PATIENT + C_BAR + "1" + C_BAR + "" + C_BAR + C_BAR + C_BAR + C_PIE + C_PIE + C_PIE + C_PIE + C_PIE + C_BAR + C_BAR + "19430421" + C_BAR + "F" + C_BAR + C_BAR + C_CR + C_ETX;
//        return message;
//    }
//
//    public static String msgTestOrder(String sampleNo, List<TestAttributeInfo> testAttributeInfoList) {
//        StringBuilder attributeName = new StringBuilder();
//        String message = "" + "3" + C_MSG_ORDER + C_BAR + "1" + C_BAR + sampleNo + filledUp(C_BAR, 2);
//        for (int i = 0; i < testAttributeInfoList.size(); i++) {
//            if (i == 0) {
//                message += filledUp(C_PIE, 3) + testAttributeInfoList.get(i).getTestAttributeUid();
//                attributeName.append(testAttributeInfoList.get(i).getTestAttributeName());
//                log.info(" Attribute Name : " + attributeName);
//            } else {
//                message += C_BS + filledUp(C_PIE, 3) + testAttributeInfoList.get(i).getTestAttributeUid();
//                attributeName.append(",").append(testAttributeInfoList.get(i).getTestAttributeName());
//                log.info(" Multiple Attribute Name : " + attributeName);
//            }
//        }
//
//        SimpleDateFormat format = new SimpleDateFormat("hh:mm:ss a");
//        Date now = new Date();
//        String orderTime = format.format(now);
//        log.info("Order Time : " + orderTime);
//        JModem.modelTestSampleLog.addRow(new Object[]{sampleNo, attributeName.toString(), orderTime});
//        message += C_BAR + "R" + filledUp(C_BAR, 6) + "A" + filledUp(C_BAR, 4) + 1 + filledUp(C_BAR, 10) + "O" + C_CR + C_ETX;
//        JModem.barSample++;
//        return message;
//    }
//
//    public static String msgTerminalNeg() {
//        String message = "" + C_MSG_TERMINATION + C_BAR + "1" + C_BAR + "I" + C_CR + C_ETX;
//        log.info(message);
//
//        return message;
//    }
//
//    public static String msgTerminal() {
//        String message = "" + C_MSG_TERMINATION + C_BAR + "1" + C_BAR + "F" + C_CR + C_ETX;
//
//        return message;
//    }
//
//    public static TestResultInfo testResult(String[] testResultMsg) {
//        TestResultInfo testResultInfo = new TestResultInfo();
//        testResultInfo.setTestAttributeName(testResultMsg[2].replace('^', '@').split("@")[3]);
//        testResultInfo.setTestResult(testResultMsg[3].trim());
//        testResultInfo.setTestResultUnit(testResultMsg[4].trim());
//        testResultInfo.setPerformDate(DateUtil.getDate(testResultMsg[12].trim(), "yyyyMMddHHmmss"));
//        testResultInfo.setResultDate(DateUtil.getDate(testResultInfo.getPerformDate(), "yyyy-MM-dd HH:mm:ss"));
//        return testResultInfo;
//    }
//
//    public static void main(String[] arg) {
//        String[] assayCode = {"1069", "1023", "1021", "1065", "2000", "1027", "1103", "1066", "1075", "1023", "1021", "1065", "2000", "1027", "1103", "1066", "1075", "1023", "1021", "1065", "2000", "1027", "1103", "1066", "1075", "1023", "1021", "1065", "2000", "1027", "1103", "1066", "1075", "1023", "1021", "1065", "2000", "1027", "1103", "1066", "1075"};
//    }
//}
