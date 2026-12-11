package com.egen.lis;

import com.egen.lis.modal.TestAttributeInfo;
import com.egen.lis.modal.TestResultInfo;
import com.egen.lis.service.OrderService;
import com.egen.lis.service.OrderServiceException;
import com.egen.lis.service.ResultService;
import com.egen.lis.util.Codes;
import com.egen.lis.util.KubeResult;
import com.egen.lis.util.Messages;
import java.awt.Color;
import java.io.IOException;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import org.apache.log4j.Logger;
import javax.swing.SwingUtilities;
import com.egen.lis.service.API_URI;
import com.egen.lis.service.AuthService;

public class JMModel extends java.lang.Object {

    private static Logger log = Logger.getLogger(JMModel.class);
    private Socket controlSocket;
    private BufferedReader controlIn;
    private Writer controlOut;
    private static final int CHECK_SECONDS = 20;
    private static final File PROCESSED_FILE = new File("processed_files.txt");
    private final Set<String> processedFiles = new LinkedHashSet<>();
    private String loginError = null;
    private final Object wakeUp = new Object();

    public JMModel() {
        try {
        } catch (Exception ex) {
            log.error("Exception :" + ex.getMessage());
        }
    }
    /**
     * The View
     */
    JModem theGUI;
    protected boolean gotChar;
    private InputStream input;
    private OutputStream output;
    private ServerSocket serverSocket;
    protected static final int BUFSIZE = 1024;
    static byte[] buf = new byte[BUFSIZE];
    byte[] tanArray = new byte[1024];
    protected Thread readThread;
    private java.util.Timer orderTimer;
    static int S_DISCONNECTED = 0, S_CONNECTED = 1;
    volatile int state = S_DISCONNECTED;

    private int noOfSample = 0;
    private int noOfResult = 0;

    /**
     * Constructor
     *
     * @param gui
     */
    public JMModel(JModem gui) {
        theGUI = gui;
    }
    protected boolean standalone = false;

    public void setStandalone(boolean is) {
        standalone = is;
    }

    public boolean isStandalone() {
        return standalone;
    }

    /**
     * Check the API settings and the token, then start the FTP check loop.
     */
    void connect() {
        if (readThread != null && readThread.isAlive()) {
            theGUI.err("The previous connection is still closing. Please try again in a few seconds.");
            return;
        }
        if (API_URI.TEST_RESULT_URI.isEmpty()) {
            theGUI.err("LIS Base URI is not set.\n"
                    + "Please set it in Setting > API Configuration\nand restart the broker.");
            return;
        }
        if (AuthService.getToken() == null) {
            theGUI.err("LIS login failed.\n" + AuthService.loginError + "\n\n"
                    + "Please check Setting > API Configuration.");
            return;
        }
        {
            try {
                serverSocket = new ServerSocket(Integer.parseInt(theGUI.hostPort.getText()));
                loadProcessedFiles();
                theGUI.bidirectionStatus.setText("LIS Connection (On Line)");
                theGUI.bidirectionStatus.setForeground(Color.BLUE.darker().darker());
                theGUI.totalSampleCount.setText("0");
                theGUI.totalSampleCount.setForeground(Color.GREEN.darker().darker());
                theGUI.totalTestResult.setText("0");
                theGUI.totalTestResult.setForeground(Color.GREEN.darker().darker());
//                theGUI.sampleCountNT.setText("0");
                theGUI.sampleCountNT.setForeground(Color.GREEN.darker().darker());
            } catch (IOException e) {
                log.error("IOException:" + e.getMessage());
                theGUI.bidirectionStatus.setText("Error getting to writting");
                return;
            }
        }
        readThread = new Thread(new Runnable() {
            @Override
            public void run() {

                do {
                    try {
                        if (controlSocket == null || controlSocket.isClosed()) {
                            theGUI.hostPortStatus.setText("Waiting");
                            theGUI.hostPortStatus.setForeground(Color.RED.darker());
                            log.info("Broker is connecting to BCI Connect");
                            login();
                            theGUI.hostPortStatus.setText("Open");
                            theGUI.hostPortStatus.setForeground(Color.GREEN.darker().darker());
                        }
                        checkUpload();
                    } catch (IOException ev) {
                        log.error("Exception :" + ev);
                        closeSession();
                    } catch (Exception ea) {
                        log.error("Exception :" + ea);
                        closeSession();
                    }
                    synchronized (wakeUp) {
                        if (state == S_CONNECTED) {
                            try {
                                wakeUp.wait(CHECK_SECONDS * 1000L);
                            } catch (InterruptedException e) {
                                log.info("Wait interrupted");
                            }
                        }
                    }
                } while (state == S_CONNECTED);
                logout();
            }
        });
        state = S_CONNECTED;
        readThread.start();
        orderTimer = new java.util.Timer("order-poll", true);           // ← add
        orderTimer.scheduleAtFixedRate(new java.util.TimerTask() {      // ← add
            @Override
            public void run() {
                drainConfirmedOrders();
            }     // ← add
        }, 20000, 20000);
        theGUI.connect();
    }

