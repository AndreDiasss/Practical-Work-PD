package pt.isec.aar.pd.Client.ui.text;

import pt.isec.aar.pd.Client.communication.ManageConnections;
import pt.isec.aar.pd.Client.utils.PAInput;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static java.lang.Thread.sleep;

public class ClientUI {
    ManageConnections manageConnections;
    private boolean logged = false;
    private boolean grupos = false;

    public ClientUI(ManageConnections manageConnections) {
        this.manageConnections = manageConnections;
    }

    public void start() throws InterruptedException {
        int option;
        do {
            clearScreen();
            option = PAInput.chooseOption("Escolha uma opcao:", "Login", "Registar", "Sair");

            switch (option) {
                case 1 -> login();
                case 2 -> {
                    try {
                        register();
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                }
                case 3 -> exit();
            }

            while (logged) {
                clearScreen();
                option = PAInput.chooseOption("Escolha uma opcao:", "Editar dados registo", "Grupos", "Logout");

                switch (option) {
                    case 1 -> editarDados();
                    case 2 -> grupos();
                    case 3 -> logout();
                }

                while (grupos) {
                    clearScreen();
                    boolean convite = false;
                    boolean gruposMenu = false;
                    option = PAInput.chooseOption("  ## GRUPOS ##  \n****************\nEscolha uma opcao:", "Criar Grupo", "Todos os grupos", "Ver Convites", "Voltar");
                    switch (option) {
                        case 1 -> criarGrupo();
                        case 2 -> gruposMenu = true;
                        case 3 -> convite = true;
                        case 4 -> grupos = false;
                    }

                    while (convite) {
                        clearScreen();
                        List<String> invites = listarConvitesPendentes();
                        if (invites == null) {
                            invites = new ArrayList<>();
                        }
                        if (invites.isEmpty()) {
                            System.out.println("Nao tem convites pendentes");
                            convite = false;
                            continue;
                        }
                        invites.add("Voltar");
                        int qt = invites.size();

                        option = PAInput.chooseOption("  ## CONVITES ##\n****************\nEscolha uma opcao:", invites.toArray(new String[0]));

                        if (option > 0 && option < qt) {
                            String invite = invites.get(option - 1);
                            String groupName = invite.split(",")[0].replace("Group: ", "").trim();
                            int option2 = PAInput.chooseOption("Escolha uma opcao:", "Aceitar", "Recusar", "Voltar");
                            if (option2 == 1) {
                                aceitarConvite(groupName);
                            } else if (option2 == 2) {
                                recusarConvite(groupName);
                            } else if (option2 == 3) {
                                convite = false;
                            }
                        } else if (option == qt) {
                            convite = false;
                        }
                        sleep(1000);
                    }

                    while (gruposMenu) {
                        clearScreen();
                        List<String> grupos = listarGrupos();
                        boolean despesas = false;
                        boolean pagamentos = false;
                        if (grupos == null) {
                            grupos = new ArrayList<>();
                        }
                        if (grupos.isEmpty()) {
                            System.out.println("Nao tem Grupos");
                            gruposMenu = false;
                            continue;
                        }
                        grupos.add("[Voltar]");
                        int qt = grupos.size();
                        option = PAInput.chooseOption("  ## LISTA GRUPOS ##\n*************************\nEscolha uma opcao:", grupos.toArray(new String[0]));
                        if (option > 0 && option < qt) {
                            String grupo = grupos.get(option - 1);
                            String groupName = grupo.split(",")[0].replace("Group: ", "").trim();
                            clearScreen();
                            int option2 = PAInput.chooseOption("  ## GRUPO - " + groupName + "  ##\n************************* \nOpções do grupo:",
                                    "Editar Nome Grupo", "Adicionar Membro", "Despesas","Pagamentos", "Sair do Grupo","Eliminar Grupo", "Voltar");
                            switch (option2) {
                                case 1 -> updateGroup(groupName);
                                case 2 -> adicionarMembro(groupName);
                                case 3 -> despesas = true;
                                case 4 -> pagamentos = true;
                                case 5 -> sairDoGrupo(groupName);
                                case 6 -> deleteGroup(groupName);
                                case 7 -> gruposMenu = false;
                            }

                            while (despesas) {
                                clearScreen();
                                option = PAInput.chooseOption("  ##  DESPESAS ##\n******************\nEscolha uma opcao:",
                                        "Adicionar Despesa", "Remover Despesa", "Ver Despesas", "Exportar Despesas",
                                        "Editar Despesas", "Visualizar Gastos", "Ver Saldo", "Voltar");
                                switch (option) {
                                    case 1 -> adicionarDespesa(groupName);
                                    case 2 -> removeDespesa(groupName);
                                    case 3 -> ListarDespesas(groupName);
                                    case 4 -> gerarCSV(groupName);
                                    case 5 -> editarDespesas(groupName);
                                    case 6 -> TotalGastos(groupName);
                                    case 7 -> verSaldo(groupName);
                                    case 8 -> despesas = false;
                                }
                                sleep(1000);
                            }

                            while (pagamentos) {
                                clearScreen();
                                option = PAInput.chooseOption("  ##  PAGAMENTOS ##\n******************\nEscolha uma opcao:",
                                        "Adicionar Pagamento", "Ver Pagamentos ", "Eliminar Pagamentos", "Voltar");
                                switch (option) {
                                    case 1 -> adicionarPagamentos(groupName);
                                    case 2 -> ListarPagamentos(groupName);
                                    case 3 -> removePagamentos(groupName);
                                    case 4 -> pagamentos = false;
                                }
                                sleep(1000);
                            }
                        } else if (option == qt) {
                            gruposMenu = false;
                        }
                        sleep(1000);
                    }
                    sleep(1000);
                }
                sleep(1000);
            }
            sleep(1000);
        } while (option != 5);
    }

    private void TotalGastos(String groupName) throws InterruptedException {
        List<String> gastos = manageConnections.listUserExpenses(groupName);
        if(gastos != null && !gastos.isEmpty()){
            double total = 0.0;
            for (String gasto : gastos) {
                if (gasto.startsWith("Total: ")) {
                    total = Double.parseDouble(gasto.split("Total: ")[1].trim());
                    break;
                }
            }
            System.out.println("Total de gastos no grupo " + groupName + ": " + total);
        } else {
            System.out.println("Nenhuma despesa encontrada para o grupo " + groupName);
        }
        sleep(4000);
    }

    private void ListarDespesas(String groupName) throws InterruptedException {
        List<String> despesas = manageConnections.listGroupExpenses(groupName);
        if (despesas == null) {
            despesas = new ArrayList<>();
        }
        if (despesas.isEmpty()) {
            System.out.println("\n -Nao tem despesas!");
            return;
        }
        System.out.println();
        for (int i = 0; i < despesas.size(); i++) {
            System.out.println("Despesa #" + (i + 1));
            System.out.println(despesas.get(i));
        }
        sleep(5000);

    }

    private void recusarConvite(String groupName) {
        manageConnections.rejectInvite(groupName);
    }

    private void aceitarConvite(String option) {
        manageConnections.acceptInvite(option);
    }

    private void login() {
        String email = PAInput.readString("Email: ", true);
        String password = PAInput.readString("Password: ", true);

        if(manageConnections.login(email, password) == 0)
            logged = true;
    }

    private void grupos(){
        grupos = true;
    }



    private void register() throws IOException {
        String username = PAInput.readString("Nome: ", false);
        String email = PAInput.readString("Email: ", true);
        String password = PAInput.readString("Password: ", true);
        String phoneNumber = PAInput.readString("Numero de Telemovel: ", true);
        manageConnections.register(username, email, password, phoneNumber);
    }

    private void logout(){
        if(manageConnections.logout())
            logged = false;
    }


    private void exit() {
        System.out.println("A sair...");
        try {
            sleep(1000);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        manageConnections.close();
        System.exit(0);
    }


    private void editarDados() {
        System.out.println("Nome: " + manageConnections.getName() + "\nEmail: " + manageConnections.getEmail() + "\nPassword: " + manageConnections.getPassword() + "\nNumero de Telemovel: " + manageConnections.getPhoneNumber());
        int option = PAInput.chooseOption("Escolha uma opcao:", "Nome", "Email", "Password", "Numero de Identificacao", "Voltar");

        switch (option){
            case 1 -> {
                String name = PAInput.readString("Novo Nome: ", false);
                manageConnections.editData(1, name);
            }
            case 2 -> {
                String email = PAInput.readString("Novo Email: ", true);
                manageConnections.editData(2, email);
            }
            case 3 -> {
                String password = PAInput.readString("Nova Password: ", true);
                manageConnections.editData(3, password);
            }
            case 4 -> {
                String PhoneNumber = PAInput.readString("Novo N.Telemovel: ", true);
                manageConnections.editData(4, PhoneNumber);
            }
            default -> {
                return;
            }
        }
    }

    private void criarGrupo(){
        String nomeGrupo = PAInput.readString("Nome do Grupo: ", false);
        manageConnections.createGroup(nomeGrupo);
    }

    public void updateGroup(String groupName){
        String novoNomeGrupo = PAInput.readString("Novo Nome do Grupo: ", false);
        manageConnections.updateGroup(groupName,novoNomeGrupo);
    }


    public void adicionarMembro(String groupName){
        String email = PAInput.readString("Email do Membro: ", true);
        manageConnections.inviteMember(email, groupName);
    }

    public List<String> listarConvitesPendentes() {
        return manageConnections.listPendingInvites();
    }

    private void adicionarDespesa(String groupName) {
        String userDespesa;
        // Solicita a descrição da despesa
        String descricao = PAInput.readString("Nome: ", true);

        // Solicita o montante da despesa com validação
        String montante = PAInput.readDouble("Montante: ", true);
        Double montanteDouble = Double.parseDouble(montante);

        // Obtém os membros do grupo
        List<String> membros = manageConnections.getGroupMembers(groupName);
        if (membros == null || membros.isEmpty()) {
            System.out.println("Nenhum membro encontrado no grupo. Não é possível adicionar uma despesa.");
            return;
        }
        int opcao;
        // Selecionar o membro que realizou a despesa
        while (true){
            System.out.println("Escolha o membro que realizou a despesa:");
            for (int i = 0; i < membros.size(); i++) {
                System.out.println((i + 1) + " - " + membros.get(i));
            }
            opcao = PAInput.readInt("Escolha uma opção: ", 1, membros.size());
            if(opcao>0 && opcao<= membros.size()){
                userDespesa = membros.get(opcao - 1);
                break;
            }

        }

        System.out.println("Membro selecionado: " + userDespesa);

        // Lista para armazenar os membros selecionados
        List<String> membrosSelecionados = new ArrayList<>();

        // Loop para selecionar membros
        while (true) {
            System.out.println("Escolha os membros para associar à despesa:");
            System.out.println("0 - Selecionar Todos");
            for (int i = 0; i < membros.size(); i++) {
                System.out.println((i + 1) + " - " + membros.get(i));
            }
            System.out.println((membros.size() + 1) + " - Concluir seleção");

            // Solicita a opção do usuário
            opcao = PAInput.readInt("Escolha uma opção: ", 0, membros.size() + 1);

            if (opcao == 0) {
                // Seleciona todos os membros
                membrosSelecionados.addAll(membros);
                break;
            } else if (opcao == membros.size() + 1) {
                // Conclui a seleção
                break;
            } else if (opcao >= 1 && opcao <= membros.size()) {
                // Adiciona o membro selecionado à lista
                String membroSelecionado = membros.get(opcao - 1);
                if (!membrosSelecionados.contains(membroSelecionado)) {
                    membrosSelecionados.add(membroSelecionado);
                } else {
                    System.out.println("Esse membro já foi selecionado.");
                }
            } else {
                System.out.println("Opção inválida. Tente novamente.");
            }
        }

        // Exibe os membros selecionados
        System.out.println("Membros selecionados para a despesa: " + membrosSelecionados);

        // Adiciona a despesa usando o método addDespesa
        manageConnections.addDespesa(groupName, descricao, montanteDouble, membrosSelecionados,userDespesa);
    }

    public void removeDespesa(String groupName) {
        List<String> despesas = manageConnections.listGroupExpenses(groupName);
        if (despesas == null) {
            despesas = new ArrayList<>();
        }
        if (despesas.isEmpty()) {
            System.out.println("Nao tem despesas");
            return;
        }
        despesas.add("Voltar");
        int qt = despesas.size();
        int option = PAInput.chooseOption("Escolha uma opcao:", despesas.toArray(new String[0]));

        if (option > 0 && option < qt) {
            String despesa = despesas.get(option - 1);

            // Extrair o ID da despesa
            String idDespesa = despesa.split("\n")[1].replace("ID da Despesa: ", "").trim();
            // Agora você pode usar idDespesa para remover a despesa, se necessário
            manageConnections.removeExpense(groupName, idDespesa);
        }
    }

    public List<String> listarGrupos(){
        return manageConnections.listUserGroups();
    }
    private void deleteGroup(String groupName){

        boolean resposta = manageConnections.deleteGroup(groupName);
        if(resposta){
            System.out.println("Grupo removido com sucesso");
        }else{
            System.out.println("Erro a remover grupo");
        }
    }

    private void sairDoGrupo(String groupName){

        boolean resposta = manageConnections.leaveGroup(groupName);
        if(resposta){
            System.out.println("Saida do grupo sucesso");
        }else{
            System.out.println("Erro a sair do grupo");
        }
    }
    private void editarDespesas(String groupName) {
        // Obter a lista de despesas
        List<String> despesas = manageConnections.listGroupExpenses(groupName);
        if (despesas == null || despesas.isEmpty()) {
            System.out.println("Não há despesas cadastradas.");
            return;
        }

        despesas.add("Voltar");
        int opcaoDespesa = PAInput.chooseOption("Escolha uma despesa para editar:", despesas.toArray(new String[0]));

        if (opcaoDespesa == despesas.size()) { // Escolheu "Voltar"
            return;
        }

        String despesaSelecionada = despesas.get(opcaoDespesa - 1);
        String idDespesa = extrairIdDespesa(despesaSelecionada);

        if (idDespesa == null) {
            System.out.println("Erro ao identificar a despesa.");
            return;
        }

        int opcaoEdicao = PAInput.chooseOption("O que deseja editar?",
                "Nome", "Valor", "Data", "Utilizador que realizou a despesa", "Membros associados", "Voltar");

        switch (opcaoEdicao) {
            case 1 -> editarNome(idDespesa);
            case 2 -> editarValor(idDespesa);
            case 3 -> editarData(idDespesa);
            case 4 -> editarUtilizador(idDespesa, groupName);
            case 5 -> editarMembrosAssociados(idDespesa, groupName);
            case 6 -> System.out.println("Operação cancelada.");
            default -> System.out.println("Opção inválida.");
        }
    }

    private String extrairIdDespesa(String despesa) {
        try {
            return despesa.split("\n")[1].replace("ID da Despesa: ", "").trim();
        } catch (Exception e) {
            return null;
        }
    }

    private void editarNome(String idDespesa) {
        String novoNome = PAInput.readString("Novo nome: ", false);
        manageConnections.editDespesa(idDespesa, 1, novoNome);
        //System.out.println("Nome atualizado com sucesso.");
    }

    private void editarValor(String idDespesa) {
        String novoValor = PAInput.readString("Novo valor: ", true);
        manageConnections.editDespesa(idDespesa, 2, novoValor);
        //System.out.println("Valor atualizado com sucesso.");
    }

    private void editarData(String idDespesa) {
        String novaData = PAInput.readDate("Nova data: ");
        manageConnections.editDespesa(idDespesa, 3, novaData);
        // System.out.println("Data atualizada com sucesso.");
    }

    private void editarUtilizador(String idDespesa, String groupName) {
        List<String> membros = manageConnections.getGroupMembers(groupName);

        if (membros == null || membros.isEmpty()) {
            System.out.println("Nenhum membro encontrado no grupo.");
            return;
        }

        int opcaoMembro = PAInput.chooseOption("Escolha o membro que realizou a despesa:",
                membros.toArray(new String[0]));

        String membroSelecionado = membros.get(opcaoMembro - 1);
        manageConnections.editDespesa(idDespesa, 4, membroSelecionado);
        //System.out.println("Utilizador atualizado com sucesso.");
    }

    private void editarMembrosAssociados(String idDespesa, String groupName) {
        List<String> membros = manageConnections.getGroupMembers(groupName);
        if (membros == null || membros.isEmpty()) {
            System.out.println("Nenhum membro disponível no grupo.");
            return;
        }

        List<String> membrosSelecionados = new ArrayList<>();

        while (true) {
            System.out.println("Escolha os membros para associar à despesa:");
            System.out.println("0 - Selecionar todos");
            for (int i = 0; i < membros.size(); i++) {
                System.out.println((i + 1) + " - " + membros.get(i));
            }
            System.out.println((membros.size() + 1) + " - Concluir seleção");

            int opcao = PAInput.readInt("Escolha uma opção: ", 0, membros.size() + 1);

            if (opcao == 0) {
                membrosSelecionados.addAll(membros);
                break;
            } else if (opcao == membros.size() + 1) {
                break;
            } else if (opcao >= 1 && opcao <= membros.size()) {
                String membro = membros.get(opcao - 1);
                if (!membrosSelecionados.contains(membro)) {
                    membrosSelecionados.add(membro);
                } else {
                    System.out.println("Esse membro já foi selecionado.");
                }
            } else {
                System.out.println("Opção inválida. Tente novamente.");
            }
        }

        manageConnections.editDespesaMembros(idDespesa, membrosSelecionados);
        System.out.println("Membros associados atualizados com sucesso.");
    }

    private void gerarCSV(String groupName) {
        String filePath = PAInput.readString("Caminho para guardar o ficheiro CSV: ", true);
        boolean success = manageConnections.generateCSV(groupName, filePath);
        if (success) {
            System.out.println("Ficheiro CSV gerado com sucesso em: " + filePath);
        } else {
            System.out.println("Falha ao gerar o ficheiro CSV.");
        }
    }

    private void verSaldo(String groupName) throws InterruptedException {
        manageConnections.verSaldo(groupName);
        sleep(5000);
    }

    private void adicionarPagamentos(String groupName){

            String UtilizadorPagou;
            String UtilizadorRecebeu;


            // Solicita o montante da despesa com validação
            String montante = PAInput.readDouble("Montante: ", true);
            Double montanteDouble = Double.parseDouble(montante);

            // Obtém os membros do grupo
            List<String> membros = manageConnections.getGroupMembers(groupName);
            if (membros == null || membros.isEmpty()) {
                System.out.println("Nenhum membro encontrado no grupo. Não é possível adicionar uma despesa.");
                return;
            }
            int opcao;
            // Selecionar o membro que realizou a despesa
            while (true){
                System.out.println("Escolha o membro que realizou o pagamento:");
                for (int i = 0; i < membros.size(); i++) {
                    System.out.println((i + 1) + " - " + membros.get(i));
                }
                opcao = PAInput.readInt("Escolha uma opção: ", 1, membros.size());
                if(opcao>0 && opcao<= membros.size()){
                    UtilizadorPagou = membros.get(opcao - 1);
                    break;
                }

            }

            System.out.println("Membro selecionado: " + UtilizadorPagou);
            while (true){
                System.out.println("Escolha o membro que recebeu o pagamento:");
                for (int i = 0; i < membros.size(); i++) {
                    System.out.println((i + 1) + " - " + membros.get(i));
                }
                opcao = PAInput.readInt("Escolha uma opção: ", 1, membros.size());
                if(opcao>0 && opcao<= membros.size()){
                    UtilizadorRecebeu = membros.get(opcao - 1);
                    break;
                }

            }
            System.out.println("Membro selecionado: " + UtilizadorRecebeu);
            manageConnections.addPagamento(groupName,montanteDouble, UtilizadorPagou,UtilizadorRecebeu);

    }

        private void ListarPagamentos(String groupName) throws InterruptedException {

            List<String> pagamentos = manageConnections.listGroupPayments(groupName);
            if (pagamentos == null) {
                pagamentos = new ArrayList<>();
            }
            if (pagamentos.isEmpty()) {
                System.out.println("\n -Nao tem pagamentos!");
                return;
            }
            System.out.println();
            for (int i = 0; i < pagamentos.size(); i++) {
                System.out.println("Pagamentos #" + (i + 1));
                System.out.println(pagamentos.get(i));
            }

            sleep(5000);

        }

        private void removePagamentos(String groupName){
            List<String> pagamentos = manageConnections.listGroupPayments(groupName);
            if (pagamentos == null) {
                pagamentos = new ArrayList<>();
            }
            if (pagamentos.isEmpty()) {
                System.out.println("Nao tem pagamentos");
                return;
            }
            pagamentos.add("Voltar");
            int qt = pagamentos.size();
            int option = PAInput.chooseOption("Escolha uma opcao:", pagamentos.toArray(new String[0]));

            if (option > 0 && option < qt) {
                String pagamento = pagamentos.get(option - 1);

                // Extrair o ID da despesa
                String idPagamento = pagamento.split("\n")[1].replace("ID do Pagamento: ", "").trim();

                // Agora você pode usar idDespesa para remover a despesa, se necessário
                manageConnections.removePayment(groupName, idPagamento);
            }
        }

    public void clearScreen() {
        try {
            if (System.getProperty("os.name").contains("Windows")) {
                new ProcessBuilder("cmd", "/c", "cls").inheritIO().start().waitFor();
            } else {
                System.out.print("\033[H\033[2J");
                System.out.flush();
            }
        } catch (Exception e) {
            System.err.println("Error clearing the screen: " + e.getMessage());
        }
    }

}