package pt.isec.aar.pd.utils;

public class REQUESTS {

    // ENVIO CLIENTE PARA SERVIDOR [GERAL]
    public final static int CLIENT_REQUEST_LOGOUT = 10;
    public final static int CLIENT_REQUEST_LOGIN = 11;
    public final static int CLIENT_REQUEST_REGISTER = 12;



    // Criente
    public final static int CLIENT_REQUEST_EDIT_DATA = 13;
    public final static int CLIENT_REQUEST_CREATE_GROUP = 14;
    public final static int CLIENT_REQUEST_LIST_USER_GROUPS = 15;
    public final static int CLIENT_REQUEST_INVITE_USER = 16;
    public final static int CLIENT_REQUEST_LIST_PENDING_INVITES = 17;
    public final static int CLIENT_REQUEST_UPDATE_GROUP = 18;
    public final static int CLIENT_REQUEST_ACCEPT_INVITE = 19;
    public final static int CLIENT_REQUEST_REJECT_INVITE = 20;

    public final static  int CLIENT_REQUEST_ADD_EXPENSE = 21;
    public final static  int CLIENT_REQUEST_REMOVE_EXPENSE = 22;
    public static final int CLIENT_REQUEST_LIST_GROUP_EXPENSIVES = 23;
    public static final int CLIENT_REQUEST_LEAVE_GROUP = 24;

    public static final int CLIENT_REQUEST_LIST_GROUP_MEMBERS = 25;

    public final static int CLIENT_REQUEST_GENERATE_REPORT = 28;

    public static final int CLIENT_REQUEST_LIST_USER_EXPENSES = 29;
    public static final int CLIENT_REQUEST_VIEW_BALANCES = 30;

    public static final int CLIENT_REQUEST_ADD_PAYMENT = 32;

    public static final int CLIENT_REQUEST_LIST_USER_PAYMENTS = 33;

    public final static  int CLIENT_REQUEST_REMOVE_PAYMENT = 35;

    public final static  int CLIENT_REQUEST_EDIT_EXPENSE = 38;

    public final static  int CLIENT_REQUEST_EDIT_EXPENSE_MEMBERS = 41;

    public final static  int CLIENT_REQUEST_DELETE_GROUP = 43;

    public static final int SERVER_REQUEST_SEND_DB = 44;
    public static final int SERVER_NOTIFICATION = 49;

}
