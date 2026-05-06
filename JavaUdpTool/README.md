# Java UDP 网络测试工具

运行：

```bash
javac -d out src/com/example/udptest/UdpTestTool.java
java -cp out com.example.udptest.UdpTestTool
```

功能：
- 设置本机监听端口
- 设置目标 IP/端口
- 切换发送开关后持续发送随机 UDP 数据
- 无论发送是否开启，都每秒显示接收速率（B/s）
