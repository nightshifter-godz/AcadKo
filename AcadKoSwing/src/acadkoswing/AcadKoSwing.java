/*
* Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
* Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
*/
package acadkoswing;
import java.util.function.BiConsumer;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Predicate;
import java.awt.image.BufferedImage;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import javax.imageio.ImageIO;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import static javax.swing.SwingConstants.CENTER;
import static javax.swing.WindowConstants.EXIT_ON_CLOSE;

import java.sql.Statement;
import java.sql.Types;


public class AcadKoSwing extends JFrame {

    // ====================== COLORS & FONTS ======================
    static final Color COLOR_BG = new Color(0xF4, 0xF0, 0xEF);
    static final Color COLOR_CARD = Color.WHITE;
    static final Color COLOR_PRIMARY = new Color(0x7B, 0x14, 0x28);
    static final Color COLOR_TEXT = new Color(0x2B, 0x1B, 0x1D);
    static final Color COLOR_TEXT_MUTED = new Color(0x77, 0x6B, 0x6D);
    static final Color COLOR_LINE = new Color(0xE6, 0xDF, 0xDF);
    static final Color COLOR_GREEN_BG = new Color(0xDD, 0xF1, 0xE4);
    static final Color COLOR_GREEN = new Color(0x1F, 0x6B, 0x3A);
    static final Color COLOR_YELLOW_BG = new Color(0xFD, 0xF0, 0xC8);
    static final Color COLOR_YELLOW = new Color(0x8A, 0x65, 0x00);
    static final Color COLOR_RED_BG = new Color(0xF8, 0xDC, 0xDF);
    static final Color COLOR_BLUE_BG = new Color(0xDC, 0xE8, 0xF8);
    static final Color COLOR_BLUE = new Color(0x1F, 0x4E, 0x8C);
    static final Font FONT_NORMAL = new Font("SansSerif", Font.PLAIN, 13);
    static final Font FONT_BOLD = new Font("SansSerif", Font.BOLD, 13);
    static final Font FONT_SMALL = new Font("SansSerif", Font.PLAIN, 11);
    static final Font FONT_TITLE = new Font("SansSerif", Font.BOLD, 24);
    static final String[] DAYS = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat","Sun"};
    static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MMM d, yyyy");

    // ====================== SESSION STATE ======================
    String currentUserName = "";
    String currentUserRole = "";
    String currentUserEmail = "";
    String currentUserBlock = "BSIT 3-1";
    String currentUserPhone = "";
    String currentStudentNo = "";
    String profName = "";

    int currentUserId = 0;
    int currentUserBlockId = 0;

    CardLayout cardLayout;
    JLabel headerName, headerRole;
    JPanel mainPanel;
    JPanel dashboardPanel;
    JPanel contentHolder;
    JPanel navBar;
    List<JButton> navButtons = new ArrayList<>();
    String currentPage = "Dashboard";
    javax.swing.Timer focusTimer;

    // ====================== DATA (in-memory "database") ======================
    //====  schedule: block, code, subject, day, start, end, mode, room, professor ====
    List<String[]> schedule = new ArrayList<>();
    //==== faculty: name, rank, department, email, method, reply, office hours, linkedin, socials, employment type, weekly limit, faculty ID ====
    List<String[]> faculty = new ArrayList<>();
    //====  users: name, email, role, block/dept, status ====
    List<String[]> users = new ArrayList<>();
    // ==== announcements: title, category, audience, date, pinned, details ====
    List<String[]> announcements = new ArrayList<>();
    List<Task> tasks = new ArrayList<>();
    List<Report> reports = new ArrayList<>();
    List<String> activity = new ArrayList<>();
    List<String> coordination = new ArrayList<>();
    int reportCounter = 1;

    private Color COLOR_BLACK;
    private Color COLOR_TEXT_BLACK;


    static class Task {

        int taskId;
        String title, subject, priority;
        LocalDate due;
        boolean done;

        // For tasks without a database ID
        Task(String title, String subject, LocalDate due, String priority, boolean done) {
            this.taskId = -1;
            this.title = title;
            this.subject = subject;
            this.due = due;
            this.priority = priority;
            this.done = done;
        }

        // For tasks loaded from MySQL
        Task(int taskId, String title, String subject, LocalDate due, String priority, boolean done) {
            this.taskId = taskId;
            this.title = title;
            this.subject = subject;
            this.due = due;
            this.priority = priority;
            this.done = done;
        }
    }

    static class Report {
        int id;
        int userId;

        String type;
        String details;
        String by;
        String role;
        String status;
        String target;
        String date;
        String adminNote;
        String email;
        String block;
        int blockId;
    }


    // ====================== CONSTRUCTOR ======================
    public AcadKoSwing() {
        super("AcadKo - Academic Management System");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1150, 760);
        setMinimumSize(new Dimension(1000, 640));
        setLocationRelativeTo(null);

        loadData();

