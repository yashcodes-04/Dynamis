/**
 * Date: 2026-12-07
 * Syllabus: Lecture 1 (Inheritance/Polymorphism), Lecture 8 (Comparable & Comparator)
 */
package com.gym.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class FoodItem extends NutritionEntity implements NutritionEntity.NutritionComputable, Comparable<FoodItem> {

    private String foodName;
    private String foodCategory;
    private String dietaryClassification; // Vegetarian, Non-Vegetarian, Eggetarian, Vegan
    private String cuisine;               // Indian, North Indian, South Indian, Continental, Mediterranean, Asian, Any
    private String mealSlot;              // Breakfast, Mid-Morning Snack, Lunch, Evening Snack, Dinner (comma-separated)
    private String servingSize;
    private int calories;
    private double protein;
    private double carbohydrates;
    private double fats;
    private double pricePerServing;
    private String allergenTags;

    public static final Comparator<FoodItem> BY_NAME_ASC =
            (a, b) -> a.getFoodName().compareToIgnoreCase(b.getFoodName());

    public static final Comparator<FoodItem> BY_CALORIES_ASC =
            (a, b) -> Integer.compare(a.getCalories(), b.getCalories());

    public static final Comparator<FoodItem> BY_CALORIES_DESC =
            (a, b) -> Integer.compare(b.getCalories(), a.getCalories());

    public static final Comparator<FoodItem> BY_PROTEIN_DESC =
            (a, b) -> Double.compare(b.getProtein(), a.getProtein());

    public static final Comparator<FoodItem> BY_PRICE_ASC =
            (a, b) -> Double.compare(a.getPricePerServing(), b.getPricePerServing());

    public FoodItem() {
    }

    public FoodItem(int id, String foodName, String foodCategory, String dietaryClassification,
                    String cuisine, String mealSlot, String servingSize, int calories,
                    double protein, double carbohydrates, double fats, double pricePerServing,
                    String allergenTags) {
        super(id);
        this.foodName = foodName;
        this.foodCategory = foodCategory;
        this.dietaryClassification = dietaryClassification;
        this.cuisine = cuisine;
        this.mealSlot = mealSlot;
        this.servingSize = servingSize;
        this.calories = calories;
        this.protein = protein;
        this.carbohydrates = carbohydrates;
        this.fats = fats;
        this.pricePerServing = pricePerServing;
        this.allergenTags = allergenTags != null ? allergenTags : "none";
    }

    @Override
    public int compareTo(FoodItem other) {
        if (other == null) {
            return 1;
        }
        return this.foodName.compareToIgnoreCase(other.foodName);
    }

    @Override
    public String getSummaryLine() {
        return foodName + " (" + servingSize + ") - " + calories + " kcal | P:"
                + String.format("%.1f", protein) + "g | Rs." + String.format("%.0f", pricePerServing);
    }

    public String getFoodName() { return foodName; }
    public void setFoodName(String foodName) { this.foodName = foodName; }

    public String getFoodCategory() { return foodCategory; }
    public void setFoodCategory(String foodCategory) { this.foodCategory = foodCategory; }

    public String getDietaryClassification() { return dietaryClassification; }
    public void setDietaryClassification(String dietaryClassification) { this.dietaryClassification = dietaryClassification; }

    public String getCuisine() { return cuisine; }
    public void setCuisine(String cuisine) { this.cuisine = cuisine; }

    public String getMealSlot() { return mealSlot; }
    public void setMealSlot(String mealSlot) { this.mealSlot = mealSlot; }

    public String getServingSize() { return servingSize; }
    public void setServingSize(String servingSize) { this.servingSize = servingSize; }

    @Override
    public int getCalories() { return calories; }
    public void setCalories(int calories) { this.calories = calories; }

    @Override
    public double getProtein() { return protein; }
    public void setProtein(double protein) { this.protein = protein; }

    @Override
    public double getCarbohydrates() { return carbohydrates; }
    public void setCarbohydrates(double carbohydrates) { this.carbohydrates = carbohydrates; }

    @Override
    public double getFats() { return fats; }
    public void setFats(double fats) { this.fats = fats; }

    public double getPricePerServing() { return pricePerServing; }
    public void setPricePerServing(double pricePerServing) { this.pricePerServing = pricePerServing; }

    @Override
    public double getEstimatedCost() { return pricePerServing; }

    public String getAllergenTags() { return allergenTags; }
    public void setAllergenTags(String allergenTags) { this.allergenTags = allergenTags; }

    public boolean supportsSlot(String slot) {
        if (slot == null || mealSlot == null) {
            return false;
        }
        return mealSlot.toLowerCase().contains(slot.trim().toLowerCase());
    }

    /**
     * Seeds common Indian and international fitness foods including Paneer, Dal, Eggs,
     * Chicken, Oats, Rice, Roti, Vegetables, and Fruits.
     */
    public static List<FoodItem> getDefaultFoodSeed() {
        List<FoodItem> foods = new ArrayList<>();

        // BREAKFAST OPTIONS
        foods.add(new FoodItem(0, "Masala Oats & Mixed Vegetables Bowl", "Oats & Grains", "Vegan", "Indian",
                "Breakfast", "1 bowl (65g oats + veggies)", 285, 10.5, 46.0, 6.0, 35.0, "gluten"));
        foods.add(new FoodItem(0, "Rolled Oats with Whey/Soy Milk & Banana", "Oats & Fruits", "Vegan", "Continental",
                "Breakfast", "1 bowl (250ml)", 330, 14.0, 52.0, 7.0, 55.0, "soy,gluten"));
        foods.add(new FoodItem(0, "Rolled Oats with Curd, Fruits & Chia", "Oats & Dairy", "Vegetarian", "Any",
                "Breakfast", "1 bowl (220g)", 320, 14.0, 46.0, 8.5, 50.0, "dairy,gluten"));
        foods.add(new FoodItem(0, "Boiled Eggs & Whole Wheat Toast", "Eggs & Grains", "Eggetarian", "Continental",
                "Breakfast", "3 eggs + 2 wheat toasts", 340, 21.0, 28.0, 15.0, 45.0, "egg,gluten"));
        foods.add(new FoodItem(0, "Egg Bhurji with 2 Wheat Rotis & Salad", "Eggs & Roti", "Eggetarian", "North Indian",
                "Breakfast,Dinner", "3 eggs + 2 rotis", 390, 23.0, 38.0, 16.0, 55.0, "egg,gluten"));
        foods.add(new FoodItem(0, "Paneer Besan Chilla with Mint Chutney", "Paneer & Lentils", "Vegetarian", "Indian",
                "Breakfast", "2 chillas (180g)", 350, 20.0, 30.0, 16.0, 60.0, "dairy"));
        foods.add(new FoodItem(0, "Idli, Dal Sambar & Steamed Veggies", "Dal & Grains", "Vegan", "South Indian",
                "Breakfast", "3 idlis + 1 bowl sambar", 295, 11.0, 52.0, 4.0, 45.0, "none"));
        foods.add(new FoodItem(0, "Poha with Roasted Peanuts & Fresh Fruits", "Grains & Fruits", "Vegan", "Indian",
                "Breakfast", "1 plate (200g) + 1 apple", 310, 9.5, 52.0, 7.5, 35.0, "nuts,peanut"));
        foods.add(new FoodItem(0, "Chicken Keema Omelette with Toast", "Chicken & Eggs", "Non-Vegetarian", "Continental",
                "Breakfast", "2 eggs + 100g chicken + 1 toast", 385, 34.0, 16.0, 19.0, 95.0, "egg,gluten"));
        foods.add(new FoodItem(0, "Moong Dal Chilla with Tofu & Greens", "Dal & Vegetables", "Vegan", "Indian",
                "Breakfast", "2 stuffed chillas", 315, 20.0, 34.0, 9.5, 50.0, "soy"));

        // MID-MORNING & EVENING SNACKS
        foods.add(new FoodItem(0, "Fresh Seasonal Fruits Salad (Apple & Papaya)", "Fruits", "Vegan", "Any",
                "Mid-Morning Snack,Evening Snack", "1 bowl (220g)", 140, 2.0, 34.0, 0.5, 35.0, "none"));
        foods.add(new FoodItem(0, "Banana & Roasted Peanuts", "Fruits & Nuts", "Vegan", "Any",
                "Mid-Morning Snack,Evening Snack", "1 banana + 20g peanuts", 215, 7.5, 31.0, 8.5, 25.0, "nuts,peanut"));
        foods.add(new FoodItem(0, "Greek Yogurt / Fresh Dahi with Berries", "Dairy & Fruits", "Vegetarian", "Any",
                "Mid-Morning Snack,Evening Snack", "1 cup (180g)", 170, 12.5, 16.0, 5.5, 45.0, "dairy"));
        foods.add(new FoodItem(0, "Sprouted Moong Dal & Vegetable Chaat", "Dal & Vegetables", "Vegan", "Indian",
                "Mid-Morning Snack,Evening Snack", "1 bowl (160g)", 180, 12.0, 29.0, 2.0, 30.0, "none"));
        foods.add(new FoodItem(0, "Boiled Egg Whites & Cucumber Sticks", "Eggs & Vegetables", "Eggetarian", "Any",
                "Mid-Morning Snack,Evening Snack", "4 egg whites + 1 cucumber", 115, 18.0, 5.0, 1.0, 35.0, "egg"));
        foods.add(new FoodItem(0, "Grilled Paneer Tikka Bites", "Paneer", "Vegetarian", "North Indian",
                "Mid-Morning Snack,Evening Snack", "120g paneer cubes", 265, 18.5, 6.0, 18.5, 75.0, "dairy"));
        foods.add(new FoodItem(0, "Roasted Chickpeas & Steamed Corn Bowl", "Legumes & Vegetables", "Vegan", "Indian",
                "Mid-Morning Snack,Evening Snack", "50g chana + 80g corn", 205, 10.0, 35.0, 3.0, 30.0, "none"));
        foods.add(new FoodItem(0, "Tandoori Chicken Tikka Bites", "Chicken", "Non-Vegetarian", "North Indian",
                "Mid-Morning Snack,Evening Snack", "130g chicken breast", 230, 32.0, 4.0, 9.0, 90.0, "dairy"));
        foods.add(new FoodItem(0, "Oats & Fruit Dry-Fruit Smoothie", "Oats & Fruits", "Vegan", "Continental",
                "Mid-Morning Snack,Evening Snack", "1 glass (300ml)", 245, 9.0, 40.0, 6.0, 55.0, "nuts,gluten"));
        foods.add(new FoodItem(0, "Roasted Makhana & Almonds Mix", "Snacks & Nuts", "Vegan", "Indian",
                "Mid-Morning Snack,Evening Snack", "35g bowl", 185, 6.0, 21.0, 9.0, 50.0, "nuts"));

        // LUNCH & DINNER OPTIONS
        foods.add(new FoodItem(0, "Paneer Bhurji, 2 Wheat Rotis & Mixed Vegetables", "Paneer & Roti", "Vegetarian", "North Indian",
                "Lunch,Dinner", "150g paneer + 2 rotis + veggies", 515, 26.0, 52.0, 21.0, 90.0, "dairy,gluten"));
        foods.add(new FoodItem(0, "Yellow Dal Tadka, Steamed Rice & Sautéed Vegetables", "Dal & Rice", "Vegan", "Indian",
                "Lunch,Dinner", "1 bowl dal + 150g rice + veggies", 460, 16.0, 76.0, 9.0, 55.0, "none"));
        foods.add(new FoodItem(0, "Palak Paneer, 2 Multigrain Rotis & Green Salad", "Paneer & Roti", "Vegetarian", "North Indian",
                "Lunch,Dinner", "1 bowl palak paneer + 2 rotis", 455, 22.0, 44.0, 20.0, 85.0, "dairy,gluten"));
        foods.add(new FoodItem(0, "Grilled Chicken Breast, Steamed Rice & Broccoli", "Chicken & Rice", "Non-Vegetarian", "Continental",
                "Lunch,Dinner", "180g chicken + 150g rice + greens", 495, 44.0, 48.0, 11.0, 120.0, "none"));
        foods.add(new FoodItem(0, "Home-Style Chicken Curry, 2 Rotis & Vegetables", "Chicken & Roti", "Non-Vegetarian", "Indian",
                "Lunch,Dinner", "180g chicken + 2 rotis + salad", 530, 38.0, 48.0, 19.0, 115.0, "gluten"));
        foods.add(new FoodItem(0, "Masala Egg Curry, Rice & Stir-Fry Vegetables", "Eggs & Rice", "Eggetarian", "Indian",
                "Lunch,Dinner", "3 eggs + 150g rice + veggies", 475, 22.5, 56.0, 17.0, 65.0, "egg"));
        foods.add(new FoodItem(0, "Rajma Dal Masala, Rice & Cucumber Salad", "Dal & Rice", "Vegan", "North Indian",
                "Lunch,Dinner", "1 bowl rajma + 150g rice", 480, 18.0, 78.0, 8.0, 60.0, "none"));
        foods.add(new FoodItem(0, "Soya Chunks Masala, 2 Wheat Rotis & Vegetables", "Protein & Roti", "Vegan", "Indian",
                "Lunch,Dinner", "60g soya + 2 rotis + veggies", 440, 32.0, 56.0, 7.5, 50.0, "soy,gluten"));
        foods.add(new FoodItem(0, "Tofu & Mixed Vegetables Stir-Fry with Rice", "Tofu & Rice", "Vegan", "Asian",
                "Lunch,Dinner", "150g tofu + 150g rice + veggies", 425, 22.0, 54.0, 12.0, 90.0, "soy"));
        foods.add(new FoodItem(0, "Grilled Fish Fillet, Herb Rice & Roasted Veggies", "Fish & Rice", "Non-Vegetarian", "Mediterranean",
                "Lunch,Dinner", "180g fish + 140g rice + veggies", 460, 40.0, 42.0, 13.0, 140.0, "fish"));
        foods.add(new FoodItem(0, "Curd Rice with Cucumber, Pomegranate & Veggies", "Dairy & Rice", "Vegetarian", "South Indian",
                "Lunch,Dinner", "250g curd rice + sautéed veggies", 395, 13.0, 62.0, 9.5, 50.0, "dairy"));
        foods.add(new FoodItem(0, "Moong Dal Khichdi with Roasted Vegetables", "Dal & Rice", "Vegan", "Indian",
                "Lunch,Dinner", "1 large bowl (300g)", 410, 15.0, 68.0, 7.0, 50.0, "none"));
        foods.add(new FoodItem(0, "Grilled Chicken & Greens Low-Carb Salad Bowl", "Chicken & Vegetables", "Non-Vegetarian", "Continental",
                "Lunch,Dinner", "180g chicken + fresh greens", 375, 42.0, 14.0, 16.0, 130.0, "none"));
        foods.add(new FoodItem(0, "Fresh Paneer & Roasted Vegetables Salad Bowl", "Paneer & Vegetables", "Vegetarian", "Mediterranean",
                "Lunch,Dinner", "150g paneer + greens + olive oil", 365, 21.0, 20.0, 22.0, 85.0, "dairy"));

        return foods;
    }
}
