package com.example.udptest;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.*;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.security.SecureRandom;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

public class MainActivity extends Activity {
    private EditText etListenPort;
    private EditText etTargetIp;
    private EditText etTargetPort;
    private ToggleButton tbSend;
    private TextView tvRate;
    private TextView tvLog;

    private volatile DatagramSocket listenSocket;
    private volatile DatagramSocket sendSocket;
    private volatile boolean sending = false;

    private final ExecutorService ioPool = Executors.newCachedThreadPool();
    private final Handler uiHandler = new Handler(Looper.getMainLooper());

    private final AtomicLong secondBytes = new AtomicLong(0);
    private final AtomicLong totalBytes = new AtomicLong(0);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etListenPort = findViewById(R.id.etListenPort);
        etTargetIp = findViewById(R.id.etTargetIp);
        etTargetPort = findViewById(R.id.etTargetPort);
        tbSend = findViewById(R.id.tbSend);
        tvRate = findViewById(R.id.tvRate);
        tvLog = findViewById(R.id.tvLog);

        Button btnStartListen = findViewById(R.id.btnStartListen);
        btnStartListen.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startListen();
            }
        });

        tbSend.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                sending = isChecked;
                if (isChecked) {
                    log("持续随机发送已开启");
                    ioPool.submit(new Runnable() {
                        @Override
                        public void run() {
                            sendLoop();
                        }
                    });
                } else {
                    log("持续随机发送已关闭");
                }
            }
        });

        uiHandler.post(rateTask);
    }

    private void startListen() {
        closeListen();
        try {
            int listenPort = Integer.parseInt(etListenPort.getText().toString().trim());
            listenSocket = new DatagramSocket(listenPort);
            log("监听已启动: 0.0.0.0:" + listenPort);
            ioPool.submit(new Runnable() {
                @Override
                public void run() {
                    listenLoop();
                }
            });
        } catch (Exception e) {
            log("启动监听失败: " + e.getMessage());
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
            } catch (Exception e) {
                if (listenSocket != null && !listenSocket.isClosed()) {
                    log("接收异常: " + e.getMessage());
                }
                break;
            }
        }
    }

    private void sendLoop() {
        SecureRandom random = new SecureRandom();
        byte[] payload = new byte[512];
        while (sending) {
            try {
                int targetPort = Integer.parseInt(etTargetPort.getText().toString().trim());
                String targetIp = etTargetIp.getText().toString().trim();
                InetAddress addr = InetAddress.getByName(targetIp);
                if (sendSocket == null || sendSocket.isClosed()) {
                    sendSocket = new DatagramSocket();
                }
                random.nextBytes(payload);
                DatagramPacket packet = new DatagramPacket(payload, payload.length, addr, targetPort);
                sendSocket.send(packet);
                Thread.sleep(20);
            } catch (Exception e) {
                log("发送异常: " + e.getMessage());
                sending = false;
                uiHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        tbSend.setChecked(false);
                    }
                });
                break;
            }
        }
    }

    private final Runnable rateTask = new Runnable() {
        @Override
        public void run() {
            long bps = secondBytes.getAndSet(0);
            long total = totalBytes.get();
            tvRate.setText("接收速率: " + bps + " B/s | 总接收: " + total + " B");
            uiHandler.postDelayed(this, 1000);
        }
    };

    private void closeListen() {
        if (listenSocket != null) {
            listenSocket.close();
            listenSocket = null;
        }
    }

    private void log(final String msg) {
        uiHandler.post(new Runnable() {
            @Override
            public void run() {
                tvLog.append(msg + "\n");
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        sending = false;
        closeListen();
        if (sendSocket != null) {
            sendSocket.close();
        }
        ioPool.shutdownNow();
        uiHandler.removeCallbacksAndMessages(null);
    }
}
