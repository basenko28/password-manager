package passwordmanager;

public class PasswordEntry {
    private final String label;
    private final String service;
    private final String login;
    private final String password;

    public PasswordEntry(String label, String service, String login, String password) {
        this.label = label;
        this.service = service;
        this.login = login;
        this.password = password;
    }

    public String getLabel() {
        return label;
    }

    public String getService() {
        return service;
    }

    public String getLogin() {
        return login;
    }

    public String getPassword() {
        return password;
    }
}