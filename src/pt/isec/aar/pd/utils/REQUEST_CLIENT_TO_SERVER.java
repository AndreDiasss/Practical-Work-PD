package pt.isec.aar.pd.utils;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class REQUEST_CLIENT_TO_SERVER implements Serializable {
    public static final long serialVersionUID = 1L;
    public int msgCode;
    public String name;
    public String email;
    public String password;
    public String phoneNumber;

    public String novoEmail;


    public String nomeGrupoAtual;
    public String nomeGrupoNovo;
    public String caminho;
    public String grupo;
    public String NomeDespesa;
    public Double valorDespesa;
    public String dataDespesa;
    public List<String> clientData;

    public String membroDespesa;

    public Double valorPagamento;
    public String dataPagamento;

    public String UtilizadorPagou;
    public String UtilizadorRecebeu;

    public String idPagamento;
    public String idDespesa;


}