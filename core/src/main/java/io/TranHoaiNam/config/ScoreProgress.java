package io.TranHoaiNam.config;

/**
 * SCORE ghi nhan tong diem da kiem duoc, khong bao gio giam khi mat mang.
 * PROGRESS dung rieng cho ba moc tang truong (160 / 400 / 800).
 * Khi mat mang chi PROGRESS lui ve dau bac dang choi.
 */
public final class ScoreProgress {
    private int total;
    private int progress;

    public void reset() { total = 0; progress = 0; }
    public int getTotal() { return total; }
    public int getProgress() { return progress; }

    /** Tra lai gia tri progress TRUOC khi cong, de phat hien moc tang truong. */
    public int add(int amount) {
        int before = progress;
        if (amount > 0) {
            total += amount;
            progress = Math.min(GameConfig.SCORE_TO_WIN, progress + amount);
        }
        return before;
    }

    /** Diem du de dat den moc tiep theo, su dung cho ca rong la hiem. */
    public int toNextMilestone() {
        for (int m : GameConfig.SCORE_MILESTONES) {
            if (progress < m) return m - progress;
        }
        return 0;
    }

    /** Mat mang: van giu tong SCORE va kich thuoc da dat, chi xoa phan diem trong bac. */
    public int resetCurrentStage() {
        int checkpoint = 0;
        for (int i = 0; i < GameConfig.SCORE_MILESTONES.length - 1; i++) {
            int m = GameConfig.SCORE_MILESTONES[i];
            if (progress >= m) checkpoint = m;
        }
        progress = checkpoint;
        return checkpoint;
    }

    public boolean won() { return progress >= GameConfig.SCORE_TO_WIN; }
}
