package pt.isec.aar.pd.Server.model;

import pt.isec.aar.pd.Server.model.data.HeartBeat;
import pt.isec.aar.pd.Server.model.jdbc.ManageDB;
import pt.isec.aar.pd.Server.threads.Multicast_SendHeartbeat;
import pt.isec.aar.pd.Server.threads.ProcessClientThread;
import pt.isec.aar.pd.utils.RESPONSE_SERVER_TO_SERVERBACKUP;
import pt.isec.aar.pd.utils.RESPONSE_SERVER_TO_CLIENT;

import java.io.*;
import java.net.*;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Timer;
import java.util.TimerTask;
import java.util.concurrent.ConcurrentHashMap;
import static pt.isec.aar.pd.Server.model.data.CONSTANTS.*;

public class Server {
    ManageDB manageDB;
    private final int PORT;
    private final String DB_PATH;
    HeartBeat serverData;
    private ArrayList<String> loggedIn;
    private static ConcurrentHashMap<String, ObjectOutputStream> clientConnections = new ConcurrentHashMap<>();


    public Server(int PORT, String DB_PATH) {
        this.PORT = PORT;
        this.DB_PATH = DB_PATH;
        this.loggedIn = new ArrayList<>();
        try {
            manageDB = new ManageDB(DB_PATH);
            if (manageDB.connectDB()) {
                System.out.println("Conectado à base de dados");
                //manageDB.dropTables();
                manageDB.createDB();
                serverData = new HeartBeat(InetAddress.getLocalHost().getHostAddress(), PORT, manageDB.getDB_version());
                System.out.println("Base de dados Criada");
            } else {
                System.out.println("Não foi possível conectar à base de dados");
                System.exit(-1);
            }
        } catch (UnknownHostException e) {
            e.printStackTrace();
            System.out.println("Erro ao obter o endereço do host.");
        }
    }

    public void start() {

        System.out.println("Server: " + PORT + " iniciado");

        //ServerMain = new ServerMain(PORT, manageDB, loggedIn);

        // Initialize and configure the MulticastSocket
        try {
            MulticastSocket multicastSocket;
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
            System.out.println("Joined multicast group " + MULTICAST_IP + " on port " + MULTICAST_PORT);

        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        new Multicast_SendHeartbeat(serverData).start();

        // Start the heartbeat timer
        //startHeartbeat();

        // ================================= CRIAR SERVER SOCKET E ACEITAR CLIENTES =================================
        try (ServerSocket socket = new ServerSocket(PORT)) {
            System.out.println("Server: " + InetAddress.getLocalHost().getHostAddress() + " iniciado na porta " + PORT);

            while (true) {
                //Referência para o socket do cliente que se conectou
                Socket nextClient = socket.accept();
                System.out.println("Cliente conectado: " + nextClient.getInetAddress().getHostAddress() + ":" + nextClient.getPort());
                //Para cada cliente que se conecta, cria uma thread para o atender
                boolean atualizaBD = false;
                new ProcessClientThread(atualizaBD,nextClient, manageDB, serverData, loggedIn).start();

                /*try (OutputStream out = nextClient.getOutputStream();
                     FileInputStream fis = new FileInputStream(DB_PATH)) {
                    int contador = 0;

                    byte[] buffer = new byte[DATABASE_MAX_SIZE];
                    int bytesRead;

                    System.out.println("Enviando base de dados...");
                    while ((bytesRead = fis.read(buffer)) != -1) {
                        out.write(buffer, 0, bytesRead);
                        contador += bytesRead;
                    }
                    System.out.println("Tamanho:" + contador);

                    System.out.println("Base de dados enviada com sucesso!");
                } catch (IOException e) {
                    System.err.println("Erro ao enviar a base de dados: " + e.getMessage());
                }*/

            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static void registerClient(String email, ObjectOutputStream oout) {
        clientConnections.put(email, oout);
    }
    public static void removeClient(String email) {
        clientConnections.remove(email);
    }

    public static void notifyClient(String email, RESPONSE_SERVER_TO_CLIENT notification) {
        ObjectOutputStream clientOutput = clientConnections.get(email);
        if (clientOutput != null) {
            try {

                clientOutput.writeObject(notification);
                clientOutput.flush();
                System.out.println("Enviei notification para"+ email);
            } catch (IOException e) {
                System.out.println("Erro ao notificar cliente " + email + ": " + e.getMessage());
            }
        }
    }
    public static ConcurrentHashMap<String, ObjectOutputStream> getClientConnections() {
        return clientConnections;
    }
}
