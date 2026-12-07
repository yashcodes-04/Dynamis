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
        foods.add(new FoodItem(0, "Masala Oats & Mixed Vegetables Bowl", "Oats & Whole Grains", "Vegan", "Indian",
                "Breakfast", "1 bowl (65g oats + veggies)", 285, 10.5, 46.0, 6.0, 35.0, "gluten"));
        foods.add(new FoodItem(0, "Rolled Oats with Soy Milk & Banana", "Oats & Whole Grains", "Vegan", "Continental",
                "Breakfast", "1 bowl (250ml)", 330, 14.0, 52.0, 7.0, 45.0, "soy,gluten"));
        foods.add(new FoodItem(0, "Overnight Chia Oats & Apple Bowl", "Oats & Whole Grains", "Vegan", "Any",
                "Breakfast,Mid-Morning Snack", "1 bowl (220g)", 305, 10.0, 50.0, 7.0, 45.0, "gluten"));
        foods.add(new FoodItem(0, "Rolled Oats with Curd, Fruits & Chia", "Paneer & Dairy", "Vegetarian", "Any",
                "Breakfast", "1 bowl (220g)", 320, 14.0, 46.0, 8.5, 45.0, "dairy,gluten"));
        foods.add(new FoodItem(0, "Vegetable Daliya & Paneer Cubes", "Paneer & Dairy", "Vegetarian", "Indian",
                "Breakfast", "1 bowl + 80g paneer", 360, 19.0, 42.0, 12.0, 50.0, "dairy,gluten"));
        foods.add(new FoodItem(0, "Boiled Eggs & Whole Wheat Toast", "Eggs", "Eggetarian", "Continental",
                "Breakfast", "3 eggs + 2 wheat toasts", 340, 21.0, 28.0, 15.0, 45.0, "egg,gluten"));
        foods.add(new FoodItem(0, "Oats Omelette with Spinach & Tomato", "Eggs", "Eggetarian", "Any",
                "Breakfast", "3 eggs + 40g oats + veggies", 355, 22.0, 28.0, 16.0, 45.0, "egg,gluten"));
        foods.add(new FoodItem(0, "Egg Bhurji with 2 Wheat Rotis & Salad", "Eggs", "Eggetarian", "North Indian",
                "Breakfast,Dinner", "3 eggs + 2 rotis", 390, 23.0, 38.0, 16.0, 50.0, "egg,gluten"));
        foods.add(new FoodItem(0, "Paneer Besan Chilla with Mint Chutney", "Paneer & Dairy", "Vegetarian", "Indian",
                "Breakfast", "2 chillas (180g)", 350, 20.0, 30.0, 16.0, 55.0, "dairy"));
        foods.add(new FoodItem(0, "Idli, Dal Sambar & Steamed Veggies", "Dal & Legumes", "Vegan", "South Indian",
                "Breakfast", "3 idlis + 1 bowl sambar", 295, 11.0, 52.0, 4.0, 40.0, "none"));
        foods.add(new FoodItem(0, "Poha with Roasted Peanuts & Fresh Fruits", "Oats & Whole Grains", "Vegan", "Indian",
                "Breakfast", "1 plate (200g) + 1 apple", 310, 9.5, 52.0, 7.5, 35.0, "nuts,peanut"));
        foods.add(new FoodItem(0, "Chicken Keema Omelette with Toast", "Chicken & Fish", "Non-Vegetarian", "Continental",
                "Breakfast", "2 eggs + 100g chicken + 1 toast", 385, 34.0, 16.0, 19.0, 75.0, "egg,gluten"));
        foods.add(new FoodItem(0, "Chicken Breast & Herb Egg Scramble", "Chicken & Fish", "Non-Vegetarian", "Continental",
                "Breakfast", "100g chicken + 2 eggs + greens", 355, 36.0, 8.0, 18.0, 75.0, "egg"));
        foods.add(new FoodItem(0, "Spiced Chicken Keema & 2 Wheat Rotis", "Chicken & Fish", "Non-Vegetarian", "Indian",
                "Breakfast,Dinner", "120g chicken + 2 rotis", 420, 32.0, 40.0, 13.0, 75.0, "gluten"));
        foods.add(new FoodItem(0, "Moong Dal Chilla with Tofu & Greens", "Dal & Legumes", "Vegan", "Indian",
                "Breakfast", "2 stuffed chillas", 315, 20.0, 34.0, 9.5, 45.0, "soy"));

        // MID-MORNING & EVENING SNACKS
        foods.add(new FoodItem(0, "Fresh Seasonal Fruits Salad (Apple & Papaya)", "Vegetables & Fruits", "Vegan", "Any",
                "Mid-Morning Snack,Evening Snack", "1 bowl (220g)", 140, 2.0, 34.0, 0.5, 30.0, "none"));
        foods.add(new FoodItem(0, "Banana & Roasted Peanuts", "Vegetables & Fruits", "Vegan", "Any",
                "Mid-Morning Snack,Evening Snack", "1 banana + 20g peanuts", 215, 7.5, 31.0, 8.5, 25.0, "nuts,peanut"));
        foods.add(new FoodItem(0, "Greek Yogurt / Fresh Dahi with Berries", "Paneer & Dairy", "Vegetarian", "Any",
                "Mid-Morning Snack,Evening Snack", "1 cup (180g)", 170, 12.5, 16.0, 5.5, 40.0, "dairy"));
        foods.add(new FoodItem(0, "Sprouted Moong Dal & Vegetable Chaat", "Dal & Legumes", "Vegan", "Indian",
                "Mid-Morning Snack,Evening Snack", "1 bowl (160g)", 180, 12.0, 29.0, 2.0, 30.0, "none"));
        foods.add(new FoodItem(0, "Boiled Egg Whites & Cucumber Sticks", "Eggs", "Eggetarian", "Any",
                "Mid-Morning Snack,Evening Snack", "4 egg whites + 1 cucumber", 115, 18.0, 5.0, 1.0, 35.0, "egg"));
        foods.add(new FoodItem(0, "Masala Boiled Eggs & Apple Slices", "Eggs", "Eggetarian", "Indian",
                "Mid-Morning Snack,Evening Snack", "2 whole eggs + 1 apple", 215, 13.5, 21.0, 10.0, 40.0, "egg"));
        foods.add(new FoodItem(0, "Grilled Paneer Tikka Bites", "Paneer & Dairy", "Vegetarian", "North Indian",
                "Mid-Morning Snack,Evening Snack", "120g paneer cubes", 265, 18.5, 6.0, 18.5, 65.0, "dairy"));
        foods.add(new FoodItem(0, "Paneer & Cucumber Mint Salad Cup", "Paneer & Dairy", "Vegetarian", "Indian",
                "Mid-Morning Snack,Evening Snack", "100g paneer + cucumber", 220, 16.0, 7.0, 14.0, 55.0, "dairy"));
        foods.add(new FoodItem(0, "Roasted Chickpeas & Steamed Corn Bowl", "Dal & Legumes", "Vegan", "Indian",
                "Mid-Morning Snack,Evening Snack", "50g chana + 80g corn", 205, 10.0, 35.0, 3.0, 30.0, "none"));
        foods.add(new FoodItem(0, "Tandoori Chicken Tikka Bites", "Chicken & Fish", "Non-Vegetarian", "North Indian",
                "Mid-Morning Snack,Evening Snack", "120g chicken breast", 215, 30.0, 4.0, 8.0, 70.0, "dairy"));
        foods.add(new FoodItem(0, "Pepper Shredded Chicken & Greens Cup", "Chicken & Fish", "Non-Vegetarian", "Any",
                "Mid-Morning Snack,Evening Snack", "110g chicken + veggies", 190, 27.0, 5.0, 6.5, 65.0, "none"));
        foods.add(new FoodItem(0, "Oats & Fruit Energy Smoothie", "Oats & Whole Grains", "Vegan", "Continental",
                "Mid-Morning Snack,Evening Snack", "1 glass (300ml)", 245, 9.0, 40.0, 6.0, 45.0, "nuts,gluten"));
        foods.add(new FoodItem(0, "Roasted Makhana & Almonds Mix", "Vegetables & Fruits", "Vegan", "Indian",
                "Mid-Morning Snack,Evening Snack", "35g bowl", 185, 6.0, 21.0, 9.0, 45.0, "nuts"));

        // LUNCH & DINNER OPTIONS
        foods.add(new FoodItem(0, "Paneer Bhurji, 2 Wheat Rotis & Mixed Vegetables", "Paneer & Dairy", "Vegetarian", "North Indian",
                "Lunch,Dinner", "150g paneer + 2 rotis + veggies", 515, 26.0, 52.0, 21.0, 75.0, "dairy,gluten"));
        foods.add(new FoodItem(0, "Matar Paneer, Jeera Rice & Cucumber Salad", "Paneer & Dairy", "Vegetarian", "North Indian",
                "Lunch,Dinner", "140g paneer + 150g rice + salad", 500, 23.0, 56.0, 19.0, 75.0, "dairy"));
        foods.add(new FoodItem(0, "Yellow Dal Tadka, Steamed Rice & Sautéed Vegetables", "Dal & Legumes", "Vegan", "Indian",
                "Lunch,Dinner", "1 bowl dal + 150g rice + veggies", 460, 16.0, 76.0, 9.0, 50.0, "none"));
        foods.add(new FoodItem(0, "Palak Paneer, 2 Multigrain Rotis & Green Salad", "Paneer & Dairy", "Vegetarian", "North Indian",
                "Lunch,Dinner", "1 bowl palak paneer + 2 rotis", 455, 22.0, 44.0, 20.0, 70.0, "dairy,gluten"));
        foods.add(new FoodItem(0, "Grilled Chicken Breast, Steamed Rice & Broccoli", "Chicken & Fish", "Non-Vegetarian", "Continental",
                "Lunch,Dinner", "160g chicken + 150g rice + greens", 475, 40.0, 48.0, 10.0, 90.0, "none"));
        foods.add(new FoodItem(0, "Home-Style Chicken Curry, 2 Rotis & Vegetables", "Chicken & Fish", "Non-Vegetarian", "Indian",
                "Lunch,Dinner", "160g chicken + 2 rotis + salad", 505, 35.0, 48.0, 17.0, 85.0, "gluten"));
        foods.add(new FoodItem(0, "Pepper Chicken Stir-Fry, Brown Rice & Veggies", "Chicken & Fish", "Non-Vegetarian", "Asian",
                "Lunch,Dinner", "160g chicken + 140g rice + veggies", 465, 38.0, 46.0, 12.0, 90.0, "soy"));
        foods.add(new FoodItem(0, "Chicken & Dal Protein Bowl with 2 Rotis", "Chicken & Fish", "Non-Vegetarian", "North Indian",
                "Lunch,Dinner", "130g chicken + 1 cup dal + 2 rotis", 510, 38.0, 54.0, 13.0, 85.0, "gluten"));
        foods.add(new FoodItem(0, "Masala Egg Curry, Rice & Stir-Fry Vegetables", "Eggs", "Eggetarian", "Indian",
                "Lunch,Dinner", "3 eggs + 150g rice + veggies", 475, 22.5, 56.0, 17.0, 60.0, "egg"));
        foods.add(new FoodItem(0, "Rajma Dal Masala, Rice & Cucumber Salad", "Dal & Legumes", "Vegan", "North Indian",
                "Lunch,Dinner", "1 bowl rajma + 150g rice", 480, 18.0, 78.0, 8.0, 55.0, "none"));
        foods.add(new FoodItem(0, "Chana Dal Masala, 2 Rotis & Stir-Fry Veggies", "Dal & Legumes", "Vegan", "Indian",
                "Lunch,Dinner", "1 bowl chana + 2 rotis + veggies", 445, 17.5, 70.0, 9.0, 50.0, "gluten"));
        foods.add(new FoodItem(0, "Soya Chunks Masala, 2 Wheat Rotis & Vegetables", "Dal & Legumes", "Vegan", "Indian",
                "Lunch,Dinner", "60g soya + 2 rotis + veggies", 440, 32.0, 56.0, 7.5, 45.0, "soy,gluten"));
        foods.add(new FoodItem(0, "Tofu & Mixed Vegetables Stir-Fry with Rice", "Dal & Legumes", "Vegan", "Asian",
                "Lunch,Dinner", "150g tofu + 150g rice + veggies", 425, 22.0, 54.0, 12.0, 80.0, "soy"));
        foods.add(new FoodItem(0, "Grilled Fish Fillet, Herb Rice & Roasted Veggies", "Chicken & Fish", "Non-Vegetarian", "Mediterranean",
                "Lunch,Dinner", "160g fish + 140g rice + veggies", 445, 37.0, 42.0, 12.0, 110.0, "fish"));
        foods.add(new FoodItem(0, "Curd Rice with Cucumber, Pomegranate & Veggies", "Paneer & Dairy", "Vegetarian", "South Indian",
                "Lunch,Dinner", "250g curd rice + sautéed veggies", 395, 13.0, 62.0, 9.5, 45.0, "dairy"));
        foods.add(new FoodItem(0, "Moong Dal Khichdi with Roasted Vegetables", "Oats & Whole Grains", "Vegan", "Indian",
                "Lunch,Dinner", "1 large bowl (300g)", 410, 15.0, 68.0, 7.0, 45.0, "none"));
        foods.add(new FoodItem(0, "Vegetable Daliya & Brown Rice Grain Bowl", "Oats & Whole Grains", "Vegan", "Indian",
                "Lunch,Dinner", "1 large bowl (300g)", 390, 12.0, 72.0, 5.5, 45.0, "gluten"));
        foods.add(new FoodItem(0, "Quinoa, Oats & Stir-Fried Vegetables Skillet", "Oats & Whole Grains", "Vegan", "Continental",
                "Lunch,Dinner", "280g skillet bowl", 405, 14.0, 66.0, 8.5, 65.0, "gluten"));
        foods.add(new FoodItem(0, "Grilled Chicken & Greens Low-Carb Salad Bowl", "Chicken & Fish", "Non-Vegetarian", "Continental",
                "Lunch,Dinner", "170g chicken + fresh greens", 365, 40.0, 14.0, 15.0, 95.0, "none"));
        foods.add(new FoodItem(0, "Fresh Paneer & Roasted Vegetables Salad Bowl", "Paneer & Dairy", "Vegetarian", "Mediterranean",
                "Lunch,Dinner", "150g paneer + greens + olive oil", 365, 21.0, 20.0, 22.0, 75.0, "dairy"));
        foods.add(new FoodItem(0, "Roasted Broccoli, Bell Peppers & Avocado Salad Bowl", "Vegetables & Fruits", "Vegan", "Mediterranean",
                "Lunch,Dinner", "300g roasted greens bowl", 320, 9.0, 34.0, 16.0, 65.0, "none"));

        return foods;
    }
}