    public synchronized void disconnect() {
        state = S_DISCONNECTED;
        if (orderTimer != null) {
            orderTimer.cancel();
            orderTimer = null;
        }
        synchronized (wakeUp) {
            wakeUp.notifyAll();
        }
        log.info("Disconnect requested by user, finishing current work");
    }

    private void loadProcessedFiles() {
        processedFiles.clear();
        try {
            if (PROCESSED_FILE.exists()) {
                for (String line : Files.readAllLines(PROCESSED_FILE.toPath(), StandardCharsets.UTF_8)) {
                    if (!line.trim().isEmpty()) {
                        processedFiles.add(line.trim());
                    }
                }
            }
        } catch (IOException e) {
            log.error("Cannot read " + PROCESSED_FILE + " : " + e.getMessage());
        }
        JModem.modelPreviousFile.setRowCount(0);
        for (String name : processedFiles) {
            JModem.modelPreviousFile.addRow(new Object[]{name});
        }
        showProcessedCount();
        log.info(processedFiles.size() + " file name(s) loaded from " + PROCESSED_FILE);
    }

    private void login() throws IOException {
        controlSocket = new Socket();
        controlSocket.connect(new InetSocketAddress(JModem.ftpIP, Integer.parseInt(JModem.ftpPort.trim())), 10000);
        controlSocket.setSoTimeout(60000);
        controlIn = new BufferedReader(new InputStreamReader(controlSocket.getInputStream(), StandardCharsets.ISO_8859_1));
        controlOut = new OutputStreamWriter(controlSocket.getOutputStream(), StandardCharsets.ISO_8859_1);

        expect(readReply(), 220);
        sendCommand("USER " + JModem.ftpUser);
        expect(readReply(), 331);
        sendCommand("PASS " + JModem.ftpPassword);
        int code = readReply();
        if (code == 530) {
            log.error("BCI Connect refused the login (530): FTP user name or password is incorrect");
            loginError = "BCI Connect refused the login (530).\n"
                    + "The FTP user name or password is incorrect.\n\n"
                    + "Please correct it in Setting > Machine Configuration\n"
                    + "and restart the broker.";
            state = S_DISCONNECTED;
            throw new IOException("Login refused (530)");
        }
        expect(code, 230);
        sendCommand("CWD /upload");
        expect(readReply(), 250);
        sendCommand("TYPE I");
        expect(readReply(), 200);
        log.info("Logged in to BCI Connect, data port " + serverSocket.getLocalPort() + " (active mode)");
    }

