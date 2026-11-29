package util;

public interface AchievementCallback {
    void onAchievementLevelUp(String login, int xpReward);

    default void onAchievementProgress(String login) {
    }
}
