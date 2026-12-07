/**
 * Date: 2026-12-07
 * Syllabus: Lecture 1-4 (OOP, Static helpers, Custom Exceptions, Wrapper Validation)
 */
package com.gym.service;

import com.gym.exception.ValidationException;
import com.gym.model.MemberDietPreference;

public class CalorieCalculatorService {

    public static final String GOAL_DEFICIT = "Calorie Deficit - Fat Loss";
    public static final String GOAL_SURPLUS = "Calorie Surplus - Weight Gain";
    public static final String GOAL_MUSCLE = "Muscle Gain";
    public static final String GOAL_MAINTENANCE = "Weight Maintenance";
    public static final String GOAL_RECOMP = "Body Recomposition";

    public static final String ACT_SEDENTARY = "Sedentary";
    public static final String ACT_LIGHT = "Lightly Active";
    public static final String ACT_MODERATE = "Moderately Active";
    public static final String ACT_VERY = "Very Active";

    /**
     * Validates all physical profile and preference inputs using custom ValidationException.
     */
    public void validatePreferences(MemberDietPreference pref) throws ValidationException {
        if (pref == null) {
            throw new ValidationException("Member diet preferences cannot be null.");
        }
        if (pref.getAge() < 12 || pref.getAge() > 100) {
            throw new ValidationException("Age must be between 12 and 100 years.");
        }
        if (pref.getSex() == null || pref.getSex().trim().isEmpty()) {
            throw new ValidationException("Please select your sex.");
        }
        if (pref.getHeightCm() < 100.0 || pref.getHeightCm() > 250.0) {
            throw new ValidationException("Height must be between 100 cm and 250 cm.");
        }
        if (pref.getWeightKg() < 25.0 || pref.getWeightKg() > 300.0) {
            throw new ValidationException("Current weight must be between 25 kg and 300 kg.");
        }
        if (pref.getMealsPerDay() < 3 || pref.getMealsPerDay() > 6) {
            throw new ValidationException("Preferred number of meals must be between 3 and 6.");
        }
        if (pref.getDailyBudget() < 50.0 || pref.getDailyBudget() > 10000.0) {
            throw new ValidationException("Daily food budget must be between Rs. 50 and Rs. 10,000.");
        }
    }

    /**
     * Estimates Basal Metabolic Rate (BMR) using Mifflin-St Jeor formula.
     */
    public double calculateBmr(int age, String sex, double heightCm, double weightKg) {
        double base = (10.0 * weightKg) + (6.25 * heightCm) - (5.0 * age);
        if ("Female".equalsIgnoreCase(sex != null ? sex.trim() : "")) {
            return Math.round((base - 161.0) * 10.0) / 10.0;
        }
        return Math.round((base + 5.0) * 10.0) / 10.0;
    }

    /**
     * Maps activity level MCQ choice to energy expenditure multiplier.
     */
    public double getActivityFactor(String activityLevel) {
        if (activityLevel == null) {
            return 1.2;
        }
        String clean = activityLevel.trim();
        if (ACT_VERY.equalsIgnoreCase(clean)) {
            return 1.725;
        } else if (ACT_MODERATE.equalsIgnoreCase(clean)) {
            return 1.55;
        } else if (ACT_LIGHT.equalsIgnoreCase(clean)) {
            return 1.375;
        }
        return 1.2;
    }

    /**
     * Calculates estimated maintenance calories (TDEE = BMR * Activity Factor).
     * Note: Body type is strictly descriptive and does NOT alter calorie math.
     */
    public int calculateMaintenanceCalories(double bmr, String activityLevel) {
        double factor = getActivityFactor(activityLevel);
        return (int) Math.round(bmr * factor);
    }

    /**
     * Adjusts maintenance calories according to selected fitness goal.
     */
    public int calculateRecommendedTargetCalories(int maintenanceCalories, String fitnessGoal) {
        if (fitnessGoal == null) {
            return maintenanceCalories;
        }
        String g = fitnessGoal.trim();
        if (GOAL_DEFICIT.equalsIgnoreCase(g)) {
            return Math.max(1200, maintenanceCalories - 450);
        } else if (GOAL_SURPLUS.equalsIgnoreCase(g)) {
            return maintenanceCalories + 450;
        } else if (GOAL_MUSCLE.equalsIgnoreCase(g)) {
            return maintenanceCalories + 250;
        } else if (GOAL_RECOMP.equalsIgnoreCase(g)) {
            return Math.max(1300, maintenanceCalories - 150);
        }
        return maintenanceCalories;
    }

    /**
     * Computes and populates BMR, maintenance calories, and target calories into the preference object.
     */
    public void computeAndApplyCalories(MemberDietPreference pref, Integer manualOverrideCalories) throws ValidationException {
        validatePreferences(pref);
        double bmr = calculateBmr(pref.getAge(), pref.getSex(), pref.getHeightCm(), pref.getWeightKg());
        int maintenance = calculateMaintenanceCalories(bmr, pref.getActivityLevel());
        int recommended = calculateRecommendedTargetCalories(maintenance, pref.getFitnessGoal());

        pref.setBmr(bmr);
        pref.setMaintenanceCalories(maintenance);

        if (manualOverrideCalories != null && manualOverrideCalories > 0) {
            if (manualOverrideCalories < 900 || manualOverrideCalories > 7000) {
                throw new ValidationException("Reviewed calorie target must be between 900 and 7,000 kcal.");
            }
            pref.setTargetCalories(manualOverrideCalories);
        } else {
            pref.setTargetCalories(recommended);
        }
    }

    /**
     * Descriptive classification guidance only (does NOT determine calorie target).
     */
    public String getDescriptiveBodyTypeNote(String bodyType) {
        if ("Ectomorph".equalsIgnoreCase(bodyType)) {
            return "Ectomorph (Descriptive): Lean build; focus on meal timing.";
        } else if ("Mesomorph".equalsIgnoreCase(bodyType)) {
            return "Mesomorph (Descriptive): Athletic build; balanced macros.";
        } else if ("Endomorph".equalsIgnoreCase(bodyType)) {
            return "Endomorph (Descriptive): Broader build; protein & fiber help.";
        }
        return "Descriptive only: calories use BMR, activity & goal.";
    }
}
