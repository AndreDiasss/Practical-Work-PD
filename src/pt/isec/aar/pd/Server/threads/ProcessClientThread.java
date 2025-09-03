    package pt.isec.aar.pd.Server.threads;
    
    import pt.isec.aar.pd.Server.model.data.HeartBeat;
    import pt.isec.aar.pd.Server.model.jdbc.ManageDB;
    import pt.isec.aar.pd.utils.*;
    import pt.isec.aar.pd.Server.model.Server;
    import pt.isec.aar.pd.utils.REQUESTS;

    import java.io.*;
    import java.net.Socket;
    import java.net.SocketException;
    import java.nio.file.Files;
    import java.sql.SQLException;
    import java.util.ArrayList;
    import java.util.List;
    
    import static pt.isec.aar.pd.Server.model.data.CONSTANTS.TIMEOUT_CLIENT_MILLISECONDS;
    
    public class ProcessClientThread extends Thread {
        private Socket nextClient;
        ManageDB manageDB;
        HeartBeat serverData;
        ArrayList<String> loggedIn;
        RESPONSE_SERVER_TO_CLIENT response = new RESPONSE_SERVER_TO_CLIENT();
        REQUEST_CLIENT_TO_SERVER requestClientServer = new REQUEST_CLIENT_TO_SERVER();
        boolean atualizaBD;

        public ProcessClientThread(boolean atualizaBD,Socket nextClient, ManageDB manageDB, HeartBeat serverData, ArrayList<String> loggedIn) {
            this.nextClient = nextClient;
            this.manageDB = manageDB;
            this.serverData = serverData;
            this.loggedIn = loggedIn;
            this.atualizaBD = atualizaBD;
            try {
                nextClient.setSoTimeout(TIMEOUT_CLIENT_MILLISECONDS);   // TIMEOUT PARA DESCONECTAR CLIENTE INATIVO
            } catch (SocketException e) {
                throw new RuntimeException(e);
            }
        }

        @Override
        public void run() {
            System.out.println("Cliente -> " + nextClient.getInetAddress().getHostAddress() + ":" + nextClient.getPort() + " conectado");
            try (
                    ObjectOutputStream oout = new ObjectOutputStream(nextClient.getOutputStream());
                    ObjectInputStream oin = new ObjectInputStream(nextClient.getInputStream())
            ) {
                while (!nextClient.isClosed()) {
                    try {
                        Object receivedObject = oin.readObject();

                        if(atualizaBD){
                            response.response = "[Server] - Base de dados a ser atualizada... Por favor aguarde!";
                            response.resultado = false;
                        }else {
                            if (receivedObject instanceof REQUEST_CLIENT_TO_SERVER) {
                                requestClientServer = (REQUEST_CLIENT_TO_SERVER) receivedObject;
                                handleClientRequest(requestClientServer, oout);  // TRATAR PEDIDO DO CLIENTE

                            } else if (receivedObject instanceof REQUEST_SERVERBACKUP_TO_SERVER) {
                                atualizaBD = true;
                                handleServerBackupRequest(oout); // TRATAR PEDIDO DO SERVER BACKUP
                                atualizaBD = false;
                            } else {
                                System.out.println("Objeto recebido errado");
                            }
                        }
                    } catch (SocketException e) {
                    System.err.println("Client connection reset: " + e.getMessage());
                    break; // Exit the loop and close the connection
                } catch (EOFException e) {
                    System.err.println("Client disconnected: " + e.getMessage());
                    break; // Exit the loop and close the connection
                } catch (ClassNotFoundException | SQLException e) {
                    e.printStackTrace();
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            try {
                loggedIn.remove(requestClientServer.email);
                nextClient.close();
                System.out.println("Connection closed");
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        }

        private void handleClientRequest(REQUEST_CLIENT_TO_SERVER requestClientServer, ObjectOutputStream oout) throws IOException, SQLException {
            String Notification;
            if (requestClientServer != null) {

                response = new RESPONSE_SERVER_TO_CLIENT();

                switch (requestClientServer.msgCode) {
                    case REQUESTS.CLIENT_REQUEST_LOGOUT -> {
                        response.response = "Utilizador deslogado com sucesso!";
                        response.resultado = true;

                        loggedIn.remove(requestClientServer.email);
                        Server.removeClient(requestClientServer.email);
                        System.out.println("Utilizador -> " + requestClientServer.email + " Terminou sessao!");
                        oout.writeObject(response);

                        nextClient.setSoTimeout(TIMEOUT_CLIENT_MILLISECONDS);
                    }

                    case REQUESTS.CLIENT_REQUEST_REGISTER -> {

                        if (manageDB.addNewUser(requestClientServer.name, requestClientServer.email, requestClientServer.password, requestClientServer.phoneNumber)) {
                            response.response = "Utilizador registado com sucesso!";
                            response.clientData.add(requestClientServer.name);
                            response.clientData.add(requestClientServer.email);
                            response.clientData.add(requestClientServer.password);
                            response.clientData.add(requestClientServer.phoneNumber);
                            response.resultado = true;
                        } else {
                            response.response = "Utilizador já registado!";
                            response.resultado = false;
                        }
                        manageDB.updateDB_version();
                        serverData.updateDbVersion(manageDB.getDB_version());
                        serverData.sendHeartbeatWithQueries(manageDB.getSqlQueries());
                        oout.writeObject(response);
                        oout.flush();
                    }

                    case REQUESTS.CLIENT_REQUEST_LOGIN -> {

                        if (loggedIn.contains(requestClientServer.email)) {
                            response.response = "Utilizador já logado!";
                            response.resultado = false;
                            oout.writeObject(response);
                            oout.flush();
                        } else {
                            if (manageDB.login(requestClientServer.email, requestClientServer.password)) {

                                // DISABLE SOCKET TIMEOUT
                                nextClient.setSoTimeout(0);

                                System.out.println("Cliente: " + requestClientServer.email + " logado com sucesso!");
                                response.response = "Bem-vindo " + requestClientServer.email + " !";
                                response.resultado = true;

                                ArrayList<String> list = manageDB.getClientData(requestClientServer.email);

                                response.clientData.clear(); // Clear the list before adding new data
                                response.clientData.addAll(list);

                                loggedIn.add(requestClientServer.email);
                                Server.registerClient(requestClientServer.email, oout);

                                oout.writeObject(response);
                                oout.flush();

                            } else {
                                response.response = "Credenciais invalidas!";
                                response.resultado = false;
                                oout.writeObject(response);
                                oout.flush();
                            }
                        }
                    }

                    case REQUESTS.CLIENT_REQUEST_EDIT_DATA -> {

                        if (manageDB.editData(requestClientServer.novoEmail, requestClientServer.email, requestClientServer.password, requestClientServer.name, requestClientServer.phoneNumber) != null) {
                            manageDB.updateDB_version();
                            serverData.updateDbVersion(manageDB.getDB_version());
                            serverData.sendHeartbeatWithQueries(manageDB.getSqlQueries());
                            response.response = "Dados alterados com sucesso!";
                            response.resultado = true;

                            ArrayList<String> list = manageDB.getClientData(requestClientServer.novoEmail);

                            response.clientData.clear(); // Clear the list before adding new data
                            response.clientData.addAll(list);

                            oout.writeObject(response);
                        } else {
                            response.response = "Dados não alterados!";
                            response.resultado = false;
                            oout.writeObject(response);
                        }
                    }

                    case REQUESTS.CLIENT_REQUEST_CREATE_GROUP -> {
                        if (manageDB.createGroup(requestClientServer.nomeGrupoAtual, requestClientServer.email)) {
                            manageDB.updateDB_version();
                            serverData.updateDbVersion(manageDB.getDB_version());
                            serverData.sendHeartbeatWithQueries(manageDB.getSqlQueries());

                            response.response = "Grupo criado com sucesso!";
                            response.resultado = true;
                            oout.writeObject(response);
                        } else {
                            response.response = "Grupo não criado!";
                            response.resultado = false;
                            oout.writeObject(response);
                        }
                    }
                    case REQUESTS.CLIENT_REQUEST_LIST_USER_GROUPS -> {
                        List<String> list = manageDB.listUserGroups(requestClientServer.email);
                        response.clientData.clear(); // Clear the list before adding new data
                        response.clientData.addAll(list);
                        response.response = "Grupos listados com sucesso!";
                        oout.writeObject(response);
                    }

                    case REQUESTS.CLIENT_REQUEST_INVITE_USER -> {
                        if (manageDB.inviteUserToGroup(requestClientServer.email, requestClientServer.novoEmail, requestClientServer.nomeGrupoAtual)) {
                            manageDB.updateDB_version();
                            serverData.updateDbVersion(manageDB.getDB_version());
                            serverData.sendHeartbeatWithQueries(manageDB.getSqlQueries());
                            response.response = "Utilizador convidado com sucesso!";
                            response.resultado = true;
                            oout.writeObject(response);
                            //aqui tenho de enviar informação para outros clientes
                            sendInviteNotification(requestClientServer.email,requestClientServer.novoEmail,requestClientServer.nomeGrupoAtual);

                        } else {
                            response.response = "Utilizador não convidado!";
                            response.resultado = false;
                            oout.writeObject(response);
                        }
                    }

                    case REQUESTS.CLIENT_REQUEST_UPDATE_GROUP -> {
                        if (manageDB.updateGroup(requestClientServer.nomeGrupoAtual, requestClientServer.nomeGrupoNovo)) {
                            manageDB.updateDB_version();
                            serverData.updateDbVersion(manageDB.getDB_version());
                            serverData.sendHeartbeatWithQueries(manageDB.getSqlQueries());
                            response.response = "Grupo atualizado com sucesso!";
                            response.resultado = true;
                            oout.writeObject(response);
                            Notification="\n[NOTIFICAÇÃO] O grupo "+ requestClientServer.nomeGrupoAtual+" mudou de nome para "+requestClientServer.nomeGrupoNovo ;
                            sendAtualizationNotification(requestClientServer.nomeGrupoNovo,Notification,requestClientServer.email);
                        } else {
                            response.response = "Grupo não atualizado!";
                            response.resultado = false;
                            oout.writeObject(response);
                        }
                    }
                    case REQUESTS.CLIENT_REQUEST_LIST_PENDING_INVITES -> {
                        List<String> list = manageDB.listPendingInvites(requestClientServer.email);
                        if (list == null) {
                            response.response = "Sem convites pendentes!";
                            response.resultado = false;
                            oout.writeObject(response);
                        }
                        response.clientData.clear();
                        response.clientData.addAll(list);
                        response.response = "Convites pendentes";
                        response.resultado = true;
                        oout.writeObject(response);
                    }
                    case REQUESTS.CLIENT_REQUEST_ACCEPT_INVITE -> {
                        if (manageDB.acceptInvite(requestClientServer.email, requestClientServer.nomeGrupoAtual)) {
                            manageDB.updateDB_version();
                            serverData.updateDbVersion(manageDB.getDB_version());
                            serverData.sendHeartbeatWithQueries(manageDB.getSqlQueries());
                            response.response = "Convite aceite com sucesso!";
                            response.resultado = true;
                            oout.writeObject(response);
                        } else {
                            response.response = "Convite não aceite!";
                            response.resultado = false;
                            oout.writeObject(response);
                        }
                    }
                    case REQUESTS.CLIENT_REQUEST_REJECT_INVITE -> {
                        if (manageDB.rejectInvite(requestClientServer.email, requestClientServer.nomeGrupoAtual)) {
                            manageDB.updateDB_version();
                            serverData.updateDbVersion(manageDB.getDB_version());
                            serverData.sendHeartbeatWithQueries(manageDB.getSqlQueries());
                            response.response = "Convite rejeitado com sucesso!";
                            response.resultado = true;
                            oout.writeObject(response);
                        } else {
                            response.response = "Convite não rejeitado!";
                            response.resultado = false;
                            oout.writeObject(response);
                        }
                    }
                    case REQUESTS.CLIENT_REQUEST_ADD_EXPENSE -> {


                        if (manageDB.addExpense(requestClientServer.grupo, requestClientServer.NomeDespesa, requestClientServer.valorDespesa, requestClientServer.dataDespesa, requestClientServer.clientData, requestClientServer.email, requestClientServer.membroDespesa)) {
                            manageDB.updateDB_version();
                            serverData.updateDbVersion(manageDB.getDB_version());
                            serverData.sendHeartbeatWithQueries(manageDB.getSqlQueries());
                            response.response = "Despesa adicionada com sucesso";
                            response.resultado = true;
                            oout.writeObject(response);
                        } else {
                            response.response = "Erro a adicionar despesa";
                            response.resultado = false;
                            oout.writeObject(response);
                        }
                    }
                    case REQUESTS.CLIENT_REQUEST_REMOVE_EXPENSE -> {
                        if (manageDB.removeExpense(requestClientServer.grupo, requestClientServer.NomeDespesa)) {
                            manageDB.updateDB_version();
                            serverData.updateDbVersion(manageDB.getDB_version());
                            serverData.sendHeartbeatWithQueries(manageDB.getSqlQueries());
                            response.response = "Despesa removida com sucesso";
                            response.resultado = true;
                            oout.writeObject(response);
                            Notification="\n[NOTIFICAÇÃO] Uma despesa do grupo "+requestClientServer.grupo+"foi removida";
                            sendAtualizationNotification(requestClientServer.grupo,Notification,requestClientServer.email);
                        } else {
                            response.response = "Erro a remover despesa";
                            response.resultado = false;
                            oout.writeObject(response);
                        }
                    }
                    case REQUESTS.CLIENT_REQUEST_LIST_GROUP_EXPENSIVES -> {
                        List<String> list = manageDB.listGroupExpensives(requestClientServer.grupo);
                        if (list == null) {
                            response.response = "Sem despesas no grupo!";
                            response.resultado = false;
                            oout.writeObject(response);
                        }
                        response.clientData.clear();
                        response.clientData.addAll(list);
                        response.response = "Despesas do grupo";
                        response.resultado = true;
                        oout.writeObject(response);
                    }

                    case REQUESTS.CLIENT_REQUEST_LEAVE_GROUP -> {
                        if (manageDB.HasUserNoExpenseInGroup(requestClientServer.grupo, requestClientServer.email)) {
                            if (manageDB.removeUserInGroup(requestClientServer.grupo, requestClientServer.email)) {
                                manageDB.updateDB_version();
                                serverData.updateDbVersion(manageDB.getDB_version());
                                serverData.sendHeartbeatWithQueries(manageDB.getSqlQueries());
                                response.response = "Utilizador removido com sucesso";
                                response.resultado = true;
                                oout.writeObject(response);

                            } else {
                                response.response = "Nao foi possivel remover o utilizador";
                                response.resultado = false;
                                oout.writeObject(response);
                            }
                        } else {
                            response.response = "Utilizador ainda contém despesas no grupo";
                            response.resultado = false;
                            oout.writeObject(response);
                        }
                    }
                    case REQUESTS.CLIENT_REQUEST_LIST_GROUP_MEMBERS -> {
                        List<String> list = manageDB.listGroupMembers(requestClientServer.grupo);
                        if (list == null) {
                            response.response = "Sem membros no grupo!";
                            response.resultado = false;
                            oout.writeObject(response);
                        }
                        response.clientData.clear();
                        response.clientData.addAll(list);
                        response.response = "Membros do grupo";
                        response.resultado = true;
                        oout.writeObject(response);
                    }

                    case REQUESTS.CLIENT_REQUEST_GENERATE_REPORT -> {
                        if (manageDB.generateGroupExpensesCSV(requestClientServer.grupo, requestClientServer.caminho)) {
                            response.response = "Relatório gerado com sucesso";
                            response.resultado = true;
                            oout.writeObject(response);
                        } else {
                            response.response = "Erro a gerar relatório";
                            response.resultado = false;
                            oout.writeObject(response);
                        }
                    }

                    case REQUESTS.CLIENT_REQUEST_LIST_USER_EXPENSES -> {
                        List<String> list = manageDB.listGroupExpensives(requestClientServer.grupo);
                        double total = 0.0;

                        if (list == null || list.isEmpty()) {
                            response.response = "Sem despesas!";
                            response.resultado = false;
                            oout.writeObject(response);
                        } else {
                            for (String despesa : list) {
                                String[] parts = despesa.split("Valor: ");
                                if (parts.length > 1) {
                                    total += Double.parseDouble(parts[1].split("\n")[0].trim());
                                }
                            }
                            response.clientData.clear();
                            response.clientData.addAll(list);
                            response.clientData.add("Total: " + total);
                            response.response = "Despesas do utilizador";
                            response.resultado = true;
                            oout.writeObject(response);
                        }
                    }
                    case REQUESTS.CLIENT_REQUEST_VIEW_BALANCES -> {
                        List<String> balances = manageDB.viewBalances(requestClientServer.grupo, requestClientServer.email);
                        if (balances == null || balances.isEmpty()) {
                            response.response = "Erro ao obter saldos!";
                            response.resultado = false;
                        } else {
                            response.clientData.clear();
                            response.clientData.addAll(balances);
                            response.response = "Saldos obtidos com sucesso!";
                            response.resultado = true;
                        }
                        oout.writeObject(response);

                    }
                    case REQUESTS.CLIENT_REQUEST_ADD_PAYMENT -> {
                        if (manageDB.addPayment(requestClientServer.grupo, requestClientServer.valorPagamento, requestClientServer.dataPagamento, requestClientServer.UtilizadorPagou, requestClientServer.UtilizadorRecebeu)) {
                            manageDB.updateDB_version();
                            serverData.updateDbVersion(manageDB.getDB_version());
                            serverData.sendHeartbeatWithQueries(manageDB.getSqlQueries());
                            response.response = "Pagamento adicionada com sucesso";
                            response.resultado = true;
                            oout.writeObject(response);
                        } else {
                            response.response = "Erro a adicionar pagamento";
                            response.resultado = false;
                            oout.writeObject(response);
                        }
                    }

                    case REQUESTS.CLIENT_REQUEST_LIST_USER_PAYMENTS -> {
                        List<String> list = manageDB.listGroupPayments(requestClientServer.grupo);
                        if (list == null) {
                            response.response = "Sem despesas no grupo!";
                            response.resultado = false;
                            oout.writeObject(response);
                        }
                        response.clientData.clear();
                        response.clientData.addAll(list);
                        response.response = "Pagamentos do grupo";
                        response.resultado = true;
                        oout.writeObject(response);
                    }
                    case REQUESTS.CLIENT_REQUEST_REMOVE_PAYMENT -> {
                        if (manageDB.removePayment(requestClientServer.grupo, requestClientServer.idPagamento)) {
                            manageDB.updateDB_version();
                            serverData.updateDbVersion(manageDB.getDB_version());
                            serverData.sendHeartbeatWithQueries(manageDB.getSqlQueries());
                            response.response = "Pagamento removido com sucesso";
                            response.resultado = true;
                            oout.writeObject(response);

                        } else {
                            response.response = "Erro a remover pagamento";
                            response.resultado = false;
                            oout.writeObject(response);
                        }
                    }
                    case REQUESTS.CLIENT_REQUEST_EDIT_EXPENSE -> {

                        if (manageDB.editExpense(requestClientServer.idDespesa, requestClientServer.NomeDespesa, requestClientServer.valorDespesa, requestClientServer.dataDespesa, requestClientServer.membroDespesa)) {
                            manageDB.updateDB_version();
                            serverData.updateDbVersion(manageDB.getDB_version());
                            serverData.sendHeartbeatWithQueries(manageDB.getSqlQueries());
                            response.response = "Alteração realizada com sucesso";
                            response.resultado = true;
                            oout.writeObject(response);
                            Notification="\n[NOTIFICAÇÃO] A despesa "+requestClientServer.NomeDespesa+" do grupo"+requestClientServer.grupo+"foi modificada";
                            sendAtualizationNotification(requestClientServer.grupo,Notification,requestClientServer.email);
                        } else {
                            response.response = "Erro a alterar despesa";
                            response.resultado = false;
                            oout.writeObject(response);
                        }
                    }
                    case REQUESTS.CLIENT_REQUEST_EDIT_EXPENSE_MEMBERS -> {
                        if (manageDB.editmembersofexpense(requestClientServer.idDespesa, requestClientServer.clientData)) {
                            response.response = "Alteração realizada com sucesso";
                            response.resultado = true;
                            oout.writeObject(response);
                        } else {
                            response.response = "Erro a alterar despesa";
                            response.resultado = false;
                            oout.writeObject(response);
                        }
                    }
                    case REQUESTS.CLIENT_REQUEST_DELETE_GROUP -> {
                        if (manageDB.removeGroup(requestClientServer.grupo)) {
                            response.response = "Grupo removido com sucesso";
                            response.resultado = true;
                            oout.writeObject(response);
                        } else {
                            response.response = "Erro a remover grupo";
                            response.resultado = false;
                            oout.writeObject(response);
                        }
                    }
                }
            }
        }

        private void handleServerBackupRequest(ObjectOutputStream oout) throws IOException, SQLException {
            try {
                File dbFile = new File("DATABASE/BaseDados.db");
                byte[] dbData = Files.readAllBytes(dbFile.toPath());

                RESPONSE_SERVER_TO_SERVERBACKUP response = new RESPONSE_SERVER_TO_SERVERBACKUP();
                response.resultado = true;
                response.response = "Database sent successfully";
                response.dataBaseCopia = dbData;

                oout.writeObject(response);
                oout.flush();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        private void sendInviteNotification(String quemConvida, String quemRecebeuConvite, String NomeGrupo) {
            RESPONSE_SERVER_TO_CLIENT notification = new RESPONSE_SERVER_TO_CLIENT();
            notification.response = "\n Notificação: Recebeu convite de " + quemConvida + " para juntar-se ao grupo " + NomeGrupo +".\n";
            notification.resultado = true;
            notification.msgCode = REQUESTS.SERVER_NOTIFICATION;

            try {
                Server.notifyClient(quemRecebeuConvite, notification);
                System.out.println("Notificação de convite enviada para: " + quemRecebeuConvite);
            } catch (Exception e) {
                System.err.println("Erro ao enviar notificação: " + e.getMessage());
                e.printStackTrace();
            }
        }
        private void sendAtualizationNotification(String grupo,String mensagem ,String creatorEmail) {
            RESPONSE_SERVER_TO_CLIENT notification = new RESPONSE_SERVER_TO_CLIENT();
            notification.response = mensagem;
            notification.resultado = true;
            notification.msgCode = REQUESTS.SERVER_NOTIFICATION;


            List<String> list = manageDB.listGroupMembers(grupo);
            try {
                for (String email : list) {
                    if (!email.equalsIgnoreCase(creatorEmail)) {
                        Server.notifyClient(email, notification);
                    }
                }
            } catch (Exception e) {
                System.err.println("Erro ao enviar notificações: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }