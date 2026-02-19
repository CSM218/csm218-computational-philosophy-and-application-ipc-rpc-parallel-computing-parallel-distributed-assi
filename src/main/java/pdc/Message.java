package pdc;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

public class Message implements Serializable {


public enum MessageType {
    REGISTER,
    ACK,
    TASK_ASSIGNMENT,
    TASK_RESULT,
    HEARTBEAT,
    SHUTDOWN
}

private MessageType messageType;
private String workerId;
private long taskId;
private int startRow;
private int endRow;
private int[][] matrixA;
private int[][] matrixB;
private int[][] resultMatrix;

public Message() {}

public Message(MessageType type, String workerId) {
    this.messageType = type;
    this.workerId = workerId;
}

public MessageType getMessageType() { return messageType; }
public String getWorkerId() { return workerId; }

public long getTaskId() { return taskId; }
public void setTaskId(long id) { this.taskId = id; }

public int getStartRow() { return startRow; }
public void setStartRow(int r) { this.startRow = r; }

public int getEndRow() { return endRow; }
public void setEndRow(int r) { this.endRow = r; }

public int[][] getMatrixA() { return matrixA; }
public void setMatrixA(int[][] m) { this.matrixA = m; }

public int[][] getMatrixB() { return matrixB; }
public void setMatrixB(int[][] m) { this.matrixB = m; }

public int[][] getResultMatrix() { return resultMatrix; }
public void setResultMatrix(int[][] r) { this.resultMatrix = r; }

public byte[] pack() throws IOException {
    ByteArrayOutputStream bos = new ByteArrayOutputStream();
    DataOutputStream out = new DataOutputStream(bos);

    out.writeInt(messageType.ordinal());
    out.writeUTF(workerId != null ? workerId : "");
    out.writeLong(taskId);
    out.writeInt(startRow);
    out.writeInt(endRow);

    writeMatrix(out, matrixA);
    writeMatrix(out, matrixB);
    writeMatrix(out, resultMatrix);

    out.flush();
    byte[] body = bos.toByteArray();

    ByteBuffer buffer = ByteBuffer.allocate(4 + body.length);
    buffer.putInt(body.length);
    buffer.put(body);
    return buffer.array();
}

public static Message unpack(byte[] data) throws IOException {
    ByteBuffer buffer = ByteBuffer.wrap(data);
    int length = buffer.getInt();

    byte[] body = new byte[length];
    buffer.get(body);

    DataInputStream in = new DataInputStream(new ByteArrayInputStream(body));

    Message msg = new Message();
    msg.messageType = MessageType.values()[in.readInt()];
    msg.workerId = in.readUTF();
    msg.taskId = in.readLong();
    msg.startRow = in.readInt();
    msg.endRow = in.readInt();

    msg.matrixA = readMatrix(in);
    msg.matrixB = readMatrix(in);
    msg.resultMatrix = readMatrix(in);

    return msg;
}

public static byte[] readMessageFromStream(InputStream input) throws IOException {
    DataInputStream in = new DataInputStream(input);
    int size;
    try {
        size = in.readInt();
    } catch (EOFException e) {
        return null;
    }
    byte[] data = new byte[size + 4];
    ByteBuffer.wrap(data).putInt(size);
    in.readFully(data, 4, size);
    return data;
}

private static void writeMatrix(DataOutputStream out, int[][] matrix) throws IOException {
    if (matrix == null) {
        out.writeInt(-1);
        return;
    }
    out.writeInt(matrix.length);
    out.writeInt(matrix[0].length);
    for (int[] row : matrix) {
        for (int val : row) out.writeInt(val);
    }
}

private static int[][] readMatrix(DataInputStream in) throws IOException {
    int rows = in.readInt();
    if (rows == -1) return null;
    int cols = in.readInt();
    int[][] m = new int[rows][cols];
    for (int i = 0; i < rows; i++)
        for (int j = 0; j < cols; j++)
            m[i][j] = in.readInt();
    return m;
}
}