/**
 * Date: 2026-11-21
 */
package com.gym.ui.dashboard;

import com.gym.dao.BookingDAO;
import com.gym.dao.PersonalizedDietDAO;
import com.gym.dao.ReceptionistDAO;
import com.gym.dao.UserDAO;
import com.gym.model.BookedSession;
import com.gym.model.DietPlanMeal;
import com.gym.model.FeePayment;
import com.gym.model.PersonalizedDietPlan;
import com.gym.model.Role;
import com.gym.model.User;
import com.gym.session.UserSession;
import com.gym.ui.BookClassDialog;
import com.gym.ui.MainFrame;
import com.gym.ui.Theme;
import com.gym.ui.ThemedDialog;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class MemberDashboard extends BaseDashboard {

    private JLabel membershipStatusVal;
    private JLabel membershipStatusSub;
    private JLabel membershipDaysVal;
    private JLabel membershipDaysSub;
    private JLabel attendanceVal;
    private JLabel attendanceSub;
    private JLabel assignedTrainerVal;
    private JLabel assignedTrainerSub;
    private JLabel nextClassVal;
    private JLabel nextClassSub;

    private JLabel bookedBadge;
    private DefaultTableModel bookedTableModel;
    private JTable bookedTable;
    private CardLayout bookedCardLayout;
    private JPanel bookedCardContainer;
    private JButton cancelBookingBtn;

    private DefaultTableModel scheduleModel;
    private JLabel trainerNote;
    private JLabel summaryMembershipExpiry;
    private JLabel summaryBookedCount;
    private JLabel summaryTotalSpend;
    private JLabel summaryNextSession;

    private JPanel activeSectionPanel;
    private JPanel overviewCenterPanel;
    private JPanel customDietSectionPanel;
    private JButton tabOverviewBtn;
    private JButton tabCustomDietBtn;
    private boolean showingCustomDietTab = false;

    private CardLayout customDietCardLayout;
    private JPanel customDietCardContainer;
    private JLabel customDietHeaderBadge;
    private JLabel customDietMacrosSummary;
    private DefaultTableModel customDietTableModel;
    private JTable customDietTable;

    private final BookingDAO bookingDAO = new BookingDAO();
    private final PersonalizedDietDAO personalizedDietDAO = new PersonalizedDietDAO();
    private List<BookedSession> currentBookings = new ArrayList<>();

    public MemberDashboard(MainFrame mainFrame) {
        super(mainFrame, "Member Workspace", Role.MEMBER);
        buildDashboard();
        loadBookedSessions();
    }

    private void buildDashboard() {
        contentPanel.setLayout(new BorderLayout(0, 14));

        // Top Metrics (1 Row, 5 Columns)
        JPanel metricsPanel = new JPanel(new GridLayout(1, 5, 12, 0));
        metricsPanel.setOpaque(false);

        membershipStatusVal = new JLabel("ACTIVE");
        membershipStatusSub = new JLabel("Monthly Pass");
        metricsPanel.add(createMetricCard("MEMBERSHIP STATUS", "ACTIVE", "Monthly Pass", Theme.ROLE_MEMBER_COLOR, membershipStatusVal, membershipStatusSub));

        membershipDaysVal = new JLabel("30 Days Left");
        membershipDaysSub = new JLabel("Valid until --");
        metricsPanel.add(createMetricCard("MEMBERSHIP DAYS LEFT", "30 Days Left", "Valid until --", Theme.ROLE_OWNER_COLOR, membershipDaysVal, membershipDaysSub));

        attendanceVal = new JLabel("0 Days");
        attendanceSub = new JLabel("Verified Check-ins");
        metricsPanel.add(createMetricCard("WORKOUT ATTENDANCE", "0 Days", "Verified Check-ins", Theme.SUCCESS_COLOR, attendanceVal, attendanceSub));

        assignedTrainerVal = new JLabel("Alex Rivera");
        assignedTrainerSub = new JLabel("Personal Training - Tier 1");
        metricsPanel.add(createMetricCard("ASSIGNED TRAINER", "Alex Rivera", "Personal Training - Tier 1", Theme.ROLE_TRAINER_COLOR, assignedTrainerVal, assignedTrainerSub));

        nextClassVal = new JLabel("No Bookings");
        nextClassSub = new JLabel("Book a class to start");
        metricsPanel.add(createMetricCard("NEXT CLASS", "No Bookings", "Book a class to start", Theme.ACCENT_PRIMARY, nextClassVal, nextClassSub));

        // Navigation Tabs directly below the Top Metric Cards
        JPanel navBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        navBar.setOpaque(false);

        tabOverviewBtn = createDashboardTabButton("Workspace Overview");
        tabCustomDietBtn = createDashboardTabButton("Custom Diet Plan");
        tabOverviewBtn.addActionListener(e -> switchDashboardTab(false));
        tabCustomDietBtn.addActionListener(e -> switchDashboardTab(true));

        navBar.add(tabOverviewBtn);
        navBar.add(tabCustomDietBtn);

        JPanel topHeaderArea = new JPanel(new BorderLayout(0, 12));
        topHeaderArea.setOpaque(false);
        topHeaderArea.add(metricsPanel, BorderLayout.NORTH);
        topHeaderArea.add(navBar, BorderLayout.SOUTH);

        contentPanel.add(topHeaderArea, BorderLayout.NORTH);

        // Center Panel (2 Columns) for Workspace Overview
        overviewCenterPanel = new JPanel(new GridLayout(1, 2, 20, 0));
        overviewCenterPanel.setOpaque(false);
        JPanel centerPanel = overviewCenterPanel;

        // LEFT COLUMN: Weekly Workout Schedule + My Booked Sessions
        JPanel leftColumn = new JPanel();
        leftColumn.setLayout(new BoxLayout(leftColumn, BoxLayout.Y_AXIS));
        leftColumn.setOpaque(false);

        // 1. My Weekly Workout Schedule Card
        JPanel scheduleCard = new JPanel(new BorderLayout());
        scheduleCard.setBackground(Theme.CARD_BG);
        scheduleCard.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(Theme.CARD_BORDER, 1, true),
                new EmptyBorder(18, 18, 18, 18)
        ));

        JLabel schedTitle = new JLabel("My Weekly Workout Schedule");
        schedTitle.setFont(Theme.FONT_HEADER);
        schedTitle.setForeground(Theme.TEXT_LIGHT);
        scheduleCard.add(schedTitle, BorderLayout.NORTH);

        String[] cols = {"Day", "Workout Target", "Trainer", "Time Slot"};
        scheduleModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        updateWorkoutSchedule(UserSession.getAssignedTrainer());

        JTable table = new JTable(scheduleModel);
        styleTable(table);

        // Ample column widths so Workout Target and Trainer names do not truncate with (...)
        table.getColumnModel().getColumn(0).setPreferredWidth(95);  // Day
        table.getColumnModel().getColumn(1).setPreferredWidth(210); // Workout Target
        table.getColumnModel().getColumn(2).setPreferredWidth(140); // Trainer
        table.getColumnModel().getColumn(3).setPreferredWidth(95);  // Time Slot

        JScrollPane scrollPane = Theme.createModernScrollPane(table);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
        scrollPane.setPreferredSize(new Dimension(scrollPane.getPreferredSize().width, 215));
        scheduleCard.add(scrollPane, BorderLayout.CENTER);

        // 2. My Booked Sessions Card (Positioned directly under weekly schedule)
        JPanel bookedCard = new JPanel(new BorderLayout(0, 12));
        bookedCard.setBackground(Theme.CARD_BG);
        bookedCard.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(Theme.CARD_BORDER, 1, true),
                new EmptyBorder(18, 18, 18, 18)
        ));

        // Booked Header
        JPanel bookedHeader = new JPanel(new BorderLayout());
        bookedHeader.setOpaque(false);

        JPanel bookedHeaderLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        bookedHeaderLeft.setOpaque(false);

        JLabel bookedTitle = new JLabel("My Booked Sessions");
        bookedTitle.setFont(Theme.FONT_HEADER);
        bookedTitle.setForeground(Theme.TEXT_LIGHT);

        bookedBadge = new JLabel("0 Sessions");
        bookedBadge.setFont(Theme.FONT_SMALL);
        bookedBadge.setForeground(Theme.ACCENT_PRIMARY);

        bookedHeaderLeft.add(bookedTitle);
        bookedHeaderLeft.add(bookedBadge);

        // Booked Header Right - Actions
        JPanel bookedHeaderRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        bookedHeaderRight.setOpaque(false);

        JButton bookMoreBtn = Theme.createSecondaryButton("+ Book Class");
        bookMoreBtn.setFont(Theme.FONT_SMALL);
        bookMoreBtn.setPreferredSize(new Dimension(110, 32));
        bookMoreBtn.addActionListener(e -> openBookClassDialog());

        cancelBookingBtn = Theme.createSecondaryButton("Cancel Selected");
        cancelBookingBtn.setFont(Theme.FONT_SMALL);
        cancelBookingBtn.setPreferredSize(new Dimension(125, 32));
        cancelBookingBtn.setEnabled(false);
        cancelBookingBtn.addActionListener(e -> handleCancelBooking());

        bookedHeaderRight.add(bookMoreBtn);
        bookedHeaderRight.add(cancelBookingBtn);

        bookedHeader.add(bookedHeaderLeft, BorderLayout.WEST);
        bookedHeader.add(bookedHeaderRight, BorderLayout.EAST);
        bookedCard.add(bookedHeader, BorderLayout.NORTH);

        // Booked Content Container (CardLayout: EMPTY vs TABLE)
        bookedCardLayout = new CardLayout();
        bookedCardContainer = new JPanel(bookedCardLayout);
        bookedCardContainer.setOpaque(false);

        // Empty state view
        JPanel emptyPanel = new JPanel();
        emptyPanel.setLayout(new BoxLayout(emptyPanel, BoxLayout.Y_AXIS));
        emptyPanel.setOpaque(false);
        emptyPanel.setBorder(new EmptyBorder(35, 20, 35, 20));

        JLabel emptyIcon = new JLabel("📅");
        emptyIcon.setFont(new Font("Segoe UI", Font.PLAIN, 32));
        emptyIcon.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel emptyMsg = new JLabel("No fitness sessions booked yet.");
        emptyMsg.setFont(Theme.FONT_BOLD);
        emptyMsg.setForeground(Theme.TEXT_LIGHT);
        emptyMsg.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel emptySub = new JLabel("Click 'Book a Fitness Class' in Member Quick Actions to reserve your spot!");
        emptySub.setFont(Theme.FONT_SMALL);
        emptySub.setForeground(Theme.TEXT_MUTED);
        emptySub.setAlignmentX(Component.CENTER_ALIGNMENT);

        emptyPanel.add(emptyIcon);
        emptyPanel.add(Box.createVerticalStrut(8));
        emptyPanel.add(emptyMsg);
        emptyPanel.add(Box.createVerticalStrut(4));
        emptyPanel.add(emptySub);

        // Table view
        String[] bookedCols = {"Class", "Duration", "Schedule Slot", "Status"};
        bookedTableModel = new DefaultTableModel(bookedCols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        bookedTable = new JTable(bookedTableModel);
        styleTable(bookedTable);

        // Dynamically enable/disable Cancel button based on row selection
        bookedTable.getSelectionModel().addListSelectionListener(e -> {
            cancelBookingBtn.setEnabled(bookedTable.getSelectedRow() >= 0);
        });

        // Custom highlight for Status column (column index 3)
        bookedTable.getColumnModel().getColumn(3).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(tbl, value, isSelected, false, row, column);
                c.setFont(Theme.FONT_BOLD);
                String valStr = value != null ? value.toString() : "";
                if (valStr.toUpperCase().contains("EXPIRED")) {
                    c.setForeground(Theme.ERROR_COLOR);
                } else {
                    c.setForeground(Theme.SUCCESS_COLOR);
                }
                if (!isSelected) {
                    c.setBackground(row % 2 == 0 ? Theme.CARD_BG : new Color(30, 34, 46));
                }
                setHorizontalAlignment(JLabel.CENTER);
                setBorder(new EmptyBorder(0, 10, 0, 10));
                return c;
            }
        });

        // Column widths for 4 columns
        bookedTable.getColumnModel().getColumn(0).setPreferredWidth(210); // Class
        bookedTable.getColumnModel().getColumn(1).setPreferredWidth(95);  // Duration
        bookedTable.getColumnModel().getColumn(2).setPreferredWidth(190); // Schedule Slot
        bookedTable.getColumnModel().getColumn(3).setPreferredWidth(160); // Status (e.g. CONFIRMED (28d left))

        JScrollPane bookedScrollPane = Theme.createModernScrollPane(bookedTable);
        bookedScrollPane.setBorder(BorderFactory.createEmptyBorder());
        bookedScrollPane.setPreferredSize(new Dimension(bookedScrollPane.getPreferredSize().width, 180));

        bookedCardContainer.add(emptyPanel, "EMPTY");
        bookedCardContainer.add(bookedScrollPane, "TABLE");

        bookedCard.add(bookedCardContainer, BorderLayout.CENTER);

        // Assemble Left Column
        leftColumn.add(scheduleCard);
        leftColumn.add(Box.createVerticalStrut(18));
        leftColumn.add(bookedCard);

        // RIGHT COLUMN: Quick Actions Card + Session Overview Card
        JPanel rightColumn = new JPanel();
        rightColumn.setLayout(new BoxLayout(rightColumn, BoxLayout.Y_AXIS));
        rightColumn.setOpaque(false);

        // Quick Actions Card
        JPanel actionCard = new JPanel();
        actionCard.setLayout(new BoxLayout(actionCard, BoxLayout.Y_AXIS));
        actionCard.setBackground(Theme.CARD_BG);
        actionCard.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(Theme.CARD_BORDER, 1, true),
                new EmptyBorder(22, 24, 22, 24)
        ));

        JLabel actionTitle = new JLabel("Member Quick Actions");
        actionTitle.setFont(Theme.FONT_HEADER);
        actionTitle.setForeground(Theme.TEXT_LIGHT);

        JButton bookClassBtn = Theme.createPrimaryButton("Book a Fitness Class");
        bookClassBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        bookClassBtn.addActionListener(e -> openBookClassDialog());

        JButton dietPlannerBtn = Theme.createSecondaryButton("Personalized Diet Planner");
        dietPlannerBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        dietPlannerBtn.addActionListener(e -> mainFrame.showDietPlanner());

        JButton renewBtn = Theme.createSecondaryButton("Renew / Upgrade Membership");
        renewBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        renewBtn.addActionListener(e -> mainFrame.showChooseMembership(true));

        actionCard.add(actionTitle);
        actionCard.add(Box.createVerticalStrut(18));
        actionCard.add(bookClassBtn);
        actionCard.add(Box.createVerticalStrut(12));
        actionCard.add(dietPlannerBtn);
        actionCard.add(Box.createVerticalStrut(12));
        actionCard.add(renewBtn);

        // Summary Card
        JPanel summaryCard = new JPanel();
        summaryCard.setLayout(new BoxLayout(summaryCard, BoxLayout.Y_AXIS));
        summaryCard.setBackground(Theme.CARD_BG);
        summaryCard.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(Theme.CARD_BORDER, 1, true),
                new EmptyBorder(20, 24, 20, 24)
        ));

        JLabel summaryTitle = new JLabel("Bookings & Activity Summary");
        summaryTitle.setFont(Theme.FONT_HEADER);
        summaryTitle.setForeground(Theme.TEXT_LIGHT);

        summaryMembershipExpiry = new JLabel("• Membership Validity: 30 Days Remaining");
        summaryMembershipExpiry.setFont(Theme.FONT_BODY);
        summaryMembershipExpiry.setForeground(Theme.ROLE_OWNER_COLOR);

        summaryBookedCount = new JLabel("• Total Booked Sessions: 0");
        summaryBookedCount.setFont(Theme.FONT_BODY);
        summaryBookedCount.setForeground(Theme.TEXT_LIGHT);

        summaryTotalSpend = new JLabel("• Total Classes Investment: Rs. 0");
        summaryTotalSpend.setFont(Theme.FONT_BODY);
        summaryTotalSpend.setForeground(Theme.SUCCESS_COLOR);

        summaryNextSession = new JLabel("• Upcoming Session: None");
        summaryNextSession.setFont(Theme.FONT_BODY);
        summaryNextSession.setForeground(Theme.TEXT_MUTED);

        trainerNote = new JLabel("• Trainer Guidance: Available on gym floor");
        trainerNote.setFont(Theme.FONT_BODY);
        trainerNote.setForeground(Theme.TEXT_MUTED);

        summaryCard.add(summaryTitle);
        summaryCard.add(Box.createVerticalStrut(14));
        summaryCard.add(summaryMembershipExpiry);
        summaryCard.add(Box.createVerticalStrut(8));
        summaryCard.add(summaryBookedCount);
        summaryCard.add(Box.createVerticalStrut(8));
        summaryCard.add(summaryTotalSpend);
        summaryCard.add(Box.createVerticalStrut(8));
        summaryCard.add(summaryNextSession);
        summaryCard.add(Box.createVerticalStrut(8));
        summaryCard.add(trainerNote);

        rightColumn.add(actionCard);
        rightColumn.add(Box.createVerticalStrut(18));
        rightColumn.add(summaryCard);

        centerPanel.add(leftColumn);
        centerPanel.add(rightColumn);

        customDietSectionPanel = buildLatestCustomDietSection();

        activeSectionPanel = new JPanel(new BorderLayout());
        activeSectionPanel.setOpaque(false);
        contentPanel.add(activeSectionPanel, BorderLayout.CENTER);

        switchDashboardTab(false);
    }

    private JButton createDashboardTabButton(String title) {
        JButton btn = new JButton(title) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                super.paintComponent(g);
                g2.dispose();
            }
        };
        btn.setFont(Theme.FONT_BOLD);
        btn.setForeground(Theme.TEXT_LIGHT);
        btn.setBackground(Theme.ACCENT_SECONDARY);
        btn.setFocusPainted(false);
        btn.setContentAreaFilled(false);
        btn.setBorder(new EmptyBorder(8, 18, 8, 18));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    public void switchDashboardTab(boolean showCustomDiet) {
        this.showingCustomDietTab = showCustomDiet;
        tabOverviewBtn.setBackground(!showCustomDiet ? Theme.ACCENT_PRIMARY : Theme.ACCENT_SECONDARY);
        tabCustomDietBtn.setBackground(showCustomDiet ? Theme.ACCENT_PRIMARY : Theme.ACCENT_SECONDARY);
        tabOverviewBtn.repaint();
        tabCustomDietBtn.repaint();

        activeSectionPanel.removeAll();
        activeSectionPanel.add(showCustomDiet ? customDietSectionPanel : overviewCenterPanel, BorderLayout.CENTER);
        activeSectionPanel.revalidate();
        activeSectionPanel.repaint();

        if (showCustomDiet) {
            loadLatestSavedDietPlan();
        }
    }

    private JPanel buildLatestCustomDietSection() {
        JPanel sectionCard = new JPanel(new BorderLayout(0, 10));
        sectionCard.setBackground(Theme.CARD_BG);
        sectionCard.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(Theme.CARD_BORDER, 1, true),
                new EmptyBorder(16, 18, 16, 18)
        ));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JPanel headerLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        headerLeft.setOpaque(false);

        JLabel title = new JLabel("My Saved Custom Diet Plan");
        title.setFont(Theme.FONT_HEADER);
        title.setForeground(Theme.TEXT_LIGHT);

        customDietHeaderBadge = new JLabel("No Saved Plan");
        customDietHeaderBadge.setFont(Theme.FONT_SMALL);
        customDietHeaderBadge.setForeground(Theme.ROLE_TRAINER_COLOR);

        headerLeft.add(title);
        headerLeft.add(customDietHeaderBadge);

        JButton manageDietBtn = Theme.createSecondaryButton("Open / Update Diet Planner");
        manageDietBtn.setFont(Theme.FONT_SMALL);
        manageDietBtn.setPreferredSize(new Dimension(195, 32));
        manageDietBtn.addActionListener(e -> mainFrame.showDietPlanner());

        header.add(headerLeft, BorderLayout.WEST);
        header.add(manageDietBtn, BorderLayout.EAST);
        sectionCard.add(header, BorderLayout.NORTH);

        customDietCardLayout = new CardLayout();
        customDietCardContainer = new JPanel(customDietCardLayout);
        customDietCardContainer.setOpaque(false);

        // Empty state
        JPanel emptyPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 12));
        emptyPanel.setOpaque(false);
        JLabel emptyLbl = new JLabel("No saved custom diet plan yet. Click 'Open / Update Diet Planner' to complete your MCQ profile, generate meals, and save.");
        emptyLbl.setFont(Theme.FONT_BODY);
        emptyLbl.setForeground(Theme.TEXT_MUTED);
        emptyPanel.add(emptyLbl);

        // Saved Plan state
        JPanel planViewPanel = new JPanel(new BorderLayout(0, 8));
        planViewPanel.setOpaque(false);

        customDietMacrosSummary = new JLabel("Total: -- kcal  |  Protein: --g  |  Carbs: --g  |  Fats: --g  |  Cost: Rs. --");
        customDietMacrosSummary.setFont(Theme.FONT_BOLD);
        customDietMacrosSummary.setForeground(Theme.SUCCESS_COLOR);
        planViewPanel.add(customDietMacrosSummary, BorderLayout.NORTH);

        String[] dietCols = {"Meal Slot", "Food Item", "Category", "Diet Type", "Serving", "Calories", "Protein", "Carbs", "Fats", "Cost"};
        customDietTableModel = new DefaultTableModel(dietCols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        customDietTable = new JTable(customDietTableModel);
        styleTable(customDietTable);
        customDietTable.setRowHeight(30);
        customDietTable.getColumnModel().getColumn(0).setPreferredWidth(120);
        customDietTable.getColumnModel().getColumn(1).setPreferredWidth(230);
        customDietTable.getColumnModel().getColumn(2).setPreferredWidth(120);
        customDietTable.getColumnModel().getColumn(3).setPreferredWidth(95);
        customDietTable.getColumnModel().getColumn(4).setPreferredWidth(135);
        customDietTable.getColumnModel().getColumn(5).setPreferredWidth(70);
        customDietTable.getColumnModel().getColumn(6).setPreferredWidth(65);
        customDietTable.getColumnModel().getColumn(7).setPreferredWidth(60);
        customDietTable.getColumnModel().getColumn(8).setPreferredWidth(55);
        customDietTable.getColumnModel().getColumn(9).setPreferredWidth(65);
        customDietTable.setPreferredScrollableViewportSize(new Dimension(800, 152));

        JScrollPane dietScroll = Theme.createModernScrollPane(customDietTable);
        dietScroll.setBorder(new LineBorder(Theme.CARD_BORDER, 1, true));
        dietScroll.setPreferredSize(new Dimension(800, 178));
        planViewPanel.add(dietScroll, BorderLayout.CENTER);

        customDietCardContainer.add(emptyPanel, "EMPTY");
        customDietCardContainer.add(planViewPanel, "PLAN");
        customDietCardLayout.show(customDietCardContainer, "EMPTY");

        sectionCard.add(customDietCardContainer, BorderLayout.CENTER);
        return sectionCard;
    }

    public void loadLatestSavedDietPlan() {
        User user = UserSession.getCurrentUser();
        if (user == null || user.getId() <= 0) {
            customDietCardLayout.show(customDietCardContainer, "EMPTY");
            customDietHeaderBadge.setText("No Saved Plan");
            return;
        }
        final int userId = user.getId();
        Thread loader = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final List<PersonalizedDietPlan> plans = personalizedDietDAO.getPlansForUser(userId);
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            if (plans == null || plans.isEmpty()) {
                                customDietCardLayout.show(customDietCardContainer, "EMPTY");
                                customDietHeaderBadge.setText("No Saved Plan");
                                return;
                            }
                            PersonalizedDietPlan latest = plans.get(0);
                            latest.recalculateTotals();
                            customDietHeaderBadge.setText(latest.getPlanTitle() + "  •  Target: " + latest.getTargetCalories() + " kcal  (Saved #" + latest.getId() + ")");
                            customDietMacrosSummary.setText(
                                    "Total Calories: " + latest.getTotalCalories() + " kcal   |   "
                                    + "Protein: " + String.format("%.1fg", latest.getTotalProtein()) + "   |   "
                                    + "Carbs: " + String.format("%.1fg", latest.getTotalCarbs()) + "   |   "
                                    + "Fats: " + String.format("%.1fg", latest.getTotalFats()) + "   |   "
                                    + "Est. Cost: Rs. " + String.format("%.0f", latest.getTotalCost())
                            );
                            customDietTableModel.setRowCount(0);
                            for (DietPlanMeal m : latest.getOrderedMeals()) {
                                customDietTableModel.addRow(new Object[]{
                                        m.getMealSlot(),
                                        m.getFoodName(),
                                        m.getFoodCategory() != null ? m.getFoodCategory() : "--",
                                        m.getDietaryClassification() != null ? m.getDietaryClassification() : "--",
                                        m.getServingSize(),
                                        m.getCalories() + " kcal",
                                        String.format("%.1fg", m.getProtein()),
                                        String.format("%.1fg", m.getCarbohydrates()),
                                        String.format("%.1fg", m.getFats()),
                                        "Rs. " + String.format("%.0f", m.getCost())
                                });
                            }
                            customDietCardLayout.show(customDietCardContainer, "PLAN");
                        }
                    });
                } catch (Exception ex) {
                    System.err.println("Note loading latest custom diet plan for dashboard: " + ex.getMessage());
                }
            }
        }, "DashboardLatestDietThread");
        loader.start();
    }

    private void openBookClassDialog() {
        BookClassDialog dialog = new BookClassDialog(mainFrame, this::loadBookedSessions);
        dialog.setVisible(true);
    }

    public void loadBookedSessions() {
        User user = UserSession.getCurrentUser();
        String gymId = user != null ? user.getGymId() : "";
        String email = user != null ? user.getEmail() : "";

        currentBookings = bookingDAO.getBookingsForMember(gymId, email);

        bookedTableModel.setRowCount(0);

        if (currentBookings.isEmpty()) {
            bookedCardLayout.show(bookedCardContainer, "EMPTY");
            bookedBadge.setText("0 Sessions");
            cancelBookingBtn.setEnabled(false);

            if (nextClassVal != null) nextClassVal.setText("No Bookings");
            if (nextClassSub != null) nextClassSub.setText("Book a class to start");

            if (summaryBookedCount != null) summaryBookedCount.setText("• Total Booked Sessions: 0");
            if (summaryTotalSpend != null) summaryTotalSpend.setText("• Total Classes Investment: Rs. 0");
            if (summaryNextSession != null) summaryNextSession.setText("• Upcoming Session: None");
        } else {
            double total = 0.0;
            for (BookedSession b : currentBookings) {
                total += b.getPrice();
                String statusDisplay = b.isExpired()
                        ? "EXPIRED"
                        : "CONFIRMED (" + b.getDaysRemaining() + "d left)";
                bookedTableModel.addRow(new Object[]{
                        b.getClassName(),
                        b.getDuration(),
                        b.getScheduleSlot(),
                        statusDisplay
                });
            }

            bookedCardLayout.show(bookedCardContainer, "TABLE");
            bookedBadge.setText(currentBookings.size() + (currentBookings.size() == 1 ? " Session Booked" : " Sessions Booked"));
            cancelBookingBtn.setEnabled(bookedTable.getSelectedRow() >= 0);

            // Update Next Class Metric Card with the first upcoming booked class
            BookedSession next = currentBookings.get(0);
            if (nextClassVal != null) nextClassVal.setText(next.getClassName());
            if (nextClassSub != null) nextClassSub.setText(next.getScheduleSlot() != null ? next.getScheduleSlot() : "Booked");

            if (summaryBookedCount != null) {
                summaryBookedCount.setText("• Total Booked Sessions: " + currentBookings.size());
            }
            if (summaryTotalSpend != null) {
                summaryTotalSpend.setText("• Total Classes Investment: Rs. " + String.format("%,.0f", total));
            }
            if (summaryNextSession != null) {
                summaryNextSession.setText("• Upcoming Session: " + next.getClassName() + " (" + next.getScheduleSlot() + ")");
            }
        }
    }

    private void handleCancelBooking() {
        int selectedRow = bookedTable.getSelectedRow();
        if (selectedRow < 0 || selectedRow >= currentBookings.size()) {
            ThemedDialog.showInfo(
                    this,
                    "Select Booking to Cancel",
                    "Please select a booked session row from the table to cancel."
            );
            return;
        }

        BookedSession session = currentBookings.get(selectedRow);
        boolean confirmed = ThemedDialog.showConfirm(
                this,
                "Confirm Booking Cancellation",
                "Cancel Session Booking?",
                "Are you sure you want to cancel your booking for:\n\n"
                        + "Class: " + session.getClassName() + "\n"
                        + "Time Slot: " + session.getScheduleSlot() + "\n\n"
                        + "This session will be removed from your schedule.",
                "Yes, Cancel",
                "Keep Booking"
        );

        if (confirmed) {
            bookingDAO.cancelBooking(session.getId());
            loadBookedSessions();
            ThemedDialog.showSuccess(
                    this,
                    "Booking Cancelled",
                    "Booking for " + session.getClassName() + " (" + session.getScheduleSlot() + ") has been successfully removed from your schedule."
            );
        }
    }

    public void updateMembership(String planName, double price, int durationDays) {
        LocalDate startDate = LocalDate.now();
        LocalDate dueDate = startDate.plusDays(durationDays);
        UserSession.setMembership(planName, price, durationDays, startDate, dueDate);
        updateMembershipDisplay();
    }

    private void updateMembershipDisplay() {
        String plan = UserSession.getMembershipPlan();
        LocalDate startDate = UserSession.getMembershipStartDate();
        LocalDate dueDate = UserSession.getRenewalDueDate();
        long daysLeft = UserSession.getDaysLeft();

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd MMM yyyy");

        // Case 1: Plan is null or days have expired (0 days left)
        if (plan == null || daysLeft <= 0) {
            if (membershipStatusVal != null) {
                membershipStatusVal.setText("EXPIRED");
            }
            if (membershipStatusSub != null) {
                membershipStatusSub.setText(plan != null ? plan + " • 0d left" : "No Plan Selected");
            }
            if (membershipDaysVal != null) {
                membershipDaysVal.setText("0 Days Left");
            }
            if (membershipDaysSub != null) {
                membershipDaysSub.setText(dueDate != null ? "Expired on " + dueDate.format(fmt) : "Plan Required");
                membershipDaysSub.setForeground(Theme.ERROR_COLOR);
            }
            if (summaryMembershipExpiry != null) {
                summaryMembershipExpiry.setText("• Membership Plan: " + (plan != null ? plan : "None") + " (EXPIRED - 0 Days Left)");
                summaryMembershipExpiry.setForeground(Theme.ERROR_COLOR);
            }
            return;
        }

        // Case 2: Active plan with days left > 0
        String formattedDate = dueDate != null ? dueDate.format(fmt) : "--";

        if (membershipStatusVal != null) {
            membershipStatusVal.setText("ACTIVE");
            membershipStatusVal.setForeground(Theme.SUCCESS_COLOR);
        }
        if (membershipStatusSub != null) {
            membershipStatusSub.setText(plan + " • " + daysLeft + "d left");
            membershipStatusSub.setForeground(Theme.ROLE_MEMBER_COLOR);
        }
        if (membershipDaysVal != null) {
            membershipDaysVal.setText(daysLeft + (daysLeft == 1 ? " Day Left" : " Days Left"));
            membershipDaysVal.setForeground(Theme.TEXT_LIGHT);
        }
        if (membershipDaysSub != null) {
            if (daysLeft <= 5) {
                membershipDaysSub.setText("Expires soon (" + formattedDate + ")");
                membershipDaysSub.setForeground(Theme.ERROR_COLOR);
            } else {
                membershipDaysSub.setText("Valid until " + formattedDate);
                membershipDaysSub.setForeground(Theme.ROLE_OWNER_COLOR);
            }
        }
        if (summaryMembershipExpiry != null) {
            summaryMembershipExpiry.setText("• Membership Plan: " + plan + " (" + daysLeft + " Days Left till " + formattedDate + ")");
            summaryMembershipExpiry.setForeground(Theme.ROLE_OWNER_COLOR);
        }
    }

    public void updateWorkoutSchedule(String trainerName) {
        if (scheduleModel == null) return;
        boolean hasRealTrainer = (trainerName != null && !trainerName.trim().isEmpty());
        String displayTrainer = hasRealTrainer ? trainerName.trim() : "Alex Rivera";
        String secondaryTrainer = hasRealTrainer ? trainerName.trim() : "Elena Gomez";

        scheduleModel.setRowCount(0);
        scheduleModel.addRow(new Object[]{"Monday", "Chest & Triceps", displayTrainer, "07:00 AM"});
        scheduleModel.addRow(new Object[]{"Tuesday", "Back & Biceps", displayTrainer, "07:00 AM"});
        scheduleModel.addRow(new Object[]{"Wednesday", "Active Recovery / Yoga", secondaryTrainer, "08:00 AM"});
        scheduleModel.addRow(new Object[]{"Thursday", "Legs & Core Strength", displayTrainer, "07:00 AM"});
        scheduleModel.addRow(new Object[]{"Friday", "High Intensity Circuit", "Self Directed", "06:30 PM"});
        scheduleModel.addRow(new Object[]{"Saturday", "Cardio & Stretching", secondaryTrainer, "09:00 AM"});
    }

    public void updateTrainerDisplay() {
        String trainer = UserSession.getAssignedTrainer();
        boolean hasRealTrainer = (trainer != null && !trainer.trim().isEmpty());

        updateWorkoutSchedule(trainer);

        if (hasRealTrainer) {
            if (assignedTrainerVal != null) {
                assignedTrainerVal.setText(trainer);
                assignedTrainerVal.setForeground(Theme.TEXT_LIGHT);
            }
            if (assignedTrainerSub != null) {
                assignedTrainerSub.setText("Certified Personal Trainer");
                assignedTrainerSub.setForeground(Theme.ROLE_TRAINER_COLOR);
            }
            if (trainerNote != null) {
                trainerNote.setText("• Assigned Trainer: " + trainer + " (Active Guidance)");
                trainerNote.setForeground(Theme.ROLE_TRAINER_COLOR);
            }
        } else {
            if (assignedTrainerVal != null) {
                assignedTrainerVal.setText("Alex Rivera");
                assignedTrainerVal.setForeground(Theme.TEXT_LIGHT);
            }
            if (assignedTrainerSub != null) {
                assignedTrainerSub.setText("Personal Training - Tier 1");
                assignedTrainerSub.setForeground(Theme.TEXT_MUTED);
            }
            if (trainerNote != null) {
                trainerNote.setText("• Trainer Guidance: Available on gym floor (Demo)");
                trainerNote.setForeground(Theme.TEXT_MUTED);
            }
        }
    }

    @Override
    public void refreshUserInfo() {
        super.refreshUserInfo();
        loadMemberData();
    }

    /**
     * Loads live fee status and real verified attendance count asynchronously
     */
    public void loadMemberData() {
        User user = UserSession.getCurrentUser();
        if (user == null) {
            updateMembershipDisplay();
            updateTrainerDisplay();
            loadBookedSessions();
            return;
        }

        // Sync membership from database
        UserDAO userDAO = new UserDAO();
        userDAO.syncUserMembership(user);
        userDAO.syncUserTrainer(user);

        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            private FeePayment latestPayment = null;
            private int attendanceCount = 0;

            @Override
            protected Void doInBackground() {
                try {
                    ReceptionistDAO dao = new ReceptionistDAO();
                    latestPayment = dao.getLatestFeePayment(user.getGymId(), user.getEmail());
                    attendanceCount = dao.getMemberAttendanceCount(user.getGymId(), user.getEmail());
                } catch (Exception ex) {
                    System.err.println("Note loading member details: " + ex.getMessage());
                }
                return null;
            }

            @Override
            protected void done() {
                if (latestPayment != null && latestPayment.getRenewalDueDate() != null && UserSession.getMembershipPlan() == null) {
                    UserSession.setMembership(latestPayment.getPlanType(), latestPayment.getAmount(), latestPayment.getRenewalDueDate().toLocalDate());
                }

                if (attendanceVal != null) {
                    attendanceVal.setText(attendanceCount + (attendanceCount == 1 ? " Day" : " Days"));
                }
                if (attendanceSub != null) {
                    if (attendanceCount == 0) {
                        attendanceSub.setText("No check-ins yet");
                        attendanceSub.setForeground(Theme.TEXT_MUTED);
                    } else {
                        attendanceSub.setText("Verified Gym Check-ins");
                        attendanceSub.setForeground(Theme.SUCCESS_COLOR);
                    }
                }

                updateMembershipDisplay();
                updateTrainerDisplay();
                loadBookedSessions();
                loadLatestSavedDietPlan();
            }
        };
        worker.execute();
    }
}
