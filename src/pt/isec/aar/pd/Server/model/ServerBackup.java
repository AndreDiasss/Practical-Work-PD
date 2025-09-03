package pt.isec.aar.pd.Server.model;

import pt.isec.aar.pd.Server.model.data.HeartBeat;
import pt.isec.aar.pd.Server.threads.Multicast_ReadHearbeat;
import pt.isec.aar.pd.utils.REQUESTS;
import pt.isec.aar.pd.utils.REQUEST_SERVERBACKUP_TO_SERVER;
import pt.isec.aar.pd.utils.RESPONSE_SERVER_TO_SERVERBACKUP;

import java.io.*;
import java.net.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Timer;
import java.util.TimerTask;

import static java.lang.System.in;
import static pt.isec.aar.pd.Server.model.data.CONSTANTS.*;

public class ServerBackup {
    private String dbPath;
    private HeartBeat serverData;
    private String serverHost;
    private int serverPort;
    private ArrayList<String> sqlQueries;


    public ServerBackup(String dbPath, String serverHost, int serverPort) {
        this.dbPath = dbPath;
        this.serverHost = serverHost;
        this.serverPort = serverPort;
        this.serverData = new HeartBeat();
    }


    public void start() {
        File db_directory = new File(dbPath.trim());


        if(!db_directory.isDirectory() || !db_directory.exists()){
            System.out.println("Diretório da base de dados não existe ou não é válido!");
            System.exit(-1);
        }

        File[] files = db_directory.listFiles();
        if(files != null){
            if(files.length != 0){
                System.out.println("Diretório não está vazio!");
                System.exit(-1);
            }
        }
        // ================================= MULTICAST =================================
        MulticastSocket multicastSocket;
        try {
            InetAddress group = InetAddress.getByName(MULTICAST_IP);
            int port = MULTICAST_PORT;
            NetworkInterface nif;
            try {
                nif = NetworkInterface.getByInetAddress(InetAddress.getByName(NETWORK_INTERFACE));
            } catch (SocketException | UnknownHostException e) {
                nif = NetworkInterface.getByName(NETWORK_INTERFACE);
            }

            multicastSocket = new MulticastSocket(port);
            multicastSocket.joinGroup(new InetSocketAddress(group, port), nif);

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        // Inicia a thread para escutar os heartbeats
        new Multicast_ReadHearbeat(multicastSocket, serverData).start();

        // Aguarde os dados do heartbeat
        while (serverData.getServerPort() == 0 || serverData.getServerIP() == null) {
            try {
                System.out.println("Waiting for HeartBeat data...");
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
        System.out.println("Port:" + serverData.getServerPort() + "\nHost: " + serverData.getServerIP());

        // ================================= TCP =================================
        connectToServer(dbPath);
    }

    // Método para conectar ao servidor principal via TCP
    private void connectToServer(String dbPath) {
        try (Socket socket = new Socket(serverData.getServerIP(), serverData.getServerPort())) {
            System.out.println("Connected to server: " + serverData.getServerIP() + ":" + serverData.getServerPort());
            ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
            ObjectInputStream in = new ObjectInputStream(socket.getInputStream());
            boolean firstTime = true;


            while (true) {
                if (!firstTime && serverData.getServerDbVersion() == getDbVersion()) {
                    Thread.sleep(1000);
                }else{
                    REQUEST_SERVERBACKUP_TO_SERVER request = new REQUEST_SERVERBACKUP_TO_SERVER();
                    request.msgCode = REQUESTS.SERVER_REQUEST_SEND_DB;
                    out.writeObject(request);
                    out.flush();

                    RESPONSE_SERVER_TO_SERVERBACKUP response = (RESPONSE_SERVER_TO_SERVERBACKUP) in.readObject();

                    if (firstTime || response.resultado && response.dbVersion != getDbVersion()) {
                        System.out.println(response.response);
                        byte[] dbData = response.dataBaseCopia;
                        String dbPath1 = dbPath + "/replica.db";
                        try (FileOutputStream fileOut = new FileOutputStream(dbPath1)) {
                            fileOut.write(dbData);
                        }
                        System.out.println("Database replica saved to: " + dbPath1);
                    } else {
                        System.err.println("Error receiving database from server");
                    }
                    firstTime = false;
                }
            }
        } catch (SocketException e) {
            System.err.println("Connection reset by peer: " + e.getMessage());
        }catch (IOException | ClassNotFoundException e) {
            e.printStackTrace();
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        } finally {
            System.out.println("Connection closed");
        }
    }

    private int getDbVersion() {
            String dbUrl = "jdbc:sqlite:" + dbPath + "/replica.db";
            try (Connection connection = DriverManager.getConnection(dbUrl);
                 Statement statement = connection.createStatement()) {

                String query = "SELECT version FROM db_version";
                ResultSet resultSet = statement.executeQuery(query);

                if (resultSet.next()) {
                    return resultSet.getInt("version");
                } else {
                    return -1; // No version found
                }
            } catch (SQLException e) {
                e.printStackTrace();
                return -99; // Database error
            }
        }
}