    private void checkUpload() throws IOException {
        List<String> uploadFiles = listUpload();
        if (uploadFiles == null) {
            return;
        }
        JModem.modelNewFile.setRowCount(0);
        for (String name : uploadFiles) {
            JModem.modelNewFile.addRow(new Object[]{name});
        }

        List<String> newFiles = new ArrayList<>();
        for (String name : uploadFiles) {
            if (!processedFiles.contains(name)) {
                newFiles.add(name);
            }
        }
        JModem.modelNewFile.setRowCount(0);
        for (String name : newFiles) {
            JModem.modelNewFile.addRow(new Object[]{name});
        }
        log.info("NLST : " + uploadFiles.size() + " file(s) in /upload, " + newFiles.size() + " new");

        for (String name : newFiles) {
            if (state != S_CONNECTED) {
                return;
            }
            byte[] content = transfer("RETR " + name);
            if (content == null) {
                continue;
            }
            // JModem.modelDownloadedFile.addRow(new Object[]{new SimpleDateFormat("HH:mm:ss").format(new Date()), name});
            JModem.modelDownloadedFile.addRow(new Object[]{name});
            for (int i = JModem.modelNewFile.getRowCount() - 1; i >= 0; i--) {
                if (name.equals(JModem.modelNewFile.getValueAt(i, 0))) {
                    JModem.modelNewFile.removeRow(i);
                }
            }
            if (saveFile(name, content)) {
                markProcessed(name);
            }
        }
        cleanUp(uploadFiles);
    }

    private List<String> listUpload() throws IOException {
        byte[] content = transfer("NLST /upload");
        if (content == null) {
            return null;
        }
        List<String> names = new ArrayList<>();
        for (String line : new String(content, StandardCharsets.ISO_8859_1).split("\r?\n")) {
            if (!line.trim().isEmpty()) {
                names.add(line.trim());
            }
        }
        return names;
    }

    private byte[] transfer(String command) throws IOException {
        String pcIP = controlSocket.getLocalAddress().getHostAddress();
        int dataPort = serverSocket.getLocalPort();
        sendCommand("PORT " + pcIP.replace('.', ',') + "," + (dataPort / 256) + "," + (dataPort % 256));
        expect(readReply(), 200);

        sendCommand(command);
        int code = readReply();
        if (code == 550 || code == 451) {
            log.error(command + " refused by BCI Connect (" + code + "), skipped");
            return null;
        }
        if (code == 425) {
            log.error("BCI Connect cannot open the data connection to " + pcIP + ":" + dataPort + " (check the firewall)");
        }
        expect(code, 150, 125);

        ByteArrayOutputStream data = new ByteArrayOutputStream();
        serverSocket.setSoTimeout(30000);
        try (Socket dataSocket = serverSocket.accept()) {
            InputStream in = dataSocket.getInputStream();
            byte[] b = new byte[4096];
            int n;
            while ((n = in.read(b)) != -1) {
                data.write(b, 0, n);
            }
        }
        expect(readReply(), 226, 250);
        return data.toByteArray();
    }

    // === ORDER SENDING (bidirectional) ========================================
    // Called by the 20-sec poll (Phase 4): one barcode -> API -> XML -> STOR /download
    public void placeOrderByBarcode(String analyzerUid, String barcode) throws Exception {
        List<TestAttributeInfo> tests = OrderService.testAttributeList(analyzerUid, barcode);
        if (tests == null || tests.isEmpty()) {
            throw new Exception("No tests returned for barcode " + barcode);
        }
        String xml = Messages.buildOrderXml(barcode, tests);
        byte[] content = xml.getBytes(StandardCharsets.ISO_8859_1);   // NOT UTF-16 (manual p.8)
        String fileName = "egen_order_" + barcode + "_"
                + new SimpleDateFormat("yyyyMMddHHmmss").format(new Date()) + ".xml";

        log.info("Order XML : " + fileName + "\n" + xml);
        storeOrder(fileName, content);
        log.info("Order sent for barcode " + barcode + " -> " + fileName
                + " (" + tests.size() + " test(s))");
    }

