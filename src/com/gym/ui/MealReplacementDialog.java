/**
 * Date: 2026-12-07
 * Syllabus: Lecture 8 (Comparator sorting), Lecture 21-23 (Stream sorting)
 */
package com.gym.ui;

import com.gym.model.DietPlanMeal;
import com.gym.model.FoodItem;
import com.gym.model.MemberDietPreference;
import com.gym.model.PersonalizedDietPlan;
import com.gym.model.ScoredFoodItem;
import com.gym.service.DietRecommendationService;
import com.gym.service.MealReplacementService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class MealReplacementDialog extends JDialog {

    private final PersonalizedDietPlan currentPlan;
    private final String mealSlot;
    private final MemberDietPreference preference;
    private final List<FoodItem> allFoods;
    private final MealReplacementService replacementService;
    private final DietRecommendationService recommendationService = new DietRecommendationService();

    private JComboBox<String> categoryFilterCombo;
    private JComboBox<String> sortCombo;
    private DefaultTableModel tableModel;
    private JTable altTable;
    private JLabel comparisonLabel;
    private List<ScoredFoodItem> currentAlternatives = new ArrayList<>();
    private ScoredFoodItem selectedReplacement = null;

    public MealReplacementDialog(Window owner,
                                 PersonalizedDietPlan currentPlan,
                                 String mealSlot,
                                 MemberDietPreference preference,
                                 List<FoodItem> allFoods,
                                 MealReplacementService replacementService) {
        super(owner, "Replace Meal - " + mealSlot, ModalityType.APPLICATION_MODAL);
        this.currentPlan = currentPlan;
        this.mealSlot = mealSlot;
        this.preference = preference;
        this.allFoods = allFoods;
        this.replacementService = replacementService;

        setSize(940, 560);
        setMinimumSize(new Dimension(820, 480));
        setLocationRelativeTo(owner);
        getContentPane().setBackground(Theme.BG_DARK);
        setLayout(new BorderLayout());

        initUI();
        loadAlternatives();
    }

    private void initUI() {
        DietPlanMeal currentMeal = currentPlan.getMeal(mealSlot);

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.CARD_BG);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.CARD_BORDER),
                new EmptyBorder(16, 22, 16, 22)
        ));

        JPanel headerLeft = new JPanel();
        headerLeft.setLayout(new BoxLayout(headerLeft, BoxLayout.Y_AXIS));
        headerLeft.setOpaque(false);

        JLabel tag = new JLabel("⚡ REPLACE " + mealSlot.toUpperCase() + " (RESTRICTIONS & PREFERENCES PRESERVED)");
        tag.setFont(new Font("Segoe UI", Font.BOLD, 12));
        tag.setForeground(Theme.ACCENT_PRIMARY);

        String currentInfo = currentMeal != null
                ? "Current: " + currentMeal.getFoodName() + " (" + currentMeal.getCalories() + " kcal, "
                    + String.format("%.1fg P, Rs. %.0f)", currentMeal.getProtein(), currentMeal.getCost())
                : "Select a replacement food item";
        JLabel title = new JLabel(currentInfo);
        title.setFont(Theme.FONT_HEADER);
        title.setForeground(Theme.TEXT_LIGHT);

        headerLeft.add(tag);
        headerLeft.add(Box.createVerticalStrut(4));
        headerLeft.add(title);

        JPanel headerRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        headerRight.setOpaque(false);

        categoryFilterCombo = new JComboBox<>(new String[]{
                "All Categories",
                "Chicken & Fish",
                "Eggs",
                "Paneer & Dairy",
                "Dal & Legumes",
                "Oats & Whole Grains",
                "Vegetables & Fruits"
        });
        Theme.styleComboBox(categoryFilterCombo);
        categoryFilterCombo.setPreferredSize(new Dimension(170, 34));
        categoryFilterCombo.addActionListener(e -> loadAlternatives());

        sortCombo = new JComboBox<>(new String[]{
                "Sort: Preference Match",
                "Sort: Lowest Calories",
                "Sort: Highest Protein",
                "Sort: Lowest Price"
        });
        Theme.styleComboBox(sortCombo);
        sortCombo.setPreferredSize(new Dimension(180, 34));
        sortCombo.addActionListener(e -> loadAlternatives());

        JButton closeBtn = createCloseButton();
        closeBtn.addActionListener(e -> dispose());

        headerRight.add(categoryFilterCombo);
        headerRight.add(sortCombo);
        headerRight.add(closeBtn);

        header.add(headerLeft, BorderLayout.WEST);
        header.add(headerRight, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // Table
        JPanel center = new JPanel(new BorderLayout(0, 10));
        center.setBackground(Theme.BG_DARK);
        center.setBorder(new EmptyBorder(16, 22, 16, 22));

        String[] cols = {"Alternative Food", "Category", "Diet Type", "Cuisine", "Serving", "Calories", "Protein", "Cost", "Match", "Comparison vs Current"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        altTable = new JTable(tableModel);
        styleTable(altTable);
        altTable.getColumnModel().getColumn(0).setPreferredWidth(200);
        altTable.getColumnModel().getColumn(1).setPreferredWidth(100);
        altTable.getColumnModel().getColumn(2).setPreferredWidth(90);
        altTable.getColumnModel().getColumn(3).setPreferredWidth(75);
        altTable.getColumnModel().getColumn(4).setPreferredWidth(115);
        altTable.getColumnModel().getColumn(5).setPreferredWidth(65);
        altTable.getColumnModel().getColumn(6).setPreferredWidth(55);
        altTable.getColumnModel().getColumn(7).setPreferredWidth(55);
        altTable.getColumnModel().getColumn(8).setPreferredWidth(50);
        altTable.getColumnModel().getColumn(9).setPreferredWidth(165);

        altTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateComparisonPreview();
            }
        });

        JScrollPane scrollPane = Theme.createModernScrollPane(altTable);
        scrollPane.setBorder(new LineBorder(Theme.CARD_BORDER, 1, true));
        center.add(scrollPane, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        // Footer
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(Theme.CARD_BG);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.CARD_BORDER),
                new EmptyBorder(14, 22, 14, 22)
        ));

        comparisonLabel = new JLabel("Select an alternative item above to inspect nutritional difference.");
        comparisonLabel.setFont(Theme.FONT_BODY);
        comparisonLabel.setForeground(Theme.TEXT_MUTED);

        JPanel btnGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnGroup.setOpaque(false);

        JButton cancelBtn = Theme.createSecondaryButton("Cancel");
        cancelBtn.setPreferredSize(new Dimension(100, 38));
        cancelBtn.addActionListener(e -> {
            selectedReplacement = null;
            dispose();
        });

        JButton applyBtn = Theme.createPrimaryButton("Confirm Replacement");
        applyBtn.setPreferredSize(new Dimension(190, 38));
        applyBtn.addActionListener(e -> handleConfirm());

        btnGroup.add(cancelBtn);
        btnGroup.add(applyBtn);

        footer.add(comparisonLabel, BorderLayout.WEST);
        footer.add(btnGroup, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);
    }

    private JButton createCloseButton() {
        JButton btn = new JButton("✕");
        btn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btn.setForeground(Theme.TEXT_LIGHT);
        btn.setBackground(Theme.ACCENT_SECONDARY);
        btn.setFocusPainted(false);
        btn.setBorder(new LineBorder(Theme.CARD_BORDER, 1, true));
        btn.setPreferredSize(new Dimension(34, 34));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private void styleTable(JTable table) {
        table.setBackground(Theme.CARD_BG);
        table.setForeground(Theme.TEXT_LIGHT);
        table.setFont(Theme.FONT_SMALL);
        table.setRowHeight(36);
        table.setGridColor(Theme.CARD_BORDER);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setSelectionBackground(new Color(45, 52, 70));
        table.setSelectionForeground(Color.WHITE);
        table.setFillsViewportHeight(true);

        DefaultTableCellRenderer headerRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(tbl, value, isSelected, false, row, column);
                c.setFont(new Font("Segoe UI", Font.BOLD, 12));
                c.setForeground(new Color(20, 22, 28));
                c.setBackground(new Color(230, 233, 240));
                ((JLabel) c).setBorder(new EmptyBorder(0, 6, 0, 6));
                return c;
            }
        };
        table.getTableHeader().setDefaultRenderer(headerRenderer);
        table.getTableHeader().setPreferredSize(new Dimension(table.getTableHeader().getWidth(), 34));
        table.getTableHeader().setReorderingAllowed(false);
    }

    private void loadAlternatives() {
        int idx = sortCombo.getSelectedIndex();
        Comparator<ScoredFoodItem> comparator;
        switch (idx) {
            case 1: comparator = ScoredFoodItem.BY_CALORIES_ASC; break;
            case 2: comparator = ScoredFoodItem.BY_PROTEIN_DESC; break;
            case 3: comparator = ScoredFoodItem.BY_PRICE_ASC; break;
            case 0:
            default: comparator = ScoredFoodItem.BY_MATCH_SCORE_DESC; break;
        }

        try {
            List<ScoredFoodItem> allRanked = replacementService.findReplacementOptions(
                    currentPlan, mealSlot, preference, allFoods, comparator);
            String catFilter = categoryFilterCombo != null ? (String) categoryFilterCombo.getSelectedItem() : "All Categories";

            currentAlternatives = new ArrayList<>();
            for (ScoredFoodItem s : allRanked) {
                if ("All Categories".equalsIgnoreCase(catFilter) || recommendationService.matchesCategoryFocus(s.getFood(), catFilter)) {
                    currentAlternatives.add(s);
                }
            }

            tableModel.setRowCount(0);
            DietPlanMeal currentMeal = currentPlan.getMeal(mealSlot);

            for (ScoredFoodItem s : currentAlternatives) {
                String delta = replacementService.buildNutritionalComparison(currentMeal, s);
                tableModel.addRow(new Object[]{
                        s.getFood().getFoodName(),
                        s.getFood().getFoodCategory(),
                        s.getFood().getDietaryClassification(),
                        s.getFood().getCuisine(),
                        s.getFormattedServing(),
                        s.getScaledCalories() + " kcal",
                        String.format("%.1fg", s.getScaledProtein()),
                        "Rs. " + String.format("%.0f", s.getScaledCost()),
                        s.getMatchScore() + "%",
                        delta
                });
            }
            if (!currentAlternatives.isEmpty()) {
                altTable.setRowSelectionInterval(0, 0);
                updateComparisonPreview();
            }
        } catch (Exception ex) {
            tableModel.setRowCount(0);
            comparisonLabel.setText(ex.getMessage());
            comparisonLabel.setForeground(Theme.ERROR_COLOR);
        }
    }

    private void updateComparisonPreview() {
        int row = altTable.getSelectedRow();
        if (row < 0 || row >= currentAlternatives.size()) {
            return;
        }
        ScoredFoodItem candidate = currentAlternatives.get(row);
        DietPlanMeal currentMeal = currentPlan.getMeal(mealSlot);
        String delta = replacementService.buildNutritionalComparison(currentMeal, candidate);
        comparisonLabel.setText("Selected: " + candidate.getFood().getFoodName() + "  (" + delta + ")");
        comparisonLabel.setForeground(Theme.SUCCESS_COLOR);
    }

    private void handleConfirm() {
        int row = altTable.getSelectedRow();
        if (row < 0 || row >= currentAlternatives.size()) {
            ThemedDialog.showWarning(this, "No Selection", "Please choose an alternative meal from the table.");
            return;
        }
        selectedReplacement = currentAlternatives.get(row);
        dispose();
    }

    public ScoredFoodItem getSelectedReplacement() {
        return selectedReplacement;
    }
}
