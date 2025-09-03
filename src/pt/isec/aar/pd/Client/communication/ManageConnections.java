package pt.isec.aar.pd.Client.communication;

import pt.isec.aar.pd.Client.data.ClientData;
import pt.isec.aar.pd.utils.REQUESTS;
import pt.isec.aar.pd.utils.REQUEST_CLIENT_TO_SERVER;
import pt.isec.aar.pd.utils.RESPONSE_SERVER_TO_CLIENT;

import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetAddress;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.time.format.DateTimeFormatter;
import java.time.LocalDate;

import static java.lang.System.exit;

public class ManageConnections {

    private String serverIP;
    private int serverPort;
    private ClientData clientData;
    private Socket socket;
    private ObjectInputStream oin;
    private ObjectOutputStream oout;
    private final BlockingQueue<Object> responseQueue = new LinkedBlockingQueue<>(); // Para respostas esperadas
    private Thread listenerThread;

    public ManageConnections(String serverIP, int serverPort) {
        this.serverIP = serverIP;
        this.serverPort = serverPort;
        this.clientData = new ClientData();
        establishConnection();
        startListening();
        System.out.println("Conexão estabelecida com sucesso e thread de escuta iniciada.");
    }

    // Estabelece conexão com o servidor
    private void establishConnection() {
        try {
            socket = new Socket(InetAddress.getByName(serverIP), serverPort);
            oout = new ObjectOutputStream(socket.getOutputStream());
            oin = new ObjectInputStream(socket.getInputStream());
        } catch (IOException e) {
            throw new RuntimeException("Erro ao conectar ao servidor: " + e.getMessage(), e);
        }
    }

    // Thread para escutar mensagens do servidor
    private void startListening() {
        listenerThread = new Thread(() -> {
            try {
                while (!socket.isClosed()) {
                    Object message = oin.readObject();
                    if (message instanceof RESPONSE_SERVER_TO_CLIENT response) {
                        if (isNotification(response)) {
                            handleNotification(response); // Processa notificações
                        } else {
                            try {
                                responseQueue.put(response); // Envia respostas esperadas para a fila
                            } catch (InterruptedException e) {
                                System.err.println("Thread interrompida ao adicionar resposta à fila: " + e.getMessage());
                                Thread.currentThread().interrupt(); // Reinterrompe a thread
                            }
                        }
                    }
                }
            } catch (EOFException e) {
                System.out.println("Conexão encerrada pelo servidor.\nReinicie o cliente para se reconectar.");
                exit(0);
            } catch (IOException | ClassNotFoundException e) {
                System.err.println("Erro na thread de escuta: " + e.getMessage());
            }
        });
        listenerThread.start();
    }


    // Determina se a mensagem recebida é uma notificação
    private boolean isNotification(RESPONSE_SERVER_TO_CLIENT response) {
        // Define a lógica para identificar notificações
        return response.msgCode == REQUESTS.SERVER_NOTIFICATION; // Exemplo de identificação
    }

    // Lida com notificações do servidor
    private void handleNotification(RESPONSE_SERVER_TO_CLIENT notification) {
        if ("O tempo limite da conexão foi atingido.".equals(notification.response)) {
            System.err.println("\nRead timed out: " + notification.response);
        } else {
            System.out.println(notification.response);
        }
    }

    // Envia uma solicitação e aguarda a resposta
    public RESPONSE_SERVER_TO_CLIENT sendRequest(REQUEST_CLIENT_TO_SERVER request) {
        try {
            synchronized (oout) {
                oout.writeObject(request);
                oout.flush();
            }

            // Aguarda a resposta esperada
            Object response = responseQueue.take();
            if (response instanceof RESPONSE_SERVER_TO_CLIENT) {
                return (RESPONSE_SERVER_TO_CLIENT) response;
            }
        } catch (IOException | InterruptedException e) {
            System.err.println("Erro ao enviar solicitação ou aguardar resposta: " + e.getMessage());
        }
        return null; // Em caso de erro
    }