    // 20-sec order poll: drain the Confirmed Order table one by one -> API -> XML -> STOR /download
    private void drainConfirmedOrders() {
        if (state != S_CONNECTED) {
            return;
        }
        if (JModem.modelConfirmed.getRowCount() == 0) {
            return;
        }
        // snapshot the pending barcodes, then send each
        List<String> pending = new ArrayList<>();
        for (int i = 0; i < JModem.modelConfirmed.getRowCount(); i++) {
            pending.add((String) JModem.modelConfirmed.getValueAt(i, 1));
        }
        for (final String barcode : pending) {
            if (state != S_CONNECTED) {
                break;
            }
            try {
                placeOrderByBarcode(theGUI.machineID.getText(), barcode);
            } catch (Exception ex) {
                log.error("Order failed for " + barcode + " : " + ex);
                continue;   // leave this one in the list; retry next tick
            }
            // success -> remove it from the Confirmed table (on the EDT) + renumber SL
            SwingUtilities.invokeLater(new Runnable() {
                @Override
                public void run() {
                    for (int i = 0; i < JModem.modelConfirmed.getRowCount(); i++) {
                        if (barcode.equals(JModem.modelConfirmed.getValueAt(i, 1))) {
                            JModem.modelConfirmed.removeRow(i);
                            break;
                        }
                    }
                    for (int i = 0; i < JModem.modelConfirmed.getRowCount(); i++) {
                        JModem.modelConfirmed.setValueAt(i + 1, i, 0);
                    }
                }
            });
        }
    }

    // Short-lived FTP session just for one order (manual p.12). Own sockets, so the
    // permanent result-poll connection (login()/transfer on /upload) is never touched.
    private void storeOrder(String remoteName, byte[] content) throws IOException {
        Socket ctrl = new Socket();
        ctrl.connect(new InetSocketAddress(JModem.ftpIP, Integer.parseInt(JModem.ftpPort.trim())), 10000);
        ctrl.setSoTimeout(60000);
        BufferedReader in = new BufferedReader(new InputStreamReader(ctrl.getInputStream(), StandardCharsets.ISO_8859_1));
        OutputStreamWriter out = new OutputStreamWriter(ctrl.getOutputStream(), StandardCharsets.ISO_8859_1);
        try (ServerSocket dataServer = new ServerSocket(0)) {
            orderExpect(orderReply(in), 220);
            orderSend(out, "USER " + JModem.ftpUser);
            orderExpect(orderReply(in), 331);
            orderSend(out, "PASS " + JModem.ftpPassword);
            orderExpect(orderReply(in), 230);
            orderSend(out, "CWD /download");
            orderExpect(orderReply(in), 250);  // orders -> /download
            orderSend(out, "TYPE I");
            orderExpect(orderReply(in), 200);

            String pcIP = ctrl.getLocalAddress().getHostAddress();
            int dp = dataServer.getLocalPort();
            orderSend(out, "PORT " + pcIP.replace('.', ',') + "," + (dp / 256) + "," + (dp % 256));
            orderExpect(orderReply(in), 200);

            orderSend(out, "STOR " + remoteName);          // file name can be anything (manual p.10)
            int code = orderReply(in);
            if (code != 150 && code != 125) {
                throw new IOException("STOR refused (" + code + ")");
            }
            dataServer.setSoTimeout(30000);
            try (Socket data = dataServer.accept()) {
                data.getOutputStream().write(content);
                data.getOutputStream().flush();
            }                                              // closing the data socket = EOF
            orderExpect(orderReply(in), 226);
            orderSend(out, "QUIT");
        } finally {
            try {
                ctrl.close();
            } catch (IOException ignore) {
            }
        }
    }

    private void orderSend(OutputStreamWriter out, String cmd) throws IOException {
        out.write(cmd + "\r\n");
        out.flush();
        log.info("ORDER > " + maskForLog(cmd));   // never log the password
    }

    private int orderReply(BufferedReader in) throws IOException {
        String line = in.readLine();
        if (line == null) {
            throw new IOException("Order connection closed by BCI Connect");
        }
        if (line.length() >= 4 && line.charAt(3) == '-') {        // multi-line reply
            String c = line.substring(0, 3), l;
            while ((l = in.readLine()) != null) {
                if (l.length() >= 4 && l.startsWith(c) && l.charAt(3) == ' ') {
                    break;
                }
            }
        }
        log.info("ORDER < " + line);
        return Integer.parseInt(line.substring(0, 3));
    }

    private void orderExpect(int code, int... allowed) throws IOException {
        for (int a : allowed) {
            if (code == a) {
                return;
            }
        }
        throw new IOException("Unexpected FTP reply " + code + " (wanted " + Arrays.toString(allowed) + ")");
    }

