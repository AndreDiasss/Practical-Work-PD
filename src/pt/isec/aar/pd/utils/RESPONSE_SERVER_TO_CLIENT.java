// RESPONSE_SERVER_TO_CLIENT.java
package pt.isec.aar.pd.utils;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import java.io.Serializable;
import java.util.ArrayList;

public class  RESPONSE_SERVER_TO_CLIENT implements Serializable {
    public static final long serialVersionUID = 1L;

    public String response; // Texto da resposta
    public boolean resultado; // Resultado da operação
    public ArrayList<String> clientData; // Dados adicionais enviados pelo servidor
    public int msgCode; // Código da mensagem (diferencia notificações e respostas)

    public RESPONSE_SERVER_TO_CLIENT() {
        this.clientData = new ArrayList<>();
    }
}
