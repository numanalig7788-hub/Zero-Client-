package com.example.zeroclient.setting;

public class NumberSetting extends Setting {
    private double value;
    private final double min;
    private final double max;
    private final double step;

    public NumberSetting(String name, double defaultValue, double min, double max, double step) {
        super(name);
        this.min = min;
        this.max = max;
        this.step = step;
        set(defaultValue);
    }

    public double get() { return value; }
    public double getMin() { return min; }
    public double getMax() { return max; }
    public double getStep() { return step; }

    public void set(double val) {
        double clamped = Math.max(min, Math.min(max, val));
        double snapped = Math.round((clamped - min) / step) * step + min;
        this.value = Math.max(min, Math.min(max, Math.round(snapped * 1000.0) / 1000.0));
    }

    public double getProgress() {
        if (max <= min) return 0.0;
        return (value - min) / (max - min);
    }
}
