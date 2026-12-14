import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.BasicSliderUI;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import java.util.List;

public class UCLMScholarAdvisorApp extends JFrame {

    private static final Color UC_NAVY       = new Color(11, 37, 82);
    private static final Color UC_ROYAL      = new Color(21, 71, 148);
    private static final Color UC_ROYAL_HOV  = new Color(16, 56, 120);
    private static final Color UC_ROYAL_SOFT = new Color(235, 242, 255);
    private static final Color UC_GOLD       = new Color(234, 179, 8);
    private static final Color UC_GOLD_SOFT  = new Color(254, 249, 195);
    private static final Color UC_GOLD_DARK  = new Color(133, 77, 14);

    private static final Color BG_CANVAS     = new Color(244, 246, 250);
    private static final Color BG_CARD       = Color.WHITE;
    private static final Color BG_SUBTLE     = new Color(238, 242, 247);
    private static final Color BORDER_COLOR  = new Color(221, 228, 238);
    private static final Color TEXT_PRIMARY  = new Color(15, 23, 42);
    private static final Color TEXT_MUTED    = new Color(94, 108, 132);

    private static final Color GREEN         = new Color(16, 185, 129);
    private static final Color GREEN_SOFT    = new Color(209, 250, 229);
    private static final Color GREEN_DARK    = new Color(6, 95, 70);

    private static final Color AMBER         = new Color(245, 158, 11);
    private static final Color AMBER_SOFT    = new Color(254, 243, 199);
    private static final Color AMBER_DARK    = new Color(146, 64, 14);

    private static final Color RED           = new Color(220, 38, 38);
    private static final Color RED_SOFT      = new Color(254, 226, 226);
    private static final Color RED_DARK      = new Color(153, 27, 27);

    static class Rule {
        final String id;
        final List<String> conditions;
        final String conclusion;
        final boolean isAdvisory;
        final int priority;
        final int coveragePct;
        final String tierTag;
        final String title;
        final String benefit;

        Rule(String id, List<String> conditions, String conclusion) {
            this(id, conditions, conclusion, false, 99, 0, "", "", "");
        }

        Rule(String id, List<String> conditions, String conclusion,
             int priority, int coveragePct, String tierTag, String title, String benefit) {
            this(id, conditions, conclusion, true, priority, coveragePct, tierTag, title, benefit);
        }

        private Rule(String id, List<String> conditions, String conclusion,
                     boolean isAdvisory, int priority, int coveragePct,
                     String tierTag, String title, String benefit) {
            this.id = id;
            this.conditions = conditions;
            this.conclusion = conclusion;
            this.isAdvisory = isAdvisory;
            this.priority = priority;
            this.coveragePct = coveragePct;
            this.tierTag = tierTag;
            this.title = title;
            this.benefit = benefit;
        }
    }

    static class TraceStep {
        final int pass;
        final Rule rule;

        TraceStep(int pass, Rule rule) {
            this.pass = pass;
            this.rule = rule;
        }
    }

    static class InferenceResult {
        final Set<String> initialFacts;
        final Set<String> finalFacts;
        final List<TraceStep> traceSteps;
        final List<Rule> matchedAdvisories;

        InferenceResult(Set<String> initialFacts, Set<String> finalFacts,
                        List<TraceStep> traceSteps, List<Rule> matchedAdvisories) {
            this.initialFacts = initialFacts;
            this.finalFacts = finalFacts;
            this.traceSteps = traceSteps;
            this.matchedAdvisories = matchedAdvisories;
        }
    }

    private static final List<Rule> KNOWLEDGE_BASE = Arrays.asList(
        new Rule("R1",  Arrays.asList("has_deficiency"),                                                        "ineligible_flag"),
        new Rule("R2",  Arrays.asList("continuing_student", "gpa_presidential", "presidential_screened", "clean_record"), "presidential_qualified"),
        new Rule("R3",  Arrays.asList("continuing_student", "gpa_academic", "clean_record"),                    "continuing_academic_qualified"),
        new Rule("R4",  Arrays.asList("continuing_student", "gpa_working", "guidance_exam_passed", "clean_record"), "working_qualified"),
        new Rule("R5",  Arrays.asList("incoming_freshman", "hs_avg_working", "guidance_exam_passed", "clean_record"), "working_qualified"),
        new Rule("R6",  Arrays.asList("clean_record", "passing_standing"),                                      "campus_grant_eligible"),

        new Rule("R7",  Arrays.asList("ineligible_flag"), "NOT_ELIGIBLE", 1, 0,
            "DISQUALIFIED", "Not Eligible for UCLM Scholarship",
            "Applicant has a failing grade (> 3.0) or recorded NG, DR, NC, or W mark, which disqualifies scholarship grants."),

        new Rule("R8",  Arrays.asList("presidential_qualified"), "PRESIDENTIAL_SCHOLARSHIP", 2, 100,
            "UC PRESIDENTIAL GRANT", "UCLM Presidential Scholarship",
            "100% Full Scholarship Grant under the Office of the President. Requires maintaining strict semester GPA standards."),

        new Rule("R9",  Arrays.asList("incoming_freshman", "hs_valedictorian", "clean_record"), "ACADEMIC_VALEDICTORIAN", 3, 100,
            "ACADEMIC • VALEDICTORIAN", "UC Academic Scholarship (Valedictorian)",
            "100% Full Free Grant (Tuition, Misc., Lab, Reg.) + PHP 1,000/semester book allowance. Retain with GPA <= 1.7."),

        new Rule("R10", Arrays.asList("incoming_freshman", "hs_salutatorian", "clean_record"), "ACADEMIC_SALUTATORIAN", 3, 100,
            "ACADEMIC • SALUTATORIAN", "UC Academic Scholarship (Salutatorian)",
            "100% Full Free Grant for incoming High School Salutatorians. Retain with a college GPA of 1.7 or better."),

        new Rule("R11", Arrays.asList("continuing_academic_qualified"), "COLLEGE_ACADEMIC_SCHOLAR", 4, 100,
            "ACADEMIC • CONTINUING", "UCLM College Academic Scholarship",
            "Retained Academic Scholarship privileges for continuing college students maintaining a GPA of 1.7 or better."),

        new Rule("R12", Arrays.asList("working_qualified"), "WORKING_SCHOLARSHIP", 5, 100,
            "WORKING SCHOLAR", "UCLM Working Scholarship Program",
            "100% Free Tuition + Monthly Allowance + Campus Office Training. Requires 4-5 hrs daily service and no NG/DR/NC/W."),

        new Rule("R13", Arrays.asList("incoming_freshman", "hs_honorable_1_5", "clean_record"), "ACADEMIC_HONORABLE_50", 6, 50,
            "ACADEMIC • 1ST-5TH HON.", "UC Academic Grant (1st–5th Honorable)",
            "50% Tuition Fee Discount for incoming freshmen who graduated 1st to 5th Honorable Mention. Retain with GPA <= 1.7."),

        new Rule("R14", Arrays.asList("incoming_freshman", "hs_honorable_6_10", "clean_record"), "ACADEMIC_HONORABLE_30", 7, 30,
            "ACADEMIC • 6TH-10TH HON.", "UC Academic Grant (6th–10th Honorable)",
            "30% Tuition Fee Discount for incoming freshmen who graduated 6th to 10th Honorable Mention. Retain with GPA <= 1.7."),

        new Rule("R15", Arrays.asList("campus_grant_eligible", "special_campus_role"), "CAMPUS_SERVICE_GRANT", 8, 50,
            "CAMPUS SERVICE / VARSITY", "UCLM Special Campus Grant",
            "50% to 100% Tuition Discount for active Peer Facilitators, Cultural Performers, or Varsity Athletes based on service.")
    );

