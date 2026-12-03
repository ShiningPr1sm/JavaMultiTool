package ui.settings;

import db.UserRepository;
import service.AchievementService;
import service.AuthService;
import ui.UIStyle;
import util.AppLogger;
import util.I18n;

import javax.swing.*;
import java.awt.*;

public class CustomizationPanel extends JPanel {
    private static final String[] THEMES = {
            "Original Dark", "Midnight Blue", "Deep Forest", "Crimson Ember",
            "Dracula", "Calm Tech", "Night Energy", "Blush Pink"
    };

    public CustomizationPanel(String login, UserRepository userRepo, AchievementService achievementService,
                              AuthService authService, Runnable onThemeChanged, Runnable onPrefixChanged) {
        setLayout(new BorderLayout());
        setBackground(UIStyle.BG_COLOR);
        setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));

        JPanel content = new JPanel(new GridBagLayout());
        content.setBackground(UIStyle.BG_COLOR);

        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(4, 4, 12, 4);

        JLabel prefixLabel = new JLabel(I18n.t("customization.prefixes.label"));
        prefixLabel.setForeground(UIStyle.TEXT_COLOR);
        content.add(prefixLabel, c);

        if (authService.isAdmin()) {
            userRepo.unlockPrefix(login, "Admin");
            userRepo.unlockPrefix(login, "Tester");
        } else if (authService.isTester()) {
            userRepo.unlockPrefix(login, "Tester");
        }
        JComboBox<String> prefixBox = new JComboBox<>(userRepo.getUnlockedPrefixes(login).toArray(String[]::new));
        UIStyle.styleComboBox(prefixBox);
        prefixBox.setSelectedItem(userRepo.getActivePrefix(login));
        prefixBox.addActionListener(e -> {
            String selected = (String) prefixBox.getSelectedItem();
            if (selected == null) return;
            userRepo.setActivePrefix(login, selected);
            onPrefixChanged.run();
        });
        c.gridy = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        content.add(prefixBox, c);

        c.gridy = 2;
        c.fill = GridBagConstraints.NONE;
        c.insets = new Insets(16, 4, 12, 4);
        JLabel themeLabel = new JLabel(I18n.t("customization.themes.label"));
        themeLabel.setForeground(UIStyle.TEXT_COLOR);
        content.add(themeLabel, c);

        JComboBox<String> themeBox = new JComboBox<>(THEMES);
        UIStyle.styleComboBox(themeBox);
        themeBox.setSelectedItem(userRepo.getTheme(login));
        themeBox.addActionListener(e -> {
            String selected = (String) themeBox.getSelectedItem();
            if (selected == null) return;
            userRepo.setTheme(login, selected);
            UIStyle.applyTheme(selected);
            AppLogger.admin("Settings: theme changed to " + selected);
            achievementService.complete(login, "chameleon");
            SwingUtilities.updateComponentTreeUI(SwingUtilities.getWindowAncestor(this));
            onThemeChanged.run();
        });
        c.gridy = 3;
        c.fill = GridBagConstraints.HORIZONTAL;
        content.add(themeBox, c);

        add(content, BorderLayout.NORTH);
    }
}
