package ui.admin;

import db.UserRepository;
import service.AdminCommandService;
import service.LevelService;
import ui.UIStyle;
import util.AppLogger;
import util.I18n;

import javax.swing.*;
import javax.swing.text.BadLocationException;
import javax.swing.text.Style;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

public class AdminLogPanel extends JPanel {

    private static final Color INF_COLOR = new Color(0, 255, 0);
    private static final Color ADM_COLOR = new Color(255, 165, 0);
    private static final Color ERR_COLOR = new Color(255, 110, 110);

    private final JTextField commandField = new JTextField();
    private final List<String> history = new ArrayList<>();
    private int historyIndex;
    private final AdminCommandService commandService;

    public AdminLogPanel(LevelService levelService, UserRepository userRepo, String login,
                         Runnable onXpChanged, IntConsumer onXpAnimation) {
        commandService = new AdminCommandService(levelService, userRepo, login, onXpChanged, onXpAnimation);
        setLayout(new BorderLayout());
        setBackground(Color.BLACK);

        JTextPane textPane = new JTextPane();
        textPane.setBackground(Color.BLACK);
        textPane.setFont(new Font("Consolas", Font.PLAIN, 12));
        textPane.setEditable(false);

        StyledDocument doc = textPane.getStyledDocument();
        Style infoStyle = doc.addStyle("info", null);
        StyleConstants.setForeground(infoStyle, INF_COLOR);
        Style admStyle = doc.addStyle("admin", null);
        StyleConstants.setForeground(admStyle, ADM_COLOR);
        Style errStyle = doc.addStyle("error", null);
        StyleConstants.setForeground(errStyle, ERR_COLOR);

        JScrollPane scrollPane = new JScrollPane(textPane);
        scrollPane.setBorder(null);
        UIStyle.styleScrollBar(scrollPane);
        AppLogger.setConsoleOutput(msg -> SwingUtilities.invokeLater(() -> appendStyled(textPane, msg)));

        add(scrollPane, BorderLayout.CENTER);

        JButton clearBtn = new JButton(I18n.t("admin.clearConsole"));
        UIStyle.styleButton(clearBtn);
        clearBtn.addActionListener(e -> textPane.setText(""));
        clearBtn.setForeground(UIStyle.DEL_BUTTON_COLOR);

        UIStyle.styleTextField(commandField);
        commandField.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        commandField.setToolTipText(I18n.t("admin.commandHint"));
        commandField.addActionListener(e -> submitCommand());
        commandField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (history.isEmpty()) return;
                if (e.getKeyCode() == KeyEvent.VK_UP) {
                    historyIndex = Math.max(0, historyIndex - 1);
                    commandField.setText(history.get(historyIndex));
                } else if (e.getKeyCode() == KeyEvent.VK_DOWN) {
                    historyIndex = Math.min(history.size(), historyIndex + 1);
                    commandField.setText(historyIndex == history.size() ? "" : history.get(historyIndex));
                }
            }
        });

        JButton sendBtn = new JButton(I18n.t("admin.send"));
        UIStyle.styleButton(sendBtn);
        sendBtn.addActionListener(e -> submitCommand());

        JPanel inputRow = new JPanel(new BorderLayout(8, 0));
        inputRow.setOpaque(false);
        inputRow.add(commandField, BorderLayout.CENTER);
        inputRow.add(sendBtn, BorderLayout.EAST);

        JPanel bottom = new JPanel(new BorderLayout(8, 8));
        bottom.setOpaque(false);
        bottom.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        bottom.add(clearBtn, BorderLayout.WEST);
        bottom.add(inputRow, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);
    }

    private void submitCommand() {
        String command = commandField.getText().trim();
        if (command.isEmpty()) return;
        history.add(command);
        historyIndex = history.size();
        commandField.setText("");
        AppLogger.info("> " + command);
        commandService.execute(command);
    }

    private static void appendStyled(JTextPane textPane, String msg) {
        StyledDocument doc = textPane.getStyledDocument();
        try {
            doc.insertString(doc.getLength(), msg, styleFor(doc, msg));
        } catch (BadLocationException e) {
            AppLogger.error("AdminLogPanel: failed to append log line: " + e.getMessage());
            textPane.setText(textPane.getText() + msg);
        }
    }

    private static Style styleFor(StyledDocument doc, String msg) {
        if (msg.contains("[ERR]")) {
            return doc.getStyle("error");
        } else if (msg.contains("[ADM]")) {
            return doc.getStyle("admin");
        }
        return doc.getStyle("info");
    }
}
