package passwordmanager.cli;

import java.io.Console;
import java.io.EOFException;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class ConsoleInput {
    private final Console console = System.console();
    private final Scanner scanner = console == null
            ? new Scanner(System.in, StandardCharsets.UTF_8) : null;

    public String readLine(String prompt) throws EOFException {
        String line;
        if (console != null) {
            line = console.readLine("%s", prompt);
        } else {
            System.out.print(prompt);
            line = scanner.hasNextLine() ? scanner.nextLine() : null;
        }

        if (line == null) {
            throw new EOFException();
        }
        return line;
    }

    public char[] readPassword(String prompt) throws EOFException {
        if (console == null) {
            return readLine(prompt).toCharArray();
        }

        char[] password = console.readPassword("%s", prompt);
        if (password == null) {
            throw new EOFException();
        }
        return password;
    }
}