    private boolean saveFile(String name, byte[] content) {

        try {
            KubeResult kubeResult = Messages.readKubeResult(content);

            log.info("File: " + name
                    + ", Sample: " + kubeResult.sampleId
                    + ", Test: " + kubeResult.testName
                    + ", Type: " + kubeResult.classification);

            if ("CONTROL".equals(kubeResult.classification)
                    || "QC".equals(kubeResult.classification)
                    || "NO_RESULT".equals(kubeResult.classification)) {

                log.info("Skipped " + kubeResult.classification
                        + " result from file: " + name);

                return true;
            }

            TestResultInfo testResultInfo = Messages.toTestResultInfo(
                    kubeResult,
                    theGUI.machineID.getText()
            );

            noOfResult++;
            theGUI.totalTestResult.setText(String.valueOf(noOfResult));
            if (ResultService.saveResult(testResultInfo)) {

                return true;
            }
            if (AuthService.loginRefused) {
                loginError = "LIS login failed.\n" + AuthService.loginError + "\n\n"
                        + "Please check Setting > API Configuration.";
                state = S_DISCONNECTED;
            }
            return false;

        } catch (Exception e) {

            log.error("Cannot process file: " + name, e);

            return false;
        }
    }

    private void markProcessed(String name) {
        processedFiles.add(name);
        try {
            Files.write(PROCESSED_FILE.toPath(), (name + System.lineSeparator()).getBytes(StandardCharsets.UTF_8),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            log.error("Cannot write " + PROCESSED_FILE + " : " + e.getMessage());
        }
        JModem.modelPreviousFile.addRow(new Object[]{name});
        showProcessedCount();
    }

    private void cleanUp(List<String> uploadFiles) {
        if (!processedFiles.retainAll(uploadFiles)) {
            return;
        }
        try {
            Files.write(PROCESSED_FILE.toPath(), processedFiles, StandardCharsets.UTF_8);
        } catch (IOException e) {
            log.error("Cannot write " + PROCESSED_FILE + " : " + e.getMessage());
        }
        JModem.modelPreviousFile.setRowCount(0);
        for (String name : processedFiles) {
            JModem.modelPreviousFile.addRow(new Object[]{name});
        }
        showProcessedCount();
    }

    private void closeSession() {
        try {
            if (controlSocket != null) {
                controlSocket.close();
            }
        } catch (IOException e) {
            log.error("IOException :" + e.getMessage());
        }
        controlSocket = null;
        theGUI.hostPortStatus.setText("Close");
        theGUI.hostPortStatus.setForeground(Color.RED.darker());
    }

    /**
     * Masks sensitive parts (user name, password, host IP in PORT) before an
     * FTP command is logged.
     */
    private static String maskForLog(String cmd) {
        if (cmd == null) {
            return "";
        }
        String up = cmd.trim().toUpperCase();
        if (up.startsWith("PASS")) {
            return "PASS ******";
        }
        if (up.startsWith("USER")) {
            return "USER ****";
        }
        if (up.startsWith("PORT")) {
            return "PORT ****";   // hides the IP inside PORT h1,h2,h3,h4,p1,p2
        }
        return cmd;
    }

    private void logout() {
        try {
            if (controlSocket != null && !controlSocket.isClosed()) {
                sendCommand("QUIT");
                readReply();
            }
        } catch (IOException e) {
            log.info("QUIT not answered : " + e.getMessage());
        }
        closeSession();
        try {
            if (serverSocket != null) {
                serverSocket.close();
            }
        } catch (IOException e) {
            log.error("IOException :" + e.getMessage());
        }
        log.info("FTP session closed");
        final String error = loginError;
        loginError = null;
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                theGUI.disconnected();
                if (error != null) {
                    theGUI.err(error);
                }
            }
        });
    }

    private void sendCommand(String command) throws IOException {
        log.info("-> " + maskForLog(command));
        controlOut.write(command + "\r\n");
        controlOut.flush();
    }

    private int readReply() throws IOException {
        String line = controlIn.readLine();
        if (line == null) {
            throw new IOException("BCI Connect closed the control connection");
        }
        log.info("<- " + line);
        if (line.length() < 3) {
            throw new IOException("Unreadable reply : " + line);
        }
        String code = line.substring(0, 3);
        if (line.length() > 3 && line.charAt(3) == '-') {
            do {
                line = controlIn.readLine();
                if (line == null) {
                    throw new IOException("BCI Connect closed the control connection");
                }
                log.info("<- " + line);
            } while (!(line.startsWith(code) && (line.length() == 3 || line.charAt(3) == ' ')));
        }
        try {
            return Integer.parseInt(code);
        } catch (NumberFormatException e) {
            throw new IOException("Unreadable reply : " + line);
        }
    }

    /**
     * Stop with an error when the reply code is not one of the expected codes.
     */
    private void expect(int code, int... expected) throws IOException {
        for (int e : expected) {
            if (code == e) {
                return;
            }
        }
        throw new IOException("BCI Connect replied " + code + ", expected " + Arrays.toString(expected));
    }

    protected int getchar() {
        try {
            return input.read();          // 0–255 = a data byte, -1 = end of stream
        } catch (IOException e) {
            if (state == S_DISCONNECTED) {
                log.info("Read ended : connection closed by user");
            } else {
                log.info("Read ended : " + e);
            }
            return -1;
        }
    }

    protected void putchar(int c) throws IOException {
        if (state != S_CONNECTED) {
            return;
        }
        try {
            output.write(c);
        } catch (IOException e) {
            log.error("IOException :" + e.getMessage());
            disconnect();
        }

    }

    protected void putchar(byte[] c) throws IOException {
        if (state != S_CONNECTED) {
            return;
        }
        try {
            output.write(c);
        } catch (IOException e) {
            log.error("IOException :" + e.getMessage());
            disconnect();
        }
    }

    class IOTimer extends Thread {

        String message;
        long milliseconds;

        IOTimer(long sec, String mesg) {
            milliseconds = 1000 * sec;
            message = mesg;
        }

        public void run() {
            try {
                Thread.sleep(milliseconds);
            } catch (InterruptedException e) {
                // can't happen
            }
        }
    }

    public void delay(long milliseconds) {
        try {
            Thread.sleep(milliseconds);
        } catch (InterruptedException e) {
            // can't happen
        }
    }

    private static String checksumValue(String msgValue) {
        String hexaValue = null;
//        log.info(msgValue);
        byte totalByte = 0;
        for (byte c : msgValue.getBytes()) {
            totalByte += c;
        }
        String binaryString = Integer.toBinaryString(totalByte);

//        log.info("All Binary(4m Byte) :"+binaryString);
        if (binaryString.length() > 8) {
            String binaryString8 = (binaryString.length() > 8 ? binaryString.substring(binaryString.length() - 8) : binaryString);
//            log.info("8 bit Binary :"+binaryString8);

            int binary1st = Integer.parseInt(binaryString8.substring(0, 4), 2);
            int binary2nd = Integer.parseInt(binaryString8.substring(4), 2);
            hexaValue = Integer.toHexString(binary1st).toUpperCase() + Integer.toHexString(binary2nd).toUpperCase();
//            log.info("Hex Tatal : "+hexaValue);
        } else {
            hexaValue = (binaryString.length() <= 4 ? "0" : "") + Integer.toHexString(totalByte).toUpperCase();
        }
        return hexaValue;
    }

    public static void main(String[] arg) {
        String msgValue = "1H|\\^&|||LIS_ID|||||ADVCNT_LIS||P|1" + Codes.C_CR + "P|1|P1234567015|||Jacobs^Hal||19480612|M|||||MD_DOC|||||||||||WARD" + Codes.C_CR + "C|1||^Patient comment15|G" + Codes.C_CR + "C|2||^Patient comment15|G" + Codes.C_CR + "O|1| REQ3051||ALL||||||||O||^^^TSH\\^^^LH\\^^^THCG\\^^^PRL|||||||||||||||||||||O\\Q" + Codes.C_CR + "2L|1|F" + Codes.C_CR + Codes.C_ETX;
        System.out.println(checksumValue(msgValue));
    }

    private void showProcessedCount() {
        theGUI.sampleCountNT.setText(String.valueOf(processedFiles.size()));   // file names in processed_files.txt
    }
}