    // Exemplo de método: login
    public int login(String email, String password) {
        REQUEST_CLIENT_TO_SERVER msg = new REQUEST_CLIENT_TO_SERVER();
        msg.msgCode = REQUESTS.CLIENT_REQUEST_LOGIN;
        msg.email = email;
        msg.password = password;

        RESPONSE_SERVER_TO_CLIENT response = sendRequest(msg);
        if (response != null) {
            if (!response.resultado) {
                if ("Utilizador já logado!".equals(response.response)) {
                    System.out.println(response.response);
                    return 1; // Já logado
                } else {
                    System.out.println(response.response);
                    return 2; // Credenciais erradas ou erro
                }
            }
            System.out.println(response.response);
            //Prencher
            clientData.setName(response.clientData.get(0));
            clientData.setName(response.clientData.get(0));
            clientData.setEmail(response.clientData.get(1));
            clientData.setPassword(response.clientData.get(2));
            clientData.setPhoneNumber(response.clientData.get(3));
            return 0; // Login bem-sucedido
        }
        return -1; // Erro de conexão
    }





    public boolean register(String name, String email, String password, String phoneNumber) {
        REQUEST_CLIENT_TO_SERVER msg = new REQUEST_CLIENT_TO_SERVER();
        msg.msgCode = REQUESTS.CLIENT_REQUEST_REGISTER;
        msg.name = name;
        msg.email = email;
        msg.password = password;
        msg.phoneNumber = phoneNumber;


        RESPONSE_SERVER_TO_CLIENT response = sendRequest(msg);
        System.out.println(response.response);

        return response != null && response.resultado;
    }

    public boolean logout() {
        REQUEST_CLIENT_TO_SERVER msg = new REQUEST_CLIENT_TO_SERVER();
        msg.msgCode = REQUESTS.CLIENT_REQUEST_LOGOUT;
        msg.email = clientData.getEmail();



        RESPONSE_SERVER_TO_CLIENT response = sendRequest(msg);
        if (response != null) {
            System.out.println(response.response);
            return response.resultado;
        }
        return false;
    }

    public boolean editData(int index, String alteracao) {
        REQUEST_CLIENT_TO_SERVER msg = new REQUEST_CLIENT_TO_SERVER();
        msg.msgCode = REQUESTS.CLIENT_REQUEST_EDIT_DATA;
        msg.name = clientData.getName();
        msg.novoEmail = clientData.getEmail();
        msg.email = clientData.getEmail();
        msg.password = clientData.getPassword();
        msg.phoneNumber = clientData.getPhoneNumber();
        //

        switch (index) {
            case 1 -> msg.name = alteracao;
            case 2 -> msg.novoEmail = alteracao;
            case 3 -> msg.password = alteracao;
            case 4 -> msg.phoneNumber = alteracao;
        }

        RESPONSE_SERVER_TO_CLIENT response = sendRequest(msg);
        if (response != null) {
            System.out.println(response.response);
            return response.resultado;
        }
        return false;
    }

    public boolean editDespesaMembros(String idDespesa, List<String> membros) {
        REQUEST_CLIENT_TO_SERVER msg = new REQUEST_CLIENT_TO_SERVER();
        msg.msgCode = REQUESTS.CLIENT_REQUEST_EDIT_EXPENSE_MEMBERS;
        msg.idDespesa = idDespesa;
        msg.clientData = membros;

        RESPONSE_SERVER_TO_CLIENT response = sendRequest(msg);
        if (response != null) {
            System.out.println(response.response);
            return response.resultado;
        }
        return false;
    }


    public boolean createGroup(String groupName) {
        REQUEST_CLIENT_TO_SERVER msg = new REQUEST_CLIENT_TO_SERVER();
        msg.msgCode = REQUESTS.CLIENT_REQUEST_CREATE_GROUP;
        msg.email = clientData.getEmail();
        msg.nomeGrupoAtual = groupName;
        RESPONSE_SERVER_TO_CLIENT response = sendRequest(msg);
        if (response != null) {
            System.out.println(response.response);
            return response.resultado;
        }
        return false;
    }

