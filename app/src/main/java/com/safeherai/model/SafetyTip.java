package com.safeherai.model;

import java.util.List;

public class SafetyTip {
    private String title;
    private List<String> tips;

    public SafetyTip(String title, List<String> tips) {
        this.title = title;
        this.tips = tips;
    }

    public String getTitle() {
        return title;
    }

    public List<String> getTips() {
        return tips;
    }
}
