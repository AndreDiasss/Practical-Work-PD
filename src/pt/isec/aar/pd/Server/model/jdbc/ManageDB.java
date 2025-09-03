package pt.isec.aar.pd.Server.model.jdbc;

import pt.isec.aar.pd.Server.model.data.HeartBeat;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.*;
import java.util.*;


public class ManageDB {
    private final String dbPath;
    private ArrayList<String> sqlQueries;

    public ManageDB(String dbPath) {
        this.dbPath = dbPath;
        this.sqlQueries = new ArrayList<>();
    }

    public ArrayList<String> getSqlQueries() {
        return sqlQueries;
    }


    public boolean connectDB() {
        //Tenta estabelecer ligação à base de dados
        try {
            Connection conn = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
            if (conn != null) {
                conn.close();
            }
            return true;
        } catch (SQLException e) {
            System.out.println("Database Connection Error: " + e.getMessage());
            return false;
        }
    }

    public int getDB_version() {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
             Statement statement = connection.createStatement()
        ) {

            String checkDB = "SELECT version FROM db_version";
            ResultSet resultSet = statement.executeQuery(checkDB);

            if (resultSet == null)
                return -1;

            return resultSet.getInt("version");

        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public void updateDB_version() {
        sqlQueries.clear();
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
             Statement statement = connection.createStatement()
        ) {

            String checkDB = "SELECT version FROM db_version";
            ResultSet resultSet = statement.executeQuery(checkDB);

            int currentDBVersion = resultSet.getInt("version");

            String updateDB = "UPDATE db_version SET version = " + (currentDBVersion + 1) + " WHERE version = " + currentDBVersion;
            sqlQueries.add(updateDB);
            statement.executeUpdate(updateDB);

        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public void dropTables() {
        System.out.println("A tentar destruir as tabelas");
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
             Statement statement = connection.createStatement()) {

            // Array com os nomes das tabelas a serem destruídas
            String[] tables = {
                    "grupo",
                    "utilizador",
                    "despesa",
                    "pagamento",
                    "db_version",
                    "grupo_utilizador",
                    "grupo_despesa",
                    "despesa_utilizador",
                    "utilizador_pagamento",
                    "convite"
            };

            // Executar comando SQL para destruir cada tabela
            System.out.println("A Destruiur as tabelas : ");
            for (String table : tables) {
                String dropTable = "DROP TABLE IF EXISTS " + table;
                try {
                    statement.executeUpdate(dropTable);
                    System.out.print(table + ", ");
                } catch (SQLException e) {
                    System.err.println("Erro ao destruir tabela " + table + ": " + e.getMessage());
                }
            }

        } catch (SQLException e) {
            System.err.println("Erro de conexão com a base de dados: " + e.getMessage());
        }
    }

    public void createDB() {
        System.out.println("A tentar Criar base de dados");
        sqlQueries.clear();
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
             Statement statement = connection.createStatement()) {

            // Script SQL para criar as tabelas e relacionamentos, conforme o modelo
            String[] sqlScript = {
                    "CREATE TABLE IF NOT EXISTS grupo (" +
                            "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                            "nome TEXT NOT NULL" +
                            ");",

                    "CREATE TABLE IF NOT EXISTS utilizador (" +
                            "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                            "nome TEXT NOT NULL," +
                            "email TEXT NOT NULL UNIQUE," +
                            "password TEXT NOT NULL," +
                            "phoneNumber TEXT NOT NULL" +
                            ");",

                    "CREATE TABLE IF NOT EXISTS despesa (" +
                            "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                            "descricao TEXT," +
                            "valor REAL NOT NULL," +
                            "data TEXT NOT NULL," +
                            "utilizador_adicionou_id INTEGER NOT NULL," +
                            "utilizador_realizou_id INTEGER NOT NULL," +
                            "FOREIGN KEY (utilizador_adicionou_id) REFERENCES utilizador(id)," +
                            "FOREIGN KEY (utilizador_realizou_id) REFERENCES utilizador(id)" +
                            ");",

                    "CREATE TABLE IF NOT EXISTS pagamento (" +
                            "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                            "valor REAL NOT NULL, " +
                            "data TEXT NOT NULL, " +
                            "utilizador_pagou_id INTEGER NOT NULL, " +
                            "utilizador_recebeu_id INTEGER NOT NULL, " +
                            "grupo_id INTEGER NOT NULL, " +
                            "FOREIGN KEY (utilizador_pagou_id) REFERENCES utilizador(id), " +
                            "FOREIGN KEY (utilizador_recebeu_id) REFERENCES utilizador(id)" +
                            "FOREIGN KEY (grupo_id) REFERENCES grupo(id)" +
                            ");",


                    "CREATE TABLE IF NOT EXISTS grupo_utilizador (" +
                            "grupo_id INTEGER," +
                            "utilizador_id INTEGER," +
                            "PRIMARY KEY (grupo_id, utilizador_id)," +
                            "FOREIGN KEY (grupo_id) REFERENCES grupo(id)," +
                            "FOREIGN KEY (utilizador_id) REFERENCES utilizador(id)" +
                            ");",

                    "CREATE TABLE IF NOT EXISTS grupo_despesa (" +
                            "grupo_id INTEGER," +
                            "despesa_id INTEGER," +
                            "PRIMARY KEY (grupo_id, despesa_id)," +
                            "FOREIGN KEY (grupo_id) REFERENCES grupo(id)," +
                            "FOREIGN KEY (despesa_id) REFERENCES despesa(id)" +
                            ");",

                    "CREATE TABLE IF NOT EXISTS despesa_utilizador (" +
                            "despesa_id INTEGER," +
                            "utilizador_id INTEGER," +
                            "PRIMARY KEY (despesa_id, utilizador_id)," +
                            "FOREIGN KEY (despesa_id) REFERENCES despesa(id)," +
                            "FOREIGN KEY (utilizador_id) REFERENCES utilizador(id)" +
                            ");",

                    "CREATE TABLE IF NOT EXISTS utilizador_pagamento (" +
                            "utilizador_id INTEGER," +
                            "pagamento_id INTEGER," +
                            "PRIMARY KEY (utilizador_id, pagamento_id)," +
                            "FOREIGN KEY (utilizador_id) REFERENCES utilizador(id)," +
                            "FOREIGN KEY (pagamento_id) REFERENCES pagamento(id)" +
                            ");",

                    "CREATE TABLE IF NOT EXISTS convite (" +
                            "grupo_id INTEGER," +
                            "quem_convidou_id INTEGER," +
                            "quem_foi_convidado_id INTEGER," +
                            "PRIMARY KEY (grupo_id, quem_convidou_id, quem_foi_convidado_id)," +
                            "FOREIGN KEY (grupo_id) REFERENCES grupo(id)," +
                            "FOREIGN KEY (quem_convidou_id) REFERENCES utilizador(id)," +
                            "FOREIGN KEY (quem_foi_convidado_id) REFERENCES utilizador(id)" +
                            ");",

                    "CREATE TABLE IF NOT EXISTS db_version (" +
                            "version INTEGER NOT NULL UNIQUE," +
                            "PRIMARY KEY (version)" +
                            ");"
            };


            // Executar cada comando SQL no array sqlScript
            for (String script : sqlScript) {
                try {
                    statement.executeUpdate(script);
                } catch (SQLException e) {
                    System.err.println("SQL Error: " + e.getMessage());
                }
            }


            String checkDBVersion =  "SELECT * FROM db_version";
            try (var resultSet = statement.executeQuery(checkDBVersion)) {
                if (!resultSet.next()) {
                    String insertDBVersion = "INSERT INTO db_version (version) VALUES (0)";
                    sqlQueries.add(insertDBVersion);
                    statement.executeUpdate(insertDBVersion);
                    System.out.println("Base de dados criada com sucesso");
                }
            } catch (SQLException e) {
                System.err.println("SQL Error: " + e.getMessage());
            }

        } catch (SQLException e) {
            System.err.println("Database Connection Error: " + e.getMessage());
        }
    }