    public List<String> listUserGroups() {
        REQUEST_CLIENT_TO_SERVER msg = new REQUEST_CLIENT_TO_SERVER();
        msg.msgCode = REQUESTS.CLIENT_REQUEST_LIST_USER_GROUPS;
        msg.email = clientData.getEmail();

        RESPONSE_SERVER_TO_CLIENT response = sendRequest(msg);
        if (response != null) {
            return response.clientData;
        }
        return null;
    }

    public boolean updateGroup(String groupName, String newGroupName) {
        REQUEST_CLIENT_TO_SERVER msg = new REQUEST_CLIENT_TO_SERVER();
        msg.msgCode = REQUESTS.CLIENT_REQUEST_UPDATE_GROUP;
        msg.nomeGrupoAtual = groupName;
        msg.nomeGrupoNovo = newGroupName;

        RESPONSE_SERVER_TO_CLIENT response = sendRequest(msg);
        if (response != null) {
            System.out.println(response.response);
            return response.resultado;
        }
        return false;
    }

    public boolean inviteMember(String email, String groupName) {
        REQUEST_CLIENT_TO_SERVER msg = new REQUEST_CLIENT_TO_SERVER();
        msg.msgCode = REQUESTS.CLIENT_REQUEST_INVITE_USER;
        msg.email = clientData.getEmail();
        msg.novoEmail = email;
        msg.nomeGrupoAtual = groupName;

        RESPONSE_SERVER_TO_CLIENT response = sendRequest(msg);
        if (response != null) {
            System.out.println(response.response);
            return response.resultado;
        }
        return false;
    }

    public List<String> listPendingInvites() {
        REQUEST_CLIENT_TO_SERVER msg = new REQUEST_CLIENT_TO_SERVER();
        msg.msgCode = REQUESTS.CLIENT_REQUEST_LIST_PENDING_INVITES;
        msg.email = clientData.getEmail();

        RESPONSE_SERVER_TO_CLIENT response = sendRequest(msg);
        if (response != null) {
            return response.clientData;
        }
        return null;
    }

    public boolean acceptInvite(String groupName) {
        REQUEST_CLIENT_TO_SERVER msg = new REQUEST_CLIENT_TO_SERVER();
        msg.msgCode = REQUESTS.CLIENT_REQUEST_ACCEPT_INVITE;
        msg.email = clientData.getEmail();
        msg.nomeGrupoAtual = groupName;

        RESPONSE_SERVER_TO_CLIENT response = sendRequest(msg);
        if (response != null) {
            System.out.println(response.response);
            return response.resultado;
        }
        return false;
    }

    public boolean rejectInvite(String groupName) {
        REQUEST_CLIENT_TO_SERVER msg = new REQUEST_CLIENT_TO_SERVER();
        msg.msgCode = REQUESTS.CLIENT_REQUEST_REJECT_INVITE;
        msg.email = clientData.getEmail();
        msg.nomeGrupoAtual = groupName;

        RESPONSE_SERVER_TO_CLIENT response = sendRequest(msg);
        if (response != null) {
            System.out.println(response.response);
            return response.resultado;
        }
        return false;
    }

    public boolean deleteGroup(String groupName) {
        REQUEST_CLIENT_TO_SERVER msg = new REQUEST_CLIENT_TO_SERVER();
        msg.msgCode = REQUESTS.CLIENT_REQUEST_DELETE_GROUP;
        msg.email = clientData.getEmail();
        msg.grupo = groupName;

        RESPONSE_SERVER_TO_CLIENT response = sendRequest(msg);
        if (response != null) {
            System.out.println(response.response);
            return response.resultado;
        }
        return false;
    }