        cardLayout = new CardLayout();
        mainPanel = new JPanel(cardLayout);
        mainPanel.add(createLoginScreen(), "LOGIN");
        setContentPane(mainPanel);
        cardLayout.show(mainPanel, "LOGIN");
    }

    static final String[] REPLY_TIMES = {
        "Within an hour", "Within a few hours", "Same day", "Within 24 hours",
        "1-2 days", "3-5 days", "Within a week"
    };

    // Adds a block to MySQL once, so it appears in every Block dropdown.
    void ensureBlockExists(String name) {
        String sql = "INSERT INTO blocks (block_name) SELECT ? FROM DUAL "
        + "WHERE NOT EXISTS (SELECT 1 FROM blocks WHERE LOWER(TRIM(block_name)) = LOWER(TRIM(?)))";
        try (Connection conn = database.getConnection();
        PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setString(1, name);
            pst.setString(2, name);
            pst.executeUpdate();
        } catch (SQLException ex) {
            System.err.println("Unable to add block " + name + ": " + ex.getMessage());
        }
    }

    void loadData() {
        ensureBlockExists("DOMT");
        schedule.addAll(loadSchedules());

        faculty.addAll(loadFaculty());

        users.addAll(loadUsers());

        // Announcements and user records are loaded from MySQL when their pages are opened.
    }


    boolean addReport(String type, String details, String by,
    String role, String status, String target) {

        String sql = "INSERT INTO reports (user_id, subject, description, status) "
        + "SELECT user_Id, ?, ?, ? FROM users WHERE email = ?";

        try (Connection conn = database.getConnection();
        PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, type);
            stmt.setString(2, details);
            stmt.setString(3, status);
            stmt.setString(4, currentUserEmail);

            int inserted = stmt.executeUpdate();

            if (inserted == 0) {
                warn("Unable to identify your account. Please log in again.");
                return false;
            }

            logActivity("Report submitted: " + type);

            if (!isStudent()) {
                try (PreparedStatement admins = conn.prepareStatement(
                "SELECT user_Id FROM users WHERE UPPER(TRIM(role)) = 'ADMIN'");
                ResultSet ars = admins.executeQuery()) {
                    while (ars.next()) {
                        createProfileNotification(ars.getInt(1),
                        "New report from " + currentUserName,
                        type + ": " + (details.length() > 120 ? details.substring(0, 117) + "..." : details),
                        "Report", null);
                    }
                } catch (SQLException ignored) { }
            }
            loadReports();
            return true;

        } catch (SQLException e) {
            e.printStackTrace();
            warn("Failed to submit report.");
            return false;
        }
    }

    // ====================== 1. SIGN-IN SCREEN ======================
    private JPanel createLoginScreen() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(COLOR_BG);

        JPanel card = new JPanel(null);
        card.setBackground(COLOR_CARD);
        card.setPreferredSize(new Dimension(360, 450));
        card.setBorder(BorderFactory.createLineBorder(
        new Color(0xE0, 0xE0, 0xE0), 1
        ));

        JLabel lblIcon = new JLabel("\uD83C\uDF93", JLabel.CENTER);
        lblIcon.setFont(new Font("Serif", Font.PLAIN, 40));
        lblIcon.setForeground(COLOR_BLACK);
        lblIcon.setBounds(40, 28, 280, 44);
        card.add(lblIcon);

        JLabel lblLogo = new JLabel("AcadKo", JLabel.CENTER);
        lblLogo.setFont(new Font("SansSerif", Font.BOLD, 30));
        lblLogo.setForeground(COLOR_PRIMARY);
        lblLogo.setBounds(40, 76, 280, 38);
        card.add(lblLogo);

        JLabel lblSub = new JLabel("Academic Management System", JLabel.CENTER);
        lblSub.setFont(new Font("SansSerif", Font.PLAIN, 14));
        lblSub.setForeground(COLOR_TEXT_BLACK);
        lblSub.setBounds(40, 114, 280, 18);
        card.add(lblSub);

        JLabel lblUser = new JLabel("Email Address", JLabel.CENTER);
        lblUser.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblUser.setForeground(new Color(0x55, 0x55, 0x55));
        lblUser.setBounds(40, 155, 280, 18);
        card.add(lblUser);

        JTextField txtUser = new JTextField();
        txtUser.setBounds(40, 177, 280, 36);
        txtUser.setFont(new Font("SansSerif", Font.PLAIN, 14));
        txtUser.setHorizontalAlignment(JTextField.CENTER);
        txtUser.setBorder(BorderFactory.createLineBorder(new Color(0xCC, 0xCC, 0xCC), 1));
        card.add(txtUser);

        JLabel lblPass = new JLabel("Password", JLabel.CENTER);
        lblPass.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblPass.setForeground(new Color(0x55, 0x55, 0x55));
        lblPass.setBounds(40, 226, 280, 18);
        card.add(lblPass);

        JPasswordField txtPass = new JPasswordField();
        txtPass.setBounds(40, 248, 280, 36);
        txtPass.setFont(new Font("SansSerif", Font.PLAIN, 14));
        txtPass.setHorizontalAlignment(JPasswordField.CENTER);
        txtPass.setBorder(BorderFactory.createLineBorder(new Color(0xCC, 0xCC, 0xCC), 1));
        card.add(txtPass);

        JLabel lblError = new JLabel("Invalid email or password. Try again.", JLabel.CENTER);
        lblError.setFont(FONT_NORMAL);
        lblError.setForeground(Color.RED);
        lblError.setBounds(40, 292, 280, 18);
        lblError.setVisible(false);
        card.add(lblError);

        JButton btnSignIn = new JButton("Sign In");
        btnSignIn.setBackground(COLOR_PRIMARY);
        btnSignIn.setForeground(Color.WHITE);
        btnSignIn.setFont(new Font("SansSerif", Font.BOLD, 14));
        btnSignIn.setFocusPainted(false);
        btnSignIn.setBorderPainted(false);
        btnSignIn.setOpaque(true);
        btnSignIn.setBounds(40, 316, 280, 42);
        card.add(btnSignIn);



        btnSignIn.addActionListener(new ActionListener() {
            private int currentUserId;
            @Override
            public void actionPerformed(ActionEvent e) {

                String user = txtUser.getText().trim();
                String pass = new String(txtPass.getPassword());

                lblError.setVisible(false);

                String sql = "SELECT u.user_Id, u.name, u.email, u.role, "
                + "f.name AS faculty_name, "
                + "s.student_id, s.pup_email, s.block_id, b.block_name, s.phone "
                + "FROM users u "
                + "LEFT JOIN students s ON u.user_Id = s.user_id "
                + "LEFT JOIN blocks b ON s.block_id = b.block_id "
                + "LEFT JOIN faculty f ON u.user_Id = f.user_id "
                + "WHERE u.email = ? AND u.password = ? LIMIT 1";

                try (Connection conn = database.getConnection();
                PreparedStatement pst = conn.prepareStatement(sql)) {

                    pst.setString(1, user);
                    pst.setString(2, pass);

                    try (ResultSet rs = pst.executeQuery()) {

                        if (rs.next()) {

                            // Get user information from the database
                            AcadKoSwing.this.currentUserId = rs.getInt("user_Id");

                            currentUserName = rs.getString("name");
                            currentUserEmail = rs.getString("email");

                            currentUserRole = normalizeRole(rs.getString("role"));

                            currentStudentNo = rs.getString("student_id");

                            currentUserBlockId = rs.getInt("block_id");
                            if (rs.wasNull()) {
                                currentUserBlockId = 0;
                            }

                            currentUserBlock = rs.getString("block_name");

                            currentUserPhone = rs.getString("phone");

                            if (currentUserPhone == null) {
                                currentUserPhone = "";
                            }

                            // Handle accounts without student records
                            if (currentStudentNo == null) {
                                currentStudentNo = "";
                            }

                            if (currentUserBlock == null) {
                                currentUserBlock = "";
                            }

                            tasks.clear();
                            tasks.addAll(loadTasksFromDatabase());
                            loadReports();

                            profName = "";

                            if (currentUserRole.equals("PROFESSOR")) {
                                String facultyName = rs.getString("faculty_name");
                                profName = facultyName != null ? facultyName : currentUserName;
                            }

                            // Clear login fields
                            txtUser.setText("");
                            txtPass.setText("");

                            if (dashboardPanel != null) {
                                mainPanel.remove(dashboardPanel);
                            }

                            dashboardPanel = createDashboardWrapper();
                            mainPanel.add(dashboardPanel, "DASHBOARD");
                            cardLayout.show(mainPanel, "DASHBOARD");

                        } else {
                            lblError.setText("Invalid email or password.");
                            lblError.setVisible(true);
                        }
                    }

                } catch (SQLException ex) {
                    ex.printStackTrace();
                    lblError.setText("Unable to connect to the database.");
                    lblError.setVisible(true);
                }
            }
        });

        // Enter key sa pass
        txtPass.addActionListener(e -> btnSignIn.doClick());
        txtUser.addActionListener(e -> txtPass.requestFocusInWindow());

        // Add the login card to the main panel
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.anchor = GridBagConstraints.CENTER;
        gbc.fill = GridBagConstraints.NONE;   // keep the card at its own 360x450 size
        gbc.weightx = 0;
        gbc.weighty = 0;

        panel.add(card, gbc);

        return panel;
    }

    // ====================== 2. DASHBOARD  ======================
    String normalizeRole(String role) {
        if (role == null) return "";
        String value = role.trim().toUpperCase(java.util.Locale.ROOT)
        .replace('_', ' ').replace('-', ' ');
        value = value.replaceAll("\\s+", " ");
        if (value.equals("STUDENT REP") || value.equals("REPRESENTATIVE")
        || value.equals("STUDENT REPRESENTATIVE")) {
            return "STUDENT REPRESENTATIVE";
        }
        if (value.equals("STUDENT")) return "STUDENT";
        if (value.equals("PROF") || value.equals("FACULTY")) return "PROFESSOR";
        if (value.equals("ADMINISTRATOR")) return "ADMIN";
        return value;
    }

    boolean isStudent() {
        return normalizeRole(currentUserRole).equals("STUDENT");
    }

    boolean isRep() {
        return normalizeRole(currentUserRole).equals("STUDENT REPRESENTATIVE");
    }

    boolean isProf() {
        return normalizeRole(currentUserRole).equals("PROFESSOR");
    }

    boolean isAdmin() {
        return normalizeRole(currentUserRole).equals("ADMIN");
    }

    String[] navItemsForRole() {
        if (isStudent()) {
            return new String[]{"Dashboard", "Schedule", "Study Planner", "Faculty Finder", "Profile", "Report Issue"};
        }
        if (isRep()) {
            return new String[]{"Dashboard", "Schedule", "Study Planner", "Faculty Finder", "Messages", "Profile", "Report Issue"};
        }
        if (isProf()) {
            return new String[]{"Dashboard", "Schedule", "Student Representative Finder", "Messages", "My Faculty Profile", "Report Issue"};
        }
        if (isAdmin()) {
            return new String[]{"Dashboard", "Manage", "Profile"};
        }
        return new String[]{"Dashboard", "Profile"};
    }

    String[] navBarItems() {
        String[] pages = navItemsForRole();
        String[] all = Arrays.copyOf(pages, pages.length + 1);
        all[pages.length] = "Logout";
        return all;
    }

    void doLogout() {
        if (focusTimer != null) {
            focusTimer.stop();
        }
        int c = JOptionPane.showConfirmDialog(this, "Log out of AcadKo?", "Log out", JOptionPane.YES_NO_OPTION);
        if (c == JOptionPane.YES_OPTION) {
            currentUserId = 0;
            currentUserName = "";
            currentUserRole = "";
            currentUserEmail = "";
            currentUserBlock = "";
            currentUserBlockId = 0;
            currentUserPhone = "";
            currentStudentNo = "";
            profName = "";
            currentPage = "Dashboard";
            cardLayout.show(mainPanel, "LOGIN");
        }
    }

    private JPanel createDashboardWrapper() {
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(COLOR_BG);

        // === top bar ===
        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(COLOR_PRIMARY);
        top.setBorder(new EmptyBorder(8, 16, 8, 16));
        JLabel logo = new JLabel("\uD83C\uDF93  AcadKo");
        logo.setForeground(Color.WHITE);
        logo.setFont(new Font("SansSerif", Font.BOLD, 18));
        top.add(logo, BorderLayout.WEST);


        // User name and role only — no profile avatar
        JPanel right = new JPanel(new BorderLayout());
        right.setOpaque(false);

        JPanel nameCol = new JPanel(new GridLayout(2, 1));
        nameCol.setOpaque(false);
        nameCol.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        nameCol.setToolTipText("View Profile");

        nameCol.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                showPage(isProf() ? "My Faculty Profile" : "Profile");
            }
        });

        headerName = new JLabel("", JLabel.LEFT);
        headerName.setForeground(Color.WHITE);
        headerName.setFont(FONT_BOLD);

        headerRole = new JLabel("", JLabel.LEFT);
        headerRole.setForeground(new Color(0xF1, 0xCF, 0xD5));
        headerRole.setFont(FONT_SMALL);

        nameCol.add(headerName);
        nameCol.add(headerRole);

        right.add(nameCol, BorderLayout.CENTER);

        updateHeader();
        top.add(right, BorderLayout.EAST);


        contentHolder = new JPanel(new BorderLayout());
        contentHolder.setBackground(COLOR_BG);

        navBar = new JPanel(new GridLayout(1, 0, 4, 0));
        navBar.setBackground(Color.WHITE);
        navBar.setBorder(new CompoundBorder(new MatteBorder(1, 0, 0, 0, COLOR_LINE), new EmptyBorder(6, 8, 6, 8)));
        navButtons.clear();
        for (String item : navBarItems()) {
            JButton b = new JButton(item);
            b.setFont(FONT_BOLD);
            b.setFocusPainted(false);
            b.setBorderPainted(false);
            b.setOpaque(true);
            b.setMargin(new Insets(10, 2, 10, 2));
            if (item.equals("Logout")) {
                b.addActionListener(e -> doLogout());
            } else {
                b.addActionListener(e -> showPage(item));
            }
            navButtons.add(b);
            navBar.add(b);
        }

        wrap.add(top, BorderLayout.NORTH);
        wrap.add(contentHolder, BorderLayout.CENTER);
        wrap.add(navBar, BorderLayout.SOUTH);

        showPage("Dashboard");
        return wrap;
    }

    void navigate(String name) {
        showPage(name);
    }


    void showPage(String name) {
        if (focusTimer != null) {
            focusTimer.stop();
        }

        currentPage = name;
        contentHolder.removeAll();

        // Refresh the source records before building dashboards so workload figures
        // always reflect the latest schedules and faculty limits saved in MySQL.
        if ("Dashboard".equals(name)) {
            faculty.clear();
            faculty.addAll(loadFaculty());
            schedule.clear();
            schedule.addAll(loadSchedules());
        }

        // Refresh MySQL tasks and check due-date reminders when the Study Planner is opened.
        if ("Study Planner".equals(name) && currentUserId > 0) {
            tasks.clear();
            tasks.addAll(loadTasksFromDatabase());
            createStudyPlannerDueReminders();
        }

        JComponent page = buildPage(name);

        if (page.getClientProperty("noscroll") != null) {
            contentHolder.add(page, BorderLayout.CENTER);
        } else {
            JScrollPane sp = new JScrollPane(page);
            sp.setBorder(null);
            sp.getVerticalScrollBar().setUnitIncrement(16);
            sp.getViewport().setBackground(COLOR_BG);
            contentHolder.add(sp, BorderLayout.CENTER);
        }

        String navName = name;

        if (isAdmin() && (name.equals("Schedules") || name.equals("Faculty")
        || name.equals("Users") || name.equals("Announcements")
        || name.equals("Reports"))) {
            navName = "Manage";
        }

        for (JButton b : navButtons) {
            boolean active = b.getText().equals(navName);
            b.setBackground(active ? COLOR_PRIMARY : Color.WHITE);
            b.setForeground(active ? Color.WHITE : COLOR_PRIMARY);
        }

        contentHolder.revalidate();
        contentHolder.repaint();
    }


    JComponent buildPage(String name) {
        switch (name) {
        case "Dashboard":
            return homePage();
        case "Schedule":
            return schedulePage();
        case "Study Planner":
            return plannerPage();
        case "Faculty Finder":
            return finderPage();
        case "Announcements":
            if (isAdmin()) {
                manageTab = 3;
                return managePage();
            }
            return announcementsPage();
        case "Profile":
        case "My Faculty Profile":
            return profilePage();
        case "Messages":
            return messagesPage();
        case "Report Issue":
            return reportFormPage();
        case "Student Requests":
            return reportsReviewPage(false);
        case "Student Representative Finder":
            return studentRepFinderPage();
        case "Manage":
            return managePage();
        case "Schedules":
            manageTab = 0;
            return managePage();
        case "Faculty":
            manageTab = 1;
            return managePage();
        case "Users":
            manageTab = 2;
            return managePage();
        case "Reports":
            manageTab = 4;
            return managePage();
        default:
            return homePage();
        }
    }

    // ====================== ADMIN & MANAGE ======================
    int manageTab = 0;

    JComponent bodyOf(JComponent page) {
        Component c = ((BorderLayout) page.getLayout()).getLayoutComponent(BorderLayout.CENTER);
        return (JComponent) c;
    }

    JComponent managePage() {
        String[] titles = {"Schedule Management", "Faculty Management", "User Management", "Announcements", "Report Management"};
        List<java.util.function.Supplier<JComponent>> makers = new ArrayList<>();
        makers.add(() -> bodyOf(scheduleMgmtPage()));
        makers.add(() -> bodyOf(facultyMgmtPage()));
        makers.add(() -> bodyOf(userMgmtPage()));
        makers.add(() -> bodyOf(announcementMgmtPage()));
        makers.add(() -> bodyOf(reportsReviewPage(true)));

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(FONT_BOLD);
        for (String t : titles) {
            tabs.addTab(t, new JPanel());
        }
        boolean[] building = {false};
        Runnable load = () -> {
            int i = tabs.getSelectedIndex();
            if (i < 0 || building[0]) {
                return;
            }
            building[0] = true;
            manageTab = i;
            JPanel holder = new JPanel(new BorderLayout());
            holder.setBorder(new EmptyBorder(5, 6, 5, 6));
            holder.setBackground(Color.WHITE);
            holder.add(makers.get(i).get(), BorderLayout.CENTER);
            tabs.setComponentAt(i, holder);
            building[0] = false;
        };
        tabs.addChangeListener(e -> load.run());
        tabs.setSelectedIndex(Math.max(0, Math.min(manageTab, titles.length - 1)));
        load.run();

        JPanel page = pageWrap("Manage", "Admin tools for the whole university", tabs);
        page.setBorder(new EmptyBorder(10, 14, 6, 14));
        page.putClientProperty("noscroll", Boolean.TRUE);
        return page;
    }

    // ====================== UI HELPERS ======================
    JPanel vbox() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        return p;
    }

    JPanel north(JComponent c) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(c, BorderLayout.NORTH);
        return p;
    }

    void addRow(JPanel body, JComponent row) {
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        body.add(row);
        body.add(Box.createVerticalStrut(12));
    }

    JLabel lbl(String text, Font f, Color c) {
        JLabel l = new JLabel(text);
        l.setFont(f);
        l.setForeground(c);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    JLabel badge(String text, Color bg, Color fg) {
        JLabel l = new JLabel(" " + text + " ");
        l.setOpaque(true);
        l.setBackground(bg);
        l.setForeground(fg);
        l.setFont(new Font("SansSerif", Font.BOLD, 10));
        l.setBorder(new EmptyBorder(2, 4, 2, 4));
        return l;
    }

    JLabel dueBadge(Task t) {
        if (t.done) {
            return badge("Done", COLOR_GREEN_BG, COLOR_GREEN);
        }
        long d = ChronoUnit.DAYS.between(LocalDate.now(), t.due);
        if (d < 0) {
            return badge("Overdue", COLOR_RED_BG, COLOR_PRIMARY);
        }
        if (d == 0) {
            return badge("Due today", COLOR_YELLOW_BG, COLOR_YELLOW);
        }
        String s = "Due in " + d + (d == 1 ? " day" : " days");
        return d <= 3 ? badge(s, COLOR_YELLOW_BG, COLOR_YELLOW) : badge(s, new Color(0xEE, 0xE9, 0xE9), COLOR_TEXT_MUTED);
    }

    JButton btn(String text, boolean primary) {
        JButton b = new JButton(text);
        b.setFont(FONT_NORMAL);
        b.setFocusPainted(false);
        b.setOpaque(true);
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        if (primary) {
            b.setBackground(COLOR_PRIMARY);
            b.setForeground(Color.WHITE);
            b.setBorderPainted(false);
        } else {
            b.setBackground(Color.WHITE);
            b.setForeground(COLOR_TEXT);
            b.setBorder(new CompoundBorder(new LineBorder(COLOR_LINE, 1, true), new EmptyBorder(5, 12, 5, 12)));
        }
        return b;
    }

    JPanel card() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(COLOR_CARD);
        p.setBorder(new CompoundBorder(new LineBorder(COLOR_LINE, 1, true), new EmptyBorder(14, 16, 14, 16)));
        return p;
    }

    JPanel cardWithTitle(String title) {
        JPanel c = card();
        JLabel t = lbl(title, new Font("SansSerif", Font.BOLD, 14), COLOR_TEXT);
        c.add(t);
        c.add(Box.createVerticalStrut(8));
        return c;
    }

    JPanel cardWithTitleLink(String title, String linkText, String target) {
        JPanel c = card();
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.setAlignmentX(Component.LEFT_ALIGNMENT);
        head.add(lbl(title, new Font("SansSerif", Font.BOLD, 14), COLOR_TEXT), BorderLayout.WEST);
        JButton link = new JButton("<html><u>" + linkText + "</u></html>");
        link.setBorderPainted(false);
        link.setContentAreaFilled(false);
        link.setFocusPainted(false);
        link.setForeground(COLOR_PRIMARY);
        link.setFont(FONT_SMALL);
        link.addActionListener(e -> navigate(target));
        head.add(link, BorderLayout.EAST);
        head.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        c.add(head);
        c.add(Box.createVerticalStrut(6));
        return c;
    }

    JPanel pageWrap(String title, String subtitle, JComponent body) {
        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setBackground(COLOR_BG);
        p.setBorder(new EmptyBorder(16, 22, 12, 22));
        JPanel head = vbox();
        head.add(lbl(title, FONT_TITLE, COLOR_TEXT));
        if (subtitle != null) {
            head.add(lbl(subtitle, FONT_NORMAL, COLOR_TEXT_MUTED));
        }
        p.add(head, BorderLayout.NORTH);
        p.add(body, BorderLayout.CENTER);
        return p;
    }


    JPanel row2(JComponent left, JComponent right) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.weighty = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTH;

        gbc.gridx = 0;
        gbc.weightx = 0.40;
        gbc.insets = new Insets(0, 0, 0, 6);
        p.add(weightedCell(left), gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.60;
        gbc.insets = new Insets(0, 6, 0, 0);
        p.add(weightedCell(right), gbc);

        return p;
    }

    // Ignores the child's preferred width so the 40/60 weights decide the width.
    JComponent weightedCell(JComponent c) {
        JPanel w = new JPanel(new BorderLayout()) {
            @Override public Dimension getPreferredSize() {
                return new Dimension(0, super.getPreferredSize().height);
            }
            @Override public Dimension getMinimumSize() {
                return new Dimension(0, super.getMinimumSize().height);
            }
        };
        w.setOpaque(false);
        w.add(c, BorderLayout.CENTER);
        return w;
    }


    void styleTable(JTable t) {

        t.setRowHeight(36);
        t.setFont(FONT_NORMAL);
        t.setForeground(COLOR_TEXT);
        t.setBackground(Color.WHITE);

        // TABLE GRID
        t.setShowGrid(true);
        t.setShowHorizontalLines(true);
        t.setShowVerticalLines(true);
        t.setGridColor(new Color(0xD8, 0xD3, 0xD3));
        t.setIntercellSpacing(new Dimension(0, 0));

        // ROW SELECTION
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setSelectionBackground(new Color(0xF3, 0xD9, 0xDE));
        t.setSelectionForeground(COLOR_TEXT);

        // CELL SEPARATORS
        DefaultTableCellRenderer cellRenderer =
        new DefaultTableCellRenderer() {

            @Override
            public Component getTableCellRendererComponent(
            JTable table,
            Object value,
            boolean selected,
            boolean focused,
            int row,
            int column) {

                Component c = super.getTableCellRendererComponent(
                table, value, selected, focused, row, column
                );

                if (selected) {
                    c.setBackground(new Color(0xF3, 0xD9, 0xDE));
                    c.setForeground(COLOR_TEXT);
                } else {
                    c.setBackground(row % 2 == 0
                    ? Color.WHITE
                    : new Color(0xFA, 0xF8, 0xF8));

                    c.setForeground(COLOR_TEXT);
                }

                setBorder(new CompoundBorder(
                new MatteBorder(
                0, 0, 1, 1,
                new Color(0xD8, 0xD3, 0xD3)
                ),
                new EmptyBorder(5, 10, 5, 10)
                ));

                return c;
            }
        };

        for (int i = 0; i < t.getColumnCount(); i++) {
            t.getColumnModel().getColumn(i)
            .setCellRenderer(cellRenderer);
        }

        // TABLE HEADER
        JTableHeader header = t.getTableHeader();

        header.setFont(FONT_BOLD);
        header.setBackground(new Color(0xF4, 0xEE, 0xEE));
        header.setForeground(COLOR_TEXT);
        header.setPreferredSize(new Dimension(0, 40));
        header.setReorderingAllowed(false);

        header.setBorder(new MatteBorder(
        0, 0, 2, 0, COLOR_PRIMARY
        ));
    }



    // ====================== UNIFIED DIALOGS ======================

    static final int DLG_WARNING = 0;
    static final int DLG_ERROR = 1;
    static final int DLG_SUCCESS = 2;
    static final int DLG_CONFIRM = 3;

    void warn(String msg) {
        showDialog(DLG_WARNING, null, msg, false);
    }

    void info(String msg) {
        showDialog(DLG_SUCCESS, null, msg, false);
    }

    void error(String msg) {
        showDialog(DLG_ERROR, null, msg, false);
    }

    boolean confirm(String heading, String msg) {
        return showDialog(DLG_CONFIRM, heading, msg, true);
    }

    boolean showDialog(int kind, String heading, String msg, boolean yesNo) {
        // Convert escaped newline characters into real line breaks.
        msg = (msg == null ? "" : msg).replace("\\n", "\n").trim();

        // Separate the main message from the suggested alternative (warnings only).
        String suggestion = null;
        String suggestionTitle = "Suggested alternative";
        StringBuilder main = new StringBuilder();

        for (String line : msg.split("\n", -1)) {
            String t = line.trim();

            if (kind == DLG_WARNING && t.startsWith("Suggested alternative:")) {
                suggestion = t.substring("Suggested alternative:".length()).trim();
            } else if (kind == DLG_WARNING && t.startsWith("No free alternative")) {
                suggestion = t;
                suggestionTitle = "Availability note";
            } else if (main.length() > 0 || !t.isEmpty()) {
                main.append(t).append("\n");
            }
        }

        String text = main.toString().trim();

        // Default headings per dialog type.
        if (heading == null) {
            switch (kind) {
            case DLG_ERROR:   heading = "Something Went Wrong"; break;
            case DLG_SUCCESS: heading = "Success"; break;
            case DLG_CONFIRM: heading = "Please Confirm"; break;
            default:          heading = "Please Check"; break;
            }
        }

        // Schedule conflicts get their own heading.
        if (kind == DLG_WARNING && text.startsWith("Conflict:")) {
            heading = "Schedule Conflict";
            text = text.substring("Conflict:".length()).trim();
            if (!text.isEmpty()) {
                text = Character.toUpperCase(text.charAt(0)) + text.substring(1);
            }
        }

        // Colors per dialog type.
        Color headerColor = kind == DLG_SUCCESS ? COLOR_GREEN : COLOR_PRIMARY;
        Color iconBg = kind == DLG_SUCCESS ? COLOR_GREEN_BG
        : kind == DLG_ERROR ? COLOR_RED_BG
        : kind == DLG_CONFIRM ? COLOR_BLUE_BG : COLOR_YELLOW_BG;
        Color iconFg = kind == DLG_SUCCESS ? COLOR_GREEN
        : kind == DLG_ERROR ? COLOR_PRIMARY
        : kind == DLG_CONFIRM ? COLOR_BLUE : COLOR_YELLOW;

        // ---------- Dialog ----------
        JDialog dlg = new JDialog(this, "AcadKo", true);
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Color.WHITE);

        // Header bar
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(headerColor);
        header.setBorder(new EmptyBorder(12, 22, 12, 22));
        JLabel headingLabel = new JLabel(heading);
        headingLabel.setForeground(Color.WHITE);
        headingLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        header.add(headingLabel, BorderLayout.WEST);
        root.add(header, BorderLayout.NORTH);

        // Icon
        JComponent icon = new JComponent() {
            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(iconBg);
                g.fillOval(0, 0, 38, 38);
                g.setColor(iconFg);
                g.setStroke(new BasicStroke(2f));
                g.drawOval(1, 1, 36, 36);
                g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

                switch (kind) {
                case DLG_SUCCESS:   // check mark
                    g.drawLine(11, 20, 17, 26);
                    g.drawLine(17, 26, 28, 13);
                    break;
                case DLG_ERROR:     // X
                    g.drawLine(13, 13, 25, 25);
                    g.drawLine(25, 13, 13, 25);
                    break;
                default:            // "!" for warning, "?" for confirm
                    String s = kind == DLG_CONFIRM ? "?" : "!";
                    g.setFont(new Font("SansSerif", Font.BOLD, 22));
                    FontMetrics fm = g.getFontMetrics();
                    g.drawString(s, (38 - fm.stringWidth(s)) / 2, 27);
                }
                g.dispose();
            }
        };
        icon.setPreferredSize(new Dimension(38, 38));
        JPanel iconWrap = new JPanel(new BorderLayout());
        iconWrap.setOpaque(false);
        iconWrap.add(icon, BorderLayout.NORTH);

        // Message text
        JPanel textCol = new JPanel();
        textCol.setLayout(new BoxLayout(textCol, BoxLayout.Y_AXIS));
        textCol.setOpaque(false);

        JLabel messageLabel = new JLabel(
        "<html><div style='width:340px'>" + esc(text).replace("\n", "<br>") + "</div></html>");
        messageLabel.setFont(FONT_NORMAL);
        messageLabel.setForeground(COLOR_TEXT);
        messageLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        textCol.add(messageLabel);

        // Suggestion box (schedule conflicts only)
        if (suggestion != null) {
            textCol.add(Box.createVerticalStrut(14));

            JPanel box = new JPanel();
            box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
            box.setBackground(new Color(0xFC, 0xF5, 0xF6));
            box.setAlignmentX(Component.LEFT_ALIGNMENT);
            box.setBorder(new CompoundBorder(
            new MatteBorder(0, 3, 0, 0, COLOR_PRIMARY),
            new EmptyBorder(9, 12, 9, 12)));

            JLabel cap = new JLabel(suggestionTitle.toUpperCase());
            cap.setFont(new Font("SansSerif", Font.BOLD, 10));
            cap.setForeground(COLOR_TEXT_MUTED);
            cap.setAlignmentX(Component.LEFT_ALIGNMENT);

            JLabel sug = new JLabel(
            "<html><div style='width:310px'>" + esc(suggestion) + "</div></html>");
            sug.setFont(FONT_BOLD);
            sug.setForeground(COLOR_PRIMARY);
            sug.setAlignmentX(Component.LEFT_ALIGNMENT);

            box.add(cap);
            box.add(Box.createVerticalStrut(3));
            box.add(sug);
            textCol.add(box);
        }

        JPanel body = new JPanel(new BorderLayout(16, 0));
        body.setBackground(Color.WHITE);
        body.setBorder(new EmptyBorder(22, 24, 10, 24));
        body.add(iconWrap, BorderLayout.WEST);
        body.add(textCol, BorderLayout.CENTER);
        root.add(body, BorderLayout.CENTER);

        // Footer buttons
        boolean[] result = {false};

        JButton ok = btn(yesNo ? "Yes" : "OK", true);
        ok.setFont(FONT_BOLD);
        ok.setPreferredSize(new Dimension(92, 34));
        ok.addActionListener(e -> {
            result[0] = true;
            dlg.dispose();
        });

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setBackground(Color.WHITE);
        footer.setBorder(new EmptyBorder(6, 24, 18, 24));

        if (yesNo) {
            JButton no = btn("No", false);
            no.setFont(FONT_BOLD);
            no.setPreferredSize(new Dimension(92, 34));
            no.addActionListener(e -> dlg.dispose());
            footer.add(no);
        }
        footer.add(ok);
        root.add(footer, BorderLayout.SOUTH);

        dlg.setContentPane(root);
        dlg.getRootPane().setDefaultButton(ok);
        dlg.getRootPane().registerKeyboardAction(
        e -> dlg.dispose(),
        KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
        JComponent.WHEN_IN_FOCUSED_WINDOW);

        dlg.pack();
        dlg.setResizable(false);
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);

        return result[0];
    }


    double toHours(String t) {
        // "8:00 AM" -> 8.0, "1:30 PM" -> 13.5
        try {
            String[] sp = t.trim().split("[: ]");
            int h = Integer.parseInt(sp[0]);
            int m = Integer.parseInt(sp[1]);
            boolean pm = sp[2].equalsIgnoreCase("PM");
            if (h == 12) {
                h = 0;
            }
            if (pm) {
                h += 12;
            }
            return h + m / 60.0;
        } catch (Exception ex) {
            return -1;
        }
    }

    int dayIndex(String d) {
        for (int i = 0; i < DAYS.length; i++) {
            if (DAYS[i].equalsIgnoreCase(d)) {
                return i;
            }
        }
        return -1;
    }

    String timeRange(String[] c) {
        return c[4] + " - " + c[5];
    }

    String modeLabel(String[] c) {
        return c[6].equals("Online") ? "Online" : "FTF";
    }

    List<String[]> myClasses() {
        List<String[]> out = new ArrayList<>();

        String sql =
        "SELECT b.block_name, " +
        "sub.subject_code, " +
        "sub.subject_name, " +
        "LEFT(s.day, 3) AS day, " +
        "TIME_FORMAT(s.start_time, '%l:%i %p') AS start_time, " +
        "TIME_FORMAT(s.end_time, '%l:%i %p') AS end_time, " +
        "s.mode, " +
        "COALESCE(s.room, 'TBA') AS room, " +
        "f.name AS professor " +
        "FROM schedules s " +
        "INNER JOIN subjects sub ON s.subject_Id = sub.subject_Id " +
        "INNER JOIN faculty f ON s.faculty_Id = f.faculty_id " +
        "INNER JOIN blocks b ON s.block_id = b.block_id ";

        if (isProf()) {
            sql += "WHERE (f.user_id = ? OR f.email = ?) ";
        } else if (!isAdmin()) {
            sql += "WHERE s.block_id = ? ";
        }

        sql +=
        "ORDER BY FIELD(s.day, 'Monday', 'Tuesday', 'Wednesday', " +
        "'Thursday', 'Friday', 'Saturday'), s.start_time";

        try (Connection conn = database.getConnection();
        PreparedStatement pst = conn.prepareStatement(sql)) {

            if (isProf()) {
                pst.setInt(1, currentUserId);
                pst.setString(2, currentUserEmail);
            } else if (!isAdmin()) {
                pst.setInt(1, currentUserBlockId);
            }

            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    String[] c = {
                        rs.getString("block_name"),
                        rs.getString("subject_code"),
                        rs.getString("subject_name"),
                        rs.getString("day"),
                        rs.getString("start_time"),
                        rs.getString("end_time"),
                        rs.getString("mode"),
                        rs.getString("room"),
                        rs.getString("professor")
                    };

                    out.add(c);
                }
            }

            out.sort((a, b) -> {
                int d = Integer.compare(dayIndex(a[3]), dayIndex(b[3]));
                return d != 0
                ? d
                : Double.compare(toHours(a[4]), toHours(b[4]));
            });

        } catch (SQLException ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(
            this,
            "Unable to load schedule from the database.\n" + ex.getMessage(),
            "Schedule Error",
            JOptionPane.ERROR_MESSAGE
            );
        }

        return out;
    }
    // Saves a notification for one specific user. All notification displays stay in Profile.
    boolean createProfileNotification(int recipientId, String title, String message, String type, Integer relatedId) {
        if (recipientId <= 0) return false;
        String sql = "INSERT INTO notifications (user_id, title, message, notification_type, related_id) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = database.getConnection(); PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setInt(1, recipientId);
            pst.setString(2, title);
            pst.setString(3, message);
            pst.setString(4, type);
            if (relatedId == null) pst.setNull(5, java.sql.Types.INTEGER); else pst.setInt(5, relatedId);
            pst.executeUpdate();
            return true;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }

    // Create a once-per-day reminder when the user opens Dashboard and has a class within 60 minutes.
    void createUpcomingClassNotification(String[] next, long minutesUntil) {
        if (currentUserId <= 0 || next == null || minutesUntil < 0 || minutesUntil > 60) return;
        String title = "Next class: " + next[2];
        String message = next[3] + " at " + next[4] + " · " + next[7] + " (" + modeLabel(next) + ")";
        String existsSql = "SELECT notification_id FROM notifications WHERE user_id = ? AND notification_type = 'Next Class' AND title = ? AND created_at >= CURDATE() LIMIT 1";
        try (Connection conn = database.getConnection(); PreparedStatement check = conn.prepareStatement(existsSql)) {
            check.setInt(1, currentUserId);
            check.setString(2, title);
            try (ResultSet rs = check.executeQuery()) {
                if (rs.next()) return;
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            return;
        }
        createProfileNotification(currentUserId, title, "Starts in about " + minutesUntil + " minutes. " + message, "Next Class", null);
    }

    String[] nextClass(List<String[]> mine, long[] minutesOut) {
        LocalDateTime now = LocalDateTime.now();
        String[] best = null;
        long bestMin = Long.MAX_VALUE;

        for (String[] c : mine) {
            int di = dayIndex(c[3]);

            if (di < 0) {
                continue;
            }

            LocalDate d = now.toLocalDate()
            .with(TemporalAdjusters.nextOrSame(DayOfWeek.of(di + 1)));

            int mins = (int) (toHours(c[4]) * 60);

            LocalDateTime t = d.atTime(mins / 60, mins % 60);

            if (t.isBefore(now)) {
                t = t.plusWeeks(1);
            }

            long diff = Duration.between(now, t).toMinutes();

            if (diff < bestMin) {
                bestMin = diff;
                best = c;
            }
        }

        minutesOut[0] = best == null ? 0 : Math.max(0, bestMin);
        return best;
    }
    String inText(long minutes) {
        if (minutes < 60) {
            return "In " + minutes + " min";
        }
        if (minutes < 1440) {
            return "In " + (minutes / 60) + " hr";
        }

        long d = minutes / 1440;
        return "In " + d + (d == 1 ? " day" : " days");
    }

    //profile header
    String roleLabel() {
        if (isRep()) return "Student Representative";
        if (isStudent()) return "Student";
        if (isProf()) return "Professor";
        if (isAdmin()) return "Administrator";
        return currentUserRole;
    }

    String formatDisplayName(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) {
            return "";
        }

        String name = fullName.trim().replaceAll("\\s+", " ");

        // Convert SURNAME, FIRST NAME MIDDLE NAME
        // into FIRST NAME MIDDLE NAME SURNAME
        if (name.contains(",")) {
            String[] parts = name.split(",", 2);

            String lastName = parts[0].trim();
            String firstAndMiddle = parts[1].trim();

            name = firstAndMiddle + " " + lastName;
        }

        // Convert uppercase database names into proper capitalization.
        String[] words = name.toLowerCase(Locale.ROOT).split("\\s+");

        StringBuilder formatted = new StringBuilder();

        for (String word : words) {
            if (formatted.length() > 0) {
                formatted.append(" ");
            }

            String[] hyphenParts = word.split("-");
            for (int i = 0; i < hyphenParts.length; i++) {
                if (i > 0) formatted.append("-");

                String part = hyphenParts[i];

                if (part.matches("[ivxlcdm]+") || part.matches("\\d+")) {
                    formatted.append(part.toUpperCase(Locale.ROOT));
                } else if (!part.isEmpty()) {
                    formatted.append(
                    part.substring(0, 1).toUpperCase(Locale.ROOT)
                    );
                    formatted.append(part.substring(1));
                }
            }
        }

        return formatted.toString();
    }

    void updateHeader() {
        if (headerName != null && headerRole != null) {
            headerName.setText(formatDisplayName(currentUserName));
            headerRole.setText(roleLabel());
        }
    }


    // ====================== VISIBLE ANNOUNCEMENTS ======================

    List<String[]> visibleAnnouncements() {
        return loadAnnouncements();
    }


    void ensureActivityTable() {
        String sql = "CREATE TABLE IF NOT EXISTS acadko_activity_log ("
        + "activity_id INT AUTO_INCREMENT PRIMARY KEY, "
        + "actor_name VARCHAR(150) NOT NULL, "
        + "action_text VARCHAR(500) NOT NULL, "
        + "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP"
        + ")";
        try (Connection conn = database.getConnection();
        Statement stmt = conn.createStatement()) {
            stmt.executeUpdate(sql);
        } catch (SQLException ex) {
            System.err.println("Unable to prepare activity log table: " + ex.getMessage());
        }
    }

    void loadRecentActivity() {
        ensureActivityTable();
        activity.clear();
        String sql = "SELECT actor_name, action_text, created_at "
        + "FROM acadko_activity_log ORDER BY activity_id DESC LIMIT 20";
        try (Connection conn = database.getConnection();
        PreparedStatement stmt = conn.prepareStatement(sql);
        ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                java.sql.Timestamp timestamp = rs.getTimestamp("created_at");
                String when = timestamp == null ? "" :
                timestamp.toLocalDateTime().format(
                DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a"));
                activity.add(rs.getString("action_text") + " | "
                + rs.getString("actor_name") + " | " + when);
            }
        } catch (SQLException ex) {
            System.err.println("Unable to load recent activity: " + ex.getMessage());
        }
    }

    void logActivity(String actionText) {
        String actor = currentUserName == null || currentUserName.trim().isEmpty()
        ? "Unknown admin" : currentUserName.trim();
        ensureActivityTable();
        String sql = "INSERT INTO acadko_activity_log (actor_name, action_text) VALUES (?, ?)";
        try (Connection conn = database.getConnection();
        PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, actor);
            stmt.setString(2, actionText);
            stmt.executeUpdate();
            activity.add(0, actionText + " | " + actor + " | "
            + LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a")));
            while (activity.size() > 20) activity.remove(activity.size() - 1);
        } catch (SQLException ex) {
            ex.printStackTrace();
            // Keep local feedback even if the activity log table cannot be written.
            activity.add(0, actionText + " | " + actor + " | not saved to activity history");
        }
    }

    String scheduleActivityDetails(String action, String[] row) {
        if (row == null || row.length < 9) return action + " schedule";
        return action + ": " + row[2] + " (" + row[1] + ") | "
        + row[0] + " | " + row[3] + " " + row[4] + "-" + row[5]
        + " | " + row[8];
    }

    // ====================== HOME ======================
    JComponent homePage() {
        JPanel body = vbox();
        String title, sub;
        String term = "1st Semester, AY 2026\u20132027";
        String fullName = formatDisplayName(currentUserName);
        if (fullName.isEmpty()) {
            fullName = "User";
        }
        title = "Welcome, " + fullName + "!";

        if (isAdmin()) {
            sub = term + " \u00B7 " + LocalDate.now().format(DATE_FMT);
            adminHome(body);
        } else if (isProf()) {
            sub = "Information Technology \u00B7 " + term;
            profHome(body);
        } else {
            sub = currentUserBlock + " \u00B7 " + term;
            studentHome(body);
        }
        return pageWrap(title, sub, north(body));
    }

    void studentHome(JPanel body) {
        List<String[]> mine = myClasses();
        long[] mins = new long[1];
        String[] next = nextClass(mine, mins);
        createUpcomingClassNotification(next, mins[0]);

        //====  Next class ====
        JPanel c1 = cardWithTitle("Next class");
        if (next != null) {
            c1.add(badge(inText(mins[0]), COLOR_RED_BG, COLOR_PRIMARY));
            c1.add(Box.createVerticalStrut(6));
            c1.add(lbl(next[2], FONT_BOLD, COLOR_TEXT));
            c1.add(lbl(next[3] + " \u00B7 " + next[4], FONT_NORMAL, COLOR_TEXT_MUTED));
            c1.add(lbl(modeLabel(next) + " \u00B7 " + next[7], FONT_SMALL, COLOR_TEXT_MUTED));
        } else {
            c1.add(lbl("No classes", FONT_NORMAL, COLOR_TEXT_MUTED));
        }

        // ==== This week =====
        int ftf = 0, online = 0;
        for (String[] c : mine) {
            if (c[6].equals("Online")) {
                online++;
            } else {
                ftf++;
            }
        }
        JPanel c2 = cardWithTitle("This week");
        c2.add(lbl(String.valueOf(mine.size()), new Font("SansSerif", Font.BOLD, 36), COLOR_TEXT));
        c2.add(lbl("classes \u00B7 " + ftf + " FTF, " + online + " online", FONT_NORMAL, COLOR_TEXT_MUTED));

        // ==== Due soon ====
        JPanel c3 = cardWithTitleLink("Due soon", "Planner", "Study Planner");
        List<Task> open = new ArrayList<>();
        for (Task t : tasks) {
            if (!t.done) {
                open.add(t);
            }
        }
        open.sort(Comparator.comparing(t -> t.due));
        for (int i = 0; i < Math.min(3, open.size()); i++) {
            JPanel r = new JPanel(new BorderLayout(8, 0));
            r.setOpaque(false);
            r.setAlignmentX(Component.LEFT_ALIGNMENT);
            r.add(lbl(open.get(i).title, FONT_NORMAL, COLOR_TEXT), BorderLayout.CENTER);
            r.add(dueBadge(open.get(i)), BorderLayout.EAST);
            r.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
            c3.add(r);
            c3.add(Box.createVerticalStrut(4));
        }
        if (open.isEmpty()) {
            c3.add(lbl("All tasks done. Nice!", FONT_NORMAL, COLOR_GREEN));
        }

        JPanel r1 = new JPanel(new GridLayout(1, 3, 12, 0));
        r1.setOpaque(false);
        r1.add(c1);
        r1.add(c2);
        r1.add(c3);
        addRow(body, r1);

        addRow(body, announcementsCard());

        if (isRep()) {
            addRow(body, repToolsCard());
        }
    }

    JPanel announcementsCard() {
        JPanel c = cardWithTitle("Announcements");

        List<String[]> list = visibleAnnouncements();

        for (int i = 0; i < Math.min(4, list.size()); i++) {
            String[] a = list.get(i);

            JPanel r = vbox();
            r.setAlignmentX(Component.LEFT_ALIGNMENT);

            r.add(lbl(a[2], FONT_BOLD, COLOR_TEXT));

            JLabel date = lbl(
            a[4],
            FONT_SMALL,
            COLOR_TEXT_MUTED
            );

            date.setBorder(new EmptyBorder(2, 0, 6, 0));
            r.add(date);

            JLabel content = lbl(
            "<html><body style='width: 300px'>"
            + a[3]
            + "</body></html>",
            FONT_SMALL,
            COLOR_TEXT
            );

            r.add(content);

            r.setMaximumSize(
            new Dimension(
            Integer.MAX_VALUE,
            r.getPreferredSize().height + 8
            )
            );

            c.add(r);
        }

        return c;
    }

    JPanel repToolsCard() {
        JPanel c = cardWithTitle("Representative tools");
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btns.setOpaque(false);
        btns.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton report = btn("Report room or schedule issue", true);
        report.addActionListener(e -> navigate("Report Issue"));
        JButton facultyInfo = btn("Faculty communication info", false);
        facultyInfo.addActionListener(e -> navigate("Faculty Finder"));

        btns.add(report);
        btns.add(facultyInfo);
        c.add(btns);
        return c;
    }

    void profHome(JPanel body) {
        List<String[]> mine = myClasses();
        long[] mins = new long[1];
        String[] next = nextClass(mine, mins);
        createUpcomingClassNotification(next, mins[0]);

        JPanel c1 = cardWithTitle("Next class");
        if (next != null) {
            c1.add(badge(inText(mins[0]), COLOR_RED_BG, COLOR_PRIMARY));
            c1.add(Box.createVerticalStrut(6));
            c1.add(lbl(next[2], FONT_BOLD, COLOR_TEXT));
            c1.add(lbl(next[0] + " \u00B7 " + next[3] + " " + next[4], FONT_NORMAL, COLOR_TEXT_MUTED));
            c1.add(lbl(modeLabel(next) + " \u00B7 " + next[7], FONT_SMALL, COLOR_TEXT_MUTED));
        } else {
            c1.add(lbl("No classes assigned", FONT_NORMAL, COLOR_TEXT_MUTED));
        }

        double hours = 0;
        for (String[] c : mine) {
            hours += toHours(c[5]) - toHours(c[4]);
        }
        JPanel c2 = cardWithTitle("Weekly workload");
        String[] profFaculty = findFaculty(profName);
        double profLimit = facultyWeeklyLimit(profFaculty);
        double profRemaining = profLimit - hours;
        c2.add(lbl(workloadHours(hours) + " / " + workloadHours(profLimit) + " hrs",
        new Font("SansSerif", Font.BOLD, 28), COLOR_TEXT));
        c2.add(lbl(workloadHours(profRemaining) + " hours remaining this week", FONT_NORMAL,
        profRemaining < -0.001 ? COLOR_PRIMARY : COLOR_TEXT_MUTED));
        c2.add(lbl(mine.size() + " class sessions", FONT_SMALL, COLOR_TEXT_MUTED));

        String[] me = findFaculty(profName);
        JPanel c3 = cardWithTitle("How students reach you");
        if (me != null) {
            JPanel bw = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            bw.setOpaque(false);
            bw.setAlignmentX(Component.LEFT_ALIGNMENT);
            bw.add(badge(me[4], COLOR_RED_BG, COLOR_PRIMARY));
            c3.add(bw);
            c3.add(Box.createVerticalStrut(6));
            c3.add(lbl(me[6], FONT_NORMAL, COLOR_TEXT));
        }
        c3.add(Box.createVerticalStrut(8));
        JButton upd = btn("Update profile", false);
        upd.addActionListener(e -> navigate("Profile"));
        c3.add(upd);

        JPanel r1 = new JPanel(new GridLayout(1, 3, 12, 0));
        r1.setOpaque(false);
        r1.add(c1);
        r1.add(c2);
        r1.add(c3);
        addRow(body, r1);

        JPanel classes = cardWithTitleLink("Your classes", "Full schedule", "Schedule");
        for (String[] c : mine) {
            JPanel r = new JPanel(new BorderLayout(10, 0));
            r.setOpaque(false);
            r.setAlignmentX(Component.LEFT_ALIGNMENT);
            r.add(lbl(c[3] + " " + c[4] + " - " + c[5], FONT_BOLD, COLOR_TEXT), BorderLayout.WEST);
            r.add(lbl(c[2] + " (" + c[1] + " \u00B7 " + c[0] + ")", FONT_NORMAL, COLOR_TEXT), BorderLayout.CENTER);
            r.add(badge(modeLabel(c), c[6].equals("Online") ? COLOR_BLUE_BG : COLOR_GREEN_BG, c[6].equals("Online") ? COLOR_BLUE : COLOR_GREEN), BorderLayout.EAST);
            r.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
            classes.add(r);
            classes.add(Box.createVerticalStrut(5));
        }

        JPanel reg = cardWithTitle("Latest Announcements");
        List<String[]> list = visibleAnnouncements();

        for (int i = 0; i < Math.min(4, list.size()); i++) {
            String[] a = list.get(i);

            reg.add(lbl(a[2], FONT_BOLD, COLOR_TEXT));

            reg.add(lbl(
            a[4],
            FONT_SMALL,
            COLOR_TEXT_MUTED
            ));

            reg.add(Box.createVerticalStrut(6));

        }
    }

    void adminHome(JPanel body) {
        loadRecentActivity();
        schedule.clear();
        schedule.addAll(loadSchedules());
        faculty.clear();
        faculty.addAll(loadFaculty());
        users.clear();
        users.addAll(loadUsers());
        loadReports();

        Set<String> blocks = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (String[] c : schedule) if (c.length > 0 && c[0] != null && !c[0].trim().isEmpty()) blocks.add(c[0]);

        int students = 0;
        for (String[] u : users) if (u.length > 2 && u[2].startsWith("Student")) students++;

        int atWeeklyLimit = 0;
        for (String[] f : faculty) if ("At Weekly Limit".equalsIgnoreCase(workloadStatus(f))) atWeeklyLimit++;

        long pending = reports.stream().filter(r -> "ADMIN".equalsIgnoreCase(r.target)
        && ("Pending".equalsIgnoreCase(r.status) || "Forwarded".equalsIgnoreCase(r.status))).count();

        // Keep only the six admin metrics that need quick attention.
        JPanel stats = new JPanel(new GridLayout(2, 3, 10, 10));
        stats.setOpaque(false);
        stats.add(statCard(String.valueOf(students), "Student accounts"));
        stats.add(statCard(String.valueOf(faculty.size()), "Faculty"));
        stats.add(statCard(String.valueOf(blocks.size()), "Active blocks"));
        stats.add(statCard(String.valueOf(schedule.size()), "Total schedules"));
        stats.add(statCard(String.valueOf(atWeeklyLimit), "At weekly limit"));
        stats.add(statCard(String.valueOf(pending), "Pending reports"));
        addRow(body, stats);

        JPanel actions = cardWithTitle("Quick actions");
        actions.add(lbl("Go directly to the main administration tasks.", FONT_NORMAL, COLOR_TEXT_MUTED));
        actions.add(Box.createVerticalStrut(10));
        // Equal-width action buttons keep spacing consistent at different window sizes.
        JPanel buttons = new JPanel(new GridLayout(2, 2, 8, 8));
        buttons.setOpaque(false);
        buttons.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton schedulesButton = btn("Manage schedules", true);
        schedulesButton.addActionListener(e -> navigate("Schedules"));
        JButton facultyButton = btn("Manage faculty", false);
        facultyButton.addActionListener(e -> navigate("Faculty"));
        JButton usersButton = btn("Manage users", false);
        usersButton.addActionListener(e -> navigate("Users"));
        JButton announcementsButton = btn("Announcements", false);
        announcementsButton.addActionListener(e -> navigate("Announcements"));

        buttons.add(schedulesButton);
        buttons.add(facultyButton);
        buttons.add(usersButton);
        buttons.add(announcementsButton);

        actions.add(buttons);


        JPanel attention = cardWithTitle("Needs attention");
        if (pending == 0) {
            attention.add(badge("No pending reports", COLOR_GREEN_BG, COLOR_GREEN));
        } else {
            int shown = 0;
            for (Report r : reports) {
                if ("ADMIN".equalsIgnoreCase(r.target)
                && ("Pending".equalsIgnoreCase(r.status) || "Forwarded".equalsIgnoreCase(r.status))) {
                    attention.add(lbl(r.type + ": " + r.details, FONT_NORMAL, COLOR_TEXT));
                    attention.add(lbl(r.by + " · " + r.date, FONT_SMALL, COLOR_TEXT_MUTED));
                    attention.add(Box.createVerticalStrut(5));
                    if (++shown >= 4) break;
                }
            }
            JButton openReports = btn("Open report management", false);
            openReports.addActionListener(e -> navigate("Reports"));
            attention.add(openReports);
        }

        JPanel adminRow = new JPanel(new GridLayout(1, 2, 12, 0));
        adminRow.setOpaque(false);
        adminRow.add(actions);      // no north() wrapper: GridLayout makes both cards the same height
        adminRow.add(attention);
        addRow(body, adminRow);

        // Restore the Recent Activity section using the existing MySQL activity log.
        JPanel recentActivity = cardWithTitle("Recent Activity");
        if (activity.isEmpty()) {
            recentActivity.add(lbl("No recent activity yet.", FONT_NORMAL, COLOR_TEXT_MUTED));
        } else {
            int shown = 0;
            for (String entry : activity) {
                String[] parts = entry.split(" \\| ", 3);
                String action = parts.length > 0 ? parts[0] : entry;
                String actor = parts.length > 1 ? parts[1] : "";
                String when = parts.length > 2 ? parts[2] : "";

                recentActivity.add(lbl(action, FONT_BOLD, COLOR_TEXT));
                String detail = actor;
                if (!when.isEmpty()) {
                    detail += (detail.isEmpty() ? "" : " · ") + when;
                }
                if (!detail.isEmpty()) {
                    recentActivity.add(lbl(detail, FONT_SMALL, COLOR_TEXT_MUTED));
                }
                recentActivity.add(Box.createVerticalStrut(6));
                if (++shown >= 6) break;
            }
        }
        addRow(body, recentActivity);

        // Retain the faculty workload overview as a key admin dashboard section.
        addRow(body, adminWorkloadOverview());
    }

    JPanel statCard(String num, String label) {
        JPanel c = card();
        c.add(lbl(num, new Font("SansSerif", Font.BOLD, 30), COLOR_TEXT));
        c.add(lbl(label, FONT_NORMAL, COLOR_TEXT_MUTED));
        return c;
    }

    String[] findFaculty(String name) {
        for (String[] f : faculty) {
            if (f[3].equalsIgnoreCase(currentUserEmail)) {
                return f;
            }
        }

        // Fallback for faculty records not yet linked by email.
        for (String[] f : faculty) {
            if (f[0].equalsIgnoreCase(name)) {
                return f;
            }
        }

        return null;
    }

    // ====================== FACULTY WEEKLY WORKLOAD ======================
    double scheduledWeeklyHours(String professorName) {
        double total = 0.0;
        if (professorName == null) return total;
        for (String[] row : schedule) {
            if (row.length > 8 && professorName.equalsIgnoreCase(row[8])) {
                double start = toHours(row[4]);
                double end = toHours(row[5]);
                if (start >= 0 && end > start) total += end - start;
            }
        }
        return total;
    }

    double facultyWeeklyLimit(String[] f) {
        if (f == null || f.length <= 10) return 0.0;
        try { return Double.parseDouble(f[10]); }
        catch (Exception ex) { return 0.0; }
    }

    double facultyRemainingHours(String[] f) {
        return facultyWeeklyLimit(f) - scheduledWeeklyHours(f == null ? null : f[0]);
    }



    String workloadStatus(String[] f) {
        double limit = facultyWeeklyLimit(f);
        double used = scheduledWeeklyHours(f == null ? null : f[0]);
        double remaining = limit - used;

        // No configured weekly limit: use LIMITED until it is configured.
        if (limit <= 0) {
            return "Limited";
        }

        // Reached or exceeded the weekly workload limit.
        if (remaining <= 0.001) {
            return "At Weekly Limit";
        }

        // Only a small amount of workload capacity remains.
        if (remaining <= Math.max(5.0, limit * 0.20)) {
            return "Limited";
        }

        return "Available";
    }


    String workloadHours(double hours) {
        return String.format(Locale.ROOT, "%.1f", hours);
    }

    boolean confirmScheduleWorkload(String[] newRow, String[] oldRow) {
        if (newRow == null || newRow.length <= 8) return false;

        double start = toHours(newRow[4]);
        double end = toHours(newRow[5]);
        if (start < 0 || end <= start) return false;

        String selectedProfessor = newRow[8];
        String[] selectedFaculty = findFaculty(selectedProfessor);
        if (selectedFaculty == null) {
            warn("The selected professor could not be matched to an existing faculty record.");
            return false;
        }

        double classHours = end - start;
        double selectedProjected = projectedFacultyHours(selectedFaculty, classHours, oldRow);
        double selectedLimit = facultyWeeklyLimit(selectedFaculty);

        if (selectedLimit <= 0) {
            warn("Cannot assign this schedule because " + selectedProfessor
            + " does not have a valid weekly workload limit.");
            return false;
        }

        if (selectedProjected > selectedLimit + 0.001) {
            String[] nextFaculty = findNextEligibleFaculty(
            selectedProfessor, newRow, oldRow, classHours);

            if (nextFaculty == null) {
                JOptionPane.showMessageDialog(
                this,
                "Cannot assign this schedule to Prof. " + selectedProfessor + ".\n\n"
                + "Weekly workload after assignment: "
                + workloadHours(selectedProjected) + " / "
                + workloadHours(selectedLimit) + " hours.\n\n"
                + "The professor's weekly workload limit would be exceeded, and no "
                + "other faculty member has enough workload capacity without a schedule conflict.",
                "Faculty workload limit exceeded",
                JOptionPane.ERROR_MESSAGE
                );
                return false;
            }

            double nextProjected = projectedFacultyHours(nextFaculty, classHours, oldRow);
            double nextLimit = facultyWeeklyLimit(nextFaculty);
            String employmentType = nextFaculty[9];

            int choice = JOptionPane.showConfirmDialog(
            this,
            "Cannot assign this schedule to Prof. " + selectedProfessor + ".\n"
            + "The weekly workload limit would be exceeded.\n\n"
            + "Next eligible faculty based on assignment priority:\n"
            + nextFaculty[0] + " (" + employmentType + ")\n"
            + "Projected workload: " + workloadHours(nextProjected)
            + " / " + workloadHours(nextLimit) + " hours.\n\n"
            + "Assign this schedule to " + nextFaculty[0] + " instead?",
            "Select next eligible faculty",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE
            );

            if (choice != JOptionPane.YES_OPTION) return false;

            // Change only the professor field in the pending row.
            // The schedule is saved only after the admin accepts this replacement.
            newRow[8] = nextFaculty[0];
            return true;
        }

        double remaining = selectedLimit - selectedProjected;
        if (remaining <= Math.max(5.0, selectedLimit * 0.20)) {
            int choice = JOptionPane.showConfirmDialog(
            this,
            "Prof. " + selectedProfessor + " will have limited workload capacity "
            + "after this assignment.\n\n"
            + "Projected workload: " + workloadHours(selectedProjected)
            + " / " + workloadHours(selectedLimit) + " hours.\n"
            + "Remaining capacity: " + workloadHours(remaining) + " hours.\n\n"
            + "Assign this schedule?",
            "Limited faculty workload",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE
            );
            return choice == JOptionPane.YES_OPTION;
        }

        return true;
    }

    double projectedFacultyHours(String[] facultyRecord, double addedHours, String[] oldRow) {
        if (facultyRecord == null) return Double.POSITIVE_INFINITY;

        String professorName = facultyRecord[0];
        double current = scheduledWeeklyHours(professorName);

        // When editing a schedule, remove its old duration before calculating the replacement.
        if (oldRow != null && oldRow.length > 8
        && oldRow[8].equalsIgnoreCase(professorName)) {
            double oldStart = toHours(oldRow[4]);
            double oldEnd = toHours(oldRow[5]);
            if (oldStart >= 0 && oldEnd > oldStart) {
                current -= oldEnd - oldStart;
            }
        }

        return current + addedHours;
    }

    boolean professorHasTimeConflict(String professorName, String[] proposedRow, String[] oldRow) {
        double proposedStart = toHours(proposedRow[4]);
        double proposedEnd = toHours(proposedRow[5]);
        String oldScheduleId = oldRow != null && oldRow.length > 9 ? oldRow[9] : null;

        for (String[] existing : schedule) {
            if (existing == null || existing.length <= 8) continue;

            // During Edit, compare the database ID rather than array identity.
            // loadSchedules() creates new arrays, so object identity is not reliable.
            if (oldScheduleId != null && existing.length > 9
            && oldScheduleId.equals(existing[9])) continue;

            if (!sameScheduleDay(existing[3], proposedRow[3])) continue;
            if (!existing[8].equalsIgnoreCase(professorName)) continue;

            double existingStart = toHours(existing[4]);
            double existingEnd = toHours(existing[5]);
            if (proposedStart < existingEnd && existingStart < proposedEnd) {
                return true;
            }
        }
        return false;
    }

    int facultyAssignmentPriority(String[] facultyRecord) {
        if (facultyRecord == null || facultyRecord.length <= 9) return 99;

        String type = facultyRecord[9] == null
        ? "" : facultyRecord[9].trim().toLowerCase(Locale.ROOT);

        if (type.equals("part-time")) return 0;
        if (type.equals("temporary substitute")) return 1;
        if (type.equals("regular instructor")) return 2;
        return 99;
    }

    String[] findNextEligibleFaculty(
    String excludedProfessor, String[] proposedRow, String[] oldRow, double classHours) {

        List<String[]> candidates = new ArrayList<>(faculty);
        candidates.sort(Comparator.comparingInt(this::facultyAssignmentPriority));

        for (String[] candidate : candidates) {
            if (candidate == null || candidate.length <= 10
            || candidate[0] == null || candidate[0].trim().isEmpty()) continue;
            if (candidate[0].equalsIgnoreCase(excludedProfessor)) continue;

            double limit = facultyWeeklyLimit(candidate);
            if (limit <= 0) continue;

            double projected = projectedFacultyHours(candidate, classHours, oldRow);
            if (projected > limit + 0.001) continue;

            // A replacement must be free at this exact day and time as well.
            if (professorHasTimeConflict(candidate[0], proposedRow, oldRow)) continue;

            return candidate;
        }

        return null;
    }

    void refreshFacultyWorkloadModel(DefaultTableModel model) {
        if (model == null) return;

        model.setRowCount(0);

        for (String[] f : faculty) {
            double limit = facultyWeeklyLimit(f);
            double used = scheduledWeeklyHours(f[0]);
            double remaining = limit - used;

            String status = remaining <= 0 ? "Limited" : "Available";

            model.addRow(new Object[]{
                f[0],
                workloadHours(limit),
                workloadHours(used),
                workloadHours(remaining),
                status
            });
        }
    }

    JPanel facultyWorkloadPanel(DefaultTableModel model, String title) {
        JPanel panel = cardWithTitle(title);

        // Stretches to fill the window when maximized, scrolls horizontally when small.
        JTable table = new JTable(model) {
            @Override public boolean getScrollableTracksViewportWidth() {
                return getParent() == null || getPreferredSize().width < getParent().getWidth();
            }
        };
        styleTable(table);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);

        table.setPreferredScrollableViewportSize(
        new Dimension(700,
        Math.min(5, Math.max(1, model.getRowCount())) * 34)
        );

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(new LineBorder(COLOR_LINE));

        panel.add(scroll);
        panel.add(Box.createVerticalStrut(6));

        panel.add(lbl(
        "Scheduled hours are calculated from weekly class entries in schedules.",
        FONT_SMALL,
        COLOR_TEXT_MUTED
        ));

        return panel;
    }

    JPanel adminWorkloadOverview() {
        JPanel panel = cardWithTitle("Faculty workload overview");
        double totalLimit = 0.0;
        double totalUsed = 0.0;
        int available = 0;
        int limited = 0;
        int atLimit = 0;

        for (String[] f : faculty) {
            double limit = facultyWeeklyLimit(f);
            double used = scheduledWeeklyHours(f[0]);
            totalLimit += Math.max(0.0, limit);
            totalUsed += Math.max(0.0, used);

            String status = workloadStatus(f);
            if ("At Weekly Limit".equalsIgnoreCase(status)) {
                atLimit++;
            } else if ("Limited".equalsIgnoreCase(status)) {
                limited++;
            } else {
                available++;
            }
        }

        final double chartTotalLimit = totalLimit;
        final double utilization = chartTotalLimit > 0.0 ? (totalUsed / chartTotalLimit) * 100.0 : 0.0;
        JPanel content = new JPanel(new BorderLayout(18, 0));
        content.setOpaque(false);
        content.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel chart = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int size = Math.min(getWidth(), getHeight()) - 18;
                if (size < 20) { g2.dispose(); return; }
                int x = (getWidth() - size) / 2;
                int y = (getHeight() - size) / 2;
                g2.setStroke(new BasicStroke(17f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
                g2.setColor(COLOR_LINE);
                g2.drawArc(x + 9, y + 9, size - 18, size - 18, 0, 360);
                if (chartTotalLimit > 0) {
                    int angle = (int) Math.round(360.0 * Math.min(100.0, Math.max(0.0, utilization)) / 100.0);
                    g2.setColor(COLOR_PRIMARY);
                    g2.drawArc(x + 9, y + 9, size - 18, size - 18, 90, -angle);
                }
                String value = String.format(Locale.ROOT, "%.0f%%", utilization);
                g2.setFont(new Font("SansSerif", Font.BOLD, 23));
                FontMetrics fm = g2.getFontMetrics();
                g2.setColor(COLOR_TEXT);
                g2.drawString(value, (getWidth() - fm.stringWidth(value)) / 2,
                getHeight() / 2 + fm.getAscent() / 3);
                g2.dispose();
            }
        };
        chart.setOpaque(false);
        chart.setPreferredSize(new Dimension(150, 150));
        chart.setMinimumSize(new Dimension(120, 120));
        content.add(chart, BorderLayout.WEST);

        JPanel details = vbox();
        details.add(lbl("Overall weekly workload utilization", FONT_BOLD, COLOR_TEXT));
        details.add(Box.createVerticalStrut(5));
        details.add(lbl(workloadHours(totalUsed) + " scheduled hours out of "
        + workloadHours(totalLimit) + " available hours", FONT_NORMAL, COLOR_TEXT_MUTED));
        details.add(Box.createVerticalStrut(12));
        details.add(workloadLegend(COLOR_PRIMARY, "Scheduled workload"));
        details.add(workloadLegend(COLOR_LINE, "Remaining capacity"));
        details.add(Box.createVerticalStrut(10));
        details.add(lbl("Faculty availability", FONT_BOLD, COLOR_TEXT));
        details.add(lbl(
        available + " Available | " + limited + " Limited | "
        + atLimit + " At weekly limit",
        new Font("SansSerif", Font.BOLD, 14),
        COLOR_TEXT
        ));

        details.add(Box.createVerticalStrut(5));
        details.add(lbl("Individual remaining hours and status are shown in Faculty Finder.",
        FONT_SMALL, COLOR_TEXT_MUTED));
        content.add(details, BorderLayout.CENTER);
        panel.add(content);
        return panel;
    }

    JPanel workloadLegend(Color color, String text) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel swatch = new JPanel();
        swatch.setBackground(color);
        swatch.setPreferredSize(new Dimension(12, 12));
        row.add(swatch);
        row.add(lbl(text, FONT_SMALL, COLOR_TEXT_MUTED));
        return row;
    }

    // ====================== MY SCHEDULE ======================
    // Weekly schedule shown as one column per day (Mon-Sat)
    // onlyDay = "All" shows every day; a day like "Mon" shows just that column (same card style, same width)
    JPanel scheduleColumns(List<String[]> classes, String onlyDay) {
        final Color[] palette = {
            new Color(0xF6, 0xD5, 0xDB), new Color(0xD6, 0xE6, 0xF5), new Color(0xDB, 0xEF, 0xD9),
            new Color(0xFB, 0xE8, 0xC4), new Color(0xE6, 0xDC, 0xF2), new Color(0xD3, 0xEE, 0xEE)
        };
        JPanel grid = new JPanel(new GridLayout(1, DAYS.length, 8, 0));
        grid.setOpaque(false);
        String[] order = onlyDay.equals("All") ? DAYS : new String[]{onlyDay};   // a chosen day goes in the first column
        for (String d : order) {
            JPanel col = new JPanel();
            col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));
            col.setBackground(Color.WHITE);
            col.setBorder(new CompoundBorder(new LineBorder(COLOR_LINE, 1, true), new EmptyBorder(8, 8, 8, 8)));

            JLabel h = lbl(d, FONT_BOLD, COLOR_PRIMARY);
            h.setAlignmentX(Component.LEFT_ALIGNMENT);
            col.add(h);
            col.add(Box.createVerticalStrut(6));

            List<String[]> day = new ArrayList<>();
            for (String[] c : classes) {
                if (c[3].equals(d)) {
                    day.add(c);
                }
            }
            day.sort(Comparator.comparingDouble(c -> toHours(c[4])));

            if (day.isEmpty()) {
                JLabel none = lbl("No classes", FONT_SMALL, COLOR_TEXT_MUTED);
                none.setAlignmentX(Component.LEFT_ALIGNMENT);
                col.add(none);
            }
            for (String[] c : day) {
                boolean online = c[6].equals("Online");
                JPanel item = new JPanel();
                item.setLayout(new BoxLayout(item, BoxLayout.Y_AXIS));
                item.setBackground(palette[Math.abs(c[2].hashCode()) % palette.length]);
                item.setBorder(new CompoundBorder(new MatteBorder(0, 3, 0, 0, online ? COLOR_BLUE : COLOR_PRIMARY), new EmptyBorder(6, 7, 6, 6)));
                item.setAlignmentX(Component.LEFT_ALIGNMENT);
                String who = isProf() ? c[0] : c[8];
                String[] lines = {
                    "<b>" + c[2] + "</b>",
                    c[1],
                    timeRange(c),
                    c[7] + " (" + modeLabel(c) + ")",
                    who
                };
                for (int i = 0; i < lines.length; i++) {
                    JLabel l = lbl("<html><div style='width:105px'>" + lines[i] + "</div></html>", i == 0 ? FONT_BOLD : FONT_SMALL, i == 0 ? COLOR_TEXT : COLOR_TEXT_MUTED);
                    l.setAlignmentX(Component.LEFT_ALIGNMENT);
                    item.add(l);
                }
                item.setMaximumSize(new Dimension(Integer.MAX_VALUE, item.getPreferredSize().height));
                col.add(item);
                col.add(Box.createVerticalStrut(6));
            }
            grid.add(col);
        }
        while (grid.getComponentCount() < DAYS.length) {   // empty cells keep the column the same width as in "All"
            JPanel blank = new JPanel();
            blank.setOpaque(false);
            grid.add(blank);
        }
        return grid;
    }

    JComponent schedulePage() {
        List<String[]> mine = myClasses();
        String sub = isProf() ? profName + " \u00B7 classes assigned to you" : currentUserBlock + " \u00B7 weekly schedule";

        JPanel body = new JPanel(new BorderLayout(0, 8));
        body.setOpaque(false);

        // day filter buttons (All, Mon..Sat) + timetable / list
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        filters.setOpaque(false);
        JPanel view = new JPanel(new BorderLayout());
        view.setOpaque(false);

        Runnable[] show = new Runnable[1];
        String[] sel = {"All"};
        show[0] = () -> {
            view.removeAll();
            view.add(north(scheduleColumns(mine, sel[0])), BorderLayout.CENTER);
            view.revalidate();
            view.repaint();
        };

        ButtonGroup bg = new ButtonGroup();
        for (String d : new String[]{"All", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"}) {
            JToggleButton tb = new JToggleButton(d, d.equals("All"));
            tb.setFont(FONT_NORMAL);
            tb.setFocusPainted(false);
            tb.addActionListener(e -> {
                sel[0] = d;
                show[0].run();
            });
            bg.add(tb);
            filters.add(tb);
        }

        JButton dl = btn("Download schedule", true);
        dl.setIcon(new Icon() {
            public int getIconWidth() {
                return 14;
            }

            public int getIconHeight() {
                return 14;
            }

            public void paintIcon(Component c, Graphics g0, int x, int y) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(x + 7, y + 1, x + 7, y + 9);
                g.drawLine(x + 7, y + 9, x + 3, y + 5);
                g.drawLine(x + 7, y + 9, x + 11, y + 5);
                g.drawLine(x + 1, y + 13, x + 13, y + 13);
                g.dispose();
            }
        });
        dl.setIconTextGap(8);
        dl.addActionListener(e -> exportSchedule(mine, sub));
        JPanel dlWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        dlWrap.setOpaque(false);
        dlWrap.add(dl);
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.add(filters, BorderLayout.WEST);
        bar.add(dlWrap, BorderLayout.EAST);

        show[0].run();
        body.add(bar, BorderLayout.NORTH);
        body.add(view, BorderLayout.CENTER);
        return pageWrap("Schedule", sub, body);
    }

    // ====================== DOWNLOAD SCHEDULE ======================
    void exportSchedule(List<String[]> mine, String sub) {
        if (mine.isEmpty()) {
            warn("There are no classes to download yet.");
            return;
        }
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Save schedule as image");
        String base = (isProf() ? profName : currentUserBlock).replaceAll("[^A-Za-z0-9]+", "_");
        fc.setSelectedFile(new File("AcadKo_Schedule_" + base + ".png"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File f = fc.getSelectedFile();
        if (!f.getName().toLowerCase().endsWith(".png")) {
            f = new File(f.getParentFile(), f.getName() + ".png");
        }
        try {
            ImageIO.write(renderScheduleImage(mine, sub), "png", f);
            info("Schedule saved:\n" + f.getAbsolutePath());
        } catch (Exception ex) {
            warn("Could not save the file: " + ex.getMessage());
        }
    }

    List<String> wrapText(FontMetrics fm, String text, int maxW) {
        List<String> out = new ArrayList<>();
        String cur = "";
        for (String w : text.split(" ")) {
            String t = cur.isEmpty() ? w : cur + " " + w;
            if (cur.isEmpty() || fm.stringWidth(t) <= maxW) {
                cur = t;
            } else {
                out.add(cur);
                cur = w;
            }
        }
        if (!cur.isEmpty()) {
            out.add(cur);
        }
        if (out.isEmpty()) {
            out.add("");
        }
        return out;
    }

    BufferedImage renderScheduleImage(List<String[]> mine, String sub) {
        final Color[] palette = {
            new Color(0xF6, 0xD5, 0xDB), new Color(0xD6, 0xE6, 0xF5), new Color(0xDB, 0xEF, 0xD9),
            new Color(0xFB, 0xE8, 0xC4), new Color(0xE6, 0xDC, 0xF2), new Color(0xD3, 0xEE, 0xEE)
        };
        final int W = 1500, M = 40, GAP = 12, S = 2, PAD = 12, padL = 14, padR = 10;
        final int colW = (W - 2 * M - (DAYS.length - 1) * GAP) / DAYS.length;
        final int cardW = colW - 2 * PAD;
        final int tw = cardW - padL - padR - 4;
        Font fTitle = new Font("SansSerif", Font.BOLD, 30), fSub = new Font("SansSerif", Font.PLAIN, 15),
        fDay = new Font("SansSerif", Font.BOLD, 18), fSubj = new Font("SansSerif", Font.BOLD, 16),
        fLine = new Font("SansSerif", Font.PLAIN, 14);

        Graphics2D pg = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
        FontMetrics fmSubj = pg.getFontMetrics(fSubj), fmLine = pg.getFontMetrics(fLine);

        java.util.function.Function<String[], String[]> lines = c -> new String[]{
            c[1], timeRange(c), c[7] + " (" + modeLabel(c) + ")", isProf() ? c[0] : c[8]
        };
        java.util.function.ToIntFunction<String[]> cardH = c -> {
            int h = 10 + wrapText(fmSubj, c[2], tw).size() * fmSubj.getHeight() + 4;
            for (String l : lines.apply(c)) {
                h += wrapText(fmLine, l, tw).size() * fmLine.getHeight();
            }
            return h + 10;
        };

        List<List<String[]>> cols = new ArrayList<>();
        int maxColH = 0;
        for (String d : DAYS) {
            List<String[]> day = new ArrayList<>();
            for (String[] c : mine) {
                if (c[3].equals(d)) {
                    day.add(c);
                }
            }
            day.sort(Comparator.comparingDouble(c -> toHours(c[4])));
            cols.add(day);
            int h = PAD + 34;
            if (day.isEmpty()) {
                h += 26;
            }
            for (String[] c : day) {
                h += cardH.applyAsInt(c) + 8;
            }
            maxColH = Math.max(maxColH, h + PAD);
        }
        pg.dispose();

        final int H = M + 80 + maxColH + M;
        BufferedImage img = new BufferedImage(W * S, H * S, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.scale(S, S);
        g.setColor(COLOR_BG);
        g.fillRect(0, 0, W, H);

        g.setFont(fTitle);
        g.setColor(COLOR_PRIMARY);
        g.drawString("AcadKo  |  Weekly Schedule", M, M + 30);
        g.setFont(fSub);
        g.setColor(COLOR_TEXT_MUTED);
        g.drawString(sub, M, M + 56);
        String gen = "Generated " + LocalDate.now().format(DATE_FMT);
        g.drawString(gen, W - M - g.getFontMetrics().stringWidth(gen), M + 56);

        int y0 = M + 80;
        for (int i = 0; i < DAYS.length; i++) {
            int x = M + i * (colW + GAP);
            g.setColor(Color.WHITE);
            g.fillRoundRect(x, y0, colW, maxColH, 10, 10);
            g.setColor(COLOR_LINE);
            g.drawRoundRect(x, y0, colW, maxColH, 10, 10);

            g.setFont(fDay);
            g.setColor(COLOR_PRIMARY);
            g.drawString(DAYS[i], x + PAD, y0 + PAD + 18);

            int y = y0 + PAD + 34;
            List<String[]> day = cols.get(i);
            if (day.isEmpty()) {
                g.setFont(fLine);
                g.setColor(COLOR_TEXT_MUTED);
                g.drawString("No classes", x + PAD, y + 14);
            }
            for (String[] c : day) {
                int h = cardH.applyAsInt(c);
                int cx = x + PAD;
                boolean online = c[6].equals("Online");
                g.setColor(palette[Math.abs(c[2].hashCode()) % palette.length]);
                g.fillRoundRect(cx, y, cardW, h, 6, 6);
                g.setClip(new RoundRectangle2D.Float(cx, y, cardW, h, 6, 6));
                g.setColor(online ? COLOR_BLUE : COLOR_PRIMARY);
                g.fillRect(cx, y, 4, h);
                g.setClip(null);

                int tx = cx + padL, ty = y + 10;
                g.setFont(fSubj);
                g.setColor(COLOR_TEXT);
                for (String l : wrapText(fmSubj, c[2], tw)) {
                    g.drawString(l, tx, ty + fmSubj.getAscent());
                    ty += fmSubj.getHeight();
                }
                ty += 4;
                g.setFont(fLine);
                g.setColor(COLOR_TEXT_MUTED);
                for (String line : lines.apply(c)) {
                    for (String l : wrapText(fmLine, line, tw)) {
                        g.drawString(l, tx, ty + fmLine.getAscent());
                        ty += fmLine.getHeight();
                    }
                }
                y += h + 8;
            }
        }
        g.dispose();
        return img;
    }

    // ====================== STUDY PLANNER ======================
    List<String> blockSubjects() {
        List<String> subjects = new ArrayList<>();

        if (currentUserId <= 0 || currentUserBlockId <= 0) {
            return subjects;
        }

        String sql = "SELECT DISTINCT sub.subject_name "
        + "FROM schedules s "
        + "INNER JOIN subjects sub ON s.subject_Id = sub.subject_Id "
        + "WHERE s.block_id = ? "
        + "ORDER BY sub.subject_name";

        try (Connection conn = database.getConnection();
        PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, currentUserBlockId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    String subject = rs.getString("subject_name");
                    if (subject != null && !subject.trim().isEmpty()) {
                        subjects.add(subject.trim());
                    }
                }
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            warn("Unable to load subjects for " + currentUserBlock + ": " + ex.getMessage());
        }

        return subjects;
    }


    // Create Profile reminders for this user's incomplete tasks due today or tomorrow.
    // A task receives at most one reminder per calendar day.
    private void createStudyPlannerDueReminders() {
        if (currentUserId <= 0) return;

        String taskSql = "SELECT task_id, task, subject, due_date "
        + "FROM study_tasks WHERE user_id = ? "
        + "AND LOWER(status) <> 'completed' "
        + "AND due_date BETWEEN CURDATE() AND DATE_ADD(CURDATE(), INTERVAL 1 DAY) "
        + "ORDER BY due_date";
        String existsSql = "SELECT 1 FROM notifications WHERE user_id = ? "
        + "AND notification_type = 'Study Planner Reminder' "
        + "AND related_id = ? AND created_at >= CURDATE() LIMIT 1";

        try (Connection conn = database.getConnection();
        PreparedStatement tasksStmt = conn.prepareStatement(taskSql)) {
            tasksStmt.setInt(1, currentUserId);
            try (ResultSet rs = tasksStmt.executeQuery()) {
                while (rs.next()) {
                    int taskId = rs.getInt("task_id");
                    String taskName = rs.getString("task");
                    String subject = rs.getString("subject");
                    java.sql.Date dueDate = rs.getDate("due_date");
                    boolean alreadyNotified = false;

                    try (PreparedStatement check = conn.prepareStatement(existsSql)) {
                        check.setInt(1, currentUserId);
                        check.setInt(2, taskId);
                        try (ResultSet found = check.executeQuery()) {
                            alreadyNotified = found.next();
                        }
                    }
                    if (alreadyNotified) continue;

                    String dueText = dueDate == null ? "soon" : dueDate.toLocalDate().toString();
                    String message = "Your study task '" + taskName + "'"
                    + (subject == null || subject.trim().isEmpty() ? "" : " for " + subject)
                    + " is due " + dueText + ". Open Study Planner to review it.";
                    createProfileNotification(currentUserId,
                    "Study task due soon: " + taskName,
                    message, "Study Planner Reminder", taskId);
                }
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }

    // ====================== STUDY PLANNER DATABASE ======================

    // Load tasks belonging to the currently logged-in user
    private List<Task> loadTasksFromDatabase() {

        List<Task> loadedTasks = new ArrayList<>();
        if (currentUserId <= 0) {
            return loadedTasks;
        }

        String sql = "SELECT task_id, task, subject, due_date, priority, status "
        + "FROM study_tasks "
        + "WHERE user_id = ? "
        + "ORDER BY due_date";

        try (
        Connection conn = database.getConnection();
        PreparedStatement stmt = conn.prepareStatement(sql)
        ) {

            stmt.setInt(1, currentUserId);

            try (ResultSet rs = stmt.executeQuery()) {

                while (rs.next()) {

                    java.sql.Date sqlDate = rs.getDate("due_date");
                    LocalDate dueDate = sqlDate == null
                    ? null : sqlDate.toLocalDate();

                    loadedTasks.add(new Task(
                    rs.getInt("task_id"),
                    rs.getString("task"),
                    rs.getString("subject"),
                    dueDate,
                    rs.getString("priority"),
                    rs.getString("status").equalsIgnoreCase("Completed")
                    ));
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this,
            "Unable to load study tasks: " + e.getMessage());
        }

        return loadedTasks;
    }


    // Add a new task
    private boolean addTaskToDatabase(String task, String subject,
    LocalDate due, String priority) {

        if (currentUserId <= 0) {
            warn("Please log in again before saving a study task.");
            return false;
        }

        String sql = "INSERT INTO study_tasks "
        + "(user_id, task, subject, due_date, priority, status) "
        + "VALUES (?, ?, ?, ?, ?, 'Pending')";

        try (
        Connection conn = database.getConnection();
        PreparedStatement stmt = conn.prepareStatement(sql)
        ) {

            stmt.setInt(1, currentUserId);
            stmt.setString(2, task);
            stmt.setString(3, subject);
            stmt.setDate(4, due == null ? null : java.sql.Date.valueOf(due));
            stmt.setString(5, priority);

            boolean added = stmt.executeUpdate() > 0;
            if (added) logActivity("Study task added");
            return added;

        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this,
            "Unable to add task: " + e.getMessage());
            return false;
        }
    }


    // Edit an existing task
    private boolean editTaskInDatabase(int taskId, String task,
    String subject, LocalDate due,
    String priority) {

        if (currentUserId <= 0 || taskId <= 0) {
            warn("Invalid account or task. Please log in again.");
            return false;
        }

        String sql = "UPDATE study_tasks SET task = ?, subject = ?, "
        + "due_date = ?, priority = ? "
        + "WHERE task_id = ? AND user_id = ?";

        try (
        Connection conn = database.getConnection();
        PreparedStatement stmt = conn.prepareStatement(sql)
        ) {

            stmt.setString(1, task);
            stmt.setString(2, subject);
            stmt.setDate(3, due == null ? null : java.sql.Date.valueOf(due));
            stmt.setString(4, priority);
            stmt.setInt(5, taskId);
            stmt.setInt(6, currentUserId);

            return stmt.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this,
            "Unable to edit task: " + e.getMessage());
            return false;
        }
    }


    // Update task status (Pending / Completed)
    private boolean updateTaskStatusInDatabase(int taskId, boolean done) {

        if (currentUserId <= 0 || taskId <= 0) {
            warn("Invalid account or task. Please log in again.");
            return false;
        }

        String sql = "UPDATE study_tasks SET status = ? "
        + "WHERE task_id = ? AND user_id = ?";

        try (
        Connection conn = database.getConnection();
        PreparedStatement stmt = conn.prepareStatement(sql)
        ) {

            stmt.setString(1, done ? "Completed" : "Pending");
            stmt.setInt(2, taskId);
            stmt.setInt(3, currentUserId);

            return stmt.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this,
            "Unable to update task status: " + e.getMessage());
            return false;
        }
    }


    // Delete a task
    private boolean deleteTaskFromDatabase(int taskId) {

        if (currentUserId <= 0 || taskId <= 0) {
            warn("Invalid account or task. Please log in again.");
            return false;
        }

        String sql = "DELETE FROM study_tasks "
        + "WHERE task_id = ? AND user_id = ?";

        try (
        Connection conn = database.getConnection();
        PreparedStatement stmt = conn.prepareStatement(sql)
        ) {

            stmt.setInt(1, taskId);
            stmt.setInt(2, currentUserId);

            return stmt.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this,
            "Unable to delete task: " + e.getMessage());
            return false;
        }
    }


    // Timer preferences are stored separately for each logged-in user.
    private void ensureStudyTimerSettingsTable() throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS study_timer_settings ("
        + "user_id INT NOT NULL PRIMARY KEY, "
        + "focus_minutes INT NOT NULL DEFAULT 25, "
        + "break_minutes INT NOT NULL DEFAULT 5, "
        + "updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP "
        + "ON UPDATE CURRENT_TIMESTAMP)";
        try (Connection conn = database.getConnection();
        Statement stmt = conn.createStatement()) {
            stmt.executeUpdate(sql);
        }
    }

    private int loadFocusMinutesForCurrentUser() {
        if (currentUserId <= 0) return 25;
        try {
            ensureStudyTimerSettingsTable();
            String sql = "SELECT focus_minutes FROM study_timer_settings WHERE user_id = ?";
            try (Connection conn = database.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, currentUserId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        int minutes = rs.getInt("focus_minutes");
                        return Math.max(1, Math.min(180, minutes));
                    }
                }
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            warn("Unable to load your study timer setting. The default 25 minutes will be used.");
        }
        return 25;
    }

    private boolean saveFocusMinutesForCurrentUser(int minutes) {
        if (currentUserId <= 0) {
            warn("Please sign in again before saving your timer setting.");
            return false;
        }
        String sql = "INSERT INTO study_timer_settings (user_id, focus_minutes) VALUES (?, ?) "
        + "ON DUPLICATE KEY UPDATE focus_minutes = VALUES(focus_minutes)";
        try {
            ensureStudyTimerSettingsTable();
            try (Connection conn = database.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, currentUserId);
                stmt.setInt(2, minutes);
                stmt.executeUpdate();
                return true;
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            warn("Unable to save your study timer setting: " + ex.getMessage());
            return false;
        }
    }

    JComponent plannerPage() {
        JPanel body = vbox();

        //==== Card progress ====
        JPanel pc = card();
        JPanel pHead = new JPanel(new BorderLayout());
        pHead.setOpaque(false);
        pHead.setAlignmentX(Component.LEFT_ALIGNMENT);
        pHead.add(lbl("Progress", new Font("SansSerif", Font.BOLD, 14), COLOR_TEXT), BorderLayout.WEST);
        JLabel countLbl = lbl("", FONT_NORMAL, COLOR_TEXT_MUTED);
        pHead.add(countLbl, BorderLayout.EAST);
        pHead.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        pc.add(pHead);
        pc.add(Box.createVerticalStrut(4));
        JProgressBar bar = new JProgressBar(0, 100);
        bar.setForeground(COLOR_PRIMARY);
        bar.setBackground(new Color(0xEE, 0xE3, 0xE5));
        bar.setBorderPainted(false);
        bar.setPreferredSize(new Dimension(100, 10));
        bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 10));
        bar.setAlignmentX(Component.LEFT_ALIGNMENT);
        pc.add(bar);
        pc.add(Box.createVerticalStrut(6));
        JLabel progLbl = lbl("", FONT_NORMAL, COLOR_TEXT_MUTED);
        pc.add(progLbl);

        JPanel tc = card();
        int savedFocusMinutes = loadFocusMinutesForCurrentUser();
        int[] focusMinutes = {savedFocusMinutes};
        JPanel tHead = new JPanel(new BorderLayout());
        tHead.setOpaque(false);
        tHead.setAlignmentX(Component.LEFT_ALIGNMENT);
        tHead.add(lbl("Focus timer", new Font("SansSerif", Font.BOLD, 14), COLOR_TEXT), BorderLayout.WEST);
        JLabel durationLabel = lbl(focusMinutes[0] + "-minute session", FONT_SMALL, COLOR_TEXT_MUTED);
        tHead.add(durationLabel, BorderLayout.EAST);
        tHead.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        tc.add(tHead);
        tc.add(Box.createVerticalStrut(4));

        JPanel timerSettings = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        timerSettings.setOpaque(false);
        timerSettings.setAlignmentX(Component.LEFT_ALIGNMENT);
        timerSettings.add(lbl("Focus duration (minutes)", FONT_SMALL, COLOR_TEXT_MUTED));
        JSpinner focusDuration = new JSpinner(new SpinnerNumberModel(focusMinutes[0], 1, 180, 1));
        focusDuration.setPreferredSize(new Dimension(76, 28));
        JButton saveTimerSetting = btn("Save", false);
        timerSettings.add(focusDuration);
        timerSettings.add(saveTimerSetting);
        tc.add(timerSettings);

        JLabel timeLbl = lbl(String.format("%02d:00", focusMinutes[0]), new Font("SansSerif", Font.BOLD, 34), COLOR_TEXT);
        int[] secs = {focusMinutes[0] * 60};
        JButton start = btn("Start", true);
        JButton reset = btn("Reset", false);
        focusTimer = new javax.swing.Timer(1000, null);
        focusTimer.addActionListener(e -> {
            secs[0]--;
            timeLbl.setText(String.format("%02d:%02d", secs[0] / 60, secs[0] % 60));
            if (secs[0] <= 0) {
                focusTimer.stop();
                start.setText("Start");
                secs[0] = focusMinutes[0] * 60;
                timeLbl.setText(String.format("%02d:00", focusMinutes[0]));
                JOptionPane.showMessageDialog(this, "Time's up! Good job. Take a break.", "Focus timer", JOptionPane.INFORMATION_MESSAGE);
            }
        });

        saveTimerSetting.addActionListener(e -> {
            if (focusTimer.isRunning()) {
                warn("Pause the timer before changing its duration.");
                return;
            }
            int selectedMinutes = (Integer) focusDuration.getValue();
            if (saveFocusMinutesForCurrentUser(selectedMinutes)) {
                focusMinutes[0] = selectedMinutes;
                secs[0] = selectedMinutes * 60;
                timeLbl.setText(String.format("%02d:00", selectedMinutes));
                durationLabel.setText(selectedMinutes + "-minute session");
                start.setText("Start");
                info("Your focus timer duration has been saved for your account.");
            }
        });

        start.addActionListener(e -> {
            if (focusTimer.isRunning()) {
                focusTimer.stop();
                start.setText("Resume");
            } else {
                focusTimer.start();
                start.setText("Pause");
            }
        });
        reset.addActionListener(e -> {
            focusTimer.stop();
            secs[0] = focusMinutes[0] * 60;
            timeLbl.setText(String.format("%02d:00", focusMinutes[0]));
            start.setText("Start");
        });
        JPanel tRow = new JPanel(new BorderLayout());
        tRow.setOpaque(false);
        tRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        tRow.add(timeLbl, BorderLayout.WEST);
        JPanel tb = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        tb.setOpaque(false);
        tb.add(start);
        tb.add(reset);
        tRow.add(tb, BorderLayout.EAST);
        tc.add(tRow);
        addRow(body, row2(pc, tc));

        //==== Task list ====
        JPanel list = vbox();
        list.setAlignmentX(Component.LEFT_ALIGNMENT);
        String[] filter = {"All"};
        List<JToggleButton> filterBtns = new ArrayList<>();
        Runnable[] refresh = new Runnable[1];
        refresh[0] = () -> {
            list.removeAll();
            int done = 0;
            for (Task t : tasks) {
                if (t.done) {
                    done++;
                }
            }
            int shown = 0;
            for (Task t : tasks) {
                if (filter[0].equals("Open") && t.done) {
                    continue;
                }
                if (filter[0].equals("Done") && !t.done) {
                    continue;
                }
                list.add(taskRow(t, refresh[0]));
                shown++;
            }
            if (shown == 0) {
                list.add(lbl("Nothing here yet.", FONT_NORMAL, COLOR_TEXT_MUTED));
            }
            int pct = tasks.isEmpty() ? 0 : done * 100 / tasks.size();
            bar.setValue(pct);
            countLbl.setText(done + " of " + tasks.size() + " done");
            progLbl.setText(pct + "% of planned tasks complete");
            for (JToggleButton fb : filterBtns) {
                boolean on = fb.getText().equals(filter[0]);
                fb.setBackground(on ? COLOR_PRIMARY : Color.WHITE);
                fb.setForeground(on ? Color.WHITE : COLOR_TEXT);
            }
            list.revalidate();
            list.repaint();
        };


        JPanel addCard = cardWithTitle("Add a task");
        DateTimeFormatter dueFmt = DateTimeFormatter.ofPattern("MM/dd/uuuu").withResolverStyle(java.time.format.ResolverStyle.STRICT);
        JTextField fTask = new JTextField();
        JComboBox<String> fSubj = new JComboBox<>(blockSubjects().toArray(new String[0]));
        JTextField fDue = new JTextField(LocalDate.now().plusDays(1).format(dueFmt));
        JComboBox<String> fPri = new JComboBox<>(new String[]{"High", "Medium", "Low"});
        fPri.setSelectedItem("Medium");
        JPanel fields = new JPanel(new GridLayout(1, 4, 14, 0));
        fields.setOpaque(false);
        fields.setAlignmentX(Component.LEFT_ALIGNMENT);
        fields.add(formField("Task", fTask));
        fields.add(formField("Subject", fSubj));
        fields.add(formField("Due date (MM/dd/yyyy)", fDue));
        fields.add(formField("Priority", fPri));
        fields.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        addCard.add(fields);
        addCard.add(Box.createVerticalStrut(5));
        JButton add = btn("Add task", true);
        Runnable doAdd = () -> {

            String name = fTask.getText().trim();

            if (name.isEmpty()) {
                warn("Please type the task name.");
                fTask.requestFocusInWindow();
                return;
            }

            // Check if a subject is selected
            Object selectedSubject = fSubj.getSelectedItem();

            if (selectedSubject == null) {
                warn("No subjects available for your block schedule.");
                return;
            }

            String subject = selectedSubject.toString();

            // Get priority
            String priority = String.valueOf(fPri.getSelectedItem());

            // Validate due date
            LocalDate d;

            try {
                d = LocalDate.parse(fDue.getText().trim(), dueFmt);
            } catch (Exception ex) {
                warn("Invalid date. Use MM/dd/yyyy, e.g. "
                + LocalDate.now().plusDays(1).format(dueFmt));
                return;
            }

            if (d.isBefore(LocalDate.now())) {
                warn("The due date cannot be in the past. Please choose today or a later date.");
                fDue.requestFocusInWindow();
                return;
            }

            // Save task to MySQL
            if (addTaskToDatabase(name, subject, d, priority)) {

                // Reload tasks from database
                tasks.clear();
                tasks.addAll(loadTasksFromDatabase());

                // Clear input fields
                fTask.setText("");
                fDue.setText(LocalDate.now().plusDays(1).format(dueFmt));
                fPri.setSelectedItem("Medium");

                // Refresh task list
                refresh[0].run();
            }
        };

        add.addActionListener(e -> doAdd.run());
        fTask.addActionListener(e -> doAdd.run());

        addCard.add(add);
        addRow(body, addCard);

        JPanel tasksCard = card();
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.setAlignmentX(Component.LEFT_ALIGNMENT);
        head.add(lbl("Tasks", new Font("SansSerif", Font.BOLD, 14), COLOR_TEXT), BorderLayout.WEST);
        JPanel pills = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        pills.setOpaque(false);
        ButtonGroup bg = new ButtonGroup();
        for (String f : new String[]{"All", "Open", "Done"}) {
            JToggleButton b = new JToggleButton(f, f.equals("All")) {
                @Override
                protected void paintComponent(Graphics g) {
                    g.setColor(getBackground());
                    g.fillRect(0, 0, getWidth(), getHeight());
                    super.paintComponent(g);
                }
            };
            b.setFont(FONT_BOLD);
            b.setFocusPainted(false);
            b.setContentAreaFilled(false);
            b.setBorder(new CompoundBorder(new LineBorder(COLOR_LINE, 1, true), new EmptyBorder(6, 16, 6, 16)));
            b.addActionListener(e -> {
                filter[0] = f;
                refresh[0].run();
            });
            bg.add(b);
            filterBtns.add(b);
            pills.add(b);
        }
        head.add(pills, BorderLayout.EAST);
        head.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        tasksCard.add(head);
        tasksCard.add(Box.createVerticalStrut(8));
        tasksCard.add(list);
        refresh[0].run();
        tasksCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(tasksCard);

        return pageWrap("Study Planner", "Plan tasks by subject and due date", north(body));
    }


    JPanel taskRow(Task t, Runnable refresh) {
        JPanel r = new JPanel(new BorderLayout(8, 0));
        r.setOpaque(false);
        r.setAlignmentX(Component.LEFT_ALIGNMENT);
        r.setBorder(new CompoundBorder(
        new MatteBorder(0, 0, 1, 0, COLOR_LINE),
        new EmptyBorder(3, 0, 3, 0)
        ));

        JCheckBox cb = new JCheckBox(
        t.done ? "<html><strike>" + esc(t.title) + "</strike></html>" : t.title,
        t.done
        );

        cb.setOpaque(false);
        cb.setFont(FONT_BOLD);
        cb.setFocusPainted(false);

        // Update task status in MySQL
        cb.addActionListener(e -> {
            boolean newStatus = cb.isSelected();

            if (updateTaskStatusInDatabase(t.taskId, newStatus)) {
                tasks.clear();
                tasks.addAll(loadTasksFromDatabase());
                refresh.run();
            } else {
                cb.setSelected(t.done);
            }
        });

        JPanel left = vbox();
        left.add(cb);

        JLabel sub = lbl(
        "   " + t.subject + " \u00B7 " + t.priority + " priority",
        FONT_SMALL,
        COLOR_TEXT_MUTED
        );

        left.add(sub);
        r.add(left, BorderLayout.CENTER);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        right.setOpaque(false);
        right.add(dueBadge(t));

        JButton edit = btn("Edit", false);

        edit.addActionListener(e -> {

            JTextField editTask = new JTextField(t.title);

            JComboBox<String> editSubject =
            new JComboBox<>(blockSubjects().toArray(new String[0]));

            editSubject.setSelectedItem(t.subject);

            JTextField editDue = new JTextField(
            t.due == null ? "" :
            t.due.format(DateTimeFormatter.ofPattern("MM/dd/uuuu"))
            );

            JComboBox<String> editPriority =
            new JComboBox<>(new String[]{"High", "Medium", "Low"});

            editPriority.setSelectedItem(t.priority);

            JPanel panel = new JPanel(new GridLayout(0, 1, 5, 5));

            panel.add(new JLabel("Task"));
            panel.add(editTask);

            panel.add(new JLabel("Subject"));
            panel.add(editSubject);

            panel.add(new JLabel("Due date (MM/dd/yyyy)"));
            panel.add(editDue);

            panel.add(new JLabel("Priority"));
            panel.add(editPriority);

            int choice = JOptionPane.showConfirmDialog(
            this,
            panel,
            "Edit Task",
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE
            );

            if (choice == JOptionPane.OK_OPTION) {

                String name = editTask.getText().trim();

                if (name.isEmpty()) {
                    warn("Please enter a task name.");
                    return;
                }

                LocalDate due;

                try {
                    due = LocalDate.parse(
                    editDue.getText().trim(),
                    DateTimeFormatter.ofPattern("MM/dd/uuuu")
                    .withResolverStyle(java.time.format.ResolverStyle.STRICT)
                    );
                } catch (Exception ex) {
                    warn("Invalid date. Use MM/dd/yyyy.");
                    return;
                }

                // A past date is allowed only if the task's existing date was left unchanged.
                if (due.isBefore(LocalDate.now()) && !due.equals(t.due)) {
                    warn("The due date cannot be in the past. Please choose today or a later date.");
                    return;
                }

                String subject = String.valueOf(editSubject.getSelectedItem());
                String priority = String.valueOf(editPriority.getSelectedItem());

                if (editTaskInDatabase(t.taskId, name, subject, due, priority)) {

                    tasks.clear();
                    tasks.addAll(loadTasksFromDatabase());

                    refresh.run();
                }
            }
        });

        right.add(edit);

        JButton del = btn("Delete", false);
        del.setForeground(COLOR_PRIMARY);

        // Delete task from MySQL
        del.addActionListener(e -> {
            int c = JOptionPane.showConfirmDialog(
            this,
            "Delete \"" + t.title + "\"?",
            "Delete task",
            JOptionPane.YES_NO_OPTION
            );

            if (c == JOptionPane.YES_OPTION) {

                if (deleteTaskFromDatabase(t.taskId)) {
                    tasks.clear();
                    tasks.addAll(loadTasksFromDatabase());
                    refresh.run();
                }
            }
        });

        right.add(del);
        r.add(right, BorderLayout.EAST);

        r.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));

        return r;
    }

    String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    // ====================== FACULTY FINDER ======================
    JComponent finderPage() {
        JPanel body = vbox();


        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filters.setOpaque(false);
        JTextField search = new JTextField(20);
        search.setToolTipText("Search by name, department or email");
        Set<String> depts = new TreeSet<>();
        for (String[] f : faculty) {
            depts.add(f[2]);
        }
        JComboBox<String> deptBox = new JComboBox<>();
        deptBox.addItem("All departments");
        for (String d : depts) {
            deptBox.addItem(d);
        }
        JComboBox<String> methodBox = new JComboBox<>(
        new String[]{
            "Any method",
            "Google Meet",
            "Microsoft Teams",
            "Messenger"
        }
        );
        filters.add(new JLabel("Search:"));
        filters.add(search);
        filters.add(deptBox);
        filters.add(methodBox);
        addRow(body, filters);

        JPanel grid = new JPanel(new GridLayout(0, 3, 10, 10));
        grid.setOpaque(false);
        JLabel empty = lbl("No professors match your search.", FONT_NORMAL, COLOR_TEXT_MUTED);

        Runnable refresh = () -> {
            grid.removeAll();
            String q = search.getText().trim().toLowerCase();
            int n = 0;
            for (String[] f : faculty) {
                if (!q.isEmpty() && !(f[0].toLowerCase().contains(q) || f[2].toLowerCase().contains(q) || f[3].toLowerCase().contains(q))) {
                    continue;
                }
                if (deptBox.getSelectedIndex() > 0 && !f[2].equals(deptBox.getSelectedItem())) {
                    continue;
                }
                if (methodBox.getSelectedIndex() > 0 && !f[4].equals(methodBox.getSelectedItem())) {
                    continue;
                }
                grid.add(facultyCard(f));
                n++;
            }
            while (n > 0 && n % 3 != 0) {
                JPanel filler = new JPanel();
                filler.setOpaque(false);
                grid.add(filler);
                n++;
            }
            empty.setVisible(n == 0);
            grid.revalidate();
            grid.repaint();
        };
        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) {
                refresh.run();
            }

            public void removeUpdate(DocumentEvent e) {
                refresh.run();
            }

            public void changedUpdate(DocumentEvent e) {
                refresh.run();
            }
        });
        deptBox.addActionListener(e -> refresh.run());
        methodBox.addActionListener(e -> refresh.run());
        refresh.run();

        JPanel gridWrap = new JPanel(new BorderLayout());
        gridWrap.setOpaque(false);
        gridWrap.setAlignmentX(Component.LEFT_ALIGNMENT);
        gridWrap.add(grid, BorderLayout.NORTH);
        gridWrap.add(empty, BorderLayout.CENTER);
        body.add(gridWrap);

        return pageWrap("Faculty Finder", "Find professors and the best way to reach them", north(body));
    }

    // ====================== STUDENT REPRESENTATIVE FINDER ======================
    JComponent studentRepFinderPage() {

        JPanel body = vbox();

        // This finder is intended for the Professor role.
        if (!isProf() || currentUserId <= 0) {
            return pageWrap(
            "Access Denied",
            "This page is only available to logged-in professors",
            north(vbox())
            );
        }

        // Load all Student Representatives from MySQL
        List<String[]> representatives = new ArrayList<>();

        // In the supplied roster, the representative account is identified by
        // the populated students.user_id value. Some designated reps still have
        // role='student' in users, so filtering only users.role hides them.
        // Join by user_id and use each representative student's own block_id.
        String sql =
        "SELECT u.user_Id, u.name, u.email, " +
        "s.student_id, s.pup_email, b.block_name " +
        "FROM students s " +
        "INNER JOIN users u ON u.user_Id = s.user_id " +
        "LEFT JOIN blocks b ON b.block_id = s.block_id " +
        "WHERE s.user_id IS NOT NULL " +
        "AND LOWER(u.role) = 'student representative' " +
        "ORDER BY b.block_name, u.name";

        try (Connection conn = database.getConnection();
        PreparedStatement pst = conn.prepareStatement(sql);
        ResultSet rs = pst.executeQuery()) {

            while (rs.next()) {

                representatives.add(new String[]{
                    String.valueOf(rs.getInt("user_Id")),
                    rs.getString("name"),
                    rs.getString("email"),
                    rs.getString("student_id") == null
                    ? "Not linked" : rs.getString("student_id"),
                    rs.getString("pup_email") == null
                    ? "" : rs.getString("pup_email"),
                    rs.getString("block_name") == null
                    ? "No block assigned" : rs.getString("block_name")
                });
            }

        } catch (SQLException ex) {
            ex.printStackTrace();
            warn("Unable to load Student Representatives: " + ex.getMessage());
        }

        // === SEARCH AND FILTERS ===
        JPanel filters = new JPanel(
        new FlowLayout(FlowLayout.LEFT, 8, 0)
        );
        filters.setOpaque(false);

        JTextField search = new JTextField(20);
        search.setToolTipText(
        "Search by name, student number, email or block"
        );

        Set<String> blocks = new TreeSet<>();

        for (String[] rep : representatives) {
            blocks.add(rep[5]);
        }

        JComboBox<String> blockBox = new JComboBox<>();
        blockBox.addItem("All blocks");

        for (String block : blocks) {
            blockBox.addItem(block);
        }

        filters.add(new JLabel("Search:"));
        filters.add(search);
        filters.add(blockBox);

        addRow(body, filters);

        // === REPRESENTATIVE CARDS ===
        JPanel grid = new JPanel(
        new GridLayout(0, 3, 10, 10)
        );
        grid.setOpaque(false);

        JLabel empty = lbl(
        "No Student Representatives found.",
        FONT_NORMAL,
        COLOR_TEXT_MUTED
        );

        Runnable refresh = () -> {

            grid.removeAll();

            String q = search.getText().trim().toLowerCase();
            int count = 0;

            for (String[] rep : representatives) {

                String searchable =
                (rep[1] + " " +
                rep[2] + " " +
                rep[3] + " " +
                rep[4] + " " +
                rep[5]).toLowerCase();

                if (!q.isEmpty() && !searchable.contains(q)) {
                    continue;
                }

                if (blockBox.getSelectedIndex() > 0
                && !rep[5].equals(blockBox.getSelectedItem())) {
                    continue;
                }

                grid.add(studentRepCard(rep));
                count++;
            }

            empty.setVisible(count == 0);

            grid.revalidate();
            grid.repaint();
        };

        search.getDocument().addDocumentListener(new DocumentListener() {

            public void insertUpdate(DocumentEvent e) {
                refresh.run();
            }

            public void removeUpdate(DocumentEvent e) {
                refresh.run();
            }

            public void changedUpdate(DocumentEvent e) {
                refresh.run();
            }
        });

        blockBox.addActionListener(e -> refresh.run());

        refresh.run();

        JPanel gridWrap = new JPanel(new BorderLayout());
        gridWrap.setOpaque(false);
        gridWrap.setAlignmentX(Component.LEFT_ALIGNMENT);

        gridWrap.add(grid, BorderLayout.NORTH);
        gridWrap.add(empty, BorderLayout.CENTER);

        body.add(gridWrap);

        return pageWrap(
        "Student Representative Finder",
        "Find and contact Student Representatives across all blocks",
        north(body)
        );
    }
    JPanel studentRepCard(String[] rep) {

        JPanel c = new JPanel(new BorderLayout(10, 0));
        c.setBackground(Color.WHITE);

        c.setBorder(
        new CompoundBorder(
        new LineBorder(COLOR_LINE, 1, true),
        new EmptyBorder(12, 12, 12, 12)
        )
        );

        // Avatar
        JLabel av = new JLabel(initials(rep[1]), JLabel.CENTER);
        av.setOpaque(true);
        av.setBackground(new Color(0xF6, 0xD5, 0xDB));
        av.setForeground(COLOR_PRIMARY);
        av.setFont(FONT_BOLD);
        av.setPreferredSize(new Dimension(40, 40));

        JPanel avw = new JPanel(new BorderLayout());
        avw.setOpaque(false);
        avw.add(av, BorderLayout.NORTH);

        c.add(avw, BorderLayout.WEST);

        // Representative information
        JPanel mid = vbox();

        mid.add(lbl(rep[1], FONT_BOLD, COLOR_TEXT));

        mid.add(lbl(
        rep[5],
        FONT_SMALL,
        COLOR_TEXT_MUTED
        ));

        mid.add(Box.createVerticalStrut(5));

        JPanel bw = new JPanel(
        new FlowLayout(FlowLayout.LEFT, 4, 0)
        );
        bw.setOpaque(false);
        bw.setAlignmentX(Component.LEFT_ALIGNMENT);

        bw.add(badge(
        "Student Representative",
        COLOR_RED_BG,
        COLOR_PRIMARY
        ));

        mid.add(bw);

        mid.add(Box.createVerticalStrut(5));

        mid.add(lbl(
        "Student ID: " + rep[3],
        FONT_SMALL,
        COLOR_TEXT
        ));

        mid.add(lbl(
        rep[4].isEmpty() ? "No PUP email provided" : rep[4],
        FONT_SMALL,
        COLOR_TEXT_MUTED
        ));

        mid.add(Box.createVerticalStrut(8));

        // Message button
        JButton msg = btn("Message", true);
        msg.setFont(FONT_SMALL);

        msg.addActionListener(e -> messageStudentRep(rep));

        JPanel btnRow = new JPanel(
        new FlowLayout(FlowLayout.LEFT, 6, 0)
        );

        btnRow.setOpaque(false);
        btnRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnRow.add(msg);

        mid.add(btnRow);

        c.add(mid, BorderLayout.CENTER);

        return c;
    }
    void messageStudentRep(String[] rep) {
        if (!isProf() || currentUserId <= 0) {
            warn("Only logged-in professors can message representatives.");
            return;
        }
        try {
            int receiverId = Integer.parseInt(rep[0]);
            if (receiverId <= 0 || receiverId == currentUserId) {
                warn("This representative account cannot be messaged.");
                return;
            }
            openChat(receiverId, rep[1]);
        } catch (NumberFormatException ex) {
            warn("Invalid representative account information.");
        }
    }

    String initials(String name) {
        String n = name.replace("Prof. ", "");
        String[] p = n.split(" ");
        return ("" + p[0].charAt(0) + p[p.length - 1].charAt(0)).toUpperCase();
    }

    JPanel facultyCard(String[] f) {
        JPanel c = new JPanel(new BorderLayout(10, 0));
        c.setBackground(Color.WHITE);
        c.setBorder(new CompoundBorder(new LineBorder(COLOR_LINE, 1, true), new EmptyBorder(12, 12, 12, 12)));

        JLabel av = new JLabel(initials(f[0]), JLabel.CENTER);
        av.setOpaque(true);
        av.setBackground(new Color(0xF6, 0xD5, 0xDB));
        av.setForeground(COLOR_PRIMARY);
        av.setFont(FONT_BOLD);
        av.setPreferredSize(new Dimension(40, 40));
        JPanel avw = new JPanel(new BorderLayout());
        avw.setOpaque(false);
        avw.add(av, BorderLayout.NORTH);
        c.add(avw, BorderLayout.WEST);

        JPanel mid = vbox();
        boolean me = isProf() && f[0].equals(profName);
        mid.add(lbl("Prof. " + f[0] + (me ? "  (You)" : ""), FONT_BOLD, COLOR_TEXT));
        mid.add(lbl(f[2], FONT_SMALL, COLOR_TEXT_MUTED));
        mid.add(Box.createVerticalStrut(4));

        String availability = workloadStatus(f);

        boolean isAvailable = "Available".equals(availability);
        boolean isAtLimit = "At Weekly Limit".equals(availability);

        Color availabilityBg = isAvailable
        ? COLOR_GREEN_BG
        : (isAtLimit ? COLOR_RED_BG : COLOR_YELLOW_BG);

        Color availabilityFg = isAvailable
        ? COLOR_GREEN
        : (isAtLimit ? COLOR_PRIMARY : COLOR_YELLOW);

        double remainingHours = facultyRemainingHours(f);

        String statusLabel;
        if (isAvailable) {
            statusLabel = "AVAILABLE";
        } else if (isAtLimit) {
            statusLabel = "AT WEEKLY LIMIT";
        } else {
            statusLabel = "LIMITED";
        }


        JPanel statusBox = new JPanel(new BorderLayout(8, 0));
        statusBox.setOpaque(true);
        statusBox.setBackground(availabilityBg);
        statusBox.setBorder(new CompoundBorder(new LineBorder(availabilityFg, 1, true), new EmptyBorder(6, 9, 6, 9)));
        statusBox.add(lbl(statusLabel, new Font("SansSerif", Font.BOLD, 11), availabilityFg), BorderLayout.WEST);
        String remainingText = remainingHours < -0.001
        ? workloadHours(Math.abs(remainingHours)) + " hrs over"
        : workloadHours(Math.max(0, remainingHours)) + " hrs remaining";
        statusBox.add(lbl(remainingText, new Font("SansSerif", Font.BOLD, 11), availabilityFg), BorderLayout.EAST);
        statusBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        statusBox.setMaximumSize(new Dimension(360, 34));
        mid.add(statusBox);
        mid.add(Box.createVerticalStrut(5));
        JPanel bw = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        bw.setOpaque(false);
        bw.setAlignmentX(Component.LEFT_ALIGNMENT);
        bw.add(badge(f[4], COLOR_RED_BG, COLOR_PRIMARY));
        bw.add(badge(f[5], new Color(0xEE, 0xE9, 0xE9), COLOR_TEXT_MUTED));
        mid.add(bw);
        mid.add(Box.createVerticalStrut(5));
        mid.add(lbl(f[6], FONT_SMALL, COLOR_TEXT));
        mid.add(Box.createVerticalStrut(6));
        JButton det = btn("View details", false);
        det.setFont(FONT_SMALL);
        det.addActionListener(e -> facultyDetails(f));
        // Student Rep: "Message" sits right beside "View details"
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        btnRow.setOpaque(false);
        btnRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnRow.add(det);
        if (isRep()) {
            JButton msg = btn("Message", true);
            msg.setFont(FONT_SMALL);
            msg.addActionListener(e -> messageProf(f));
            btnRow.add(msg);
        }
        mid.add(btnRow);
        c.add(mid, BorderLayout.CENTER);
        return c;
    }



    void messageProf(String[] f) {
        if (currentUserId <= 0) {
            warn("Unable to identify your account. Please log in again.");
            return;
        }
        if (!isRep()) {
            warn("Only Student Representatives can message professors.");
            return;
        }

        String sql = "SELECT user_id FROM faculty WHERE faculty_id = ?";
        try (Connection conn = database.getConnection();
        PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setInt(1, Integer.parseInt(f[11]));
            try (ResultSet rs = pst.executeQuery()) {
                if (!rs.next()) {
                    warn("Professor account was not found.");
                    return;
                }
                int receiverId = rs.getInt("user_id");
                if (rs.wasNull() || receiverId <= 0) {
                    warn("This professor does not have a linked user account.");
                    return;
                }
                openChat(receiverId, "Prof. " + f[0]);
            }
        } catch (NumberFormatException ex) {
            warn("Invalid professor information.");
        } catch (SQLException ex) {
            ex.printStackTrace();
            warn("Database error while opening conversation: " + ex.getMessage());
        }
    }


    // ====================== OPEN CHAT ======================

    void openChat(int personId, String personName) {
        if (currentUserId <= 0 || personId <= 0 || personId == currentUserId) {
            warn("Unable to open this conversation.");
            return;
        }

        final JDialog chat = new JDialog(this, "Chat with " + personName, true);
        chat.setSize(900, 600);
        chat.setMinimumSize(new Dimension(650, 450));
        chat.setLocationRelativeTo(this);
        chat.setLayout(new BorderLayout(10, 10));

        JPanel heading = new JPanel(new BorderLayout());
        heading.setBackground(COLOR_PRIMARY);
        heading.setBorder(new EmptyBorder(12, 16, 12, 16));

        JLabel title = new JLabel(personName);
        title.setForeground(Color.WHITE);
        title.setFont(FONT_BOLD);

        heading.add(title, BorderLayout.WEST);
        chat.add(heading, BorderLayout.NORTH);

        JPanel chatMessages = new JPanel();
        chatMessages.setLayout(new BoxLayout(chatMessages, BoxLayout.Y_AXIS));
        chatMessages.setBackground(COLOR_BG);
        chatMessages.setBorder(new EmptyBorder(12, 12, 12, 12));

        JScrollPane scroll = new JScrollPane(chatMessages);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        chat.add(scroll, BorderLayout.CENTER);

        JTextField input = new JTextField();
        input.setFont(FONT_NORMAL);

        JButton send = btn("Send", true);

        JPanel composer = new JPanel(new BorderLayout(8, 0));
        composer.setBorder(new EmptyBorder(10, 12, 12, 12));
        composer.setBackground(Color.WHITE);
        composer.add(input, BorderLayout.CENTER);
        composer.add(send, BorderLayout.EAST);

        chat.add(composer, BorderLayout.SOUTH);

        Runnable reload = () -> {
            loadChatMessages(chatMessages, personId, chat);
            chatMessages.revalidate();
            chatMessages.repaint();

            SwingUtilities.invokeLater(() ->
            scroll.getVerticalScrollBar().setValue(
            scroll.getVerticalScrollBar().getMaximum()
            )
            );
        };

        Runnable sendMessage = () -> {
            String message = input.getText().trim();

            if (message.isEmpty()) {
                warn("Message can't be empty.");
                return;
            }

            String sql = "INSERT INTO messages "
            + "(sender_id, receiver_id, message) "
            + "VALUES (?, ?, ?)";

            try (Connection conn = database.getConnection();
            PreparedStatement pst = conn.prepareStatement(sql)) {

                pst.setInt(1, currentUserId);
                pst.setInt(2, personId);
                pst.setString(3, message);
                pst.executeUpdate();

                logActivity("Message sent");
                createMessageNotification(personId, currentUserName, message);

                input.setText("");
                reload.run();

            } catch (SQLException ex) {
                ex.printStackTrace();
                warn("Unable to send message: " + ex.getMessage());
            }
        };

        send.addActionListener(e -> sendMessage.run());
        input.addActionListener(e -> sendMessage.run());

        reload.run();
        chat.setVisible(true);
    }


    // ====================== LOAD CHAT MESSAGES ======================

    void loadChatMessages(JPanel chatMessages, int personId, JDialog chat) {

        chatMessages.removeAll();

        String sql =
        "SELECT message_id, sender_id, message, sent_at FROM messages "
        + "WHERE (sender_id = ? AND receiver_id = ?) "
        + "OR (sender_id = ? AND receiver_id = ?) "
        + "ORDER BY sent_at ASC, message_id ASC";

        int count = 0;

        try (Connection conn = database.getConnection();
        PreparedStatement pst = conn.prepareStatement(sql)) {

            pst.setInt(1, currentUserId);
            pst.setInt(2, personId);
            pst.setInt(3, personId);
            pst.setInt(4, currentUserId);

            try (ResultSet rs = pst.executeQuery()) {

                while (rs.next()) {
                    count++;

                    boolean mine = rs.getInt("sender_id") == currentUserId;
                    String message = rs.getString("message");

                    Timestamp sentAt = rs.getTimestamp("sent_at");

                    String dateText = sentAt == null ? "" : sentAt.toLocalDateTime().format(
                    DateTimeFormatter.ofPattern("MMM d, yyyy"));

                    JPanel bubble = new JPanel();
                    bubble.setLayout(new BoxLayout(bubble, BoxLayout.Y_AXIS));
                    bubble.setBackground(
                    mine ? new Color(0xF6, 0xD5, 0xDB) : new Color(0xEE, 0xE9, 0xE9)
                    );

                    bubble.setBorder(new CompoundBorder(
                    new LineBorder(COLOR_LINE, 1, true),
                    new EmptyBorder(4, 9, 4, 9)
                    ));

                    JTextArea text = new JTextArea(message);
                    text.setEditable(false);
                    text.setLineWrap(true);
                    text.setWrapStyleWord(true);
                    text.setOpaque(false);
                    text.setFont(FONT_NORMAL);
                    text.setForeground(COLOR_TEXT);
                    text.setColumns(55);
                    text.setRows(Math.min(6, Math.max(1, (message.length() / 55) + 1)));
                    text.setMaximumSize(
                    new Dimension(650, text.getPreferredSize().height)
                    );


                    bubble.add(text);

                    int side = mine ? FlowLayout.RIGHT : FlowLayout.LEFT;

                    // Message bubble
                    JPanel bubbleLine = new JPanel(new FlowLayout(side, 0, 0));
                    bubbleLine.setOpaque(false);
                    bubbleLine.add(bubble);

                    // Date below the bubble
                    JPanel dateLine = new JPanel(new FlowLayout(side, 2, 0));
                    dateLine.setOpaque(false);
                    dateLine.add(lbl(dateText, FONT_SMALL, COLOR_TEXT_MUTED));

                    // Group message and date
                    JPanel messageGroup = new JPanel();
                    messageGroup.setLayout(new BoxLayout(messageGroup, BoxLayout.Y_AXIS));
                    messageGroup.setOpaque(false);
                    messageGroup.add(bubbleLine);
                    messageGroup.add(dateLine);

                    // Add complete message group to chat
                    JPanel row = new JPanel(new FlowLayout(side, 0, 4));
                    row.setOpaque(false);
                    row.add(messageGroup);
                    row.setAlignmentX(Component.LEFT_ALIGNMENT);
                    row.setMaximumSize(new Dimension(
                    Integer.MAX_VALUE,
                    row.getPreferredSize().height
                    ));

                    chatMessages.add(row);

            }}
        } catch (SQLException ex) {
            ex.printStackTrace();
            chatMessages.add(lbl(
            "Unable to load chat: " + ex.getMessage(),
            FONT_NORMAL,
            COLOR_PRIMARY
            ));
        }

        if (count == 0) {
            chatMessages.add(lbl(
            "No messages yet. Send the first message below.",
            FONT_NORMAL,
            COLOR_TEXT_MUTED
            ));
        }

        chatMessages.revalidate();
        chatMessages.repaint();
    }


    // ====================== GET CHAT PERSON NAME ======================

    String personNameForChat(int personId) {

        String sql = "SELECT name FROM users WHERE user_Id = ?";

        try (Connection conn = database.getConnection();
        PreparedStatement pst = conn.prepareStatement(sql)) {

            pst.setInt(1, personId);

            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("name");
                }
            }

        } catch (SQLException ex) {
            ex.printStackTrace();
        }

        return "Other person";
    }


    // ====================== MESSAGE NOTIFICATION ======================

    void createMessageNotification(
    int receiverId,
    String senderName,
    String messageText
    ) {
        String sql =
        "INSERT INTO notifications "
        + "(user_id, title, message, notification_type) "
        + "VALUES (?, ?, ?, 'Message')";

        try (Connection conn = database.getConnection();
        PreparedStatement pst = conn.prepareStatement(sql)) {

            pst.setInt(1, receiverId);
            pst.setString(2, "New message from " + senderName);

            String preview = messageText == null ? "" : messageText.trim();

            if (preview.length() > 180) {
                preview = preview.substring(0, 177) + "...";
            }

            pst.setString(3, preview);
            pst.executeUpdate();

        } catch (SQLException ex) {
            ex.printStackTrace();
            warn(
            "Your message was sent, but its notification could not be saved.\n"
            + ex.getMessage()
            );
        }
    }



    void facultyDetails(String[] f) {
        StringBuilder sb = new StringBuilder();
        sb.append("Prof. ").append(f[0]).append("\n").append(f[1]).append(" \u00B7 ").append(f[2]).append("\n\n");
        sb.append("Email: ").append(f[3]).append("\n");
        sb.append("Preferred contact: ").append(f[4]).append("\n");
        sb.append("Typical reply: ").append(f[5]).append("\n");
        sb.append("Office hours: ").append(f[6]).append("\n");
        if (!f[7].isEmpty()) {
            sb.append("LinkedIn: ").append(f[7]).append("\n");
        }
        if (!f[8].isEmpty()) {
            sb.append("Other: ").append(f[8]).append("\n");
        }
        sb.append("\nTeaches:\n");
        boolean any = false;
        for (String[] c : schedule) {
            if (c[8].equals(f[0])) {
                sb.append("  \u2022 ").append(c[2]).append(" (").append(c[0]).append(", ").append(c[3]).append(" ").append(c[4]).append(")\n");
                any = true;
            }
        }
        if (!any) {
            sb.append("  (no classes assigned)\n");
        }
        JOptionPane.showMessageDialog(this, sb.toString(), "Faculty details", JOptionPane.PLAIN_MESSAGE);
    }

    JPanel commInfoCard() {
        JPanel c = cardWithTitle("Faculty communication information \u00B7 " + currentUserBlock);
        c.add(lbl("Professors teaching your block (visible to Student Representatives only)", FONT_SMALL, COLOR_TEXT_MUTED));
        c.add(Box.createVerticalStrut(6));
        String[] cols = {"Professor", "Subjects", "Reach via", "Best time", "Typical reply"};
        DefaultTableModel m = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int cc) {
                return false;
            }
        };
        List<String[]> profs = new ArrayList<>();
        for (String[] f : faculty) {
            StringBuilder subj = new StringBuilder();
            for (String[] s : schedule) {
                if (s[0].equals(currentUserBlock) && s[8].equals(f[0])) {
                    if (subj.length() > 0) {
                        subj.append(", ");
                    }
                    subj.append(s[2]);
                }
            }
            if (subj.length() > 0) {
                profs.add(f);
                m.addRow(new Object[]{f[0], subj.toString(), f[4], f[6], f[5]});
            }
        }

        JTable t = new JTable(m);
        styleTable(t);
        t.setPreferredScrollableViewportSize(
        new Dimension(400, Math.min(7, Math.max(1, m.getRowCount())) * 28)
        );

        JScrollPane sp = new JScrollPane(t);
        sp.setBorder(new LineBorder(COLOR_LINE));

        sp.setHorizontalScrollBarPolicy(
        JScrollPane.HORIZONTAL_SCROLLBAR_ALWAYS
        );

        sp.setVerticalScrollBarPolicy(
        JScrollPane.VERTICAL_SCROLLBAR_ALWAYS
        );

        c.add(sp);

        return c;
    }


    // ====================== FACULTY DATABASE ======================

    List<String[]> loadSchedules() {

        List<String[]> scheduleList = new ArrayList<>();

        String sql = "SELECT "
        + "s.schedule_id, "
        + "b.block_name, "
        + "sub.subject_code, "
        + "sub.subject_name, "
        + "s.day, "
        + "s.start_time, "
        + "s.end_time, "
        + "s.mode, "
        + "s.room, "
        + "f.name "
        + "FROM schedules s "
        + "INNER JOIN subjects sub "
        + "ON s.subject_Id = sub.subject_Id "
        + "INNER JOIN faculty f "
        + "ON s.faculty_Id = f.faculty_id "
        + "INNER JOIN blocks b "
        + "ON s.block_id = b.block_id "
        + "ORDER BY "
        + "FIELD(s.day, 'Monday', 'Tuesday', 'Wednesday', "
        + "'Thursday', 'Friday', 'Saturday'), "
        + "s.start_time";

        try (
        Connection conn = database.getConnection();
        PreparedStatement pst = conn.prepareStatement(sql);
        ResultSet rs = pst.executeQuery()
        ) {

            while (rs.next()) {

                String[] s = new String[10];

                s[9] = String.valueOf(rs.getInt("schedule_id"));
                s[0] = rs.getString("block_name");
                s[1] = rs.getString("subject_code");
                s[2] = rs.getString("subject_name");

                // Convert database day names to existing GUI format
                String day = rs.getString("day");
                s[3] = day.substring(0, 3);

                // Read MySQL TIME directly to avoid timezone conversion.
                java.time.LocalTime start =
                java.time.LocalTime.parse(rs.getString("start_time"));

                java.time.LocalTime end =
                java.time.LocalTime.parse(rs.getString("end_time"));

                java.time.format.DateTimeFormatter timeFormat =
                java.time.format.DateTimeFormatter.ofPattern("h:mm a", Locale.US);

                s[4] = start.format(timeFormat);
                s[5] = end.format(timeFormat);

                s[6] = rs.getString("mode");
                s[7] = rs.getString("room");
                s[8] = rs.getString("name");

                scheduleList.add(s);
            }

        } catch (SQLException e) {

            e.printStackTrace();

            JOptionPane.showMessageDialog(this,
            "Unable to load schedules: " + e.getMessage(),
            "Database Error",
            JOptionPane.ERROR_MESSAGE);
        }

        System.out.println("Schedules loaded: " + scheduleList.size());

        return scheduleList;
    }


    List<String[]> loadFaculty() {
        List<String[]> facultyList = new ArrayList<>();
        String sql = "SELECT faculty_id, name, faculty_rank, department, email, preferred_medium, "
        + "typical_reply, office_hours, linkedin, socials, employment_type, weekly_load_limit "
        + "FROM faculty ORDER BY name ASC";
        try (Connection conn = database.getConnection();
        PreparedStatement pst = conn.prepareStatement(sql);
        ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                String[] f = new String[12];
                f[0] = safe(rs.getString("name"));
                f[1] = safe(rs.getString("faculty_rank"));
                f[2] = safe(rs.getString("department"));
                f[3] = safe(rs.getString("email"));
                f[4] = safe(rs.getString("preferred_medium"));
                f[5] = safeDefault(rs.getString("typical_reply"), "Not specified");
                f[6] = safeDefault(rs.getString("office_hours"), "Not specified");
                f[7] = safe(rs.getString("linkedin"));
                f[8] = safe(rs.getString("socials"));
                f[9] = safeDefault(rs.getString("employment_type"), "Regular Instructor");
                f[10] = safeDefault(rs.getString("weekly_load_limit"), "40.00");
                f[11] = String.valueOf(rs.getInt("faculty_id"));
                facultyList.add(f);
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            warn("Could not load faculty from MySQL. Check that faculty profile columns exist.\n" + ex.getMessage());
        }
        return facultyList;
    }

    String safe(String value) { return value == null ? "" : value; }
    String safeDefault(String value, String fallback) { return value == null || value.trim().isEmpty() ? fallback : value; }

    List<String[]> loadUsers() {
        List<String[]> result = new ArrayList<>();
        // Scalar subqueries keep each users row to one result even if profile tables
        // contain multiple records linked to the same account.
        String sql = "SELECT u.user_Id, u.name, u.email, u.role, "
        + "(SELECT s.student_id FROM students s "
        + " WHERE s.user_id = u.user_Id ORDER BY s.student_id LIMIT 1) AS student_id, "
        + "(SELECT b.block_name FROM students s "
        + " LEFT JOIN blocks b ON b.block_id = s.block_id "
        + " WHERE s.user_id = u.user_Id ORDER BY s.student_id LIMIT 1) AS block_name "
        + "FROM users u "
        + "ORDER BY u.name";
        try (Connection conn = database.getConnection();
        PreparedStatement pst = conn.prepareStatement(sql);
        ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                String role = safe(rs.getString("role"));
                String displayRole = role.equalsIgnoreCase("student representative") ? "Student Representative"
                : role.isEmpty() ? "Unassigned" : role.substring(0, 1).toUpperCase(Locale.ROOT) + role.substring(1);
                result.add(new String[]{safe(rs.getString("name")), safe(rs.getString("email")),
                    displayRole, safe(rs.getString("student_id")),
                    safeDefault(rs.getString("block_name"), "—"), "Active",
                    String.valueOf(rs.getInt("user_Id"))});
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            warn("Could not load user accounts from MySQL.\n" + ex.getMessage());
        }
        return result;
    }


    // ====================== ANNOUNCEMENTS ======================

    JComponent announcementsPage() {
        JPanel body = vbox();

        for (String[] a : visibleAnnouncements()) {
            JPanel c = card();

            // Announcement title
            JLabel title = lbl(
            a[2],
            new Font("SansSerif", Font.BOLD, 14),
            COLOR_TEXT
            );
            title.setAlignmentX(Component.LEFT_ALIGNMENT);
            c.add(title);

            // Date posted
            JLabel date = lbl(
            a[4],
            FONT_SMALL,
            COLOR_TEXT_MUTED
            );
            c.add(date);

            c.add(Box.createVerticalStrut(6));

            // Announcement content
            JTextArea d = new JTextArea(a[3]);
            d.setLineWrap(true);
            d.setWrapStyleWord(true);
            d.setEditable(false);
            d.setOpaque(false);
            d.setFont(FONT_NORMAL);
            d.setAlignmentX(Component.LEFT_ALIGNMENT);

            c.add(d);
            addRow(body, c);
        }

        return pageWrap(
        "Announcements",
        "Latest news from the Registrar, your block and events",
        north(body)
        );
    }

    // ====================== ANNOUNCEMENTS DATABASE ======================

    List<String[]> loadAnnouncements() {
        List<String[]> result = new ArrayList<>();

        String sql =
        "SELECT announcement_id, user_id, title, content, created_at, " +
        "category, audience, announcement_date, pinned " +
        "FROM announcements " +
        "ORDER BY pinned DESC, created_at DESC";

        try (
        Connection conn = database.getConnection();
        PreparedStatement pst = conn.prepareStatement(sql);
        ResultSet rs = pst.executeQuery()
        ) {
            while (rs.next()) {
                String[] a = new String[9];

                // Keep these positions unchanged for the existing student page
                a[0] = String.valueOf(rs.getInt("announcement_id"));
                a[1] = String.valueOf(rs.getInt("user_id"));
                a[2] = rs.getString("title");
                a[3] = rs.getString("content");

                Timestamp createdAt = rs.getTimestamp("created_at");
                a[4] = createdAt != null ? createdAt.toString() : "";

                // Additional announcement fields
                a[5] = rs.getString("category");
                a[6] = rs.getString("audience");

                Date announcementDate = rs.getDate("announcement_date");
                a[7] = announcementDate != null
                ? announcementDate.toString()
                : "";

                a[8] = rs.getBoolean("pinned") ? "Yes" : "No";

                result.add(a);
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(
            this,
            "Unable to load announcements from MySQL.\n" + e.getMessage(),
            "Database Error",
            JOptionPane.ERROR_MESSAGE
            );
            e.printStackTrace();
        }

        return result;
    }

    // ====================== PROFILE ======================
    JComponent profilePage() {
        JPanel body = vbox();
        String roleLabel = isRep() ? "Student Representative" : (isStudent() ? "Student" : (isProf() ? "Professor" : "Admin"));

        JPanel info = card();
        JPanel head = new JPanel();
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        head.setOpaque(false);
        head.setAlignmentX(Component.LEFT_ALIGNMENT);

        head.add(lbl(
        formatDisplayName(currentUserName),
        new Font("SansSerif", Font.BOLD, 15),
        COLOR_TEXT
        ));

        head.add(badge(roleLabel, COLOR_RED_BG, COLOR_PRIMARY));

        info.add(head);
        info.add(Box.createVerticalStrut(5));
        if (isStudent() || isRep()) {
            info.add(infoLine("Email", currentUserEmail));
            info.add(infoLine("Student no.", currentStudentNo));
            info.add(infoLine("Block", currentUserBlock));
            info.add(infoLine("Program", "BS Information Technology"));
            info.add(infoLine("Phone", currentUserPhone));
            info.add(Box.createVerticalStrut(5));
            JButton edit = btn("Edit contact details", false);
            edit.addActionListener(e -> {
                String p = (String) JOptionPane.showInputDialog(
                this,
                "Phone number:",
                "Edit contact details",
                JOptionPane.PLAIN_MESSAGE,
                null,
                null,
                currentUserPhone
                );

                if (p == null) {
                    return;
                }

                p = p.trim();

if (!p.matches("[0-9]{11}")) {
    warn("Please enter a valid phone number (digits only, up to 11 digits).");
    return;
}

                if (saveStudentPhone(p)) {
                    showPage("Profile");
                    JOptionPane.showMessageDialog(
                    this,
                    "Phone number updated successfully!"
                    );
                }
            });
            info.add(edit);
        } else if (isProf()) {
            String[] fp = findFaculty(profName);

            info.add(infoLine("Email", fp != null ? fp[3] : currentUserEmail));
            info.add(infoLine("Rank", fp != null ? fp[1] : ""));
            info.add(infoLine("Department", fp != null ? fp[2] : "Information Technology"));
            info.add(infoLine("Preferred contact", fp != null ? fp[4] : ""));
            info.add(infoLine("Office hours", fp != null ? fp[6] : ""));

            info.add(Box.createVerticalStrut(5));

            JButton edit = btn("Edit contact details", false);
            edit.addActionListener(e -> {
                JDialog dialog = new JDialog(this, "Edit Faculty Profile", true);
                dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
                dialog.setContentPane(facultyEditCard());
                dialog.setSize(750, 520);
                dialog.setLocationRelativeTo(this);
                dialog.setVisible(true);
            });

            info.add(edit);

        } else {
            info.add(infoLine("Email", currentUserEmail));
            info.add(infoLine("Office", "Office of the Registrar"));
        }

        // LEFT COLUMN: Profile details and Reports
        JPanel leftColumn = vbox();
        leftColumn.add(info);

        if (isStudent() || isRep() || isProf()) {
            JPanel rc = cardWithTitle("Report an Issue");

            String reportDescription;

            if (isStudent()) {
                reportDescription = "Found a wrong schedule or faculty info? Report it to your student representative.";
            } else if (isRep()) {
                reportDescription = "Manage and review student reports submitted to your block.";
            } else {
                reportDescription = "Found an issue with your schedule or academic information? Submit a report to the Admin.";
            }

            rc.add(lbl(reportDescription, FONT_NORMAL, COLOR_TEXT_MUTED));
            rc.add(Box.createVerticalStrut(8));

            JButton b = btn(
            isRep() ? "Open Report Issue / Student Requests" : "Report Issue",
            true
            );

            b.addActionListener(e -> navigate("Report Issue"));
            rc.add(b);

            leftColumn.add(Box.createVerticalStrut(10));
            leftColumn.add(rc);
        }

        // RIGHT COLUMN: Notifications
        JPanel notifications = profileNotificationsCard();

        addRow(body, row2(leftColumn, notifications));

        return pageWrap(isProf() ? "My Faculty Profile" : "Profile", "Your account and access", north(body));
    }

    JPanel profileNotificationsCard() {
        JPanel panel = cardWithTitle("Notifications");
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);

        int unread = 0;
        String unreadSql = "SELECT COUNT(*) FROM notifications WHERE user_id = ? AND is_read = FALSE";
        try (Connection conn = database.getConnection();
        PreparedStatement pst = conn.prepareStatement(unreadSql)) {
            pst.setInt(1, currentUserId);
            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) unread = rs.getInt(1);
            }
        } catch (SQLException ex) {
            panel.add(lbl("Unable to load notifications. Please check the notifications table.\n" +
            ex.getMessage(), FONT_NORMAL, COLOR_PRIMARY));
            return panel;
        }

        JPanel heading = new JPanel(new BorderLayout(8, 0));
        heading.setOpaque(false);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel unreadLabel = lbl(unread == 1 ? "1 unread notification" : unread + " unread notifications",
        FONT_SMALL, unread > 0 ? COLOR_PRIMARY : COLOR_TEXT_MUTED);
        heading.add(unreadLabel, BorderLayout.WEST);

        // Compact burgundy refresh control instead of the old plain default button.
        JButton refresh = new JButton("↻  Refresh");
        refresh.setFont(FONT_SMALL);
        refresh.setForeground(COLOR_PRIMARY);
        refresh.setBackground(new Color(0xF8, 0xEA, 0xED));
        refresh.setOpaque(true);
        refresh.setFocusPainted(false);
        refresh.setBorder(new CompoundBorder(
        new LineBorder(new Color(0xE8, 0xC9, 0xD0), 1, true),
        new EmptyBorder(5, 10, 5, 10)));
        refresh.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        refresh.addActionListener(e -> showPage("Profile"));
        heading.add(refresh, BorderLayout.EAST);
        heading.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        panel.add(heading);
        panel.add(Box.createVerticalStrut(5));

        String sql = "SELECT notification_id, title, message, notification_type, is_read, created_at " +
        "FROM notifications WHERE user_id = ? ORDER BY created_at DESC, notification_id DESC LIMIT 5";
        int count = 0;
        try (Connection conn = database.getConnection();
        PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setInt(1, currentUserId);
            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    count++;
                    int notificationId = rs.getInt("notification_id");
                    boolean read = rs.getBoolean("is_read");
                    String title = rs.getString("title");
                    String message = rs.getString("message");
                    String type = rs.getString("notification_type");
                    Timestamp created = rs.getTimestamp("created_at");
                    String dateText = created == null ? "" : created.toLocalDateTime().format(
                    DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a"));

                    JPanel item = new JPanel();
                    item.setLayout(new BoxLayout(item, BoxLayout.Y_AXIS));
                    item.setOpaque(true);
                    item.setBackground(read ? COLOR_CARD : new Color(0xFC, 0xF5, 0xF6));
                    item.setAlignmentX(Component.LEFT_ALIGNMENT);
                    item.setBorder(new CompoundBorder(
                    new MatteBorder(0, 3, 0, 0, read ? COLOR_LINE : COLOR_PRIMARY),
                    new EmptyBorder(9, 11, 9, 10)));
                    item.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

                    JPanel itemHead = new JPanel(new BorderLayout(8, 0));
                    itemHead.setOpaque(false);
                    itemHead.setAlignmentX(Component.LEFT_ALIGNMENT);
                    JLabel titleLabel = lbl((read ? "" : "●  ") + (title == null ? "Notification" : title),
                    FONT_BOLD, read ? COLOR_TEXT : COLOR_PRIMARY);
                    itemHead.add(titleLabel, BorderLayout.CENTER);
                    JLabel typeLabel = lbl(type == null ? "" : type, FONT_SMALL, COLOR_TEXT_MUTED);
                    itemHead.add(typeLabel, BorderLayout.EAST);
                    item.add(itemHead);
                    item.add(Box.createVerticalStrut(2));
                    JLabel messageLabel = lbl(message == null ? "" : message, FONT_NORMAL, COLOR_TEXT_MUTED);
                    messageLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
                    item.add(messageLabel);
                    item.add(Box.createVerticalStrut(3));

                    JPanel footer = new JPanel(new BorderLayout());
                    footer.setOpaque(false);
                    footer.setAlignmentX(Component.LEFT_ALIGNMENT);
                    footer.add(lbl(dateText, FONT_SMALL, COLOR_TEXT_MUTED), BorderLayout.WEST);
                    if (!read) {
                        JButton markRead = new JButton("Mark as read");
                        markRead.setFont(FONT_SMALL.deriveFont(Font.BOLD));
                        markRead.setForeground(Color.WHITE);
                        markRead.setBackground(COLOR_PRIMARY);
                        markRead.setOpaque(true);
                        markRead.setFocusPainted(false);
                        markRead.setBorderPainted(false);
                        markRead.setContentAreaFilled(true);
                        markRead.setBorder(new EmptyBorder(6, 12, 6, 12));
                        markRead.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                        markRead.addActionListener(e -> {
                            String update = "UPDATE notifications SET is_read = TRUE WHERE notification_id = ? AND user_id = ?";
                            try (Connection c = database.getConnection();
                            PreparedStatement u = c.prepareStatement(update)) {
                                u.setInt(1, notificationId);
                                u.setInt(2, currentUserId);
                                u.executeUpdate();
                                showPage("Profile");
                            } catch (SQLException ex) {
                                ex.printStackTrace();
                                warn("Unable to mark notification as read: " + ex.getMessage());
                            }
                        });
                        footer.add(markRead, BorderLayout.EAST);
                    }
                    item.add(footer);
                    panel.add(item);
                    panel.add(Box.createVerticalStrut(4));
                }
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            panel.add(lbl("Unable to load notifications: " + ex.getMessage(), FONT_NORMAL, COLOR_PRIMARY));
        }
        if (count == 0) {
            JLabel empty = lbl("You're all caught up. No notifications yet.", FONT_NORMAL, COLOR_TEXT_MUTED);
            empty.setAlignmentX(Component.LEFT_ALIGNMENT);
            panel.add(empty);
        }
        return panel;
    }

    JPanel infoLine(String k, String v) {
        JPanel p = new JPanel(new GridLayout(1, 2));
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(lbl(k, FONT_NORMAL, COLOR_TEXT_MUTED));
        p.add(lbl(v, FONT_NORMAL, COLOR_TEXT));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        return p;
    }

    JCheckBox checkbox(String text, boolean sel) {
        JCheckBox c = new JCheckBox(text, sel);
        c.setOpaque(false);
        c.setFont(FONT_NORMAL);
        c.setFocusPainted(false);
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }


    boolean saveStudentPhone(String phone) {
        String sql = "UPDATE students SET phone = ? WHERE user_id = ?";

        try (Connection conn = database.getConnection();
        PreparedStatement pst = conn.prepareStatement(sql)) {

            pst.setString(1, phone);
            pst.setInt(2, currentUserId);

            int updated = pst.executeUpdate();

            if (updated == 0) {
                warn("No student record is linked to this account.");
                return false;
            }

            currentUserPhone = phone;
            return true;

        } catch (SQLException ex) {
            ex.printStackTrace();
            warn("Unable to save phone number.\n" + ex.getMessage());
            return false;
        }
    }



    // ====================== MY FACULTY PROFILE ======================

    JPanel facultyEditCard() {
        String[] me = findFaculty(profName);
        JPanel c = card();

        c.add(lbl("Edit faculty profile (visible in Faculty Finder)",
        new Font("SansSerif", Font.BOLD, 14), COLOR_TEXT));
        c.add(Box.createVerticalStrut(10));

        if (me == null) {
            c.add(lbl("No faculty profile found. Please contact the Admin.",
            FONT_NORMAL, COLOR_TEXT_MUTED));
            return c;
        }

        double ownScheduled = scheduledWeeklyHours(me[0]);
        double ownLimit = facultyWeeklyLimit(me);
        double ownRemaining = ownLimit - ownScheduled;

        c.add(lbl("Weekly workload: " + workloadHours(ownScheduled)
        + " / " + workloadHours(ownLimit)
        + " hours · " + workloadHours(ownRemaining)
        + " hours remaining",
        FONT_BOLD,
        ownRemaining < -0.001 ? COLOR_PRIMARY : COLOR_TEXT));

        c.add(Box.createVerticalStrut(12));

        // Admin-managed information (read-only)
        JPanel accountInfo = new JPanel(new GridLayout(0, 2, 14, 8));
        accountInfo.setOpaque(false);
        accountInfo.setAlignmentX(Component.LEFT_ALIGNMENT);

        accountInfo.add(formField("Full name",
        new JLabel(me[0])));
        accountInfo.add(formField("Academic rank",
        new JLabel(me[1])));
        accountInfo.add(formField("Department",
        new JLabel(me[2])));
        accountInfo.add(formField("Email",
        new JLabel(me[3])));
        accountInfo.add(formField("Employment type",
        new JLabel(me[9])));
        accountInfo.add(formField("Weekly load limit",
        new JLabel(me[10] + " hours")));

        c.add(accountInfo);
        c.add(Box.createVerticalStrut(16));

        // Faculty-editable information
        c.add(lbl("Contact and Availability Information",
        FONT_BOLD, COLOR_TEXT));
        c.add(Box.createVerticalStrut(8));

        JComboBox<String> fMethod = new JComboBox<>(
        new String[]{"Email", "MS Teams", "Messenger", "Phone", "In-person"});
        fMethod.setEditable(true);
        fMethod.setSelectedItem(me[4]);

        JComboBox<String> fReply = new JComboBox<>(REPLY_TIMES);
        if (me[5] != null && !Arrays.asList(REPLY_TIMES).contains(me[5])) fReply.addItem(me[5]);
        fReply.setSelectedItem(me[5]);
        JTextField fOffice = new JTextField(me[6]);
        JTextField fLinked = new JTextField(me[7]);
        JTextField fSocial = new JTextField(me[8]);

        JPanel form = new JPanel(new GridLayout(0, 2, 14, 8));
        form.setOpaque(false);
        form.setAlignmentX(Component.LEFT_ALIGNMENT);

        form.add(formField("Preferred communication method", fMethod));
        form.add(formField("Typical reply time", fReply));
        form.add(formField("Office hours", fOffice));
        form.add(formField("LinkedIn URL", fLinked));
        form.add(formField("Other socials / contact links", fSocial));

        c.add(form);
        c.add(Box.createVerticalStrut(12));

        JButton save = btn("Save profile", true);

        save.addActionListener(e -> {
            String method = String.valueOf(fMethod.getSelectedItem()).trim();
            String reply = fReply.getSelectedItem() == null ? "" : fReply.getSelectedItem().toString().trim();
            String office = fOffice.getText().trim();
            String linkedin = fLinked.getText().trim();
            String socials = fSocial.getText().trim();

            if (method.isEmpty()) {
                warn("Please select a preferred communication method.");
                return;
            }

            if (office.isEmpty()) {
                warn("Please enter your office hours.");
                return;
            }

            String[] updated = Arrays.copyOf(me, 12);
            updated[4] = method;
            updated[5] = reply;
            updated[6] = office;
            updated[7] = linkedin;
            updated[8] = socials;

            if (!saveOwnFacultyProfileToDatabase(updated)) {
                return;
            }

            System.arraycopy(updated, 0, me, 0, 12);

            logActivity("Faculty contact and availability information updated.");
            info("Your faculty profile has been updated successfully.");

            Window window = SwingUtilities.getWindowAncestor(c);
            if (window != null) {
                window.dispose();
            }

            showPage("My Faculty Profile");
        });

        c.add(save);
        return c;
    }



    boolean saveOwnFacultyProfileToDatabase(String[] row) {
        String sql = "UPDATE faculty SET preferred_medium=?, typical_reply=?, "
        + "office_hours=?, linkedin=?, socials=? WHERE faculty_id=?";

        try (Connection conn = database.getConnection();
        PreparedStatement pst = conn.prepareStatement(sql)) {

            pst.setString(1, row[4]);
            pst.setString(2, row[5]);
            pst.setString(3, row[6]);
            pst.setString(4, row[7]);
            pst.setString(5, row[8]);
            pst.setInt(6, Integer.parseInt(row[11]));

            int changed = pst.executeUpdate();

            if (changed != 1) {
                warn("Faculty profile was not found. Please contact the Admin.");
                return false;
            }

            return true;

        } catch (SQLException | NumberFormatException ex) {
            ex.printStackTrace();
            warn("Could not save faculty profile.\n" + ex.getMessage());
            return false;
        }
    }

    JPanel formField(String label, JComponent field) {
        JPanel p = new JPanel(new BorderLayout(0, 3));
        p.setOpaque(false);
        p.add(lbl(label, FONT_SMALL, COLOR_TEXT_MUTED), BorderLayout.NORTH);
        p.add(field, BorderLayout.CENTER);
        return p;
    }
    // ====================== MESSAGES ======================


    JComponent messagesPage() {

        JPanel body = new JPanel(new BorderLayout(12, 0));
        body.setOpaque(false);

        // ================= LEFT: CONVERSATION LIST =================

        JPanel left = new JPanel(new BorderLayout(0, 8));
        left.setBackground(Color.WHITE);
        left.setBorder(new CompoundBorder(
        new LineBorder(COLOR_LINE),
        new EmptyBorder(10, 10, 10, 10)
        ));

        JPanel leftHeader = new JPanel(new BorderLayout());
        leftHeader.setOpaque(false);

        JLabel conversationTitle = lbl(
        "Conversations",
        FONT_BOLD,
        COLOR_TEXT
        );

        JButton refresh = btn("Refresh", false);

        leftHeader.add(conversationTitle, BorderLayout.WEST);
        leftHeader.add(refresh, BorderLayout.EAST);

        DefaultListModel<String> conversationModel =
        new DefaultListModel<>();

        JList<String> conversationList =
        new JList<>(conversationModel);

        conversationList.setSelectionMode(
        ListSelectionModel.SINGLE_SELECTION
        );

        conversationList.setFixedCellHeight(66);
        conversationList.setFont(FONT_NORMAL);

        Map<String, Integer> conversationIds =
        new LinkedHashMap<>();

        conversationList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
            JList<?> list,
            Object value,
            int index,
            boolean selected,
            boolean focus
            ) {
                super.getListCellRendererComponent(
                list, value, index, selected, false
                );

                String person = String.valueOf(value);

                setText("<html><b>" + person +
                "</b><br><font color='#776B6D'>Open conversation</font></html>");

                setFont(FONT_NORMAL);

                setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, COLOR_LINE),
                new EmptyBorder(8, 10, 8, 10)
                ));

                setBackground(
                selected
                ? new Color(0xF3, 0xD9, 0xDE)
                : Color.WHITE
                );

                setForeground(COLOR_TEXT);

                return this;
            }
        });

        JScrollPane leftScroll = new JScrollPane(conversationList);
        leftScroll.setBorder(null);
        leftScroll.getVerticalScrollBar().setUnitIncrement(16);

        left.add(leftHeader, BorderLayout.NORTH);
        left.add(leftScroll, BorderLayout.CENTER);
        left.setPreferredSize(new Dimension(300, 100));


        // ================= RIGHT: CHAT PANEL =================

        JPanel chat = new JPanel(new BorderLayout(0, 8));
        chat.setBackground(Color.WHITE);
        chat.setBorder(new CompoundBorder(
        new LineBorder(COLOR_LINE),
        new EmptyBorder(12, 14, 12, 14)
        ));

        JLabel chatTitle = lbl(
        "Select a conversation",
        new Font("SansSerif", Font.BOLD, 16),
        COLOR_TEXT
        );

        JPanel chatMessages = new JPanel();
        chatMessages.setLayout(
        new BoxLayout(chatMessages, BoxLayout.Y_AXIS)
        );
        chatMessages.setBackground(Color.WHITE);
        chatMessages.setBorder(new EmptyBorder(10, 5, 10, 5));

        JScrollPane chatScroll = new JScrollPane(chatMessages);
        chatScroll.setBorder(null);
        chatScroll.getViewport().setBackground(Color.WHITE);
        chatScroll.getVerticalScrollBar().setUnitIncrement(16);

        JTextField input = new JTextField();
        input.setFont(FONT_NORMAL);

        JButton send = btn("Send", true);
        send.setEnabled(false);
        input.setEnabled(false);

        JPanel composer = new JPanel(new BorderLayout(8, 0));
        composer.setOpaque(false);
        composer.add(input, BorderLayout.CENTER);
        composer.add(send, BorderLayout.EAST);

        chat.add(chatTitle, BorderLayout.NORTH);
        chat.add(chatScroll, BorderLayout.CENTER);
        chat.add(composer, BorderLayout.SOUTH);


        // ================= LOAD CONVERSATIONS FROM MYSQL =================

        Runnable loadConversations = () -> {

            String previouslySelected = conversationList.getSelectedValue();

            conversationModel.clear();
            conversationIds.clear();

            String oppositeRole = isProf()
            ? "STUDENT REPRESENTATIVE"
            : "PROFESSOR";

            String sql =
            "SELECT u.user_Id AS person_id, u.name AS person_name " +
            "FROM messages m " +
            "INNER JOIN users u ON u.user_Id = CASE " +
            "WHEN m.sender_id = ? THEN m.receiver_id " +
            "ELSE m.sender_id END " +
            "WHERE (m.sender_id = ? OR m.receiver_id = ?) " +
            "AND u.role = ? " +
            "GROUP BY u.user_Id, u.name " +
            "ORDER BY MAX(m.sent_at) DESC";

            try (Connection conn = database.getConnection();
            PreparedStatement pst = conn.prepareStatement(sql)) {

                pst.setInt(1, currentUserId);
                pst.setInt(2, currentUserId);
                pst.setInt(3, currentUserId);
                pst.setString(4, oppositeRole);

                try (ResultSet rs = pst.executeQuery()) {

                    while (rs.next()) {

                        int personId = rs.getInt("person_id");
                        String personName = rs.getString("person_name");

                        conversationIds.put(personName, personId);
                        conversationModel.addElement(personName);
                    }
                }

            } catch (SQLException ex) {
                ex.printStackTrace();
                warn("Unable to load conversations.\n" + ex.getMessage());
            }

            if (previouslySelected != null &&
            conversationIds.containsKey(previouslySelected)) {

                conversationList.setSelectedValue(
                previouslySelected, true
                );

            } else if (!conversationModel.isEmpty()) {

                conversationList.setSelectedIndex(0);

            } else {

                chatTitle.setText("No conversations yet");
                chatMessages.removeAll();

                chatMessages.add(lbl(
                "Your conversations will appear here.",
                FONT_NORMAL,
                COLOR_TEXT_MUTED
                ));

                input.setEnabled(false);
                send.setEnabled(false);

                chatMessages.revalidate();
                chatMessages.repaint();
            }
        };


        // ================= OPEN SELECTED CONVERSATION =================

        Runnable openConversation = () -> {

            String personName = conversationList.getSelectedValue();

            if (personName == null) {
                return;
            }

            Integer personId = conversationIds.get(personName);

            if (personId == null) {
                return;
            }

            chatTitle.setText(personName);

            input.setEnabled(true);
            send.setEnabled(true);

            chatMessages.removeAll();

            // Reuse your existing MySQL message loader.
            loadChatMessages(chatMessages, personId, null);

            chatMessages.revalidate();
            chatMessages.repaint();

            SwingUtilities.invokeLater(() -> {
                chatScroll.getVerticalScrollBar().setValue(
                chatScroll.getVerticalScrollBar().getMaximum()
                );
            });
        };


        conversationList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                openConversation.run();
            }
        });

        refresh.addActionListener(e -> {
            loadConversations.run();
        });


        // ================= SEND MESSAGE =================

        Runnable sendMessage = () -> {

            String personName = conversationList.getSelectedValue();
            String message = input.getText().trim();

            if (personName == null || message.isEmpty()) {
                return;
            }

            Integer personId = conversationIds.get(personName);

            if (personId == null) {
                warn("Unable to identify the selected conversation.");
                return;
            }

            String insert =
            "INSERT INTO messages " +
            "(sender_id, receiver_id, message) " +
            "VALUES (?, ?, ?)";

            try (Connection conn = database.getConnection();
            PreparedStatement pst = conn.prepareStatement(insert)) {

                pst.setInt(1, currentUserId);
                pst.setInt(2, personId);
                pst.setString(3, message);

                pst.executeUpdate();

                logActivity("Message sent");

                createMessageNotification(
                personId,
                currentUserName,
                message
                );

                input.setText("");

                openConversation.run();

            } catch (SQLException ex) {
                ex.printStackTrace();
                warn("Unable to send message.\n" + ex.getMessage());
            }
        };

        send.addActionListener(e -> sendMessage.run());
        input.addActionListener(e -> sendMessage.run());


        // ================= FINAL LAYOUT =================

        loadConversations.run();

        body.add(left, BorderLayout.WEST);
        body.add(chat, BorderLayout.CENTER);

        JPanel page = pageWrap("Messages", null, body);
        page.putClientProperty("noscroll", Boolean.TRUE);

        return page;
    }


    // ====================== REPORT ISSUE ======================


    void loadReports() {
        reports.clear();

        String sql =
        "SELECT r.report_id, r.user_id, r.subject, " +
        "r.description, r.admin_note, r.status, r.created_at, " +
        "u.name, u.email, u.role, b.block_name, s.block_id " +
        "FROM reports r " +
        "JOIN users u ON r.user_id = u.user_Id " +
        "LEFT JOIN students s ON u.user_Id = s.user_id " +
        "LEFT JOIN blocks b ON s.block_id = b.block_id " +
        "ORDER BY r.created_at DESC";

        try (Connection conn = database.getConnection();
        PreparedStatement stmt = conn.prepareStatement(sql);
        ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Report r = new Report();

                r.id = rs.getInt("report_id");
                r.userId = rs.getInt("user_id");
                r.type = rs.getString("subject");
                r.details = rs.getString("description");
                r.adminNote = rs.getString("admin_note");
                r.status = rs.getString("status");
                r.by = rs.getString("name");
                r.email = rs.getString("email");
                r.role = rs.getString("role");
                r.block = rs.getString("block_name");
                r.blockId = rs.getInt("block_id");
                if (rs.wasNull()) {
                    r.blockId = 0;
                }

                Timestamp created = rs.getTimestamp("created_at");

                if (created != null) {
                    r.date = created.toLocalDateTime()
                    .toLocalDate()
                    .format(DATE_FMT);
                }

                String roleNorm = normalizeRole(r.role);
                r.target = roleNorm.equals("PROFESSOR")
                || roleNorm.equals("STUDENT REPRESENTATIVE")
                || "Forwarded".equals(r.status)
                ? "ADMIN" : "REP";

                reports.add(r);
            }

        } catch (SQLException e) {
            e.printStackTrace();
            warn("Failed to load reports from database.");
        }
    }

    void stylePaletteTabs(JTabbedPane tabs) {
        tabs.setFont(FONT_BOLD);
        tabs.setOpaque(true);
        tabs.setBackground(Color.WHITE);
        tabs.setForeground(COLOR_TEXT);
        tabs.setBorder(new EmptyBorder(2, 2, 2, 2));
        tabs.setTabLayoutPolicy(JTabbedPane.WRAP_TAB_LAYOUT);
        tabs.setFocusable(false);
        tabs.setUI(new javax.swing.plaf.basic.BasicTabbedPaneUI() {
            @Override
            protected void installDefaults() {
                super.installDefaults();
                tabAreaInsets = new Insets(4, 4, 2, 4);
                contentBorderInsets = new Insets(8, 0, 0, 0);
            }

            @Override
            protected void paintTabBackground(Graphics g, int tabPlacement,
            int tabIndex, int x, int y, int w, int h, boolean isSelected) {
                g.setColor(isSelected ? new Color(0xF0, 0xE7, 0xE8) : COLOR_BG);
                g.fillRoundRect(x + 2, y + 1, w - 4, h - 2, 8, 8);
            }

            @Override
            protected void paintContentBorder(Graphics g, int tabPlacement, int selectedIndex) {
                // No default look-and-feel content border: the report tabs use a clean white surface.
            }

            @Override
            protected void paintFocusIndicator(Graphics g, int tabPlacement, Rectangle[] rects,
            int tabIndex, Rectangle iconRect, Rectangle textRect, boolean isSelected) {
                // Suppress the default blue dotted focus rectangle.
            }

            @Override
            protected void paintTabBorder(Graphics g, int tabPlacement, int tabIndex,
            int x, int y, int w, int h, boolean isSelected) {
                // Rounded tab backgrounds are sufficient; no default blue tab border.
            }

            @Override
            protected void paintText(Graphics g, int tabPlacement, Font font,
            FontMetrics metrics, int tabIndex, String title,
            Rectangle textRect, boolean isSelected) {
                g.setFont(FONT_BOLD);
                g.setColor(isSelected ? COLOR_PRIMARY : COLOR_TEXT_MUTED);
                super.paintText(g, tabPlacement, FONT_BOLD, metrics,
                tabIndex, title, textRect, isSelected);
            }
        });
    }

    JComponent reportFormPage() {
        JPanel body = vbox();
        JPanel c = card();
        String to = isStudent() ? "your Student Representative" : "the Admin";
        c.add(lbl("Submit a report to " + to, new Font("SansSerif", Font.BOLD, 14), COLOR_TEXT));
        c.add(Box.createVerticalStrut(8));
        c.add(lbl("Type of problem", FONT_SMALL, COLOR_TEXT_MUTED));
        JComboBox<String> type = new JComboBox<>(new String[]{"Schedule", "Faculty", "Room"});
        type.setAlignmentX(Component.LEFT_ALIGNMENT);
        type.setMaximumSize(new Dimension(260, 28));
        c.add(type);
        c.add(Box.createVerticalStrut(8));
        c.add(lbl("Details", FONT_SMALL, COLOR_TEXT_MUTED));
        JTextArea details = new JTextArea(5, 40);
        details.setLineWrap(true);
        details.setWrapStyleWord(true);
        details.setFont(FONT_NORMAL);
        JScrollPane dsp = new JScrollPane(details);
        dsp.setAlignmentX(Component.LEFT_ALIGNMENT);
        dsp.setBorder(new LineBorder(COLOR_LINE));
        c.add(dsp);
        c.add(Box.createVerticalStrut(10));

        JPanel mine = vbox();
        mine.setAlignmentX(Component.LEFT_ALIGNMENT);
        Runnable[] refreshMine = new Runnable[1];
        refreshMine[0] = () -> {
            mine.removeAll();
            int n = 0;
            for (Report r : reports) {
                if (r.userId != currentUserId) {
                    continue;
                }
                JPanel row = new JPanel(new BorderLayout(10, 0));
                row.setOpaque(false);
                row.setAlignmentX(Component.LEFT_ALIGNMENT);
                row.setBorder(new MatteBorder(0, 0, 1, 0, COLOR_LINE));
                row.add(lbl("#" + r.id + "  " + r.type + ": " + r.details, FONT_NORMAL, COLOR_TEXT), BorderLayout.CENTER);
                JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
                right.setOpaque(false);
                right.add(statusBadge(r.status));
                JButton editMine = btn("Edit", false);
                editMine.addActionListener(e -> {
                    if (editReport(r)) {
                        refreshMine[0].run();
                    }
                });
                right.add(editMine);
                JButton deleteMine = btn("Delete", false);
                deleteMine.setForeground(COLOR_PRIMARY);
                deleteMine.addActionListener(e -> {
                    if (deleteReport(r, true)) {
                        refreshMine[0].run();
                    }
                });
                right.add(deleteMine);
                row.add(right, BorderLayout.EAST);
                row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
                mine.add(row);
                n++;
            }
            if (n == 0) {
                mine.add(lbl("You haven't submitted any reports yet.", FONT_NORMAL, COLOR_TEXT_MUTED));
            }
            mine.revalidate();
            mine.repaint();
        };

        JButton submit = btn("Submit Report", true);
        submit.addActionListener(e -> {
            String d = details.getText().trim();
            if (d.length() < 10) {
                warn("Please describe the problem (at least 10 characters).");
                return;
            }
            boolean submitted = addReport(String.valueOf(type.getSelectedItem()), d, currentUserName, currentUserRole, "Pending", isStudent() ? "REP" : "ADMIN");
            if (submitted) {
                details.setText("");
                refreshMine[0].run();
                info(isStudent() ? "Report submitted. Your student representative will review it."
                : "Report submitted to the Admin.");
            }
        });
        c.add(submit);
        addRow(body, c);

        JPanel mc = cardWithTitle("Your reports");
        mc.add(mine);
        refreshMine[0].run();
        body.add(mc);
        JComponent reportContent;
        if (isRep()) {
            JTabbedPane reportTabs = new JTabbedPane();
            stylePaletteTabs(reportTabs);
            JPanel submitHolder = new JPanel(new BorderLayout());
            submitHolder.setBackground(Color.WHITE);
            submitHolder.add(north(body), BorderLayout.NORTH);
            JPanel requestsHolder = new JPanel(new BorderLayout());
            requestsHolder.setBackground(Color.WHITE);
            requestsHolder.add(reportsReviewPage(false), BorderLayout.CENTER);
            reportTabs.addTab("Submit / My Reports", submitHolder);
            reportTabs.addTab("Student Requests", requestsHolder);
            reportContent = reportTabs;
        } else {
            reportContent = north(body);
        }

        return pageWrap("Report Issue", "Tell us about a wrong schedule, faculty info or room problem", reportContent);
    }

    JLabel statusBadge(String s) {
        switch (s) {
        case "Resolved":
            return badge(s, COLOR_GREEN_BG, COLOR_GREEN);
        case "Returned":
            return badge(s, COLOR_RED_BG, COLOR_PRIMARY);
        case "Forwarded":
            return badge(s, COLOR_YELLOW_BG, COLOR_YELLOW);
        default:
            return badge(s, COLOR_YELLOW_BG, COLOR_YELLOW);
        }
    }

    // =================== REPORTS REVIEW TABLE for Rep & Admin===================
    JComponent reportsPage(boolean admin) {
        loadReports();   // always show the latest reports from MySQL
        return reportsReviewPage(admin);
    }


    JComponent reportsReviewPage(boolean admin) {
        String[] cols = {"ID", "Type", "Details", "Reported by", "Date", "Status"};
        DefaultTableModel m = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        List<Report> shown = new ArrayList<>();
        Runnable refresh = () -> {
            m.setRowCount(0);
            shown.clear();
            for (Report r : reports) {
                boolean visible = admin
                ? (r.target.equals("ADMIN") || r.status.equals("Resolved"))
                : r.role.equalsIgnoreCase("STUDENT")
                && currentUserBlockId > 0
                && r.blockId == currentUserBlockId;
                if (!visible) {
                    continue;
                }
                shown.add(r);
                m.addRow(new Object[]{r.id, r.type, r.details, r.by, r.date, r.status});
            }
        };
        refresh.run();

        JTable t = new JTable(m);
        styleTable(t);
        t.getColumn("ID").setMaxWidth(50);
        t.getColumn("Type").setMaxWidth(90);
        t.getColumn("Date").setMaxWidth(110);
        t.getColumn("Status").setMaxWidth(100);
        t.getColumn("Details").setPreferredWidth(380);
        t.getColumn("Status").setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tb, Object v, boolean sel, boolean foc, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(tb, v, sel, foc, r, c);
                String s = String.valueOf(v);
                l.setHorizontalAlignment(CENTER);
                l.setFont(FONT_BOLD);
                if (!sel) {
                    l.setBackground(s.equals("Resolved") ? COLOR_GREEN_BG : s.equals("Returned") ? COLOR_RED_BG : COLOR_YELLOW_BG);
                    l.setForeground(s.equals("Resolved") ? COLOR_GREEN : s.equals("Returned") ? COLOR_PRIMARY : COLOR_YELLOW);
                }
                return l;
            }
        });

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bar.setOpaque(false);
        JButton resolve = btn("Resolve", true);
        JButton reject = btn("Reject / Return", false);
        reject.setForeground(COLOR_PRIMARY);
        JButton fwd = btn("Forward to Admin", false);
        JButton edit = btn("Edit", false);
        JButton delete = btn("Delete", false);
        delete.setForeground(COLOR_PRIMARY);

        resolve.addActionListener(e -> {
            Report r = selectedReport(t, shown);
            if (r == null) {
                return;
            }
            if (!canAct(r, admin)) {
                return;
            }
            if (updateReportStatus(r, "Resolved")) {
                logActivity("Report #" + r.id + " resolved by " + currentUserName);
                refresh.run();
            }
        });
        reject.addActionListener(e -> {
            Report r = selectedReport(t, shown);
            if (r == null) {
                return;
            }
            if (!canAct(r, admin)) {
                return;
            }
            int c = JOptionPane.showConfirmDialog(this, "Return report #" + r.id + " to " + r.by + "?", "Return report", JOptionPane.YES_NO_OPTION);
            if (c != JOptionPane.YES_OPTION) {
                return;
            }
            if (updateReportStatus(r, "Returned")) {
                logActivity("Report #" + r.id + " returned by " + currentUserName);
                refresh.run();
            }
        });
        fwd.addActionListener(e -> {
            Report r = selectedReport(t, shown);
            if (r == null) {
                return;
            }
            if (!r.status.equals("Pending")) {
                warn("Only pending reports can be forwarded.");
                return;
            }
            if (updateReportStatus(r, "Forwarded")) {
                r.target = "ADMIN";
                coordination.add(0, "Forwarded report #" + r.id + " to Admin");
                refresh.run();
                info("Report #" + r.id + " forwarded to the Admin.");
            }
        });
        bar.add(resolve);
        bar.add(reject);
        if (!admin) {
            bar.add(fwd);
        }
        edit.addActionListener(e -> {
            Report r = selectedReport(t, shown);
            if (r == null) return;
            if (editReport(r)) {
                refresh.run();
            }
        });
        bar.add(edit);
        delete.addActionListener(e -> {
            Report r = selectedReport(t, shown);
            if (r == null) return;
            if (deleteReport(r, false)) {
                refresh.run();
            }
        });
        bar.add(delete);

        JPanel body = new JPanel(new BorderLayout(0, 8));
        body.setOpaque(false);
        body.add(bar, BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(t);
        sp.setBorder(new LineBorder(COLOR_LINE));
        body.add(sp, BorderLayout.CENTER);

        JPanel page = pageWrap(admin ? "Reports Management" : "Student Requests",
        admin ? "Reports forwarded by representatives and submitted by professors" : "Reports submitted by students in your block", body);
        page.putClientProperty("noscroll", Boolean.TRUE);
        return page;
    }


    boolean editReport(Report report) {
        if (!canManageReport(report)) {
            warn("You do not have permission to edit this report.");
            return false;
        }

        JTextField subjectField = new JTextField(report.type, 24);
        JTextArea detailsArea = new JTextArea(report.details, 6, 30);
        detailsArea.setLineWrap(true);
        detailsArea.setWrapStyleWord(true);
        detailsArea.setFont(FONT_NORMAL);
        JPanel form = new JPanel(new BorderLayout(8, 8));
        JPanel top = new JPanel(new BorderLayout(6, 0));
        top.add(new JLabel("Subject:"), BorderLayout.WEST);
        top.add(subjectField, BorderLayout.CENTER);
        form.add(top, BorderLayout.NORTH);
        form.add(new JScrollPane(detailsArea), BorderLayout.CENTER);
        form.setPreferredSize(new Dimension(420, 210));

        int choice = JOptionPane.showConfirmDialog(this, form, "Edit report #" + report.id,
        JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) return false;

        String subject = subjectField.getText().trim();
        String details = detailsArea.getText().trim();
        if (subject.isEmpty() || subject.length() > 150 || details.length() < 10) {
            warn("Enter a subject (up to 150 characters) and details of at least 10 characters.");
            return false;
        }

        String sql;
        if (isAdmin()) {
            sql = "UPDATE reports SET subject = ?, description = ? WHERE report_id = ?";
        } else if (isRep()) {
            sql = "UPDATE reports r JOIN users u ON u.user_Id = r.user_id "
            + "LEFT JOIN students s ON r.user_id = s.user_id "
            + "SET r.subject = ?, r.description = ? "
            + "WHERE r.report_id = ? AND (r.user_id = ? "
            + "OR (u.role = 'STUDENT' AND s.block_id = ?))";
        } else {
            sql = "UPDATE reports SET subject = ?, description = ? WHERE report_id = ? AND user_id = ?";
        }

        try (Connection conn = database.getConnection();
        PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, subject);
            stmt.setString(2, details);
            stmt.setInt(3, report.id);
            if (isRep()) {
                stmt.setInt(4, currentUserId);
                stmt.setInt(5, currentUserBlockId);
            } else if (!isAdmin()) stmt.setInt(4, currentUserId);
            int updated = stmt.executeUpdate();
            if (updated == 0) {
                warn("Report was not found or you do not have permission to edit it.");
                loadReports();
                return false;
            }
            logActivity("Report #" + report.id + " edited by " + currentUserName);
            loadReports();
            info("Report updated successfully.");
            return true;
        } catch (SQLException ex) {
            ex.printStackTrace();
            warn("Failed to update report in MySQL.");
            return false;
        }
    }

    boolean canManageReport(Report report) {
        if (isAdmin()) return true;
        if (report.userId == currentUserId) return true;
        if (isRep()) {
            return report.role.equalsIgnoreCase("STUDENT")
            && currentUserBlockId > 0
            && report.blockId == currentUserBlockId;
        }
        return report.userId == currentUserId;
    }

    boolean deleteReport(Report report, boolean onlyOwner) {
        if (!canManageReport(report)) {
            warn("You do not have permission to delete this report.");
            return false;
        }
        String message = isAdmin()
        ? "Permanently delete report #" + report.id + " from the database?"
        : "Delete report #" + report.id + "? This cannot be undone.";
        int choice = JOptionPane.showConfirmDialog(this, message, "Delete report",
        JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) return false;

        String sql;
        if (isAdmin()) {
            sql = "DELETE FROM reports WHERE report_id = ?";
        } else if (isRep()) {
            sql = "DELETE r FROM reports r JOIN users u ON u.user_Id = r.user_id "
            + "LEFT JOIN students s ON r.user_id = s.user_id "
            + "WHERE r.report_id = ? AND (r.user_id = ? "
            + "OR (u.role = 'STUDENT' AND s.block_id = ?))";
        } else {
            sql = "DELETE FROM reports WHERE report_id = ? AND user_id = ?";
        }
        try (Connection conn = database.getConnection();
        PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, report.id);
            if (isRep()) {
                stmt.setInt(2, currentUserId);
                stmt.setInt(3, currentUserBlockId);
            } else if (!isAdmin()) stmt.setInt(2, currentUserId);
            int deleted = stmt.executeUpdate();
            if (deleted == 0) {
                warn("Report was not found or you do not have permission to delete it.");
                loadReports();
                return false;
            }
            logActivity("Report #" + report.id + " deleted by " + currentUserName);
            loadReports();
            info("Report deleted successfully.");
            return true;
        } catch (SQLException ex) {
            ex.printStackTrace();
            warn("Failed to delete report from MySQL.");
            return false;
        }
    }

    boolean updateReportStatus(Report report, String newStatus) {
        if (!isAdmin() && (!isRep() || !canManageReport(report))) {
            warn("You do not have permission to update this report's status.");
            return false;
        }
        String sql = "UPDATE reports SET status = ? WHERE report_id = ?";
        try (Connection conn = database.getConnection();
        PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, newStatus);
            stmt.setInt(2, report.id);
            int updated = stmt.executeUpdate();
            if (updated == 0) {
                warn("Report was not found in the database. Please refresh and try again.");
                loadReports();
                return false;
            }

            // Notify the student/report owner after the status update succeeds.
            String statusTitle = "Report #" + report.id + " " + newStatus;
            String statusMessage;
            if ("Forwarded".equalsIgnoreCase(newStatus)) {
                statusMessage = "Your student representative forwarded your report to the Admin for review.";
            } else if ("Resolved".equalsIgnoreCase(newStatus)) {
                statusMessage = "Your report has been marked resolved.";
            } else if ("Returned".equalsIgnoreCase(newStatus)) {
                statusMessage = "Your report was returned. Please review it in Report Issue.";
            } else {
                statusMessage = "Your report status changed to " + newStatus + ".";
            }
            createProfileNotification(report.userId, statusTitle, statusMessage, "Report", report.id);

            // Forwarded reports also notify the Admin account(s) in their Profile.
            if ("Forwarded".equalsIgnoreCase(newStatus)) {
                String adminSql = "SELECT user_Id FROM users WHERE UPPER(TRIM(role)) = 'ADMIN'";
                try (PreparedStatement admins = conn.prepareStatement(adminSql); ResultSet ars = admins.executeQuery()) {
                    while (ars.next()) {
                        int adminId = ars.getInt(1);
                        if (adminId != report.userId) {
                            createProfileNotification(adminId, "Report #" + report.id + " forwarded",
                            "A student representative forwarded " + report.by + "'s report (" + report.type + ") for Admin review.",
                            "Report", report.id);
                        }
                    }
                } catch (SQLException adminEx) {
                    adminEx.printStackTrace();
                }
            }
            loadReports();
            for (Report refreshed : reports) {
                if (refreshed.id == report.id) {
                    report.status = refreshed.status;
                    report.target = refreshed.target;
                    report.adminNote = refreshed.adminNote;
                    report.blockId = refreshed.blockId;
                    break;
                }
            }
            return true;
        } catch (SQLException ex) {
            ex.printStackTrace();
            warn("Failed to update report status in MySQL.");
            return false;
        }
    }

    Report selectedReport(JTable t, List<Report> shown) {
        int i = t.getSelectedRow();
        if (i < 0) {
            warn("Please select a report first.");
            return null;
        }
        return shown.get(i);
    }

    boolean canAct(Report r, boolean admin) {
        if (r.status.equals("Resolved") || r.status.equals("Returned")) {
            warn("This report is already " + r.status.toLowerCase() + ".");
            return false;
        }
        if (!admin && r.status.equals("Forwarded")) {
            warn("This report was already forwarded to the Admin.");
            return false;
        }
        return true;
    }

    // ====================== ADMIN FACULTY CRUD (MYSQL) ======================
    int insertFacultyToDatabase(String[] row) {
        String sql = "INSERT INTO faculty (user_id, name, faculty_rank, department, email, preferred_medium, "
        + "typical_reply, office_hours, linkedin, socials, employment_type, weekly_load_limit) "
        + "VALUES (NULL, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = database.getConnection();
        PreparedStatement stmt = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, row[0]); stmt.setString(2, row[1]); stmt.setString(3, row[2]);
            stmt.setString(4, row[3]); stmt.setString(5, row[4]); stmt.setString(6, row[5]);
            stmt.setString(7, row[6]); stmt.setString(8, row[7]); stmt.setString(9, row[8]);
            stmt.setString(10, row[9]); stmt.setBigDecimal(11, new java.math.BigDecimal(row[10]));
            if (stmt.executeUpdate() != 1) { warn("Faculty record was not added."); return -1; }
            try (ResultSet keys = stmt.getGeneratedKeys()) { if (keys.next()) return keys.getInt(1); }
            warn("Faculty was inserted, but MySQL did not return its ID. Refresh the page.");
        } catch (SQLException | NumberFormatException ex) {
            ex.printStackTrace();
            warn("Could not add faculty. Check for duplicate email or invalid values.\n" + ex.getMessage());
        }
        return -1;
    }

    boolean updateFacultyInDatabase(String[] row) {
        String sql = "UPDATE faculty SET name=?, faculty_rank=?, department=?, email=?, preferred_medium=?, "
        + "typical_reply=?, office_hours=?, linkedin=?, socials=?, employment_type=?, weekly_load_limit=? "
        + "WHERE faculty_id=?";
        try (Connection conn = database.getConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            for (int i = 0; i < 9; i++) stmt.setString(i + 1, row[i]);
            stmt.setString(10, row[9]);
            stmt.setBigDecimal(11, new java.math.BigDecimal(row[10]));
            stmt.setInt(12, Integer.parseInt(row[11]));
            int changed = stmt.executeUpdate();
            if (changed == 0) { warn("No faculty changes were saved. The record may have been removed."); return false; }
            return true;
        } catch (SQLException | NumberFormatException ex) {
            ex.printStackTrace();
            warn("Could not update faculty. Check the email and workload values.\n" + ex.getMessage());
            return false;
        }
    }

    boolean deleteFacultyFromDatabase(String[] row) {
        String sql = "DELETE FROM faculty WHERE faculty_id=?";
        try (Connection conn = database.getConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, Integer.parseInt(row[11]));
            if (stmt.executeUpdate() == 0) { warn("Faculty record was not found in MySQL. Refresh and try again."); return false; }
            return true;
        } catch (SQLException | NumberFormatException ex) {
            ex.printStackTrace();
            warn("Could not delete faculty. They may still be assigned to a schedule.\n" + ex.getMessage());
            return false;
        }
    }


    // ====================== USER CRUD (MYSQL) ======================

    int getBlockId(Connection conn, String blockName) throws SQLException {
        String sql = "SELECT block_id FROM blocks WHERE block_name = ?";
        try (PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setString(1, blockName);
            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("block_id");
                }
            }
        }
        throw new SQLException("Selected block was not found: " + blockName);
    }

    boolean isStudentRole(String role) {
        return role.equalsIgnoreCase("Student")
        || role.equalsIgnoreCase("Student Representative");
    }

    int insertUserToDatabase(String[] row, String password) {
        String userSql =
        "INSERT INTO users (name, email, password, role) VALUES (?, ?, ?, ?)";

        try (Connection conn = database.getConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);

            try {
                int newUserId;

                try (PreparedStatement pst = conn.prepareStatement(
                userSql, Statement.RETURN_GENERATED_KEYS)) {

                    pst.setString(1, row[0]);
                    pst.setString(2, row[1]);
                    pst.setString(3, password);
                    pst.setString(4, roleToDatabase(row[2]));

                    pst.executeUpdate();

                    try (ResultSet keys = pst.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("MySQL did not return the new user ID.");
                        }
                        newUserId = keys.getInt(1);
                    }
                }

                if (isStudentRole(row[2])) {
                    if (row[3].trim().isEmpty() || row[4].trim().isEmpty()) {
                        throw new SQLException("Student ID and Block / Section are required.");
                    }

                    int blockId = getBlockId(conn, row[4]);

                    String findStudent =
                    "SELECT user_id FROM students WHERE student_id = ? FOR UPDATE";

                    boolean studentExists = false;

                    try (PreparedStatement pst = conn.prepareStatement(findStudent)) {
                        pst.setString(1, row[3]);

                        try (ResultSet rs = pst.executeQuery()) {
                            if (rs.next()) {
                                studentExists = true;

                                if (rs.getObject("user_id") != null) {
                                    throw new SQLException(
                                    "This Student ID is already linked to another account.");
                                }
                            }
                        }
                    }

                    if (studentExists) {
                        String linkSql =
                        "UPDATE students SET user_id = ?, name = ?, block_id = ? "
                        + "WHERE student_id = ? AND user_id IS NULL";

                        try (PreparedStatement pst = conn.prepareStatement(linkSql)) {
                            pst.setInt(1, newUserId);
                            pst.setString(2, row[0]);
                            pst.setInt(3, blockId);
                            pst.setString(4, row[3]);

                            if (pst.executeUpdate() != 1) {
                                throw new SQLException("Could not link the existing student record.");
                            }
                        }
                    } else {
                        String insertStudent =
                        "INSERT INTO students "
                        + "(student_id, user_id, name, pup_email, block_id) "
                        + "VALUES (?, ?, ?, NULL, ?)";

                        try (PreparedStatement pst = conn.prepareStatement(insertStudent)) {
                            pst.setString(1, row[3]);
                            pst.setInt(2, newUserId);
                            pst.setString(3, row[0]);
                            pst.setInt(4, blockId);
                            pst.executeUpdate();
                        }
                    }
                }

                conn.commit();
                conn.setAutoCommit(previousAutoCommit);
                return newUserId;

            } catch (SQLException ex) {
                conn.rollback();
                conn.setAutoCommit(previousAutoCommit);
                throw ex;
            }

        } catch (SQLException ex) {
            ex.printStackTrace();
            warn("Could not create account. Check the email, Student ID, and Block / Section.\n"
            + ex.getMessage());
            return -1;
        }
    }

    boolean updateUserInDatabase(String[] row) {
        String userSql =
        "UPDATE users SET name = ?, email = ?, role = ? WHERE user_Id = ?";

        try (Connection conn = database.getConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);

            try {
                int userId = Integer.parseInt(row[6]);

                try (PreparedStatement pst = conn.prepareStatement(userSql)) {
                    pst.setString(1, row[0]);
                    pst.setString(2, row[1]);
                    pst.setString(3, roleToDatabase(row[2]));
                    pst.setInt(4, userId);

                    if (pst.executeUpdate() == 0) {
                        throw new SQLException("Account was not found. Refresh and try again.");
                    }
                }

                // Keep any existing linked student name synchronized.
                if (isStudentRole(row[2])) {
                    if (row[3].trim().isEmpty() || row[4].trim().isEmpty()) {
                        throw new SQLException("Student ID and Block / Section are required.");
                    }

                    int blockId = getBlockId(conn, row[4]);

                    String currentStudentId = null;

                    String findCurrent =
                    "SELECT student_id FROM students WHERE user_id = ? FOR UPDATE";

                    try (PreparedStatement pst = conn.prepareStatement(findCurrent)) {
                        pst.setInt(1, userId);

                        try (ResultSet rs = pst.executeQuery()) {
                            if (rs.next()) {
                                currentStudentId = rs.getString("student_id");
                            }
                        }
                    }

                    // Check whether the requested Student ID belongs to another record.
                    String findTarget =
                    "SELECT user_id FROM students WHERE student_id = ? FOR UPDATE";

                    boolean targetExists = false;
                    Integer targetUserId = null;

                    try (PreparedStatement pst = conn.prepareStatement(findTarget)) {
                        pst.setString(1, row[3]);

                        try (ResultSet rs = pst.executeQuery()) {
                            if (rs.next()) {
                                targetExists = true;
                                Object linkedId = rs.getObject("user_id");

                                if (linkedId != null) {
                                    targetUserId = rs.getInt("user_id");
                                }
                            }
                        }
                    }

                    if (targetUserId != null && targetUserId != userId) {
                        throw new SQLException(
                        "This Student ID is already linked to another account.");
                    }

                    if (currentStudentId != null
                    && currentStudentId.equals(row[3])) {

                        String updateStudent =
                        "UPDATE students SET name = ?, block_id = ? "
                        + "WHERE user_id = ?";

                        try (PreparedStatement pst = conn.prepareStatement(updateStudent)) {
                            pst.setString(1, row[0]);
                            pst.setInt(2, blockId);
                            pst.setInt(3, userId);
                            pst.executeUpdate();
                        }

                    } else {
                        // Release the account's previous student record, if any.
                        if (currentStudentId != null) {
                            String unlink =
                            "UPDATE students SET user_id = NULL WHERE user_id = ?";

                            try (PreparedStatement pst = conn.prepareStatement(unlink)) {
                                pst.setInt(1, userId);
                                pst.executeUpdate();
                            }
                        }

                        if (targetExists) {
                            String link =
                            "UPDATE students SET user_id = ?, name = ?, block_id = ? "
                            + "WHERE student_id = ? AND user_id IS NULL";

                            try (PreparedStatement pst = conn.prepareStatement(link)) {
                                pst.setInt(1, userId);
                                pst.setString(2, row[0]);
                                pst.setInt(3, blockId);
                                pst.setString(4, row[3]);

                                if (pst.executeUpdate() != 1) {
                                    throw new SQLException("Could not link the selected student record.");
                                }
                            }
                        } else {
                            String insertStudent =
                            "INSERT INTO students "
                            + "(student_id, user_id, name, pup_email, block_id) "
                            + "VALUES (?, ?, ?, NULL, ?)";

                            try (PreparedStatement pst = conn.prepareStatement(insertStudent)) {
                                pst.setString(1, row[3]);
                                pst.setInt(2, userId);
                                pst.setString(3, row[0]);
                                pst.setInt(4, blockId);
                                pst.executeUpdate();
                            }
                        }
                    }
                }

                else {
                    // Unlink the student record if the account is no longer a student.
                    String unlinkStudent =
                    "UPDATE students SET user_id = NULL WHERE user_id = ?";

                    try (PreparedStatement pst = conn.prepareStatement(unlinkStudent)) {
                        pst.setInt(1, userId);
                        pst.executeUpdate();
                    }
                }

                // Keep any linked faculty profile synchronized, as before.
                try (PreparedStatement pst = conn.prepareStatement(
                "UPDATE faculty SET name = ?, email = ? WHERE user_id = ?")) {
                    pst.setString(1, row[0]);
                    pst.setString(2, row[1]);
                    pst.setInt(3, userId);
                    pst.executeUpdate();
                }

                conn.commit();
                conn.setAutoCommit(previousAutoCommit);
                return true;

            } catch (SQLException | NumberFormatException ex) {
                conn.rollback();
                conn.setAutoCommit(previousAutoCommit);
                throw ex;
            }

        } catch (SQLException | NumberFormatException ex) {
            ex.printStackTrace();
            warn("Could not update account. Check the email, Student ID, and Block / Section.\n"
            + ex.getMessage());
            return false;
        }
    }

    boolean deleteUserFromDatabase(String[] row) {
        if (row[1].equalsIgnoreCase(currentUserEmail)) {
            warn("You cannot delete the account currently logged in.");
            return false;
        }

        String checkSql =
        "SELECT "
        + "(SELECT COUNT(*) FROM messages WHERE sender_id = ? OR receiver_id = ?) AS message_count, "
        + "(SELECT COUNT(*) FROM reports WHERE user_id = ?) AS report_count, "
        + "(SELECT COUNT(*) FROM announcements WHERE user_id = ?) AS announcement_count, "
        + "(SELECT COUNT(*) FROM study_tasks WHERE user_id = ?) AS task_count";

        try (Connection conn = database.getConnection()) {
            int userId = Integer.parseInt(row[6]);

            try (PreparedStatement check = conn.prepareStatement(checkSql)) {
                check.setInt(1, userId);
                check.setInt(2, userId);
                check.setInt(3, userId);
                check.setInt(4, userId);
                check.setInt(5, userId);

                try (ResultSet rs = check.executeQuery()) {
                    if (rs.next()) {
                        if (rs.getInt("message_count") > 0
                        || rs.getInt("report_count") > 0
                        || rs.getInt("announcement_count") > 0
                        || rs.getInt("task_count") > 0) {

                            warn("This account has linked messages, reports, announcements, "
                            + "or study tasks. It cannot be deleted safely.");
                            return false;
                        }
                    }
                }
            }

            conn.setAutoCommit(false);

            try {
                // Remove this account's notifications first so they cannot block the delete.
                try (PreparedStatement pst = conn.prepareStatement(
                "DELETE FROM notifications WHERE user_id = ?")) {
                    pst.setInt(1, userId);
                    pst.executeUpdate();
                }

                // Remove the linked student profile before deleting the account.
                try (PreparedStatement pst = conn.prepareStatement(
                "DELETE FROM students WHERE user_id = ?")) {
                    pst.setInt(1, userId);
                    pst.executeUpdate();
                }

                try (PreparedStatement pst = conn.prepareStatement(
                "DELETE FROM faculty WHERE user_id = ?")) {
                    pst.setInt(1, userId);
                    pst.executeUpdate();
                }

                try (PreparedStatement pst = conn.prepareStatement(
                "DELETE FROM users WHERE user_Id = ?")) {
                    pst.setInt(1, userId);

                    if (pst.executeUpdate() == 0) {
                        throw new SQLException("Account was not found. Refresh and try again.");
                    }
                }

                conn.commit();
                return true;

            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }

        } catch (SQLException | NumberFormatException ex) {
            ex.printStackTrace();
            warn("Could not delete account. It may still be linked to other records.\n"
            + ex.getMessage());
            return false;
        }
    }


    String roleToDatabase(String role) {
        String normalized = normalizeRole(role);
        if (normalized.equals("STUDENT REPRESENTATIVE")) return "student representative";
        if (normalized.equals("PROFESSOR")) return "professor";
        if (normalized.equals("ADMIN")) return "admin";
        if (normalized.equals("STUDENT")) return "student";
        return normalized.toLowerCase(Locale.ROOT);
    }

    // ====================== MANAGEMENT OVERVIEW CARDS ======================
    JPanel managementStatsPanel(String noun, List<String[]> data) {
        String[] labels;
        String[] values;

        if ("class".equals(noun)) {
            Set<String> blocks = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            int assigned = 0;
            for (String[] row : data) {
                if (row.length > 0 && !row[0].trim().isEmpty()) blocks.add(row[0].trim());
                if (row.length > 8 && row[8] != null
                && !row[8].trim().isEmpty()
                && !row[8].equalsIgnoreCase("Unassigned")) {
                    assigned++;
                }
            }
            labels = new String[]{"Total classes", "Blocks / sections", "Assigned"};
            values = new String[]{"" + data.size(), "" + blocks.size(), "" + assigned};
        } else if ("professor".equals(noun)) {
            int within = 0, atLimit = 0;
            for (String[] f : data) {
                if ("At Weekly Limit".equalsIgnoreCase(workloadStatus(f))) atLimit++;
                else within++;
            }
            labels = new String[]{"Total faculty", "Within limit", "At weekly limit"};
            values = new String[]{"" + data.size(), "" + within, "" + atLimit};
        } else if ("user".equals(noun)) {
            int students = 0, reps = 0, other = 0;
            for (String[] u : data) {
                String role = u.length > 2 ? normalizeRole(u[2]) : "";
                if ("STUDENT".equals(role)) students++;
                else if ("STUDENT REPRESENTATIVE".equals(role)) reps++;
                else other++;
            }
            labels = new String[]{"Total users", "Students", "Student reps", "Other accounts"};
            values = new String[]{"" + data.size(), "" + students, "" + reps, "" + other};
        } else {
            int pinned = 0, block = 0, general = 0;
            for (String[] a : data) {
                if (a.length > 4 && "Yes".equalsIgnoreCase(a[4])) pinned++;
                if (a.length > 2 && a[2] != null
                && !a[2].equalsIgnoreCase("Everyone")
                && !a[2].equalsIgnoreCase("All students")) block++;
                else general++;
            }
            labels = new String[]{"Total announcements", "Pinned", "Block audience", "General audience"};
            values = new String[]{"" + data.size(), "" + pinned, "" + block, "" + general};
        }

        JPanel panel = new JPanel(new GridLayout(1, labels.length, 8, 0));
        panel.setOpaque(false);
        for (int i = 0; i < labels.length; i++) {
            JPanel c = new JPanel();
            c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
            c.setBackground(COLOR_CARD);
            c.setBorder(new CompoundBorder(new LineBorder(COLOR_LINE, 1, true),
            new EmptyBorder(8, 12, 8, 12)));
            c.add(lbl(values[i], new Font("SansSerif", Font.BOLD, 21), COLOR_TEXT));
            c.add(Box.createVerticalStrut(2));
            c.add(lbl(labels[i], FONT_SMALL, COLOR_TEXT_MUTED));
            panel.add(c);
        }
        return panel;
    }

    // ====================== ADMIN CRUD PAGES ======================
    JComponent crudPage(String title, String sub, String[] cols, List<String[]> data, String[][] opts, boolean[] req,
    BiFunction<String[], String[], String> validator, Predicate<String[]> protect, String noun) {
        String[] tableCols;

        if (noun.equals("user")) {
            tableCols = new String[]{
                "Name", "Email", "Role", "Student ID", "Block/Section"
            };
        } else if (noun.equals("professor")) {
            tableCols = new String[]{
                "Professor", "Rank", "Department", "Email", "Preferred Contact",
                "Typical Reply", "Office Hours", "Employment Type", "Weekly Limit (hrs)",
                "Scheduled (hrs)", "Remaining (hrs)", "Workload Status"
            };
        } else {
            tableCols = cols;
        }
        DefaultTableModel model = new DefaultTableModel(tableCols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };

        JTextField searchField = new JTextField(22);
        List<String[]> visibleRows = new ArrayList<>();
        // Dropdown filters shown next to the search box: label -> (column index, dropdown).
        Map<String, Map.Entry<Integer, JComboBox<String>>> filters = new LinkedHashMap<>();
        BiConsumer<String, Integer> addFilter = (label, column) -> {
            Set<String> options = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            if (label.equals("Block")) options.addAll(Arrays.asList(loadBlockNamesFromDatabase()));
            for (String[] row : data) if (row[column] != null) options.add(row[column].trim());
            options.remove("");
            JComboBox<String> box = new JComboBox<>();
            box.addItem("All " + label.toLowerCase(Locale.ROOT) + "s");
            for (String option : options) box.addItem(option);
            box.setPreferredSize(new Dimension(170, 32));
            filters.put(label, new AbstractMap.SimpleEntry<>(column, box));
        };
        if (noun.equals("class")) addFilter.accept("Block", 0);
        if (noun.equals("user")) {
            addFilter.accept("Block", 4);
            addFilter.accept("Role", 2);
        }
        if (noun.equals("professor")) addFilter.accept("Department", 2);
        JPanel statsPanel = managementStatsPanel(noun, data);


        Runnable refresh = () -> {
            model.setRowCount(0);
            visibleRows.clear();
            statsPanel.removeAll();
            JPanel updatedStats = managementStatsPanel(noun, data);
            for (Component component : updatedStats.getComponents()) {
                statsPanel.add(component);
            }
            statsPanel.revalidate();
            statsPanel.repaint();

            String keyword = searchField.getText().trim().toLowerCase(Locale.ROOT);

            List<String[]> rows = new ArrayList<>(data);
            if (noun.equals("class")) {
                // Group by block, then Monday to Sunday, then earliest class first.
                rows.sort(Comparator.comparing((String[] c) -> c[0], String.CASE_INSENSITIVE_ORDER)
                .thenComparingInt(c -> dayIndex(c[3]))
                .thenComparingDouble(c -> toHours(c[4])));
            }

            rowLoop:
            for (String[] r : rows) {
                for (Map.Entry<Integer, JComboBox<String>> f : filters.values()) {
                    if (f.getValue().getSelectedIndex() > 0 && (r[f.getKey()] == null
                    || !r[f.getKey()].trim().equalsIgnoreCase(String.valueOf(f.getValue().getSelectedItem())))) {
                        continue rowLoop;
                    }
                }
                if (!keyword.isEmpty()) {
                    int searchableLength = r.length;
                    if (("class".equals(noun) && r.length > 9)
                    || ("professor".equals(noun) && r.length > 11)
                    || ("user".equals(noun) && r.length > 6)
                    || ("announcement".equals(noun) && r.length > 6)) {
                        searchableLength--;
                    }
                    String searchable = String.join(" ",
                    Arrays.copyOf(r, searchableLength)).toLowerCase(Locale.ROOT);
                    if (!searchable.contains(keyword)) continue;
                }

                // Keep internal IDs hidden.
                visibleRows.add(r);

                if (noun.equals("professor")) {
                    double limit = facultyWeeklyLimit(r);
                    double used = scheduledWeeklyHours(r[0]);
                    double remaining = limit - used;

                    model.addRow(new Object[]{
                        r[0], r[1], r[2], r[3], r[4], r[5], r[6], r[9],
                        workloadHours(limit), workloadHours(used),
                        workloadHours(remaining), workloadStatus(r)
                    });
                } else {
                    model.addRow(Arrays.copyOf(r, tableCols.length));
                }
            }
        };

        refresh.run();
        for (Map.Entry<Integer, JComboBox<String>> f : filters.values()) {
            f.getValue().addActionListener(e -> refresh.run());
        }

        searchField.setToolTipText("Search by any visible field");
        searchField.getDocument().addDocumentListener(
        new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { refresh.run(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { refresh.run(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { refresh.run(); }
        }
        );


        JTable table = new JTable(model);
        styleTable(table);

        // Responsive schedule table; other management tables retain horizontal scrolling.
        if ("class".equals(noun) || "user".equals(noun) || "announcement".equals(noun)) {
            table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        } else {
            table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        }
        table.setRowHeight(28);
        table.setFillsViewportHeight(true);

        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(true);
        table.setGridColor(new Color(0xD8, 0xD3, 0xD3));
        table.setIntercellSpacing(new Dimension(1, 1));

        // Header
        table.getTableHeader().setResizingAllowed(true);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setPreferredSize(
        new Dimension(0, 34)
        );

        // COMPACT FACULTY MANAGEMENT COLUMN WIDTHS
        if (noun.equals("professor")) {
            // Keep all key faculty information visible through horizontal scrolling.
            int[] widths = {210, 150, 160, 220, 150, 130, 150, 170, 125, 125, 125, 155};
            for (int i = 0; i < widths.length; i++) {
                TableColumn column = table.getColumnModel().getColumn(i);
                column.setPreferredWidth(widths[i]);
                column.setMinWidth(widths[i]);
            }
        }

        // SCHEDULE MANAGEMENT COLUMN WIDTHS
        if (noun.equals("class")) {

            int[] widths = {
                110, 110, 180, 100, 110,
                110, 100, 150, 280
            };

            for (int i = 0; i < widths.length; i++) {

                TableColumn column =
                table.getColumnModel().getColumn(i);

                column.setPreferredWidth(widths[i]);
                // Allow columns to contract slightly on smaller windows while still
                // distributing extra space when the application is maximized.
                column.setMinWidth(new int[]{75, 75, 120, 75, 80, 80, 75, 90, 150}[i]);
            }
        }

        // USER MANAGEMENT COLUMN WIDTHS
        if (noun.equals("user")) {

            int[] widths = {
                260, // Name
                280, // Email
                150, // Role
                180, // Student ID
                220  // Block / Section
            };

            for (int i = 0; i < widths.length; i++) {

                TableColumn column =
                table.getColumnModel().getColumn(i);

                column.setPreferredWidth(widths[i]);
                column.setMinWidth(new int[]{120, 140, 100, 100, 120}[i]);
            }
        }

        // ANNOUNCEMENT MANAGEMENT COLUMN WIDTHS
        if (noun.equals("announcement")) {

            int[] widths = {
                200, 120, 150, 110, 80, 400
            };

            for (int i = 0; i < widths.length; i++) {

                TableColumn column =
                table.getColumnModel().getColumn(i);

                column.setPreferredWidth(widths[i]);
                column.setMinWidth(new int[]{100, 75, 90, 85, 55, 160}[i]);
            }
        }


        JButton add = btn("+ Add " + noun, true);
        JButton edit = btn("Edit", false);
        JButton del = btn("Delete", false);
        JButton details = btn("View Details", false);
        del.setForeground(COLOR_PRIMARY);

        details.addActionListener(e -> {
            int selected = table.getSelectedRow();
            if (selected < 0) {
                warn("Please select a professor to view.");
                return;
            }
            int modelRow = table.convertRowIndexToModel(selected);
            if (modelRow < 0 || modelRow >= visibleRows.size()) return;
            String[] f = visibleRows.get(modelRow);
            String message = "Professor: " + f[0]
            + "\nRank: " + f[1]
            + "\nDepartment: " + f[2]
            + "\nEmail: " + f[3]
            + "\nPreferred contact: " + f[4]
            + "\nTypical reply: " + f[5]
            + "\nOffice hours: " + f[6]
            + "\nLinkedIn: " + f[7]
            + "\nSocials: " + f[8]
            + "\nEmployment type: " + f[9]
            + "\nWeekly load limit: " + f[10] + " hours";
            JOptionPane.showMessageDialog(this, message, "Faculty Details",
            JOptionPane.INFORMATION_MESSAGE);
        });

        java.util.function.Consumer<String[]> addWithDraft = draft -> {
            String[] r = noun.equals("user")
            ? userDialog("Add User", null, false, validator)
            : rowDialog("Add " + crudLabel(noun), cols, opts, req, draft, validator);

            if (r == null) {
                return;
            }

            if (noun.equals("class") && !confirmScheduleWorkload(r, null)) return;

            if (noun.equals("class")) {
                int newId = insertScheduleToDatabase(r);
                if (newId < 0) return;

                r = Arrays.copyOf(r, 10);
                r[9] = String.valueOf(newId);

            } else if (noun.equals("professor")) {
                int newId = insertFacultyToDatabase(r);
                if (newId < 0) return;

                r = Arrays.copyOf(r, 12);
                r[11] = String.valueOf(newId);

            } else if (noun.equals("user")) {
                String password = r[7];

                int newUserId = insertUserToDatabase(r, password);
                if (newUserId < 0) return;

                r = Arrays.copyOf(r, 7);
                r[5] = "Active";
                r[6] = String.valueOf(newUserId);

            } else if (noun.equals("announcement")) {
                int newId = insertAnnouncementToDatabase(r);
                if (newId < 0) return;

                r = Arrays.copyOf(r, 7);
                r[6] = String.valueOf(newId);
            }

            data.add(r);

            logActivity(noun.equals("class")
            ? scheduleActivityDetails("Schedule added", r)
            : noun.substring(0, 1).toUpperCase() + noun.substring(1) + " added: " + r[0]);
            crudSuccess(crudLabel(noun) + " Added",
            crudLabel(noun) + " added successfully.\n\n" + crudSummary(noun, r));

            refresh.run();
        };
        add.addActionListener(e -> addWithDraft.accept(null));
        if (noun.equals("class")) scheduleAddHook = addWithDraft;

        edit.addActionListener(e -> {
            int i = table.getSelectedRow();
            if (i < 0) {
                warn("Please select a row to edit.");
                return;
            }
            int modelRow = table.convertRowIndexToModel(i);
            if (modelRow < 0 || modelRow >= visibleRows.size()) {
                warn("Please select a valid row.");
                return;
            }

            String[] cur = visibleRows.get(modelRow);
            int dataIndex = -1;

            if (noun.equals("class") && cur.length > 9) {
                String selectedId = cur[9];

                for (int x = 0; x < data.size(); x++) {
                    String[] item = data.get(x);

                    if (item.length > 9 && item[9].equals(selectedId)) {
                        dataIndex = x;
                        break;
                    }
                }
            } else {
                for (int x = 0; x < data.size(); x++) {
                    if (data.get(x) == cur) {
                        dataIndex = x;
                        break;
                    }
                }
            }

            if (dataIndex < 0) {
                warn("Unable to locate the selected schedule in the records.");
                return;
            }

            String[] r = noun.equals("user")
            ? userDialog("Edit User", cur, true, validator)
            : rowDialog("Edit " + crudLabel(noun), cols, opts, req, cur, validator);
            if (r == null) {
                return;
            }
            if (!crudRowChanged(noun, cur, r)) {
                crudSuccess("No Changes", "No changes were made to this "
                + crudLabel(noun).toLowerCase(Locale.ROOT) + ".");
                return;
            }
            if (noun.equals("class") && !confirmScheduleWorkload(r, cur)) return;
            if (noun.equals("class")) {
                r = Arrays.copyOf(r, 10);
                r[9] = cur.length > 9 ? cur[9] : "";
                if (!updateScheduleInDatabase(r)) return;
            } else if (noun.equals("professor")) {
                r = Arrays.copyOf(r, 12);
                r[11] = cur[11];
                if (!updateFacultyInDatabase(r)) return;
            }   else if (noun.equals("user")) {
                r = Arrays.copyOf(r, 7);
                r[5] = cur.length > 5 ? cur[5] : "Active";
                r[6] = cur[6];

                if (!updateUserInDatabase(r)) return;
            } else if (noun.equals("announcement")) {
                r = Arrays.copyOf(r, 7);
                r[6] = cur[6];

                if (!updateAnnouncementInDatabase(r)) return;
            }
            if (noun.equals("professor") && !cur[0].equals(r[0])) {
                // A renamed professor must also be renamed on the loaded schedule rows.
                for (String[] s : schedule) {
                    if (s.length > 8 && cur[0].equals(s[8])) s[8] = r[0];
                }
            }
            data.set(dataIndex, r);
            logActivity(noun.equals("class")
            ? scheduleActivityDetails("Schedule updated", r)
            : noun.substring(0, 1).toUpperCase() + noun.substring(1) + " updated: " + r[0]);
            crudSuccess(crudLabel(noun) + " Updated",
            crudLabel(noun) + " updated successfully.\n\n" + crudSummary(noun, r));
            refresh.run();
        });

        del.addActionListener(e -> {
            int i = table.getSelectedRow();
            if (i < 0) {
                warn("Please select a row to delete.");
                return;
            }
            int modelRow = table.convertRowIndexToModel(i);
            if (modelRow < 0 || modelRow >= visibleRows.size()) {
                warn("Please select a valid row.");
                return;
            }

            String[] cur = visibleRows.get(modelRow);
            int dataIndex = data.indexOf(cur);

            if (dataIndex < 0) {
                warn("Unable to locate the selected user.");
                return;
            }

            if (protect != null && protect.test(cur)) {
                warn(noun.equals("professor")
                ? "This professor still has classes in the schedule. Reassign or delete those classes first."
                : "This item is protected and can't be deleted.");
                return;
            }

            if (!confirm("Delete " + crudLabel(noun) + "?",
            "You are about to delete:\n\n" + crudSummary(noun, cur)
            + "\n\nThis can't be undone.")) {
                return;
            }
            if (noun.equals("class") && !deleteScheduleFromDatabase(cur)) return;
            if (noun.equals("professor") && !deleteFacultyFromDatabase(cur)) return;
            if (noun.equals("user") && !deleteUserFromDatabase(cur)) return;
            if (noun.equals("announcement") && !deleteAnnouncementFromDatabase(cur)) return;
            data.remove(dataIndex);
            logActivity(noun.equals("class")
            ? scheduleActivityDetails("Schedule deleted", cur)
            : noun.substring(0, 1).toUpperCase() + noun.substring(1) + " removed: " + cur[0]);
            crudSuccess(crudLabel(noun) + " Deleted",
            crudLabel(noun) + " deleted successfully.\n\n" + crudSummary(noun, cur));
            refresh.run();
        });


        // ================= TOOLBAR =================

        JPanel bar = new JPanel(
        new FlowLayout(FlowLayout.LEFT, 8, 0)
        );
        bar.setOpaque(false);

        // Add button
        bar.add(add);

        // Only ONE upload button for Schedule Management
        if (noun.equals("class")) {

            JButton upload = btn("Upload Schedule (CSV)", false);

            upload.addActionListener(e ->
            uploadScheduleCsv(data, refresh)
            );

            bar.add(upload);
        }

        // Edit and Delete
        if (noun.equals("professor")) bar.add(details);
        bar.add(edit);
        bar.add(del);


        // ================= TABLE CONTAINER =================

        JPanel body = new JPanel(new BorderLayout(0, 10));
        body.setOpaque(false);

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setOpaque(false);

        // Compact live search for every management table.
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        searchPanel.setOpaque(false);
        JLabel searchLabel = new JLabel("Search:");
        searchLabel.setFont(FONT_BOLD);
        searchField.setPreferredSize(new Dimension(300, 32));
        searchPanel.add(searchLabel);
        searchPanel.add(searchField);
        filters.forEach((label, f) -> {
            JLabel filterLabel = new JLabel(label + ":");
            filterLabel.setFont(FONT_BOLD);
            searchPanel.add(filterLabel);
            searchPanel.add(f.getValue());
        });

        top.add(statsPanel);
        top.add(searchPanel);
        top.add(bar);

        body.add(top, BorderLayout.NORTH);

        // ================= SCROLLABLE TABLE =================

        JScrollPane sp = new JScrollPane(
        table,
        JScrollPane.VERTICAL_SCROLLBAR_ALWAYS,
        JScrollPane.HORIZONTAL_SCROLLBAR_ALWAYS
        );

        sp.setBorder(new LineBorder(COLOR_LINE));
        sp.getViewport().setBackground(Color.WHITE);

        // Horizontal scrollbar
        JScrollBar horizontal = sp.getHorizontalScrollBar();
        horizontal.setPreferredSize(new Dimension(0, 18));
        horizontal.setUnitIncrement(25);
        horizontal.setBlockIncrement(100);

        // Vertical scrollbar
        JScrollBar vertical = sp.getVerticalScrollBar();
        vertical.setPreferredSize(new Dimension(16, 0));
        vertical.setUnitIncrement(20);

        body.add(sp, BorderLayout.CENTER);

        JPanel page = pageWrap(title, sub, body);
        page.putClientProperty("noscroll", Boolean.TRUE);
        return page;
    }


    // ====================== CRUD POP-UP HELPERS ======================
    String crudLabel(String noun) {
        switch (noun) {
        case "class": return "Schedule";
        case "professor": return "Faculty";
        case "user": return "User";
        case "announcement": return "Announcement";
        default: return noun.substring(0, 1).toUpperCase() + noun.substring(1);
        }
    }

    // Short description of a record, shown inside the confirm / success pop-ups.
    String crudSummary(String noun, String[] r) {
        switch (noun) {
        case "class":
            return safe(r[2]) + " (" + safe(r[1]) + ")\n"
            + safe(r[0]) + " | " + safe(r[3]) + " | " + safe(r[4]) + " - " + safe(r[5])
            + "\nRoom: " + safe(r[7])
            + "\nProfessor: " + safe(r[8]);
        case "professor":
            return safe(r[0]) + "\n" + safe(r[1]) + " | " + safe(r[2]) + "\n" + safe(r[3]);
        case "user":
            return safe(r[0]) + "\n" + safe(r[2]) + " | " + safe(r[1]);
        case "announcement":
            return safe(r[0]) + "\n" + safe(r[1]) + " | " + safe(r[2]);
        default:
            return safe(r[0]);
        }
    }

    void crudSuccess(String heading, String message) {
        showDialog(DLG_SUCCESS, heading, message, false);
    }

    // True only if the admin actually changed a visible field (IDs and passwords are ignored).
    boolean crudRowChanged(String noun, String[] cur, String[] r) {
        int n = noun.equals("class") ? 9
        : noun.equals("professor") ? 11
        : noun.equals("user") ? 5 : 6;
        for (int i = 0; i < n; i++) {
            String before = i < cur.length && cur[i] != null ? cur[i].trim() : "";
            String after = i < r.length && r[i] != null ? r[i].trim() : "";
            if (!before.equals(after)) return true;
        }
        return false;
    }

    String[] rowDialog(String title, String[] cols, String[][] opts, boolean[] req, String[] cur, BiFunction<String[], String[], String> validator) {
        JComponent[] inputs = new JComponent[cols.length];
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        // Code and Subject share one dropdown; a new professor's name is entered in three parts.
        boolean subjectPicker = cols.length > 2 && "Code".equals(cols[1]) && "Subject".equals(cols[2])
        && opts != null && opts[1] != null && opts[2] != null;
        boolean splitName = "Professor".equals(cols[0]);
        JTextField lastName = new JTextField(20), firstName = new JTextField(20), middleName = new JTextField(20);
        if (splitName && cur != null && cur.length > 0 && cur[0] != null) {
            String existingName = cur[0].trim();
            String[] nameParts = existingName.split(",", 2);
            if (nameParts.length == 2) {
                lastName.setText(nameParts[0].trim());
                String[] givenParts = nameParts[1].trim().split("\\s+", 2);
                firstName.setText(givenParts[0]);
                if (givenParts.length > 1) middleName.setText(givenParts[1]);
            } else {
                // Keep legacy names intact in the first-name field for safe editing.
                firstName.setText(existingName);
            }
        }
        JComboBox<String> modeCombo = null;
        JComboBox<String> roomCombo = null;
        for (int i = 0; i < cols.length; i++) {
            if (splitName && i == 0) {
                inputs[i] = new JTextField();
                form.add(new JLabel("Last Name *"));
                form.add(lastName);
                form.add(new JLabel("First Name *"));
                form.add(firstName);
                form.add(new JLabel("Middle Name"));
                form.add(middleName);
                continue;
            }
            if (subjectPicker && (i == 1 || i == 2)) {
                JComboBox<String> hidden = new JComboBox<>(opts[i]);
                if (cur != null) hidden.setSelectedItem(cur[i]);
                inputs[i] = hidden;
                if (i == 2) {
                    JComboBox<?> code = (JComboBox<?>) inputs[1];
                    JComboBox<String> picker = new JComboBox<>();
                    for (int k = 0; k < opts[1].length; k++) {
                        picker.addItem(opts[1][k].isEmpty() ? "" : opts[1][k] + " - " + opts[2][k]);
                    }
                    picker.setSelectedIndex(Math.max(0, code.getSelectedIndex()));
                    hidden.setSelectedIndex(picker.getSelectedIndex());
                    code.setSelectedIndex(picker.getSelectedIndex());
                    picker.addActionListener(e -> {
                        code.setSelectedIndex(picker.getSelectedIndex());
                        hidden.setSelectedIndex(picker.getSelectedIndex());
                    });
                    form.add(new JLabel("Subject *"));
                    form.add(picker);
                }
                continue;
            }
            form.add(new JLabel(cols[i] + ((req == null || req[i]) ? " *" : "")));
            if (opts != null && opts[i] != null) {

                JComboBox<String> cb = new JComboBox<>(opts[i]);
                // Re-apply a prefilled room after the Mode listener has run.
                if (cur != null && roomCombo != null && cur.length > 7
                && cur[7] != null && !cur[7].trim().isEmpty()
                && !"Online".equalsIgnoreCase(cur.length > 6 ? cur[6] : "")) {
                    String presetRoom = cur[7].trim();
                    boolean found = false;
                    for (int k = 0; k < roomCombo.getItemCount(); k++) {
                        if (presetRoom.equalsIgnoreCase(roomCombo.getItemAt(k))) {
                            roomCombo.setSelectedIndex(k);
                            found = true;
                            break;
                        }
                    }
                    if (!found) {
                        roomCombo.addItem(presetRoom);
                        roomCombo.setSelectedItem(presetRoom);
                    }
                }
                if ("Start".equals(cols[i]) || "End".equals(cols[i])) {
                    cb.setEditable(true);
                }


                if ((cur == null || i >= cur.length || cur[i] == null || cur[i].trim().isEmpty())     && ("Start".equals(cols[i]) || "End".equals(cols[i]))) {
                    cb.setSelectedItem("");
                }
                // Load the saved value into every dropdown so Edit shows the original record.
                if (cur != null && i < cur.length && cur[i] != null && !cur[i].trim().isEmpty()) {
                    String savedValue = cur[i].trim();
                    boolean savedFound = false;
                    for (int k = 0; k < cb.getItemCount(); k++) {
                        if (savedValue.equalsIgnoreCase(cb.getItemAt(k))) {
                            cb.setSelectedIndex(k);
                            savedFound = true;
                            break;
                        }
                    }
                    if (!savedFound) {
                        if (!cb.isEditable()) cb.addItem(savedValue);
                        cb.setSelectedItem(savedValue);
                    }
                }
                inputs[i] = cb;

                if ("Mode".equals(cols[i])) {
                    modeCombo = cb;
                }

                if ("Room".equals(cols[i])) {
                    roomCombo = cb;
                }

            } else {
                String currentValue = "";

                if (cur != null && i < cur.length && cur[i] != null) {
                    currentValue = cur[i];
                }

                inputs[i] = new JTextField(currentValue, 20);
            }
            form.add(inputs[i]);
        }
        // Automatically control the Room dropdown based on the selected Mode.
        if (modeCombo != null && roomCombo != null) {

            // Create final references for use inside the lambda.
            final JComboBox<String> selectedModeCombo = modeCombo;
            final JComboBox<String> selectedRoomCombo = roomCombo;

            Runnable updateRoom = () -> {
                String selectedMode = String.valueOf(
                selectedModeCombo.getSelectedItem()
                );

                if ("Online".equalsIgnoreCase(selectedMode)) {

                    // Add MS Teams if it does not exist yet.
                    boolean hasTeams = false;

                    for (int i = 0; i < selectedRoomCombo.getItemCount(); i++) {
                        if ("MS Teams".equalsIgnoreCase(
                        selectedRoomCombo.getItemAt(i))) {
                            hasTeams = true;
                            break;
                        }
                    }

                    if (!hasTeams) {
                        selectedRoomCombo.addItem("MS Teams");
                    }

                    selectedRoomCombo.setSelectedItem("MS Teams");
                    selectedRoomCombo.setEnabled(false);

                } else {

                    selectedRoomCombo.setEnabled(true);

                    if ("MS Teams".equalsIgnoreCase(
                    String.valueOf(selectedRoomCombo.getSelectedItem()))) {
                        selectedRoomCombo.setSelectedIndex(0);
                    }
                }
            };

            selectedModeCombo.addActionListener(e -> updateRoom.run());

            // Apply the correct state when opening Add or Edit.
            updateRoom.run();

        }

        // Filter the Professor dropdown whenever Day, Start, or End changes.
        // This is a convenience filter only; the validator below rechecks the
        // database at Save time to protect against concurrent schedule changes.
        if (cols.length > 8 && "Professor".equals(cols[8])
        && inputs[3] instanceof JComboBox
        && inputs[4] instanceof JComboBox
        && inputs[5] instanceof JComboBox
        && inputs[8] instanceof JComboBox) {

            @SuppressWarnings("unchecked")
            JComboBox<String> dayBox = (JComboBox<String>) inputs[3];
            @SuppressWarnings("unchecked")
            JComboBox<String> startBox = (JComboBox<String>) inputs[4];
            @SuppressWarnings("unchecked")
            JComboBox<String> endBox = (JComboBox<String>) inputs[5];
            @SuppressWarnings("unchecked")
            JComboBox<String> professorBox = (JComboBox<String>) inputs[8];

            boolean[] refreshingProfessorChoices = {false};

            Runnable refreshProfessorChoices = () -> {
                if (refreshingProfessorChoices[0]) return;

                String dayValue = String.valueOf(dayBox.getSelectedItem());
                Object startValue = startBox.isEditable()
                    ? startBox.getEditor().getItem() : startBox.getSelectedItem();
                Object endValue = endBox.isEditable()
                    ? endBox.getEditor().getItem() : endBox.getSelectedItem();

                String startText = startValue == null ? "" : startValue.toString().trim();
                String endText = endValue == null ? "" : endValue.toString().trim();

                String selected = String.valueOf(professorBox.getSelectedItem());
                String[] choices = availableProfessorNamesForSlot(
                    dayValue, startText, endText, cur
                );

                refreshingProfessorChoices[0] = true;
                try {
                    professorBox.removeAllItems();
                    for (String name : choices) professorBox.addItem(name);

                    if (!selected.isEmpty()) {
                        for (int i = 0; i < professorBox.getItemCount(); i++) {
                            if (selected.equalsIgnoreCase(professorBox.getItemAt(i))) {
                                professorBox.setSelectedIndex(i);
                                break;
                            }
                        }
                    }
                    if (professorBox.getSelectedIndex() < 0
                    && professorBox.getItemCount() > 0) {
                        professorBox.setSelectedIndex(0);
                    }
                } finally {
                    refreshingProfessorChoices[0] = false;
                }
            };

            dayBox.addActionListener(e -> refreshProfessorChoices.run());
            startBox.addActionListener(e -> refreshProfessorChoices.run());
            endBox.addActionListener(e -> refreshProfessorChoices.run());
            refreshProfessorChoices.run();
        }
        while (true) {
            int r = JOptionPane.showConfirmDialog(this, form, title, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (r != JOptionPane.OK_OPTION) {
                return null;
            }
            if (splitName) {
                String last = lastName.getText().trim(), first = firstName.getText().trim(), middle = middleName.getText().trim();
                if (last.isEmpty() || first.isEmpty()) {
                    warn("Please fill in Last Name and First Name.");
                    continue;
                }
                ((JTextField) inputs[0]).setText(last + ", " + first + (middle.isEmpty() ? "" : " " + middle));
            }
            String[] out = new String[cols.length];
            String missing = null;
            for (int i = 0; i < cols.length; i++) {
                if (inputs[i] instanceof JComboBox) {
                    JComboBox<?> box = (JComboBox<?>) inputs[i];
                    Object value = box.isEditable() ? box.getEditor().getItem() : box.getSelectedItem();
                    out[i] = value == null ? "" : String.valueOf(value).trim();
                } else {
                    out[i] = ((JTextField) inputs[i]).getText().trim();
                }

                // Clean up typed times, so "8:00am" or "13:30" becomes "8:00 AM" or "1:30 PM"
                if (("Start".equals(cols[i]) || "End".equals(cols[i])) && !out[i].isEmpty()) {
                    try {
                        out[i] = parseScheduleTime(out[i]).format(DateTimeFormatter.ofPattern("h:mm a", Locale.US));
                    } catch (Exception ignored) {
                        // Invalid text is left as is, and the validator shows the error message.
                    }
                }
                if (out[i].isEmpty() && (req == null || req[i]) && missing == null) {
                    missing = cols[i];
                }
            }
            if (missing != null) {
                warn("Please fill in: " + missing);
                continue;
            }
            String err = validator == null ? null : validator.apply(out, cur);
            if ("__CANCEL_DIALOG__".equals(err)) {
                return null;
            }
            if (err != null) {
                warn(err);
                continue;
            }
            return out;
        }
    }

    // ====================== ANNOUNCEMENT CRUD DATABASE ======================

    int insertAnnouncementToDatabase(String[] r) {
        if (currentUserId <= 0) {
            warn("Unable to identify the logged-in admin account.");
            return -1;
        }

        String announcementSql =
        "INSERT INTO announcements " +
        "(user_id, title, content, category, audience, announcement_date, pinned) " +
        "VALUES (?, ?, ?, ?, ?, ?, ?)";

        // Audience supports "All students" or a specific block name such as "BSIT 3-1".
        // Notifications are stored in the same transaction as the announcement.

        String notificationSql =
        "INSERT INTO notifications " +
        "(user_id, title, message, notification_type, related_id) " +
        "SELECT u.user_Id, ?, ?, 'Announcement', ? " +
        "FROM users u " +
        "WHERE " +
        "(LOWER(TRIM(?)) = 'everyone') " +
        "OR (LOWER(TRIM(?)) = 'students' " +
        "AND UPPER(TRIM(u.role)) = 'STUDENT') " +
        "OR (LOWER(TRIM(?)) = 'student representatives' " +
        "AND UPPER(TRIM(u.role)) = 'STUDENT REPRESENTATIVE') " +
        "OR (LOWER(TRIM(?)) = 'faculty' " +
        "AND UPPER(TRIM(u.role)) = 'PROFESSOR')";

        try (Connection conn = database.getConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                int announcementId;
                try (PreparedStatement pst = conn.prepareStatement(
                announcementSql, Statement.RETURN_GENERATED_KEYS)) {
                    pst.setInt(1, currentUserId);
                    pst.setString(2, r[0]);
                    pst.setString(3, r[5]);
                    pst.setString(4, r[1]);
                    pst.setString(5, r[2]);

                    if (r[3].trim().isEmpty()) {
                        pst.setNull(6, java.sql.Types.DATE);
                    } else {
                        pst.setDate(6, java.sql.Date.valueOf(r[3].trim()));
                    }
                    pst.setBoolean(7, r[4].equalsIgnoreCase("Yes"));
                    pst.executeUpdate();

                    try (ResultSet keys = pst.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("MySQL did not return the new announcement ID.");
                        }
                        announcementId = keys.getInt(1);
                    }
                }

                String notificationTitle = "Announcement: " + r[0];
                String notificationMessage = "New announcement for " + r[2] + ". " + r[5];
                try (PreparedStatement notification =
                conn.prepareStatement(notificationSql)) {

                    notification.setString(1, notificationTitle);
                    notification.setString(2, notificationMessage);
                    notification.setInt(3, announcementId);

                    notification.setString(4, r[2]);
                    notification.setString(5, r[2]);
                    notification.setString(6, r[2]);
                    notification.setString(7, r[2]);

                    notification.executeUpdate();
                }
                conn.commit();
                conn.setAutoCommit(previousAutoCommit);
                return announcementId;
            } catch (SQLException | IllegalArgumentException ex) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    ex.addSuppressed(rollbackEx);
                }
                try {
                    conn.setAutoCommit(previousAutoCommit);
                } catch (SQLException resetEx) {
                    ex.addSuppressed(resetEx);
                }
                throw ex;
            }
        } catch (SQLException | IllegalArgumentException e) {
            JOptionPane.showMessageDialog(
            this,
            "Unable to add announcement or create its Profile notifications.\n" + e.getMessage(),
            "Database Error",
            JOptionPane.ERROR_MESSAGE
            );
            e.printStackTrace();
        }

        return -1;
    }

    boolean updateAnnouncementInDatabase(String[] r) {
        String sql =
        "UPDATE announcements SET title=?, category=?, audience=?, " +
        "announcement_date=?, pinned=?, content=? " +
        "WHERE announcement_id=?";

        try (Connection conn = database.getConnection();
        PreparedStatement pst = conn.prepareStatement(sql)) {

            pst.setString(1, r[0]);
            pst.setString(2, r[1]);
            pst.setString(3, r[2]);

            if (r[3].trim().isEmpty()) {
                pst.setNull(4, java.sql.Types.DATE);
            } else {
                pst.setDate(4, java.sql.Date.valueOf(r[3].trim()));
            }

            pst.setBoolean(5, r[4].equalsIgnoreCase("Yes"));
            pst.setString(6, r[5]);
            pst.setInt(7, Integer.parseInt(r[6]));

            return pst.executeUpdate() > 0;

        } catch (SQLException | IllegalArgumentException e) {
            JOptionPane.showMessageDialog(
            this,
            "Unable to update announcement.\n" + e.getMessage(),
            "Database Error",
            JOptionPane.ERROR_MESSAGE
            );
        }

        return false;
    }


    boolean deleteAnnouncementFromDatabase(String[] r) {
        String sql =
        "DELETE FROM announcements WHERE announcement_id=?";

        try (Connection conn = database.getConnection();
        PreparedStatement pst = conn.prepareStatement(sql)) {

            int announcementId = Integer.parseInt(r[6]);
            // Remove the notifications that were sent for this announcement.
            try (PreparedStatement note = conn.prepareStatement(
            "DELETE FROM notifications WHERE notification_type='Announcement' AND related_id=?")) {
                note.setInt(1, announcementId);
                note.executeUpdate();
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
            pst.setInt(1, announcementId);
            return pst.executeUpdate() > 0;

        } catch (SQLException | IllegalArgumentException e) {
            JOptionPane.showMessageDialog(
            this,
            "Unable to delete announcement.\n" + e.getMessage(),
            "Database Error",
            JOptionPane.ERROR_MESSAGE
            );
        }

        return false;
    }

    JComponent announcementMgmtPage() {
        String[] cols = {
            "Title", "Category", "Audience",
            "Date", "Pinned", "Details"
        };

        String[][] opts = {
            null,
            {"Academic", "Suspension", "Block", "Events", "Enrollment"},
            {
                "Everyone",
                "Students",
                "Student Representatives",
                "Faculty"
            },
            null,
            {"No", "Yes"},
            null
        };

        boolean[] req = {
            true, true, true, false, true, true
        };

        BiFunction<String[], String[], String> val = (n, old) -> {
            if (!n[3].trim().isEmpty()) {
                try {
                    java.sql.Date.valueOf(n[3].trim());
                } catch (IllegalArgumentException ex) {
                    return "Date must use YYYY-MM-DD format.";
                }
            }

            return null;
        };

        // Load announcements from MySQL into the admin table format
        announcements.clear();

        for (String[] a : loadAnnouncements()) {
            announcements.add(new String[] {
                a[2], // Title
                a[5], // Category
                a[6], // Audience
                a[7], // Date
                a[8], // Pinned
                a[3], // Details/content
                a[0]  // Hidden announcement_id
            });
        }

        return crudPage(
        "Announcement Management",
        "Audience: All students or a block like BSIT 3-1. Date format: YYYY-MM-DD",
        cols,
        announcements,
        opts,
        req,
        val,
        null,
        "announcement"
        );
    }

    String[] loadBlockNamesFromDatabase() {
        List<String> blockNames = new ArrayList<>();

        String sql =
        "SELECT block_name FROM blocks " +
        "WHERE UPPER(TRIM(block_name)) <> 'DOMT' " +
        "ORDER BY block_name";

        try (Connection conn = database.getConnection();
        PreparedStatement stmt = conn.prepareStatement(sql);
        ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                String blockName = rs.getString("block_name");

                if (blockName != null && !blockName.trim().isEmpty()) {
                    blockNames.add(blockName.trim());
                }
            }

        } catch (SQLException ex) {
            ex.printStackTrace();
            warn("Could not load blocks from MySQL.");
        }

        // Fallback: use block names from currently loaded schedules
        if (blockNames.isEmpty()) {
            Set<String> existingBlocks = new TreeSet<>();

            for (String[] row : schedule) {
                if (row[0] != null
                && !row[0].trim().isEmpty()
                && !row[0].trim().equalsIgnoreCase("DOMT")) {
                    existingBlocks.add(row[0].trim());
                }
            }

            blockNames.addAll(existingBlocks);
        }

        return blockNames.toArray(new String[0]);
    }

    // ====================== SCHEDULE DATABASE CRUD + CSV IMPORT ======================
    int findScheduleForeignId(String table, String idColumn, String matchColumn, String value) throws SQLException {
        String sql = "SELECT " + idColumn + " FROM " + table + " WHERE LOWER(TRIM(" + matchColumn + ")) = LOWER(TRIM(?)) LIMIT 1";
        try (Connection conn = database.getConnection(); PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setString(1, value);
            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        return -1;
    }

    int insertScheduleToDatabase(String[] r) {
        try (Connection conn = database.getConnection()) {
            int blockId = findScheduleForeignId("blocks", "block_id", "block_name", r[0]);
            int subjectId = findScheduleForeignId("subjects", "subject_Id", "subject_code", r[1]);
            int facultyId = findScheduleForeignId("faculty", "faculty_id", "name", r[8]);
            if (blockId < 0 || subjectId < 0 || facultyId < 0) {
                warn("Could not match the selected block, subject code, or professor to MySQL.");
                return -1;
            }
            String sql = "INSERT INTO schedules (day, subject_Id, faculty_Id, mode, room, start_time, end_time, block_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement pst = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                pst.setString(1, fullDayName(r[3]));
                pst.setInt(2, subjectId);
                pst.setInt(3, facultyId);
                pst.setString(4, r[6]);
                pst.setString(5, r[7].trim().isEmpty() ? "TBA" : r[7]);
                pst.setTime(6, java.sql.Time.valueOf(parseScheduleTime(r[4])));
                pst.setTime(7, java.sql.Time.valueOf(parseScheduleTime(r[5])));
                pst.setInt(8, blockId);
                pst.executeUpdate();
                try (ResultSet keys = pst.getGeneratedKeys()) {
                    if (keys.next()) return keys.getInt(1);
                }
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            warn("Failed to save schedule to MySQL: " + ex.getMessage());
        }
        return -1;
    }

    boolean updateScheduleInDatabase(String[] r) {
        try (Connection conn = database.getConnection()) {
            int blockId = findScheduleForeignId("blocks", "block_id", "block_name", r[0]);
            int subjectId = findScheduleForeignId("subjects", "subject_Id", "subject_code", r[1]);
            int facultyId = findScheduleForeignId("faculty", "faculty_id", "name", r[8]);
            if (blockId < 0 || subjectId < 0 || facultyId < 0 || r[9] == null || r[9].trim().isEmpty()) {
                warn("Could not match the selected block, subject code, professor, or schedule ID.");
                return false;
            }
            String sql = "UPDATE schedules SET day=?, subject_Id=?, faculty_Id=?, mode=?, room=?, start_time=?, end_time=?, block_id=? WHERE schedule_id=?";
            try (PreparedStatement pst = conn.prepareStatement(sql)) {
                pst.setString(1, fullDayName(r[3]));
                pst.setInt(2, subjectId);
                pst.setInt(3, facultyId);
                pst.setString(4, r[6]);
                pst.setString(5, r[7].trim().isEmpty() ? "TBA" : r[7]);
                pst.setTime(6, java.sql.Time.valueOf(parseScheduleTime(r[4])));
                pst.setTime(7, java.sql.Time.valueOf(parseScheduleTime(r[5])));
                pst.setInt(8, blockId);
                pst.setInt(9, Integer.parseInt(r[9]));
                return pst.executeUpdate() > 0;
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            warn("Failed to update schedule in MySQL: " + ex.getMessage());
            return false;
        }
    }

    boolean deleteScheduleFromDatabase(String[] r) {
        if (r.length <= 9 || r[9] == null || r[9].trim().isEmpty()) {
            warn("Schedule ID is missing; refresh the schedule list and try again.");
            return false;
        }
        try (Connection conn = database.getConnection(); PreparedStatement pst = conn.prepareStatement("DELETE FROM schedules WHERE schedule_id=?")) {
            pst.setInt(1, Integer.parseInt(r[9]));
            return pst.executeUpdate() > 0;
        } catch (Exception ex) {
            ex.printStackTrace();
            warn("Failed to delete schedule from MySQL: " + ex.getMessage());
            return false;
        }
    }

    String fullDayName(String day) {
        String d = day == null ? "" : day.trim();
        for (String full : new String[]{"Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"}) {
            if (full.equalsIgnoreCase(d) || full.toLowerCase(Locale.ROOT).startsWith(d.toLowerCase(Locale.ROOT))) return full;
        }
        throw new IllegalArgumentException("Unsupported class day: " + day);
    }

    java.time.LocalTime parseScheduleTime(String text) {
        String value = text.trim().toUpperCase(Locale.ROOT).replaceAll("\\s+", " ");
        for (DateTimeFormatter fmt : new DateTimeFormatter[]{DateTimeFormatter.ofPattern("h:mm a", Locale.US), DateTimeFormatter.ofPattern("H:mm", Locale.US), DateTimeFormatter.ofPattern("HH:mm:ss", Locale.US)}) {
            try { return java.time.LocalTime.parse(value, fmt); } catch (Exception ignored) {}
        }
        throw new IllegalArgumentException("Invalid time: " + text + " (use 9:00 AM or 09:00)");
    }

    List<String> parseCsvLine(String line) {
        List<String> cells = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') { cell.append('"'); i++; }
                else quoted = !quoted;
            } else if (ch == ',' && !quoted) {
                cells.add(cell.toString().trim()); cell.setLength(0);
            } else cell.append(ch);
        }
        cells.add(cell.toString().trim());
        return cells;
    }

    void uploadScheduleCsv(List<String[]> scheduleData, Runnable refresh) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Select schedule CSV (export your Excel file as CSV first)");
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("CSV files (*.csv)", "csv"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File file = chooser.getSelectedFile();
        int imported = 0;
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String headerLine = reader.readLine();
            if (headerLine == null) { warn("The selected CSV is empty."); return; }
            List<String> header = parseCsvLine(headerLine);
            Map<String, Integer> indexes = new HashMap<>();
            for (int i = 0; i < header.size(); i++) indexes.put(header.get(i).trim().toLowerCase(Locale.ROOT), i);
            String[] required = {"block_name", "subject_code", "faculty_name", "day", "start_time", "end_time", "mode", "room"};
            for (String col : required) if (!indexes.containsKey(col)) {
                warn("CSV is missing required column: " + col + "\nRequired headers: " + String.join(", ", required)); return;
            }
            List<String[]> rows = new ArrayList<>();
            String line; int lineNo = 1;
            while ((line = reader.readLine()) != null) {
                lineNo++;
                if (line.trim().isEmpty()) continue;
                List<String> cells = parseCsvLine(line);
                String[] row = new String[8];
                for (int i = 0; i < required.length; i++) {
                    int idx = indexes.get(required[i]);
                    if (idx >= cells.size()) throw new IOException("Row " + lineNo + " is missing a value for " + required[i]);
                    row[i] = cells.get(idx);
                }
                if (row[0].isEmpty() || row[1].isEmpty() || row[2].isEmpty() || row[3].isEmpty()) throw new IOException("Row " + lineNo + " has a blank block, subject code, professor, or day.");
                fullDayName(row[3]);
                java.time.LocalTime start = parseScheduleTime(row[4]);
                java.time.LocalTime end = parseScheduleTime(row[5]);
                if (!end.isAfter(start)) throw new IOException("Row " + lineNo + ": end time must be after start time.");
                if (!row[6].equalsIgnoreCase("FTF") && !row[6].equalsIgnoreCase("Online")) throw new IOException("Row " + lineNo + ": mode must be FTF or Online.");
                rows.add(row);
            }
            if (rows.isEmpty()) { info("No schedule rows found to import."); return; }
            int confirm = JOptionPane.showConfirmDialog(this, "Import " + rows.size() + " schedule rows into MySQL?\nEach row will be assigned to its block.", "Confirm Schedule Import", JOptionPane.YES_NO_OPTION);
            if (confirm != JOptionPane.YES_OPTION) return;
            try (Connection conn = database.getConnection()) {
                boolean oldAuto = conn.getAutoCommit();
                conn.setAutoCommit(false);
                try {
                    String sql = "INSERT INTO schedules (day, subject_Id, faculty_Id, mode, room, start_time, end_time, block_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
                    try (PreparedStatement pst = conn.prepareStatement(sql)) {
                        for (int i = 0; i < rows.size(); i++) {
                            String[] r = rows.get(i);
                            int blockId = lookupId(conn, "SELECT block_id FROM blocks WHERE LOWER(TRIM(block_name))=LOWER(TRIM(?))", r[0]);
                            int subjectId = lookupId(conn, "SELECT subject_Id FROM subjects WHERE LOWER(TRIM(subject_code))=LOWER(TRIM(?))", r[1]);
                            int facultyId = lookupId(conn, "SELECT faculty_id FROM faculty WHERE LOWER(TRIM(name))=LOWER(TRIM(?))", r[2]);
                            if (blockId < 0 || subjectId < 0 || facultyId < 0) throw new SQLException("CSV data row " + (i + 2) + ": couldn't match block/subject/professor. Check spelling in your database.");
                            pst.setString(1, fullDayName(r[3])); pst.setInt(2, subjectId); pst.setInt(3, facultyId); pst.setString(4, r[6]);
                            pst.setString(5, r[7].isEmpty() ? "TBA" : r[7]); pst.setTime(6, java.sql.Time.valueOf(parseScheduleTime(r[4]))); pst.setTime(7, java.sql.Time.valueOf(parseScheduleTime(r[5]))); pst.setInt(8, blockId);
                            pst.addBatch();
                        }
                        pst.executeBatch();
                    }
                    conn.commit(); imported = rows.size();
                } catch (Exception ex) { conn.rollback(); throw ex; }
                finally { conn.setAutoCommit(oldAuto); }
            }
            logActivity("Schedules imported from CSV: " + imported + " row(s)");
            scheduleData.clear(); scheduleData.addAll(loadSchedules());
            refresh.run();
            info("Successfully imported " + imported + " schedule rows.");
        } catch (Exception ex) {
            ex.printStackTrace();
            warn("Schedule upload was cancelled; no rows were imported.\n" + ex.getMessage());
        }
    }

    int lookupId(Connection conn, String sql, String value) throws SQLException {
        try (PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setString(1, value);
            try (ResultSet rs = pst.executeQuery()) { return rs.next() ? rs.getInt(1) : -1; }
        }
    }

    boolean openAvailabilityTab = false;
    java.util.function.Consumer<String[]> scheduleAddHook;

    // Subject codes and names from MySQL, in matching order, with a blank first choice.
    // Returns nulls if none could be loaded, so the form falls back to text fields.
    String[][] loadSubjectOptions() {
        List<String> codes = new ArrayList<>();
        List<String> names = new ArrayList<>();
        codes.add("");
        names.add("");
        String sql = "SELECT subject_code, subject_name FROM subjects ORDER BY subject_code";
        try (Connection conn = database.getConnection();
        PreparedStatement pst = conn.prepareStatement(sql);
        ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                codes.add(rs.getString("subject_code"));
                names.add(rs.getString("subject_name"));
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            warn("Could not load subjects from MySQL.");
        }
        if (codes.size() == 1) return new String[][]{null, null};
        return new String[][]{codes.toArray(new String[0]), names.toArray(new String[0])};
    }


    String suggestAlternativeSchedule(String[] candidate, String[] old) {
        if (candidate == null || candidate.length < 9) return "Please choose another time or room.";
        double duration = toHours(candidate[5]) - toHours(candidate[4]);
        if (duration <= 0) return "Please choose another time or room.";

        List<String> rooms = new ArrayList<>();
        if ("Online".equalsIgnoreCase(candidate[6])) {
            rooms.add("MS Teams");
        } else {
            rooms.addAll(Arrays.asList(
            "Room 100", "Room 101", "Room 102", "Room 103", "Room 104",
            "Room 105", "Room 106", "Room 107", "Room 108", "Room 109",
            "Room 110", "Room 200", "Room 201", "Room 202", "Room 203",
            "Room 204", "Room 205", "Room 206", "Room 207", "Room 208",
            "Room 209", "Room 210", "Room 300", "Room 301", "Room 302",
            "Room 303", "Room 304", "Room 305", "Room 306", "Room 307",
            "Room 308", "Room 309", "Room 310"
            ));
        }

        for (double start = 7.0; start + duration <= 21.0; start += 0.5) {
            double end = start + duration;
            for (String roomName : rooms) {
                boolean conflict = false;
                for (String[] existing : schedule) {
                    if (existing == null || existing.length < 9) continue;
                    if (old != null && old.length > 9 && existing.length > 9
                    && Objects.equals(existing[9], old[9])) continue;
                    if (!sameScheduleDay(candidate[3], existing[3])) continue;

                    double existingStart = toHours(existing[4]);
                    double existingEnd = toHours(existing[5]);
                    if (!(start < existingEnd && existingStart < end)) continue;

                    if (candidate[0].equalsIgnoreCase(existing[0])
                    || candidate[8].equalsIgnoreCase(existing[8])) {
                        conflict = true;
                        break;
                    }
                    if ("FTF".equalsIgnoreCase(candidate[6])
                    && "FTF".equalsIgnoreCase(existing[6])
                    && normalizeRoomName(roomName).equals(normalizeRoomName(existing[7]))) {
                        conflict = true;
                        break;
                    }
                }
                if (!conflict) {
                    DateTimeFormatter fmt = DateTimeFormatter.ofPattern("h:mm a", Locale.US);
                    String startText = LocalTime.of((int) start, (int) Math.round((start % 1) * 60)).format(fmt);
                    String endText = LocalTime.of((int) end, (int) Math.round((end % 1) * 60)).format(fmt);
                    return "Suggested alternative: " + startText + " - " + endText
                    + ("FTF".equalsIgnoreCase(candidate[6]) ? " in " + roomName : " (Online)") + ".";
                }
            }
        }
        return "No free alternative was found on " + candidate[3]
        + " between 7:00 AM and 9:00 PM. Try another day.";
    }

    // Normalize room labels so "100", "Room 100", and "room 100" compare equally.
    String normalizeRoomName(String room) {
        if (room == null) return "";
        return room.trim().replaceFirst("(?i)^room\\s*", "").trim().toLowerCase(Locale.ROOT);
    }

    // MySQL stores full day names while the Swing tables use three-letter labels.
    boolean sameScheduleDay(String first, String second) {
        if (first == null || second == null) return false;
        return first.trim().substring(0, Math.min(3, first.trim().length()))
        .equalsIgnoreCase(second.trim().substring(0, Math.min(3, second.trim().length())));
    }

    String[] buildTimeOptions() {
        List<String> times = new ArrayList<>();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("h:mm a", Locale.US);
        for (int m = 7 * 60; m <= 21 * 60; m += 30) {
            times.add(LocalTime.of(m / 60, m % 60).format(fmt));
        }
        return times.toArray(new String[0]);
    }

    // Returns faculty members who are free for the selected day/time.
    // Weekly workload is deliberately checked again on Save so the workload
    // warning/reassignment popup remains available when an admin selects them.
    String[] availableProfessorNamesForSlot(
    String day, String startText, String endText, String[] oldRow) {

        double start = toHours(startText);
        double end = toHours(endText);
        List<String[]> orderedFaculty = new ArrayList<>(faculty);
        orderedFaculty.sort(Comparator.comparingInt(this::facultyAssignmentPriority));

        if (day == null || day.trim().isEmpty() || start < 0 || end <= start) {
            String[] all = new String[orderedFaculty.size()];
            for (int i = 0; i < orderedFaculty.size(); i++) all[i] = orderedFaculty.get(i)[0];
            return all;
        }

        List<String[]> latestSchedules = loadSchedules();
        String oldId = oldRow != null && oldRow.length > 9 ? oldRow[9] : null;
        List<String> available = new ArrayList<>();

        for (String[] f : orderedFaculty) {
            if (f == null || f.length == 0 || f[0] == null) continue;
            boolean conflict = false;

            for (String[] existing : latestSchedules) {
                if (existing == null || existing.length <= 8) continue;
                if (oldId != null && existing.length > 9 && oldId.equals(existing[9])) continue;
                if (!sameScheduleDay(existing[3], day)) continue;
                if (!existing[8].equalsIgnoreCase(f[0])) continue;

                double existingStart = toHours(existing[4]);
                double existingEnd = toHours(existing[5]);
                if (start < existingEnd && existingStart < end) {
                    conflict = true;
                    break;
                }
            }

            if (!conflict) available.add(f[0]);
        }

        // If everyone is busy, keep the full list visible. Save-time validation
        // will explain the conflict and prevent an invalid assignment.
        if (available.isEmpty()) {
            for (String[] f : orderedFaculty) {
                if (f != null && f.length > 0 && f[0] != null) available.add(f[0]);
            }
        }

        return available.toArray(new String[0]);
    }

    JComponent scheduleMgmtPage() {
        schedule.clear();
        schedule.addAll(loadSchedules());

        // Refresh all registered faculty from MySQL
        faculty.clear();
        faculty.addAll(loadFaculty());

        String[] cols = {
            "Block", "Code", "Subject", "Day",
            "Start", "End", "Mode", "Room", "Professor"
        };

        // Load professor names

        // Show faculty in assignment priority order:
        // Part-time, Temporary Substitute, then Regular Instructor.
        List<String[]> prioritizedFaculty = new ArrayList<>(faculty);
        prioritizedFaculty.sort(
        Comparator.comparingInt(this::facultyAssignmentPriority)
        );

        // Load professor names
        String[] profNames = new String[prioritizedFaculty.size()];
        for (int i = 0; i < prioritizedFaculty.size(); i++) {
            profNames[i] = prioritizedFaculty.get(i)[0];
        }

        String[][] subjectOptions = loadSubjectOptions();

        String[] timeOptions = buildTimeOptions();

        String[][] opts = {
            loadBlockNamesFromDatabase(),
            subjectOptions[0],
            subjectOptions[1],
            DAYS,
            timeOptions, // Start time
            timeOptions, // End time
            {"FTF", "Online"},
            {
                "Room 100", "Room 101", "Room 102", "Room 103", "Room 104", "Room 105",
                "Room 106", "Room 107", "Room 108", "Room 109", "Room 110",
                "Room 200", "Room 201", "Room 202", "Room 203", "Room 204", "Room 205",
                "Room 206", "Room 207", "Room 208", "Room 209", "Room 210",
                "Room 300", "Room 301", "Room 302", "Room 303", "Room 304", "Room 305",
                "Room 306", "Room 307", "Room 308", "Room 309", "Room 310"
            },
            profNames
        };

        boolean[] req = {
            true, true, true, true, true,
            true, true, false, true
        };


        BiFunction<String[], String[], String> val = (n, old) -> {
            // Refresh from MySQL immediately before validating. This catches changes
            // made by another admin after the Add/Edit dialog was opened.
            schedule.clear();
            schedule.addAll(loadSchedules());

            double s = toHours(n[4]);
            double e = toHours(n[5]);

            if (s < 0 || e < 0) {
                return "Please enter valid times (example: 7:15 AM or 2:45 PM).";
            }

            if (e <= s) {
                return "End time must be later than the start time.";
            }

            if ("FTF".equalsIgnoreCase(n[6]) && n[7].trim().isEmpty()) {
                return "Please assign a room for face-to-face classes.";
            }

            // First check hard conflicts. These cannot be fixed by changing professor.
            for (String[] c : schedule) {
                if (c == null || c.length < 9) continue;

                if (old != null && old.length > 9 && c.length > 9
                && Objects.equals(c[9], old[9])) {
                    continue;
                }

                if (!sameScheduleDay(c[3], n[3])) continue;

                double cs = toHours(c[4]);
                double ce = toHours(c[5]);
                boolean overlap = s < ce && cs < e;
                if (!overlap) continue;

                if (c[0].equalsIgnoreCase(n[0])) {
                    return "Conflict: block " + n[0]
                    + " already has " + c[2] + " at that time.\\n"
                    + suggestAlternativeSchedule(n, old);
                }

                if ("FTF".equalsIgnoreCase(n[6])
                && "FTF".equalsIgnoreCase(c[6])
                && normalizeRoomName(c[7]).equals(normalizeRoomName(n[7]))) {
                    return "Conflict: " + n[7]
                    + " is already used by " + c[2]
                    + " (" + c[0] + ").\\n"
                    + suggestAlternativeSchedule(n, old);
                }
            }

            // Professor overlap is handled separately because another eligible
            // faculty member may take the same class slot.
            String selectedProfessor = n[8];
            if (professorHasTimeConflict(selectedProfessor, n, old)) {
                double classHours = e - s;
                String[] replacement = findNextEligibleFaculty(
                    selectedProfessor, n, old, classHours
                );

                if (replacement == null) {
                    return "Conflict: Prof. " + selectedProfessor
                    + " already has a class during this time, and no other faculty "
                    + "member is both available and within their weekly workload limit.\\n"
                    + suggestAlternativeSchedule(n, old);
                }

                double projected = projectedFacultyHours(replacement, classHours, old);
                double limit = facultyWeeklyLimit(replacement);
                String employmentType = replacement.length > 9
                    ? replacement[9] : "Faculty";

                int choice = JOptionPane.showConfirmDialog(
                    this,
                    "Professor schedule conflict detected.\\n\\n"
                    + "Prof. " + selectedProfessor
                    + " already has another class during this time.\\n\\n"
                    + "Suggested reassignment (following faculty assignment priority):\\n"
                    + replacement[0] + " (" + employmentType + ")\\n"
                    + "Projected weekly workload: " + workloadHours(projected)
                    + " / " + workloadHours(limit) + " hours.\\n\\n"
                    + "Reassign this class to " + replacement[0] + "?",
                    "Professor Schedule Conflict",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE
                );

                if (choice != JOptionPane.YES_OPTION) {
                    return "__CANCEL_DIALOG__";
                }

                // The pending row is changed only after explicit admin approval.
                n[8] = replacement[0];

                // Defensive final check against the freshly loaded schedule.
                if (professorHasTimeConflict(n[8], n, old)) {
                    return "Conflict: the suggested professor is no longer available "
                    + "at this time. Please choose another professor.";
                }
            }

            return null;
        };

        JComponent schedulePage = crudPage(
        "Schedule Management",
        "Edit schedules and rooms. Changes show up for students right away.",
        cols, schedule, opts, req, val, null, "class"
        );
        JTabbedPane scheduleTabs = new JTabbedPane();
        stylePaletteTabs(scheduleTabs);
        scheduleTabs.addTab("Class Schedules", bodyOf(schedulePage));
        scheduleTabs.addTab("Find Availability", availableSchedulePanel(draft -> {
            scheduleTabs.setSelectedIndex(0);
            if (scheduleAddHook != null) scheduleAddHook.accept(draft);
        }));

        JPanel page = pageWrap("Schedule Management",
        "Manage class schedules and find alternative available times and rooms.", scheduleTabs);
        page.putClientProperty("noscroll", Boolean.TRUE);
        return page;
    }

    // ====================== FIND AVAILABILITY ======================
    JPanel availableSchedulePanel(java.util.function.Consumer<String[]> useSlot) {
        JPanel card = card();

        // Room options are loaded from the actual schedule records in MySQL.
        JComboBox<String> room = new JComboBox<>();
        room.setPreferredSize(new Dimension(170, 32));
        room.addItem("All Rooms");
        Runnable loadRoomChoices = () -> {
            String selected = String.valueOf(room.getSelectedItem());
            Set<String> rooms = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            for (String[] row : loadSchedules()) {
                if (row.length > 7 && row[7] != null && !row[7].trim().isEmpty()
                && !"Online".equalsIgnoreCase(row[6])) {
                    String value = row[7].trim();
                    if (!value.matches("(?i)^room\\s+.*")) value = "Room " + value;
                    rooms.add(value);
                }
            }
            // Include every classroom the Add Schedule form offers, even rooms with no class yet.
            for (int floor = 1; floor <= 3; floor++) {
                for (int roomNo = 0; roomNo < 10; roomNo++) rooms.add("Room " + (floor * 100 + roomNo));
            }
            room.removeAllItems();
            room.addItem("All Rooms");
            for (String value : rooms) room.addItem(value);
            room.setSelectedItem(rooms.contains(selected) ? selected : "All Rooms");
        };
        loadRoomChoices.run();

        JComboBox<String> day = new JComboBox<>(
        new String[]{"All Days", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"}
        );

        JComboBox<String> mode = new JComboBox<>(
        new String[]{"FTF", "Online"}
        );

        List<String> timeChoices = new ArrayList<>();
        timeChoices.add("Any Time");

        DateTimeFormatter timeFormat =
        DateTimeFormatter.ofPattern("h:mm a", Locale.US);

        for (int minutes = 7 * 60; minutes <= 21 * 60; minutes += 30) {
            timeChoices.add(
            LocalTime.of(minutes / 60, minutes % 60).format(timeFormat)
            );
        }

        JComboBox<String> startTime =
        new JComboBox<>(timeChoices.toArray(new String[0]));

        JComboBox<String> endTime =
        new JComboBox<>(timeChoices.toArray(new String[0]));

        startTime.setSelectedItem("Any Time");
        endTime.setSelectedItem("Any Time");

        JPanel filters = new JPanel(new GridLayout(1, 5, 12, 8));
        filters.setOpaque(false);
        filters.add(formField("Room", room));
        filters.add(formField("Day", day));
        filters.add(formField("Start time", startTime));
        filters.add(formField("End time", endTime));
        filters.add(formField("Class mode", mode));

        JLabel totalValue = lbl("0", FONT_TITLE, COLOR_PRIMARY);
        JLabel availableValue = lbl("—", FONT_TITLE, COLOR_PRIMARY);
        JLabel occupiedValue = lbl("—", FONT_TITLE, COLOR_PRIMARY);

        JPanel summary = new JPanel(new GridLayout(1, 3, 12, 0));
        summary.setOpaque(false);
        summary.add(availabilitySummaryCard("Total slots", totalValue));
        summary.add(availabilitySummaryCard("Available", availableValue));
        summary.add(availabilitySummaryCard("Occupied", occupiedValue));

        DefaultTableModel model = new DefaultTableModel(
        new String[]{"Day", "Room", "Status", "Professor", "Subject", "Block", "Scheduled Time"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable table = new JTable(model);
        styleTable(table);
        // Expand the columns to use the full viewport width instead of leaving
        // a large unused area on the right side of the availability table.
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        table.setRowHeight(32);
        int[] availabilityWidths = {90, 120, 120, 190, 210, 130, 190};
        for (int i = 0; i < availabilityWidths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(availabilityWidths[i]);
        }
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        // Fixed viewport: extra results scroll within the table, not the whole page.
        table.setPreferredScrollableViewportSize(new Dimension(1120, 330));

        String[] searched = {"Any Time", "Any Time", "FTF"};

        Runnable useSelectedSlot = () -> {
            int viewRow = table.getSelectedRow();
            if (viewRow < 0) {
                warn("Please select an available time row first.");
                return;
            }
            int row = table.convertRowIndexToModel(viewRow);
            if (!"Available".equalsIgnoreCase(String.valueOf(model.getValueAt(row, 2)))) {
                warn("That period is occupied. Select a row marked Available.");
                return;
            }
            String scheduledTime = String.valueOf(model.getValueAt(row, 6));
            String[] range = scheduledTime.split("\\s+-\\s+", 2);
            if (range.length != 2) {
                warn("Select a specific available time range before adding a schedule.");
                return;
            }
            String[] draft = new String[9];
            Arrays.fill(draft, "");
            draft[3] = String.valueOf(model.getValueAt(row, 0));
            draft[4] = range[0].trim();
            draft[5] = range[1].trim();
            draft[6] = searched[2];
            draft[7] = String.valueOf(model.getValueAt(row, 1));
            useSlot.accept(draft);
        };

        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    useSelectedSlot.run();
                }
            }
        });

        JScrollPane scroll = new JScrollPane(table);
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.setBorder(new LineBorder(COLOR_LINE));
        scroll.setPreferredSize(new Dimension(1120, 350));
        scroll.setMinimumSize(new Dimension(620, 280));
        scroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);

        JCheckBox availableOnly = new JCheckBox("Show available only");
        availableOnly.setOpaque(false);
        availableOnly.setFont(FONT_SMALL);
        availableOnly.setForeground(COLOR_TEXT);

        JLabel result = lbl("Choose a day and time range, then check room availability.",
        FONT_SMALL, COLOR_TEXT_MUTED);
        JButton search = btn("Check availability", true);

        // Stores the latest result rows so the checkbox can filter without querying again.
        List<Object[]> latestRows = new ArrayList<>();

        Runnable applyTableFilter = () -> {
            model.setRowCount(0);
            for (Object[] row : latestRows) {
                if (!availableOnly.isSelected()
                || "Available".equalsIgnoreCase(String.valueOf(row[2]))) {
                    model.addRow(row);
                }
            }
            // Taller rows so every booked class for the day is visible.
            for (int r = 0; r < model.getRowCount(); r++) {
                table.setRowHeight(r, 32);
            }
        };


        Runnable checkAvailability = () -> {
            latestRows.clear();
            model.setRowCount(0);
            schedule.clear();
            schedule.addAll(loadSchedules());
            loadRoomChoices.run();

            String selectedRoom = String.valueOf(room.getSelectedItem());
            String selectedDay = String.valueOf(day.getSelectedItem());
            String selectedMode = String.valueOf(mode.getSelectedItem());
            String selectedStart = String.valueOf(startTime.getSelectedItem());
            String selectedEnd = String.valueOf(endTime.getSelectedItem());
            searched[0] = selectedStart;
            searched[1] = selectedEnd;
            searched[2] = selectedMode;

            double requestedStart = "Any Time".equals(selectedStart) ? 7.0 : toHours(selectedStart);
            double requestedEnd = "Any Time".equals(selectedEnd) ? 21.0 : toHours(selectedEnd);
            if (requestedStart < 0 || requestedEnd < 0 || requestedEnd <= requestedStart) {
                result.setText("Please choose a valid time range. End time must be later than start time.");
                return;
            }

            List<String> daysToCheck = new ArrayList<>();
            if ("All Days".equalsIgnoreCase(selectedDay)) {
                daysToCheck.addAll(Arrays.asList("Mon", "Tue", "Wed", "Thu", "Fri", "Sat"));
            } else {
                daysToCheck.add(selectedDay);
            }

            List<String> roomsToCheck = new ArrayList<>();
            if ("FTF".equalsIgnoreCase(selectedMode)) {
                for (int i = 1; i < room.getItemCount(); i++) {
                    String roomName = room.getItemAt(i);
                    if ("All Rooms".equals(selectedRoom) || selectedRoom.equalsIgnoreCase(roomName)) roomsToCheck.add(roomName);
                }
            } else {
                roomsToCheck.add("Online");
            }

            int availableCount = 0;
            int occupiedCount = 0;
            DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("h:mm a", Locale.US);
            for (String dayName : daysToCheck) {
                for (String roomName : roomsToCheck) {
                    List<String[]> occupied = new ArrayList<>();
                    for (String[] c : schedule) {
                        if (c == null || c.length < 9 || !dayName.equalsIgnoreCase(c[3])) continue;
                        boolean sameMode = selectedMode.equalsIgnoreCase(c[6]);
                        if (!sameMode) continue;
                        boolean sameRoom = "Online".equalsIgnoreCase(selectedMode)
                        || normalizeRoomName(roomName).equals(normalizeRoomName(c[7]));
                        if (!sameRoom) continue;
                        double classStart = toHours(c[4]);
                        double classEnd = toHours(c[5]);
                        if (classStart < requestedEnd && requestedStart < classEnd) occupied.add(c);
                    }
                    occupied.sort(Comparator.comparingDouble(c -> toHours(c[4])));

                    List<Object[]> groupRows = new ArrayList<>();
                    String roomLabel = "Online".equalsIgnoreCase(selectedMode) ? "Online" : roomName;

                    List<String[]> inWindow = new ArrayList<>();
                    for (String[] c : occupied) {
                        if (toHours(c[5]) > requestedStart && toHours(c[4]) < requestedEnd) inWindow.add(c);
                    }
                    inWindow.sort(Comparator.comparingDouble(c -> toHours(c[4])));

                    double cursor = requestedStart;
                    for (String[] c : inWindow) {
                        double classStart = Math.max(requestedStart, toHours(c[4]));
                        double classEnd = Math.min(requestedEnd, toHours(c[5]));
                        if (classStart - cursor >= 0.5) {
                            groupRows.add(availableRow(dayName, roomLabel, cursor, classStart));
                            availableCount++;
                        }
                        groupRows.add(new Object[]{dayName, roomLabel, "Occupied",
                            c[8], c[2], c[0], c[4] + " - " + c[5]});
                        occupiedCount++;
                        cursor = Math.max(cursor, classEnd);
                    }
                    if (requestedEnd - cursor >= 0.5) {
                        groupRows.add(availableRow(dayName, roomLabel, cursor, requestedEnd));
                        availableCount++;
                    }
                    latestRows.addAll(groupRows);
                }
            }
                

            totalValue.setText(String.valueOf(latestRows.size()));
            availableValue.setText(String.valueOf(availableCount));
            occupiedValue.setText(String.valueOf(occupiedCount));
            applyTableFilter.run();
            result.setText(availableCount + " available time period(s), " + occupiedCount
            + " occupied class(es) across " + selectedDay + ", " + selectedStart + " - " + selectedEnd + ".");
        };
        search.addActionListener(e -> checkAvailability.run());
        availableOnly.addActionListener(e -> applyTableFilter.run());

        JPanel tableHeader = new JPanel(new BorderLayout(10, 0));
        tableHeader.setOpaque(false);
        tableHeader.add(lbl("Room results", FONT_BOLD, COLOR_TEXT), BorderLayout.WEST);
        tableHeader.add(availableOnly, BorderLayout.EAST);

        JPanel tablePanel = new JPanel(new BorderLayout(0, 10));
        tablePanel.setOpaque(false);
        tablePanel.add(tableHeader, BorderLayout.NORTH);
        tablePanel.add(scroll, BorderLayout.CENTER);

        JPanel actionRow = new JPanel(new BorderLayout(10, 0));
        actionRow.setOpaque(false);
        actionRow.add(result, BorderLayout.CENTER);
        actionRow.add(search, BorderLayout.EAST);

        JButton addHere = btn("Add schedule in selected room", false);
        addHere.addActionListener(e -> useSelectedSlot.run());
        JPanel actionButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionButtons.setOpaque(false);
        actionButtons.add(addHere);
        actionButtons.add(search);
        actionRow.add(actionButtons, BorderLayout.EAST);

        JPanel topSection = new JPanel(new BorderLayout(0, 12));
        topSection.setOpaque(false);
        topSection.add(lbl("Pick a room, day and time range to see which classroom periods are available. The table lists free room windows and booked classes with their professor, subject and block. The selected block and professor are checked again against the latest MySQL schedules when you save.",
        FONT_SMALL, COLOR_TEXT_MUTED), BorderLayout.NORTH);

        JPanel filterAndSummary = new JPanel(new BorderLayout(0, 12));
        filterAndSummary.setOpaque(false);
        filterAndSummary.add(filters, BorderLayout.NORTH);
        filterAndSummary.add(summary, BorderLayout.CENTER);
        topSection.add(filterAndSummary, BorderLayout.CENTER);

        JPanel tableSection = new JPanel(new BorderLayout(0, 10));
        tableSection.setOpaque(false);
        tableSection.add(tableHeader, BorderLayout.NORTH);
        tableSection.add(scroll, BorderLayout.CENTER);

        card.setLayout(new BorderLayout(0, 14));
        card.add(topSection, BorderLayout.NORTH);
        card.add(tableSection, BorderLayout.CENTER);
        card.add(actionRow, BorderLayout.SOUTH);
        SwingUtilities.invokeLater(checkAvailability);
        return card;
    }

    // Every class that blocks this day: the room's own classes, plus the chosen block's and
    // professor's classes. Each entry is {start, end, text, reasons[]}, sorted by start time.
    List<Object[]> busyClasses(String dayName, String roomName, String blockName, String professorName) {
        List<Object[]> busy = new ArrayList<>();
        String roomNumber = roomName == null ? null : roomName.replaceFirst("(?i)^room\\s*", "");
        for (String[] c : schedule) {
            if (c.length < 9 || !dayName.equalsIgnoreCase(c[3])) continue;
            List<String> why = new ArrayList<>();
            if (roomNumber != null && "FTF".equalsIgnoreCase(c[6]) && c[7] != null
            && roomNumber.equalsIgnoreCase(c[7].trim().replaceFirst("(?i)^room\\s*", ""))) {
                why.add("Room in use");
            }
            if (blockName != null && blockName.equalsIgnoreCase(c[0])) why.add("Block busy");
            if (professorName != null && professorName.equalsIgnoreCase(c[8])) why.add("Professor busy");
            if (why.isEmpty()) continue;
            String tag = why.size() == 1 && why.get(0).startsWith("Room") ? ""
            : "  [" + String.join(" + ", why) + "]";
            String text = c[4] + " - " + c[5] + "  " + c[2] + " (" + c[0] + "), " + c[8] + tag;
            busy.add(new Object[]{toHours(c[4]), toHours(c[5]), text, why.toArray(new String[0])});
        }
        busy.sort(Comparator.comparingDouble(o -> (Double) o[0]));
        return busy;
    }
        Object[] availableRow(String dayName, String roomLabel, double from, double to) {
        return new Object[]{dayName, roomLabel, "Available", "—", "—", "—",
            hoursLabel(from) + " - " + hoursLabel(to)};
    }

    String hoursLabel(double hours) {
        int minutes = (int) Math.round(hours * 60);
        return LocalTime.of((minutes / 60) % 24, minutes % 60)
        .format(DateTimeFormatter.ofPattern("h:mm a", Locale.US));
    }

    // Free gaps between 7:00 AM and 9:00 PM once the busy classes are removed.
    String freeWindows(List<Object[]> busy) {
        List<String> windows = new ArrayList<>();
        double cursor = 7.0, dayEnd = 21.0;
        for (Object[] b : busy) {
            double start = (Double) b[0], end = (Double) b[1];
            if (start - cursor >= 0.5) windows.add(hoursLabel(cursor) + " - " + hoursLabel(Math.min(start, dayEnd)));
            cursor = Math.max(cursor, end);
        }
        if (dayEnd - cursor >= 0.5) windows.add(hoursLabel(cursor) + " - " + hoursLabel(dayEnd));
        return windows.isEmpty() ? "None" : String.join(", ", windows);
    }

    String bookedHtml(List<Object[]> busy) {
        if (busy.isEmpty()) return "—";
        StringBuilder sb = new StringBuilder("<html>");
        for (int i = 0; i < busy.size(); i++) {
            if (i > 0) sb.append("<br>");
            sb.append(String.valueOf(busy.get(i)[2]).replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"));
        }
        return sb.append("</html>").toString();
    }

    // Legacy availability summary helper; the visible table is populated with one row per class/free interval.
    Object[] availabilityRow(String dayName, String roomLabel, List<Object[]> busy,
    double requestedStart, double requestedEnd) {
        Set<String> reasons = new LinkedHashSet<>();
        for (Object[] b : busy) {
            if (requestedStart < (Double) b[1] && (Double) b[0] < requestedEnd) {
                reasons.addAll(Arrays.asList((String[]) b[3]));
            }
        }
        String free = freeWindows(busy);
        boolean wholeDay = requestedStart <= 0 && requestedEnd >= 24;   // "Any Time" for both
        String status = reasons.isEmpty() ? "Available"
        : (wholeDay && !"None".equals(free) ? "Partly free" : "Occupied");
        String conflict = reasons.isEmpty() ? "—"
        : status.equals("Partly free") ? "Booked at some times" : String.join(", ", reasons);
        return new Object[]{dayName, roomLabel, status, free, bookedHtml(busy), conflict};
    }


    JPanel availabilitySummaryCard(String heading, JLabel value) {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
        new LineBorder(COLOR_LINE), new EmptyBorder(10, 14, 10, 14)
        ));
        panel.add(lbl(heading, FONT_SMALL, COLOR_TEXT_MUTED), BorderLayout.NORTH);
        panel.add(value, BorderLayout.CENTER);
        return panel;
    }

    JComponent facultyMgmtPage() {
        faculty.clear();
        faculty.addAll(loadFaculty());

        String[] cols = {"Professor", "Rank", "Department", "Email", "Preferred contact", "Typical reply", "Office hours", "LinkedIn", "Socials", "Employment type", "Weekly load limit (hrs)"};
        String[][] opts = {null, null, null, null, {"Email", "MS Teams", "Messenger", "Phone", "In-person"}, REPLY_TIMES, null, null, null, {"Part-time", "Temporary Substitute", "Regular Instructor"}, null};
        boolean[] req = {true, true, true, true, true, true, true, false, false, true, true};
        BiFunction<String[], String[], String> val = (n, old) -> {
            if (n[0].trim().isEmpty()) return "Please enter the faculty name.";
            if (!n[0].matches("(?iu)^[\\p{L}][\\p{L} .’\\-]*,\\s*[\\p{L}][\\p{L} .’\\-]*(?:\\s+[\\p{L}][\\p{L} .’\\-]*)?$")) {
                return "Enter the faculty name as Last Name, First Name, and optional Middle Name (example: Dela Cruz, Juan Miguel).";
            }
            if (!n[3].matches("(?i)^[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}$")) {
                return "Please enter a valid email address.";
            }
            for (String[] f : faculty) {
                if (f != old && f[3].equalsIgnoreCase(n[3])) return "That faculty email is already registered.";
            }
            try {
                java.math.BigDecimal limit = new java.math.BigDecimal(n[10]);
                if (limit.compareTo(java.math.BigDecimal.ZERO) <= 0 || limit.compareTo(new java.math.BigDecimal("60")) > 0) {
                    return "Weekly load limit must be greater than 0 and no more than 60 hours.";
                }
            } catch (NumberFormatException ex) {
                return "Please enter a valid weekly load limit.";
            }
            for (String[] f : faculty) {
                if (f != old && f[0].equalsIgnoreCase(n[0])) {
                    return "A professor named " + n[0] + " already exists.";
                }
            }
            return null;
        };
        Predicate<String[]> protect = f -> {
            for (String[] s : schedule) {
                if (s[8].equals(f[0])) {
                    return true;
                }
            }
            return false;
        };
        return crudPage("Faculty Management", "Add, edit or remove professors. (Professors with classes can't be removed.)", cols, faculty, opts, req, val, protect, "professor");
    }


    JComponent userMgmtPage() {
        users.clear();
        users.addAll(loadUsers());

        String[] cols = {
            "Name", "Email", "Role", "Student ID", "Block/Section"
        };

        BiFunction<String[], String[], String> val = (n, old) -> {
            if (n[0].trim().isEmpty()) {
                return "Please enter the user's name.";
            }
            if (!n[0].matches("(?iu)^[\\p{L}][\\p{L} .,'’\\-]*$")) {
                return "Please enter a valid name without numbers or unsupported symbols.";
            }
            if (!Arrays.asList("Student", "Student Representative", "Professor", "Admin")
            .contains(n[2])) {
                return "Please select a valid user role.";
            }

            if (!n[1].matches("(?i)^[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}$")) {
                return "Please enter a valid email address.";
            }

            for (String[] u : users) {
                if (u != old && u[1].equalsIgnoreCase(n[1])) {
                    return "That email address is already registered.";
                }
            }

            boolean student = isStudentRole(n[2]);
            if (student) {
                if (n.length < 5 || n[3].trim().isEmpty() || n[4].trim().isEmpty() || "—".equals(n[4])) {
                    return "Student ID and Block / Section are required for student accounts.";
                }
                for (String[] u : users) {
                    if (u != old && u.length > 3 && !u[3].trim().isEmpty()
                    && u[3].equalsIgnoreCase(n[3].trim())) {
                        return "That Student ID is already assigned to another user.";
                    }
                }
            }

            return null;
        };

        return crudPage(
        "User Management",
        "Add, search, edit, and manage user accounts.",
        cols,
        users,
        null,
        null,
        val,
        null,
        "user"
        );
    }


    String[] userDialog(String title, String[] cur, boolean editing,
    BiFunction<String[], String[], String> validator) {

        JTextField lastName = new JTextField(18);
        JTextField firstName = new JTextField(18);
        JTextField middleName = new JTextField(18);
        JTextField email = new JTextField(18);
        JPasswordField password = new JPasswordField(18);
        JTextField studentId = new JTextField(18);

        JComboBox<String> role = new JComboBox<>(new String[]{
            "Student", "Student Representative", "Professor", "Admin"
        });

        JComboBox<String> block = new JComboBox<>();

        try (Connection conn = database.getConnection();
        PreparedStatement pst = conn.prepareStatement(
        "SELECT block_name FROM blocks ORDER BY block_name");
        ResultSet rs = pst.executeQuery()) {

            while (rs.next()) {
                block.addItem(rs.getString("block_name"));
            }

        } catch (SQLException ex) {
            ex.printStackTrace();
            warn("Could not load Block / Section options.\n" + ex.getMessage());
            return null;
        }

        if (editing && cur != null) {
            role.setSelectedItem(cur[2]);

            String fullName = cur[0];

            if ("Admin".equals(String.valueOf(role.getSelectedItem()))) {
                lastName.setText(fullName);
            } else {
                String[] nameParts = fullName.split(",", 2);

                if (nameParts.length == 2) {
                    lastName.setText(nameParts[0].trim());

                    String[] firstParts = nameParts[1].trim().split("\\s+", 2);
                    firstName.setText(firstParts[0]);

                    if (firstParts.length > 1) {
                        middleName.setText(firstParts[1]);
                    }
                } else {
                    firstName.setText(fullName);
                }
            }

            email.setText(cur[1]);

            if (cur.length > 3) {
                studentId.setText(cur[3]);
            }

            if (cur.length > 4 && !cur[4].equals("—")) {
                block.setSelectedItem(cur[4]);
            }
        }

        JLabel lastNameLabel = new JLabel("Last Name *");
        JLabel firstNameLabel = new JLabel("First Name *");
        JLabel middleNameLabel = new JLabel("Middle Name");
        JLabel adminNameLabel = new JLabel("Admin Name *");

        JLabel emailLabel = new JLabel("Email *");
        JLabel passwordLabel = new JLabel("Password *");
        JLabel roleLabel = new JLabel("Role *");

        JLabel studentIdLabel = new JLabel("Student ID *");
        JLabel blockLabel = new JLabel("Block / Section *");

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));

        Runnable updateForm = () -> {
            boolean admin = "Admin".equals(
            String.valueOf(role.getSelectedItem())
            );

            boolean student = isStudentRole(
            String.valueOf(role.getSelectedItem())
            );

            form.removeAll();

            if (admin) {
                form.add(adminNameLabel);
                form.add(lastName);
            } else {
                form.add(lastNameLabel);
                form.add(lastName);

                form.add(firstNameLabel);
                form.add(firstName);

                form.add(middleNameLabel);
                form.add(middleName);
            }

            form.add(emailLabel);
            form.add(email);

            if (!editing) {
                form.add(passwordLabel);
                form.add(password);
            }

            form.add(roleLabel);
            form.add(role);

            if (student) {
                form.add(studentIdLabel);
                form.add(studentId);

                form.add(blockLabel);
                form.add(block);
            }

            form.revalidate();
            form.repaint();
        };

        Runnable updateStudentFields = () -> {
            boolean show = isStudentRole(String.valueOf(role.getSelectedItem()));

            studentIdLabel.setVisible(show);
            studentId.setVisible(show);
            blockLabel.setVisible(show);
            block.setVisible(show);

            form.revalidate();
            form.repaint();
        };

        role.addActionListener(e -> updateForm.run());
        updateForm.run();

        while (true) {
            int result = JOptionPane.showConfirmDialog(
            this, form, title,
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE
            );

            if (result != JOptionPane.OK_OPTION) {
                return null;
            }

            String last = lastName.getText().trim();
            String first = firstName.getText().trim();
            String middle = middleName.getText().trim();
            String selectedRole = String.valueOf(role.getSelectedItem());

            boolean admin = "Admin".equals(selectedRole);

            if (email.getText().trim().isEmpty()
            || (admin && last.isEmpty())
            || (!admin && (last.isEmpty() || first.isEmpty()))) {

                warn(admin
                ? "Please fill in Admin Name and Email."
                : "Please fill in Last Name, First Name, and Email.");

                continue;
            }

            String fullName = admin
            ? last
            : last + ", " + first
            + (middle.isEmpty() ? "" : " " + middle);

            String selectedStudentId = studentId.getText().trim();
            String selectedBlock = block.getSelectedItem() == null
            ? "" : String.valueOf(block.getSelectedItem());

            if (isStudentRole(selectedRole)
            && (selectedStudentId.isEmpty() || selectedBlock.isEmpty())) {
                warn("Please provide the Student ID and Block / Section.");
                continue;
            }

            String[] validationRow = {
                fullName,
                email.getText().trim(),
                selectedRole,
                isStudentRole(selectedRole) ? selectedStudentId : "",
                isStudentRole(selectedRole) ? selectedBlock : "—"
            };

            String error = validator == null
            ? null : validator.apply(validationRow, cur);

            if (error != null) {
                warn(error);
                continue;
            }

            String enteredPassword = new String(password.getPassword());

            if (!editing && enteredPassword.trim().length() < 4) {
                warn("Initial password must be at least 4 characters.");
                continue;
            }

            return new String[]{
                fullName,
                email.getText().trim(),
                selectedRole,
                isStudentRole(selectedRole) ? selectedStudentId : "",
                isStudentRole(selectedRole) ? selectedBlock : "—",
                "Active",
                editing && cur.length > 6 ? cur[6] : "",
                enteredPassword
            };
        }
    }

    // ====================== MAIN ======================
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(
            UIManager.getCrossPlatformLookAndFeelClassName()
            );
        } catch (Exception ignored) {
        }

        SwingUtilities.invokeLater(() -> {
            new AcadKoSwing().setVisible(true);
        });
    }
}

