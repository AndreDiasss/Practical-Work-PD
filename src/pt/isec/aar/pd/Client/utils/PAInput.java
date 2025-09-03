package pt.isec.aar.pd.Client.utils;

import java.util.Scanner;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public final class PAInput {
    private PAInput() {}

    private static Scanner sc;

    static {
        resetScanner();
    }

    public static void resetScanner() {
        sc = new Scanner(System.in);
    }

    public static String readString(String title,boolean onlyOneWord) {
        String value;
        do {
            if (title != null)
                System.out.print(title);
            else
                System.out.print("> ");
            value = sc.nextLine().trim();
        } while (value.isBlank());
        if (onlyOneWord) {
            Scanner auxsc = new Scanner(value);
            value = auxsc.next();
        }
        return value;
    }

    //Adicionado overload À funcção readString para aceitar input vazio, conforme a terceira variável
    public static String readString(String title,boolean onlyOneWord,boolean blankString) {
        String value;
        do {
            if (title != null)
                System.out.print(title);
            else
                System.out.print("> ");
            value = sc.nextLine().trim();
        } while (value.isBlank() && !blankString);
        if (onlyOneWord) {
            Scanner auxsc = new Scanner(value);
            value = auxsc.next();
        }
        return value;
    }

    public static Integer chooseOption(String title, String ... options) {
        String value;
        Scanner scanner;

        int option = -1;

        if (title != null)
            System.out.println(System.lineSeparator()+title);
        System.out.println();
        for(int i = 0; i < options.length; i++) {
            System.out.printf("%3d - %s\n",i+1,options[i]);
        }
        System.out.print("\nOption: ");

        value = sc.nextLine();
        scanner = new Scanner(value);

        if (scanner.hasNextInt())
            option = scanner.nextInt();

        return option;
    }

    public static Long readLong(String title) {
        while (true) {
            if (title != null)
                System.out.print(title);
            else
                System.out.print("> ");
            if (sc.hasNextLong()) {
                long longValue = sc.nextLong();
                sc.nextLine();
                return longValue;
            } else
                sc.nextLine();
        }
    }

    public static String readLong(String title,boolean blankString) {
        String value;
        Scanner scanner;

        while (true){

            if (title != null)
                System.out.print(title);
            else
                System.out.print("> ");

            value = sc.nextLine();
            scanner = new Scanner(value);

            if (scanner.hasNextLong()) {
                long longValue = scanner.nextLong();
                return Long.toString(longValue);
            } else if(value.trim().isBlank() && blankString)
                return "";
        }
    }

    public static Double readDouble(String title) {
        while (true) {
            if (title != null)
                System.out.print(title);
            else
                System.out.print("> ");
            if (sc.hasNextDouble()) {
                double doubleValue = sc.nextDouble();
                sc.nextLine();
                return doubleValue;
            } else
                sc.nextLine();
        }
    }

    public static String readDouble(String title,boolean blankString) {

        String value;
        Scanner scanner;

        while (true){

            if (title != null)
                System.out.print(title);
            else
                System.out.print("> ");

            value = sc.nextLine();
            scanner = new Scanner(value);

            if (scanner.hasNextDouble()) {
                double doubleValue = scanner.nextDouble();
                return Double.toString(doubleValue);
            } else if(value.trim().isBlank() && blankString)
                return "";
        }
    }
    public static int readInt(String title, int min, int max) {
        int value;
        while (true) {
            if (title != null)
                System.out.print(title);
            else
                System.out.print("> ");

            if (sc.hasNextInt()) {
                value = sc.nextInt();
                sc.nextLine(); // Limpar o buffer
                if (value >= min && value <= max) {
                    return value;
                } else {
                    System.out.println("Por favor, insira um número entre " + min + " e " + max + ".");
                }
            } else {
                sc.nextLine();
                System.out.println("Entrada inválida. Por favor, insira um número inteiro.");
            }
        }
    }
    public static String readDate(String title) {
        while (true) {
            if (title != null)
                System.out.print(title);
            else
                System.out.print("> ");

            String dateStr = sc.nextLine().trim();

            // Verifica se a data está no formato correto (dd-mm-yyyy)
            if (dateStr.matches("\\d{2}-\\d{2}-\\d{4}")) {
                try {
                    // Configura o formatador para o padrão dd-mm-yyyy
                    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy");

                    // Tenta fazer o parse da data para validar
                    LocalDate date = LocalDate.parse(dateStr, formatter);

                    // Verifica se a data não é futura
                    if (date.isAfter(LocalDate.now())) {
                        System.out.println("Erro: A data não pode ser futura.");
                        continue;
                    }

                    // Se chegou aqui, a data é válida
                    return dateStr;

                } catch (DateTimeParseException e) {
                    System.out.println("Data inválida. Por favor, insira uma data válida no formato dd-mm-yyyy");
                }
            } else {
                System.out.println("Formato inválido. Use o formato dd-mm-yyyy (ex: 17-03-2024)");
            }
        }
    }
}
