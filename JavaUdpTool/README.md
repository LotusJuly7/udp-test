# Java UDP 网络测试工具

## 在 Eclipse 中识别为 Java 项目

本目录已包含 Eclipse 所需的 `.project` 和 `.classpath` 文件，直接导入即可：

1. Eclipse -> `File` -> `Import...`
2. 选择 `General` -> `Existing Projects into Workspace`
3. `Select root directory` 指向 `JavaUdpTool`
4. 点击 `Finish`

如果 Eclipse 没自动识别：右键项目 -> `Configure` -> `Convert to Java Project`。

## 命令行运行

```bash
javac -d out src/com/example/udptest/UdpTestTool.java
java -cp out com.example.udptest.UdpTestTool
```

## 功能
- 设置本机监听端口
- 设置目标 IP/端口
- 切换发送开关后持续发送随机 UDP 数据
- 无论发送是否开启，都每秒显示接收速率（B/s）
