package com.persianlearning.presentation.view;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;

import java.awt.BorderLayout;
import java.awt.GridBagLayout;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.event.ActionListener;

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
        mainPanel = new JPanel(new GridBagLayout());
        mainPanel.setBackground(AppTheme.BG_PAGE);
        mainPanel.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));

        JPanel page = new JPanel(new BorderLayout(0, 24));
        page.setOpaque(false);
        mainPanel.add(page);

        JPanel masthead = new JPanel(new BorderLayout(0, 6));
        masthead.setOpaque(false);
        JLabel title = AppTheme.headingLabel("فارسی کی پہلی کتاب");
        title.setHorizontalAlignment(JLabel.CENTER);
        title.setFont(AppTheme.FONT_URDU_HEADING.deriveFont(34f));
        masthead.add(title, BorderLayout.CENTER);
        JLabel subtitle = AppTheme.captionLabel("Persian Learning for Urdu Speakers");
        subtitle.setHorizontalAlignment(JLabel.CENTER);
        masthead.add(subtitle, BorderLayout.SOUTH);
        page.add(masthead, BorderLayout.NORTH);

        JPanel choices = new JPanel(new GridLayout(1, 2, 24, 0));
        choices.setOpaque(false);
        choices.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
        choices.add(portalChoice("طالب علم", "اسباق پڑھیں اور مشق کریں",
                AppTheme.primaryButton("طالب علم پورٹل"), 'L', e -> openLearnerPortal()));
        choices.add(portalChoice("منتظم", "اسباق، فرہنگ اور مشقیں ترتیب دیں",
                AppTheme.secondaryButton("منتظم ڈیش بورڈ"), 'A', e -> openAdminPortal()));
        page.add(choices, BorderLayout.CENTER);

        if (!GraphicsEnvironment.isHeadless()) {
            frame = new JFrame("فارسی کی پہلی کتاب");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(mainPanel);
            frame.pack();
            frame.setMinimumSize(frame.getSize());
            frame.setSize(Math.max(700, frame.getWidth()), Math.max(400, frame.getHeight()));
            frame.setLocationRelativeTo(null);
        }
    }

    private JPanel portalChoice(String urduRole, String description, JButton action, char mnemonic,
                                ActionListener openPortal) {
        JPanel choice = new JPanel(new BorderLayout(0, 14));
        choice.setBackground(AppTheme.BG_PANEL);
        choice.setBorder(BorderFactory.createEmptyBorder(24, 26, 24, 26));
        JLabel role = AppTheme.subheadingLabel(urduRole);
        role.setFont(AppTheme.FONT_RTL.deriveFont(Font.BOLD, 21f));
        role.setHorizontalAlignment(JLabel.CENTER);
        choice.add(role, BorderLayout.NORTH);
        JLabel purpose = AppTheme.captionLabel(description);
        purpose.setHorizontalAlignment(JLabel.CENTER);
        choice.add(purpose, BorderLayout.CENTER);
        action.setMnemonic(mnemonic);
        action.getAccessibleContext().setAccessibleDescription(urduRole + " — " + description);
        action.addActionListener(openPortal);
        choice.add(action, BorderLayout.SOUTH);
        return choice;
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
