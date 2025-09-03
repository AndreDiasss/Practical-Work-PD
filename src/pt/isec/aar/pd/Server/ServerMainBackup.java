package pt.isec.aar.pd.Server;

import pt.isec.aar.pd.Server.model.ServerBackup;
import pt.isec.aar.pd.Server.model.data.HeartBeat;

import java.io.File;
import java.net.*;

import static pt.isec.aar.pd.Server.model.data.CONSTANTS.MAIN_SERVER_PORT;

public class ServerMainBackup {
    public static void main(String[] args) {

        if(args.length != 1){
            System.err.println("Invalid number of arguments");
            System.exit(-1);
        }

        final String DB_BACKUP_PATH = args[0];


        try {
            System.out.println("Starting backup server...");
            // Iniciar o servidor de backup
            ServerBackup sb = new ServerBackup(DB_BACKUP_PATH, InetAddress.getLocalHost().getHostAddress(), MAIN_SERVER_PORT);
            sb.start();
        } catch (Exception e) {
            System.err.println("Erro fatal ao iniciar o servidor de backup: " + e.getMessage());
            e.printStackTrace();
            System.exit(-1);
        }
    }
}