    public boolean addNewUser(String name, String email, String password, String phoneNumber) throws SQLException {
        sqlQueries.clear();
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
             Statement statement = connection.createStatement()) {

            if (!checkEmail(email))
                return false;

            String newUser = "INSERT INTO utilizador (nome, email, password, phoneNumber) VALUES ('" + name + "', '" + email + "', '" + password + "', '" + phoneNumber + "')";
            sqlQueries.add(newUser);
            statement.executeUpdate(newUser);

            System.out.println("Utilizador adicionado com sucesso");

            return true;
        }
    }

    public boolean login(String email, String password) throws SQLException {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
             Statement statement = connection.createStatement()) {

            String checkPassword = "SELECT * FROM utilizador WHERE email = '" + email + "' AND password = '" + password + "'";
            ResultSet resultSet = statement.executeQuery(checkPassword);

            if (!resultSet.next())
                return false;

            return true;
        }
    }

    public ArrayList<String> editData(String novoEmail, String email, String password, String name, String phoneNumber) {
        sqlQueries.clear();
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
             Statement statement = connection.createStatement()) {

            String editData = "UPDATE utilizador SET nome = '" + name + "', email = '" + novoEmail + "', password = '" + password + "',  phoneNumber = '" + phoneNumber + "' WHERE email = '" + email + "'";
            sqlQueries.add(editData);
            statement.executeUpdate(editData);

            String checkPassword = "SELECT * FROM utilizador WHERE email = '" + novoEmail + "'";
            ResultSet resultSet = statement.executeQuery(checkPassword);

            // NOT NECESSARY BECAUSE LOGIN RETURNED TRUE
            if (!resultSet.next())
                return null;

            ArrayList<String> clientData = new ArrayList<>();
            clientData.add(resultSet.getString("nome"));
            clientData.add(resultSet.getString("email"));
            clientData.add(resultSet.getString("password"));
            clientData.add(resultSet.getString("phoneNumber"));

            return clientData;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public ArrayList<String> getClientData(String email) throws SQLException {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
             Statement statement = connection.createStatement()) {

            String checkPassword = "SELECT * FROM utilizador WHERE email = '" + email + "'";
            ResultSet resultSet = statement.executeQuery(checkPassword);

            // NOT NECESSARY BECAUSE LOGIN RETURNED TRUE
            if (!resultSet.next())
                return null;


            ArrayList<String> clientData = new ArrayList<>();

            clientData.add(resultSet.getString("nome"));
            clientData.add(resultSet.getString("email"));
            clientData.add(resultSet.getString("password"));
            clientData.add(resultSet.getString("phoneNumber"));

            return clientData;
        }
    }

    public boolean checkEmail(String email) {

        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
             Statement statement = connection.createStatement()) {

            String checkEmail = "SELECT * FROM utilizador WHERE email = '" + email + "'";
            ResultSet resultSet = statement.executeQuery(checkEmail);

            if (resultSet.next())
                return false;
            return true;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public boolean editmembersofexpense(String idDespesa, List<String> membros) {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath)) {
            // Primeiro, remover todas as associações existentes
            String deleteAssociationsQuery = "DELETE FROM despesa_utilizador WHERE despesa_id = ?";
            try (PreparedStatement deleteStmt = connection.prepareStatement(deleteAssociationsQuery)) {
                deleteStmt.setString(1, idDespesa);
                deleteStmt.executeUpdate();
            }

            // Depois, criar as novas associações
            String findUserByEmailQuery = "SELECT id FROM utilizador WHERE email = ?";
            String insertUserExpenseQuery = "INSERT INTO despesa_utilizador (despesa_id, utilizador_id) VALUES (?, ?)";

            for (String membroEmail : membros) {
                try (PreparedStatement findUserIdStmt = connection.prepareStatement(findUserByEmailQuery)) {
                    findUserIdStmt.setString(1, membroEmail);
                    ResultSet membroRs = findUserIdStmt.executeQuery();

                    if (membroRs.next()) {
                        int membroId = membroRs.getInt("id");

                        try (PreparedStatement insertUserExpenseStmt = connection.prepareStatement(insertUserExpenseQuery)) {
                            insertUserExpenseStmt.setString(1, idDespesa);
                            insertUserExpenseStmt.setInt(2, membroId);
                            insertUserExpenseStmt.executeUpdate();
                        }
                    } else {
                        System.out.println("Email não encontrado na base de dados: " + membroEmail);
                        return false;
                    }
                }
            }
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    //TODO GRUPOS

    public boolean groupExists(String name) {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
             Statement statement = connection.createStatement()) {

            String checkGroup = "SELECT * FROM grupo WHERE nome = '" + name + "'";
            ResultSet resultSet = statement.executeQuery(checkGroup);

            if (resultSet.next())
                return true;
            return false;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public boolean createGroup(String name, String email) throws SQLException {
        sqlQueries.clear();
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
             Statement statement = connection.createStatement()) {

            if (groupExists(name))
                return false;

            String newGroup = "INSERT INTO grupo (nome) VALUES ('" + name + "')";
            sqlQueries.add(newGroup);
            statement.executeUpdate(newGroup);

            ResultSet resultSet = statement.executeQuery("SELECT id FROM grupo WHERE nome = '" + name + "'");
            if (resultSet.next()) {
                int groupId = resultSet.getInt("id");

                String addMember = "INSERT INTO grupo_utilizador (grupo_id, utilizador_id) " +
                        "SELECT ?, id FROM utilizador WHERE email = ?";
                sqlQueries.add(addMember);
                try (PreparedStatement pstmt = connection.prepareStatement(addMember)) {
                    pstmt.setInt(1, groupId);
                    pstmt.setString(2, email);
                    pstmt.executeUpdate();
                }
                statement.executeUpdate(addMember);
                System.out.println(groupId + " + " + email);
                System.out.println("Utilizador adicionado ao grupo");
            }

            System.out.println("Grupo adicionado com sucesso");
            return true;
        }
    }

    public List<String> listUserGroups(String userEmail) {
        List<String> groups = new ArrayList<>();
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
             Statement statement = connection.createStatement()) {

            // Get the user ID
            String getUserId = "SELECT id FROM utilizador WHERE email = '" + userEmail + "'";
            ResultSet userResultSet = statement.executeQuery(getUserId);
            if (!userResultSet.next()) {
                return groups;
            }
            int userId = userResultSet.getInt("id");


            // Get the groups the user belongs to
            String getUserGroups = "SELECT g.nome FROM grupo g " +
                    "JOIN grupo_utilizador gu ON g.id = gu.grupo_id " +
                    "WHERE gu.utilizador_id = " + userId;
            ResultSet groupResultSet = statement.executeQuery(getUserGroups);
            while (groupResultSet.next()) {
                groups.add(groupResultSet.getString("nome"));
            }

        } catch (SQLException e) {
            System.err.println("Erro de SQL: " + e.getMessage());
            throw new RuntimeException(e);
        }
        return groups;
    }

    public boolean updateGroup(String name, String newName) {
        sqlQueries.clear();
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
             Statement statement = connection.createStatement()) {

            String updateGroup = "UPDATE grupo SET nome = '" + newName + "' WHERE nome = '" + name + "'";
            sqlQueries.add(updateGroup);
            statement.executeUpdate(updateGroup);

            return true;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }


    public boolean removeGroup(String grupo) {
        // Lista todos os membros do grupo
        List<String> membros = listGroupMembers(grupo);
        if (membros == null || membros.isEmpty()) {
            System.out.println("Nenhum membro disponível no grupo.");
            return false;
        }

        // Verifica despesas pendentes
        for (String membro : membros) {
            try {
                if (!HasUserNoExpenseInGroup(grupo, membro)) {
                    return false;
                }
            } catch (Exception e) {
                System.out.println("Erro ao verificar despesas para o membro: " + membro);
                e.printStackTrace();
                return false;
            }
        }

        int grupoId = encontrarIdGrupo(grupo);
        if (grupoId == -1) {
            System.out.println("Grupo não encontrado.");
            return false;
        }

        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath)) {
            connection.setAutoCommit(false); // Inicia transação

            try {
                // 1. Remover pagamentos do grupo
                String deletePagamentosSQL = "DELETE FROM pagamento WHERE grupo_id = ?";
                try (PreparedStatement pstmt = connection.prepareStatement(deletePagamentosSQL)) {
                    pstmt.setInt(1, grupoId);
                    pstmt.executeUpdate();
                }

                // 2. Remover associações grupo-utilizador
                String deleteGrupoUtilizadorSQL = "DELETE FROM grupo_utilizador WHERE grupo_id = ?";
                try (PreparedStatement pstmt = connection.prepareStatement(deleteGrupoUtilizadorSQL)) {
                    pstmt.setInt(1, grupoId);
                    pstmt.executeUpdate();
                }

                // 3. Encontrar e remover despesas do grupo
                // Primeiro, encontrar todas as despesas do grupo
                String findDespesasSQL = "SELECT despesa_id FROM grupo_despesa WHERE grupo_id = ?";
                List<Integer> despesasIds = new ArrayList<>();
                try (PreparedStatement pstmt = connection.prepareStatement(findDespesasSQL)) {
                    pstmt.setInt(1, grupoId);
                    ResultSet rs = pstmt.executeQuery();
                    while (rs.next()) {
                        despesasIds.add(rs.getInt("despesa_id"));
                    }
                }

                // Remover as associações grupo-despesa
                String deleteGrupoDespesaSQL = "DELETE FROM grupo_despesa WHERE grupo_id = ?";
                try (PreparedStatement pstmt = connection.prepareStatement(deleteGrupoDespesaSQL)) {
                    pstmt.setInt(1, grupoId);
                    pstmt.executeUpdate();
                }

                // Remover as despesas encontradas
                if (!despesasIds.isEmpty()) {
                    String deleteDespesasSQL = "DELETE FROM despesa WHERE id = ?";
                    try (PreparedStatement pstmt = connection.prepareStatement(deleteDespesasSQL)) {
                        for (Integer despesaId : despesasIds) {
                            pstmt.setInt(1, despesaId);
                            pstmt.executeUpdate();
                        }
                    }
                }

                // 4. Por fim, remover o próprio grupo
                String deleteGrupoSQL = "DELETE FROM grupo WHERE id = ?";
                try (PreparedStatement pstmt = connection.prepareStatement(deleteGrupoSQL)) {
                    pstmt.setInt(1, grupoId);
                    pstmt.executeUpdate();
                }

                connection.commit(); // Confirma todas as operações
                return true;

            } catch (SQLException e) {
                connection.rollback(); // Em caso de erro, desfaz todas as operações
                System.out.println("Erro ao remover grupo: " + e.getMessage());
                e.printStackTrace();
                return false;
            }
        } catch (SQLException e) {
            System.out.println("Erro ao conectar ao banco de dados: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
    
    public boolean inviteUserToGroup(String quemConvida, String convidado, String groupName) {
        sqlQueries.clear();
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
             Statement statement = connection.createStatement()) {

            // Get the group ID
            String getGroupId = "SELECT id FROM grupo WHERE nome = ?";
            try (PreparedStatement pstmt = connection.prepareStatement(getGroupId)) {
                pstmt.setString(1, groupName);
                ResultSet groupResultSet = pstmt.executeQuery();
                if (!groupResultSet.next()) {
                    return false;
                }
                int groupId = groupResultSet.getInt("id");

                // Get the ID of quemConvida
                String getQuemConvidaId = "SELECT id FROM utilizador WHERE email = ?";
                try (PreparedStatement pstmt2 = connection.prepareStatement(getQuemConvidaId)) {
                    pstmt2.setString(1, quemConvida);
                    ResultSet quemConvidaResultSet = pstmt2.executeQuery();
                    if (!quemConvidaResultSet.next()) {
                        return false;
                    }
                    int quemConvidaId = quemConvidaResultSet.getInt("id");

                    // Get the ID of convidado
                    String getConvidadoId = "SELECT id FROM utilizador WHERE email = ?";
                    try (PreparedStatement pstmt3 = connection.prepareStatement(getConvidadoId)) {
                        pstmt3.setString(1, convidado);
                        ResultSet convidadoResultSet = pstmt3.executeQuery();
                        if (!convidadoResultSet.next()) {
                            return false;
                        }
                        int convidadoId = convidadoResultSet.getInt("id");

                        // Check if the invitation already exists
                        String checkInvite = "SELECT * FROM convite WHERE grupo_id = ? AND quem_convidou_id = ? AND quem_foi_convidado_id = ?";
                        try (PreparedStatement checkPstmt = connection.prepareStatement(checkInvite)) {
                            checkPstmt.setInt(1, groupId);
                            checkPstmt.setInt(2, quemConvidaId);
                            checkPstmt.setInt(3, convidadoId);
                            ResultSet inviteResultSet = checkPstmt.executeQuery();
                            if (inviteResultSet.next()) {
                                return false; // Invitation already exists
                            }
                        }

                        // Add the invitation to the convite table
                        String inviteUser = "INSERT INTO convite (grupo_id, quem_convidou_id, quem_foi_convidado_id) VALUES (" + groupId + ", " + quemConvidaId + ", " + convidadoId + ")";
                        sqlQueries.add(inviteUser);
                        statement.executeUpdate(inviteUser);
//                        try (PreparedStatement invitePstmt = connection.prepareStatement(inviteUser)) {
//                            invitePstmt.setInt(1, groupId);
//                            invitePstmt.setInt(2, quemConvidaId);
//                            invitePstmt.setInt(3, convidadoId);
//                            invitePstmt.executeUpdate();
//                        }

                        return true;
                    }
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public List<String> listPendingInvites(String userEmail) {
        List<String> invites = new ArrayList<>();
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
             Statement statement = connection.createStatement()) {

            // Get the user ID
            String getUserId = "SELECT id FROM utilizador WHERE email = '" + userEmail + "'";
            ResultSet userResultSet = statement.executeQuery(getUserId);
            if (!userResultSet.next()) {
                return invites;
            }
            int userId = userResultSet.getInt("id");

            // Get the pending invites for the user along with the inviter's email
            String getPendingInvites = "SELECT g.nome AS groupName, u.email AS inviterEmail FROM convite c " +
                    "JOIN grupo g ON c.grupo_id = g.id " +
                    "JOIN utilizador u ON c.quem_convidou_id = u.id " +
                    "WHERE c.quem_foi_convidado_id = " + userId;
            ResultSet inviteResultSet = statement.executeQuery(getPendingInvites);
            while (inviteResultSet.next()) {
                String groupName = inviteResultSet.getString("groupName");
                String inviterEmail = inviteResultSet.getString("inviterEmail");
                if (groupName != null && inviterEmail != null) {
                    invites.add("Group: " + groupName + ", Invited by: " + inviterEmail);
                }
            }

        } catch (SQLException e) {
            System.err.println("Erro de SQL: " + e.getMessage());
            throw new RuntimeException(e);
        }
        return invites;
    }

    public boolean acceptInvite(String email, String nomeGrupoAtual) {
        sqlQueries.clear();
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
             Statement statement = connection.createStatement()) {

            // get do id do user convidado para depois adicionar ao grupo
            String getUserId = "SELECT id FROM utilizador WHERE email = ?";
            int userId;
            try (PreparedStatement pstmt = connection.prepareStatement(getUserId)) {
                pstmt.setString(1, email);
                ResultSet userResultSet = pstmt.executeQuery();
                if (!userResultSet.next()) {
                    return false;
                }
                userId = userResultSet.getInt("id");
            }

            // Get do id do grupo para depois adicionar o user ao grupo
            String getGroupId = "SELECT id FROM grupo WHERE nome = ?";
            int groupId;
            try (PreparedStatement pstmt = connection.prepareStatement(getGroupId)) {
                pstmt.setString(1, nomeGrupoAtual);
                ResultSet groupResultSet = pstmt.executeQuery();
                if (!groupResultSet.next()) {
                    return false;
                }
                groupId = groupResultSet.getInt("id");
            }

            // Adiciona o user ao grupo
            String addUserToGroup = "INSERT INTO grupo_utilizador (grupo_id, utilizador_id) VALUES (?, ?)";
            sqlQueries.add(addUserToGroup);
            try (PreparedStatement pstmt = connection.prepareStatement(addUserToGroup)) {
                pstmt.setInt(1, groupId);
                pstmt.setInt(2, userId);
                pstmt.executeUpdate();
            }

            // Remove the invite from the convite table
            String removeInvite = "DELETE FROM convite WHERE grupo_id = ? AND quem_foi_convidado_id = ?";
            sqlQueries.add(removeInvite);
            try (PreparedStatement pstmt = connection.prepareStatement(removeInvite)) {
                pstmt.setInt(1, groupId);
                pstmt.setInt(2, userId);
                pstmt.executeUpdate();
            }

            return true;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public boolean rejectInvite(String email, String nomeGrupoAtual) {
        sqlQueries.clear();
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
             Statement statement = connection.createStatement()) {

            // get do id do user convidado para depois adicionar ao grupo
            String getUserId = "SELECT id FROM utilizador WHERE email = ?";
            int userId;
            try (PreparedStatement pstmt = connection.prepareStatement(getUserId)) {
                pstmt.setString(1, email);
                ResultSet userResultSet = pstmt.executeQuery();
                if (!userResultSet.next()) {
                    return false;
                }
                userId = userResultSet.getInt("id");
            }

            // Get do id do grupo para depois adicionar o user ao grupo
            String getGroupId = "SELECT id FROM grupo WHERE nome = ?";
            int groupId;
            try (PreparedStatement pstmt = connection.prepareStatement(getGroupId)) {
                pstmt.setString(1, nomeGrupoAtual);
                ResultSet groupResultSet = pstmt.executeQuery();
                if (!groupResultSet.next()) {
                    return false;
                }
                groupId = groupResultSet.getInt("id");
            }

            // Remove the invite from the convite table
            String removeInvite = "DELETE FROM convite WHERE grupo_id = ? AND quem_foi_convidado_id = ?";
            sqlQueries.add(removeInvite);
            try (PreparedStatement pstmt = connection.prepareStatement(removeInvite)) {
                pstmt.setInt(1, groupId);
                pstmt.setInt(2, userId);
                pstmt.executeUpdate();
            }


            return true;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public boolean addExpense(String grupo, String nomeDespesa, Double valorDespesa, String dataDespesa, List<String> membros, String emailUser, String membroDespesa) {
        sqlQueries.clear();
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath)) {
            // Encontrar o ID do grupo com base no nome
            String findGroupQuery = "SELECT id FROM grupo WHERE nome = ?";
            try (PreparedStatement findGroupStmt = connection.prepareStatement(findGroupQuery)) {
                findGroupStmt.setString(1, grupo);
                ResultSet rs = findGroupStmt.executeQuery();
                if (rs.next()) {
                    int grupoId = rs.getInt("id");

                    // Encontrar o ID do utilizador que adicionou a despesa com base no emailUser
                    String findUserByEmailQuery = "SELECT id FROM utilizador WHERE email = ?";
                    int utilizadorAdicionouId;
                    try (PreparedStatement findUserStmt = connection.prepareStatement(findUserByEmailQuery)) {
                        findUserStmt.setString(1, emailUser);
                        ResultSet userRs = findUserStmt.executeQuery();
                        if (userRs.next()) {
                            utilizadorAdicionouId = userRs.getInt("id");
                        } else {
                            System.out.println("Utilizador não encontrado: " + emailUser);
                            return false;
                        }
                    }

                    // Encontrar o ID do utilizador associado ao membroDespesa
                    int utilizadorRealizouId;
                    try (PreparedStatement findUserStmt = connection.prepareStatement(findUserByEmailQuery)) {
                        findUserStmt.setString(1, membroDespesa);
                        ResultSet membroRs = findUserStmt.executeQuery();
                        if (membroRs.next()) {
                            utilizadorRealizouId = membroRs.getInt("id");
                        } else {
                            System.out.println("Membro da despesa não encontrado: " + membroDespesa);
                            return false;
                        }
                    }

                    // Inserir a despesa
                    String insertExpenseQuery = "INSERT INTO despesa (descricao, valor, data, utilizador_adicionou_id, utilizador_realizou_id) VALUES (?, ?, ?, ?, ?)";
                    sqlQueries.add(insertExpenseQuery);
                    try (PreparedStatement insertExpenseStmt = connection.prepareStatement(insertExpenseQuery)) {
                        insertExpenseStmt.setString(1, nomeDespesa);
                        insertExpenseStmt.setDouble(2, valorDespesa);
                        insertExpenseStmt.setString(3, dataDespesa);
                        insertExpenseStmt.setInt(4, utilizadorAdicionouId);
                        insertExpenseStmt.setInt(5, utilizadorRealizouId);
                        insertExpenseStmt.executeUpdate();
                    }

                    // Obter o ID da despesa recém-criada
                    String getLastIdQuery = "SELECT last_insert_rowid() AS id";
                    try (PreparedStatement getLastIdStmt = connection.prepareStatement(getLastIdQuery)) {
                        ResultSet lastIdRs = getLastIdStmt.executeQuery();
                        if (lastIdRs.next()) {
                            int despesaId = lastIdRs.getInt("id");

                            // Associar a despesa ao grupo
                            String insertGroupExpenseQuery = "INSERT INTO grupo_despesa (grupo_id, despesa_id) VALUES (?, ?)";
                            sqlQueries.add(insertGroupExpenseQuery);
                            try (PreparedStatement insertGroupExpenseStmt = connection.prepareStatement(insertGroupExpenseQuery)) {
                                insertGroupExpenseStmt.setInt(1, grupoId);
                                insertGroupExpenseStmt.setInt(2, despesaId);
                                insertGroupExpenseStmt.executeUpdate();
                            }

                            // Associar a despesa aos utilizadores da lista "membros"
                            String insertUserExpenseQuery = "INSERT INTO despesa_utilizador (despesa_id, utilizador_id) VALUES (?, ?)";
                            sqlQueries.add(insertUserExpenseQuery);
                            for (String membroEmail : membros) {
                                try (PreparedStatement findUserIdStmt = connection.prepareStatement(findUserByEmailQuery)) {
                                    findUserIdStmt.setString(1, membroEmail);
                                    ResultSet membroRs = findUserIdStmt.executeQuery();

                                    if (membroRs.next()) {
                                        int membroId = membroRs.getInt("id");

                                        try (PreparedStatement insertUserExpenseStmt = connection.prepareStatement(insertUserExpenseQuery)) {
                                            insertUserExpenseStmt.setInt(1, despesaId);
                                            insertUserExpenseStmt.setInt(2, membroId);
                                            insertUserExpenseStmt.executeUpdate();
                                        }
                                    } else {
                                        System.out.println("Email não encontrado na base de dados: " + membroEmail);
                                    }
                                }
                            }

                            return true;
                        } else {
                            System.out.println("Falha ao obter o ID da despesa.");
                            return false;
                        }
                    }
                } else {
                    System.out.println("Grupo não encontrado: " + grupo);
                    return false;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }



    public boolean removeExpense(String grupo, String idDespesa) {
        sqlQueries.clear();
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath)) {
            String findGroupQuery = "SELECT id FROM grupo WHERE nome = ?";
            try (PreparedStatement findGroupStmt = connection.prepareStatement(findGroupQuery)) {
                findGroupStmt.setString(1, grupo);
                ResultSet rs = findGroupStmt.executeQuery();
                if (rs.next()) {
                    int grupoId = rs.getInt("id");
                    int despesaId = Integer.parseInt(idDespesa); // Converter o ID de String para int

                    // Verificar se a despesa existe e pertence ao grupo
                    String checkExpenseQuery = "SELECT 1 FROM grupo_despesa WHERE grupo_id = ? AND despesa_id = ?";
                    try (PreparedStatement checkExpenseStmt = connection.prepareStatement(checkExpenseQuery)) {
                        checkExpenseStmt.setInt(1, grupoId);
                        checkExpenseStmt.setInt(2, despesaId);
                        ResultSet expenseRs = checkExpenseStmt.executeQuery();

                        if (expenseRs.next()) {
                            // Primeiro remove da tabela grupo_despesa
                            String removeGroupExpenseQuery = "DELETE FROM grupo_despesa WHERE grupo_id = ? AND despesa_id = ?";
                            sqlQueries.add(removeGroupExpenseQuery);
                            try (PreparedStatement removeGroupExpenseStmt = connection.prepareStatement(removeGroupExpenseQuery)) {
                                removeGroupExpenseStmt.setInt(1, grupoId);
                                removeGroupExpenseStmt.setInt(2, despesaId);
                                removeGroupExpenseStmt.executeUpdate();

                                // Depois remove da tabela despesa
                                String removeExpenseQuery = "DELETE FROM despesa WHERE id = ?";
                                sqlQueries.add(removeExpenseQuery);
                                try (PreparedStatement removeExpenseStmt = connection.prepareStatement(removeExpenseQuery)) {
                                    removeExpenseStmt.setInt(1, despesaId);
                                    removeExpenseStmt.executeUpdate();
                                    return true;
                                }
                            }
                        } else {
                            System.out.println("Despesa não encontrada no grupo: " + idDespesa);
                            return false;
                        }
                    }
                } else {
                    System.out.println("Grupo não encontrado: " + grupo);
                    return false;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        } catch (NumberFormatException e) {
            System.out.println("ID da despesa inválido: " + idDespesa);
            return false;
        }
    }
    
    

    public List<String> listGroupExpensives(String grupo) {
        List<String> despesas = new ArrayList<>();
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath)) {
            String findGroupQuery = "SELECT id FROM grupo WHERE nome = ?";
            try (PreparedStatement findGroupStmt = connection.prepareStatement(findGroupQuery)) {
                findGroupStmt.setString(1, grupo);
                ResultSet rs = findGroupStmt.executeQuery();
                if (rs.next()) {
                    int grupoId = rs.getInt("id");
                    String findExpensesQuery = "SELECT d.id, d.descricao, d.valor, d.data, d.utilizador_adicionou_id, d.utilizador_realizou_id FROM despesa d " +
                            "JOIN grupo_despesa gd ON d.id = gd.despesa_id " +
                            "WHERE gd.grupo_id = ?";
                    try (PreparedStatement findExpensesStmt = connection.prepareStatement(findExpensesQuery)) {
                        findExpensesStmt.setInt(1, grupoId);
                        ResultSet expensesRs = findExpensesStmt.executeQuery();
                        while (expensesRs.next()) {
                            int despesaId = expensesRs.getInt("id");
                            String descricao = expensesRs.getString("descricao");
                            double valor = expensesRs.getDouble("valor");
                            String data = expensesRs.getString("data");
                            int IDaddUser = expensesRs.getInt("utilizador_adicionou_id");
                            int IDuserRealizou = expensesRs.getInt("utilizador_realizou_id");

                            // Variáveis para armazenar os nomes dos usuários
                            String addUserName = "";
                            String realizouUserName = "";
                            List<String> utilizadoresAssociados = new ArrayList<>();

                            // Encontrar nome do usuário que adicionou e realizou
                            String findUser = "SELECT nome FROM utilizador WHERE id = ?";
                            try (PreparedStatement findUserStmt = connection.prepareStatement(findUser)) {
                                // Buscar nome do usuário que adicionou
                                findUserStmt.setInt(1, IDaddUser);
                                ResultSet userRs = findUserStmt.executeQuery();
                                if (userRs.next()) {
                                    addUserName = userRs.getString("nome");
                                }

                                // Buscar nome do usuário que realizou
                                findUserStmt.setInt(1, IDuserRealizou);
                                userRs = findUserStmt.executeQuery();
                                if (userRs.next()) {
                                    realizouUserName = userRs.getString("nome");
                                }
                            }

                            // Buscar todos os utilizadores associados à despesa
                            String findAssociatedUsers =
                                    "SELECT u.nome FROM utilizador u " +
                                            "JOIN despesa_utilizador du ON u.id = du.utilizador_id " +
                                            "WHERE du.despesa_id = ?";
                            try (PreparedStatement findAssocUsersStmt = connection.prepareStatement(findAssociatedUsers)) {
                                findAssocUsersStmt.setInt(1, despesaId);
                                ResultSet assocUsersRs = findAssocUsersStmt.executeQuery();
                                while (assocUsersRs.next()) {
                                    utilizadoresAssociados.add(assocUsersRs.getString("nome"));
                                }
                            }

                            // Criar string com os utilizadores associados
                            String usuariosString = String.join(", ", utilizadoresAssociados);

                            despesas.add("---------------------------------\n" +
                                    "ID da Despesa: " + despesaId + "\n" +
                                    "Nome: " + descricao + "\n" +
                                    "Valor: " + valor + "\n" +
                                    "Data: " + data + "\n" +
                                    "Utilizador que adicionou a despesa: " + addUserName + "\n" +
                                    "Utilizador que realizou a despesa: " + realizouUserName + "\n" +
                                    "Utilizadores associados: " + usuariosString + "\n" +
                                    "-------------------------\n");
                        }
                    }
                } else {
                    System.out.println("Grupo não encontrado: " + grupo);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return despesas;
    }



    public boolean HasUserNoExpenseInGroup(String groupName, String requesterEmail) {
        List<String> balances = new ArrayList<>();
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath)) {
            System.out.println("Conexão com a base de dados bem-sucedida.");

            // Buscar
            int groupId = buscarIdGrupo(connection,groupName);
            if(groupId == -1) {
                System.out.println("Grupo não encontrado: " + groupName);
                return false;
            }
            int userId = buscarIdUtilizador(connection,requesterEmail);
            if (userId == -1) {
                System.out.println("Utilizador não encontrado: " + requesterEmail);
                return false;
            }

            String userName = buscarNomeUtilizador(connection,requesterEmail);
            if (userName == null) {
                System.out.println("Nome do utilizador não encontrado: " + requesterEmail);
                return false;
            }

            // Inicializar variáveis
            double totalSpent = 0.0;
            double totalOwed = 0.0;
            double totalToReceive = 0.0;
            Map<String, Double> owesTo = new HashMap<>();
            Map<String, Double> receivesFrom = new HashMap<>();
            Set<Integer> processedExpenses = new HashSet<>();

            // Buscar todas as despesas do grupo
            String findExpensesQuery = "SELECT d.id, d.valor, realizador.id AS realizador_id, realizador.nome AS realizador_nome, " +
                    "associado.id AS associado_id, associado.nome AS associado_nome " +
                    "FROM despesa d " +
                    "JOIN grupo_despesa gd ON d.id = gd.despesa_id " +
                    "JOIN utilizador realizador ON d.utilizador_realizou_id = realizador.id " +
                    "JOIN despesa_utilizador du ON d.id = du.despesa_id " +
                    "JOIN utilizador associado ON du.utilizador_id = associado.id " +
                    "WHERE gd.grupo_id = ?";

            try (PreparedStatement findExpensesStmt = connection.prepareStatement(findExpensesQuery)) {
                findExpensesStmt.setInt(1, groupId);
                ResultSet expensesRs = findExpensesStmt.executeQuery();

                System.out.println("------------------");
                int despesaaid = -1;
                while (expensesRs.next()) {
                    int despesaId = expensesRs.getInt("id");
                    processedExpenses.add(despesaId);

                    int realizadorId = expensesRs.getInt("realizador_id");
                    String realizadorName = expensesRs.getString("realizador_nome");
                    int associadoId = expensesRs.getInt("associado_id");
                    String associadoName = expensesRs.getString("associado_nome");
                    double valor = expensesRs.getDouble("valor");

                    // Contar os associados para dividir o valor
                    int numAssociados = groupSize(connection, despesaId);
                    double share = valor / numAssociados;
                    if (realizadorId == userId) {
                        // O utilizador é o realizador
                        if(despesaaid == -1){
                            totalSpent += valor;

                            if (associadoId != userId) {
                                receivesFrom.put(
                                        associadoName,
                                        receivesFrom.getOrDefault(associadoName, 0.0) + share
                                );
                                totalToReceive += share;
                            }
                            despesaaid = despesaId;
                        }else if (despesaaid == despesaId){
                            if (associadoId != userId) {
                                receivesFrom.put(
                                        associadoName,
                                        receivesFrom.getOrDefault(associadoName, 0.0) + share
                                );
                                totalToReceive += share;
                            }
                        }else if(despesaaid < despesaId){
                            totalSpent += valor;

                            if (associadoId != userId) {
                                receivesFrom.put(
                                        associadoName,
                                        receivesFrom.getOrDefault(associadoName, 0.0) + share
                                );
                                totalToReceive += share;
                            }
                            despesaaid = despesaId;
                        }
                    } else if (associadoId == userId) {
                        // O utilizador é um associado
                        owesTo.put(
                                realizadorName,
                                owesTo.getOrDefault(realizadorName, 0.0) + share
                        );
                        totalOwed += share;
                    }
                }
            }

            // Mapas para pagamentos recebidos e enviados
            Map<String, Double> pagamentosRecebidos = new HashMap<>();
            Map<String, Double> pagamentosEnviados = new HashMap<>();

            // Consulta para buscar pagamentos do grupo
            String findPaymentsQuery = "SELECT p.valor, " +
                    "pagador.nome AS pagador_nome, " +
                    "recebedor.nome AS recebedor_nome " +
                    "FROM pagamento p " +
                    "JOIN utilizador pagador ON p.utilizador_pagou_id = pagador.id " +
                    "JOIN utilizador recebedor ON p.utilizador_recebeu_id = recebedor.id " +
                    "WHERE p.grupo_id = ?";

            try (PreparedStatement findPaymentsStmt = connection.prepareStatement(findPaymentsQuery)) {
                findPaymentsStmt.setInt(1, groupId);
                ResultSet paymentsRs = findPaymentsStmt.executeQuery();

                while (paymentsRs.next()) {
                    double valor = paymentsRs.getDouble("valor");
                    String pagadorNome = paymentsRs.getString("pagador_nome");
                    String recebedorNome = paymentsRs.getString("recebedor_nome");

                    // Se o usuário atual é o recebedor
                    if (recebedorNome.equals(userName)) {
                        pagamentosRecebidos.put(pagadorNome,
                                pagamentosRecebidos.getOrDefault(pagadorNome, 0.0) + valor);

                        // Reduzir o valor que deve receber de cada pessoa
                        if (receivesFrom.containsKey(pagadorNome)) {
                            double valorAReceber = receivesFrom.get(pagadorNome);
                            if (valor >= valorAReceber) {
                                receivesFrom.remove(pagadorNome);
                                totalToReceive -= valorAReceber;
                            } else {
                                receivesFrom.put(pagadorNome, valorAReceber - valor);
                                totalToReceive -= valor;
                            }
                        }
                    }

                    // Se o usuário atual é o pagador
                    if (pagadorNome.equals(userName)) {
                        pagamentosEnviados.put(recebedorNome,
                                pagamentosEnviados.getOrDefault(recebedorNome, 0.0) + valor);

                        // Reduzir o valor que deve pagar a cada pessoa
                        if (owesTo.containsKey(recebedorNome)) {
                            double valorDevido = owesTo.get(recebedorNome);
                            if (valor >= valorDevido) {
                                owesTo.remove(recebedorNome);
                                totalOwed -= valorDevido;
                            } else {
                                owesTo.put(recebedorNome, valorDevido - valor);
                                totalOwed -= valor;
                            }
                        }
                    }
                }
            }

            // Calcular saldos líquidos (pode ser removido, já que atualizamos durante o processamento de pagamentos)
            for (String person : receivesFrom.keySet()) {
                double receives = receivesFrom.getOrDefault(person, 0.0);
                double owes = owesTo.getOrDefault(person, 0.0);

                if (receives > owes) {
                    receivesFrom.put(person, receives - owes);
                    owesTo.remove(person);
                } else if (owes > receives) {
                    owesTo.put(person, owes - receives);
                    receivesFrom.remove(person);
                } else {
                    receivesFrom.remove(person);
                    owesTo.remove(person);
                }
            }

            return totalOwed == 0 && totalToReceive == 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }

    }




    public boolean removeUserInGroup(String grupo, String email) {
        sqlQueries.clear();
        if(countUsersInGroup(grupo)==1){
            removeGroup(grupo);
        }else {
            try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath)) {
                // Get the group ID and user ID
                String query = """
            SELECT g.id as grupo_id, u.id as user_id
            FROM grupo g, utilizador u
            WHERE g.nome = ? AND u.email = ?
        """;

                try (PreparedStatement findIdsStmt = connection.prepareStatement(query)) {
                    findIdsStmt.setString(1, grupo);
                    findIdsStmt.setString(2, email);
                    ResultSet rs = findIdsStmt.executeQuery();

                    if (!rs.next()) {
                        // Group or user not found
                        return false;
                    }

                    int grupoId = rs.getInt("grupo_id");
                    int userId = rs.getInt("user_id");

                    // Check if the user is a member of the group
                    String checkMembershipQuery = """
                SELECT COUNT(*) as count
                FROM grupo_utilizador
                WHERE grupo_id = ? AND utilizador_id = ?
            """;

                    try (PreparedStatement checkMembershipStmt = connection.prepareStatement(checkMembershipQuery)) {
                        checkMembershipStmt.setInt(1, grupoId);
                        checkMembershipStmt.setInt(2, userId);
                        ResultSet membershipRs = checkMembershipStmt.executeQuery();

                        if (membershipRs.next() && membershipRs.getInt("count") > 0) {
                            // User is a member, remove them from the group
                            String removeUserQuery = """
                        DELETE FROM grupo_utilizador
                        WHERE grupo_id = ? AND utilizador_id = ?
                    """;
                            sqlQueries.add(removeUserQuery);

                            try (PreparedStatement removeUserStmt = connection.prepareStatement(removeUserQuery)) {
                                removeUserStmt.setInt(1, grupoId);
                                removeUserStmt.setInt(2, userId);
                                int rowsAffected = removeUserStmt.executeUpdate();
                                return rowsAffected > 0; // Return true if the user was removed
                            }
                        } else {
                            // User is not a member of the group
                            return false;
                        }
                    }
                }
            } catch (SQLException e) {
                System.err.println("Error removing user from group: " + e.getMessage());
                return false;
            }
        }
        return true;
    }

    private int countUsersInGroup(String grupo) {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath)) {
            String countQuery = """
        SELECT COUNT(*) as total_users
        FROM grupo_utilizador gu
        JOIN grupo g ON g.id = gu.grupo_id
        WHERE g.nome = ?
        """;

            try (PreparedStatement countStmt = connection.prepareStatement(countQuery)) {
                countStmt.setString(1, grupo);
                ResultSet countRs = countStmt.executeQuery();

                if (countRs.next()) {
                    return countRs.getInt("total_users");
                }
            }
        } catch (SQLException e) {
            System.err.println("Error counting users in group: " + e.getMessage());
        }
        return -1; // retorna -1 em caso de erro
    }

    public List<String> listGroupMembers(String grupo) {
        List<String> membros = new ArrayList<>();
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath)) {
            // Encontrar o ID do grupo com base no nome
            String findGroupQuery = "SELECT id FROM grupo WHERE nome = ?";
            try (PreparedStatement findGroupStmt = connection.prepareStatement(findGroupQuery)) {
                findGroupStmt.setString(1, grupo);
                ResultSet rs = findGroupStmt.executeQuery();
                if (rs.next()) {
                    int grupoId = rs.getInt("id");

                    // Buscar os e-mails dos membros associados ao grupo
                    String findMembersQuery = "SELECT u.email FROM utilizador u " +
                            "JOIN grupo_utilizador gu ON u.id = gu.utilizador_id " +
                            "WHERE gu.grupo_id = ?";
                    try (PreparedStatement findMembersStmt = connection.prepareStatement(findMembersQuery)) {
                        findMembersStmt.setInt(1, grupoId);
                        ResultSet membersRs = findMembersStmt.executeQuery();
                        while (membersRs.next()) {
                            String email = membersRs.getString("email");
                            membros.add(email);
                        }
                    }
                } else {
                    System.out.println("Grupo não encontrado: " + grupo);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return membros;
    }




    public boolean generateGroupExpensesCSV(String groupName, String filePath) {
        if (groupName == null || filePath == null) {
            throw new IllegalArgumentException("Group name and file path must not be null");
        }

        // Ensure the file path ends with a separator
        if (!filePath.endsWith(File.separator)) {
            filePath += File.separator;
        }

        File file = new File(filePath +"despesas_" +groupName + ".csv");

        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
             FileWriter writer = new FileWriter(file)) {

            // Write group name
            writer.append("Nome do grupo\n");
            writer.append(groupName).append("\n");

            // Write group members
            writer.append("Elementos\n");
            String sqlMembers = "SELECT u.nome FROM utilizador u " +
                    "JOIN grupo_utilizador gu ON u.id = gu.utilizador_id " +
                    "JOIN grupo g ON gu.grupo_id = g.id " +
                    "WHERE g.nome = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sqlMembers)) {
                pstmt.setString(1, groupName);
                ResultSet rsMembers = pstmt.executeQuery();
                while (rsMembers.next()) {
                    writer.append(rsMembers.getString("nome")).append(";");
                }
                writer.append("\n");
            }

            // Write headers
            writer.append("Data;Responsável pelo registo da despesa;Valor;Pago por;A dividir com\n");

            // Write expenses
            String sqlExpenses = "SELECT d.data, u1.nome AS responsavel, d.valor, u2.nome AS pagador, d.id AS despesa_id " +
                    "FROM despesa d " +
                    "JOIN grupo_despesa gd ON d.id = gd.despesa_id " +
                    "JOIN grupo g ON gd.grupo_id = g.id " +
                    "JOIN utilizador u1 ON d.utilizador_adicionou_id = u1.id " +
                    "JOIN utilizador u2 ON d.utilizador_realizou_id = u2.id " +
                    "WHERE g.nome = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sqlExpenses)) {
                pstmt.setString(1, groupName);
                ResultSet rsExpenses = pstmt.executeQuery();
                while (rsExpenses.next()) {
                    writer.append(rsExpenses.getString("data")).append(";");
                    writer.append(rsExpenses.getString("responsavel")).append(";");
                    writer.append(String.valueOf(rsExpenses.getDouble("valor"))).append(";");
                    writer.append(rsExpenses.getString("pagador")).append(";");

                    // Get users sharing the expense
                    String sqlSharedUsers = "SELECT u.nome FROM utilizador u " +
                            "JOIN despesa_utilizador du ON u.id = du.utilizador_id " +
                            "WHERE du.despesa_id = ?";
                    try (PreparedStatement pstmtShared = conn.prepareStatement(sqlSharedUsers)) {
                        pstmtShared.setInt(1, rsExpenses.getInt("despesa_id"));
                        ResultSet rsSharedUsers = pstmtShared.executeQuery();
                        while (rsSharedUsers.next()) {
                            writer.append(rsSharedUsers.getString("nome")).append(";");
                        }
                    }
                    writer.append("\n");
                }
            }

            System.out.println("CSV file generated successfully at: " + filePath);
            return true;

        } catch (java.io.FileNotFoundException e) {
            System.out.println("File not found or access denied:\n\t" + e);
            return false;
        } catch (java.io.EOFException e) {
            System.out.println("Error accessing the socket:\n\t" + e);
            return false;
        } catch (Exception e) {
            System.out.println("Error generating CSV file:\n\t" + e);
            return false;
        }
    }


    public List<String> viewBalances(String groupName, String requesterEmail) {
        List<String> balances = new ArrayList<>();
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath)) {
            System.out.println("Conexão com a base de dados bem-sucedida.");

            // Buscar
            int groupId = buscarIdGrupo(connection,groupName);
            if(groupId == -1) {
                System.out.println("Grupo não encontrado: " + groupName);
                return balances;
            }
            int userId = buscarIdUtilizador(connection,requesterEmail);
            if (userId == -1) {
                System.out.println("Utilizador não encontrado: " + requesterEmail);
                return balances;
            }

            String userName = buscarNomeUtilizador(connection,requesterEmail);
            if (userName == null) {
                System.out.println("Nome do utilizador não encontrado: " + requesterEmail);
                return balances;
            }

            // Inicializar variáveis
            double totalSpent = 0.0;
            double totalOwed = 0.0;
            double totalToReceive = 0.0;
            Map<String, Double> owesTo = new HashMap<>();
            Map<String, Double> receivesFrom = new HashMap<>();
            Set<Integer> processedExpenses = new HashSet<>();

            // Buscar todas as despesas do grupo
            String findExpensesQuery = "SELECT d.id, d.valor, realizador.id AS realizador_id, realizador.nome AS realizador_nome, " +
                    "associado.id AS associado_id, associado.nome AS associado_nome " +
                    "FROM despesa d " +
                    "JOIN grupo_despesa gd ON d.id = gd.despesa_id " +
                    "JOIN utilizador realizador ON d.utilizador_realizou_id = realizador.id " +
                    "JOIN despesa_utilizador du ON d.id = du.despesa_id " +
                    "JOIN utilizador associado ON du.utilizador_id = associado.id " +
                    "WHERE gd.grupo_id = ?";

            try (PreparedStatement findExpensesStmt = connection.prepareStatement(findExpensesQuery)) {
                findExpensesStmt.setInt(1, groupId);
                ResultSet expensesRs = findExpensesStmt.executeQuery();

                System.out.println("------------------");
                int despesaaid = -1;
                while (expensesRs.next()) {
                    int despesaId = expensesRs.getInt("id");
                    processedExpenses.add(despesaId);

                    int realizadorId = expensesRs.getInt("realizador_id");
                    String realizadorName = expensesRs.getString("realizador_nome");
                    int associadoId = expensesRs.getInt("associado_id");
                    String associadoName = expensesRs.getString("associado_nome");
                    double valor = expensesRs.getDouble("valor");

                    // Contar os associados para dividir o valor
                    int numAssociados = groupSize(connection, despesaId);
                    double share = valor / numAssociados;
                    if (realizadorId == userId) {
                        // O utilizador é o realizador
                        if(despesaaid == -1){
                            totalSpent += valor;

                            if (associadoId != userId) {
                                receivesFrom.put(
                                        associadoName,
                                        receivesFrom.getOrDefault(associadoName, 0.0) + share
                                );
                                totalToReceive += share;
                            }
                            despesaaid = despesaId;
                        }else if (despesaaid == despesaId){
                            if (associadoId != userId) {
                                receivesFrom.put(
                                        associadoName,
                                        receivesFrom.getOrDefault(associadoName, 0.0) + share
                                );
                                totalToReceive += share;
                            }
                        }else if(despesaaid < despesaId){
                            totalSpent += valor;

                            if (associadoId != userId) {
                                receivesFrom.put(
                                        associadoName,
                                        receivesFrom.getOrDefault(associadoName, 0.0) + share
                                );
                                totalToReceive += share;
                            }
                            despesaaid = despesaId;
                        }
                    } else if (associadoId == userId) {
                        // O utilizador é um associado
                        owesTo.put(
                                realizadorName,
                                owesTo.getOrDefault(realizadorName, 0.0) + share
                        );
                        totalOwed += share;
                    }
                }
            }

            // Mapas para pagamentos recebidos e enviados
            Map<String, Double> pagamentosRecebidos = new HashMap<>();
            Map<String, Double> pagamentosEnviados = new HashMap<>();

            // Consulta para buscar pagamentos do grupo
            String findPaymentsQuery = "SELECT p.valor, " +
                    "pagador.nome AS pagador_nome, " +
                    "recebedor.nome AS recebedor_nome " +
                    "FROM pagamento p " +
                    "JOIN utilizador pagador ON p.utilizador_pagou_id = pagador.id " +
                    "JOIN utilizador recebedor ON p.utilizador_recebeu_id = recebedor.id " +
                    "WHERE p.grupo_id = ?";

            try (PreparedStatement findPaymentsStmt = connection.prepareStatement(findPaymentsQuery)) {
                findPaymentsStmt.setInt(1, groupId);
                ResultSet paymentsRs = findPaymentsStmt.executeQuery();

                while (paymentsRs.next()) {
                    double valor = paymentsRs.getDouble("valor");
                    String pagadorNome = paymentsRs.getString("pagador_nome");
                    String recebedorNome = paymentsRs.getString("recebedor_nome");

                    // Se o usuário atual é o recebedor
                    if (recebedorNome.equals(userName)) {
                        pagamentosRecebidos.put(pagadorNome,
                                pagamentosRecebidos.getOrDefault(pagadorNome, 0.0) + valor);

                        // Reduzir o valor que deve receber de cada pessoa
                        if (receivesFrom.containsKey(pagadorNome)) {
                            double valorAReceber = receivesFrom.get(pagadorNome);
                            if (valor >= valorAReceber) {
                                receivesFrom.remove(pagadorNome);
                                totalToReceive -= valorAReceber;
                            } else {
                                receivesFrom.put(pagadorNome, valorAReceber - valor);
                                totalToReceive -= valor;
                            }
                        }
                    }

                    // Se o usuário atual é o pagador
                    if (pagadorNome.equals(userName)) {
                        pagamentosEnviados.put(recebedorNome,
                                pagamentosEnviados.getOrDefault(recebedorNome, 0.0) + valor);

                        // Reduzir o valor que deve pagar a cada pessoa
                        if (owesTo.containsKey(recebedorNome)) {
                            double valorDevido = owesTo.get(recebedorNome);
                            if (valor >= valorDevido) {
                                owesTo.remove(recebedorNome);
                                totalOwed -= valorDevido;
                            } else {
                                owesTo.put(recebedorNome, valorDevido - valor);
                                totalOwed -= valor;
                            }
                        }
                    }
                }
            }

            // Calcular saldos líquidos (pode ser removido, já que atualizamos durante o processamento de pagamentos)
            for (String person : receivesFrom.keySet()) {
                double receives = receivesFrom.getOrDefault(person, 0.0);
                double owes = owesTo.getOrDefault(person, 0.0);

                if (receives > owes) {
                    receivesFrom.put(person, receives - owes);
                    owesTo.remove(person);
                } else if (owes > receives) {
                    owesTo.put(person, owes - receives);
                    receivesFrom.remove(person);
                } else {
                    receivesFrom.remove(person);
                    owesTo.remove(person);
                }
            }

            totalOwed = 0.0;
            for (Map.Entry<String, Double> entry : owesTo.entrySet()) {
                totalOwed = entry.getValue();
            }
            totalToReceive = 0.0;
            for (Map.Entry<String, Double> entry : receivesFrom.entrySet()) {
                totalToReceive = entry.getValue();
            }


            // Construir o saldo
            StringBuilder balanceInfo = new StringBuilder();
            balanceInfo.append("Nome: ").append(userName).append("\n");
            balanceInfo.append("Gasto total: ").append(totalSpent).append("\n");
            if(totalOwed != 0){
                balanceInfo.append("Valor total que deve: ").append(totalOwed).append("\n");
                balanceInfo.append("Valor que deve a cada um dos restantes elementos:\n");
                for (Map.Entry<String, Double> entry : owesTo.entrySet()) {
                    balanceInfo.append("\t").append(entry.getKey()).append(": ").append(entry.getValue()).append("\n");
                }
            }
            if(totalToReceive != 0){
                balanceInfo.append("Valor total que tem a receber: ").append(totalToReceive).append("\n");
                balanceInfo.append("Valor que tem a receber de cada um dos restantes elementos:\n");
                for (Map.Entry<String, Double> entry : receivesFrom.entrySet()) {
                    balanceInfo.append("\t").append(entry.getKey()).append(": ").append(entry.getValue()).append("\n");
                }
            }
            balanceInfo.append("----------------------------------------");

            balances.add(balanceInfo.toString());


        } catch (SQLException e) {
            e.printStackTrace();
        }
        return balances;
    }




    private String buscarNomeUtilizador(Connection connection,String requesterEmail) throws SQLException{
        String query = "SELECT nome FROM utilizador WHERE email = ?";
        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setString(1, requesterEmail);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getString("nome");
            }
        }
        return null;
    }
    private String buscarNomeUtilizadorPorId(Connection connection, int userId) throws SQLException {
        String query = "SELECT nome FROM utilizador WHERE id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getString("nome");
            }
        }
        return null;
    }

    private int buscarIdUtilizador(Connection connection, String requesterEmail) throws SQLException{
        String query = "SELECT id FROM utilizador WHERE email = ?";
        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setString(1, requesterEmail);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt("id");
            }
        }
        return -1;
    }

    private int buscarIdGrupo(Connection connection,String nomeGrupo) throws SQLException {
            String query = "SELECT id FROM grupo WHERE nome = ?";
            try (PreparedStatement stmt = connection.prepareStatement(query)) {
                stmt.setString(1, nomeGrupo);
                ResultSet rs = stmt.executeQuery();
                if (rs.next()) {
                    return rs.getInt("id");
                }
            }
        return -1;
    }
    // Método auxiliar para calcular o número de associados
    private int groupSize(Connection connection, int despesaId) throws SQLException {
        String countQuery = "SELECT COUNT(DISTINCT utilizador_id) AS total FROM despesa_utilizador WHERE despesa_id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(countQuery)) {
            stmt.setInt(1, despesaId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt("total");
            }
        }
        return 1; // Default para evitar erros
    }

    private void removerAssociacaoSeQuitada(int despesaId, int utilizadorId, double valorPago) {
        sqlQueries.clear();
        String sqlRemover = "DELETE FROM despesa_utilizador WHERE despesa_id = ? AND utilizador_id = ?";
        sqlQueries.add(sqlRemover);

        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:" + dbPath)) {
            PreparedStatement stmtRemover = conn.prepareStatement(sqlRemover);
            stmtRemover.setInt(1, despesaId);
            stmtRemover.setInt(2, utilizadorId);

            // Remova associação se o valor foi totalmente pago
            stmtRemover.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public boolean addPayment(String grupo, double valor, String data, String UtilizadorPagou, String UtilizadorRecebeu) {
        sqlQueries.clear();
        int pagadorId=encontrarIdPeloEmail(UtilizadorPagou);
        int receptorId=encontrarIdPeloEmail(UtilizadorRecebeu);
        int grupoId=encontrarIdGrupo(grupo);
        String sqlPagamento = "INSERT INTO pagamento (valor, data, utilizador_pagou_id, utilizador_recebeu_id,grupo_id) VALUES (?, ?, ?, ?, ?)";
        sqlQueries.add(sqlPagamento);

        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:" + dbPath)) {
            PreparedStatement stmt = conn.prepareStatement(sqlPagamento);
            stmt.setDouble(1, valor);
            stmt.setString(2, data);
            stmt.setInt(3, pagadorId);
            stmt.setInt(4, receptorId);
            stmt.setInt(5, grupoId);
            stmt.executeUpdate();

            // Após registrar o pagamento, atualize as dívidas
            //atualizarDividas(pagadorId, receptorId);
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
    private int encontrarIdGrupo(String grupo) {
        String sql = "SELECT id FROM grupo WHERE nome = ?";
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
             PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, grupo);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getInt("id");
            }
        } catch (SQLException e) {
            System.err.println("Erro ao buscar ID pelo e-mail: " + e.getMessage());
        }
        return -1;
    }
    private int encontrarIdPeloEmail(String email) {
        String sql = "SELECT id FROM utilizador WHERE email = ?";
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
             PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, email);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getInt("id");
            }
        } catch (SQLException e) {
            System.err.println("Erro ao buscar ID pelo e-mail: " + e.getMessage());
        }
        return -1;
    }


    public List<String> listGroupPayments(String grupo) {
        List<String> payments = new ArrayList<>();

        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath)) {
            String findGroupQuery = "SELECT id FROM grupo WHERE nome = ?";
            try (PreparedStatement findGroupStmt = connection.prepareStatement(findGroupQuery)) {
                findGroupStmt.setString(1, grupo);
                ResultSet rs = findGroupStmt.executeQuery();
                if (rs.next()) {
                    int grupoId = rs.getInt("id");
                    String findPaymentsQuery = "SELECT p.id, p.valor, p.data, " +
                            "upagou.nome AS pagou_nome, " +
                            "urecebeu.nome AS recebeu_nome " +
                            "FROM pagamento p " +
                            "JOIN utilizador upagou ON p.utilizador_pagou_id = upagou.id " +
                            "JOIN utilizador urecebeu ON p.utilizador_recebeu_id = urecebeu.id " +
                            "WHERE p.grupo_id = ?";
                    try (PreparedStatement findPaymentsStmt = connection.prepareStatement(findPaymentsQuery)) {
                        findPaymentsStmt.setInt(1, grupoId);
                        ResultSet paymentsRs = findPaymentsStmt.executeQuery();
                        while (paymentsRs.next()) {
                            int pagamentoId = paymentsRs.getInt("id");
                            double valor = paymentsRs.getDouble("valor");
                            String data = paymentsRs.getString("data");
                            String pagouNome = paymentsRs.getString("pagou_nome");
                            String recebeuNome = paymentsRs.getString("recebeu_nome");

                            payments.add("---------------------------------\n" +
                                    "ID do Pagamento: " + pagamentoId + "\n" +
                                    "Valor: " + valor + "\n" +
                                    "Data: " + data + "\n" +
                                    "Utilizador que pagou: " + pagouNome + "\n" +
                                    "Utilizador que recebeu: " + recebeuNome + "\n" +
                                    "-------------------------\n");
                        }
                    }
                } else {
                    System.out.println("Grupo não encontrado: " + grupo);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return payments;
    }

    public boolean removePayment(String grupo, String idPagamento) {
        sqlQueries.clear();
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath)) {
            String findGroupQuery = "SELECT id FROM grupo WHERE nome = ?";
            try (PreparedStatement findGroupStmt = connection.prepareStatement(findGroupQuery)) {
                findGroupStmt.setString(1, grupo);
                ResultSet rs = findGroupStmt.executeQuery();
                if (rs.next()) {
                    int grupoId = rs.getInt("id");
                    int pagamentoId = Integer.parseInt(idPagamento); // Converter o ID de String para int

                    // Verificar se o pagamento existe e pertence ao grupo
                    String checkPaymentQuery = "SELECT 1 FROM pagamento WHERE id = ? AND grupo_id = ?";
                    try (PreparedStatement checkPaymentStmt = connection.prepareStatement(checkPaymentQuery)) {
                        checkPaymentStmt.setInt(1, pagamentoId);
                        checkPaymentStmt.setInt(2, grupoId);
                        ResultSet paymentRs = checkPaymentStmt.executeQuery();

                        if (paymentRs.next()) {
                            // Remove o pagamento da tabela pagamento
                            String removePaymentQuery = "DELETE FROM pagamento WHERE id = ? AND grupo_id = ?";
                            sqlQueries.add(removePaymentQuery);
                            try (PreparedStatement removePaymentStmt = connection.prepareStatement(removePaymentQuery)) {
                                removePaymentStmt.setInt(1, pagamentoId);
                                removePaymentStmt.setInt(2, grupoId);
                                removePaymentStmt.executeUpdate();
                                return true;
                            }
                        } else {
                            System.out.println("Pagamento não encontrado no grupo: " + idPagamento);
                            return false;
                        }
                    }
                } else {
                    System.out.println("Grupo não encontrado: " + grupo);
                    return false;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        } catch (NumberFormatException e) {
            System.out.println("ID do pagamento inválido: " + idPagamento);
            return false;
        }
    }

    public boolean editExpense(String idDespesa, String descricao, Double valor, String data, String emailUtilizadorRealizou) {
        sqlQueries.clear();
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
             Statement statement = connection.createStatement()) {

            StringBuilder queryBuilder = new StringBuilder();
            queryBuilder.append("UPDATE despesa SET ");

            boolean hasUpdates = false;

            // Adiciona os campos a serem atualizados somente se os valores não forem nulos
            if (descricao != null) {
                queryBuilder.append("descricao = '").append(descricao).append("'");
                hasUpdates = true;
            }

            if (valor != null) {
                if (hasUpdates) queryBuilder.append(", ");
                queryBuilder.append("valor = ").append(valor);
                hasUpdates = true;
            }

            if (data != null) {
                if (hasUpdates) queryBuilder.append(", ");
                queryBuilder.append("data = '").append(data).append("'");
                hasUpdates = true;
            }

            if (emailUtilizadorRealizou != null) {
                // Encontra o ID do utilizador pelo e-mail
                int utilizadorId = encontrarIdPeloEmail(emailUtilizadorRealizou);
                if (utilizadorId != -1) {
                    if (hasUpdates) queryBuilder.append(", ");
                    queryBuilder.append("utilizador_realizou_id = ").append(utilizadorId);
                    hasUpdates = true;
                } else {
                    System.err.println("Erro: Não foi possível encontrar o ID para o e-mail fornecido.");
                    return false;
                }
            }

            // Verifica se há alterações a serem feitas
            if (!hasUpdates) {
                return true; // Nenhuma alteração necessária
            }

            queryBuilder.append(" WHERE id = ").append(idDespesa);

            String updateQuery = queryBuilder.toString();
            sqlQueries.add(updateQuery);

            int rowsAffected = statement.executeUpdate(updateQuery);
            return rowsAffected > 0;

        } catch (SQLException e) {
            System.out.println("Erro ao atualizar despesa: " + e.getMessage());
            return false;
        }
    }
}