    public boolean leaveGroup(String groupName) {
        REQUEST_CLIENT_TO_SERVER msg = new REQUEST_CLIENT_TO_SERVER();
        msg.msgCode = REQUESTS.CLIENT_REQUEST_LEAVE_GROUP;
        msg.email = clientData.getEmail();
        msg.grupo = groupName;

        RESPONSE_SERVER_TO_CLIENT response = sendRequest(msg);
        if (response != null) {
            System.out.println(response.response);
            return response.resultado;
        }
        return false;
    }


    public List<String> getGroupMembers(String groupName) {
        REQUEST_CLIENT_TO_SERVER msg = new REQUEST_CLIENT_TO_SERVER();
        msg.msgCode = REQUESTS.CLIENT_REQUEST_LIST_GROUP_MEMBERS;
        msg.grupo = groupName;

        RESPONSE_SERVER_TO_CLIENT response = sendRequest(msg);
        if (response != null) {
            return response.clientData;
        }
        return null;
    }

    public boolean addDespesa(String groupName, String nomeDespesa, double valor, List<String> membros, String membroResponsavel) {
        REQUEST_CLIENT_TO_SERVER msg = new REQUEST_CLIENT_TO_SERVER();

        LocalDate dataAtual = LocalDate.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy");
        String dataString = dataAtual.format(formatter);

        msg.msgCode = REQUESTS.CLIENT_REQUEST_ADD_EXPENSE;
        msg.grupo = groupName;
        msg.NomeDespesa = nomeDespesa;
        msg.valorDespesa = valor;
        msg.dataDespesa=dataString;
        msg.clientData=membros;
        msg.email = clientData.getEmail();
        msg.membroDespesa=membroResponsavel;

        RESPONSE_SERVER_TO_CLIENT response = sendRequest(msg);
        if (response != null) {
            System.out.println(response.response);
            return response.resultado;
        }
        return false;
    }

    public boolean removeExpense(String groupName, String idDespesa) {
        REQUEST_CLIENT_TO_SERVER msg = new REQUEST_CLIENT_TO_SERVER();
        msg.msgCode = REQUESTS.CLIENT_REQUEST_REMOVE_EXPENSE;
        msg.email = clientData.getEmail();
        msg.grupo = groupName;
        msg.NomeDespesa = idDespesa;

        RESPONSE_SERVER_TO_CLIENT response = sendRequest(msg);
        if (response != null) {
            System.out.println(response.response);
            return response.resultado;
        }
        return false;
    }

    public List<String> listGroupExpenses(String groupName) {
        REQUEST_CLIENT_TO_SERVER msg = new REQUEST_CLIENT_TO_SERVER();
        msg.msgCode = REQUESTS.CLIENT_REQUEST_LIST_GROUP_EXPENSIVES;
        msg.email = clientData.getEmail();
        msg.grupo = groupName;

        RESPONSE_SERVER_TO_CLIENT response = sendRequest(msg);
        if (response != null) {
            return response.clientData;
        }
        return null;
    }

    public boolean generateCSV(String groupName, String filePath) {
        REQUEST_CLIENT_TO_SERVER msg = new REQUEST_CLIENT_TO_SERVER();
        msg.msgCode = REQUESTS.CLIENT_REQUEST_GENERATE_REPORT;
        msg.grupo = groupName;
        msg.caminho = filePath;

        RESPONSE_SERVER_TO_CLIENT response = sendRequest(msg);
        if (response != null) {
            System.out.println(response.response);
            return response.resultado;
        }
        return false;
    }

    public List<String> listUserExpenses(String groupName) {
        REQUEST_CLIENT_TO_SERVER msg = new REQUEST_CLIENT_TO_SERVER();
        msg.msgCode = REQUESTS.CLIENT_REQUEST_LIST_USER_EXPENSES;
        msg.grupo = groupName;

        RESPONSE_SERVER_TO_CLIENT response = sendRequest(msg);
        if (response != null) {
            return response.clientData;
        }
        return null;
    }

