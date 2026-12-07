/**
 * Date: 2026-12-07
 * Syllabus: Lectures 25-27 - Byte Streams (FileInputStream, FileOutputStream),
 *           Character Streams (FileReader, FileWriter, BufferedReader, BufferedWriter),
 *           ListIterator, StringBuffer/StringBuilder & Exception-safe resource handling
 */
package com.gym.util;

import com.gym.exception.GymException;
import com.gym.exception.ValidationException;
import com.gym.model.DietPlanMeal;
import com.gym.model.MemberDietPreference;
import com.gym.model.PersonalizedDietPlan;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.ListIterator;

public class DietExportUtil {

    private static final SimpleDateFormat FORMATTER = new SimpleDateFormat("dd MMM yyyy, hh:mm a");

    /**
     * Exports a generated PersonalizedDietPlan to a formatted text report using FileWriter & BufferedWriter,
     * StringBuffer, and ListIterator.
     */
    public static void exportPlanToText(PersonalizedDietPlan plan, MemberDietPreference pref, File targetFile) throws GymException {
        if (plan == null) {
            throw new ValidationException("Generate a diet plan before exporting.");
        }
        StringBuffer report = new StringBuffer();
        report.append("================================================================================\n");
        report.append("               DYNAMIS GYM - PERSONALIZED DAILY DIET PLAN\n");
        report.append("================================================================================\n");
        report.append("Plan Title     : ").append(plan.getPlanTitle()).append("\n");
        report.append("Member Email   : ").append(plan.getMemberEmail() != null ? plan.getMemberEmail() : "Member").append("\n");
        report.append("Generated On   : ").append(FORMATTER.format(new Date())).append("\n");
        report.append("Goal           : ").append(plan.getFitnessGoal()).append("\n");
        report.append("Body Type      : ").append(plan.getBodyType()).append(" (Descriptive)\n");
        if (pref != null) {
            report.append("Diet & Cuisine : ").append(pref.getDietaryPreference())
                  .append(" | Cuisine: ").append(pref.getPreferredCuisine())
                  .append(" | Budget: Rs. ").append(String.format("%.0f", pref.getDailyBudget())).append("/day\n");
            report.append("Exclusions     : Allergies=[").append(safe(pref.getAllergies()))
                  .append("]  Dislikes=[").append(safe(pref.getDislikedFoods())).append("]\n");
        }
        report.append("Target vs Plan : ").append(plan.getTargetCalories()).append(" kcal target  ->  ")
              .append(plan.getTotalCalories()).append(" kcal generated\n");
        report.append("--------------------------------------------------------------------------------\n");
        report.append("DAILY MEAL SCHEDULE:\n");

        List<DietPlanMeal> meals = plan.getOrderedMeals();
        ListIterator<DietPlanMeal> it = meals.listIterator();
        while (it.hasNext()) {
            DietPlanMeal m = it.next();
            report.append(String.format("[%d] %-18s : %s (%s)\n", it.nextIndex(), m.getMealSlot(), m.getFoodName(), m.getServingSize()));
            report.append(String.format("    Nutrition: %d kcal | Protein: %.1fg | Carbs: %.1fg | Fats: %.1fg | Cost: Rs. %.0f | Score: %d%%\n",
                    m.getCalories(), m.getProtein(), m.getCarbohydrates(), m.getFats(), m.getCost(), m.getMatchScore()));
        }

        report.append("--------------------------------------------------------------------------------\n");
        report.append(String.format("DAILY TOTALS   : %d kcal | Protein: %.1fg | Carbs: %.1fg | Fats: %.1fg | Est. Cost: Rs. %.2f\n",
                plan.getTotalCalories(), plan.getTotalProtein(), plan.getTotalCarbs(), plan.getTotalFats(), plan.getTotalCost()));
        report.append("================================================================================\n");

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(targetFile))) {
            writer.write(report.toString());
        } catch (IOException ex) {
            throw new GymException("Failed to export diet plan text file: " + ex.getMessage(), ex);
        }
    }

    /**
     * Exports the 2D meal schedule matrix to CSV using BufferedWriter & FileWriter.
     */
    public static void exportPlanToCSV(PersonalizedDietPlan plan, File targetFile) throws GymException {
        if (plan == null) {
            throw new ValidationException("No diet plan available to export.");
        }
        String[][] matrix = plan.toMealScheduleMatrix();
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(targetFile))) {
            writer.write("Meal Slot,Food Item,Serving Size,Calories,Protein,Carbohydrates,Estimated Cost");
            writer.newLine();
            for (int r = 0; r < matrix.length; r++) {
                StringBuilder line = new StringBuilder();
                for (int c = 0; c < matrix[r].length; c++) {
                    if (c > 0) {
                        line.append(",");
                    }
                    line.append(escapeCSV(matrix[r][c]));
                }
                writer.write(line.toString());
                writer.newLine();
            }
            writer.write("TOTAL SUMMARY,Target: " + plan.getTargetCalories() + " kcal,,"
                    + plan.getTotalCalories() + " kcal,"
                    + String.format("%.1fg", plan.getTotalProtein()) + ","
                    + String.format("%.1fg", plan.getTotalCarbs()) + ","
                    + "Rs. " + String.format("%.2f", plan.getTotalCost()));
            writer.newLine();
        } catch (IOException ex) {
            throw new GymException("Failed to export CSV diet plan: " + ex.getMessage(), ex);
        }
    }

    /**
     * Imports and reads a previously exported diet plan CSV/TXT file using FileReader & BufferedReader.
     */
    public static List<String> readDietPlanFileLines(File sourceFile) throws GymException {
        if (sourceFile == null || !sourceFile.exists()) {
            throw new ValidationException("File does not exist.");
        }
        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(sourceFile))) {
            String line;
            while ((line = reader.readLine()) != null) {
                lines.add(line);
            }
        } catch (IOException ex) {
            throw new GymException("Failed to read diet file: " + ex.getMessage(), ex);
        }
        return lines;
    }

    /**
     * Demonstrates Byte Streams (FileInputStream / FileOutputStream) for copying/backing up a plan file.
     */
    public static void copyPlanSnapshotByteStream(File source, File destination) throws GymException {
        if (source == null || !source.exists()) {
            throw new ValidationException("Source file does not exist for snapshot copy.");
        }
        try (FileInputStream fis = new FileInputStream(source);
             FileOutputStream fos = new FileOutputStream(destination)) {
            byte[] buffer = new byte[1024];
            int bytesRead;
            while ((bytesRead = fis.read(buffer)) != -1) {
                fos.write(buffer, 0, bytesRead);
            }
        } catch (IOException ex) {
            throw new GymException("Byte-stream copy error: " + ex.getMessage(), ex);
        }
    }

    private static String safe(String s) {
        return (s == null || s.trim().isEmpty()) ? "None" : s.trim();
    }

    private static String escapeCSV(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
