/**
 * Date: 2026-12-07
 * Syllabus: Lecture 1 - Abstraction, Interfaces, Inheritance & Polymorphism
 */
package com.gym.model;

public abstract class NutritionEntity {

    public interface NutritionComputable {
        int getCalories();
        double getProtein();
        double getCarbohydrates();
        double getFats();
        double getEstimatedCost();
    }

    protected int id;

    public NutritionEntity() {
    }

    public NutritionEntity(int id) {
        this.id = id;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public abstract String getSummaryLine();
}
