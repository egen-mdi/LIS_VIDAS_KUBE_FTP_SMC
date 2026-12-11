/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package com.egen.lis;

import com.egen.lis.setup.ApiConfiguration;
import com.egen.lis.setup.MachineConfigation;
import com.egen.lis.util.Authentication;

import java.awt.Color;
import java.awt.Desktop;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Properties;
import java.util.TimerTask;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;
import org.apache.log4j.Logger;
import com.egen.lis.service.API_URI;
import com.egen.lis.service.AuthService;

/**
 *
 * @author Rifarur Rahman Mridha
 */
public class JModem extends javax.swing.JFrame {

    public static DefaultTableModel modelResultLog = new DefaultTableModel();
    public static DefaultTableModel modelNewFile = new DefaultTableModel();
    public static DefaultTableModel modelPreviousFile = new DefaultTableModel();
    public static DefaultTableModel modelDownloadedFile = new DefaultTableModel();
    public static DefaultTableModel modelBarcode = new DefaultTableModel() {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    public static DefaultTableModel modelConfirmed = new DefaultTableModel() {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private boolean brokerRunning = false;
    private boolean exitAfterDisconnect = false;

    JModem jModem_1;
    private static final Logger log = Logger.getLogger(JModem.class);
    JMModel theModel;
    int res;
    public static int testResult = 0;
    public static int barSample = 0;

    public static String ftpIP;
    public static String ftpPort;
    public static String ftpUser;
    public static String ftpPassword;

    //swing component
    //######################################################################################################
    //method decliration
    private void getMachineList() {

        Properties prop = new Properties();

        try {
            prop.load(new FileInputStream("brokerConfig.properties"));
        } catch (Exception e) {
            log.error(e.getMessage());
            if (e.getMessage().contains("The system cannot find the file specified")) {
                try {
                    prop.setProperty("MachineName", "0");
                    prop.setProperty("HostIP", InetAddress.getLocalHost().getHostAddress());
                    prop.setProperty("HostPort", "55000");
                    prop.setProperty("FtpIP", "");
                    prop.setProperty("FtpPort", "21");
                    prop.store(new FileOutputStream("brokerConfig.properties"), null);
                } catch (IOException ex) {
                    log.error(ex.getMessage());
                }
            }
        }
        try {
            hostIP.setText(InetAddress.getLocalHost().getHostAddress());
            hostPort.setText(prop.getProperty("HostPort"));
            machineNames.setText(prop.getProperty("MachineName"));
            machineID.setText("VIDAS_KUBE_F1M1");
            ftpIP = prop.getProperty("FtpIP");
            ftpPort = prop.getProperty("FtpPort");
            ftpIPLabel.setText(ftpIP);
            ftpPortLabel.setText(ftpPort);
            if (prop.getProperty("FtpUser") != null) {
                ftpUser = Authentication.decryption(prop.getProperty("FtpUser"));
            }
            if (prop.getProperty("FtpPassword") != null) {
                ftpPassword = Authentication.decryption(prop.getProperty("FtpPassword"));
            }
            API_URI.load(prop);
            AuthService.load(prop);
        } catch (Exception ism) {
            log.error("Exception :" + ism.getMessage());
            ism.printStackTrace();
        }
    }

    void note(String message) {
        JOptionPane.showMessageDialog(this, message, "eGeneration LIS", JOptionPane.INFORMATION_MESSAGE);
        return;
    }

    public JModem() {
        theModel = new JMModel(this);
        initComponents();
        finishConstructor();
        setDefaultCloseOperation(javax.swing.WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                goExitOption();
            }
        });

        try {
            jbInit();
        } catch (Exception ex) {
            log.error("Exception :" + ex.getMessage());
        }
    }

