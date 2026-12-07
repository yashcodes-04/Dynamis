/**
 * Date: 2026-12-07
 * Syllabus: Lecture 5-7 (Queue, Deque, TreeMap, HashSet),
 *           Lecture 21-23 (Streams & Lambdas), Lecture 3-4 (DietGenerationException)
 */
package com.gym.service;

import com.gym.exception.DietGenerationException;
import com.gym.exception.ValidationException;
import com.gym.model.DietPlanMeal;
import com.gym.model.FoodItem;
import com.gym.model.MemberDietPreference;
import com.gym.model.PersonalizedDietPlan;
import com.gym.model.ScoredFoodItem;
import com.gym.model.User;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;

public class DietPlanGeneratorService {

    private final CalorieCalculatorService calorieService = new CalorieCalculatorService();
    private final DietRecommendationService recommendationService = new DietRecommendationService();
    private final Random random = new Random();

    /**
     * Computes slot-by-slot calorie allocations using TreeMap ordered by daily meal sequence.
     */
    public Map<Integer, Integer> calculateSlotCalorieDistribution(int totalTargetCalories, int preferredMeals) {
        Map<Integer, Integer> slotCalories = new TreeMap<>();
        // Weight split across the 5 standard daily slots: Breakfast, Snack1, Lunch, Snack2, Dinner
        if (preferredMeals <= 3) {
            slotCalories.put(0, (int) Math.round(totalTargetCalories * 0.28)); // Breakfast
            slotCalories.put(1, (int) Math.round(totalTargetCalories * 0.08)); // Mid-Morning Snack
            slotCalories.put(2, (int) Math.round(totalTargetCalories * 0.32)); // Lunch
            slotCalories.put(3, (int) Math.round(totalTargetCalories * 0.07)); // Evening Snack
            slotCalories.put(4, (int) Math.round(totalTargetCalories * 0.25)); // Dinner
        } else {
            slotCalories.put(0, (int) Math.round(totalTargetCalories * 0.24)); // Breakfast
            slotCalories.put(1, (int) Math.round(totalTargetCalories * 0.11)); // Mid-Morning Snack
            slotCalories.put(2, (int) Math.round(totalTargetCalories * 0.29)); // Lunch
            slotCalories.put(3, (int) Math.round(totalTargetCalories * 0.11)); // Evening Snack
            slotCalories.put(4, (int) Math.round(totalTargetCalories * 0.25)); // Dinner
        }
        return slotCalories;
    }

    /**
     * Generates a complete 5-meal PersonalizedDietPlan respecting strict dietary restrictions,
     * allergies, disliked foods, budget constraints, and calorie goals.
     */
    public PersonalizedDietPlan generatePlan(User member, MemberDietPreference pref, List<FoodItem> allFoods)
            throws ValidationException, DietGenerationException {
        return generatePlan(member, pref, allFoods, null);
    }

    /**
     * Generates a complete 5-meal PersonalizedDietPlan respecting strict dietary restrictions,
     * allergies, disliked foods, budget constraints, and calorie goals.
     * Supports rotating/varying choices relative to previousPlan so regenerated plans differ.
     */
    public PersonalizedDietPlan generatePlan(User member, MemberDietPreference pref, List<FoodItem> allFoods, PersonalizedDietPlan previousPlan)
            throws ValidationException, DietGenerationException {

        calorieService.validatePreferences(pref);
        if (allFoods == null || allFoods.isEmpty()) {
            throw new DietGenerationException("The food database is empty. Cannot generate a diet plan.");
        }

        int targetCalories = pref.getTargetCalories() > 0
                ? pref.getTargetCalories()
                : calorieService.calculateRecommendedTargetCalories(
                        calorieService.calculateMaintenanceCalories(
                                calorieService.calculateBmr(pref.getAge(), pref.getSex(), pref.getHeightCm(), pref.getWeightKg()),
                                pref.getActivityLevel()),
                        pref.getFitnessGoal());

        Map<Integer, Integer> slotCalories = calculateSlotCalorieDistribution(targetCalories, pref.getMealsPerDay());
        double[] budgetWeights = {0.22, 0.12, 0.29, 0.11, 0.26};

        // Queue / Deque of pending meal slots (Lecture 6-7)
        Deque<String> pendingSlots = new ArrayDeque<>();
        for (String slot : PersonalizedDietPlan.STANDARD_SLOTS) {
            pendingSlots.offer(slot);
        }

        PersonalizedDietPlan plan = new PersonalizedDietPlan();
        if (member != null) {
            plan.setUserId(member.getId());
            plan.setGymId(member.getGymId());
            plan.setMemberEmail(member.getEmail());
        }
        String catTag = (pref.getPreferredCategory() != null && !"All Categories".equalsIgnoreCase(pref.getPreferredCategory()))
                ? " (" + pref.getPreferredCategory() + ")"
                : "";
        plan.setPlanTitle(pref.getDietaryPreference() + " " + pref.getFitnessGoal() + catTag + " Plan");
        plan.setFitnessGoal(pref.getFitnessGoal());
        plan.setBodyType(pref.getBodyType());
        plan.setTargetCalories(targetCalories);

        // Track already-picked food IDs in HashSet for daily variety, plus previousPlan food IDs to vary regenerations
        Set<Integer> usedFoodIds = new HashSet<>();
        Set<Integer> previousFoodIds = new HashSet<>();
        if (previousPlan != null) {
            for (DietPlanMeal prevMeal : previousPlan.getOrderedMeals()) {
                previousFoodIds.add(prevMeal.getFoodId());
            }
        }
        double runningCost = 0.0;

        int index = 0;
        while (!pendingSlots.isEmpty()) {
            String slot = pendingSlots.poll();
            int slotCalTarget = slotCalories.get(index);
            double slotBudgetShare = pref.getDailyBudget() * budgetWeights[index];

            DietRecommendationService.RankedRecommendationSet<ScoredFoodItem> ranked =
                    recommendationService.rankFoodsForSlot(
                            allFoods, pref, slot, slotCalTarget, slotBudgetShare,
                            ScoredFoodItem.BY_MATCH_SCORE_DESC, 0, 20);

            List<ScoredFoodItem> candidates = ranked.getItems();
            if (candidates.isEmpty()) {
                throw new DietGenerationException(
                        "No suitable food items found for '" + slot + "' under your strict "
                        + pref.getDietaryPreference() + " preference, allergies (" + safeText(pref.getAllergies())
                        + "), and dislikes (" + safeText(pref.getDislikedFoods()) + "). "
                        + "Please adjust your allergies/dislikes or dietary options and try again.");
            }

            // Pick a varied high-scoring affordable food item (rotating across top matches so plan changes cleanly)
            ScoredFoodItem chosen = pickVariedAffordableCandidate(candidates, usedFoodIds, previousFoodIds, runningCost, pref.getDailyBudget(), index);
            if (chosen == null) {
                throw new DietGenerationException(
                        "Unable to build a complete 5-meal plan within your daily budget of Rs. "
                        + String.format("%.0f", pref.getDailyBudget())
                        + ". Consider increasing your daily food budget slightly or widening food options.");
            }

            usedFoodIds.add(chosen.getFood().getId());
            runningCost += chosen.getScaledCost();

            DietPlanMeal meal = new DietPlanMeal(
                    0,
                    0,
                    slot,
                    chosen.getFood().getId(),
                    chosen.getFood().getFoodName(),
                    chosen.getFormattedServing(),
                    chosen.getServingMultiplier(),
                    chosen.getScaledCalories(),
                    chosen.getScaledProtein(),
                    chosen.getScaledCarbs(),
                    chosen.getScaledFats(),
                    chosen.getScaledCost(),
                    chosen.getMatchScore()
            );
            meal.setFoodCategory(chosen.getFood().getFoodCategory());
            meal.setDietaryClassification(chosen.getFood().getDietaryClassification());
            meal.setCuisine(chosen.getFood().getCuisine());
            plan.putMeal(slot, meal);
            index++;
        }

        return plan;
    }

