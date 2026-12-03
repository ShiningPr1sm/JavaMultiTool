package service;

import db.UserRepository;
import util.AppLogger;

import java.util.Locale;

public class AdminCommandService {
    private final LevelService levelService;
    private final UserRepository userRepo;
    private final String currentLogin;
    private final Runnable onCurrentUserXpChanged;

    public AdminCommandService(LevelService levelService, UserRepository userRepo,
                               String currentLogin, Runnable onCurrentUserXpChanged) {
        this.levelService = levelService;
        this.userRepo = userRepo;
        this.currentLogin = currentLogin;
        this.onCurrentUserXpChanged = onCurrentUserXpChanged;
    }

    public void execute(String line) {
        String command = line.trim();
        if (command.isEmpty()) return;
        String[] parts = command.split("\\s+");
        if ("help".equalsIgnoreCase(parts[0])) {
            logHelp();
            return;
        }
        if (!"exp".equalsIgnoreCase(parts[0]) || parts.length != 4) {
            AppLogger.error("Error: Unknown or malformed command. Type 'help' for available commands.");
            return;
        }

        String action = parts[1].toLowerCase(Locale.ROOT);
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
        if (login.equals(currentLogin)) onCurrentUserXpChanged.run();
    }

    private void logHelp() {
        AppLogger.info("Available commands:");
        AppLogger.info("  help");
        AppLogger.info("  exp add <username> <amount>");
        AppLogger.info("  exp remove <username> <amount>");
        AppLogger.info("  exp set <username> <amount>");
    }
}
