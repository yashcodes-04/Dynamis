/**
 * Date: 2026-12-07
 * Syllabus: Lecture 5-8 (HashSet, HashMap, PriorityQueue, Iterator, Comparator),
 *           Lecture 21-24 (Lambdas, Functional Interfaces, Method References, Streams, Generics)
 */
package com.gym.service;

import com.gym.model.FoodItem;
import com.gym.model.MemberDietPreference;
import com.gym.model.ScoredFoodItem;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.stream.Collectors;

public class DietRecommendationService {

    /**
     * Lecture 21-22: Custom Functional Interface for rule-based food filtering.
     */
    @FunctionalInterface
    public interface FoodEligibilityRule {
        boolean isEligible(FoodItem food, MemberDietPreference pref);
    }

    /**
     * Lecture 24: Generic container holding ranked/paginated recommendation results.
     */
    public static class RankedRecommendationSet<T> {
        private final List<T> items;
        private final int totalCandidates;

        public RankedRecommendationSet(List<T> items, int totalCandidates) {
            this.items = items;
            this.totalCandidates = totalCandidates;
        }

        public List<T> getItems() { return items; }
        public int getTotalCandidates() { return totalCandidates; }
    }

    private final FoodEligibilityRule dietaryRule = (food, pref) -> matchesDietaryPreference(food, pref.getDietaryPreference());

    /**
     * Checks strict dietary classification compatibility.
     */
    public boolean matchesDietaryPreference(FoodItem food, String dietaryPref) {
        if (food == null || food.getDietaryClassification() == null) {
            return false;
        }
        String foodType = food.getDietaryClassification().trim();
        String pref = dietaryPref != null ? dietaryPref.trim() : "Non-Vegetarian";

        if ("Vegan".equalsIgnoreCase(pref)) {
            return "Vegan".equalsIgnoreCase(foodType);
        } else if ("Vegetarian".equalsIgnoreCase(pref)) {
            return "Vegetarian".equalsIgnoreCase(foodType) || "Vegan".equalsIgnoreCase(foodType);
        } else if ("Eggetarian".equalsIgnoreCase(pref)) {
            return "Eggetarian".equalsIgnoreCase(foodType)
                    || "Vegetarian".equalsIgnoreCase(foodType)
                    || "Vegan".equalsIgnoreCase(foodType);
        }
        return true; // Non-Vegetarian accepts all classes
    }

