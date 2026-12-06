package sn.isi.biblio.ui;

import java.util.List;
import java.util.Scanner;

/** Lecture clavier et affichage : tout ce qui touche à System.in / System.out est ici. */
public class Console {

    private static final int MAX_CELL = 38;

    private final Scanner in = new Scanner(System.in);

    // ---------- affichage ----------

    public void println(String text) {
        System.out.println(text);
    }

    public void title(String text) {
        System.out.println("\n=== " + text + " ===");
    }

    public void success(String message) {
        System.out.println("\n[OK] " + message);
    }

    public void error(String message) {
        System.out.println("\n[Erreur] " + message);
    }

    /** Affiche un tableau aux colonnes alignées. */
    public void table(List<String> headers, List<List<String>> rows) {
        if (rows.isEmpty()) {
            System.out.println("(aucun résultat)");
            return;
        }
        int[] widths = new int[headers.size()];
        for (int i = 0; i < widths.length; i++) {
            widths[i] = headers.get(i).length();
            for (List<String> row : rows) {
                widths[i] = Math.max(widths[i], cut(row.get(i)).length());
            }
        }
        printRow(headers, widths);
        StringBuilder line = new StringBuilder();
        for (int w : widths) {
            line.append("-".repeat(w)).append("-+-");
        }
        System.out.println(line.substring(0, line.length() - 3));
        for (List<String> row : rows) {
            printRow(row, widths);
        }
    }

    private void printRow(List<String> cells, int[] widths) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < widths.length; i++) {
            sb.append(String.format("%-" + widths[i] + "s", cut(cells.get(i))));
            if (i < widths.length - 1) {
                sb.append(" | ");
            }
        }
        System.out.println(sb);
    }

    private String cut(String value) {
        String v = value == null ? "" : value;
        return v.length() > MAX_CELL ? v.substring(0, MAX_CELL - 1) + "…" : v;
    }

    // ---------- saisie ----------

    public String readLine(String prompt) {
        System.out.print(prompt + " : ");
        if (!in.hasNextLine()) {
            throw new ConsoleClosedException();
        }
        return in.nextLine().trim();
    }

    /** Redemande tant que la saisie est vide. */
    public String readRequired(String prompt) {
        while (true) {
            String value = readLine(prompt);
            if (!value.isEmpty()) {
                return value;
            }
            System.out.println("Cette valeur est obligatoire.");
        }
    }

    /** Saisie facultative : renvoie null si l'utilisateur appuie sur Entrée. */
    public String readOptional(String prompt) {
        String value = readLine(prompt + " (facultatif)");
        return value.isEmpty() ? null : value;
    }

    /** Modification : Entrée garde la valeur actuelle. */
    public String readWithDefault(String prompt, String current) {
        String value = readLine(prompt + " [" + (current == null ? "" : current) + "]");
        return value.isEmpty() ? current : value;
    }

    public int readInt(String prompt) {
        while (true) {
            String value = readRequired(prompt);
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException e) {
                System.out.println("Veuillez saisir un nombre entier.");
            }
        }
    }

    public Integer readOptionalInt(String prompt) {
        while (true) {
            String value = readLine(prompt + " (facultatif)");
            if (value.isEmpty()) {
                return null;
            }
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException e) {
                System.out.println("Veuillez saisir un nombre entier ou laisser vide.");
            }
        }
    }

    /** Modification d'un entier : Entrée garde la valeur, « - » l'efface. */
    public Integer readIntWithDefault(String prompt, Integer current) {
        while (true) {
            String value = readLine(prompt + " [" + (current == null ? "" : current) + "] (« - » pour effacer)");
            if (value.isEmpty()) {
                return current;
            }
            if (value.equals("-")) {
                return null;
            }
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException e) {
                System.out.println("Veuillez saisir un nombre entier.");
            }
        }
    }

    public boolean confirm(String question) {
        while (true) {
            String value = readLine(question + " (o/n)").toLowerCase();
            if (value.equals("o") || value.equals("oui")) {
                return true;
            }
            if (value.equals("n") || value.equals("non")) {
                return false;
            }
        }
    }
}
