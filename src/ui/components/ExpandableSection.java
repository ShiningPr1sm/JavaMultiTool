package ui.components;

import ui.UIStyle;
import util.I18n;

import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer;

public class ExpandableSection extends JPanel {

    private static final int ANIMATION_DURATION_MS = 200;
    private static final int TIMER_DELAY_MS = 16;

    private boolean expanded;
    private final JPanel subPanel;
    private final JButton mainButton;
    private final int sidebarWidth;
    private final int expandedHeight;
    private final Timer animationTimer;
    private int currentHeight;
    private int animationStart;
    private int animationTarget;
    private long animationStartNanos;

    public ExpandableSection(String title, String[] items, int sidebarWidth, Consumer<String> onItemClick) {
        this.sidebarWidth = sidebarWidth;
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(UIStyle.SIDE_BOX);

        mainButton = new JButton(I18n.t(title)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                String arrow = expanded ? "\u25B2" : "\u25BC";
                g.setColor(getForeground());
                g.setFont(getFont());
                FontMetrics fm = g.getFontMetrics(getFont());
                int x = getWidth() - fm.stringWidth(arrow) - 12;
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g.drawString(arrow, x, y);
            }
        };
        UIStyle.styleSidebarMainButton(mainButton, sidebarWidth);
        mainButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        mainButton.setMaximumSize(new Dimension(sidebarWidth - 20, 40));
        mainButton.setPreferredSize(new Dimension(sidebarWidth - 20, 40));
        mainButton.setMinimumSize(new Dimension(sidebarWidth - 20, 40));

        subPanel = new JPanel();
        subPanel.setLayout(new BoxLayout(subPanel, BoxLayout.Y_AXIS));
        subPanel.setBackground(UIStyle.SIDE_BOX);

        for (String item : items) {
            JButton subBtn = new JButton(I18n.t(item));
            UIStyle.styleSidebarSubButton(subBtn, sidebarWidth);
            subBtn.addActionListener(e -> onItemClick.accept(item));
            subPanel.add(Box.createVerticalStrut(2));
            subPanel.add(subBtn);
        }
        expandedHeight = subPanel.getPreferredSize().height;
        subPanel.setMaximumSize(new Dimension(sidebarWidth, 0));
        subPanel.setPreferredSize(new Dimension(sidebarWidth, 0));
        subPanel.setVisible(false);

        animationTimer = new Timer(TIMER_DELAY_MS, e -> animate());
        mainButton.addActionListener(e -> toggle());

        add(mainButton);
        add(Box.createVerticalStrut(5));
        add(subPanel);
    }

    private void toggle() {
        expanded = !expanded;
        mainButton.repaint();
        subPanel.setVisible(true);
        animationStart = currentHeight;
        animationTarget = expanded ? expandedHeight : 0;
        animationStartNanos = System.nanoTime();
        if (!animationTimer.isRunning()) animationTimer.start();
    }

    private void animate() {
        long elapsed = (System.nanoTime() - animationStartNanos) / 1_000_000L;
        float progress = Math.min(1f, (float) elapsed / ANIMATION_DURATION_MS);
        float eased = (1f - (float) Math.cos(Math.PI * progress)) / 2f;
        currentHeight = animationStart + Math.round((animationTarget - animationStart) * eased);
        subPanel.setPreferredSize(new Dimension(sidebarWidth, currentHeight));
        subPanel.setMaximumSize(new Dimension(sidebarWidth, currentHeight));
        subPanel.revalidate();

        if (progress >= 1f) {
            animationTimer.stop();
            if (!expanded) subPanel.setVisible(false);
        }
    }
}
