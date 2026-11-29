package ui.dailytracker;

import db.DatabaseProvider;
import db.NutritionRepository;
import db.StepsRepository;
import service.AchievementService;
import ui.UIStyle;
import util.AppLogger;
import util.DateUtils;
import util.I18n;

import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDate;

public class DailyTrackerPanel extends JPanel {
    private final DailyOverviewPanel overviewPanel;
    private final NutritionRepository nutritionRepo;
    private final StepsRepository stepsRepo;
    private final AchievementService achievementService;
    private final String login;

    public DailyTrackerPanel(AchievementService achievementService, String login) {
        setLayout(new BorderLayout());
        setBackground(UIStyle.BG_COLOR);

        nutritionRepo = DatabaseProvider.getNutritionRepository();
        stepsRepo = DatabaseProvider.getStepsRepository();
        this.achievementService = achievementService;
        this.login = login;

        overviewPanel = new DailyOverviewPanel(
                nutritionRepo,
                stepsRepo,
                DatabaseProvider.getPurchasesRepository()
        );

        // shared data-changed callback refreshes both the overview and the nutrition table;
        // nutritionRef is a holder because the panel is created after this callback
        NutritionPanel[] nutritionRef = new NutritionPanel[1];
        PurchasesPanel[] purchasesRef = new PurchasesPanel[1];
        Runnable refreshData = () -> SwingUtilities.invokeLater(() -> {
            overviewPanel.refresh();
            if (nutritionRef[0] != null) nutritionRef[0].refresh();
            if (purchasesRef[0] != null) purchasesRef[0].refresh();
            checkCalorieStreak();
        });

        NutritionPanel nutritionPanel = new NutritionPanel(
                DatabaseProvider.getNutritionRepository(),
                DatabaseProvider.getProductRepository(),
                DatabaseProvider.getPurchasesRepository(),
                refreshData);
        nutritionRef[0] = nutritionPanel;
        StepsPanel stepsPanel = new StepsPanel(
                DatabaseProvider.getStepsRepository(), refreshData);
        PurchasesPanel purchasesPanel = new PurchasesPanel(
                DatabaseProvider.getPurchasesRepository(),
                DatabaseProvider.getProductRepository(),
                DatabaseProvider.getNutritionRepository(),
                refreshData);
        purchasesRef[0] = purchasesPanel;
        ProductCatalogPanel catalogPanel = new ProductCatalogPanel(
                DatabaseProvider.getProductRepository(),
                () -> {
                    nutritionPanel.reloadCatalog();
                    purchasesPanel.reloadCatalog();
                });

        JTabbedPane tabs = new JTabbedPane();
        UIStyle.styleTabbedPane(tabs);
        tabs.addTab(" " + I18n.t("daily.tab.overview") + " ", overviewPanel);
        tabs.addTab(" " + I18n.t("daily.tab.calories") + " ", nutritionPanel);
        tabs.addTab(" " + I18n.t("daily.tab.steps") + " ", stepsPanel);
        tabs.addTab(" " + I18n.t("daily.tab.purchases") + " ", purchasesPanel);
        tabs.addTab(" " + I18n.t("daily.tab.catalog") + " ", catalogPanel);

        tabs.addChangeListener(e -> {
            if (tabs.getSelectedIndex() == 0) {
                overviewPanel.refresh();
            }
        });

        add(tabs, BorderLayout.CENTER);
    }

    private void checkCalorieStreak() {
        if (achievementService == null || login == null) return;
        boolean awarded = achievementService.loadUserAchievements(login).stream()
                .anyMatch(a -> "calorie_counter".equals(a.code) && a.level > 1);
        if (awarded) return;

        int streak = 0;
        LocalDate day = LocalDate.now();
        for (int i = 0; i < 60; i++) {
            String iso = DateUtils.toISO(day);
            boolean hasFood;
            boolean hasSteps;
            try {
                hasFood = !nutritionRepo.listByDate(iso).isEmpty();
                hasSteps = !stepsRepo.listByDate(iso).isEmpty();
            } catch (SQLException e) {
                AppLogger.error("DailyTrackerPanel: streak check failed - " + e.getMessage());
                return;
            }
            if (!hasFood || !hasSteps) break;
            streak++;
            day = day.minusDays(1);
        }
        if (streak >= 7) {
            for (int i = 0; i < 7; i++) achievementService.complete(login, "calorie_counter");
        }
    }
}