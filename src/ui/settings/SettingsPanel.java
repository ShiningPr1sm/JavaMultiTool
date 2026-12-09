package ui.settings;

import service.AchievementService;
import service.Services;
import service.SystemInfoService;
import service.UpdateApplier;
import db.DatabaseProvider;
import ui.AuthFrame;
import ui.MainFrame;
import ui.StyledDialog;
import ui.UIStyle;
import util.AppLogger;
import util.ConfigManager;
import util.I18n;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Properties;
import java.util.function.Supplier;

public class SettingsPanel extends JPanel {

    private final db.UserRepository userRepo = DatabaseProvider.getUserRepository();
    private final String login;
    private final AchievementService achievementService;
    private final Services services;

    /** Translated at class-load (Launcher applies language before UI). */
    private static final String LOADING_LABEL = I18n.t("status.loading");
    private static final int ROW_INSET = 4;
    private static final String AUTHOR_SITE = "https://shiningpr1sm.dev";
    private static final String GITHUB_URL = AppLogger.ISSUES_URL.replace("/issues", "");
    private static final String CONTACT_URL = "mailto:info@shiningpr1sm.dev";
    private final JLabel appUptimeLabel = new JLabel(I18n.t("settings.appUptime", LOADING_LABEL));
    private final JLabel sysUptimeLabel = new JLabel(I18n.t("settings.sysUptime", LOADING_LABEL));
    private final Timer uptimeTimer;