    /**
     * Finish the initialisations.
     */
    private void finishConstructor() {

        modelNewFile.addColumn("File Name");
        newFileTable.getColumn("File Name").setPreferredWidth(200);

        modelPreviousFile.addColumn("File Name");
        previousFileTable.getColumn("File Name").setPreferredWidth(200);

        modelResultLog.addColumn("Sample");
        modelResultLog.addColumn("Name");
        modelResultLog.addColumn("Result");
        modelResultLog.addColumn("Result Time");
        modelResultLog.addColumn("Status");
        receivingTable.getColumn("Name").setPreferredWidth(50);
        receivingTable.getColumn("Sample").setPreferredWidth(50);
        receivingTable.getColumn("Result").setPreferredWidth(50);
        receivingTable.getColumn("Result Time").setPreferredWidth(120);
        receivingTable.getColumn("Status").setPreferredWidth(20);

//        modelDownloadedFile.addColumn("Time");
//        modelDownloadedFile.addColumn("File Name");
//        downloadedFileTable.getColumn("Time").setPreferredWidth(60);
//        downloadedFileTable.getColumn("File Name").setPreferredWidth(250);
        modelDownloadedFile.addColumn("File Name");
        downloadedFileTable.getColumn("File Name").setPreferredWidth(250);

        hostIP.setForeground(Color.GREEN.darker().darker());
        hostPort.setForeground(Color.GREEN.darker().darker());
        machineNames.setForeground(Color.GREEN.darker().darker());
        machineID.setForeground(Color.GREEN.darker().darker());
        ftpIPLabel.setForeground(Color.GREEN.darker().darker());
        ftpPortLabel.setForeground(Color.GREEN.darker().darker());

        hostPortStatus.setText("Close");
        hostPortStatus.setForeground(Color.RED.darker());
        totalSampleCount.setText("0");
        totalSampleCount.setForeground(Color.RED.darker());
        totalTestResult.setText("0");
        totalTestResult.setForeground(Color.RED.darker());
        sampleCountNT.setText("0");
        sampleCountNT.setForeground(Color.RED.darker());
        bidirectionStatus.setText("LIS Connection-Off Line");
        bidirectionStatus.setForeground(Color.RED.darker());

               modelBarcode.addColumn("SL");
        modelBarcode.addColumn("Barcode");
        modelBarcode.addColumn("✕");
        barcodeTable.getColumn("SL").setMinWidth(36);      // SL small, fixed
        barcodeTable.getColumn("SL").setMaxWidth(36);
        barcodeTable.getColumn("✕").setMinWidth(30);       // ✕ small, fixed
        barcodeTable.getColumn("✕").setMaxWidth(30);
        barcodeTable.getColumn("Barcode").setPreferredWidth(180);   // Barcode big (fills remaining)

        modelConfirmed.addColumn("SL");
        modelConfirmed.addColumn("Confirmed Order");
               confirmedTable.getColumn("SL").setMinWidth(36);
        confirmedTable.getColumn("SL").setMaxWidth(36);
        confirmedTable.getColumn("Confirmed Order").setPreferredWidth(200);

        // Delete key removes the selected Barcode row and renumbers SL
        barcodeTable.getInputMap(javax.swing.JComponent.WHEN_FOCUSED).put(
                javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_DELETE, 0), "removeBarcodeRow");
        barcodeTable.getActionMap().put("removeBarcodeRow", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                int row = barcodeTable.getSelectedRow();
              if (row >= 0) {
                    modelBarcode.removeRow(row);
                    for (int i = 0; i < modelBarcode.getRowCount(); i++) {
                        modelBarcode.setValueAt(i + 1, i, 0);   // renumber SL
                    }
                    updateConfirmCount();          // ← add this line
                }
            }
        });
        
                barcodeTable.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                int row = barcodeTable.rowAtPoint(e.getPoint());
                int col = barcodeTable.columnAtPoint(e.getPoint());
                if (row >= 0 && col == 2) {                 // the ✕ column
                    modelBarcode.removeRow(row);
                    for (int i = 0; i < modelBarcode.getRowCount(); i++) {
                        modelBarcode.setValueAt(i + 1, i, 0);   // renumber SL
                    }
                    updateConfirmCount();
                }
            }
        });

        getMachineList();
        setPlaceOrderEnabled(false);
        confirmButton.setBackground(new java.awt.Color(0, 153, 51));   // green
        confirmButton.setForeground(new java.awt.Color(255, 255, 255)); // white text
         updateConfirmCount();

        Date currentYear = new Date();
        SimpleDateFormat format = new SimpleDateFormat("yyyy");

        comMsgID.setText("Copyright " + format.format(currentYear) + ", eGeneration Limited , All rights reserved");
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jP_Toolbar = new javax.swing.JPanel();
        jPanel2 = new javax.swing.JPanel();
        jL_ConnectionPort3 = new javax.swing.JLabel();
        hostPort = new javax.swing.JLabel();
        jL_ConnectionPort2 = new javax.swing.JLabel();
        hostIP = new javax.swing.JLabel();
        jL_ConnectionPort4 = new javax.swing.JLabel();
        machineNames = new javax.swing.JLabel();
        jL_ConnectionPort8 = new javax.swing.JLabel();
        machineID = new javax.swing.JLabel();
        jLabel9 = new javax.swing.JLabel();
        jL_ConnectionPort10 = new javax.swing.JLabel();
        ftpIPLabel = new javax.swing.JLabel();
        jL_ConnectionPort11 = new javax.swing.JLabel();
        ftpPortLabel = new javax.swing.JLabel();
        jPanel3 = new javax.swing.JPanel();
        connect_Button = new javax.swing.JButton();
        jL_ConnectionPort5 = new javax.swing.JLabel();
        jL_ConnectionPort6 = new javax.swing.JLabel();
        jL_ConnectionPort7 = new javax.swing.JLabel();
        totalTestResult = new javax.swing.JLabel();
        hostPortStatus = new javax.swing.JLabel();
        totalSampleCount = new javax.swing.JLabel();
        bidirectionStatus = new javax.swing.JLabel();
        jL_ConnectionPort9 = new javax.swing.JLabel();
        sampleCountNT = new javax.swing.JLabel();
        placeOrderPanel = new javax.swing.JPanel();
        jLabel5 = new javax.swing.JLabel();
        barCodePanel = new javax.swing.JPanel();
        barcodeLebel = new javax.swing.JLabel();
        barcodeTF = new javax.swing.JTextField();
        jScrollPane5 = new javax.swing.JScrollPane();
        barcodeTable = new javax.swing.JTable();
        confirmButton = new javax.swing.JButton();
        confirmedPanel = new javax.swing.JPanel();
        jScrollPane6 = new javax.swing.JScrollPane();
        confirmedTable = new javax.swing.JTable();
        jPanel1 = new javax.swing.JPanel();
        jLabel2 = new javax.swing.JLabel();
        comMsgID = new javax.swing.JLabel();
        jLabel1 = new javax.swing.JLabel();
        jScrollPane1 = new javax.swing.JScrollPane();
        receivingTable = new javax.swing.JTable();
        jPanel4 = new javax.swing.JPanel();
        jLabel3 = new javax.swing.JLabel();
        downloadedFileLabel = new javax.swing.JLabel();
        previousFileLabel = new javax.swing.JLabel();
        jScrollPane3 = new javax.swing.JScrollPane();
        downloadedFileTable = new javax.swing.JTable();
        jScrollPane4 = new javax.swing.JScrollPane();
        previousFileTable = new javax.swing.JTable();
        jScrollPane2 = new javax.swing.JScrollPane();
        newFileTable = new javax.swing.JTable();
        jPanel5 = new javax.swing.JPanel();
        jLabel4 = new javax.swing.JLabel();
        jMenuBar1 = new javax.swing.JMenuBar();
        fileMenu = new javax.swing.JMenu();
        jMI_Exit = new javax.swing.JMenuItem();
        settingMenu = new javax.swing.JMenu();
        jMachineConfig = new javax.swing.JMenuItem();
        jApiConfig = new javax.swing.JMenuItem();
        jM_About_us = new javax.swing.JMenu();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("eGeneration Laboratory Information System");
        setResizable(false);

        jP_Toolbar.setBackground(new java.awt.Color(153, 204, 255));

        jPanel2.setBorder(javax.swing.BorderFactory.createEtchedBorder());

        jL_ConnectionPort3.setFont(new java.awt.Font("Tahoma", 1, 11)); // NOI18N
        jL_ConnectionPort3.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jL_ConnectionPort3.setText(" Host Port :");
        jL_ConnectionPort3.setPreferredSize(new java.awt.Dimension(40, 25));

        hostPort.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N
        hostPort.setForeground(new java.awt.Color(255, 51, 51));
        hostPort.setPreferredSize(new java.awt.Dimension(70, 25));

        jL_ConnectionPort2.setFont(new java.awt.Font("Tahoma", 1, 11)); // NOI18N
        jL_ConnectionPort2.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jL_ConnectionPort2.setText(" Host IP :");
        jL_ConnectionPort2.setPreferredSize(new java.awt.Dimension(40, 25));

        hostIP.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N
        hostIP.setForeground(new java.awt.Color(255, 51, 0));
        hostIP.setPreferredSize(new java.awt.Dimension(50, 25));

        jL_ConnectionPort4.setFont(new java.awt.Font("Tahoma", 1, 11)); // NOI18N
        jL_ConnectionPort4.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jL_ConnectionPort4.setText(" Machine Name :");
        jL_ConnectionPort4.setPreferredSize(new java.awt.Dimension(40, 25));

        machineNames.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N
        machineNames.setForeground(new java.awt.Color(255, 51, 0));
        machineNames.setPreferredSize(new java.awt.Dimension(135, 25));

        jL_ConnectionPort8.setFont(new java.awt.Font("Tahoma", 1, 11)); // NOI18N
        jL_ConnectionPort8.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jL_ConnectionPort8.setText(" Machine ID :");
        jL_ConnectionPort8.setPreferredSize(new java.awt.Dimension(40, 25));

        machineID.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N
        machineID.setForeground(new java.awt.Color(255, 51, 0));
        machineID.setPreferredSize(new java.awt.Dimension(135, 25));

        jLabel9.setBackground(new java.awt.Color(0, 153, 255));
        jLabel9.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N
        jLabel9.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel9.setText("Machine Configuration");
        jLabel9.setBorder(javax.swing.BorderFactory.createEtchedBorder(new java.awt.Color(0, 102, 153), new java.awt.Color(0, 102, 102)));
        jLabel9.setPreferredSize(new java.awt.Dimension(34, 25));

        jL_ConnectionPort10.setFont(new java.awt.Font("Tahoma", 1, 11)); // NOI18N
        jL_ConnectionPort10.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jL_ConnectionPort10.setText(" FTP IP :");
        jL_ConnectionPort10.setPreferredSize(new java.awt.Dimension(40, 25));

        ftpIPLabel.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N
        ftpIPLabel.setForeground(new java.awt.Color(255, 51, 0));
        ftpIPLabel.setPreferredSize(new java.awt.Dimension(135, 25));

        jL_ConnectionPort11.setFont(new java.awt.Font("Tahoma", 1, 11)); // NOI18N
        jL_ConnectionPort11.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        jL_ConnectionPort11.setText(" FTP Port :");
        jL_ConnectionPort11.setPreferredSize(new java.awt.Dimension(40, 25));

        ftpPortLabel.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N
        ftpPortLabel.setForeground(new java.awt.Color(255, 51, 0));
        ftpPortLabel.setPreferredSize(new java.awt.Dimension(135, 25));

        javax.swing.GroupLayout jPanel2Layout = new javax.swing.GroupLayout(jPanel2);
        jPanel2.setLayout(jPanel2Layout);
        jPanel2Layout.setHorizontalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addGap(0, 0, Short.MAX_VALUE)
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel9, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(jPanel2Layout.createSequentialGroup()
                        .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                            .addGroup(javax.swing.GroupLayout.Alignment.LEADING, jPanel2Layout.createSequentialGroup()
                                .addComponent(jL_ConnectionPort8, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(machineID, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                            .addGroup(jPanel2Layout.createSequentialGroup()
                                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                                    .addComponent(jL_ConnectionPort2, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                    .addComponent(jL_ConnectionPort3, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                    .addComponent(jL_ConnectionPort4, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                    .addComponent(hostIP, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                    .addComponent(machineNames, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                    .addComponent(hostPort, javax.swing.GroupLayout.PREFERRED_SIZE, 165, javax.swing.GroupLayout.PREFERRED_SIZE)))
                            .addGroup(jPanel2Layout.createSequentialGroup()
                                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                    .addComponent(jL_ConnectionPort10, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(jL_ConnectionPort11, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addGap(171, 171, 171))
                            .addGroup(jPanel2Layout.createSequentialGroup()
                                .addGap(106, 106, 106)
                                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                    .addComponent(ftpIPLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                    .addComponent(ftpPortLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))))
                        .addContainerGap())))
        );
        jPanel2Layout.setVerticalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addGap(0, 0, 0)
                .addComponent(jLabel9, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jL_ConnectionPort2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(hostIP, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(0, 0, 0)
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jL_ConnectionPort3, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(hostPort, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(0, 0, 0)
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jL_ConnectionPort4, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(machineNames, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(0, 0, 0)
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel2Layout.createSequentialGroup()
                        .addComponent(jL_ConnectionPort8, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(0, 0, 0)
                        .addComponent(jL_ConnectionPort10, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(0, 0, 0)
                        .addComponent(jL_ConnectionPort11, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel2Layout.createSequentialGroup()
                        .addComponent(machineID, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(0, 0, 0)
                        .addComponent(ftpIPLabel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(0, 0, 0)
                        .addComponent(ftpPortLabel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        jPanel3.setBorder(javax.swing.BorderFactory.createEtchedBorder());

        connect_Button.setBackground(new java.awt.Color(255, 51, 0));
        connect_Button.setFont(new java.awt.Font("Tahoma", 1, 11)); // NOI18N
        connect_Button.setForeground(new java.awt.Color(255, 255, 255));
        connect_Button.setText("Disconnected");
        connect_Button.setPreferredSize(new java.awt.Dimension(100, 29));
        connect_Button.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                connect_ButtonActionPerformed(evt);
            }
        });

        jL_ConnectionPort5.setFont(new java.awt.Font("Tahoma", 1, 11)); // NOI18N
        jL_ConnectionPort5.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        jL_ConnectionPort5.setText("Host Port Status :");
        jL_ConnectionPort5.setPreferredSize(new java.awt.Dimension(100, 25));

        jL_ConnectionPort6.setFont(new java.awt.Font("Tahoma", 1, 11)); // NOI18N
        jL_ConnectionPort6.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        jL_ConnectionPort6.setText("Total Sample :");
        jL_ConnectionPort6.setPreferredSize(new java.awt.Dimension(100, 25));

        jL_ConnectionPort7.setFont(new java.awt.Font("Tahoma", 1, 11)); // NOI18N
        jL_ConnectionPort7.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        jL_ConnectionPort7.setText("Total Test Result :");
        jL_ConnectionPort7.setPreferredSize(new java.awt.Dimension(100, 25));

        totalTestResult.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N
        totalTestResult.setForeground(new java.awt.Color(255, 51, 0));
        totalTestResult.setPreferredSize(new java.awt.Dimension(70, 25));

        hostPortStatus.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N
        hostPortStatus.setForeground(new java.awt.Color(255, 51, 0));
        hostPortStatus.setPreferredSize(new java.awt.Dimension(70, 25));

        totalSampleCount.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N
        totalSampleCount.setForeground(new java.awt.Color(255, 51, 0));
        totalSampleCount.setPreferredSize(new java.awt.Dimension(50, 25));

        bidirectionStatus.setBackground(new java.awt.Color(255, 51, 0));
        bidirectionStatus.setFont(new java.awt.Font("Tahoma", 1, 14)); // NOI18N
        bidirectionStatus.setForeground(new java.awt.Color(255, 51, 0));
        bidirectionStatus.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        bidirectionStatus.setPreferredSize(new java.awt.Dimension(70, 25));

        jL_ConnectionPort9.setFont(new java.awt.Font("Tahoma", 1, 11)); // NOI18N
        jL_ConnectionPort9.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        jL_ConnectionPort9.setText("Processed Files:");
        jL_ConnectionPort9.setPreferredSize(new java.awt.Dimension(100, 25));

        sampleCountNT.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N
        sampleCountNT.setForeground(new java.awt.Color(255, 51, 0));
        sampleCountNT.setPreferredSize(new java.awt.Dimension(70, 25));

        javax.swing.GroupLayout jPanel3Layout = new javax.swing.GroupLayout(jPanel3);
        jPanel3.setLayout(jPanel3Layout);
        jPanel3Layout.setHorizontalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(bidirectionStatus, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addGroup(jPanel3Layout.createSequentialGroup()
                .addGap(71, 71, 71)
                .addComponent(connect_Button, javax.swing.GroupLayout.DEFAULT_SIZE, 118, Short.MAX_VALUE)
                .addGap(82, 82, 82))
            .addGroup(jPanel3Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addGroup(jPanel3Layout.createSequentialGroup()
                        .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addComponent(jL_ConnectionPort7, javax.swing.GroupLayout.DEFAULT_SIZE, 102, Short.MAX_VALUE)
                            .addComponent(jL_ConnectionPort6, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addComponent(jL_ConnectionPort5, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addComponent(totalTestResult, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addComponent(totalSampleCount, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addComponent(hostPortStatus, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                    .addGroup(jPanel3Layout.createSequentialGroup()
                        .addComponent(jL_ConnectionPort9, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(sampleCountNT, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        jPanel3Layout.setVerticalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel3Layout.createSequentialGroup()
                .addComponent(bidirectionStatus, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, 0)
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jL_ConnectionPort5, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(hostPortStatus, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(0, 0, 0)
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jL_ConnectionPort6, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(totalSampleCount, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(0, 0, 0)
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jL_ConnectionPort7, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(totalTestResult, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(0, 0, 0)
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jL_ConnectionPort9, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(sampleCountNT, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(connect_Button, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(5, 5, 5))
        );

        jLabel5.setBackground(new java.awt.Color(0, 153, 51));
        jLabel5.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N
        jLabel5.setForeground(new java.awt.Color(255, 255, 255));
        jLabel5.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel5.setText("Place Order");
        jLabel5.setOpaque(true);

        barcodeLebel.setFont(new java.awt.Font("Segoe UI", 0, 10)); // NOI18N
        barcodeLebel.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        barcodeLebel.setText("Barcode :");

        barcodeTF.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                barcodeTFActionPerformed(evt);
            }
        });

        barcodeTable.setModel(modelBarcode);
        jScrollPane5.setViewportView(barcodeTable);

        confirmButton.setText("Confirm");
        confirmButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                confirmButtonActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout barCodePanelLayout = new javax.swing.GroupLayout(barCodePanel);
        barCodePanel.setLayout(barCodePanelLayout);
        barCodePanelLayout.setHorizontalGroup(
            barCodePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(barCodePanelLayout.createSequentialGroup()
                .addGroup(barCodePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(barCodePanelLayout.createSequentialGroup()
                        .addComponent(barcodeLebel)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(barcodeTF))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, barCodePanelLayout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(jScrollPane5, javax.swing.GroupLayout.PREFERRED_SIZE, 196, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(confirmButton, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addGap(0, 0, 0))
        );
        barCodePanelLayout.setVerticalGroup(
            barCodePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(barCodePanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(barCodePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(barcodeTF, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(barcodeLebel))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane5, javax.swing.GroupLayout.PREFERRED_SIZE, 112, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, 0)
                .addComponent(confirmButton)
                .addGap(0, 0, 0))
        );

        confirmedTable.setModel(modelConfirmed);
        jScrollPane6.setViewportView(confirmedTable);

        javax.swing.GroupLayout confirmedPanelLayout = new javax.swing.GroupLayout(confirmedPanel);
        confirmedPanel.setLayout(confirmedPanelLayout);
        confirmedPanelLayout.setHorizontalGroup(
            confirmedPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jScrollPane6, javax.swing.GroupLayout.PREFERRED_SIZE, 0, Short.MAX_VALUE)
        );
        confirmedPanelLayout.setVerticalGroup(
            confirmedPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(confirmedPanelLayout.createSequentialGroup()
                .addGap(0, 0, 0)
                .addComponent(jScrollPane6, javax.swing.GroupLayout.PREFERRED_SIZE, 0, Short.MAX_VALUE)
                .addGap(0, 0, 0))
        );

        javax.swing.GroupLayout placeOrderPanelLayout = new javax.swing.GroupLayout(placeOrderPanel);
        placeOrderPanel.setLayout(placeOrderPanelLayout);
        placeOrderPanelLayout.setHorizontalGroup(
            placeOrderPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jLabel5, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addGroup(placeOrderPanelLayout.createSequentialGroup()
                .addComponent(barCodePanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, 0)
                .addComponent(confirmedPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        placeOrderPanelLayout.setVerticalGroup(
            placeOrderPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(placeOrderPanelLayout.createSequentialGroup()
                .addGap(0, 0, 0)
                .addComponent(jLabel5)
                .addGroup(placeOrderPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(barCodePanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(confirmedPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
        );

        javax.swing.GroupLayout jP_ToolbarLayout = new javax.swing.GroupLayout(jP_Toolbar);
        jP_Toolbar.setLayout(jP_ToolbarLayout);
        jP_ToolbarLayout.setHorizontalGroup(
            jP_ToolbarLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jP_ToolbarLayout.createSequentialGroup()
                .addComponent(jPanel2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, 0)
                .addComponent(jPanel3, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, 0)
                .addComponent(placeOrderPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(0, 0, 0))
        );
        jP_ToolbarLayout.setVerticalGroup(
            jP_ToolbarLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jPanel2, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(jPanel3, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(placeOrderPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );

        jPanel1.setBackground(new java.awt.Color(153, 204, 255));

        jLabel2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/com/egen/lis/images/copyright_icon.jpg"))); // NOI18N

        comMsgID.setText("Copyright 2022, eGeneration , All rights reserved");

        jLabel1.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        jLabel1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/com/egen/lis/images/eGeneration.jpg"))); // NOI18N
        jLabel1.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jLabel1MouseClicked(evt);
            }
        });

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel2)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(comMsgID, javax.swing.GroupLayout.PREFERRED_SIZE, 464, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jLabel1, javax.swing.GroupLayout.PREFERRED_SIZE, 179, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel2, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(comMsgID, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jLabel1, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );

        receivingTable.setModel(modelResultLog);
        jScrollPane1.setViewportView(receivingTable);

        jPanel4.setBackground(new java.awt.Color(0, 153, 51));

        jLabel3.setBackground(new java.awt.Color(51, 153, 255));
        jLabel3.setFont(new java.awt.Font("Tahoma", 1, 15)); // NOI18N
        jLabel3.setForeground(new java.awt.Color(255, 255, 255));
        jLabel3.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel3.setText("Test Result Log");

        downloadedFileLabel.setBackground(new java.awt.Color(51, 153, 255));
        downloadedFileLabel.setFont(new java.awt.Font("Tahoma", 1, 15)); // NOI18N
        downloadedFileLabel.setForeground(new java.awt.Color(255, 255, 255));
        downloadedFileLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        downloadedFileLabel.setText("Downloaded File");

        previousFileLabel.setBackground(new java.awt.Color(51, 153, 255));
        previousFileLabel.setFont(new java.awt.Font("Tahoma", 1, 15)); // NOI18N
        previousFileLabel.setForeground(new java.awt.Color(255, 255, 255));
        previousFileLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        previousFileLabel.setText("Previous File List");

        javax.swing.GroupLayout jPanel4Layout = new javax.swing.GroupLayout(jPanel4);
        jPanel4.setLayout(jPanel4Layout);
        jPanel4Layout.setHorizontalGroup(
            jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel4Layout.createSequentialGroup()
                .addComponent(jLabel3, javax.swing.GroupLayout.PREFERRED_SIZE, 561, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(downloadedFileLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 202, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(previousFileLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 202, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        jPanel4Layout.setVerticalGroup(
            jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel4Layout.createSequentialGroup()
                .addGap(0, 0, Short.MAX_VALUE)
                .addGroup(jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel3, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(downloadedFileLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(previousFileLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(0, 6, Short.MAX_VALUE))
        );

        jScrollPane3.setPreferredSize(new java.awt.Dimension(400, 150));

        downloadedFileTable.setModel(modelDownloadedFile);
        jScrollPane3.setViewportView(downloadedFileTable);

        jScrollPane4.setPreferredSize(new java.awt.Dimension(400, 150));

        previousFileTable.setModel(modelPreviousFile);
        jScrollPane4.setViewportView(previousFileTable);

        jScrollPane2.setPreferredSize(new java.awt.Dimension(400, 150));

        newFileTable.setModel(modelNewFile);
        jScrollPane2.setViewportView(newFileTable);

        jPanel5.setBackground(new java.awt.Color(0, 153, 51));

        jLabel4.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N
        jLabel4.setForeground(new java.awt.Color(255, 255, 255));
        jLabel4.setText("New File List");

        javax.swing.GroupLayout jPanel5Layout = new javax.swing.GroupLayout(jPanel5);
        jPanel5.setLayout(jPanel5Layout);
        jPanel5Layout.setHorizontalGroup(
            jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel5Layout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jLabel4, javax.swing.GroupLayout.PREFERRED_SIZE, 94, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(46, 46, 46))
        );
        jPanel5Layout.setVerticalGroup(
            jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel5Layout.createSequentialGroup()
                .addComponent(jLabel4)
                .addGap(0, 6, Short.MAX_VALUE))
        );

        fileMenu.setText("File");

        jMI_Exit.setText("Exit");
        jMI_Exit.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jMI_ExitActionPerformed(evt);
            }
        });
        fileMenu.add(jMI_Exit);

        jMenuBar1.add(fileMenu);

        settingMenu.setText("Setting");
        settingMenu.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                settingMenuMouseClicked(evt);
            }
        });

        jMachineConfig.setText("Machine Configaration");
        jMachineConfig.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jMachineConfigActionPerformed(evt);
            }
        });
        settingMenu.add(jMachineConfig);

        jApiConfig.setText("API Configuration");
        jApiConfig.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jApiConfigActionPerformed(evt);
            }
        });
        settingMenu.add(jApiConfig);

        jMenuBar1.add(settingMenu);

        jM_About_us.setText("About us");
        jM_About_us.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jM_About_usMouseClicked(evt);
            }
        });
        jMenuBar1.add(jM_About_us);

        setJMenuBar(jMenuBar1);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jP_Toolbar, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(jPanel4, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addGroup(layout.createSequentialGroup()
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 556, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, 0)
                .addComponent(jScrollPane3, javax.swing.GroupLayout.PREFERRED_SIZE, 220, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, 0)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jScrollPane4, javax.swing.GroupLayout.PREFERRED_SIZE, 0, Short.MAX_VALUE)
                    .addComponent(jPanel5, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 0, Short.MAX_VALUE)))
            .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(jP_Toolbar, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, 0)
                .addComponent(jPanel4, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, 0)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                    .addComponent(jScrollPane3, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jScrollPane4, javax.swing.GroupLayout.DEFAULT_SIZE, 156, Short.MAX_VALUE)
                        .addGap(0, 0, 0)
                        .addComponent(jPanel5, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(0, 0, 0)
                        .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 0, Short.MAX_VALUE))
                .addGap(0, 0, 0)
                .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

private void connect_ButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_connect_ButtonActionPerformed
    if (theModel.state == JMModel.S_CONNECTED) {
        int res = JOptionPane.showConfirmDialog(null, "Are you sure, you want to disconnect ?", "eGeneration Laboratory Informatin System", JOptionPane.YES_NO_CANCEL_OPTION);
        if (res == JOptionPane.YES_OPTION) {
            disconnecting();
            theModel.disconnect();
        }
    } else {
        theModel.connect();
    }
}//GEN-LAST:event_connect_ButtonActionPerformed

private void jM_About_usMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jM_About_usMouseClicked
    note("Laboratory Information System\nVarsion : V202610RRM1\nDesign & Developed by eGeneration PLC");
}//GEN-LAST:event_jM_About_usMouseClicked

private void jMI_ExitActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jMI_ExitActionPerformed
    goExitOption();
}//GEN-LAST:event_jMI_ExitActionPerformed

    private void settingMenuMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_settingMenuMouseClicked

    }//GEN-LAST:event_settingMenuMouseClicked

    private void jMachineConfigActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jMachineConfigActionPerformed
        MachineConfigation machineConfig = new MachineConfigation();
        machineConfig.setVisible(true);
        machineConfig.setLocationRelativeTo(null);
        machineConfig.setDefaultCloseOperation(DISPOSE_ON_CLOSE);

    }//GEN-LAST:event_jMachineConfigActionPerformed

    private void jLabel1MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jLabel1MouseClicked
        String atiURL = "https://www.egeneration.co";
        try {
            URI uri = new URI(atiURL);
            open(uri);
        } catch (URISyntaxException ex) {
            log.error("URISyntaxException :" + ex.getMessage());

        }

    }//GEN-LAST:event_jLabel1MouseClicked

    private void jApiConfigActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jApiConfigActionPerformed
        // TODO add your handling code here:
        ApiConfiguration apiConfig = new ApiConfiguration();
        apiConfig.setVisible(true);
        apiConfig.setLocationRelativeTo(null);
    }//GEN-LAST:event_jApiConfigActionPerformed

    private void confirmButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_confirmButtonActionPerformed
        // TODO add your handling code here:
        int n = modelBarcode.getRowCount();
        if (n == 0) {
            return;
        }
        for (int i = 0; i < n; i++) {
            String barcode = (String) modelBarcode.getValueAt(i, 1);
            modelConfirmed.addRow(new Object[]{modelConfirmed.getRowCount() + 1, barcode}); // SL, Barcode
        }
                modelBarcode.setRowCount(0);   // Barcode list becomes empty
        updateConfirmCount();          // ← add this line  (resets to "Confirm (0)")
    }//GEN-LAST:event_confirmButtonActionPerformed

    private void barcodeTFActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_barcodeTFActionPerformed
        // TODO add your handling code here:
        String barcode = barcodeTF.getText().trim();
        barcodeTF.setText("");
        barcodeTF.requestFocusInWindow();                 // ready for the next scan
        if (barcode.isEmpty()) {
            return;
        }
        if (!barcode.matches("\\d{10}")) {                // 10 digits only
            JOptionPane.showMessageDialog(this, "Barcode must be 10 digits.",
                    "Invalid barcode", JOptionPane.WARNING_MESSAGE);
            return;
        }
        for (int i = 0; i < modelBarcode.getRowCount(); i++) {       // dedup: Barcode list
            if (barcode.equals(modelBarcode.getValueAt(i, 1))) {
                return;
            }
        }
        for (int i = 0; i < modelConfirmed.getRowCount(); i++) {     // dedup: Confirmed list
            if (barcode.equals(modelConfirmed.getValueAt(i, 1))) {
                return;
            }
        }
        modelBarcode.addRow(new Object[]{modelBarcode.getRowCount() + 1, barcode, "✕"}); // SL, Barcode, ✕
        updateConfirmCount();
    }//GEN-LAST:event_barcodeTFActionPerformed

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /*
         * Set the Nimbus look and feel
         */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /*
         * If Nimbus (introduced in Java SE 6) is not available, stay with the
         * default look and feel. For details see
         * http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Metal".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ClassNotFoundException ex) {
            java.util.logging.Logger.getLogger(JModem.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (InstantiationException ex) {
            java.util.logging.Logger.getLogger(JModem.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (IllegalAccessException ex) {
            java.util.logging.Logger.getLogger(JModem.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (javax.swing.UnsupportedLookAndFeelException ex) {
            java.util.logging.Logger.getLogger(JModem.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /*
         * Create and display the form
         */
        java.awt.EventQueue.invokeLater(new Runnable() {

            public void run() {
                JModem jModem = new JModem();
                // jModem.setSize(1010, 700);
                jModem.setLocationRelativeTo(jModem);
                jModem.setVisible(true);
            }
        });
    }
    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JPanel barCodePanel;
    private javax.swing.JLabel barcodeLebel;
    private javax.swing.JTextField barcodeTF;
    private javax.swing.JTable barcodeTable;
    javax.swing.JLabel bidirectionStatus;
    private javax.swing.JLabel comMsgID;
    private javax.swing.JButton confirmButton;
    private javax.swing.JPanel confirmedPanel;
    private javax.swing.JTable confirmedTable;
    private javax.swing.JButton connect_Button;
    private javax.swing.JLabel downloadedFileLabel;
    private javax.swing.JTable downloadedFileTable;
    private javax.swing.JMenu fileMenu;
    public javax.swing.JLabel ftpIPLabel;
    public javax.swing.JLabel ftpPortLabel;
    private javax.swing.JLabel hostIP;
    public javax.swing.JLabel hostPort;
    javax.swing.JLabel hostPortStatus;
    private javax.swing.JMenuItem jApiConfig;
    private javax.swing.JLabel jL_ConnectionPort10;
    private javax.swing.JLabel jL_ConnectionPort11;
    private javax.swing.JLabel jL_ConnectionPort2;
    private javax.swing.JLabel jL_ConnectionPort3;
    private javax.swing.JLabel jL_ConnectionPort4;
    private javax.swing.JLabel jL_ConnectionPort5;
    private javax.swing.JLabel jL_ConnectionPort6;
    private javax.swing.JLabel jL_ConnectionPort7;
    private javax.swing.JLabel jL_ConnectionPort8;
    private javax.swing.JLabel jL_ConnectionPort9;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel9;
    private javax.swing.JMenuItem jMI_Exit;
    private javax.swing.JMenu jM_About_us;
    private javax.swing.JMenuItem jMachineConfig;
    private javax.swing.JMenuBar jMenuBar1;
    private javax.swing.JPanel jP_Toolbar;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JPanel jPanel4;
    private javax.swing.JPanel jPanel5;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JScrollPane jScrollPane3;
    private javax.swing.JScrollPane jScrollPane4;
    private javax.swing.JScrollPane jScrollPane5;
    private javax.swing.JScrollPane jScrollPane6;
    public javax.swing.JLabel machineID;
    public javax.swing.JLabel machineNames;
    private javax.swing.JTable newFileTable;
    private javax.swing.JPanel placeOrderPanel;
    private javax.swing.JLabel previousFileLabel;
    private javax.swing.JTable previousFileTable;
    private javax.swing.JTable receivingTable;
    javax.swing.JLabel sampleCountNT;
    private javax.swing.JMenu settingMenu;
    javax.swing.JLabel totalSampleCount;
    javax.swing.JLabel totalTestResult;
    // End of variables declaration//GEN-END:variables
    private javax.swing.JTextField xferFileNameTF;

    void err(String message) {
        JOptionPane.showMessageDialog(this, message, "JModem Error", JOptionPane.ERROR_MESSAGE);
        return;
    }

    void connect() {
        brokerRunning = true;
        setPlaceOrderEnabled(true);
        connect_Button.setText("Connected");
        connect_Button.setBackground(Color.GREEN.darker().darker());
        settingMenu.setEnabled(false);
        fileMenu.setEnabled(false);
    }

    void disconnecting() {
        connect_Button.setText("Disconnecting...");
        connect_Button.setBackground(Color.ORANGE);
        connect_Button.setEnabled(false);
    }

    void disconnected() {
        brokerRunning = false;
        setPlaceOrderEnabled(false);
        connect_Button.setText("Disconnected");
        connect_Button.setBackground(Color.red);
        connect_Button.setEnabled(true);
        hostPortStatus.setText("Close");
        hostPortStatus.setForeground(Color.RED.darker());
        totalSampleCount.setText("0");
        totalSampleCount.setForeground(Color.RED.darker());
        totalTestResult.setText("0");
        totalTestResult.setForeground(Color.RED.darker());
        bidirectionStatus.setText("LIS Connection is Off Line");
        bidirectionStatus.setForeground(Color.RED.darker());
        settingMenu.setEnabled(true);
        fileMenu.setEnabled(true);
        log.info("Broker disconnected");
        if (exitAfterDisconnect) {
            log.info("Application closed by user");
            System.exit(0);
        }
    }

    private void setPlaceOrderEnabled(boolean on) {
        barcodeTF.setEnabled(on);
        confirmButton.setEnabled(on);
        barcodeTable.setEnabled(on);
        if (!on) {
            barcodeTF.setText("");   // clear any half-typed barcode when disabled
        }
    }
    private void updateConfirmCount() {
        confirmButton.setText("Confirm (" + modelBarcode.getRowCount() + ")");
    }
    public String getXferFileName() {
        return xferFileNameTF.getText();
    }

    //go to the ATI website
    private void open(URI uri) {
        if (Desktop.isDesktopSupported()) {
            try {
                Desktop.getDesktop().browse(uri);
            } catch (IOException e) {
                /*
                 * TODO: error handling
                 */ }
        } else {
            /*
             * TODO: error handling
             */ }
    }

    private void jbInit() throws Exception {

        // this.setSize(1000, 700);
        java.util.Timer timer = new java.util.Timer();
        timer.scheduleAtFixedRate(new TimerTask() {

            public void run() {
                try {
                    Calendar cal = Calendar.getInstance();
                    int hour = cal.get(Calendar.HOUR_OF_DAY);
                    if (hour == 23) {
                        barSample = 1;
                        int downloadedRow = modelDownloadedFile.getRowCount();
                        for (int i = downloadedRow - 1; i >= 0; i--) {
                            modelDownloadedFile.removeRow(i);
                        }

                        int resultRow = modelResultLog.getRowCount();
                        for (int i = resultRow - 1; i >= 0; i--) {
                            modelResultLog.removeRow(i);
                        }
                    }

                } catch (Exception ism) {
                    ism.printStackTrace();
                }
            }
        }, 100, 3600000);
    }

    public void goExitOption() {
        if (exitAfterDisconnect) {
            return;                         // already closing
        }
        res = JOptionPane.showConfirmDialog(null, "Are you sure, you want to Close this application ?", "eGeneration Laboratory Informatin System", JOptionPane.YES_NO_CANCEL_OPTION);
        if (res != JOptionPane.YES_OPTION) {
            return;
        }
        if (!brokerRunning) {
            log.info("Application closed by user");
            System.exit(0);
        }
        exitAfterDisconnect = true;         // disconnected() will close the window
        if (theModel.state == JMModel.S_CONNECTED) {
            disconnecting();
            theModel.disconnect();
        }
    }

}
