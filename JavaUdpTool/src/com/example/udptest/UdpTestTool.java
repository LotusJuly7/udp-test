package com.example.udptest;

import javax.swing.*;
import java.awt.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

public class UdpTestTool extends JFrame {
    private final JTextField listenPortField = new JTextField("9000", 8);
    private final JTextField targetIpField = new JTextField("127.0.0.1", 12);
    private final JTextField targetPortField = new JTextField("9001", 8);
    private final JToggleButton sendToggle = new JToggleButton("发送关闭");
    private final JLabel rxRateLabel = new JLabel("接收速率: 0 B/s");
    private final JTextArea logArea = new JTextArea(14, 48);

    private final AtomicLong secondBytes = new AtomicLong(0);
    private final AtomicLong totalBytes = new AtomicLong(0);
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);
    private final ExecutorService ioExecutor = Executors.newCachedThreadPool();

    private volatile DatagramSocket listenSocket;
    private volatile DatagramSocket sendSocket;
    private volatile boolean sending;

    public UdpTestTool() {
        super("UDP 网络测试工具 (Java)");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));

        JPanel config = new JPanel(new GridLayout(2, 4, 6, 6));
        config.add(new JLabel("本机监听端口"));
        config.add(listenPortField);
        config.add(new JLabel("目标 IP 地址"));
        config.add(targetIpField);
        config.add(new JLabel("目标端口"));
        config.add(targetPortField);
        JButton listenButton = new JButton("开始监听");
        listenButton.addActionListener(e -> startListen());
        config.add(listenButton);

        sendToggle.addActionListener(e -> toggleSending());
        config.add(sendToggle);

        JPanel statusPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        statusPanel.add(rxRateLabel);

        logArea.setEditable(false);
        add(config, BorderLayout.NORTH);
        add(new JScrollPane(logArea), BorderLayout.CENTER);
        add(statusPanel, BorderLayout.SOUTH);

        scheduler.scheduleAtFixedRate(this::refreshRate, 1, 1, TimeUnit.SECONDS);

        pack();
        setLocationRelativeTo(null);
    }

    private void startListen() {
        closeListen();
        try {
            int port = Integer.parseInt(listenPortField.getText().trim());
            listenSocket = new DatagramSocket(port);
            appendLog("监听已启动: 0.0.0.0:" + port);
            ioExecutor.submit(this::listenLoop);
        } catch (Exception ex) {
            appendLog("启动监听失败: " + ex.getMessage());
        }
    }

    private void listenLoop() {
        byte[] buf = new byte[2048];
        while (listenSocket != null && !listenSocket.isClosed()) {
            try {
                DatagramPacket packet = new DatagramPacket(buf, buf.length);
                listenSocket.receive(packet);
                int len = packet.getLength();
                secondBytes.addAndGet(len);
                totalBytes.addAndGet(len);
            } catch (Exception ex) {
                if (listenSocket != null && !listenSocket.isClosed()) {
                    appendLog("接收异常: " + ex.getMessage());
                }
                break;
            }
        }
    }

    private void toggleSending() {
        sending = sendToggle.isSelected();
        if (sending) {
            sendToggle.setText("发送开启");
            ioExecutor.submit(this::sendLoop);
            appendLog("持续随机发送已开启");
        } else {
            sendToggle.setText("发送关闭");
            appendLog("持续随机发送已关闭");
        }
    }

    private void sendLoop() {
        SecureRandom random = new SecureRandom();
        byte[] payload = new byte[512];
        while (sending) {
            try {
                int targetPort = Integer.parseInt(targetPortField.getText().trim());
                InetAddress targetIp = InetAddress.getByName(targetIpField.getText().trim());
                if (sendSocket == null || sendSocket.isClosed()) {
                    sendSocket = new DatagramSocket();
                }
                random.nextBytes(payload);
                DatagramPacket packet = new DatagramPacket(payload, payload.length, targetIp, targetPort);
                sendSocket.send(packet);
                Thread.sleep(20);
            } catch (Exception ex) {
                appendLog("发送异常: " + ex.getMessage());
                sending = false;
                SwingUtilities.invokeLater(() -> {
                    sendToggle.setSelected(false);
                    sendToggle.setText("发送关闭");
                });
                break;
            }
        }
    }

    private void refreshRate() {
        long bytes = secondBytes.getAndSet(0);
        long total = totalBytes.get();
        SwingUtilities.invokeLater(() -> rxRateLabel.setText("接收速率: " + bytes + " B/s | 总接收: " + total + " B"));
    }

    private void appendLog(String msg) {
        SwingUtilities.invokeLater(() -> logArea.append(msg + "\n"));
    }

    private void closeListen() {
        if (listenSocket != null) {
            listenSocket.close();
            listenSocket = null;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new UdpTestTool().setVisible(true));
    }
}
