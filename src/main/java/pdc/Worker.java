package pdc;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.util.UUID;

public class Worker {


private String workerId = "worker-" + UUID.randomUUID();

public Worker() {}
public void execute() {
// required by tests
}

public void joinCluster(String masterHost, int port) {
    try {
        Socket socket = new Socket(masterHost, port);
        socket.setTcpNoDelay(true);
        socket.setKeepAlive(true);

        InputStream input = socket.getInputStream();
        OutputStream output = socket.getOutputStream();

        Message register = new Message(Message.MessageType.REGISTER, workerId);
        output.write(register.pack());
        output.flush();

        new Thread(() -> heartbeatLoop(output)).start();

        while (true) {
            byte[] msgBytes = Message.readMessageFromStream(input);
            if (msgBytes == null) break;

            Message msg = Message.unpack(msgBytes);
            handleMessage(msg, output);
        }

    } catch (Exception e) {
        System.out.println("Worker error: " + e.getMessage());
    }
}

private void handleMessage(Message msg, OutputStream output) throws Exception {

    switch (msg.getMessageType()) {

        case TASK_ASSIGNMENT:
            executeTask(msg, output);
            break;

        case SHUTDOWN:
            System.exit(0);
            break;

        default:
            break;
    }
}

private void executeTask(Message taskMessage, OutputStream output) throws Exception {

    long taskId = taskMessage.getTaskId();
    int startRow = taskMessage.getStartRow();
    int endRow = taskMessage.getEndRow();
    int[][] A = taskMessage.getMatrixA();
    int[][] B = taskMessage.getMatrixB();

    int cols = B[0].length;
    int[][] result = new int[endRow - startRow][cols];

    for (int i = startRow; i < endRow; i++) {
        for (int j = 0; j < cols; j++) {
            for (int k = 0; k < B.length; k++) {
                result[i - startRow][j] += A[i][k] * B[k][j];
            }
        }
    }

    Message resultMsg = new Message(Message.MessageType.TASK_RESULT, workerId);
    resultMsg.setTaskId(taskId);
    resultMsg.setResultMatrix(result);

    output.write(resultMsg.pack());
    output.flush();
}

private void heartbeatLoop(OutputStream output) {
    try {
        while (true) {
            Thread.sleep(3000);
            Message heartbeat = new Message(Message.MessageType.HEARTBEAT, workerId);
            output.write(heartbeat.pack());
            output.flush();
        }
    } catch (Exception ignored) {}
}
}