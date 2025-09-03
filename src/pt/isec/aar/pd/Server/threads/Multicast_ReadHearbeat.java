package pt.isec.aar.pd.Server.threads;

import pt.isec.aar.pd.Server.model.data.HeartBeat;

import java.io.*;
import java.net.*;

import static pt.isec.aar.pd.Server.model.data.CONSTANTS.TIMETOUT_SERVER_BACKUP;

public class Multicast_ReadHearbeat extends Thread {
    public static int MAX_SIZE = 1000;
    protected MulticastSocket s;
    protected HeartBeat serverData_backup;

    boolean timeout = false;
    int timeout_current_seconds = 0;

    public Multicast_ReadHearbeat(MulticastSocket s, HeartBeat serverData_backup){
        this.s = s;
        this.serverData_backup = serverData_backup;

        Thread timerThread = new Thread(() -> {
            while (true) {
                try {
                    ++timeout_current_seconds;

                    if (timeout_current_seconds == TIMETOUT_SERVER_BACKUP) {
                        System.out.println("\nNão foi recebido nenhum 'HEARBEAT' do servidor principal em 30 segundos!");
                        System.exit(-1);
                    }

                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
        });
        timerThread.start();
    }

    @Override
    public void run() {
        Object obj;
        DatagramPacket pkt;
        HeartBeat serverData ;
        if (s == null)
            return;

        try {
            boolean firstHeartbeat = true;
            while (!timeout) {

                pkt = new DatagramPacket(new byte[MAX_SIZE], MAX_SIZE);
                //MulticastSocket recebe o pacote
                s.receive(pkt);

                //Abre o pacote
                try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(pkt.getData(), 0, pkt.getLength()))) {
                    //Lê o objeto
                    obj = in.readObject();

                    if (obj instanceof HeartBeat) {

                        serverData = (HeartBeat) obj;

                        System.out.print("\nRECEIVED HEARTBEAT FROM " + serverData.getServerIP() + ":" + serverData.getServerPort());
                        System.out.println("\n[INFO]\n-> DatabaseVersion: " + serverData.getServerDbVersion());
                        if (serverData.getServerIP() != null && serverData.getServerPort() > 0) {
                            serverData_backup.setServerIP(serverData.getServerIP());
                            serverData_backup.setServerPort(serverData.getServerPort());
                            timeout_current_seconds = 0; // Reset do temporizador

                            int localDbVersion = serverData_backup.getServerDbVersion();
                            int receivedDbVersion = serverData.getServerDbVersion();

                            if (firstHeartbeat) {
                                serverData_backup.updateDbVersion(receivedDbVersion);
                                firstHeartbeat = false;
                            } else {
                                if (receivedDbVersion != localDbVersion) {
                                    if (serverData.getQueries().isEmpty()) {
                                        System.out.println("VERSÃO DA BASE DE DADOS DIFERENTE! Finalizando o servidor de backup.");
                                        System.exit(-1);
                                    } else if (receivedDbVersion != localDbVersion + 1) {
                                        System.out.println("VERSÃO DA BASE DE DADOS DIFERENTE DO VALOR LOCAL + 1! Finalizando o servidor de backup.");
                                        System.exit(-1);
                                    }
                                    serverData_backup.updateDbVersion(receivedDbVersion);
                                }
                            }

                            System.out.println("-> DatabaseVersion: " + serverData_backup.getServerDbVersion());
                            System.out.println("-> ServerIP: " + serverData_backup.getServerIP());
                            System.out.println("-> ServerPort: " + serverData_backup.getServerPort());
                        } else {
                            System.out.println("Received invalid HeartBeat data!");
                        }
                    }


                } catch (ClassNotFoundException e) {
                    System.out.println();
                    System.out.println("Mensagem recebida de tipo inesperado! " + e);
                } catch (IOException e) {
                    System.out.println();
                    System.out.println("Impossibilidade de aceder ao conteudo da mensagem recebida! " + e);
                    e.printStackTrace();
                } catch (Exception e) {
                    System.out.println();
                    System.out.println("Excepcao: " + e);
                }

            }

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}