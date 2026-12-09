package service;

import db.UserRepository;
import util.AppLogger;

import java.util.Locale;
import java.util.function.IntConsumer;

public class AdminCommandService {
    private final LevelService levelService;
    private final UserRepository userRepo;
    private final String currentLogin;
    private final Runnable onCurrentUserXpChanged;
    private final IntConsumer onXpAnimation;

    public AdminCommandService(LevelService levelService, UserRepository userRepo, String currentLogin,
                               Runnable onCurrentUserXpChanged, IntConsumer onXpAnimation) {
        this.levelService = levelService;
        this.userRepo = userRepo;
        this.currentLogin = currentLogin;
        this.onCurrentUserXpChanged = onCurrentUserXpChanged;
        this.onXpAnimation = onXpAnimation;
    }

    public void execute(String line) {
        String command = line.trim();
        if (command.isEmpty()) return;
        String[] parts = command.split("\\s+");
        if ("help".equalsIgnoreCase(parts[0])) {
            logHelp();
            return;
        }
        if (!"exp".equalsIgnoreCase(parts[0]) || parts.length < 4 || parts.length > 5) {
            AppLogger.error("Error: Unknown or malformed command. Type 'help' for available commands.");
            return;
        }

        boolean animate = parts.length == 5;
        if (animate && !"-a".equalsIgnoreCase(parts[4])) {
            AppLogger.error("Error: Unknown option '" + parts[4] + "'. Type 'help' for available commands.");
            return;
        }
        String action = parts[1].toLowerCase(Locale.ROOT);
        if (animate && !"add".equals(action)) {
            AppLogger.error("Error: Option '-a' is only available for 'exp add'.");
            return;
        }
        String login = parts[2];
        int amount;
        try {
            amount = Integer.parseInt(parts[3]);
        } catch (NumberFormatException e) {
            AppLogger.error("Error: Amount must be a non-negative integer.");
            return;
        }
        if (amount < 0) {
            AppLogger.error("Error: Amount must be a non-negative integer.");
            return;
        }
        if (!userRepo.userExists(login)) {
            AppLogger.error("Error: User '" + login + "' not found");
            return;
        }

        int current = levelService.getXP(login);
        int updated = switch (action) {
            case "add" -> (int) Math.min((long) current + amount, Integer.MAX_VALUE);
            case "remove" -> Math.max(0, current - amount);
            case "set" -> amount;
            default -> -1;
        };
        if (updated < 0) {
            AppLogger.error("Error: Unknown exp action '" + action + "'. Use add, remove or set.");
            return;
        }

        levelService.setXP(login, updated);
        int level = levelService.calculateLevel(updated);
        AppLogger.info("Updated XP for user '" + login + "': " + updated + " XP (Level " + level + ")");
        if (login.equals(currentLogin)) {
            onCurrentUserXpChanged.run();
            if (animate) onXpAnimation.accept(amount);
        }
    }

    private void logHelp() {
        AppLogger.info("Available commands:");
        AppLogger.info("  help");
        AppLogger.info("  exp add <username> <amount> [-a]");
        AppLogger.info("  exp remove <username> <amount>");
        AppLogger.info("  exp set <username> <amount>");
    }
}
