package db;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public interface UserRepository {
    Connection getConnection() throws SQLException;
    void initializeDatabase();
    boolean register(String login, String password);
    boolean checkLogin(String login, String password);
    String getNickname(String login);
    void setSaveLogin(String login, boolean enabled);
    boolean isSaveLoginEnabled(String login);
    boolean checkPassword(String login, String password);
    void updatePassword(String login, String newPassword);
    String getRegistrationDate(String login);
    String getLastLoginDate(String login);
    void updateLastLoginDate(String login);
    String getAutoLoginUser();
    void setTheme(String login, String themeName);
    String getTheme(String login);
    boolean userExists(String login);
    List<String> getUnlockedPrefixes(String login);
    void unlockPrefix(String login, String prefix);
    String getActivePrefix(String login);
    void setActivePrefix(String login, String prefix);
    void setCloseToTray(String login, boolean enabled);
    boolean isCloseToTrayEnabled(String login);
}