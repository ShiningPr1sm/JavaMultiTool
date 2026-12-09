package ui.settings;

import db.UserRepository;
import service.AchievementService;
import service.AuthService;
import ui.MainFrame;
import ui.StyledDialog;
import ui.UIStyle;
import util.AppLogger;
import util.I18n;
import util.JavaFxFileChooser;

import javafx.stage.FileChooser;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class CustomizationPanel extends JPanel {
    private static final String[] THEMES = {
            "Original Dark", "Midnight Blue", "Deep Forest", "Crimson Ember",
            "Dracula", "Calm Tech", "Night Energy", "Blush Pink"
    };

    private final MainFrame mainFrame;
    private final String login;

    public CustomizationPanel(MainFrame mainFrame, String login, UserRepository userRepo,
                              AchievementService achievementService, AuthService authService,
                              Runnable onThemeChanged, Runnable onPrefixChanged) {
        this.mainFrame = mainFrame;
        this.login = login;
        setLayout(new BoxLayout(this, BoxLayout.X_AXIS));
        setBackground(UIStyle.BG_COLOR);
        setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));

        JPanel avatarBox = buildAvatarBox();

        JPanel content = new JPanel(new GridBagLayout());
        content.setBackground(UIStyle.BG_COLOR);

        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0;
        c.gridy = 0;
        c.insets = new Insets(4, 4, 12, 24);
        JLabel prefixLabel = new JLabel(I18n.t("customization.prefixes.label"));
        prefixLabel.setForeground(UIStyle.TEXT_COLOR);
        content.add(prefixLabel, c);

        List<String> prefixes = new ArrayList<>(userRepo.getUnlockedPrefixes(login));
        prefixes.removeIf(authService::isRolePrefix);
        for (String rolePrefix : authService.rolePrefixes()) {
            if (!prefixes.contains(rolePrefix)) prefixes.add(rolePrefix);
        }
        JComboBox<String> prefixBox = new JComboBox<>(prefixes.toArray(String[]::new));
        UIStyle.styleComboBox(prefixBox);
        String nicknamePreview = userRepo.getNickname(login);
        prefixBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                label.setOpaque(true);
                label.setBackground(isSelected ? UIStyle.BUTTON_HOVER : UIStyle.BUTTON_BG);
                label.setForeground(UIStyle.TEXT_COLOR);
                String prefix = value == null ? "" : value.toString();
                String color = switch (prefix) {
                    case "Admin" -> "#c200ff";
                    case "Tester" -> "#64c864";
                    case "None" -> "#" + Integer.toHexString(UIStyle.TEXT_COLOR.getRGB() & 0xFFFFFF);
                    default -> "#" + Integer.toHexString(UIStyle.ACCENT_COLOR.getRGB() & 0xFFFFFF);
                };
                String prefixHtml = "None".equals(prefix)
                        ? ""
                        : "<b style='color:" + color + "; font-size:11px'>" + prefix + "</b> ";
                label.setText("<html>" + prefixHtml
                        + "<span style='font-size:11px'>" + escapeHtml(nicknamePreview) + "</span></html>");
                return label;
            }
        });
        prefixBox.setPrototypeDisplayValue("Admin " + nicknamePreview);
        Dimension comboSize = new Dimension(220, 30);
        prefixBox.setPreferredSize(comboSize);
        prefixBox.setMinimumSize(comboSize);
        prefixBox.setMaximumSize(comboSize);
        String activePrefix = userRepo.getActivePrefix(login);
        prefixBox.setSelectedItem(authService.canUsePrefix(activePrefix) ? activePrefix : "None");
        prefixBox.addActionListener(e -> {
            String selected = (String) prefixBox.getSelectedItem();
            if (selected == null) return;
            userRepo.setActivePrefix(login, selected);
            onPrefixChanged.run();
        });
        c.gridy = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        content.add(prefixBox, c);

        c.gridx = 1;
        c.gridy = 0;
        c.fill = GridBagConstraints.NONE;
        c.insets = new Insets(4, 4, 12, 4);
        JLabel themeLabel = new JLabel(I18n.t("customization.themes.label"));
        themeLabel.setForeground(UIStyle.TEXT_COLOR);
        content.add(themeLabel, c);

        JComboBox<String> themeBox = new JComboBox<>(THEMES);
        UIStyle.styleComboBox(themeBox);
        themeBox.setPreferredSize(comboSize);
        themeBox.setMinimumSize(comboSize);
        themeBox.setMaximumSize(comboSize);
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
        c.gridy = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        content.add(themeBox, c);

        GridBagConstraints spacer = new GridBagConstraints();
        spacer.gridx = 2;
        spacer.gridy = 2;
        spacer.weightx = 1.0;
        spacer.weighty = 1.0;
        content.add(Box.createGlue(), spacer);

        avatarBox.setAlignmentY(Component.TOP_ALIGNMENT);
        content.setAlignmentY(Component.TOP_ALIGNMENT);
        add(avatarBox);
        add(Box.createHorizontalStrut(30));
        add(content);
    }

    private static String escapeHtml(String text) {
        return text == null ? "" : text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private JPanel buildAvatarBox() {
        JLabel avatarLabel = new JLabel();
        avatarLabel.setPreferredSize(new Dimension(150, 150));
        avatarLabel.setMaximumSize(new Dimension(150, 150));
        avatarLabel.setOpaque(true);
        avatarLabel.setBackground(UIStyle.BUTTON_BG);
        updateAvatarImage(avatarLabel);

        JButton changeBtn = new JButton(I18n.t("settings.changeAvatar"));
        UIStyle.styleButton(changeBtn);
        changeBtn.addActionListener(e -> chooseAvatar(avatarLabel));
        changeBtn.setPreferredSize(new Dimension(150, changeBtn.getPreferredSize().height));
        changeBtn.setMaximumSize(new Dimension(150, changeBtn.getPreferredSize().height));

        JButton deleteBtn = new JButton(I18n.t("settings.deleteAvatar"));
        UIStyle.styleButton(deleteBtn);
        deleteBtn.setForeground(UIStyle.DEL_BUTTON_COLOR);
        deleteBtn.addActionListener(e -> deleteAvatar(avatarLabel));
        deleteBtn.setPreferredSize(new Dimension(150, deleteBtn.getPreferredSize().height));
        deleteBtn.setMaximumSize(new Dimension(150, deleteBtn.getPreferredSize().height));

        JPanel box = new JPanel();
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setBackground(UIStyle.BG_COLOR);
        box.add(avatarLabel);
        box.add(Box.createVerticalStrut(6));
        box.add(changeBtn);
        box.add(Box.createVerticalStrut(6));
        box.add(deleteBtn);
        return box;
    }

    private void chooseAvatar(JLabel avatarLabel) {
        File selected = JavaFxFileChooser.openFile("Choose an image",
                new FileChooser.ExtensionFilter("Images", "*.jpg", "*.jpeg", "*.png", "*.bmp", "*.gif"));
        if (selected == null) return;

        try {
            BufferedImage img = ImageIO.read(selected);
            if (img == null) return;
            BufferedImage cropped = AvatarCropperDialog.showCropDialog(this, img);
            if (cropped == null) return;
            BufferedImage resized = new BufferedImage(150, 150, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2d = resized.createGraphics();
            g2d.drawImage(cropped.getScaledInstance(150, 150, Image.SCALE_SMOOTH), 0, 0, null);
            g2d.dispose();
            String avatarPath = util.AppPaths.avatarFile(login);
            if (avatarPath == null) return;
            File avatarFile = new File(avatarPath);
            File avatarDir = avatarFile.getParentFile();
            if (avatarDir != null && !avatarDir.exists()) avatarDir.mkdirs();
            ImageIO.write(resized, "png", avatarFile);
            updateAvatarImage(avatarLabel);
            if (avatarFile.exists()) {
                ImageIcon icon = new ImageIcon(avatarFile.getAbsolutePath());
                mainFrame.updateAvatarImage(new ImageIcon(icon.getImage().getScaledInstance(55, 55, Image.SCALE_SMOOTH)));
            }
            AppLogger.info("Customization: avatar updated for " + login);
        } catch (IOException ex) {
            AppLogger.error("Customization: failed to load image - " + ex.getMessage());
            StyledDialog.show(SwingUtilities.getWindowAncestor(this), I18n.t("settings.avatarFailed"));
        }
    }

    private void updateAvatarImage(JLabel label) {
        String avatarPath = util.AppPaths.avatarFile(login);
        if (avatarPath != null) {
            File avatarFile = new File(avatarPath);
            if (avatarFile.exists()) {
                try {
                    BufferedImage img = ImageIO.read(avatarFile);
                    label.setIcon(new ImageIcon(img.getScaledInstance(150, 150, Image.SCALE_SMOOTH)));
                    label.setText("");
                } catch (IOException e) {
                    AppLogger.error("CustomizationPanel: failed to update avatar image: " + e.getMessage());
                }
                return;
            }
        }
        URL defaultUrl = getClass().getResource("/icons/settings/default_avatar.png");
        if (defaultUrl != null) {
            label.setIcon(new ImageIcon(new ImageIcon(defaultUrl).getImage()
                    .getScaledInstance(150, 150, Image.SCALE_SMOOTH)));
            label.setText("");
        }
    }

    private void deleteAvatar(JLabel avatarLabel) {
        String avatarPath = util.AppPaths.avatarFile(login);
        if (avatarPath != null) {
            File avatarFile = new File(avatarPath);
            if (avatarFile.exists() && avatarFile.delete()) {
                AppLogger.info("CustomizationPanel: avatar deleted for " + login);
            }
        }
        updateAvatarImage(avatarLabel);
        URL defaultUrl = getClass().getResource("/icons/settings/default_avatar.png");
        if (defaultUrl != null) {
            mainFrame.updateAvatarImage(new ImageIcon(new ImageIcon(defaultUrl).getImage()
                    .getScaledInstance(55, 55, Image.SCALE_SMOOTH)));
        }
    }
}