    public static Set<String> extractFacts(boolean isContinuing, double collegeGpa,
                                           String hsHonors, double hsAvg,
                                           boolean cleanRecord, boolean guidanceExamPassed,
                                           String campusTrack) {
        Set<String> facts = new LinkedHashSet<>();

        if (isContinuing) {
            facts.add("continuing_student");
            if (collegeGpa <= 1.50) {
                facts.add("gpa_presidential");
                facts.add("gpa_academic");
                facts.add("gpa_working");
                facts.add("passing_standing");
            } else if (collegeGpa <= 1.70) {
                facts.add("gpa_academic");
                facts.add("gpa_working");
                facts.add("passing_standing");
            } else if (collegeGpa <= 2.50) {
                facts.add("gpa_working");
                facts.add("passing_standing");
            } else if (collegeGpa <= 3.00) {
                facts.add("passing_standing");
            } else {
                facts.add("has_deficiency");
            }
        } else {
            facts.add("incoming_freshman");
            if (hsAvg >= 85.0) {
                facts.add("hs_avg_working");
                facts.add("passing_standing");
            } else if (hsAvg >= 75.0) {
                facts.add("passing_standing");
            } else {
                facts.add("has_deficiency");
            }

            if ("Valedictorian".equals(hsHonors)) {
                facts.add("hs_valedictorian");
            } else if ("Salutatorian".equals(hsHonors)) {
                facts.add("hs_salutatorian");
            } else if ("1st–5th Honorable Mention".equals(hsHonors)) {
                facts.add("hs_honorable_1_5");
            } else if ("6th–10th Honorable Mention".equals(hsHonors)) {
                facts.add("hs_honorable_6_10");
            }
        }

        if (cleanRecord) {
            facts.add("clean_record");
        } else {
            facts.add("has_deficiency");
        }

        if (guidanceExamPassed) {
            facts.add("guidance_exam_passed");
        }

        if ("Presidential Track (Board/Screened)".equals(campusTrack)) {
            facts.add("presidential_screened");
        } else if (!"None".equals(campusTrack)) {
            facts.add("special_campus_role");
        }

        return facts;
    }

    public static InferenceResult runForwardChaining(Set<String> inputFacts) {
        Set<String> initialFacts = new LinkedHashSet<>(inputFacts);
        Set<String> workingMemory = new LinkedHashSet<>(inputFacts);
        Set<String> firedRules = new HashSet<>();
        List<TraceStep> traceSteps = new ArrayList<>();
        List<Rule> matchedAdvisories = new ArrayList<>();

        int pass = 1;
        boolean newFactDerived = true;

        while (newFactDerived) {
            newFactDerived = false;
            for (Rule rule : KNOWLEDGE_BASE) {
                if (firedRules.contains(rule.id)) continue;
                if (workingMemory.containsAll(rule.conditions)) {
                    firedRules.add(rule.id);
                    boolean added = workingMemory.add(rule.conclusion);
                    traceSteps.add(new TraceStep(pass, rule));

                    if (rule.isAdvisory) matchedAdvisories.add(rule);
                    if (added) newFactDerived = true;
                }
            }
            pass++;
        }

        matchedAdvisories.sort(Comparator.comparingInt(r -> r.priority));
        return new InferenceResult(initialFacts, workingMemory, traceSteps, matchedAdvisories);
    }

    static class RoundedPanel extends JPanel {
        private final int radius;
        private final Color bgColor;
        private final Color borderColor;

