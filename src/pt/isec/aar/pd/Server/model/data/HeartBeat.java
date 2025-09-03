package pt.isec.aar.pd.Server.model.data;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.util.ArrayList;

import static pt.isec.aar.pd.Server.model.data.CONSTANTS.MULTICAST_IP;
import static pt.isec.aar.pd.Server.model.data.CONSTANTS.MULTICAST_PORT;

public class HeartBeat implements Serializable {
    private static final long serialVersionUID = 1L;

    private String serverAddress;
    private int port;
    private int dbVersion;
    private ArrayList<String> queries;

    public HeartBeat() {
        this.serverAddress = null;
        this.port = 0;
        this.dbVersion = 0;
        this.queries = new ArrayList<>();
    }

    public HeartBeat(String serverAddress, int port, int dbVersion) {
        this.serverAddress = serverAddress;
        this.port = port;
        this.dbVersion = dbVersion;
        this.queries = new ArrayList<>();
    }

    public void sendHeartbeatWithQueries(ArrayList<String> queries) {
        this.queries = queries;
        try (DatagramSocket socket = new DatagramSocket()) {
            InetAddress group = InetAddress.getByName(MULTICAST_IP);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ObjectOutputStream oos = new ObjectOutputStream(baos);
            oos.writeObject(this);
            byte[] buffer = baos.toByteArray();
            DatagramPacket packet = new DatagramPacket(buffer, buffer.length, group, MULTICAST_PORT);
            socket.send(packet);
            System.out.println("Heartbeat sent with queries: " + queries);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public String getServerIP() {
        return serverAddress;
    }

    public void setServerIP(String serverAddress) {
        this.serverAddress = serverAddress;
    }

    public int getServerPort() {
        return port;
    }

    public void setServerPort(int port) {
        this.port = port;
    }

    public int getServerDbVersion() {
        return dbVersion;
    }

    public void updateDbVersion(int dbVersion) {
        this.dbVersion = dbVersion;
    }

    public ArrayList<String> getQueries() {
        return queries;
    }
}