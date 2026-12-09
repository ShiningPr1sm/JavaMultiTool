package ui;

import db.DatabaseProvider;
import service.AchievementService;
import service.AuthService;
import service.LevelService;
import ui.search.SearchBoxPanel;
import util.AppLogger;
import util.AppPaths;
import util.I18n;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.util.Objects;
import java.util.TimerTask;
import java.util.function.Consumer;

public class HeaderPanel extends JPanel {
    private static final int HEADER_HEIGHT = 70;
    private static final int SIDEBAR_WIDTH = 230;

    private final JLabel avatarLabel = new JLabel();
    private final JPanel prefixPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
    private final MarqueeLabel nicknameLabel = new MarqueeLabel();
    private final JLabel levelLabel = new JLabel();
    private final JLabel xpPopupLabel = new JLabel();
    private final String login;
    private final LevelService levelService;
    private final AchievementService achievementService;
    private final AuthService authService;
    private NotificationPanel notificationPanel;
    private final SearchBoxPanel searchBox;
    private final JLabel achievementsLabel;
    private String nickname = "";

    public HeaderPanel(String login, LevelService levelService, AchievementService achievementService, AuthService authService, Runnable onOpenAchievements, Runnable onOpenNotifications, Runnable onOpenSettings, Runnable onOpenCustomization, Runnable onOpenWelcome, Consumer<String> onOpenSearchResult) {
        this.login = login;
        this.levelService = levelService;
        this.achievementService = achievementService;
        this.authService = authService;
        setLayout(new BorderLayout());
        setBackground(UIStyle.HEADER_COLOR);

        JPanel profileBox = new JPanel();
        profileBox.setPreferredSize(new Dimension(SIDEBAR_WIDTH, HEADER_HEIGHT));
        profileBox.setBackground(UIStyle.SIDE_BOX);
        profileBox.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 10));

        avatarLabel.setPreferredSize(new Dimension(55, 55));
        avatarLabel.setOpaque(true);
        avatarLabel.setBackground(Color.LIGHT_GRAY);

        String avatarPath = AppPaths.avatarFile(login);
        if (avatarPath != null) {
            File avatarF = new File(avatarPath);
            if (avatarF.exists()) {
                ImageIcon icon = new ImageIcon(avatarF.getAbsolutePath());
                Image scaledImage = icon.getImage().getScaledInstance(55, 55, Image.SCALE_SMOOTH);
                avatarLabel.setIcon(new ImageIcon(scaledImage));
            } else {
                java.net.URL defaultUrl = getClass().getResource("/icons/settings/default_avatar.png");
                if (defaultUrl != null) {
                    ImageIcon defaultIcon = new ImageIcon(defaultUrl);
                    Image scaled = defaultIcon.getImage().getScaledInstance(55, 55, Image.SCALE_SMOOTH);
                    avatarLabel.setIcon(new ImageIcon(scaled));
                }
            }
        }

        JPanel textBox = new JPanel();
        textBox.setLayout(new BoxLayout(textBox, BoxLayout.Y_AXIS));
        textBox.setBackground(UIStyle.SIDE_BOX);

        JPanel loginPanel = new JPanel(new BorderLayout(5, 0));
        loginPanel.setOpaque(false);
        loginPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginPanel.setPreferredSize(new Dimension(140, 20));
        loginPanel.setMaximumSize(new Dimension(140, 20));
        prefixPanel.setOpaque(false);
        loginPanel.add(prefixPanel, BorderLayout.WEST);
        loginPanel.add(nicknameLabel, BorderLayout.CENTER);
        updateLoginLabel(DatabaseProvider.getUserRepository().getNickname(login));

        xpPopupLabel.setForeground(new Color(0, 255, 255));
        xpPopupLabel.setText("");
        xpPopupLabel.setFont(xpPopupLabel.getFont().deriveFont(11f));
        xpPopupLabel.setPreferredSize(new Dimension(0, 16));
        xpPopupLabel.setMinimumSize(new Dimension(0, 16));
        xpPopupLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        levelLabel.setText(buildLevelText());
        levelLabel.setFont(levelLabel.getFont().deriveFont(11f));
        levelLabel.setForeground(Color.LIGHT_GRAY);
        levelLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        achievementsLabel = new JLabel(buildAchievementsText());
        achievementsLabel.setFont(achievementsLabel.getFont().deriveFont(11f));
        achievementsLabel.setForeground(Color.LIGHT_GRAY);
        achievementsLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        textBox.add(loginPanel);
        textBox.add(levelLabel);
        textBox.add(achievementsLabel);
        textBox.add(xpPopupLabel);

        avatarLabel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        avatarLabel.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                onOpenWelcome.run();
            }
        });

        profileBox.add(avatarLabel);
        profileBox.add(textBox);

        JButton achievementsBtn = new JButton();
        try {
            ImageIcon icon = new ImageIcon(Objects.requireNonNull(getClass().getResource("/icons/menu/achievements_icon.png")));
            Image scaled = icon.getImage().getScaledInstance(24, 24, Image.SCALE_SMOOTH);
            achievementsBtn.setIcon(new ImageIcon(scaled));
        } catch (Exception e) {
            AppLogger.error("HeaderPanel: failed to load achievements icon: " + e.getMessage());
            achievementsBtn.setText("\u2699");
        }
        achievementsBtn.setPreferredSize(new Dimension(40, 40));
        achievementsBtn.setFocusPainted(false);
        achievementsBtn.setBorderPainted(false);
        achievementsBtn.setContentAreaFilled(false);
        achievementsBtn.addActionListener(e -> onOpenAchievements.run());

        JButton customizationBtn = new JButton();
        try {
            ImageIcon icon = new ImageIcon(Objects.requireNonNull(getClass().getResource("/icons/menu/customization_icon.png")));
            Image scaled = icon.getImage().getScaledInstance(24, 24, Image.SCALE_SMOOTH);
            customizationBtn.setIcon(new ImageIcon(scaled));
        } catch (Exception e) {
            customizationBtn.setText("\uD83C\uDFA8");
        }
        customizationBtn.setToolTipText(I18n.t("header.customization"));
        customizationBtn.setPreferredSize(new Dimension(40, 40));
        customizationBtn.setFocusPainted(false);
        customizationBtn.setBorderPainted(false);
        customizationBtn.setContentAreaFilled(false);
        customizationBtn.addActionListener(e -> onOpenCustomization.run());

        JButton settingsBtn = new JButton();
        try {
            ImageIcon icon = new ImageIcon(Objects.requireNonNull(getClass().getResource("/icons/menu/settings_icon.png")));
            Image scaled = icon.getImage().getScaledInstance(24, 24, Image.SCALE_SMOOTH);
            settingsBtn.setIcon(new ImageIcon(scaled));
        } catch (Exception e) {
            AppLogger.error("HeaderPanel: failed to load settings icon: " + e.getMessage());
            settingsBtn.setText("\u2699");
        }
        settingsBtn.setPreferredSize(new Dimension(40, 40));
        settingsBtn.setFocusPainted(false);
        settingsBtn.setBorderPainted(false);
        settingsBtn.setContentAreaFilled(false);
        settingsBtn.addActionListener(e -> onOpenSettings.run());

        notificationPanel = new NotificationPanel(onOpenNotifications);

        JPanel rightBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 12));
        rightBox.setBackground(UIStyle.HEADER_COLOR);
        rightBox.add(createPlate(customizationBtn));
        rightBox.add(createPlate(achievementsBtn));
        rightBox.add(createPlate(notificationPanel));
        rightBox.add(createPlate(settingsBtn));

        searchBox = new SearchBoxPanel(authService.isTester(), onOpenSearchResult, login, achievementService);

        add(profileBox, BorderLayout.WEST);
        add(searchBox, BorderLayout.CENTER);
        add(rightBox, BorderLayout.EAST);
    }

    private JPanel createPlate(JComponent comp) {
        JPanel plate = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(UIStyle.BUTTON_BG);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.dispose();
            }
        };
        plate.setLayout(new GridBagLayout());
        plate.setPreferredSize(new Dimension(44, 44));
        plate.setOpaque(false);
        plate.add(comp);
        return plate;
    }

    public void updateAvatarImage(ImageIcon newIcon) {
        avatarLabel.setIcon(newIcon);
    }

    public void updateNickName(String nickname) {
        updateLoginLabel(nickname);
    }

    public void focusSearch() {
        searchBox.focusSearch();
    }

    public void setNotificationBadge(int count) {
        notificationPanel.setBadgeCount(count);
    }

    public void refreshAchievementsText() {
        achievementsLabel.setText(buildAchievementsText());
    }

    public void refreshLevelText() {
        levelLabel.setText(buildLevelText());
    }

    public void showXpGain(int amount) {
        levelLabel.setText(buildLevelText());
        xpPopupLabel.setText("+" + amount + " XP");

        new java.util.Timer().schedule(new TimerTask() {
            @Override
            public void run() {
                SwingUtilities.invokeLater(() -> xpPopupLabel.setText(""));
            }
        }, 3000);
    }

    private String buildLevelText() {
        int lvl = levelService.getLevel(login);
        int xp = levelService.getXP(login);
        return I18n.t("header.level", lvl, xp);
    }

    private String buildAchievementsText() {
        int total = achievementService.getTotalLevels();
        int user = achievementService.getUserLevels(login);
        int pct = total == 0 ? 0 : (user * 100) / total;
        return I18n.t("header.achievements", user, total, pct);
    }

    private void updateLoginLabel(String nickname) {
        this.nickname = nickname == null ? "" : nickname;
        prefixPanel.removeAll();
        String active = DatabaseProvider.getUserRepository().getActivePrefix(login);
        if (!authService.canUsePrefix(active)) {
            DatabaseProvider.getUserRepository().setActivePrefix(login, "None");
            active = "None";
        }
        boolean hasPrefix = active != null && !active.isBlank() && !"None".equals(active);
        prefixPanel.setVisible(hasPrefix);
        if (hasPrefix) {
            String color = switch (active) {
                case "Admin" -> "#c200ff";
                case "Tester" -> "#64c864";
                default -> "#" + Integer.toHexString(UIStyle.ACCENT_COLOR.getRGB() & 0xFFFFFF);
            };
            addPrefix(active, color);
        }
        prefixPanel.revalidate();
        prefixPanel.repaint();
        nicknameLabel.setText(this.nickname);
    }

    private void addPrefix(String text, String color) {
        if (prefixPanel.getComponentCount() > 0) prefixPanel.add(Box.createHorizontalStrut(5));
        JLabel label = new JLabel("<html><b style='color:" + color + "; font-size:11px'>" + text + "</b></html>");
        prefixPanel.add(label);
    }

    public void refreshPrefix() {
        updateLoginLabel(nickname);
    }

    private static final class MarqueeLabel extends JComponent {
        private static final int FRAME_MS = 24;
        private static final int GAP_PX = 24;
        private static final int PAUSE_FRAMES = Math.round(2000 / FRAME_MS);

        private enum Phase { HOLD, LEAVE, ENTER }

        private String text = "";
        private int scroll;
        private int hold;
        private Phase phase = Phase.HOLD;
        private final Timer timer = new Timer(FRAME_MS, e -> tick());

        MarqueeLabel() {
            setOpaque(false);
            setForeground(UIStyle.TEXT_COLOR);
            Font base = getFont() != null ? getFont() : UIManager.getFont("Label.font");
            if (base != null) setFont(base.deriveFont(14f));
            setPreferredSize(new Dimension(0, 20));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
            addComponentListener(new java.awt.event.ComponentAdapter() {
                @Override
                public void componentResized(java.awt.event.ComponentEvent e) {
                    if (!timer.isRunning()) timer.start();
                }
            });
        }

        void setText(String value) {
            text = value == null ? "" : value;
            scroll = 0;
            hold = PAUSE_FRAMES;
            phase = Phase.HOLD;
            if (!timer.isRunning()) timer.start();
            repaint();
        }

        private void tick() {
            int available = getWidth();
            if (available <= 0) return;
            int textWidth = getFontMetrics(getFont()).stringWidth(text);
            if (textWidth <= available) {
                scroll = 0;
                timer.stop();
                repaint();
                return;
            }
            switch (phase) {
                case HOLD -> {
                    if (hold > 0) {
                        hold--;
                        return;
                    }
                    phase = Phase.LEAVE;
                }
                case LEAVE -> {
                    scroll++;
                    if (scroll > textWidth + GAP_PX) {
                        scroll = -available;
                        phase = Phase.ENTER;
                    }
                }
                case ENTER -> {
                    scroll++;
                    if (scroll >= 0) {
                        scroll = 0;
                        phase = Phase.HOLD;
                        hold = PAUSE_FRAMES;
                    }
                }
            }
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (text.isEmpty()) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setClip(0, 0, getWidth(), getHeight());
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(getForeground());
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(text, -scroll, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }
}