        RoundedPanel(int radius, Color bgColor, Color borderColor) {
            this.radius = radius;
            this.bgColor = bgColor;
            this.borderColor = borderColor;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g2.setColor(bgColor);
            g2.fillRoundRect(0, 0, w - 1, h - 1, radius, radius);
            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.drawRoundRect(0, 0, w - 1, h - 1, radius, radius);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    static class PillButton extends JButton {
        private Color bg;
        private Color hoverBg;
        private Color pressBg;
        private final int radius;
        private boolean hovered = false;
        private boolean pressed = false;

        PillButton(String text, Color bg, Color hoverBg, Color fg, int radius) {
            super(text);
            this.bg = bg;
            this.hoverBg = hoverBg;
            this.pressBg = hoverBg.darker();
            this.radius = radius;
            setFont(new Font("Segoe UI", Font.BOLD, 13));
            setForeground(fg);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(9, 15, 9, 15));

            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e)  { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e)   { hovered = false; pressed = false; repaint(); }
                @Override public void mousePressed(MouseEvent e)  { pressed = true; repaint(); }
                @Override public void mouseReleased(MouseEvent e) { pressed = false; repaint(); }
            });
        }

        void setColors(Color bg, Color hoverBg, Color fg) {
            this.bg = bg;
            this.hoverBg = hoverBg;
            this.pressBg = hoverBg.darker();
            setForeground(fg);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(pressed ? pressBg : (hovered ? hoverBg : bg));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    static class PillBadge extends JLabel {
        private Color bgColor;

        PillBadge(String text, Color bgColor, Color fgColor) {
            super(text);
            this.bgColor = bgColor;
            setForeground(fgColor);
            setFont(new Font("Segoe UI", Font.BOLD, 11));
            setBorder(new EmptyBorder(4, 10, 4, 10));
            setOpaque(false);
        }

        void updateStyle(String text, Color bgColor, Color fgColor) {
            setText(text);
            this.bgColor = bgColor;
            setForeground(fgColor);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(bgColor);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    }

    static class ToggleSwitch extends JToggleButton {
        ToggleSwitch(boolean selected) {
            super("", selected);
            setPreferredSize(new Dimension(46, 24));
            setMaximumSize(new Dimension(46, 24));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g2.setColor(isSelected() ? UC_ROYAL : new Color(203, 213, 225));
            g2.fillRoundRect(0, 0, w, h, h, h);
            int knobSize = h - 6;
            int knobX = isSelected() ? (w - knobSize - 3) : 3;
            g2.setColor(Color.WHITE);
            g2.fillOval(knobX, 3, knobSize, knobSize);
            g2.dispose();
        }
    }

    static class CoverageRing extends JComponent {
        private int percent = 100;
        private Color ringColor = UC_GOLD;

        CoverageRing() {
            setPreferredSize(new Dimension(112, 112));
            setMinimumSize(new Dimension(112, 112));
            setMaximumSize(new Dimension(112, 112));
        }

        void setData(int percent, Color ringColor) {
            this.percent = percent;
            this.ringColor = ringColor;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int size = Math.min(getWidth(), getHeight()) - 14;
            int x = (getWidth() - size) / 2;
            int y = (getHeight() - size) / 2;

            g2.setStroke(new BasicStroke(9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(BG_SUBTLE);
            g2.drawOval(x, y, size, size);

            g2.setColor(ringColor);
            int angle = (int) Math.round(-360.0 * percent / 100.0);
            g2.drawArc(x, y, size, size, 90, angle);

            String pctText = percent + "%";
            g2.setFont(new Font("Segoe UI", Font.BOLD, 22));
            g2.setColor(UC_NAVY);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(pctText, (getWidth() - fm.stringWidth(pctText)) / 2, getHeight() / 2 + 4);

            String sub = "TUITION GRANT";
            g2.setFont(new Font("Segoe UI", Font.BOLD, 8));
            g2.setColor(TEXT_MUTED);
            FontMetrics fm2 = g2.getFontMetrics();
            g2.drawString(sub, (getWidth() - fm2.stringWidth(sub)) / 2, getHeight() / 2 + 19);

            g2.dispose();
        }
    }

    static class ModernSliderUI extends BasicSliderUI {
        ModernSliderUI(JSlider slider) { super(slider); }

        @Override
        protected Dimension getThumbSize() { return new Dimension(18, 18); }

        @Override
        public void paintTrack(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int cy = trackRect.y + trackRect.height / 2;
            int h = 6;

            g2.setColor(BG_SUBTLE);
            g2.fillRoundRect(trackRect.x, cy - h / 2, trackRect.width, h, h, h);

            int fillW = thumbRect.x + thumbRect.width / 2 - trackRect.x;
            g2.setColor(UC_ROYAL);
            g2.fillRoundRect(trackRect.x, cy - h / 2, Math.max(0, fillW), h, h, h);
            g2.dispose();
        }

        @Override
        public void paintThumb(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(UC_ROYAL);
            g2.fillOval(thumbRect.x, thumbRect.y, thumbRect.width, thumbRect.height);
            g2.setColor(UC_GOLD);
            g2.fillOval(thumbRect.x + 5, thumbRect.y + 5, thumbRect.width - 10, thumbRect.height - 10);
            g2.dispose();
        }

        @Override
        public void paintFocus(Graphics g) {}
    }

    static class SlimScrollBarUI extends BasicScrollBarUI {
        @Override protected void configureScrollBarColors() {
            thumbColor = new Color(196, 206, 222);
            trackColor = BG_CARD;
        }
        @Override protected JButton createDecreaseButton(int orientation) { return zeroButton(); }
        @Override protected JButton createIncreaseButton(int orientation) { return zeroButton(); }

        private JButton zeroButton() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            return b;
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(thumbColor);
            g2.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 8, 8);
            g2.dispose();
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
            g.setColor(trackColor);
            g.fillRect(r.x, r.y, r.width, r.height);
        }
    }

    private CardLayout cardLayout;
    private JPanel contentPanel;
    private final List<PillButton> navButtons = new ArrayList<>();

    private boolean isContinuingMode = true;
    private PillButton continuingTabBtn;
    private PillButton freshmanTabBtn;
    private CardLayout modeCardLayout;
    private JPanel modeInputPanel;

    private JSlider gpaSlider;
    private JTextField gpaField;
    private JComboBox<String> hsHonorsBox;
    private JTextField hsAvgField;
    private JComboBox<String> campusTrackBox;
    private ToggleSwitch cleanRecordToggle;
    private ToggleSwitch guidanceExamToggle;
    private JLabel errorLabel;
    private boolean syncingSlider = false;

    private CoverageRing coverageRing;
    private PillBadge tierBadge;
    private JLabel resultTitleLabel;
    private JLabel resultBenefitLabel;
    private JLabel conflictLabel;
    private JPanel factsChipPanel;
    private JPanel traceListPanel;
    private PillBadge traceStatusBadge;
    private DefaultTableModel testTableModel;

    public UCLMScholarAdvisorApp() {
        setTitle("UCLM ScholarAI — University of Cebu College Scholarship Advisory");
        setSize(1160, 770);
        setMinimumSize(new Dimension(1020, 690));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG_CANVAS);
        setLayout(new BorderLayout());

        add(createHeader(), BorderLayout.NORTH);

        cardLayout = new CardLayout();
        contentPanel = new JPanel(cardLayout);
        contentPanel.setBackground(BG_CANVAS);
        contentPanel.setBorder(new EmptyBorder(20, 26, 26, 26));

        contentPanel.add(createEvaluateView(), "EVALUATE");
        contentPanel.add(createTestSuiteView(), "TESTS");
        contentPanel.add(createKnowledgeBaseView(), "KB");
        contentPanel.add(createLimitationsView(), "LIMITS");

        add(contentPanel, BorderLayout.CENTER);
        evaluateCurrentInputs(false, false);
    }

    private BufferedImage loadUCLogo() {
        try {
            File file = new File("University_of_Cebu_Logo.png");
            if (file.exists()) {
                return ImageIO.read(file);
            }
        } catch (Exception ignored) {}
        return null;
    }

    private JPanel createHeader() {
        JPanel wrapper = new JPanel(new BorderLayout());

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UC_NAVY);
        header.setBorder(new EmptyBorder(12, 26, 12, 26));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        left.setOpaque(false);

        BufferedImage logoImg = loadUCLogo();
        if (logoImg != null) {
            setIconImage(logoImg);

            int targetH = 38;
            int targetW = (int) Math.round((double) logoImg.getWidth() / logoImg.getHeight() * targetH);

            JPanel logoCanvas = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.drawImage(logoImg, 0, 0, targetW, targetH, null);
                    g2.dispose();
                }
            };
            logoCanvas.setPreferredSize(new Dimension(targetW, targetH));
            logoCanvas.setOpaque(false);

            RoundedPanel logoBadge = new RoundedPanel(10, Color.WHITE, null);
            logoBadge.setLayout(new GridBagLayout());
            logoBadge.setBorder(new EmptyBorder(4, 10, 4, 10));
            logoBadge.add(logoCanvas);
            left.add(logoBadge);
        } else {
            JPanel fallback = new RoundedPanel(10, UC_GOLD, null);
            fallback.setPreferredSize(new Dimension(40, 40));
            fallback.setLayout(new GridBagLayout());
            JLabel uc = new JLabel("UC");
            uc.setFont(new Font("Segoe UI", Font.BOLD, 14));
            uc.setForeground(UC_NAVY);
            fallback.add(uc);
            left.add(fallback);
        }

        JPanel brandText = new JPanel(new GridLayout(2, 1));
        brandText.setOpaque(false);
        JLabel title = new JLabel("UCLM ScholarAI");
        title.setFont(new Font("Segoe UI", Font.BOLD, 19));
        title.setForeground(Color.WHITE);
        JLabel sub = new JLabel("University of Cebu – Lapu-Lapu & Mandaue  •  College Scholarship Advisory");
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        sub.setForeground(new Color(191, 211, 242));
        brandText.add(title);
        brandText.add(sub);
        left.add(brandText);

        RoundedPanel navBar = new RoundedPanel(12, new Color(18, 52, 108), null);
        navBar.setLayout(new FlowLayout(FlowLayout.CENTER, 4, 4));

        String[][] tabs = {
            {"Evaluate", "EVALUATE"},
            {"Test Suite", "TESTS"},
            {"Knowledge Base", "KB"},
            {"Ethics & Limits", "LIMITS"}
        };

        for (int i = 0; i < tabs.length; i++) {
            boolean active = (i == 0);
            String cardName = tabs[i][1];
            PillButton btn = new PillButton(
                tabs[i][0],
                active ? UC_GOLD : new Color(18, 52, 108),
                active ? UC_GOLD : UC_ROYAL,
                active ? UC_NAVY : Color.WHITE,
                9
            );
            btn.addActionListener(e -> {
                cardLayout.show(contentPanel, cardName);
                for (PillButton b : navButtons) {
                    boolean isSel = (b == btn);
                    b.setColors(
                        isSel ? UC_GOLD : new Color(18, 52, 108),
                        isSel ? UC_GOLD : UC_ROYAL,
                        isSel ? UC_NAVY : Color.WHITE
                    );
                }
            });
            navButtons.add(btn);
            navBar.add(btn);
        }

        header.add(left, BorderLayout.WEST);
        header.add(navBar, BorderLayout.EAST);

        JPanel goldAccent = new JPanel();
        goldAccent.setBackground(UC_GOLD);
        goldAccent.setPreferredSize(new Dimension(0, 4));

        wrapper.add(header, BorderLayout.CENTER);
        wrapper.add(goldAccent, BorderLayout.SOUTH);
        return wrapper;
    }

    private JPanel createEvaluateView() {
        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1.0;

        gbc.gridx = 0;
        gbc.weightx = 0.43;
        gbc.insets = new Insets(0, 0, 0, 18);
        grid.add(createInputCard(), gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.57;
        gbc.insets = new Insets(0, 0, 0, 0);
        grid.add(createOutputColumn(), gbc);

        return grid;
    }

    private JPanel createInputCard() {
        RoundedPanel card = new RoundedPanel(16, BG_CARD, BORDER_COLOR);
        card.setLayout(new BorderLayout(0, 14));
        card.setBorder(new EmptyBorder(20, 22, 20, 22));

        JPanel top = new JPanel(new GridLayout(2, 1, 0, 2));
        top.setOpaque(false);
        JLabel h = new JLabel("UCLM College Applicant Profile");
        h.setFont(new Font("Segoe UI", Font.BOLD, 16));
        h.setForeground(UC_NAVY);
        JLabel sub = new JLabel("Select student type and enter UC academic credentials.");
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        sub.setForeground(TEXT_MUTED);
        top.add(h);
        top.add(sub);
        card.add(top, BorderLayout.NORTH);

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setOpaque(false);

        RoundedPanel modeSwitch = new RoundedPanel(10, BG_SUBTLE, BORDER_COLOR);
        modeSwitch.setLayout(new GridLayout(1, 2, 4, 0));
        modeSwitch.setBorder(new EmptyBorder(3, 3, 3, 3));
        modeSwitch.setAlignmentX(Component.LEFT_ALIGNMENT);
        modeSwitch.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        continuingTabBtn = new PillButton("Continuing College", UC_ROYAL, UC_ROYAL, Color.WHITE, 8);
        freshmanTabBtn   = new PillButton("Incoming Freshman",  BG_SUBTLE, BORDER_COLOR, TEXT_MUTED, 8);

        continuingTabBtn.addActionListener(e -> setApplicantMode(true));
        freshmanTabBtn.addActionListener(e -> setApplicantMode(false));

        modeSwitch.add(continuingTabBtn);
        modeSwitch.add(freshmanTabBtn);

        modeCardLayout = new CardLayout();
        modeInputPanel = new JPanel(modeCardLayout);
        modeInputPanel.setOpaque(false);
        modeInputPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        modeInputPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 76));

        gpaSlider = new JSlider(100, 500, 130);
        gpaSlider.setOpaque(false);
        gpaSlider.setUI(new ModernSliderUI(gpaSlider));
        gpaField = createStyledTextField("1.30");
        gpaField.setPreferredSize(new Dimension(74, 38));
        gpaField.setHorizontalAlignment(JTextField.CENTER);

        gpaSlider.addChangeListener(e -> {
            if (syncingSlider) return;
            gpaField.setText(String.format("%.2f", gpaSlider.getValue() / 100.0));
            evaluateCurrentInputs(false, false);
        });

        JPanel gpaRow = new JPanel(new BorderLayout(12, 0));
        gpaRow.setOpaque(false);
        gpaRow.add(gpaSlider, BorderLayout.CENTER);
        gpaRow.add(gpaField, BorderLayout.EAST);
        JPanel continuingPane = createLabeledControl("UC College GPA (1.00 Highest — 5.00 Lowest)", gpaRow);

        String[] honorsOptions = {
            "None", "Valedictorian", "Salutatorian",
            "1st–5th Honorable Mention", "6th–10th Honorable Mention"
        };
        hsHonorsBox = createStyledCombo(honorsOptions);
        hsHonorsBox.addActionListener(e -> evaluateCurrentInputs(false, false));
        hsAvgField = createStyledTextField("92.0");

        JPanel freshmanPane = new JPanel(new GridLayout(1, 2, 10, 0));
        freshmanPane.setOpaque(false);
        freshmanPane.add(createLabeledControl("High School Honors", hsHonorsBox));
        freshmanPane.add(createLabeledControl("HS General Avg (%)", hsAvgField));

        modeInputPanel.add(continuingPane, "CONTINUING");
        modeInputPanel.add(freshmanPane, "FRESHMAN");

        String[] trackOptions = {
            "None",
            "Presidential Track (Board/Screened)",
            "Peer Facilitator (Guidance)",
            "Varsity Athlete (Athletics)",
            "Cultural Performer"
        };
        campusTrackBox = createStyledCombo(trackOptions);
        campusTrackBox.setSelectedIndex(1);
        campusTrackBox.addActionListener(e -> evaluateCurrentInputs(false, false));

        cleanRecordToggle = new ToggleSwitch(true);
        cleanRecordToggle.addActionListener(e -> evaluateCurrentInputs(false, false));

        guidanceExamToggle = new ToggleSwitch(false);
        guidanceExamToggle.addActionListener(e -> evaluateCurrentInputs(false, false));

        form.add(modeSwitch);
        form.add(Box.createVerticalStrut(14));
        form.add(modeInputPanel);
        form.add(Box.createVerticalStrut(12));
        form.add(createLabeledControl("UCLM Track / Campus Role", campusTrackBox));
        form.add(Box.createVerticalStrut(14));
        form.add(createToggleRow("Clean UC Academic Record", "No failing grades (> 3.0) or NG / DR / NC / W", cleanRecordToggle));
        form.add(Box.createVerticalStrut(9));
        form.add(createToggleRow("Guidance IQ & Personality Exam Passed", "Required for UCLM Working Scholarship", guidanceExamToggle));
        form.add(Box.createVerticalStrut(12));

        errorLabel = new JLabel(" ");
        errorLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        errorLabel.setForeground(RED_DARK);
        errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(errorLabel);
        form.add(Box.createVerticalStrut(6));

        PillButton runBtn = new PillButton("Run UCLM Eligibility Inference", UC_ROYAL, UC_ROYAL_HOV, Color.WHITE, 12);
        runBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        runBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        runBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        runBtn.addActionListener(e -> evaluateCurrentInputs(true, true));
        form.add(runBtn);

        form.add(Box.createVerticalStrut(18));
        JLabel presetTitle = new JLabel("UCLM DEMO PRESETS");
        presetTitle.setFont(new Font("Segoe UI", Font.BOLD, 11));
        presetTitle.setForeground(TEXT_MUTED);
        presetTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(presetTitle);
        form.add(Box.createVerticalStrut(8));

        JPanel presets = new JPanel(new GridLayout(2, 2, 8, 8));
        presets.setOpaque(false);
        presets.setAlignmentX(Component.LEFT_ALIGNMENT);
        presets.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
        presets.add(createPresetChip("Presidential (1.3)",    true,  1.30, "None",          92.0, true,  false, "Presidential Track (Board/Screened)"));
        presets.add(createPresetChip("Academic (1.65)",       true,  1.65, "None",          90.0, true,  false, "None"));
        presets.add(createPresetChip("Working Scholar (2.2)", true,  2.20, "None",          88.0, true,  true,  "None"));
        presets.add(createPresetChip("Valedictorian (HS)",    false, 1.50, "Valedictorian", 96.0, true,  false, "None"));
        form.add(presets);

        card.add(form, BorderLayout.CENTER);
        return card;
    }

    private void setApplicantMode(boolean continuing) {
        isContinuingMode = continuing;
        modeCardLayout.show(modeInputPanel, continuing ? "CONTINUING" : "FRESHMAN");
        continuingTabBtn.setColors(
            continuing ? UC_ROYAL : BG_SUBTLE,
            continuing ? UC_ROYAL : BORDER_COLOR,
            continuing ? Color.WHITE : TEXT_MUTED
        );
        freshmanTabBtn.setColors(
            !continuing ? UC_ROYAL : BG_SUBTLE,
            !continuing ? UC_ROYAL : BORDER_COLOR,
            !continuing ? Color.WHITE : TEXT_MUTED
        );
        evaluateCurrentInputs(false, false);
    }

    private JPanel createOutputColumn() {
        JPanel col = new JPanel(new BorderLayout(0, 16));
        col.setOpaque(false);

        RoundedPanel resultCard = new RoundedPanel(16, BG_CARD, BORDER_COLOR);
        resultCard.setLayout(new BorderLayout(20, 0));
        resultCard.setBorder(new EmptyBorder(22, 24, 22, 24));

        coverageRing = new CoverageRing();

        JPanel textCol = new JPanel();
        textCol.setLayout(new BoxLayout(textCol, BoxLayout.Y_AXIS));
        textCol.setOpaque(false);

        tierBadge = new PillBadge("UC PRESIDENTIAL GRANT", UC_GOLD_SOFT, UC_GOLD_DARK);
        tierBadge.setAlignmentX(Component.LEFT_ALIGNMENT);

        resultTitleLabel = new JLabel("UCLM Presidential Scholarship");
        resultTitleLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));
        resultTitleLabel.setForeground(UC_NAVY);
        resultTitleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        resultBenefitLabel = new JLabel("<html>100% Full Scholarship Grant under the Office of the President.</html>");
        resultBenefitLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        resultBenefitLabel.setForeground(TEXT_MUTED);
        resultBenefitLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        conflictLabel = new JLabel(" ");
        conflictLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));
        conflictLabel.setForeground(UC_ROYAL);
        conflictLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        textCol.add(tierBadge);
        textCol.add(Box.createVerticalStrut(8));
        textCol.add(resultTitleLabel);
        textCol.add(Box.createVerticalStrut(6));
        textCol.add(resultBenefitLabel);
        textCol.add(Box.createVerticalStrut(8));
        textCol.add(conflictLabel);

        resultCard.add(coverageRing, BorderLayout.WEST);
        resultCard.add(textCol, BorderLayout.CENTER);

        RoundedPanel traceCard = new RoundedPanel(16, BG_CARD, BORDER_COLOR);
        traceCard.setLayout(new BorderLayout(0, 14));
        traceCard.setBorder(new EmptyBorder(20, 24, 20, 24));

        JPanel traceHead = new JPanel(new BorderLayout());
        traceHead.setOpaque(false);
        JLabel th = new JLabel("Explainability & Reasoning Steps");
        th.setFont(new Font("Segoe UI", Font.BOLD, 15));
        th.setForeground(UC_NAVY);
        traceStatusBadge = new PillBadge("0 rules fired", BG_SUBTLE, TEXT_MUTED);
        traceHead.add(th, BorderLayout.WEST);
        traceHead.add(traceStatusBadge, BorderLayout.EAST);

        JPanel factsSection = new JPanel(new BorderLayout(0, 6));
        factsSection.setOpaque(false);
        JLabel fl = new JLabel("INITIAL WORKING MEMORY (SYMBOLIC FACTS)");
        fl.setFont(new Font("Segoe UI", Font.BOLD, 10));
        fl.setForeground(TEXT_MUTED);
        factsChipPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        factsChipPanel.setOpaque(false);
        factsSection.add(fl, BorderLayout.NORTH);
        factsSection.add(factsChipPanel, BorderLayout.CENTER);

        traceListPanel = new JPanel();
        traceListPanel.setLayout(new BoxLayout(traceListPanel, BoxLayout.Y_AXIS));
        traceListPanel.setBackground(BG_CARD);

        JScrollPane traceScroll = new JScrollPane(traceListPanel);
        traceScroll.setBorder(null);
        traceScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        traceScroll.getViewport().setBackground(BG_CARD);
        traceScroll.getVerticalScrollBar().setUI(new SlimScrollBarUI());
        traceScroll.getVerticalScrollBar().setPreferredSize(new Dimension(8, 0));

        JPanel traceBody = new JPanel(new BorderLayout(0, 12));
        traceBody.setOpaque(false);
        traceBody.add(factsSection, BorderLayout.NORTH);
        traceBody.add(traceScroll, BorderLayout.CENTER);

        traceCard.add(traceHead, BorderLayout.NORTH);
        traceCard.add(traceBody, BorderLayout.CENTER);

        col.add(resultCard, BorderLayout.NORTH);
        col.add(traceCard, BorderLayout.CENTER);
        return col;
    }

    private JPanel createTraceStepCard(TraceStep step, boolean isPrimary) {
        Color bg = isPrimary ? UC_ROYAL_SOFT : BG_CANVAS;
        Color border = isPrimary ? UC_ROYAL : BORDER_COLOR;

        RoundedPanel row = new RoundedPanel(12, bg, border);
        row.setLayout(new BorderLayout(12, 0));
        row.setBorder(new EmptyBorder(10, 12, 10, 14));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));

        JPanel leftBadges = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        leftBadges.setOpaque(false);
        leftBadges.add(new PillBadge("Pass " + step.pass, BG_CARD, TEXT_MUTED));
        leftBadges.add(new PillBadge(step.rule.id, isPrimary ? UC_NAVY : UC_ROYAL_SOFT, isPrimary ? UC_GOLD : UC_ROYAL));

        String condText = String.join(" + ", step.rule.conditions);
        String html = String.format(
            "<html><span style='color:#475569;'>%s</span> &nbsp;<b>&rarr;</b>&nbsp; <span style='color:%s;'><b>%s</b></span></html>",
            condText, isPrimary ? "#0b2552" : "#0f172a", step.rule.conclusion
        );
        JLabel logicLabel = new JLabel(html);
        logicLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        row.add(leftBadges, BorderLayout.WEST);
        row.add(logicLabel, BorderLayout.CENTER);
        return row;
    }

    private JTextField createStyledTextField(String initial) {
        JTextField tf = new JTextField(initial);
        tf.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        tf.setForeground(TEXT_PRIMARY);
        tf.setBackground(BG_CANVAS);
        tf.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(BORDER_COLOR, 1, true),
            new EmptyBorder(7, 12, 7, 12)
        ));
        tf.addActionListener(e -> evaluateCurrentInputs(true, true));
        return tf;
    }

    private JComboBox<String> createStyledCombo(String[] items) {
        JComboBox<String> box = new JComboBox<>(items);
        box.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        box.setBackground(BG_CANVAS);
        box.setForeground(TEXT_PRIMARY);
        return box;
    }

    private JPanel createLabeledControl(String label, JComponent comp) {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));
        JLabel l = new JLabel(label);
        l.setFont(new Font("Segoe UI", Font.BOLD, 12));
        l.setForeground(UC_NAVY);
        p.add(l, BorderLayout.NORTH);
        p.add(comp, BorderLayout.CENTER);
        return p;
    }

    private JPanel createToggleRow(String title, String subtitle, ToggleSwitch toggle) {
        RoundedPanel row = new RoundedPanel(12, BG_CANVAS, BORDER_COLOR);
        row.setLayout(new BorderLayout(10, 0));
        row.setBorder(new EmptyBorder(10, 14, 10, 14));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));

        JPanel txt = new JPanel(new GridLayout(2, 1));
        txt.setOpaque(false);
        JLabel t = new JLabel(title);
        t.setFont(new Font("Segoe UI", Font.BOLD, 12));
        t.setForeground(TEXT_PRIMARY);
        JLabel s = new JLabel(subtitle);
        s.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        s.setForeground(TEXT_MUTED);
        txt.add(t);
        txt.add(s);

        JPanel right = new JPanel(new GridBagLayout());
        right.setOpaque(false);
        right.add(toggle);

        row.add(txt, BorderLayout.CENTER);
        row.add(right, BorderLayout.EAST);
        return row;
    }

    private PillButton createPresetChip(String name, boolean continuing, double gpa,
                                        String honors, double hsAvg, boolean clean,
                                        boolean examPassed, String track) {
        PillButton btn = new PillButton(name, BG_SUBTLE, UC_ROYAL_SOFT, UC_NAVY, 10);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.addActionListener(e -> {
            setApplicantMode(continuing);
            syncingSlider = true;
            gpaField.setText(String.format("%.2f", gpa));
            gpaSlider.setValue((int) Math.round(gpa * 100));
            syncingSlider = false;
            hsHonorsBox.setSelectedItem(honors);
            hsAvgField.setText(String.format("%.1f", hsAvg));
            cleanRecordToggle.setSelected(clean);
            guidanceExamToggle.setSelected(examPassed);
            campusTrackBox.setSelectedItem(track);
            evaluateCurrentInputs(true, true);
        });
        return btn;
    }

    private void evaluateCurrentInputs(boolean showErrors, boolean flashFeedback) {
        double collegeGpa = 1.50;
        double hsAvg = 90.0;

        try {
            if (isContinuingMode) {
                collegeGpa = Double.parseDouble(gpaField.getText().trim());
                if (collegeGpa < 1.00 || collegeGpa > 5.00) {
                    throw new IllegalArgumentException("UC College GPA must be between 1.00 and 5.00.");
                }
                syncingSlider = true;
                gpaSlider.setValue((int) Math.round(collegeGpa * 100));
                syncingSlider = false;
            } else {
                hsAvg = Double.parseDouble(hsAvgField.getText().trim());
                if (hsAvg < 60.0 || hsAvg > 100.0) {
                    throw new IllegalArgumentException("HS General Average must be between 60.0 and 100.0.");
                }
            }
            errorLabel.setText(" ");
        } catch (NumberFormatException ex) {
            if (showErrors) errorLabel.setText("Invalid input: Please enter a valid number.");
            return;
        } catch (IllegalArgumentException ex) {
            if (showErrors) errorLabel.setText("Validation Error: " + ex.getMessage());
            return;
        }

        String hsHonors = (String) hsHonorsBox.getSelectedItem();
        String track = (String) campusTrackBox.getSelectedItem();
        boolean clean = cleanRecordToggle.isSelected();
        boolean exam = guidanceExamToggle.isSelected();

        Set<String> facts = extractFacts(isContinuingMode, collegeGpa, hsHonors, hsAvg, clean, exam, track);
        InferenceResult result = runForwardChaining(facts);

        factsChipPanel.removeAll();
        for (String fact : result.initialFacts) {
            boolean isBad = "has_deficiency".equals(fact);
            factsChipPanel.add(new PillBadge(fact, isBad ? RED_SOFT : UC_ROYAL_SOFT, isBad ? RED_DARK : UC_ROYAL));
        }
        factsChipPanel.revalidate();
        factsChipPanel.repaint();

        String primaryId = result.matchedAdvisories.isEmpty() ? "" : result.matchedAdvisories.get(0).id;
        traceListPanel.removeAll();
        if (result.traceSteps.isEmpty()) {
            JLabel empty = new JLabel("No production rules matched the current Working Memory.");
            empty.setFont(new Font("Segoe UI", Font.ITALIC, 13));
            empty.setForeground(TEXT_MUTED);
            empty.setBorder(new EmptyBorder(16, 4, 16, 4));
            traceListPanel.add(empty);
        } else {
            for (TraceStep step : result.traceSteps) {
                traceListPanel.add(createTraceStepCard(step, step.rule.id.equals(primaryId)));
                traceListPanel.add(Box.createVerticalStrut(8));
            }
        }
        traceListPanel.revalidate();
        traceListPanel.repaint();

        int firedCount = result.traceSteps.size();
        if (flashFeedback) {
            traceStatusBadge.updateStyle("Updated • " + firedCount + " rule" + (firedCount == 1 ? "" : "s") + " fired", GREEN_SOFT, GREEN_DARK);
        } else {
            traceStatusBadge.updateStyle(firedCount + " rule" + (firedCount == 1 ? "" : "s") + " fired", BG_SUBTLE, TEXT_MUTED);
        }

        if (result.matchedAdvisories.isEmpty()) {
            coverageRing.setData(0, AMBER);
            tierBadge.updateStyle("NO MATCH", AMBER_SOFT, AMBER_DARK);
            resultTitleLabel.setText("No Matching UCLM Scholarship");
            resultBenefitLabel.setText("<html>Applicant does not currently meet the GPA, Honors, or Guidance Exam criteria for listed UC College grants.</html>");
            conflictLabel.setText("Tip: Passing the Guidance IQ & Personality Exam with GPA <= 2.5 unlocks Working Scholarship.");
        } else {
            Rule primary = result.matchedAdvisories.get(0);
            if ("NOT_ELIGIBLE".equals(primary.conclusion)) {
                coverageRing.setData(0, RED);
                tierBadge.updateStyle(primary.tierTag, RED_SOFT, RED_DARK);
            } else if ("PRESIDENTIAL_SCHOLARSHIP".equals(primary.conclusion)) {
                coverageRing.setData(primary.coveragePct, UC_GOLD);
                tierBadge.updateStyle(primary.tierTag, UC_GOLD_SOFT, UC_GOLD_DARK);
            } else if (primary.coveragePct == 100) {
                coverageRing.setData(primary.coveragePct, GREEN);
                tierBadge.updateStyle(primary.tierTag, GREEN_SOFT, GREEN_DARK);
            } else {
                coverageRing.setData(primary.coveragePct, UC_ROYAL);
                tierBadge.updateStyle(primary.tierTag, UC_ROYAL_SOFT, UC_ROYAL);
            }

            resultTitleLabel.setText(primary.title);
            resultBenefitLabel.setText("<html>" + primary.benefit + "</html>");

            if (result.matchedAdvisories.size() > 1) {
                List<String> others = new ArrayList<>();
                for (int i = 1; i < result.matchedAdvisories.size(); i++) {
                    others.add(result.matchedAdvisories.get(i).id + " (" + result.matchedAdvisories.get(i).conclusion + ")");
                }
                conflictLabel.setText("Priority Conflict Resolved: Superseded " + String.join(", ", others));
            } else {
                conflictLabel.setText("Fired Rule: " + primary.id + " (" + primary.conclusion + ")");
            }
        }
    }

    private JPanel createTestSuiteView() {
        RoundedPanel card = new RoundedPanel(16, BG_CARD, BORDER_COLOR);
        card.setLayout(new BorderLayout(0, 16));
        card.setBorder(new EmptyBorder(22, 24, 22, 24));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 2));
        titles.setOpaque(false);
        JLabel h = new JLabel("UCLM Automated Verification Suite");
        h.setFont(new Font("Segoe UI", Font.BOLD, 17));
        h.setForeground(UC_NAVY);
        JLabel s = new JLabel("6 documented UCLM College test cases verifying Presidential, Academic, Working, and Disqualification rules.");
        s.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        s.setForeground(TEXT_MUTED);
        titles.add(h);
        titles.add(s);

        PillButton runBtn = new PillButton("Re-run All 6 Tests", UC_ROYAL, UC_ROYAL_HOV, Color.WHITE, 10);
        runBtn.addActionListener(e -> populateTestCases());

        top.add(titles, BorderLayout.WEST);
        top.add(runBtn, BorderLayout.EAST);

        String[] cols = {"Test Case", "Status", "Metric", "Clean", "Exam", "Track", "Expected", "Actual", "Result"};
        testTableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        JTable table = createModernTable(testTableModel);
        table.getColumnModel().getColumn(8).setCellRenderer((tbl, val, sel, foc, row, col) -> {
            JPanel wrap = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 6));
            wrap.setBackground(row % 2 == 0 ? BG_CARD : BG_CANVAS);
            boolean pass = "PASS".equals(val);
            wrap.add(new PillBadge(String.valueOf(val), pass ? GREEN_SOFT : RED_SOFT, pass ? GREEN_DARK : RED_DARK));
            return wrap;
        });

        card.add(top, BorderLayout.NORTH);
        card.add(createCleanScrollPane(table), BorderLayout.CENTER);
        populateTestCases();
        return card;
    }

    private void populateTestCases() {
        testTableModel.setRowCount(0);
        Object[][] cases = {
            {"TC1: Presidential Scholar",   true,  1.30, "None",          92.0, true,  false, "Presidential Track (Board/Screened)", "PRESIDENTIAL_SCHOLARSHIP"},
            {"TC2: Academic Retention",     true,  1.65, "None",          90.0, true,  false, "None",                                "COLLEGE_ACADEMIC_SCHOLAR"},
            {"TC3: College Working Scholar",true,  2.20, "None",          88.0, true,  true,  "None",                                "WORKING_SCHOLARSHIP"},
            {"TC4: Freshman Valedictorian", false, 1.00, "Valedictorian", 96.0, true,  false, "None",                                "ACADEMIC_VALEDICTORIAN"},
            {"TC5: Peer Facilitator Grant", true,  2.40, "None",          86.0, true,  false, "Peer Facilitator (Guidance)",         "CAMPUS_SERVICE_GRANT"},
            {"TC6: Disqualified (NG/DR)",   true,  1.50, "None",          92.0, false, true,  "Presidential Track (Board/Screened)", "NOT_ELIGIBLE"}
        };

        for (Object[] tc : cases) {
            boolean cont = (boolean) tc[1];
            double gpa = (double) tc[2];
            String honors = (String) tc[3];
            double hsAvg = (double) tc[4];
            boolean clean = (boolean) tc[5];
            boolean exam = (boolean) tc[6];
            String track = (String) tc[7];
            String expected = (String) tc[8];

            Set<String> facts = extractFacts(cont, gpa, honors, hsAvg, clean, exam, track);
            InferenceResult res = runForwardChaining(facts);
            String actual = res.matchedAdvisories.isEmpty() ? "NO_MATCH" : res.matchedAdvisories.get(0).conclusion;
            String status = expected.equals(actual) ? "PASS" : "FAIL";

            String metric = cont ? String.format("GPA %.2f", gpa) : (honors + " / " + (int) hsAvg + "%");
            String shortTrack = track.startsWith("Presidential") ? "Presidential"
                              : (track.startsWith("Peer") ? "Peer Fac." : track);

            testTableModel.addRow(new Object[]{
                tc[0], cont ? "Continuing" : "Freshman", metric,
                clean ? "Yes" : "No", exam ? "Yes" : "No", shortTrack,
                expected, actual, status
            });
        }
    }

    private JPanel createKnowledgeBaseView() {
        RoundedPanel card = new RoundedPanel(16, BG_CARD, BORDER_COLOR);
        card.setLayout(new BorderLayout(0, 16));
        card.setBorder(new EmptyBorder(22, 24, 22, 24));

        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 2));
        titles.setOpaque(false);
        JLabel h = new JLabel("UCLM Production Knowledge Base (15 Rules)");
        h.setFont(new Font("Segoe UI", Font.BOLD, 17));
        h.setForeground(UC_NAVY);
        JLabel s = new JLabel("Tier 1 derives UC standing & screening qualifications; Tier 2 resolves prioritized UCLM College scholarships.");
        s.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        s.setForeground(TEXT_MUTED);
        titles.add(h);
        titles.add(s);

        String[] cols = {"Rule", "Tier / Priority", "IF (Antecedent Conditions)", "THEN (Consequent Fact)"};
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        for (Rule r : KNOWLEDGE_BASE) {
            String tier = r.isAdvisory ? "Advisory • P" + r.priority : "Intermediate";
            model.addRow(new Object[]{r.id, tier, String.join("  AND  ", r.conditions), r.conclusion});
        }

        JTable table = createModernTable(model);
        table.getColumnModel().getColumn(0).setMaxWidth(70);
        table.getColumnModel().getColumn(1).setPreferredWidth(130);
        table.getColumnModel().getColumn(2).setPreferredWidth(440);
        table.getColumnModel().getColumn(3).setPreferredWidth(230);

        card.add(titles, BorderLayout.NORTH);
        card.add(createCleanScrollPane(table), BorderLayout.CENTER);
        return card;
    }

    private JPanel createLimitationsView() {
        JPanel grid = new JPanel(new GridLayout(2, 2, 16, 16));
        grid.setOpaque(false);

        grid.add(createInfoCard("Strict GPA Cutoff Bias", "CRISP LOGIC LIMITATION", AMBER_SOFT, AMBER_DARK,
            "Forward-chaining rules enforce hard UC GPA thresholds (e.g., 1.70 vs. 1.71 for Academic retention, or 2.50 vs. 2.51 for Working Scholar). Borderline students cannot receive partial consideration without Fuzzy Logic."));
        grid.add(createInfoCard("Configurable UCLM Policies", "KNOWLEDGE MAINTENANCE", UC_ROYAL_SOFT, UC_ROYAL,
            "Presidential Scholarship cutoffs and available Working Scholar office slots vary per semester. Because this Knowledge Base is static, any policy update from the UCLM Scholarship Office requires updating the rules."));
        grid.add(createInfoCard("No Registrar / Guidance Sync", "VERIFICATION SCOPE", RED_SOFT, RED_DARK,
            "This prototype evaluates self-reported GPA, honors, and exam status. Official UCLM Registrar grade sheets, Guidance Office IQ/Personality results, and good moral certificates remain mandatory."));
        grid.add(createInfoCard("Human-in-the-Loop Advisory", "RESPONSIBLE AI", GREEN_SOFT, GREEN_DARK,
            "UCLM ScholarAI is an educational decision-support prototype only. Final scholarship approval, probation appeals, and slot allocations remain under the authority of the UCLM Scholarship Office."));

        return grid;
    }

    private JPanel createInfoCard(String title, String tag, Color tagBg, Color tagFg, String body) {
        RoundedPanel card = new RoundedPanel(16, BG_CARD, BORDER_COLOR);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(24, 24, 24, 24));

        JPanel head = new JPanel();
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        head.setOpaque(false);

        PillBadge badge = new PillBadge(tag, tagBg, tagFg);
        badge.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel t = new JLabel(title);
        t.setFont(new Font("Segoe UI", Font.BOLD, 17));
        t.setForeground(UC_NAVY);
        t.setAlignmentX(Component.LEFT_ALIGNMENT);

        head.add(badge);
        head.add(Box.createVerticalStrut(10));
        head.add(t);

        JLabel desc = new JLabel("<html><div style='line-height: 1.5;'>" + body + "</div></html>");
        desc.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        desc.setForeground(TEXT_MUTED);
        desc.setVerticalAlignment(SwingConstants.TOP);

        card.add(head, BorderLayout.NORTH);
        card.add(desc, BorderLayout.CENTER);
        return card;
    }

    private JTable createModernTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setRowHeight(38);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(BORDER_COLOR);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setForeground(TEXT_PRIMARY);
        table.setSelectionBackground(UC_ROYAL_SOFT);
        table.setSelectionForeground(UC_NAVY);
        table.setIntercellSpacing(new Dimension(0, 0));

        JTableHeader header = table.getTableHeader();
        header.setFont(new Font("Segoe UI", Font.BOLD, 12));
        header.setBackground(BG_SUBTLE);
        header.setForeground(UC_NAVY);
        header.setPreferredSize(new Dimension(0, 38));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR));

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object val, boolean isSel,
                                                           boolean hasFocus, int row, int col) {
                Component c = super.getTableCellRendererComponent(tbl, val, isSel, hasFocus, row, col);
                if (!isSel) c.setBackground(row % 2 == 0 ? BG_CARD : BG_CANVAS);
                setBorder(new EmptyBorder(0, 10, 0, 10));
                return c;
            }
        });
        return table;
    }

    private JScrollPane createCleanScrollPane(JTable table) {
        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(new LineBorder(BORDER_COLOR, 1, true));
        sp.getViewport().setBackground(BG_CARD);
        sp.getVerticalScrollBar().setUI(new SlimScrollBarUI());
        return sp;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new UCLMScholarAdvisorApp().setVisible(true));
    }
}