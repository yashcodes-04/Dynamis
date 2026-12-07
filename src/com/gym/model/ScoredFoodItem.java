/**
 * Date: 2026-12-07
 * Syllabus: Lecture 8 - Comparable & Comparator for PriorityQueue & Stream ranking
 */
package com.gym.model;

import java.util.Comparator;

public class ScoredFoodItem implements Comparable<ScoredFoodItem> {

    private final FoodItem food;
    private final int matchScore;
    private final double servingMultiplier;
    private final String matchReason;

    public static final Comparator<ScoredFoodItem> BY_MATCH_SCORE_DESC =
            (a, b) -> Integer.compare(b.getMatchScore(), a.getMatchScore());

    public static final Comparator<ScoredFoodItem> BY_CALORIES_ASC =
            (a, b) -> Integer.compare(a.getScaledCalories(), b.getScaledCalories());

    public static final Comparator<ScoredFoodItem> BY_PROTEIN_DESC =
            (a, b) -> Double.compare(b.getScaledProtein(), a.getScaledProtein());

    public static final Comparator<ScoredFoodItem> BY_PRICE_ASC =
            (a, b) -> Double.compare(a.getScaledCost(), b.getScaledCost());

    public ScoredFoodItem(FoodItem food, int matchScore, double servingMultiplier, String matchReason) {
        this.food = food;
        this.matchScore = matchScore;
        this.servingMultiplier = servingMultiplier > 0 ? servingMultiplier : 1.0;
        this.matchReason = matchReason != null ? matchReason : "";
    }

    @Override
    public int compareTo(ScoredFoodItem other) {
        if (other == null) {
            return -1;
        }
        int scoreCmp = Integer.compare(other.matchScore, this.matchScore);
        if (scoreCmp != 0) {
            return scoreCmp;
        }
        return Double.compare(other.getScaledProtein(), this.getScaledProtein());
    }

    public FoodItem getFood() { return food; }
    public int getMatchScore() { return matchScore; }
    public double getServingMultiplier() { return servingMultiplier; }
    public String getMatchReason() { return matchReason; }

    public int getScaledCalories() {
        return (int) Math.round(food.getCalories() * servingMultiplier);
    }

    public double getScaledProtein() {
        return Math.round(food.getProtein() * servingMultiplier * 10.0) / 10.0;
    }

    public double getScaledCarbs() {
        return Math.round(food.getCarbohydrates() * servingMultiplier * 10.0) / 10.0;
    }

    public double getScaledFats() {
        return Math.round(food.getFats() * servingMultiplier * 10.0) / 10.0;
    }

    public double getScaledCost() {
        return Math.round(food.getPricePerServing() * servingMultiplier * 10.0) / 10.0;
    }

    public String getFormattedServing() {
        if (Math.abs(servingMultiplier - 1.0) < 0.01) {
            return food.getServingSize();
        }
        return String.format("%.2gx (%s)", servingMultiplier, food.getServingSize());
    }
}
