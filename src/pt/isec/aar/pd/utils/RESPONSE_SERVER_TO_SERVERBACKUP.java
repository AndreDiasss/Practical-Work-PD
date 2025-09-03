package pt.isec.aar.pd.utils;

import java.io.Serializable;

public class RESPONSE_SERVER_TO_SERVERBACKUP implements Serializable {
    public boolean resultado;
    public String response;
    public int dbVersion;
    public byte[] dataBaseCopia;
}
