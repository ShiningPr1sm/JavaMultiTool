package service;

import db.DatabaseProvider;
import util.AppLogger;
import java.io.File;
import java.util.List;
import java.util.stream.Collectors;

public class WorkflowService {
    private int activeTaskId = -1;
    private long lastTickTime = System.currentTimeMillis();
    private boolean isRunning = false;
    private String login;
    private AchievementService achievementService;
    private boolean loyalUserAwarded;
    private int lastLoggedHours = -1;

    public void startTracking(String login, AchievementService achievementService) {
        if (isRunning) return;
        this.login = login;
        this.achievementService = achievementService;
        isRunning = true;
        new Thread(() -> {
            AppLogger.info("Background Workflow Service started.");
            while (isRunning) {
                try {
                    runTrackingCycle();
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    break;
                }
            }
        }).start();
    }

    private void runTrackingCycle() {
        long currentTime = System.currentTimeMillis();
        int secondsSinceLastTick = (int) ((currentTime - lastTickTime) / 1000);
        lastTickTime = currentTime;

        if (secondsSinceLastTick <= 0) return;

        var workflowRepo = DatabaseProvider.getWorkflowRepository();
        List<Object[]> appsToTrack = workflowRepo.getTrackedAppsFull();
        java.util.Set<String> runningExes = ProcessHandle.allProcesses()
                .map(ph -> ph.info().command().orElse(""))
                .filter(cmd -> !cmd.isEmpty())
                .map(cmd -> new File(cmd).getName().toLowerCase())
                .collect(Collectors.toSet());
        for (Object[] app : appsToTrack) {
            String exeName = (String) app[2];
            if (runningExes.contains(exeName.toLowerCase().trim())) {
                workflowRepo.addTime((int) app[0], 0, secondsSinceLastTick);
            }
        }

        workflowRepo.addTime(db.WorkflowRepository.MULTITOOL_ITEM_ID,
                db.WorkflowRepository.MULTITOOL_TYPE, secondsSinceLastTick);
        checkLoyalUser(workflowRepo);

        if (activeTaskId != -1) {
            workflowRepo.addTime(activeTaskId, 1, secondsSinceLastTick);
        }
    }

    private void checkLoyalUser(db.WorkflowRepository repo) {
        if (loyalUserAwarded || login == null || achievementService == null) return;
        int totalSeconds = repo.getTotalSeconds(db.WorkflowRepository.MULTITOOL_ITEM_ID,
                db.WorkflowRepository.MULTITOOL_TYPE);
        int hours = Math.min(10, totalSeconds / 3600);
        if (hours <= lastLoggedHours) return;
        lastLoggedHours = hours;

        var data = achievementService.loadUserAchievements(login).stream()
                .filter(a -> "loyal_user".equals(a.code))
                .findFirst().orElse(null);
        if (data == null) return;
        if (data.level > 1) {
            loyalUserAwarded = true;
            return;
        }
        for (int i = data.progress; i < hours; i++) {
            achievementService.complete(login, "loyal_user");
        }
        if (hours >= 10) loyalUserAwarded = true;
    }

    public void setActiveTaskId(int id) {
        activeTaskId = id;
    }

    public int getActiveTaskId() {
        return activeTaskId;
    }
}