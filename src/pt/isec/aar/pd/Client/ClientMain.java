package pt.isec.aar.pd.Client;

import pt.isec.aar.pd.Client.communication.ManageConnections;
import pt.isec.aar.pd.Client.ui.text.ClientUI;

public class ClientMain {
    public static ManageConnections mc;

    public static void main(String[] args) {
        if (args.length != 2) {
            System.err.println("Invalid number of arguments provided. Usage: java ClientMain.jar <server_ip> <server_port>");
            System.exit(-1);
        }

        final String SERVER_IP = args[0];
        final int SERVER_PORT = Integer.parseInt(args[1]);

        System.out.println("Connecting to server at " + SERVER_IP + ":" + SERVER_PORT);

        try {
            mc = new ManageConnections(SERVER_IP, SERVER_PORT);
            System.out.println("Connected to server");
            ClientUI ui = new ClientUI(mc);
            System.out.println("----------");
            ui.start();
        } catch (RuntimeException e) {
            System.err.println("Falha a conectar ao servidor, servidor offline ou dados inválidos");
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }
}