    private double getRemainingBudgetReserve(int slotIndex) {
        // Reserve minimum realistic cost for upcoming slots: Snack (~25), Lunch/Dinner (~55)
        double[] reservesAfterSlot = {155.0, 130.0, 75.0, 50.0, 0.0};
        if (slotIndex >= 0 && slotIndex < reservesAfterSlot.length) {
            return reservesAfterSlot[slotIndex];
        }
        return 0.0;
    }

    private ScoredFoodItem pickVariedAffordableCandidate(
            List<ScoredFoodItem> candidates,
            Set<Integer> usedFoodIds,
            Set<Integer> previousFoodIds,
            double runningCost,
            double dailyBudget,
            int slotIndex) {

        double remainingMinReserve = getRemainingBudgetReserve(slotIndex);

        // Collect all affordable unique items
        List<ScoredFoodItem> affordableUnique = new ArrayList<>();
        for (ScoredFoodItem s : candidates) {
            if (!usedFoodIds.contains(s.getFood().getId())
                    && (runningCost + s.getScaledCost() + remainingMinReserve) <= dailyBudget * 1.08) {
                affordableUnique.add(s);
            }
        }

        if (!affordableUnique.isEmpty()) {
            int topScore = affordableUnique.get(0).getMatchScore();
            List<ScoredFoodItem> freshPool = new ArrayList<>();
            List<ScoredFoodItem> nearTopPool = new ArrayList<>();

            for (ScoredFoodItem s : affordableUnique) {
                if (s.getMatchScore() >= topScore - 18) {
                    nearTopPool.add(s);
                    if (!previousFoodIds.contains(s.getFood().getId())) {
                        freshPool.add(s);
                    }
                }
            }

            // Prefer items NOT in the previous plan so Regenerate produces fresh meals
            List<ScoredFoodItem> pickPool = !freshPool.isEmpty() ? freshPool : nearTopPool;
            if (!pickPool.isEmpty()) {
                int bound = Math.min(4, pickPool.size());
                return pickPool.get(random.nextInt(bound));
            }
            return affordableUnique.get(0);
        }

        // Second pass: allow repeated food if unique ones exceed budget
        List<ScoredFoodItem> affordableAny = new ArrayList<>();
        for (ScoredFoodItem s : candidates) {
            if ((runningCost + s.getScaledCost() + remainingMinReserve) <= dailyBudget * 1.08) {
                affordableAny.add(s);
            }
        }
        if (!affordableAny.isEmpty()) {
            int bound = Math.min(3, affordableAny.size());
            return affordableAny.get(random.nextInt(bound));
        }

        // Third pass: pick the cheapest valid item (at 1.0x base serving if needed) if it fits remaining budget
        ScoredFoodItem cheapest = candidates.stream()
                .min(ScoredFoodItem.BY_PRICE_ASC)
                .orElse(null);

        if (cheapest != null) {
            if ((runningCost + cheapest.getScaledCost() + remainingMinReserve) <= dailyBudget * 1.12) {
                return cheapest;
            }
            if ((runningCost + cheapest.getFood().getPricePerServing()) <= dailyBudget * 1.12) {
                return new ScoredFoodItem(cheapest.getFood(), cheapest.getMatchScore(), 1.0, cheapest.getMatchReason());
            }
        }
        return null;
    }

    private String safeText(String val) {
        return (val == null || val.trim().isEmpty()) ? "None" : val.trim();
    }
}