    /**
     * Hard exclusion check for allergens and disliked foods using HashSet tokens.
     */
    public boolean hasAllergenOrDislike(FoodItem food, Set<String> allergies, Set<String> dislikes) {
        String name = food.getFoodName() != null ? food.getFoodName().toLowerCase() : "";
        String cat = food.getFoodCategory() != null ? food.getFoodCategory().toLowerCase() : "";
        String tags = food.getAllergenTags() != null ? food.getAllergenTags().toLowerCase() : "";

        for (String allergy : allergies) {
            if (name.contains(allergy) || cat.contains(allergy) || tags.contains(allergy)) {
                return true;
            }
            if (("milk".equals(allergy) || "lactose".equals(allergy)) && tags.contains("dairy")) {
                return true;
            }
        }
        for (String dislike : dislikes) {
            if (name.contains(dislike) || cat.contains(dislike)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Filters foods for a target meal slot using Stream API + Iterator hard-exclusion.
     */
    public List<FoodItem> filterEligibleFoodsForSlot(List<FoodItem> allFoods, MemberDietPreference pref, String mealSlot) {
        if (allFoods == null || allFoods.isEmpty() || pref == null) {
            return new ArrayList<>();
        }

        // Step 1: Stream filter for meal slot and strict dietary classification (Lectures 21-23)
        List<FoodItem> slotCandidates = allFoods.stream()
                .filter(food -> food.supportsSlot(mealSlot))
                .filter(food -> dietaryRule.isEligible(food, pref))
                .distinct()
                .collect(Collectors.toList());

        // Step 2: Hard-exclude allergens & dislikes via Iterator.remove() (Lecture 6-7)
        Set<String> allergies = pref.getAllergySet();
        Set<String> dislikes = pref.getDislikedSet();
        Iterator<FoodItem> iterator = slotCandidates.iterator();
        while (iterator.hasNext()) {
            FoodItem item = iterator.next();
            if (hasAllergenOrDislike(item, allergies, dislikes)) {
                iterator.remove();
            }
        }
        return slotCandidates;
    }

    /**
     * Computes optimal serving multiplier (0.75x, 1.0x, 1.25x, 1.5x, 1.75x) to match slot calorie target
     * while trying to respect slot budget share.
     */
    public double chooseServingMultiplier(FoodItem food, int slotCalorieTarget, double slotBudgetShare) {
        double[] options = {0.75, 1.0, 1.25, 1.5, 1.75};
        double bestMultiplier = 1.0;
        double bestDistance = Double.MAX_VALUE;

        for (double mult : options) {
            double projectedCost = food.getPricePerServing() * mult;
            if (projectedCost > slotBudgetShare * 1.45 && mult > 1.0) {
                continue;
            }
            int projectedCal = (int) Math.round(food.getCalories() * mult);
            double distance = Math.abs(projectedCal - slotCalorieTarget);
            if (distance < bestDistance) {
                bestDistance = distance;
                bestMultiplier = mult;
            }
        }
        return bestMultiplier;
    }

    /**
     * Strictly checks whether a food matches a chosen Food Category focus without bleeding
     * Egg, Chicken, or Fish items into Oats & Whole Grains or Vegetables & Fruits.
     */
    public boolean matchesCategoryFocus(FoodItem food, String categoryFocus) {
        if (categoryFocus == null || categoryFocus.trim().isEmpty()
                || "All Categories".equalsIgnoreCase(categoryFocus.trim())
                || "All Meals".equalsIgnoreCase(categoryFocus.trim())) {
            return true;
        }
        String cat = food.getFoodCategory() != null ? food.getFoodCategory().trim().toLowerCase() : "";
        String focus = categoryFocus.trim().toLowerCase();

        if (focus.contains("chicken") || focus.contains("fish")) {
            return cat.contains("chicken") || cat.contains("fish");
        } else if (focus.contains("egg")) {
            return cat.equals("eggs") || (cat.contains("egg") && !cat.contains("chicken") && !cat.contains("fish"));
        } else if (focus.contains("paneer") || focus.contains("dairy")) {
            return cat.contains("paneer") || cat.contains("dairy");
        } else if (focus.contains("dal") || focus.contains("legume")) {
            return cat.contains("dal") || cat.contains("legume");
        } else if (focus.contains("oats") || focus.contains("grain")) {
            return (cat.contains("oats") || cat.contains("grain"))
                    && !cat.contains("egg") && !cat.contains("chicken") && !cat.contains("fish");
        } else if (focus.contains("fruit") || focus.contains("vegetable")) {
            return (cat.contains("fruit") || cat.contains("vegetable"))
                    && !cat.contains("egg") && !cat.contains("chicken") && !cat.contains("fish");
        }
        return cat.equalsIgnoreCase(focus);
    }

    /**
     * Rule-based preference matching score (0-100).
     */
    public ScoredFoodItem scoreFoodItem(FoodItem food, MemberDietPreference pref, int slotCalorieTarget, double slotBudgetShare) {
        int score = 0;
        StringBuilder reason = new StringBuilder();

        // 1. Dietary category alignment (up to 24 pts) so Non-Veg/Eggetarian/Vegetarian members get their real category prioritized
        String prefDiet = pref.getDietaryPreference() != null ? pref.getDietaryPreference().trim() : "Vegetarian";
        String foodDiet = food.getDietaryClassification() != null ? food.getDietaryClassification().trim() : "Vegan";
        if ("Non-Vegetarian".equalsIgnoreCase(prefDiet)) {
            if ("Non-Vegetarian".equalsIgnoreCase(foodDiet)) {
                score += 24;
                reason.append("Non-Veg match");
            } else if ("Eggetarian".equalsIgnoreCase(foodDiet)) {
                score += 14;
            } else {
                score += 2;
            }
        } else if ("Eggetarian".equalsIgnoreCase(prefDiet)) {
            if ("Eggetarian".equalsIgnoreCase(foodDiet)) {
                score += 24;
                reason.append("Eggetarian match");
            } else if ("Vegetarian".equalsIgnoreCase(foodDiet)) {
                score += 10;
            } else {
                score += 4;
            }
        } else if ("Vegetarian".equalsIgnoreCase(prefDiet)) {
            if ("Vegetarian".equalsIgnoreCase(foodDiet)) {
                score += 22;
                reason.append("Vegetarian match");
            } else {
                score += 12;
            }
        } else {
            score += 22;
            reason.append("Vegan match");
        }

        // 2. Food Category Focus match (up to 20 pts)
        String catFocus = pref.getPreferredCategory();
        if (catFocus == null || "All Categories".equalsIgnoreCase(catFocus.trim())) {
            score += 10;
        } else if (matchesCategoryFocus(food, catFocus)) {
            score += 20;
            reason.append(", Category match");
        } else {
            score += 2;
        }

        // 3. Cuisine match (up to 18 pts)
        String prefCuisine = pref.getPreferredCuisine() != null ? pref.getPreferredCuisine().trim() : "Any";
        String foodCuisine = food.getCuisine() != null ? food.getCuisine().trim() : "Any";
        if ("Any".equalsIgnoreCase(prefCuisine) || "Any".equalsIgnoreCase(foodCuisine)) {
            score += 13;
        } else if (prefCuisine.equalsIgnoreCase(foodCuisine)
                || ("Indian".equalsIgnoreCase(prefCuisine) && foodCuisine.toLowerCase().contains("indian"))) {
            score += 18;
            reason.append(", Matches ").append(prefCuisine).append(" cuisine");
        } else {
            score += 5;
        }

        double multiplier = chooseServingMultiplier(food, slotCalorieTarget, slotBudgetShare);
        int scaledCal = (int) Math.round(food.getCalories() * multiplier);
        double scaledProtein = food.getProtein() * multiplier;
        double scaledCost = food.getPricePerServing() * multiplier;

        // 4. Calorie fit closeness (up to 16 pts)
        int calDiff = Math.abs(scaledCal - slotCalorieTarget);
        if (calDiff <= 45) {
            score += 16;
            reason.append(", Exact calorie fit");
        } else if (calDiff <= 110) {
            score += 12;
        } else if (calDiff <= 180) {
            score += 7;
        } else {
            score += 3;
        }

        // 5. Protein & Goal priority (up to 14 pts)
        boolean highProteinGoal = "High-Protein".equalsIgnoreCase(pref.getMacroPreference())
                || CalorieCalculatorService.GOAL_MUSCLE.equalsIgnoreCase(pref.getFitnessGoal())
                || CalorieCalculatorService.GOAL_RECOMP.equalsIgnoreCase(pref.getFitnessGoal());

        double proteinCalRatio = scaledCal > 0 ? (scaledProtein * 4.0) / scaledCal : 0.0;
        if (highProteinGoal) {
            if (proteinCalRatio >= 0.25) {
                score += 14;
                reason.append(", High protein");
            } else if (proteinCalRatio >= 0.16) {
                score += 10;
            } else {
                score += 4;
            }
        } else {
            if (proteinCalRatio >= 0.14 && proteinCalRatio <= 0.32) {
                score += 14;
            } else {
                score += 8;
            }
        }

        // 6. Budget fit (up to 8 pts)
        if (scaledCost <= slotBudgetShare * 1.15) {
            score += 8;
        } else if (scaledCost <= slotBudgetShare * 1.4) {
            score += 5;
        } else {
            score += 1;
        }

        return new ScoredFoodItem(food, Math.min(100, score), multiplier, reason.toString());
    }

    /**
     * Ranks all eligible candidates using PriorityQueue & Stream API (filter, map, sorted, skip, limit).
     */
    public RankedRecommendationSet<ScoredFoodItem> rankFoodsForSlot(
            List<FoodItem> allFoods,
            MemberDietPreference pref,
            String mealSlot,
            int slotCalorieTarget,
            double slotBudgetShare,
            Comparator<ScoredFoodItem> customComparator,
            int skip,
            int limit) {

        List<FoodItem> eligible = filterEligibleFoodsForSlot(allFoods, pref, mealSlot);

        // PriorityQueue orders elements naturally by preference score descending (Lecture 6-7 & 8)
        PriorityQueue<ScoredFoodItem> pq = new PriorityQueue<>();
        eligible.stream()
                .map(food -> scoreFoodItem(food, pref, slotCalorieTarget, slotBudgetShare))
                .forEach(pq::offer);

        List<ScoredFoodItem> allScored = new ArrayList<>();
        while (!pq.isEmpty()) {
            allScored.add(pq.poll());
        }

        Comparator<ScoredFoodItem> sortComp = customComparator != null
                ? customComparator
                : ScoredFoodItem.BY_MATCH_SCORE_DESC;

        List<ScoredFoodItem> paged = allScored.stream()
                .sorted(sortComp)
                .skip(Math.max(0, skip))
                .limit(limit > 0 ? limit : allScored.size())
                .collect(Collectors.toList());

        return new RankedRecommendationSet<>(paged, allScored.size());
    }
}
