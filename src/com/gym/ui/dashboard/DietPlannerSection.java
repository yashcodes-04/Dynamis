/**
 * Date: 2026-12-07
 * Dedicated full-screen Personalized Diet Planner section integrated into MainFrame,
 * preserving MemberDashboard's original layout while giving all Diet Planner elements full screen room.
 */
package com.gym.ui.dashboard;

import com.gym.model.Role;
import com.gym.ui.MainFrame;
import com.gym.ui.Theme;

import javax.swing.*;
import java.awt.*;

public class DietPlannerSection extends BaseDashboard {

    private DietPlannerPanel dietPlannerPanel;

    public DietPlannerSection(MainFrame mainFrame) {
        super(mainFrame, "Personalized Diet Planner", Role.MEMBER);
        buildSection();
    }

    private void buildSection() {
        contentPanel.setBorder(new javax.swing.border.EmptyBorder(14, 24, 16, 24));
        contentPanel.setLayout(new BorderLayout(0, 10));

        // Top Navigation Bar inside Diet Planner Section with Back button
        JPanel topNav = new JPanel(new BorderLayout());
        topNav.setOpaque(false);

        JButton backBtn = Theme.createSecondaryButton("← Back to Member Workspace");
        backBtn.setFont(Theme.FONT_BOLD);
        backBtn.setPreferredSize(new Dimension(245, 38));
        backBtn.addActionListener(e -> mainFrame.showMemberDashboard());

        JLabel hintLabel = new JLabel("⚡ Complete your profile, review live BMR & calorie targets, generate 5-meal plans & replace foods");
        hintLabel.setFont(Theme.FONT_SMALL);
        hintLabel.setForeground(Theme.TEXT_MUTED);

        JPanel leftWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        leftWrap.setOpaque(false);
        leftWrap.add(backBtn);
        leftWrap.add(hintLabel);

        topNav.add(leftWrap, BorderLayout.WEST);
        contentPanel.add(topNav, BorderLayout.NORTH);

        dietPlannerPanel = new DietPlannerPanel(mainFrame, () -> mainFrame.refreshMemberDietSection());
        contentPanel.add(dietPlannerPanel, BorderLayout.CENTER);
    }

    @Override
    public void refreshUserInfo() {
        super.refreshUserInfo();
        if (dietPlannerPanel != null) {
            dietPlannerPanel.loadMemberDietState();
        }
    }
}