    public SettingsPanel(MainFrame mainFrame, String login, AchievementService achievementService, SystemInfoService systemInfoService, Services services) {
        this.login = login;
        this.achievementService = achievementService;
        this.services = services;
        systemInfoService.prepare();

        setLayout(new BorderLayout(0, 10));
        setBackground(UIStyle.BG_COLOR);

        UIStyle.makeFocusable(this);

        setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));

        JPanel userInfoPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        userInfoPanel.setBackground(UIStyle.BG_COLOR);
        userInfoPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        userInfoPanel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));

        JLabel nicknameLabel = new JLabel(I18n.t("settings.nickname"));
        nicknameLabel.setForeground(Color.WHITE);

        JTextField nicknameField = new JTextField(userRepo.getNickname(login));
        UIStyle.styleTextField(nicknameField);

        JButton saveNicknameBtn = new JButton(I18n.t("settings.saveChanges"));
        saveNicknameBtn.addActionListener(e -> updateNickname(mainFrame, login, nicknameField.getText()));
        UIStyle.styleButton(saveNicknameBtn);

        JButton changePasswordBtn = new JButton(I18n.t("settings.changePassword"));
        changePasswordBtn.addActionListener(e -> openChangePasswordDialog(login));
        UIStyle.styleButton(changePasswordBtn);

        JComboBox<String> languageBox = new JComboBox<>(I18n.displayNames());
        UIStyle.styleComboBox(languageBox);
        languageBox.setSelectedItem(I18n.displayName(I18n.currentLanguage()));
        languageBox.addActionListener(e -> {
            String selected = (String) languageBox.getSelectedItem();
            String code = I18n.codeOf(selected);
            ConfigManager.saveProperty("language", code);
            I18n.setLanguage(code);
            AppLogger.admin("Settings: language changed to " + code);
            java.awt.Window parent = SwingUtilities.getWindowAncestor(this);

            achievementService.complete(login, "polyglot");

            if (StyledDialog.confirmYesNo(parent,
                    I18n.t("settings.language.restartPrompt", I18n.displayName(code)),
                    I18n.t("settings.language.restartTitle"))) {
                if (!UpdateApplier.relaunchApp()) {
                    StyledDialog.show(parent, I18n.t("settings.appliedManual"));
                    System.exit(0);
                }
            }
        });

        nicknameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        nicknameLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        nicknameField.setAlignmentX(Component.LEFT_ALIGNMENT);
        saveNicknameBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        changePasswordBtn.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel nicknameBox = new JPanel();
        nicknameBox.setLayout(new BoxLayout(nicknameBox, BoxLayout.Y_AXIS));
        nicknameBox.setBackground(UIStyle.BG_COLOR);
        nicknameBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        nicknameBox.add(Box.createVerticalStrut(4));
        nicknameBox.add(nicknameLabel);
        nicknameBox.add(Box.createVerticalStrut(4));
        nicknameBox.add(nicknameField);
        nicknameBox.add(Box.createVerticalStrut(4));

        JPanel btnRow = new JPanel(new GridLayout(2, 1, 0, 4));
        btnRow.setBackground(UIStyle.BG_COLOR);
        int commonWidth = Math.max(nicknameField.getPreferredSize().width,
                Math.max(saveNicknameBtn.getPreferredSize().width, changePasswordBtn.getPreferredSize().width));

        nicknameField.setPreferredSize(new Dimension(commonWidth, nicknameField.getPreferredSize().height));
        nicknameField.setMaximumSize(new Dimension(commonWidth, nicknameField.getPreferredSize().height));

        btnRow.setMaximumSize(new Dimension(commonWidth, 80));
        btnRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        saveNicknameBtn.setPreferredSize(new Dimension(commonWidth, saveNicknameBtn.getPreferredSize().height));
        changePasswordBtn.setPreferredSize(new Dimension(commonWidth, changePasswordBtn.getPreferredSize().height));
        btnRow.add(saveNicknameBtn);
        btnRow.add(changePasswordBtn);

        nicknameBox.add(btnRow);
        nicknameBox.add(Box.createVerticalStrut(4));

        languageBox.setPreferredSize(new Dimension(commonWidth, languageBox.getPreferredSize().height));
        languageBox.setMaximumSize(new Dimension(commonWidth, languageBox.getPreferredSize().height));
        languageBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        nicknameBox.add(Box.createVerticalStrut(4));
        nicknameBox.add(languageBox);

        userInfoPanel.add(nicknameBox);

        JLabel publicIpLabel = toggleLabel(I18n.t("settings.ipPublic") + " ***.***.***.***",
                I18n.t("settings.ipPublic") + " ",
                systemInfoService::getCachedPublicIP);

        JLabel localIpLabel = dataLabel(I18n.t("settings.ipLocal") + " " + valueOrLoading(systemInfoService.getCachedLocalIP()));

        JLabel macLabel = dataLabel(I18n.t("settings.mac") + " " + valueOrLoading(systemInfoService.getCachedMac()));

        JLabel gatewayLabel = toggleLabel(I18n.t("settings.gateway") + " ***.***.***.***",
                I18n.t("settings.gateway") + " ",
                systemInfoService::getCachedGatewayIp);

        JLabel dnsLabel = toggleLabel(I18n.t("settings.dns") + " ***.***.***.***",
                I18n.t("settings.dns") + " ",
                systemInfoService::getCachedDnsServers);

        JLabel regDateLabel = dataLabel(I18n.t("settings.registered") + " " + reformatDate(userRepo.getRegistrationDate(login)));

        JLabel lastLoginLabel = dataLabel(I18n.t("settings.lastLogin") + " " + reformatDate(userRepo.getLastLoginDate(login)));

        styleDataLabel(appUptimeLabel);

        styleDataLabel(sysUptimeLabel);

        JButton logoutBtn = new JButton(I18n.t("settings.logout"));
        logoutBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        logoutBtn.addActionListener(e -> logout());
        UIStyle.styleButton(logoutBtn);
        logoutBtn.setForeground(UIStyle.DEL_BUTTON_COLOR);

        JButton infoBtn = new JButton(I18n.t("settings.info.button"));
        UIStyle.styleButton(infoBtn);
        infoBtn.addActionListener(e -> openInfoDialog((Frame) SwingUtilities.getWindowAncestor(this)));

        JPanel infoPanel = new JPanel();
        infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));
        infoPanel.setBackground(UIStyle.BG_COLOR);
        infoPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        infoPanel.add(Box.createVerticalStrut(5));
        infoPanel.add(publicIpLabel);
        infoPanel.add(Box.createVerticalStrut(5));
        infoPanel.add(localIpLabel);
        infoPanel.add(Box.createVerticalStrut(5));
        infoPanel.add(macLabel);
        infoPanel.add(Box.createVerticalStrut(5));
        infoPanel.add(gatewayLabel);
        infoPanel.add(Box.createVerticalStrut(5));
        infoPanel.add(dnsLabel);
        infoPanel.add(Box.createVerticalStrut(5));
        infoPanel.add(regDateLabel);
        infoPanel.add(Box.createVerticalStrut(5));
        infoPanel.add(lastLoginLabel);
        infoPanel.add(Box.createVerticalStrut(5));
        infoPanel.add(appUptimeLabel);
        infoPanel.add(Box.createVerticalStrut(5));
        infoPanel.add(sysUptimeLabel);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(UIStyle.BG_COLOR);
        content.add(userInfoPanel);
        content.add(infoPanel);

        JScrollPane scrollPane = new JScrollPane(content);
        scrollPane.setBorder(null);
        scrollPane.getViewport().setBackground(UIStyle.BG_COLOR);
        UIStyle.styleScrollBar(scrollPane);

        JButton advancedBtn = new JButton(I18n.t("settings.advanced"));
        UIStyle.styleButton(advancedBtn);
        advancedBtn.addActionListener(e ->
                new AdvancedSettingsDialog((Frame) SwingUtilities.getWindowAncestor(this), login).setVisible(true));

        JPanel advancedRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        advancedRow.setBackground(UIStyle.BG_COLOR);
        advancedRow.add(advancedBtn);

        JPanel logoutRow = new JPanel(new BorderLayout());
        logoutRow.setBackground(UIStyle.BG_COLOR);
        logoutRow.add(logoutBtn, BorderLayout.WEST);
        logoutRow.add(infoBtn, BorderLayout.EAST);

        JPanel bottomBar = new JPanel(new GridLayout(2, 1, 0, 6));
        bottomBar.setBackground(UIStyle.BG_COLOR);
        bottomBar.add(advancedRow);
        bottomBar.add(logoutRow);

        add(scrollPane, BorderLayout.CENTER);
        add(bottomBar, BorderLayout.SOUTH);

        uptimeTimer = new Timer(1000, e -> {
            appUptimeLabel.setText(I18n.t("settings.appUptime", systemInfoService.getAppUptime()));
            sysUptimeLabel.setText(I18n.t("settings.sysUptime", systemInfoService.getSystemUptime()));
        });
        uptimeTimer.start();
    }

    private void openInfoDialog(Frame parent) {
        JDialog dialog = new JDialog(parent, I18n.t("settings.info.title"), Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        dialog.setBackground(UIStyle.BG_COLOR);

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(UIStyle.SIDE_BOX);
        panel.setBorder(BorderFactory.createLineBorder(UIStyle.BORDER_COLOR, 1));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UIStyle.HEADER_COLOR);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UIStyle.BORDER_COLOR),
                BorderFactory.createEmptyBorder(16, 24, 16, 24)));

        JLabel titleLabel = new JLabel("<html><div style='font-size: 18px; font-weight: bold;'>"
                + htmlText(I18n.t("settings.info.title")) + "</div></html>");
        titleLabel.setForeground(UIStyle.ACCENT_COLOR);
        header.add(titleLabel, BorderLayout.CENTER);

        JPanel body = new JPanel(new BorderLayout(0, 20));
        body.setBackground(UIStyle.SIDE_BOX);
        body.setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);
        content.setAlignmentX(Component.LEFT_ALIGNMENT);

        content.add(infoHeading(I18n.t("settings.info.version", appVersion())));
        content.add(Box.createVerticalStrut(12));
        content.add(infoHeading(I18n.t("settings.info.author")));
        content.add(Box.createVerticalStrut(8));
        content.add(infoText(I18n.t("settings.info.free")));
        content.add(Box.createVerticalStrut(6));
        content.add(infoText(I18n.t("settings.info.privacy")));
        content.add(Box.createVerticalStrut(6));
        content.add(infoText(I18n.t("settings.info.opensource")));
        content.add(Box.createVerticalStrut(14));
        content.add(infoLink(dialog, I18n.t("settings.info.site"), AUTHOR_SITE));
        content.add(Box.createVerticalStrut(4));
        content.add(infoLink(dialog, I18n.t("settings.info.github"), GITHUB_URL));
        content.add(Box.createVerticalStrut(4));
        content.add(infoLink(dialog, I18n.t("settings.info.contact"), CONTACT_URL));

        JButton closeBtn = new JButton(I18n.t("settings.info.close"));
        UIStyle.styleButton(closeBtn);
        closeBtn.setPreferredSize(new Dimension(100, 35));
        closeBtn.addActionListener(e -> dialog.dispose());

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        btnPanel.setOpaque(false);
        btnPanel.add(closeBtn);
        dialog.getRootPane().setDefaultButton(closeBtn);

        body.add(content, BorderLayout.CENTER);
        body.add(btnPanel, BorderLayout.SOUTH);
        panel.add(header, BorderLayout.NORTH);
        panel.add(body, BorderLayout.CENTER);
        dialog.setContentPane(panel);
        dialog.pack();
        Dimension size = dialog.getSize();
        size.width = Math.max(size.width, 480);
        dialog.setSize(size);
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }

    private static JLabel infoHeading(String text) {
        JLabel label = new JLabel("<html><b>" + htmlText(text) + "</b></html>");
        label.setForeground(UIStyle.ACCENT_COLOR);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private static JLabel infoText(String text) {
        JLabel label = new JLabel("<html><div style='width: 400px;'>" + htmlText(text) + "</div></html>");
        label.setForeground(UIStyle.TEXT_COLOR);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private static JButton infoLink(Window parent, String text, String url) {
        JButton btn = new JButton(text);
        UIStyle.styleButton(btn);
        btn.setForeground(UIStyle.ACCENT_COLOR);
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.addActionListener(e -> openLink(parent, url));
        return btn;
    }

    private static void openLink(Window parent, String url) {
        try {
            Desktop.getDesktop().browse(new URI(url));
        } catch (Exception e) {
            AppLogger.error("Settings: failed to open " + url + " - " + e.getMessage());
            StyledDialog.show(parent, I18n.t("settings.info.browserError"), I18n.t("settings.info.title"));
        }
    }

    private static String htmlText(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String appVersion() {
        try (InputStream in = SettingsPanel.class.getResourceAsStream("/META-INF/MANIFEST.MF")) {
            if (in == null) return "dev";
            Properties props = new Properties();
            props.load(in);
            String version = props.getProperty("Implementation-Version");
            return version != null && !version.isBlank() ? version.trim() : "dev";
        } catch (IOException e) {
            return "dev";
        }
    }

    private static String valueOrLoading(String value) {
        return value != null ? value : LOADING_LABEL;
    }

    private static JLabel dataLabel(String text) {
        JLabel label = new JLabel(text);
        styleDataLabel(label);
        return label;
    }

    private static void styleDataLabel(JLabel label) {
        label.setForeground(Color.LIGHT_GRAY);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setBorder(BorderFactory.createEmptyBorder(0, ROW_INSET, 0, 0));
    }

    private JLabel toggleLabel(String maskedText, String prefix, Supplier<String> valueSupplier) {
        JLabel label = dataLabel(maskedText);
        label.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        label.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (label.getText().contains("***")) {
                    label.setText(prefix + valueOrLoading(valueSupplier.get()));
                } else {
                    label.setText(maskedText);
                }
            }
        });
        return label;
    }

    @Override
    public void removeNotify() {
        super.removeNotify();
        if (uptimeTimer != null) {
            uptimeTimer.stop();
        }
    }

    private void updateNickname(MainFrame mainFrame, String login, String nickname) {
        if (!nickname.isEmpty()) {
            try (Connection conn = userRepo.getConnection();
                PreparedStatement stmt = conn.prepareStatement("UPDATE users SET nickname = ? WHERE login = ?")) {
                stmt.setString(1, nickname);
                stmt.setString(2, login);
                stmt.executeUpdate();
                StyledDialog.show(SwingUtilities.getWindowAncestor(this), I18n.t("settings.nicUpdated"), I18n.t("common.success"));
                AppLogger.admin("Settings: nickname changed to '" + nickname + "' for " + login);
                achievementService.complete(login, "change_nickname");
                mainFrame.updateNickName(userRepo.getNickname(login));
            } catch (Exception ex) {
                AppLogger.error("Settings: failed to update nickname - " + ex.getMessage());
                StyledDialog.show(SwingUtilities.getWindowAncestor(this), I18n.t("settings.nicFailed"));
            }
        }
    }

    private void openChangePasswordDialog(String login) {
        JPasswordField currentPassword = new JPasswordField();
        JPasswordField newPassword = new JPasswordField();
        JPasswordField confirmPassword = new JPasswordField();

        UIStyle.styleTextField(currentPassword);
        UIStyle.styleTextField(newPassword);
        UIStyle.styleTextField(confirmPassword);

        JPanel panel = new JPanel(new GridLayout(0, 1, 0, 6));
        panel.setBackground(UIStyle.SIDE_BOX);
        JLabel curLabel = new JLabel(I18n.t("settings.curPassword"));
        curLabel.setForeground(UIStyle.TEXT_COLOR);
        JLabel newLabel = new JLabel(I18n.t("settings.newPassword"));
        newLabel.setForeground(UIStyle.TEXT_COLOR);
        JLabel confLabel = new JLabel(I18n.t("settings.confirmPassword"));
        confLabel.setForeground(UIStyle.TEXT_COLOR);

        panel.add(curLabel);
        panel.add(currentPassword);
        panel.add(newLabel);
        panel.add(newPassword);
        panel.add(confLabel);
        panel.add(confirmPassword);

        boolean confirmed = StyledDialog.confirm(SwingUtilities.getWindowAncestor(this), panel, I18n.t("settings.changePassword"));
        if (confirmed) {
            String current = new String(currentPassword.getPassword());
            String newPass = new String(newPassword.getPassword());
            String confirmPass = new String(confirmPassword.getPassword());

            if (!newPass.equals(confirmPass)) {
                AppLogger.info("Settings: password change rejected - passwords do not match");
                StyledDialog.show(SwingUtilities.getWindowAncestor(this), I18n.t("settings.pwMismatch"));
                return;
            }

            if (!userRepo.checkPassword(login, current)) {
                AppLogger.info("Settings: password change rejected - incorrect current password");
                StyledDialog.show(SwingUtilities.getWindowAncestor(this), I18n.t("settings.pwIncorrect"));
                return;
            }

            userRepo.updatePassword(login, newPass);
            StyledDialog.show(SwingUtilities.getWindowAncestor(this), I18n.t("settings.pwChanged"), I18n.t("common.success"));
            AppLogger.admin("Settings: password changed for " + login);
        }
    }

    private void logout() {
        AppLogger.admin("Settings: logout clicked for " + login);
        SwingUtilities.invokeLater(() -> {
            JFrame frame = (JFrame) SwingUtilities.getWindowAncestor(this);
            frame.dispose();
            new AuthFrame(services);
        });
    }

    private static String reformatDate(String dateStr) {
        if (dateStr == null || dateStr.equals("Unknown")) return dateStr;
        try {
            LocalDateTime dt = LocalDateTime.parse(dateStr, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            return dt.format(DateTimeFormatter.ofPattern("HH:mm:ss / dd.MM.yyyy"));
        } catch (Exception e) {
            AppLogger.info("Settings: could not reformat date '" + dateStr + "' - " + e.getMessage());
            return dateStr;
        }
    }

}