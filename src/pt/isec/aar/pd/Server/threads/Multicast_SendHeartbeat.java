package pt.isec.aar.pd.Server.threads;

import pt.isec.aar.pd.Server.model.data.HeartBeat;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;

import static pt.isec.aar.pd.Server.model.data.CONSTANTS.*;

public class Multicast_SendHeartbeat extends Thread {
    private final HeartBeat serverData;
    private DatagramSocket datagramSocket;

    public Multicast_SendHeartbeat(HeartBeat serverData) {
        this.serverData = serverData;

        try {
            datagramSocket = new DatagramSocket();
        } catch (SocketException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void run() {
        while (true) {
            try {
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                ObjectOutputStream oos = new ObjectOutputStream(baos);

                oos.writeObject(serverData);

                //Converte o serverData para um array de bytes
                byte[] msgBytes = baos.toByteArray();

                InetAddress ipMulticast = InetAddress.getByName(MULTICAST_IP);

                DatagramPacket dpSend = new DatagramPacket(
                        msgBytes,
                        msgBytes.length,
                        ipMulticast,
                        MULTICAST_PORT
                );
                datagramSocket.send(dpSend);
                System.out.println("Sending HeartBeat: IP = " + serverData.getServerIP() + ", Port = " + serverData.getServerPort());

                Thread.sleep(TIMEOUT_HEARTBEAT);
            } catch (InterruptedException | IOException e) {
                throw new RuntimeException(e);
            }
        }
    }
}
