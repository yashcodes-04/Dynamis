/**
 * Date: 2026-12-07
 * Integrated Personalized Diet Planner View embedded inside MemberDashboard.
 * Follows Dynamis Theme, CardLayout sub-navigation, and Syllabus Lectures 1-30.
 */
package com.gym.ui.dashboard;

import com.gym.dao.FoodItemDAO;
import com.gym.dao.MemberPreferenceDAO;
import com.gym.dao.PersonalizedDietDAO;
import com.gym.exception.GymException;
import com.gym.exception.ValidationException;
import com.gym.model.DietPlanMeal;
import com.gym.model.FoodItem;
import com.gym.model.MealReplacementRecord;
import com.gym.model.MemberDietPreference;
import com.gym.model.PersonalizedDietPlan;
import com.gym.model.ScoredFoodItem;
import com.gym.model.User;
import com.gym.service.CalorieCalculatorService;
import com.gym.service.DietGenerationCoordinator;
import com.gym.service.DietPlanGeneratorService;
import com.gym.service.DietRecommendationService;
import com.gym.service.MealReplacementService;
import com.gym.session.UserSession;
import com.gym.ui.MainFrame;
import com.gym.ui.MealReplacementDialog;
import com.gym.ui.Theme;
import com.gym.ui.ThemedDialog;
import com.gym.util.DietExportUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DietPlannerPanel extends JPanel {

    private static final String VIEW_QUESTIONNAIRE = "VIEW_QUESTIONNAIRE";
    private static final String VIEW_GENERATED = "VIEW_GENERATED";
    private static final String VIEW_SAVED = "VIEW_SAVED";

    private final MainFrame mainFrame;
    private final Runnable onSummaryChanged;

    // DAOs & Services
    private final FoodItemDAO foodItemDAO = new FoodItemDAO();
    private final MemberPreferenceDAO preferenceDAO = new MemberPreferenceDAO();
    private final PersonalizedDietDAO dietDAO = new PersonalizedDietDAO();
    private final CalorieCalculatorService calorieService = new CalorieCalculatorService();
    private final DietPlanGeneratorService generatorService = new DietPlanGeneratorService();
    private final MealReplacementService replacementService = new MealReplacementService();
    private final DietGenerationCoordinator workerCoordinator = new DietGenerationCoordinator();

    // Navigation inside Diet Planner
    private final CardLayout subCardLayout = new CardLayout();
    private final JPanel subCards = new JPanel(subCardLayout);
    private JButton subTabMcqBtn;
    private JButton subTabPlanBtn;
    private JButton subTabSavedBtn;

    // State
    private MemberDietPreference currentPref = new MemberDietPreference();
    private PersonalizedDietPlan activePlan = null;
    private List<FoodItem> cachedFoods = new ArrayList<>();
    private List<PersonalizedDietPlan> savedPlans = new ArrayList<>();
    private boolean suppressLiveCalorieOverwrite = false;

    // MCQ Questionnaire UI fields
    private JLabel memberIdentityLabel;
    private JTextField ageField;
    private JTextField heightField;
    private JTextField weightField;
    private JRadioButton sexMaleRadio;
    private JRadioButton sexFemaleRadio;
    private ButtonGroup sexGroup;

    private final List<JRadioButton> bodyTypeRadios = new ArrayList<>();
    private ButtonGroup bodyTypeGroup;
    private JLabel bodyTypeDescLabel;

    private final List<JRadioButton> goalRadios = new ArrayList<>();
    private ButtonGroup goalGroup;

    private final List<JRadioButton> activityRadios = new ArrayList<>();
    private ButtonGroup activityGroup;

    private final List<JRadioButton> dietRadios = new ArrayList<>();
    private ButtonGroup dietGroup;

    private JComboBox<String> cuisineCombo;
    private JComboBox<String> categoryCombo;
    private JTextField dislikesField;
    private JTextField customAllergyField;
    private final List<JCheckBox> allergenCheckBoxes = new ArrayList<>();
    private JRadioButton meals3Radio;
    private JRadioButton meals4Radio;
    private JRadioButton meals5Radio;
    private JTextField budgetField;
    private JRadioButton macroHighProteinRadio;
    private JRadioButton macroBalancedRadio;

    private JLabel bmrValLabel;
    private JLabel maintenanceValLabel;
    private JLabel recommendedCalLabel;
    private JTextField targetCaloriesReviewField;
    private JButton generatePlanBtn;

    // Generated Plan View components
    private JLabel generatedTitleLabel;
    private JLabel generatedSubLabel;
    private JComboBox<String> planCategoryFilterCombo;
    private JLabel sumCaloriesVal;
    private JLabel sumProteinVal;
    private JLabel sumCarbsVal;
    private JLabel sumFatsVal;
    private JLabel sumCostVal;
    private JPanel mealsListContainer;
    private JButton savePlanBtn;

    // Saved Plans View components
    private DefaultTableModel savedPlansTableModel;
    private JTable savedPlansTable;
    private DefaultTableModel replacementHistoryModel;
    private JTable replacementHistoryTable;

    public DietPlannerPanel(MainFrame mainFrame, Runnable onSummaryChanged) {
        this.mainFrame = mainFrame;
        this.onSummaryChanged = onSummaryChanged;

        setLayout(new BorderLayout(0, 14));
        setOpaque(false);

        buildSubNavigation();
        subCards.setOpaque(false);
        subCards.add(buildQuestionnaireView(), VIEW_QUESTIONNAIRE);
        subCards.add(buildGeneratedPlanView(), VIEW_GENERATED);
        subCards.add(buildSavedPlansView(), VIEW_SAVED);

        add(subCards, BorderLayout.CENTER);
        switchSubView(VIEW_QUESTIONNAIRE);
    }

    private void buildSubNavigation() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);

        JPanel leftTabs = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftTabs.setOpaque(false);

        subTabMcqBtn = createSubTabButton("1. Profile & MCQ Questionnaire");
        subTabPlanBtn = createSubTabButton("2. Generated Diet Plan");
        subTabSavedBtn = createSubTabButton("3. Saved Plans & Replacement Log");

        subTabMcqBtn.addActionListener(e -> switchSubView(VIEW_QUESTIONNAIRE));
        subTabPlanBtn.addActionListener(e -> switchSubView(VIEW_GENERATED));
        subTabSavedBtn.addActionListener(e -> {
            switchSubView(VIEW_SAVED);
            loadSavedPlansAsync();
        });

        leftTabs.add(subTabMcqBtn);
        leftTabs.add(subTabPlanBtn);
        leftTabs.add(subTabSavedBtn);

        memberIdentityLabel = new JLabel("Member Diet Profile");
        memberIdentityLabel.setFont(Theme.FONT_SMALL);
        memberIdentityLabel.setForeground(Theme.ROLE_TRAINER_COLOR);

        bar.add(leftTabs, BorderLayout.WEST);
        bar.add(memberIdentityLabel, BorderLayout.EAST);
        add(bar, BorderLayout.NORTH);
    }

    private JButton createSubTabButton(String title) {
        JButton btn = new JButton(title) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                super.paintComponent(g);
                g2.dispose();
            }
        };
        btn.setFont(Theme.FONT_BOLD);
        btn.setForeground(Theme.TEXT_LIGHT);
        btn.setBackground(Theme.ACCENT_SECONDARY);
        btn.setFocusPainted(false);
        btn.setContentAreaFilled(false);
        btn.setBorder(new EmptyBorder(8, 16, 8, 16));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private void switchSubView(String viewName) {
        subCardLayout.show(subCards, viewName);
        subTabMcqBtn.setBackground(VIEW_QUESTIONNAIRE.equals(viewName) ? Theme.ROLE_TRAINER_COLOR : Theme.ACCENT_SECONDARY);
        subTabPlanBtn.setBackground(VIEW_GENERATED.equals(viewName) ? Theme.ROLE_TRAINER_COLOR : Theme.ACCENT_SECONDARY);
        subTabSavedBtn.setBackground(VIEW_SAVED.equals(viewName) ? Theme.ROLE_TRAINER_COLOR : Theme.ACCENT_SECONDARY);
        subTabMcqBtn.repaint();
        subTabPlanBtn.repaint();
        subTabSavedBtn.repaint();
    }

    // =========================================================================
    // SUB-VIEW 1: MCQ QUESTIONNAIRE & CALORIE CALCULATOR
    // =========================================================================
    private JPanel buildQuestionnaireView() {
        JPanel wrapper = new JPanel(new BorderLayout(0, 12));
        wrapper.setOpaque(false);

        JPanel grid = new JPanel(new GridLayout(1, 2, 16, 0));
        grid.setOpaque(false);

        // LEFT CARD: A. Physical Profile + B. Fitness Goal + C. Activity Level
        JPanel leftCard = createDarkCard();
        leftCard.setLayout(new GridBagLayout());
        int lr = 0;

        addGbcRow(leftCard, createSectionHeader("A. Physical Profile"), lr++, 0, 6);

        JPanel hwRow = new JPanel(new GridLayout(1, 3, 10, 0));
        hwRow.setOpaque(false);

        ageField = Theme.createStyledTextField();
        ageField.setText("24");
        heightField = Theme.createStyledTextField();
        heightField.setText("172");
        weightField = Theme.createStyledTextField();
        weightField.setText("70");

        attachLiveCalorieListener(ageField);
        attachLiveCalorieListener(heightField);
        attachLiveCalorieListener(weightField);

        hwRow.add(wrapLabeled("Age (years)*", ageField));
        hwRow.add(wrapLabeled("Height (cm)*", heightField));
        hwRow.add(wrapLabeled("Weight (kg)*", weightField));
        addGbcRow(leftCard, hwRow, lr++, 0, 8);

        // Sex MCQ
        JPanel sexPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        sexPanel.setOpaque(false);
        JLabel sexLbl = Theme.createFieldLabel("Sex *:");
        sexMaleRadio = createStyledRadio("Male", true);
        sexFemaleRadio = createStyledRadio("Female", false);
        sexGroup = new ButtonGroup();
        sexGroup.add(sexMaleRadio);
        sexGroup.add(sexFemaleRadio);
        sexMaleRadio.addActionListener(e -> previewCaloriesSafely());
        sexFemaleRadio.addActionListener(e -> previewCaloriesSafely());
        sexPanel.add(sexLbl);
        sexPanel.add(sexMaleRadio);
        sexPanel.add(sexFemaleRadio);
        addGbcRow(leftCard, sexPanel, lr++, 0, 8);

        // Body Type MCQ (Descriptive Only)
        JLabel btLbl = Theme.createFieldLabel("Body Type (Descriptive Classification Only):");
        addGbcRow(leftCard, btLbl, lr++, 0, 3);

        JPanel btRow = new JPanel(new GridLayout(1, 4, 4, 0));
        btRow.setOpaque(false);
        bodyTypeGroup = new ButtonGroup();
        String[] bodyTypes = {"Ectomorph", "Mesomorph", "Endomorph", "Not sure"};
        for (int i = 0; i < bodyTypes.length; i++) {
            JRadioButton rb = createStyledRadio(bodyTypes[i], i == 3);
            rb.addActionListener(e -> updateBodyTypeDescription());
            bodyTypeGroup.add(rb);
            bodyTypeRadios.add(rb);
            btRow.add(rb);
        }
        addGbcRow(leftCard, btRow, lr++, 0, 3);

        bodyTypeDescLabel = new JLabel("Descriptive only: calorie target is strictly based on BMR, activity & goal.");
        bodyTypeDescLabel.setFont(Theme.FONT_SMALL);
        bodyTypeDescLabel.setForeground(Theme.TEXT_MUTED);
        addGbcRow(leftCard, bodyTypeDescLabel, lr++, 0, 10);

        // B. Fitness Goals MCQ
        addGbcRow(leftCard, createSectionHeader("B. Fitness Goal (Select One)"), lr++, 0, 6);

        JPanel goalPanel = new JPanel(new GridLayout(3, 2, 8, 4));
        goalPanel.setOpaque(false);
        goalGroup = new ButtonGroup();
        String[] goals = {
                CalorieCalculatorService.GOAL_DEFICIT,
                CalorieCalculatorService.GOAL_SURPLUS,
                CalorieCalculatorService.GOAL_MUSCLE,
                CalorieCalculatorService.GOAL_MAINTENANCE,
                CalorieCalculatorService.GOAL_RECOMP
        };
        for (int i = 0; i < goals.length; i++) {
            JRadioButton rb = createStyledRadio(goals[i], i == 3);
            rb.addActionListener(e -> previewCaloriesSafely());
            goalGroup.add(rb);
            goalRadios.add(rb);
            goalPanel.add(rb);
        }
        addGbcRow(leftCard, goalPanel, lr++, 0, 12);

        // C. Activity Level MCQ
        addGbcRow(leftCard, createSectionHeader("C. Activity Level"), lr++, 0, 6);

        JPanel actPanel = new JPanel(new GridLayout(2, 2, 8, 4));
        actPanel.setOpaque(false);
        activityGroup = new ButtonGroup();
        String[] activities = {
                CalorieCalculatorService.ACT_SEDENTARY,
                CalorieCalculatorService.ACT_LIGHT,
                CalorieCalculatorService.ACT_MODERATE,
                CalorieCalculatorService.ACT_VERY
        };
        for (int i = 0; i < activities.length; i++) {
            JRadioButton rb = createStyledRadio(activities[i], i == 2);
            rb.addActionListener(e -> previewCaloriesSafely());
            activityGroup.add(rb);
            activityRadios.add(rb);
            actPanel.add(rb);
        }
        addGbcRow(leftCard, actPanel, lr++, 0, 0);
        addGbcFiller(leftCard, lr);

        // RIGHT CARD: D. Food Preferences + E. Additional Preferences + Calorie Management Review
        JPanel rightCard = createDarkCard();
        rightCard.setLayout(new GridBagLayout());
        int rr = 0;

        addGbcRow(rightCard, createSectionHeader("D. Dietary Preference (Strict Filter)"), rr++, 0, 6);

        JPanel dietPanel = new JPanel(new GridLayout(1, 4, 6, 0));
        dietPanel.setOpaque(false);
        dietGroup = new ButtonGroup();
        String[] diets = {"Vegetarian", "Non-Vegetarian", "Eggetarian", "Vegan"};
        for (int i = 0; i < diets.length; i++) {
            JRadioButton rb = createStyledRadio(diets[i], i == 0);
            dietGroup.add(rb);
            dietRadios.add(rb);
            dietPanel.add(rb);
        }
        addGbcRow(rightCard, dietPanel, rr++, 0, 12);

        addGbcRow(rightCard, createSectionHeader("E. Cuisine, Allergies, Budget & Meals"), rr++, 0, 6);

        JPanel cuisineBudgetRow = new JPanel(new GridLayout(1, 3, 8, 0));
        cuisineBudgetRow.setOpaque(false);
        cuisineCombo = new JComboBox<>(new String[]{"Any", "Indian", "North Indian", "South Indian", "Continental", "Mediterranean", "Asian"});
        Theme.styleComboBox(cuisineCombo);
        categoryCombo = new JComboBox<>(new String[]{"All Categories", "Chicken & Fish", "Eggs", "Paneer & Dairy", "Dal & Legumes", "Oats & Whole Grains", "Vegetables & Fruits"});
        Theme.styleComboBox(categoryCombo);
        budgetField = Theme.createStyledTextField();
        budgetField.setText("350");
        cuisineBudgetRow.add(wrapLabeled("Cuisine", cuisineCombo));
        cuisineBudgetRow.add(wrapLabeled("Food Category", categoryCombo));
        cuisineBudgetRow.add(wrapLabeled("Daily Budget (Rs.)*", budgetField));
        addGbcRow(rightCard, cuisineBudgetRow, rr++, 0, 8);

        // Macro Style & Meal Count MCQ in two clean columns
        JPanel styleAndMealsRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        styleAndMealsRow.setOpaque(false);
        styleAndMealsRow.add(Theme.createFieldLabel("Style:"));
        macroHighProteinRadio = createStyledRadio("High-Protein", true);
        macroBalancedRadio = createStyledRadio("Balanced", false);
        ButtonGroup macroGroup = new ButtonGroup();
        macroGroup.add(macroHighProteinRadio);
        macroGroup.add(macroBalancedRadio);
        styleAndMealsRow.add(macroHighProteinRadio);
        styleAndMealsRow.add(macroBalancedRadio);

        styleAndMealsRow.add(Box.createHorizontalStrut(8));
        styleAndMealsRow.add(Theme.createFieldLabel("Meals:"));
        meals3Radio = createStyledRadio("3", false);
        meals4Radio = createStyledRadio("4", false);
        meals5Radio = createStyledRadio("5", true);
        ButtonGroup mealsGroup = new ButtonGroup();
        mealsGroup.add(meals3Radio);
        mealsGroup.add(meals4Radio);
        mealsGroup.add(meals5Radio);
        styleAndMealsRow.add(meals3Radio);
        styleAndMealsRow.add(meals4Radio);
        styleAndMealsRow.add(meals5Radio);
        addGbcRow(rightCard, styleAndMealsRow, rr++, 0, 8);

        // Allergies checkboxes + custom fields
        addGbcRow(rightCard, Theme.createFieldLabel("Food Allergies (Strict Exclusions):"), rr++, 0, 3);

        JPanel allergyCheckRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        allergyCheckRow.setOpaque(false);
        String[] commonAllergens = {"Dairy", "Nuts", "Egg", "Gluten", "Soy", "Fish"};
        for (String a : commonAllergens) {
            JCheckBox cb = new JCheckBox(a);
            cb.setOpaque(false);
            cb.setForeground(Theme.TEXT_LIGHT);
            cb.setFont(Theme.FONT_SMALL);
            cb.setFocusPainted(false);
            allergenCheckBoxes.add(cb);
            allergyCheckRow.add(cb);
        }
        addGbcRow(rightCard, allergyCheckRow, rr++, 0, 6);

        JPanel dislikeAllergyFields = new JPanel(new GridLayout(1, 2, 10, 0));
        dislikeAllergyFields.setOpaque(false);
        customAllergyField = Theme.createStyledTextField();
        customAllergyField.setToolTipText("Extra allergies (comma-separated)");
        dislikesField = Theme.createStyledTextField();
        dislikesField.setToolTipText("e.g. tofu, oats, fish");
        dislikeAllergyFields.add(wrapLabeled("Other Allergies", customAllergyField));
        dislikeAllergyFields.add(wrapLabeled("Disliked Foods", dislikesField));
        addGbcRow(rightCard, dislikeAllergyFields, rr++, 0, 12);

        // Calorie Management Review Box
        JPanel calBox = new JPanel(new GridBagLayout());
        calBox.setBackground(Theme.INPUT_BG);
        calBox.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(Theme.CARD_BORDER, 1, true),
                new EmptyBorder(10, 12, 10, 12)
        ));

        JPanel calStats = new JPanel(new GridLayout(1, 3, 6, 0));
        calStats.setOpaque(false);
        Font calFont = new Font("Segoe UI", Font.BOLD, 13);
        bmrValLabel = new JLabel("BMR: -- kcal");
        bmrValLabel.setFont(calFont);
        bmrValLabel.setForeground(Theme.TEXT_LIGHT);
        maintenanceValLabel = new JLabel("Maintenance: -- kcal");
        maintenanceValLabel.setFont(calFont);
        maintenanceValLabel.setForeground(Theme.ROLE_MEMBER_COLOR);
        recommendedCalLabel = new JLabel("Recommended: -- kcal");
        recommendedCalLabel.setFont(calFont);
        recommendedCalLabel.setForeground(Theme.SUCCESS_COLOR);
        calStats.add(bmrValLabel);
        calStats.add(maintenanceValLabel);
        calStats.add(recommendedCalLabel);
        addGbcRow(calBox, calStats, 0, 0, 8);

        JPanel calReviewRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        calReviewRow.setOpaque(false);
        JButton calcBtn = Theme.createSecondaryButton("Recalculate");
        calcBtn.setFont(Theme.FONT_SMALL);
        calcBtn.setPreferredSize(new Dimension(115, 34));
        calcBtn.addActionListener(e -> previewCaloriesInteractive());

        JLabel reviewLbl = Theme.createFieldLabel("Target Calories (Review / Edit):");
        targetCaloriesReviewField = Theme.createStyledTextField();
        targetCaloriesReviewField.setPreferredSize(new Dimension(95, 34));

        calReviewRow.add(calcBtn);
        calReviewRow.add(reviewLbl);
        calReviewRow.add(targetCaloriesReviewField);
        addGbcRow(calBox, calReviewRow, 1, 0, 0);

        addGbcRow(rightCard, calBox, rr++, 0, 0);
        addGbcFiller(rightCard, rr);

        grid.add(leftCard);
        grid.add(rightCard);

        // Bottom CTA Bar
        JPanel bottomCta = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        bottomCta.setOpaque(false);

        generatePlanBtn = Theme.createPrimaryButton("Save Preferences & Generate Diet Plan");
        generatePlanBtn.setPreferredSize(new Dimension(320, 42));
        generatePlanBtn.addActionListener(e -> handleSavePreferencesAndGenerate());
        bottomCta.add(generatePlanBtn);

        wrapper.add(grid, BorderLayout.CENTER);
        wrapper.add(bottomCta, BorderLayout.SOUTH);

        previewCaloriesSafely();
        return wrapper;
    }

    private void addGbcRow(JPanel parent, JComponent comp, int gridy, int topPad, int bottomPad) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = gridy;
        gbc.weightx = 1.0;
        gbc.weighty = 0.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.insets = new Insets(topPad, 0, bottomPad, 0);
        parent.add(comp, gbc);
    }

    private void addGbcFiller(JPanel parent, int gridy) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = gridy;
        gbc.weightx = 1.0;
        gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.BOTH;
        parent.add(Box.createVerticalGlue(), gbc);
    }

    // =========================================================================
    // SUB-VIEW 2: GENERATED DIET PLAN & NUTRITIONAL SUMMARY + REPLACE BUTTONS
    // =========================================================================
    private JPanel buildGeneratedPlanView() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(false);

        // Top Banner + Summary Cards
        JPanel topArea = new JPanel(new BorderLayout(0, 10));
        topArea.setOpaque(false);

        JPanel bannerCard = createDarkCard();
        bannerCard.setLayout(new BorderLayout());
        generatedTitleLabel = new JLabel("No Personalized Diet Plan Generated Yet");
        generatedTitleLabel.setFont(Theme.FONT_HEADER);
        generatedTitleLabel.setForeground(Theme.TEXT_LIGHT);

        generatedSubLabel = new JLabel("Complete the MCQ Questionnaire in Tab 1 and click 'Save Preferences & Generate Diet Plan'.");
        generatedSubLabel.setFont(Theme.FONT_SMALL);
        generatedSubLabel.setForeground(Theme.TEXT_MUTED);

        JPanel bannerText = new JPanel(new GridLayout(2, 1, 0, 2));
        bannerText.setOpaque(false);
        bannerText.add(generatedTitleLabel);
        bannerText.add(generatedSubLabel);

        JPanel bannerRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        bannerRight.setOpaque(false);
        JLabel catFilterLbl = Theme.createFieldLabel("Filter by Category:");
        planCategoryFilterCombo = new JComboBox<>(new String[]{"All Meals", "Chicken & Fish", "Eggs", "Paneer & Dairy", "Dal & Legumes", "Oats & Whole Grains", "Vegetables & Fruits"});
        Theme.styleComboBox(planCategoryFilterCombo);
        planCategoryFilterCombo.setPreferredSize(new Dimension(180, 34));
        planCategoryFilterCombo.addActionListener(e -> renderGeneratedPlan());
        bannerRight.add(catFilterLbl);
        bannerRight.add(planCategoryFilterCombo);

        bannerCard.add(bannerText, BorderLayout.CENTER);
        bannerCard.add(bannerRight, BorderLayout.EAST);

        // 5 Macro Summary Cards
        JPanel summaryStrip = new JPanel(new GridLayout(1, 5, 10, 0));
        summaryStrip.setOpaque(false);
        summaryStrip.add(createMiniSummaryCard("TOTAL CALORIES", sumCaloriesVal = new JLabel("0 kcal"), Theme.ACCENT_PRIMARY));
        summaryStrip.add(createMiniSummaryCard("TOTAL PROTEIN", sumProteinVal = new JLabel("0.0 g"), Theme.ROLE_TRAINER_COLOR));
        summaryStrip.add(createMiniSummaryCard("TOTAL CARBS", sumCarbsVal = new JLabel("0.0 g"), Theme.ROLE_MEMBER_COLOR));
        summaryStrip.add(createMiniSummaryCard("TOTAL FATS", sumFatsVal = new JLabel("0.0 g"), Theme.ROLE_OWNER_COLOR));
        summaryStrip.add(createMiniSummaryCard("ESTIMATED COST", sumCostVal = new JLabel("Rs. 0"), Theme.SUCCESS_COLOR));

        topArea.add(bannerCard, BorderLayout.NORTH);
        topArea.add(summaryStrip, BorderLayout.SOUTH);
        panel.add(topArea, BorderLayout.NORTH);

        // 5-Meal Cards Container anchored NORTH so cards keep crisp compact height
        mealsListContainer = new JPanel();
        mealsListContainer.setLayout(new BoxLayout(mealsListContainer, BoxLayout.Y_AXIS));
        mealsListContainer.setBackground(Theme.BG_DARK);
        mealsListContainer.setBorder(new EmptyBorder(8, 8, 8, 8));

        JPanel mealsAnchorWrapper = new JPanel(new BorderLayout());
        mealsAnchorWrapper.setBackground(Theme.BG_DARK);
        mealsAnchorWrapper.add(mealsListContainer, BorderLayout.NORTH);

        JScrollPane mealsScroll = Theme.createModernScrollPane(mealsAnchorWrapper);
        mealsScroll.setBorder(new LineBorder(Theme.CARD_BORDER, 1, true));
        mealsScroll.setPreferredSize(new Dimension(600, 340));
        panel.add(mealsScroll, BorderLayout.CENTER);

        // Action Bar
        JPanel actionBar = new JPanel(new BorderLayout());
        actionBar.setOpaque(false);

        JPanel leftActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        leftActions.setOpaque(false);

        JButton updatePrefBtn = Theme.createSecondaryButton("Update Preferences");
        updatePrefBtn.addActionListener(e -> switchSubView(VIEW_QUESTIONNAIRE));

        JButton regenerateBtn = Theme.createSecondaryButton("Regenerate Plan");
        regenerateBtn.addActionListener(e -> handleRegenerateFromCurrentPref());

        leftActions.add(updatePrefBtn);
        leftActions.add(regenerateBtn);

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightActions.setOpaque(false);

        JButton exportTxtBtn = Theme.createSecondaryButton("Export .TXT");
        exportTxtBtn.addActionListener(e -> handleExportPlan(true));

        JButton exportCsvBtn = Theme.createSecondaryButton("Export .CSV");
        exportCsvBtn.addActionListener(e -> handleExportPlan(false));

        savePlanBtn = Theme.createPrimaryButton("Save Diet Plan");
        savePlanBtn.setPreferredSize(new Dimension(170, 40));
        savePlanBtn.addActionListener(e -> handleSaveGeneratedPlanToDB());

        rightActions.add(exportTxtBtn);
        rightActions.add(exportCsvBtn);
        rightActions.add(savePlanBtn);

        actionBar.add(leftActions, BorderLayout.WEST);
        actionBar.add(rightActions, BorderLayout.EAST);
        panel.add(actionBar, BorderLayout.SOUTH);

        renderGeneratedPlan();
        return panel;
    }

    // =========================================================================
    // SUB-VIEW 3: SAVED DIET PLANS & REPLACEMENT AUDIT HISTORY
    // =========================================================================
    private JPanel buildSavedPlansView() {
        JPanel panel = new JPanel(new GridLayout(2, 1, 0, 12));
        panel.setOpaque(false);

        // Top: Saved Plans Table
        JPanel savedCard = createDarkCard();
        savedCard.setLayout(new BorderLayout(0, 8));

        JPanel topHeader = new JPanel(new BorderLayout());
        topHeader.setOpaque(false);
        JLabel sTitle = new JLabel("My Saved Diet Plans");
        sTitle.setFont(Theme.FONT_HEADER);
        sTitle.setForeground(Theme.TEXT_LIGHT);

        JPanel sBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        sBtns.setOpaque(false);

        JButton loadBtn = Theme.createPrimaryButton("Load Selected Plan");
        loadBtn.setPreferredSize(new Dimension(170, 34));
        loadBtn.addActionListener(e -> handleLoadSelectedSavedPlan());

        JButton importPreviewBtn = Theme.createSecondaryButton("Read Exported File");
        importPreviewBtn.setPreferredSize(new Dimension(155, 34));
        importPreviewBtn.addActionListener(e -> handleReadExportedFile());

        JButton deleteBtn = Theme.createSecondaryButton("Delete Plan");
        deleteBtn.setPreferredSize(new Dimension(110, 34));
        deleteBtn.addActionListener(e -> handleDeleteSelectedSavedPlan());

        JButton refreshBtn = Theme.createSecondaryButton("Refresh");
        refreshBtn.setPreferredSize(new Dimension(90, 34));
        refreshBtn.addActionListener(e -> loadSavedPlansAsync());

        sBtns.add(loadBtn);
        sBtns.add(importPreviewBtn);
        sBtns.add(deleteBtn);
        sBtns.add(refreshBtn);

        topHeader.add(sTitle, BorderLayout.WEST);
        topHeader.add(sBtns, BorderLayout.EAST);
        savedCard.add(topHeader, BorderLayout.NORTH);

        String[] cols = {"Plan ID", "Plan Title", "Goal", "Target kcal", "Plan kcal", "Protein", "Carbs", "Fats", "Est. Cost", "Created"};
        savedPlansTableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        savedPlansTable = new JTable(savedPlansTableModel);
        styleTable(savedPlansTable);
        savedPlansTable.setPreferredScrollableViewportSize(new Dimension(600, 170));
        JScrollPane savedScroll = Theme.createModernScrollPane(savedPlansTable);
        savedScroll.setPreferredSize(new Dimension(600, 185));
        savedCard.add(savedScroll, BorderLayout.CENTER);

        // Bottom: Meal Replacements Log
        JPanel repCard = createDarkCard();
        repCard.setLayout(new BorderLayout(0, 8));
        JLabel repTitle = new JLabel("Meal Replacement Audit History");
        repTitle.setFont(Theme.FONT_HEADER);
        repTitle.setForeground(Theme.TEXT_LIGHT);
        repCard.add(repTitle, BorderLayout.NORTH);

        String[] repCols = {"Plan ID", "Meal Slot", "Replaced Food (Old)", "New Food Selected", "Timestamp"};
        replacementHistoryModel = new DefaultTableModel(repCols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        replacementHistoryTable = new JTable(replacementHistoryModel);
        styleTable(replacementHistoryTable);
        replacementHistoryTable.setPreferredScrollableViewportSize(new Dimension(600, 150));
        JScrollPane repScroll = Theme.createModernScrollPane(replacementHistoryTable);
        repScroll.setPreferredSize(new Dimension(600, 165));
        repCard.add(repScroll, BorderLayout.CENTER);

        panel.add(savedCard);
        panel.add(repCard);
        return panel;
    }

    // =========================================================================
    // DATA LOADING & ACTIONS (Uses DietGenerationCoordinator + Thread/Runnable)
    // =========================================================================
    public void loadMemberDietState() {
        User user = UserSession.getCurrentUser();
        if (user == null) {
            return;
        }
        memberIdentityLabel.setText("Logged-In Member: " + user.getFullName() + " [" + user.getGymId() + "]");

        workerCoordinator.submitTask(new Runnable() {
            @Override
            public void run() {
                try {
                    final List<FoodItem> foods = foodItemDAO.getAllSafe();
                    final MemberDietPreference loadedPref = preferenceDAO.findByUserId(user.getId());
                    final List<PersonalizedDietPlan> plans = dietDAO.getPlansForUser(user.getId());

                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            cachedFoods = foods;
                            savedPlans = plans;
                            if (loadedPref != null) {
                                currentPref = loadedPref;
                                applyPreferenceToForm(loadedPref);
                            }
                            if (!plans.isEmpty() && activePlan == null) {
                                activePlan = plans.get(0);
                                renderGeneratedPlan();
                            }
                            updateSavedPlansTable(plans);
                        }
                    });
                } catch (Exception ex) {
                    System.err.println("Note loading member diet state: " + ex.getMessage());
                }
            }
        });
    }

    private void loadSavedPlansAsync() {
        User user = UserSession.getCurrentUser();
        if (user == null) {
            return;
        }
        workerCoordinator.submitTask(new Runnable() {
            @Override
            public void run() {
                try {
                    final List<PersonalizedDietPlan> plans = dietDAO.getPlansForUser(user.getId());
                    final List<MealReplacementRecord> reps = dietDAO.getReplacementHistoryForUser(user.getId());
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            savedPlans = plans;
                            updateSavedPlansTable(plans);
                            updateReplacementHistoryTable(reps);
                        }
                    });
                } catch (GymException ex) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            ThemedDialog.showError(DietPlannerPanel.this, "Load Error", ex.getMessage());
                        }
                    });
                }
            }
        });
    }

    private void previewCaloriesInteractive() {
        try {
            MemberDietPreference temp = readPreferenceFromForm(false);
            calorieService.computeAndApplyCalories(temp, null);
            bmrValLabel.setText("BMR: " + Math.round(temp.getBmr()) + " kcal");
            maintenanceValLabel.setText("Maintenance: " + temp.getMaintenanceCalories() + " kcal");
            recommendedCalLabel.setText("Recommended: " + temp.getTargetCalories() + " kcal");
            targetCaloriesReviewField.setText(String.valueOf(temp.getTargetCalories()));
        } catch (ValidationException ex) {
            ThemedDialog.showWarning(this, "Profile Validation", ex.getMessage());
        }
    }

    private void attachLiveCalorieListener(JTextField field) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { previewCaloriesSafely(); }
            @Override
            public void removeUpdate(DocumentEvent e) { previewCaloriesSafely(); }
            @Override
            public void changedUpdate(DocumentEvent e) { previewCaloriesSafely(); }
        });
    }

    private void previewCaloriesSafely() {
        if (suppressLiveCalorieOverwrite) {
            return;
        }
        try {
            String ageText = ageField.getText().trim();
            String heightText = heightField.getText().trim();
            String weightText = weightField.getText().trim();
            if (ageText.isEmpty() || heightText.isEmpty() || weightText.isEmpty()) {
                bmrValLabel.setText("BMR: -- kcal");
                maintenanceValLabel.setText("Maintenance: -- kcal");
                recommendedCalLabel.setText("Recommended: -- kcal");
                return;
            }
            int age = Integer.parseInt(ageText);
            double height = Double.parseDouble(heightText);
            double weight = Double.parseDouble(weightText);
            if (age < 12 || age > 100 || height < 100.0 || height > 250.0 || weight < 25.0 || weight > 300.0) {
                bmrValLabel.setText("BMR: -- kcal");
                maintenanceValLabel.setText("Maintenance: -- kcal");
                recommendedCalLabel.setText("Recommended: -- kcal");
                return;
            }
            String sex = (sexFemaleRadio != null && sexFemaleRadio.isSelected()) ? "Female" : "Male";
            String activity = getSelectedRadioText(activityRadios, CalorieCalculatorService.ACT_MODERATE);
            String goal = getSelectedRadioText(goalRadios, CalorieCalculatorService.GOAL_MAINTENANCE);

            double bmr = calorieService.calculateBmr(age, sex, height, weight);
            int maintenance = calorieService.calculateMaintenanceCalories(bmr, activity);
            int recommended = calorieService.calculateRecommendedTargetCalories(maintenance, goal);

            bmrValLabel.setText("BMR: " + Math.round(bmr) + " kcal");
            maintenanceValLabel.setText("Maintenance: " + maintenance + " kcal");
            recommendedCalLabel.setText("Recommended: " + recommended + " kcal");
            targetCaloriesReviewField.setText(String.valueOf(recommended));
        } catch (Exception ex) {
            bmrValLabel.setText("BMR: -- kcal");
            maintenanceValLabel.setText("Maintenance: -- kcal");
            recommendedCalLabel.setText("Recommended: -- kcal");
        }
    }

    private void handleSavePreferencesAndGenerate() {
        User user = UserSession.getCurrentUser();
        if (user == null) {
            ThemedDialog.showError(this, "Session Required", "Please sign in as a Member to generate a diet plan.");
            return;
        }

        try {
            final MemberDietPreference pref = readPreferenceFromForm(true);
            currentPref = pref;

            generatePlanBtn.setEnabled(false);
            generatePlanBtn.setText("Generating Personalized Plan...");

            workerCoordinator.submitTask(new Runnable() {
                @Override
                public void run() {
                    try {
                        List<FoodItem> foods = cachedFoods.isEmpty() ? foodItemDAO.getAllSafe() : cachedFoods;
                        cachedFoods = foods;

                        if (user.getId() > 0) {
                            preferenceDAO.saveOrUpdatePreference(pref);
                        }
                        final PersonalizedDietPlan generated = generatorService.generatePlan(user, pref, foods, activePlan);

                        SwingUtilities.invokeLater(new Runnable() {
                            @Override
                            public void run() {
                                generatePlanBtn.setEnabled(true);
                                generatePlanBtn.setText("Save Preferences & Generate Diet Plan");
                                activePlan = generated;
                                if (planCategoryFilterCombo != null) {
                                    planCategoryFilterCombo.setSelectedIndex(0);
                                }
                                renderGeneratedPlan();
                                switchSubView(VIEW_GENERATED);
                                ThemedDialog.showSuccess(
                                        DietPlannerPanel.this,
                                        "Personalized Plan Ready",
                                        "Generated your 5-meal daily plan matching " + generated.getTotalCalories()
                                                + " kcal (Target: " + generated.getTargetCalories() + " kcal)!\n"
                                                + "Click 'Replace' on any meal to swap items or 'Save Diet Plan' to store it."
                                );
                            }
                        });
                    } catch (final GymException ex) {
                        SwingUtilities.invokeLater(new Runnable() {
                            @Override
                            public void run() {
                                generatePlanBtn.setEnabled(true);
                                generatePlanBtn.setText("Save Preferences & Generate Diet Plan");
                                ThemedDialog.showWarning(DietPlannerPanel.this, "Diet Generation Notice", ex.getMessage());
                            }
                        });
                    }
                }
            });
        } catch (ValidationException ex) {
            ThemedDialog.showWarning(this, "Invalid Questionnaire Input", ex.getMessage());
        }
    }

    private void handleRegenerateFromCurrentPref() {
        handleSavePreferencesAndGenerate();
    }

    private void handleSaveGeneratedPlanToDB() {
        if (activePlan == null) {
            ThemedDialog.showWarning(this, "No Active Plan", "Please generate a diet plan first.");
            return;
        }
        User user = UserSession.getCurrentUser();
        if (user == null || user.getId() <= 0) {
            ThemedDialog.showError(this, "Login Required", "You must be logged in as a registered Member to save plans.");
            return;
        }

        activePlan.setUserId(user.getId());
        activePlan.setGymId(user.getGymId());
        activePlan.setMemberEmail(user.getEmail());

        savePlanBtn.setEnabled(false);
        savePlanBtn.setText("Saving...");

        workerCoordinator.submitTask(new Runnable() {
            @Override
            public void run() {
                try {
                    final int newId = dietDAO.savePersonalizedPlan(activePlan);
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            savePlanBtn.setEnabled(true);
                            savePlanBtn.setText("Save Diet Plan");
                            loadSavedPlansAsync();
                            if (onSummaryChanged != null) {
                                onSummaryChanged.run();
                            }
                            ThemedDialog.showSuccess(
                                    DietPlannerPanel.this,
                                    "Diet Plan Saved",
                                    "Saved '" + activePlan.getPlanTitle() + "' (Plan #" + newId + ") to your Member Profile."
                            );
                        }
                    });
                } catch (final GymException ex) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            savePlanBtn.setEnabled(true);
                            savePlanBtn.setText("Save Diet Plan");
                            ThemedDialog.showError(DietPlannerPanel.this, "Save Error", ex.getMessage());
                        }
                    });
                }
            }
        });
    }

    private void openReplaceDialogForSlot(String mealSlot) {
        if (activePlan == null) {
            return;
        }
        if (cachedFoods.isEmpty()) {
            cachedFoods = foodItemDAO.getAllSafe();
        }
        MealReplacementDialog dialog = new MealReplacementDialog(
                mainFrame, activePlan, mealSlot, currentPref, cachedFoods, replacementService);
        dialog.setVisible(true);

        ScoredFoodItem chosen = dialog.getSelectedReplacement();
        if (chosen == null) {
            return;
        }

        User user = UserSession.getCurrentUser();
        int userId = user != null ? user.getId() : 0;
        final MealReplacementRecord audit = replacementService.applyMealReplacement(activePlan, mealSlot, chosen, userId);
        renderGeneratedPlan();

        if (activePlan.getId() > 0 && userId > 0) {
            final DietPlanMeal updatedMeal = activePlan.getMeal(mealSlot);
            workerCoordinator.submitTask(new Runnable() {
                @Override
                public void run() {
                    try {
                        dietDAO.persistMealReplacement(activePlan, updatedMeal, audit);
                        SwingUtilities.invokeLater(() -> {
                            loadSavedPlansAsync();
                            if (onSummaryChanged != null) {
                                onSummaryChanged.run();
                            }
                        });
                    } catch (GymException ex) {
                        System.err.println("Note persisting meal replacement: " + ex.getMessage());
                    }
                }
            });
        }
    }

    private void renderGeneratedPlan() {
        mealsListContainer.removeAll();
        if (activePlan == null) {
            generatedTitleLabel.setText("No Personalized Diet Plan Generated Yet");
            generatedSubLabel.setText("Complete the MCQ Questionnaire in Tab 1 and click 'Save Preferences & Generate Diet Plan'.");
            sumCaloriesVal.setText("0 kcal");
            sumProteinVal.setText("0.0 g");
            sumCarbsVal.setText("0.0 g");
            sumFatsVal.setText("0.0 g");
            sumCostVal.setText("Rs. 0");

            JLabel emptyLbl = new JLabel("Complete your profile & MCQ preferences to generate a personalized 5-meal plan.");
            emptyLbl.setFont(Theme.FONT_BODY);
            emptyLbl.setForeground(Theme.TEXT_MUTED);
            emptyLbl.setBorder(new EmptyBorder(40, 20, 40, 20));
            mealsListContainer.add(emptyLbl);
        } else {
            activePlan.recalculateTotals();
            generatedTitleLabel.setText(activePlan.getPlanTitle() + (activePlan.getId() > 0 ? "  (Saved #" + activePlan.getId() + ")" : "  (Unsaved Preview)"));
            generatedSubLabel.setText("Goal: " + activePlan.getFitnessGoal()
                    + "  |  Body Type: " + activePlan.getBodyType() + " (Descriptive)"
                    + "  |  Target: " + activePlan.getTargetCalories() + " kcal"
                    + "  |  Budget Limit: Rs. " + String.format("%.0f", currentPref.getDailyBudget()));

            sumCaloriesVal.setText(activePlan.getTotalCalories() + " kcal");
            sumProteinVal.setText(String.format("%.1f g", activePlan.getTotalProtein()));
            sumCarbsVal.setText(String.format("%.1f g", activePlan.getTotalCarbs()));
            sumFatsVal.setText(String.format("%.1f g", activePlan.getTotalFats()));
            sumCostVal.setText("Rs. " + String.format("%.0f", activePlan.getTotalCost()));

            String catFilter = planCategoryFilterCombo != null ? (String) planCategoryFilterCombo.getSelectedItem() : "All Meals";
            DietRecommendationService recHelper = new DietRecommendationService();
            int shownCount = 0;
            for (DietPlanMeal meal : activePlan.getOrderedMeals()) {
                if (!"All Meals".equalsIgnoreCase(catFilter)) {
                    FoodItem probe = new FoodItem();
                    probe.setFoodName(meal.getFoodName());
                    probe.setFoodCategory(meal.getFoodCategory());
                    if (!recHelper.matchesCategoryFocus(probe, catFilter)) {
                        continue;
                    }
                }
                mealsListContainer.add(createMealRowCard(meal));
                mealsListContainer.add(Box.createVerticalStrut(8));
                shownCount++;
            }
            if (shownCount == 0) {
                JLabel noCatLbl = new JLabel("No meals in the current plan match category '" + catFilter + "'. Select 'All Meals' or use Replace to pick this category.");
                noCatLbl.setFont(Theme.FONT_BODY);
                noCatLbl.setForeground(Theme.TEXT_MUTED);
                noCatLbl.setBorder(new EmptyBorder(30, 16, 30, 16));
                mealsListContainer.add(noCatLbl);
            }
        }
        mealsListContainer.revalidate();
        mealsListContainer.repaint();
    }

    private JPanel createMealRowCard(DietPlanMeal meal) {
        JPanel card = new JPanel(new BorderLayout(12, 0));
        card.setBackground(Theme.CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(Theme.CARD_BORDER, 1, true),
                new EmptyBorder(12, 16, 12, 16)
        ));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 78));

        JPanel left = new JPanel();
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.setOpaque(false);

        String catBadge = (meal.getFoodCategory() != null && !meal.getFoodCategory().isEmpty())
                ? "  |  Category: " + meal.getFoodCategory()
                : "";
        String dietBadge = (meal.getDietaryClassification() != null && !meal.getDietaryClassification().isEmpty())
                ? "  |  " + meal.getDietaryClassification()
                : "";
        String cuisineBadge = (meal.getCuisine() != null && !meal.getCuisine().isEmpty())
                ? " (" + meal.getCuisine() + ")"
                : "";

        JLabel slotLabel = new JLabel(meal.getMealSlot().toUpperCase() + catBadge + dietBadge + cuisineBadge + "  •  " + meal.getMatchScore() + "% Match");
        slotLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));
        slotLabel.setForeground(Theme.ROLE_TRAINER_COLOR);

        JLabel foodLabel = new JLabel(meal.getFoodName() + "   [" + meal.getServingSize() + "]");
        foodLabel.setFont(Theme.FONT_BOLD);
        foodLabel.setForeground(Theme.TEXT_LIGHT);

        JLabel macrosLabel = new JLabel(
                meal.getCalories() + " kcal   |   Protein: " + String.format("%.1fg", meal.getProtein())
                + "   |   Carbs: " + String.format("%.1fg", meal.getCarbohydrates())
                + "   |   Fats: " + String.format("%.1fg", meal.getFats())
                + "   |   Est. Cost: Rs. " + String.format("%.0f", meal.getCost())
        );
        macrosLabel.setFont(Theme.FONT_SMALL);
        macrosLabel.setForeground(Theme.TEXT_MUTED);

        left.add(slotLabel);
        left.add(Box.createVerticalStrut(2));
        left.add(foodLabel);
        left.add(Box.createVerticalStrut(3));
        left.add(macrosLabel);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 8));
        right.setOpaque(false);
        JButton replaceBtn = Theme.createSecondaryButton("Replace");
        replaceBtn.setFont(Theme.FONT_SMALL);
        replaceBtn.setPreferredSize(new Dimension(95, 34));
        replaceBtn.addActionListener(e -> openReplaceDialogForSlot(meal.getMealSlot()));
        right.add(replaceBtn);

        card.add(left, BorderLayout.CENTER);
        card.add(right, BorderLayout.EAST);
        return card;
    }

    private void handleExportPlan(boolean asText) {
        if (activePlan == null) {
            ThemedDialog.showWarning(this, "No Plan", "Please generate or load a diet plan before exporting.");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(asText ? "dynamis_personalized_diet.txt" : "dynamis_personalized_diet.csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        final File target = chooser.getSelectedFile();
        workerCoordinator.submitTask(new Runnable() {
            @Override
            public void run() {
                try {
                    if (asText) {
                        DietExportUtil.exportPlanToText(activePlan, currentPref, target);
                    } else {
                        DietExportUtil.exportPlanToCSV(activePlan, target);
                    }
                    SwingUtilities.invokeLater(() -> ThemedDialog.showSuccess(
                            DietPlannerPanel.this,
                            "Export Complete",
                            "Exported diet plan successfully to:\n" + target.getAbsolutePath()
                    ));
                } catch (final GymException ex) {
                    SwingUtilities.invokeLater(() -> ThemedDialog.showError(DietPlannerPanel.this, "Export Error", ex.getMessage()));
                }
            }
        });
    }

    private void handleReadExportedFile() {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        final File source = chooser.getSelectedFile();
        workerCoordinator.submitTask(new Runnable() {
            @Override
            public void run() {
                try {
                    List<String> lines = DietExportUtil.readDietPlanFileLines(source);
                    StringBuilder content = new StringBuilder();
                    for (String l : lines) {
                        content.append(l).append("\n");
                    }
                    SwingUtilities.invokeLater(() -> {
                        JTextArea area = new JTextArea(content.toString(), 18, 60);
                        area.setEditable(false);
                        area.setFont(new Font("Consolas", Font.PLAIN, 12));
                        area.setBackground(Theme.INPUT_BG);
                        area.setForeground(Theme.TEXT_LIGHT);
                        JOptionPane.showMessageDialog(DietPlannerPanel.this,
                                Theme.createModernScrollPane(area),
                                "Imported Diet Plan Preview: " + source.getName(),
                                JOptionPane.PLAIN_MESSAGE);
                    });
                } catch (final GymException ex) {
                    SwingUtilities.invokeLater(() -> ThemedDialog.showError(DietPlannerPanel.this, "Read Error", ex.getMessage()));
                }
            }
        });
    }

    private void handleLoadSelectedSavedPlan() {
        int row = savedPlansTable.getSelectedRow();
        if (row < 0 || row >= savedPlans.size()) {
            ThemedDialog.showWarning(this, "No Plan Selected", "Please select a saved diet plan row first.");
            return;
        }
        activePlan = savedPlans.get(row);
        renderGeneratedPlan();
        switchSubView(VIEW_GENERATED);
    }

    private void handleDeleteSelectedSavedPlan() {
        int row = savedPlansTable.getSelectedRow();
        if (row < 0 || row >= savedPlans.size()) {
            ThemedDialog.showWarning(this, "No Plan Selected", "Select a saved plan row to delete.");
            return;
        }
        final PersonalizedDietPlan target = savedPlans.get(row);
        User user = UserSession.getCurrentUser();
        if (user == null) return;

        if (!ThemedDialog.showConfirm(this, "Delete Saved Plan", "Delete Plan #" + target.getId() + "?",
                "Remove '" + target.getPlanTitle() + "' from your saved history?", "Delete", "Cancel")) {
            return;
        }

        workerCoordinator.submitTask(new Runnable() {
            @Override
            public void run() {
                try {
                    dietDAO.deletePlan(target.getId(), user.getId());
                    SwingUtilities.invokeLater(() -> {
                        if (activePlan != null && activePlan.getId() == target.getId()) {
                            activePlan = null;
                            renderGeneratedPlan();
                        }
                        loadSavedPlansAsync();
                        if (onSummaryChanged != null) onSummaryChanged.run();
                    });
                } catch (GymException ex) {
                    SwingUtilities.invokeLater(() -> ThemedDialog.showError(DietPlannerPanel.this, "Delete Error", ex.getMessage()));
                }
            }
        });
    }

    // =========================================================================
    // FORM HELPERS & INPUT VALIDATION
    // =========================================================================
    private MemberDietPreference readPreferenceFromForm(boolean includeManualCalorieOverride) throws ValidationException {
        MemberDietPreference p = new MemberDietPreference();
        User user = UserSession.getCurrentUser();
        if (user != null) {
            p.setUserId(user.getId());
            p.setGymId(user.getGymId());
            p.setMemberEmail(user.getEmail());
        }

        try {
            p.setAge(Integer.parseInt(ageField.getText().trim()));
        } catch (NumberFormatException ex) {
            throw new ValidationException("Age must be a valid integer (e.g. 24).");
        }
        try {
            p.setHeightCm(Double.parseDouble(heightField.getText().trim()));
        } catch (NumberFormatException ex) {
            throw new ValidationException("Height must be a valid number in cm (e.g. 172).");
        }
        try {
            p.setWeightKg(Double.parseDouble(weightField.getText().trim()));
        } catch (NumberFormatException ex) {
            throw new ValidationException("Current Weight must be a valid number in kg (e.g. 70).");
        }
        try {
            p.setDailyBudget(Double.parseDouble(budgetField.getText().trim()));
        } catch (NumberFormatException ex) {
            throw new ValidationException("Daily Food Budget must be a valid amount in Rs. (e.g. 350).");
        }

        p.setSex(sexFemaleRadio.isSelected() ? "Female" : "Male");
        p.setBodyType(getSelectedRadioText(bodyTypeRadios, "Not sure"));
        p.setFitnessGoal(getSelectedRadioText(goalRadios, CalorieCalculatorService.GOAL_MAINTENANCE));
        p.setActivityLevel(getSelectedRadioText(activityRadios, CalorieCalculatorService.ACT_MODERATE));
        p.setDietaryPreference(getSelectedRadioText(dietRadios, "Vegetarian"));
        p.setPreferredCuisine((String) cuisineCombo.getSelectedItem());
        p.setPreferredCategory(categoryCombo != null ? (String) categoryCombo.getSelectedItem() : "All Categories");
        p.setMacroPreference(macroBalancedRadio.isSelected() ? "Balanced" : "High-Protein");
        p.setMealsPerDay(meals3Radio.isSelected() ? 3 : (meals4Radio.isSelected() ? 4 : 5));
        p.setDislikedFoods(dislikesField.getText().trim());

        StringBuilder allergiesSb = new StringBuilder();
        for (JCheckBox cb : allergenCheckBoxes) {
            if (cb.isSelected()) {
                if (allergiesSb.length() > 0) allergiesSb.append(", ");
                allergiesSb.append(cb.getText());
            }
        }
        String extraAllergies = customAllergyField.getText().trim();
        if (!extraAllergies.isEmpty()) {
            if (allergiesSb.length() > 0) allergiesSb.append(", ");
            allergiesSb.append(extraAllergies);
        }
        p.setAllergies(allergiesSb.toString());

        Integer overrideCal = null;
        if (includeManualCalorieOverride && !targetCaloriesReviewField.getText().trim().isEmpty()) {
            try {
                overrideCal = Integer.parseInt(targetCaloriesReviewField.getText().trim());
            } catch (NumberFormatException ex) {
                throw new ValidationException("Target Calories must be a valid whole number (e.g. 2200).");
            }
        }
        calorieService.computeAndApplyCalories(p, overrideCal);
        return p;
    }

    private void applyPreferenceToForm(MemberDietPreference p) {
        suppressLiveCalorieOverwrite = true;
        try {
            ageField.setText(String.valueOf(p.getAge()));
            heightField.setText(String.valueOf(p.getHeightCm()));
            weightField.setText(String.valueOf(p.getWeightKg()));
            budgetField.setText(String.valueOf((int) p.getDailyBudget()));
            dislikesField.setText(p.getDislikedFoods() != null ? p.getDislikedFoods() : "");

            if ("Female".equalsIgnoreCase(p.getSex())) sexFemaleRadio.setSelected(true);
            else sexMaleRadio.setSelected(true);

            selectRadioByText(bodyTypeRadios, p.getBodyType());
            updateBodyTypeDescription();
            selectRadioByText(goalRadios, p.getFitnessGoal());
            selectRadioByText(activityRadios, p.getActivityLevel());
            selectRadioByText(dietRadios, p.getDietaryPreference());
            cuisineCombo.setSelectedItem(p.getPreferredCuisine());
            if (categoryCombo != null && p.getPreferredCategory() != null) {
                categoryCombo.setSelectedItem(p.getPreferredCategory());
            }

            if ("Balanced".equalsIgnoreCase(p.getMacroPreference())) macroBalancedRadio.setSelected(true);
            else macroHighProteinRadio.setSelected(true);

            if (p.getMealsPerDay() == 3) meals3Radio.setSelected(true);
            else if (p.getMealsPerDay() == 4) meals4Radio.setSelected(true);
            else meals5Radio.setSelected(true);

            String allergiesLower = p.getAllergies() != null ? p.getAllergies().toLowerCase() : "";
            StringBuilder remaining = new StringBuilder();
            for (JCheckBox cb : allergenCheckBoxes) {
                boolean checked = allergiesLower.contains(cb.getText().toLowerCase());
                cb.setSelected(checked);
            }
            if (p.getAllergies() != null) {
                for (String token : p.getAllergies().split(",")) {
                    String t = token.trim();
                    boolean isKnown = false;
                    for (JCheckBox cb : allergenCheckBoxes) {
                        if (cb.getText().equalsIgnoreCase(t)) {
                            isKnown = true;
                            break;
                        }
                    }
                    if (!isKnown && !t.isEmpty()) {
                        if (remaining.length() > 0) remaining.append(", ");
                        remaining.append(t);
                    }
                }
            }
            customAllergyField.setText(remaining.toString());

            bmrValLabel.setText("BMR: " + Math.round(p.getBmr()) + " kcal");
            maintenanceValLabel.setText("Maintenance: " + p.getMaintenanceCalories() + " kcal");
            recommendedCalLabel.setText("Recommended: " + p.getTargetCalories() + " kcal");
            targetCaloriesReviewField.setText(String.valueOf(p.getTargetCalories()));
        } finally {
            suppressLiveCalorieOverwrite = false;
        }
    }

    private void updateSavedPlansTable(List<PersonalizedDietPlan> plans) {
        savedPlansTableModel.setRowCount(0);
        for (PersonalizedDietPlan p : plans) {
            savedPlansTableModel.addRow(new Object[]{
                    p.getId(),
                    p.getPlanTitle(),
                    p.getFitnessGoal(),
                    p.getTargetCalories() + " kcal",
                    p.getTotalCalories() + " kcal",
                    String.format("%.1fg", p.getTotalProtein()),
                    String.format("%.1fg", p.getTotalCarbs()),
                    String.format("%.1fg", p.getTotalFats()),
                    "Rs. " + String.format("%.0f", p.getTotalCost()),
                    p.getCreatedAt() != null ? p.getCreatedAt().toString() : "--"
            });
        }
    }

    private void updateReplacementHistoryTable(List<MealReplacementRecord> reps) {
        replacementHistoryModel.setRowCount(0);
        for (MealReplacementRecord r : reps) {
            replacementHistoryModel.addRow(new Object[]{
                    r.getPlanId(),
                    r.getMealSlot(),
                    r.getOldFoodName(),
                    r.getNewFoodName(),
                    r.getReplacedAt() != null ? r.getReplacedAt().toString() : "--"
            });
        }
    }

    private void updateBodyTypeDescription() {
        String bt = getSelectedRadioText(bodyTypeRadios, "Not sure");
        bodyTypeDescLabel.setText(calorieService.getDescriptiveBodyTypeNote(bt));
    }

    private JPanel createDarkCard() {
        JPanel card = new JPanel();
        card.setBackground(Theme.CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(Theme.CARD_BORDER, 1, true),
                new EmptyBorder(14, 15, 14, 15)
        ));
        return card;
    }

    private JLabel createSectionHeader(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(Theme.FONT_HEADER);
        lbl.setForeground(Theme.ACCENT_PRIMARY);
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        return lbl;
    }

    private JRadioButton createStyledRadio(String text, boolean selected) {
        JRadioButton rb = new JRadioButton(text, selected);
        rb.setOpaque(false);
        rb.setForeground(Theme.TEXT_LIGHT);
        rb.setFont(Theme.FONT_SMALL);
        rb.setFocusPainted(false);
        return rb;
    }

    private JPanel wrapLabeled(String labelText, JComponent comp) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setOpaque(false);
        JLabel lbl = Theme.createFieldLabel(labelText);
        lbl.setFont(Theme.FONT_SMALL);
        comp.setPreferredSize(new Dimension(110, 34));
        p.add(lbl, BorderLayout.NORTH);
        p.add(comp, BorderLayout.CENTER);
        return p;
    }

    private JPanel createMiniSummaryCard(String title, JLabel valLabel, Color accent) {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Theme.CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(accent, 1, true),
                new EmptyBorder(10, 14, 10, 14)
        ));
        JLabel t = new JLabel(title);
        t.setFont(new Font("Segoe UI", Font.BOLD, 11));
        t.setForeground(Theme.TEXT_MUTED);
        valLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        valLabel.setForeground(Theme.TEXT_LIGHT);
        card.add(t);
        card.add(Box.createVerticalStrut(4));
        card.add(valLabel);
        return card;
    }

    private String getSelectedRadioText(List<JRadioButton> radios, String fallback) {
        for (JRadioButton rb : radios) {
            if (rb.isSelected()) return rb.getText();
        }
        return fallback;
    }

    private void selectRadioByText(List<JRadioButton> radios, String target) {
        if (target == null) return;
        for (JRadioButton rb : radios) {
            if (rb.getText().equalsIgnoreCase(target.trim())) {
                rb.setSelected(true);
                return;
            }
        }
    }

    private void styleTable(JTable table) {
        table.setBackground(Theme.CARD_BG);
        table.setForeground(Theme.TEXT_LIGHT);
        table.setFont(Theme.FONT_SMALL);
        table.setRowHeight(32);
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
        table.getTableHeader().setPreferredSize(new Dimension(table.getTableHeader().getWidth(), 32));
        table.getTableHeader().setReorderingAllowed(false);
    }

    public int getSavedPlansCount() {
        return savedPlans.size();
    }

    public PersonalizedDietPlan getActivePlan() {
        return activePlan;
    }
}
