package pt.isec.aar.pd.Server;

import pt.isec.aar.pd.Server.model.Server;

public class ServerMain {
    public static void main(String[] args) {

        System.out.println("|-------> ServerMain <--------|" );
        if(args.length != 2){
            System.err.println("Invalid number of arguments");
            System.exit(-1);
        }
        final int TCP_PORT = Integer.parseInt(args[0]);
        final String DB_PATH = args[1];
        Server s = new Server(TCP_PORT, DB_PATH);
        System.out.println("Server started");
        s.start();
    }
}
