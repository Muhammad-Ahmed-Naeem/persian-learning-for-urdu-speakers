package com.persianlearning.presentation.view;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.Insets;

// Portal Selection Screen: Separates Administrator Authoring from Learner Reading and Exercises
public class RoleSelectionView {

    private JFrame frame;
    private JPanel mainPanel;

    private Runnable onOpenAdmin;
    private Runnable onOpenLearner;

    public RoleSelectionView() {
        initUI();
    }

    public void setOnOpenAdmin(Runnable onOpenAdmin) {
        this.onOpenAdmin = onOpenAdmin;
    }

    public void setOnOpenLearner(Runnable onOpenLearner) {
        this.onOpenLearner = onOpenLearner;
    }

    private void initUI() {
        mainPanel = new JPanel(new BorderLayout(0, 18));
        mainPanel.setBackground(AppTheme.BG_PAGE);
        mainPanel.setBorder(AppTheme.cardPadding());

        // Header Banner
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(AppTheme.ACCENT_LIGHT);
        headerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 2, 0, AppTheme.ACCENT),
                BorderFactory.createEmptyBorder(16, 20, 16, 20)
        ));

        JLabel titleLabel = AppTheme.headingLabel("فارسی کی پہلی کتاب");
        titleLabel.setForeground(AppTheme.ACCENT);

        JLabel subtitleLabel = AppTheme.subheadingLabel("Persian Language Learning App for Urdu Speakers (برائے اردو دان طلبہ)");

        JPanel headerText = new JPanel(new GridLayout(2, 1, 0, 4));
        headerText.setOpaque(false);
        headerText.add(titleLabel);
        headerText.add(subtitleLabel);
        headerPanel.add(headerText, BorderLayout.CENTER);
        mainPanel.add(headerPanel, BorderLayout.NORTH);

        // Center: Two Portal Selection Cards
        JPanel portalsPanel = new JPanel(new GridLayout(2, 1, 0, 16));
        portalsPanel.setOpaque(false);

        // 1. Learner Portal Card (Matching same pattern as Administrator Dashboard)
        JPanel learnerCard = createPortalCard(
                "Learner Portal (شعبہ زبان آموز)",
                "For Urdu-speaking students: Browse and read Persian chapters, consult vocabulary glossaries, attempt chapter exercises, and review scores with corrective feedback.",
                "Enter Learner Portal →",
                false,
                e -> openLearnerPortal()
        );

        // 2. Administrator Portal Card
        JPanel adminCard = createPortalCard(
                "Administrator Dashboard (پنل انتظامی)",
                "For instructors and administrators: Manage chapters, curriculum structure, instructional content, glossary, and exercises (including Persian typing).",
                "Enter Admin Dashboard →",
                false,
                e -> openAdminPortal()
        );

        portalsPanel.add(learnerCard);
        portalsPanel.add(adminCard);
        mainPanel.add(portalsPanel, BorderLayout.CENTER);

        // Footer: Status label
        JPanel footerPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        footerPanel.setOpaque(false);
        JLabel lblHint = AppTheme.captionLabel("شروع کرنے کے لیے اوپر دیے گئے شعبوں میں سے کسی ایک کا انتخاب کریں | Select a portal above to proceed");
        footerPanel.add(lblHint);
        mainPanel.add(footerPanel, BorderLayout.SOUTH);

        if (!GraphicsEnvironment.isHeadless()) {
            frame = new JFrame("فارسی کی پہلی کتاب - Select Portal");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(760, 540);
            frame.setLocationRelativeTo(null);
            frame.setContentPane(mainPanel);
        }
    }

    private JPanel createPortalCard(String title, String description, String buttonText, boolean isPrimary, java.awt.event.ActionListener action) {
        JPanel card = new JPanel(new BorderLayout(14, 10));
        card.setBackground(java.awt.Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new java.awt.Color(226, 232, 240), 1),
                BorderFactory.createEmptyBorder(16, 18, 16, 18)
        ));

        JPanel textPanel = new JPanel();
        textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));
        textPanel.setOpaque(false);

        JLabel lblTitle = new JLabel(title);
        if (AppTheme.FONT_RTL != null) {
            lblTitle.setFont(AppTheme.FONT_RTL.deriveFont(Font.BOLD, 17f));
        } else {
            lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        }
        lblTitle.setForeground(AppTheme.ACCENT);
        lblTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblDesc = new JLabel("<html><body style='width: 430px; line-height: 1.4;'>" + description + "</body></html>");
        if (AppTheme.FONT_RTL != null) {
            lblDesc.setFont(AppTheme.FONT_RTL.deriveFont(13.5f));
        } else {
            lblDesc.setFont(AppTheme.FONT_BODY);
        }
        lblDesc.setForeground(new java.awt.Color(100, 116, 139));
        lblDesc.setAlignmentX(Component.LEFT_ALIGNMENT);

        textPanel.add(lblTitle);
        textPanel.add(Box.createVerticalStrut(6));
        textPanel.add(lblDesc);

        JButton btnAction;
        if (isPrimary) {
            btnAction = AppTheme.primaryButton(buttonText);
        } else {
            btnAction = AppTheme.secondaryButton(buttonText);
        }
        if (AppTheme.FONT_RTL != null) {
            btnAction.setFont(AppTheme.FONT_RTL.deriveFont(Font.BOLD, 13.5f));
        } else {
            btnAction.setFont(AppTheme.FONT_BODY);
        }
        btnAction.setMargin(new Insets(8, 18, 8, 18));
        btnAction.setPreferredSize(new Dimension(230, 40));
        btnAction.addActionListener(action);

        JPanel buttonWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 12));
        buttonWrap.setOpaque(false);
        buttonWrap.add(btnAction);

        card.add(textPanel, BorderLayout.CENTER);
        card.add(buttonWrap, BorderLayout.EAST);
        return card;
    }

    public void openLearnerPortal() {
        if (frame != null) {
            frame.setVisible(false);
        }
        if (onOpenLearner != null) {
            onOpenLearner.run();
        }
    }

    public void openAdminPortal() {
        if (frame != null) {
            frame.setVisible(false);
        }
        if (onOpenAdmin != null) {
            onOpenAdmin.run();
        }
    }

    public void showView() {
        if (frame != null) {
            frame.setVisible(true);
            frame.toFront();
        }
    }

    public void setVisible(boolean visible) {
        if (frame != null) {
            frame.setVisible(visible);
        }
    }
}