    public void verSaldo(String groupName) {
        REQUEST_CLIENT_TO_SERVER msg = new REQUEST_CLIENT_TO_SERVER();
        msg.msgCode = REQUESTS.CLIENT_REQUEST_VIEW_BALANCES;
        msg.grupo = groupName;
        msg.email = clientData.getEmail();

        RESPONSE_SERVER_TO_CLIENT response = sendRequest(msg);
        if (response != null) {
            System.out.println(response.response);
            if (response.resultado) {
                System.out.println("\n----------------- Saldo -----------------");
                for (String balance : response.clientData) {
                    System.out.println(balance);
                }
            }
        }
    }

    public boolean addPagamento(String groupName, double valor, String pagador, String receptor) {
        REQUEST_CLIENT_TO_SERVER msg = new REQUEST_CLIENT_TO_SERVER();
        msg.msgCode = REQUESTS.CLIENT_REQUEST_ADD_PAYMENT;

        LocalDate dataAtual = LocalDate.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy");
        String dataString = dataAtual.format(formatter);

        msg.grupo = groupName;
        msg.valorPagamento = valor;
        msg.dataPagamento=dataString;
        msg.UtilizadorPagou = pagador;
        msg.UtilizadorRecebeu = receptor;


        RESPONSE_SERVER_TO_CLIENT response = sendRequest(msg);
        if (response != null) {
            System.out.println(response.response);
            return response.resultado;
        }
        return false;
    }

    public List<String> listGroupPayments(String groupName) {
        REQUEST_CLIENT_TO_SERVER msg = new REQUEST_CLIENT_TO_SERVER();
        msg.msgCode = REQUESTS.CLIENT_REQUEST_LIST_USER_PAYMENTS;
        msg.grupo = groupName;

        RESPONSE_SERVER_TO_CLIENT response = sendRequest(msg);
        if (response != null) {
            return response.clientData;
        }
        return null;
    }

    public boolean removePayment(String groupName, String idPagamento) {
        REQUEST_CLIENT_TO_SERVER msg = new REQUEST_CLIENT_TO_SERVER();
        msg.msgCode = REQUESTS.CLIENT_REQUEST_REMOVE_PAYMENT;
        msg.email = clientData.getEmail();
        msg.grupo = groupName;
        msg.idPagamento = idPagamento;

        RESPONSE_SERVER_TO_CLIENT response = sendRequest(msg);
        if (response != null) {
            System.out.println(response.response);
            return response.resultado;
        }
        return false;
    }

    public boolean editDespesa(String idDespesa, int index, String alteracao) {
        REQUEST_CLIENT_TO_SERVER msg = new REQUEST_CLIENT_TO_SERVER();
        msg.msgCode = REQUESTS.CLIENT_REQUEST_EDIT_EXPENSE;



        msg.idDespesa = idDespesa;
        msg.NomeDespesa = null;
        msg.valorDespesa = null;
        msg.dataDespesa = null;
        msg.membroDespesa = null;


        switch (index) {
            case 1 -> msg.NomeDespesa = alteracao;
            case 2 -> {
                try {
                    msg.valorDespesa = Double.parseDouble(alteracao.replace(",", "."));
                } catch (NumberFormatException e) {
                    System.out.println("Erro: O valor fornecido não é um número válido.");
                    return false;
                }
            }
            case 3 -> msg.dataDespesa = alteracao;
            case 4 -> msg.membroDespesa = alteracao;
        }

        RESPONSE_SERVER_TO_CLIENT response = sendRequest(msg);
        if (response != null) {
            System.out.println(response.response);
            return response.resultado;
        }
        return false;
    }



    // Finaliza recursos
    public void close() {
        try {
            if (listenerThread != null && listenerThread.isAlive()) {
                listenerThread.interrupt();
            }
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            System.err.println("Erro ao fechar conexão: " + e.getMessage());
        }
    }

    public String getName() {
        return clientData.getName();
    }

    public String getEmail() {
        return clientData.getEmail();
    }

    public String getPassword() {
        return clientData.getPassword();
    }

    public String getPhoneNumber() {
        return clientData.getPhoneNumber();
    }
}
