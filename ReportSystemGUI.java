import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class ReportSystemGUI extends JFrame {

    private static class User {
        String username;
        String password;

        User(String username, String password) {
            this.username = username;
            this.password = password;
        }
    }

    private static class Report {
        int caseNo;
        String complainant;
        String respondent;
        String place;
        String type;
        String date;
        String time;
        String status;

        Report(String complainant, String respondent, String place, String type, String date, String time,
                String status) {
            this.complainant = complainant;
            this.respondent = respondent;
            this.place = place;
            this.type = type;
            this.date = date;
            this.time = time;
            this.status = status;
        }

        Report(int caseNo, String complainant, String respondent, String place, String type, String date, String time,
                String status) {
            this.caseNo = caseNo;
            this.complainant = complainant;
            this.respondent = respondent;
            this.place = place;
            this.type = type;
            this.date = date;
            this.time = time;
            this.status = status;
        }
    }

    private static final String URL = "jdbc:mysql://localhost:3306/blotter_system";
    private static final String USER_DB = "root";
    private static final String PASSWORD_DB = "";

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER_DB, PASSWORD_DB);
    }

    private boolean createUser(String username, String password) {
        String sql = "INSERT INTO users (username, password) VALUES (?, ?)";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            pstmt.setString(2, password);
            pstmt.executeUpdate();
            return true;
        } catch (SQLException e) {

            if (e.getErrorCode() == 1062) {
                return false;
            }
            e.printStackTrace();
            return false;
        }
    }

    private User validateUser(String username, String password) {
        String sql = "SELECT username, password FROM users WHERE username = ? AND password = ?";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            pstmt.setString(2, password);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return new User(rs.getString("username"), rs.getString("password"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    private boolean addReport(Report report) {
        String sql = "INSERT INTO reports (complainant, respondent, place, incident_type, report_date, report_time, status) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, report.complainant);
            pstmt.setString(2, report.respondent);
            pstmt.setString(3, report.place);
            pstmt.setString(4, report.type);
            pstmt.setString(5, report.date);
            pstmt.setString(6, report.time);
            pstmt.setString(7, report.status);
            pstmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    private List<Report> getAllReports() {
        List<Report> reports = new ArrayList<>();
        String sql = "SELECT * FROM reports ORDER BY complainant ASC";
        try (Connection conn = getConnection();
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Report r = new Report(
                        rs.getInt("case_id"),
                        rs.getString("complainant"),
                        rs.getString("respondent"),
                        rs.getString("place"),
                        rs.getString("incident_type"),
                        rs.getString("report_date"),
                        rs.getString("report_time"),
                        rs.getString("status"));
                reports.add(r);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return reports;
    }

    private boolean updateReport(Report report) {
        String sql = "UPDATE reports SET complainant = ?, respondent = ?, place = ?, incident_type = ?, report_date = ?, report_time = ?, status = ? WHERE case_id = ?";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, report.complainant);
            pstmt.setString(2, report.respondent);
            pstmt.setString(3, report.place);
            pstmt.setString(4, report.type);
            pstmt.setString(5, report.date);
            pstmt.setString(6, report.time);
            pstmt.setString(7, report.status);
            pstmt.setInt(8, report.caseNo);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    private boolean deleteReport(int caseId) {
        String sql = "DELETE FROM reports WHERE case_id = ?";
        try (Connection conn = getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, caseId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    private User loggedInUser = null;

    private CardLayout cardLayout = new CardLayout();
    private JPanel mainPanel = new JPanel(cardLayout);

    private final String WELCOME_PANEL = "Welcome";
    private final String CREATE_PANEL = "CreateAccount";
    private final String LOGIN_PANEL = "Login";
    private final String DASHBOARD_PANEL = "Dashboard";
    private final String ADD_REPORT_PANEL = "AddReport";
    private final String VIEW_REPORTS_PANEL = "ViewReports";
    private final String PRINT_REPORTS_PANEL = "PrintReports";

    public ReportSystemGUI() {

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            System.out.println("MySQL JDBC Driver Registered!");
        } catch (ClassNotFoundException e) {
            JOptionPane.showMessageDialog(this,
                    "MySQL JDBC Driver not found. Ensure the mysql-connector-j JAR file is in your classpath.",
                    "FATAL ERROR", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
            System.exit(1);
        }

        setTitle("Blotter and Incident Report System (Database Connected)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(800, 600);
        setLocationRelativeTo(null);

        mainPanel.add(createWelcomePanel(), WELCOME_PANEL);
        mainPanel.add(createCreateAccountPanel(), CREATE_PANEL);
        mainPanel.add(createLoginPanel(), LOGIN_PANEL);
        mainPanel.add(createDashboardPanel(), DASHBOARD_PANEL);
        mainPanel.add(createAddReportPanel(), ADD_REPORT_PANEL);

        add(mainPanel);
        cardLayout.show(mainPanel, WELCOME_PANEL); // Start at the welcome screen

        setVisible(true);
    }

    private DocumentFilter createLettersOnlyFilter() {
        return new DocumentFilter() {
            @Override
            public void insertString(FilterBypass fb, int offset, String string, AttributeSet attr)
                    throws BadLocationException {
                if (string == null)
                    return;
                StringBuilder sb = new StringBuilder(string.length());
                for (char c : string.toCharArray()) {
                    if (Character.isLetter(c) || Character.isWhitespace(c) || c == '\'' || c == '-') {
                        sb.append(c);
                    }
                }
                super.insertString(fb, offset, sb.toString(), attr);
            }

            @Override
            public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                    throws BadLocationException {
                if (text == null)
                    return;
                StringBuilder sb = new StringBuilder(text.length());
                for (char c : text.toCharArray()) {
                    if (Character.isLetter(c) || Character.isWhitespace(c) || c == '\'' || c == '-') {
                        sb.append(c);
                    }
                }
                super.replace(fb, offset, length, sb.toString(), attrs);
            }
        };
    }

    private DocumentFilter createDateFilter() {
        return new DocumentFilter() {
            @Override
            public void insertString(FilterBypass fb, int offset, String string, AttributeSet attr)
                    throws BadLocationException {
                if (string == null)
                    return;
                StringBuilder sb = new StringBuilder(string.length());
                for (char c : string.toCharArray()) {
                    if (Character.isDigit(c) || c == '-' || c == '/') {
                        sb.append(c);
                    }
                }
                super.insertString(fb, offset, sb.toString(), attr);
            }

            @Override
            public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                    throws BadLocationException {
                if (text == null)
                    return;
                StringBuilder sb = new StringBuilder(text.length());
                for (char c : text.toCharArray()) {
                    if (Character.isDigit(c) || c == '-' || c == '/') {
                        sb.append(c);
                    }
                }
                super.replace(fb, offset, length, sb.toString(), attrs);
            }
        };
    }

    private String formatSequenceId(int sequenceNo) {
        return String.format("%03d", sequenceNo);
    }

    private DefaultTableModel createTableModel(List<Report> reportList) {
        String[] columnNames = { "Display NO.", "Complainant", "Respondent", "Place", "Date", "Time", "Status",
                "Actions",
                "Hidden Case ID" };

        DefaultTableModel model = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == columnNames.length - 2;
            }
        };

        for (int i = 0; i < reportList.size(); i++) {
            Report r = reportList.get(i);
            String displaySequence = formatSequenceId(i + 1);

            model.addRow(new Object[] {
                    displaySequence,
                    r.complainant,
                    r.respondent,
                    r.place,
                    r.date,
                    r.time,
                    r.status,
                    "Edit/Delete",
                    r.caseNo
            });
        }
        return model;
    }

    private JPanel createWelcomePanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(new Color(240, 248, 255));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(15, 10, 15, 10);

        JLabel welcomeLabel = new JLabel("WELCOME TO BLOTTER AND INCIDENT REPORT SYSTEM!");
        welcomeLabel.setFont(new Font("Segoe UI", Font.BOLD, 24));
        welcomeLabel.setForeground(new Color(0, 51, 102));
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        panel.add(welcomeLabel, gbc);

        Dimension buttonSize = new Dimension(220, 50);

        JButton loginButton = new JButton("LOG-IN");
        loginButton.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        loginButton.setBackground(new Color(51, 153, 255));
        loginButton.setForeground(Color.WHITE);
        loginButton.setPreferredSize(buttonSize);
        loginButton.addActionListener(e -> cardLayout.show(mainPanel, LOGIN_PANEL));

        JButton createButton = new JButton("CREATE ACCOUNT");
        createButton.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        createButton.setBackground(new Color(0, 179, 89));
        createButton.setForeground(Color.WHITE);
        createButton.setPreferredSize(buttonSize);
        createButton.addActionListener(e -> cardLayout.show(mainPanel, CREATE_PANEL));

        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.gridwidth = 1;
        panel.add(loginButton, gbc);

        gbc.gridx = 1;
        gbc.gridy = 1;
        panel.add(createButton, gbc);

        return panel;
    }

    private JPanel createCreateAccountPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(50, 50, 50, 50));

        JPanel formPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbcForm = new GridBagConstraints();
        gbcForm.insets = new Insets(8, 8, 8, 8);
        gbcForm.fill = GridBagConstraints.HORIZONTAL;

        JTextField usernameField = new JTextField(20);
        JPasswordField passwordField = new JPasswordField(20);
        JPasswordField confirmPasswordField = new JPasswordField(20);

        gbcForm.gridx = 0;
        gbcForm.gridy = 0;
        formPanel.add(new JLabel("Username:"), gbcForm);
        gbcForm.gridx = 0;
        gbcForm.gridy = 1;
        formPanel.add(new JLabel("Password:"), gbcForm);
        gbcForm.gridx = 0;
        gbcForm.gridy = 2;
        formPanel.add(new JLabel("Confirm Password:"), gbcForm);

        gbcForm.gridx = 1;
        gbcForm.gridy = 0;
        formPanel.add(usernameField, gbcForm);
        gbcForm.gridx = 1;
        gbcForm.gridy = 1;
        formPanel.add(passwordField, gbcForm);
        gbcForm.gridx = 1;
        gbcForm.gridy = 2;
        formPanel.add(confirmPasswordField, gbcForm);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 10));

        JButton backButton = new JButton("BACK");
        backButton.addActionListener(e -> cardLayout.show(mainPanel, WELCOME_PANEL));
        buttonPanel.add(backButton);

        JButton createButton = new JButton("CREATE ACCOUNT");
        createButton.addActionListener(e -> {
            String user = usernameField.getText().trim();
            String pass = new String(passwordField.getPassword());
            String confirmPass = new String(confirmPasswordField.getPassword());

            if (user.isEmpty() || pass.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Username and Password cannot be empty.", "Error",
                        JOptionPane.ERROR_MESSAGE);
            } else if (!pass.equals(confirmPass)) {
                JOptionPane.showMessageDialog(this, "Passwords do not match.", "Error", JOptionPane.ERROR_MESSAGE);
            } else {
                if (createUser(user, pass)) {
                    JOptionPane.showMessageDialog(this, "Account successfully created!", "Success",
                            JOptionPane.INFORMATION_MESSAGE);
                    usernameField.setText("");
                    passwordField.setText("");
                    confirmPasswordField.setText("");
                    cardLayout.show(mainPanel, WELCOME_PANEL);
                } else {
                    JOptionPane.showMessageDialog(this, "Username already exists. Please choose a different one.",
                            "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });
        buttonPanel.add(createButton);

        GridBagConstraints gbcMain = new GridBagConstraints();
        gbcMain.gridx = 0;
        gbcMain.gridy = 0;
        panel.add(formPanel, gbcMain);

        gbcMain.gridy = 1;
        gbcMain.insets = new Insets(20, 0, 0, 0);
        panel.add(buttonPanel, gbcMain);

        return panel;
    }

    private JPanel createLoginPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(50, 50, 50, 50));

        JPanel formPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbcForm = new GridBagConstraints();
        gbcForm.insets = new Insets(8, 8, 8, 8);
        gbcForm.fill = GridBagConstraints.HORIZONTAL;

        JTextField usernameField = new JTextField(20);
        JPasswordField passwordField = new JPasswordField(20);

        gbcForm.gridx = 0;
        gbcForm.gridy = 0;
        formPanel.add(new JLabel("USERNAME:"), gbcForm);
        gbcForm.gridx = 0;
        gbcForm.gridy = 1;
        formPanel.add(new JLabel("PASSWORD:"), gbcForm);

        gbcForm.gridx = 1;
        gbcForm.gridy = 0;
        formPanel.add(usernameField, gbcForm);
        gbcForm.gridx = 1;
        gbcForm.gridy = 1;
        formPanel.add(passwordField, gbcForm);

        JPanel optionsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JCheckBox rememberMeBox = new JCheckBox("Remember me");
        optionsPanel.add(rememberMeBox);
        JButton forgotPassButton = new JButton("Forgot Password?");
        forgotPassButton.addActionListener(
                e -> JOptionPane.showMessageDialog(this, "Please contact system administrator for password reset.",
                        "Forgot Password", JOptionPane.INFORMATION_MESSAGE));
        optionsPanel.add(forgotPassButton);

        gbcForm.gridx = 1;
        gbcForm.gridy = 2;
        gbcForm.fill = GridBagConstraints.HORIZONTAL;
        formPanel.add(optionsPanel, gbcForm);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 10));

        JButton backButton = new JButton("BACK");
        backButton.addActionListener(e -> cardLayout.show(mainPanel, WELCOME_PANEL));
        buttonPanel.add(backButton);

        JButton loginButton = new JButton("LOG-IN");
        loginButton.addActionListener(e -> {
            String user = usernameField.getText().trim();
            String pass = new String(passwordField.getPassword());

            User foundUser = validateUser(user, pass); // Call integrated DB method

            if (foundUser != null) {
                loggedInUser = foundUser;
                JOptionPane.showMessageDialog(this, "Log-in successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                usernameField.setText("");
                passwordField.setText("");
                cardLayout.show(mainPanel, DASHBOARD_PANEL);
            } else {
                JOptionPane.showMessageDialog(this, "Invalid Username or Password.", "Login Failed",
                        JOptionPane.ERROR_MESSAGE);
            }
        });
        buttonPanel.add(loginButton);

        GridBagConstraints gbcMain = new GridBagConstraints();
        gbcMain.gridx = 0;
        gbcMain.gridy = 0;
        panel.add(formPanel, gbcMain);

        gbcMain.gridy = 1;
        gbcMain.insets = new Insets(20, 0, 0, 0);
        panel.add(buttonPanel, gbcMain);

        return panel;
    }

    private JPanel createDashboardPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(new Color(240, 255, 240));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(15, 15, 15, 15);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel title = new JLabel("DASHBOARD", SwingConstants.CENTER);
        title.setFont(new Font("Segoe UI", Font.BOLD, 30));
        title.setForeground(new Color(0, 102, 51));
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        panel.add(title, gbc);

        gbc.gridwidth = 1;

        Dimension buttonSize = new Dimension(220, 60);

        JButton addReportButton = new JButton("ADD REPORT");
        addReportButton.setPreferredSize(buttonSize);
        addReportButton.addActionListener(e -> cardLayout.show(mainPanel, ADD_REPORT_PANEL));
        gbc.gridx = 0;
        gbc.gridy = 1;
        panel.add(addReportButton, gbc);

        JButton viewReportsButton = new JButton("VIEW REPORTS");
        viewReportsButton.setPreferredSize(buttonSize);
        viewReportsButton.addActionListener(e -> {

            mainPanel.add(createViewReportsPanel(), VIEW_REPORTS_PANEL);
            cardLayout.show(mainPanel, VIEW_REPORTS_PANEL);
        });
        gbc.gridx = 1;
        gbc.gridy = 1;
        panel.add(viewReportsButton, gbc);

        JButton printReportsButton = new JButton("PRINT REPORTS");
        printReportsButton.setPreferredSize(buttonSize);
        printReportsButton.addActionListener(e -> {

            mainPanel.add(createPrintReportsSelectionPanel(), PRINT_REPORTS_PANEL);
            cardLayout.show(mainPanel, PRINT_REPORTS_PANEL);
        });
        gbc.gridx = 0;
        gbc.gridy = 2;
        panel.add(printReportsButton, gbc);

        JButton logoutButton = new JButton("LOG-OUT");
        logoutButton.setPreferredSize(buttonSize);
        logoutButton.setBackground(new Color(204, 0, 0));
        logoutButton.setForeground(Color.WHITE);
        logoutButton.addActionListener(e -> {
            loggedInUser = null;
            JOptionPane.showMessageDialog(this, "Logged out successfully.", "Logout", JOptionPane.INFORMATION_MESSAGE);
            cardLayout.show(mainPanel, WELCOME_PANEL);
        });
        gbc.gridx = 1;
        gbc.gridy = 2;
        panel.add(logoutButton, gbc);

        return panel;
    }

    private JPanel createAddReportPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Add New Report"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField complainantField = new JTextField(20);
        JTextField respondentField = new JTextField(20);
        JTextField placeField = new JTextField(20);
        JTextField typeField = new JTextField(20);
        JTextField dateField = new JTextField(20);
        JTextField timeField = new JTextField(20);
        String[] statusOptions = { "On-going", "Solved" };
        JComboBox<String> statusComboBox = new JComboBox<>(statusOptions);

        DocumentFilter lettersFilter = createLettersOnlyFilter();
        DocumentFilter dateFilter = createDateFilter();

        ((AbstractDocument) complainantField.getDocument()).setDocumentFilter(lettersFilter);
        ((AbstractDocument) respondentField.getDocument()).setDocumentFilter(lettersFilter);
        ((AbstractDocument) typeField.getDocument()).setDocumentFilter(lettersFilter);
        ((AbstractDocument) dateField.getDocument()).setDocumentFilter(dateFilter);

        String[] labels = { "Complainant:", "Respondent:", "Place:", "Type of Incident:", "Date (YYYY-MM-DD):",
                "Time (HH:MM):", "Status:" };
        JComponent[] fields = { complainantField, respondentField, placeField, typeField, dateField, timeField,
                statusComboBox };

        for (int i = 0; i < labels.length; i++) {
            gbc.gridx = 0;
            gbc.gridy = i;
            panel.add(new JLabel(labels[i]), gbc);
            gbc.gridx = 1;
            gbc.gridy = i;
            panel.add(fields[i], gbc);
        }

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 10));

        JButton backButton = new JButton("BACK");
        backButton.addActionListener(e -> cardLayout.show(mainPanel, DASHBOARD_PANEL));
        buttonPanel.add(backButton);

        JButton saveButton = new JButton("SAVE");
        saveButton.addActionListener(e -> {
            String complainant = complainantField.getText().trim();
            String respondent = respondentField.getText().trim();

            if (complainant.isEmpty() || respondent.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Complainant and Respondent fields are required.", "Error",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }

            Report newReport = new Report(
                    complainant,
                    respondent,
                    placeField.getText(),
                    typeField.getText(),
                    dateField.getText(),
                    timeField.getText(),
                    (String) statusComboBox.getSelectedItem());

            if (addReport(newReport)) {
                JOptionPane.showMessageDialog(this, "Report Successfully Recorded!",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE);

                complainantField.setText("");
                respondentField.setText("");
                placeField.setText("");
                typeField.setText("");
                dateField.setText("");
                timeField.setText("");
                statusComboBox.setSelectedIndex(0);

                cardLayout.show(mainPanel, DASHBOARD_PANEL);
            } else {
                JOptionPane.showMessageDialog(this, "Failed to save report to the database.", "Database Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        });
        buttonPanel.add(saveButton);

        gbc.gridx = 0;
        gbc.gridy = labels.length;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(20, 0, 0, 0);
        panel.add(buttonPanel, gbc);

        return panel;
    }

    private JPanel createViewReportsPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder("View All Reports"));

        List<Report> reports = getAllReports();
        DefaultTableModel tableModel = createTableModel(reports);
        JTable table = new JTable(tableModel);

        String[] columnNames = { "Display NO.", "Complainant", "Respondent", "Place", "Date", "Time", "Status",
                "Actions",
                "Hidden Case ID" };

        table.getColumnModel().getColumn(columnNames.length - 1).setMinWidth(0);
        table.getColumnModel().getColumn(columnNames.length - 1).setMaxWidth(0);
        table.getColumnModel().getColumn(columnNames.length - 1).setWidth(0);

        table.getColumnModel().getColumn(columnNames.length - 2).setCellRenderer((t, value, isSelected, hasFocus, row,
                column) -> new JLabel("<html><a href=''>Edit/Delete</a></html>", SwingConstants.CENTER));

        table.getColumnModel().getColumn(columnNames.length - 2).setCellEditor(new DefaultCellEditor(new JCheckBox()) {
            @Override
            public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row,
                    int column) {

                int originalCaseID = (Integer) table.getValueAt(row, 8);
                String displayedCaseNo = (String) table.getValueAt(row, 0);

                Report reportToModify = reports.stream()
                        .filter(r -> r.caseNo == originalCaseID)
                        .findFirst().orElse(null);

                if (reportToModify == null)
                    return super.getTableCellEditorComponent(table, value, isSelected, row, column);

                int choice = JOptionPane.showOptionDialog(
                        ReportSystemGUI.this,
                        "Modify Report Case NO. " + displayedCaseNo + ":",
                        "Edit/Delete Report",
                        JOptionPane.YES_NO_CANCEL_OPTION,
                        JOptionPane.QUESTION_MESSAGE,
                        null,
                        new Object[] { "Edit", "Delete", "Cancel" },
                        "Cancel");

                if (choice == 0) {
                    showEditReportDialog(reportToModify);

                } else if (choice == 1) {
                    int confirm = JOptionPane.showConfirmDialog(ReportSystemGUI.this,
                            "Are you sure you want to delete Case NO. " + displayedCaseNo
                                    + "? This action cannot be undone.",
                            "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                    if (confirm == JOptionPane.YES_OPTION) {
                        if (deleteReport(originalCaseID)) {
                            JOptionPane.showMessageDialog(ReportSystemGUI.this,
                                    "Report deleted successfully!", "Deletion Success",
                                    JOptionPane.INFORMATION_MESSAGE);

                            mainPanel.add(createViewReportsPanel(), VIEW_REPORTS_PANEL);
                            cardLayout.show(mainPanel, VIEW_REPORTS_PANEL);
                        } else {
                            JOptionPane.showMessageDialog(ReportSystemGUI.this,
                                    "Failed to delete report from the database.", "Database Error",
                                    JOptionPane.ERROR_MESSAGE);
                        }
                    }
                }
                return super.getTableCellEditorComponent(table, value, isSelected, row, column);
            }
        });

        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JTextField searchField = new JTextField(30);
        JButton searchButton = new JButton("Search");
        JButton showAllButton = new JButton("Show All");

        ActionListener filterAction = e -> {
            String query = searchField.getText().toLowerCase();
            List<Report> filteredReports;

            List<Report> allReports = getAllReports();

            if (query.trim().isEmpty()) {
                filteredReports = allReports;
            } else {
                filteredReports = allReports.stream()
                        .filter(r -> r.complainant.toLowerCase().contains(query) ||
                                r.respondent.toLowerCase().contains(query) ||
                                r.place.toLowerCase().contains(query) ||
                                r.status.toLowerCase().contains(query))
                        .collect(Collectors.toList());
            }

            reports.clear();
            reports.addAll(filteredReports);

            DefaultTableModel newModel = createTableModel(filteredReports);
            table.setModel(newModel);

            table.getColumnModel().getColumn(columnNames.length - 1).setMinWidth(0);
            table.getColumnModel().getColumn(columnNames.length - 1).setMaxWidth(0);
            table.getColumnModel().getColumn(columnNames.length - 1).setWidth(0);

            table.getColumnModel().getColumn(columnNames.length - 2).setCellRenderer((t, value, isSelected, hasFocus,
                    row, column) -> new JLabel("<html><a href=''>Edit/Delete</a></html>", SwingConstants.CENTER));
            table.getColumnModel().getColumn(columnNames.length - 2)
                    .setCellEditor(new DefaultCellEditor(new JCheckBox()) {
                    });
        };

        searchButton.addActionListener(filterAction);
        showAllButton.addActionListener(e -> {
            searchField.setText("");
            filterAction.actionPerformed(null); // Triggers a reload of all reports
        });

        searchPanel.add(new JLabel("Search (Name, Place, Status):"));
        searchPanel.add(searchField);
        searchPanel.add(searchButton);
        searchPanel.add(showAllButton);

        panel.add(searchPanel, BorderLayout.NORTH);

        JScrollPane scrollPane = new JScrollPane(table);
        panel.add(scrollPane, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 10));
        JButton backButton = new JButton("BACK");
        backButton.addActionListener(e -> cardLayout.show(mainPanel, DASHBOARD_PANEL));
        buttonPanel.add(backButton);

        panel.add(buttonPanel, BorderLayout.SOUTH);
        return panel;
    }

    private void showEditReportDialog(Report report) {
        JDialog editDialog = new JDialog(this, "Edit Report - Case ID " + report.caseNo, true);
        editDialog.setLayout(new GridBagLayout());
        editDialog.setSize(400, 450);
        editDialog.setLocationRelativeTo(this);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField complainantField = new JTextField(report.complainant, 20);
        JTextField respondentField = new JTextField(report.respondent, 20);
        JTextField placeField = new JTextField(report.place, 20);
        JTextField typeField = new JTextField(report.type, 20);
        JTextField dateField = new JTextField(report.date, 20);
        JTextField timeField = new JTextField(report.time, 20);
        String[] statusOptions = { "On-going", "Solved" };
        JComboBox<String> statusComboBox = new JComboBox<>(statusOptions);
        statusComboBox.setSelectedItem(report.status);

        DocumentFilter lettersFilter = createLettersOnlyFilter();
        DocumentFilter dateFilter = createDateFilter();

        ((AbstractDocument) complainantField.getDocument()).setDocumentFilter(lettersFilter);
        ((AbstractDocument) respondentField.getDocument()).setDocumentFilter(lettersFilter);
        ((AbstractDocument) typeField.getDocument()).setDocumentFilter(lettersFilter);
        ((AbstractDocument) dateField.getDocument()).setDocumentFilter(dateFilter);

        String[] labels = { "Complainant:", "Respondent:", "Place:", "Type of Incident:", "Date:", "Time:", "Status:" };
        JComponent[] fields = { complainantField, respondentField, placeField, typeField, dateField, timeField,
                statusComboBox };

        for (int i = 0; i < labels.length; i++) {
            gbc.gridx = 0;
            gbc.gridy = i;
            editDialog.add(new JLabel(labels[i]), gbc);
            gbc.gridx = 1;
            gbc.gridy = i;
            editDialog.add(fields[i], gbc);
        }

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 10));

        JButton cancelButton = new JButton("CANCEL");
        cancelButton.addActionListener(e -> editDialog.dispose());
        buttonPanel.add(cancelButton);

        JButton saveButton = new JButton("SAVE");
        saveButton.addActionListener(e -> {

            report.complainant = complainantField.getText().trim();
            report.respondent = respondentField.getText().trim();
            report.place = placeField.getText();
            report.type = typeField.getText();
            report.date = dateField.getText();
            report.time = timeField.getText();
            report.status = (String) statusComboBox.getSelectedItem();

            if (report.complainant.isEmpty() || report.respondent.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Complainant and Respondent fields are required.", "Error",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }

            if (updateReport(report)) {
                JOptionPane.showMessageDialog(this, "Report updated successfully in the database!", "Update Success",
                        JOptionPane.INFORMATION_MESSAGE);
                editDialog.dispose();

                mainPanel.add(createViewReportsPanel(), VIEW_REPORTS_PANEL);
                cardLayout.show(mainPanel, VIEW_REPORTS_PANEL);
            } else {
                JOptionPane.showMessageDialog(this, "Failed to update report in the database.", "Database Error",
                        JOptionPane.ERROR_MESSAGE);
            }

        });
        buttonPanel.add(saveButton);

        gbc.gridx = 0;
        gbc.gridy = labels.length;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(20, 0, 0, 0);
        editDialog.add(buttonPanel, gbc);

        editDialog.setVisible(true);
    }

    private JPanel createPrintReportsSelectionPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Select Report to Print"));

        JPanel centerPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.CENTER;

        List<Report> reports = getAllReports();

        if (reports.isEmpty()) {
            centerPanel.add(new JLabel("No reports available to print."), gbc);
        } else {
            JComboBox<String> reportChooser = new JComboBox<>();
            for (int i = 0; i < reports.size(); i++) {
                Report r = reports.get(i);
                reportChooser
                        .addItem("Case NO. " + formatSequenceId(i + 1) + " - " + r.complainant + " vs " + r.respondent);
            }

            gbc.gridx = 0;
            gbc.gridy = 0;
            gbc.weightx = 0;
            centerPanel.add(new JLabel("Choose Report:"), gbc);
            gbc.gridx = 1;
            gbc.gridy = 0;
            gbc.weightx = 1.0;
            centerPanel.add(reportChooser, gbc);

            JButton viewDetailsButton = new JButton("View Report Details");
            viewDetailsButton.addActionListener(e -> {
                int selectedIndex = reportChooser.getSelectedIndex();
                if (selectedIndex != -1) {
                    Report selectedReport = reports.get(selectedIndex);
                    mainPanel.add(createReportDisplayPanel(selectedReport, selectedIndex + 1), "ReportDetails");
                    cardLayout.show(mainPanel, "ReportDetails");
                }
            });

            gbc.gridx = 2;
            gbc.gridy = 0;
            gbc.weightx = 0;
            centerPanel.add(viewDetailsButton, gbc);
        }

        panel.add(centerPanel, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 10));
        JButton backButton = new JButton("BACK");
        backButton.addActionListener(e -> cardLayout.show(mainPanel, DASHBOARD_PANEL));
        buttonPanel.add(backButton);

        panel.add(buttonPanel, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel createReportDisplayPanel(Report report, int displaySequence) {
        JPanel panel = new JPanel(new BorderLayout());
        String formattedDisplayNo = formatSequenceId(displaySequence);
        panel.setBorder(BorderFactory.createTitledBorder("Report Details - Display NO. " + formattedDisplayNo));

        JPanel detailsPanel = new JPanel(new GridBagLayout());
        detailsPanel.setBorder(BorderFactory.createEmptyBorder(20, 50, 20, 50));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 20);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        String[] labels = { "Case NO. (Display):", "Actual Case ID (DB):", "Complainant:", "Respondent:", "Place:",
                "Incident Type:", "Date:", "Time:",
                "Status:" };
        String[] values = {
                formattedDisplayNo,
                String.valueOf(report.caseNo),
                report.complainant,
                report.respondent,
                report.place,
                report.type,
                report.date,
                report.time,
                report.status
        };

        for (int i = 0; i < labels.length; i++) {
            gbc.gridx = 0;
            gbc.gridy = i;
            gbc.weightx = 0.3;
            detailsPanel.add(new JLabel("<html><b>" + labels[i] + "</b></html>"), gbc);

            gbc.gridx = 1;
            gbc.gridy = i;
            gbc.weightx = 0.7;
            detailsPanel.add(new JLabel(values[i]), gbc);
        }

        JPanel centerWrapper = new JPanel(new GridBagLayout());
        centerWrapper.add(detailsPanel);
        panel.add(centerWrapper, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 10));

        JButton backButton = new JButton("BACK");
        backButton.addActionListener(e -> cardLayout.show(mainPanel, PRINT_REPORTS_PANEL));
        buttonPanel.add(backButton);

        JButton printButton = new JButton("PRINT REPORT");
        printButton.addActionListener(e -> {
            JOptionPane.showMessageDialog(this,
                    "Report print successfully! (Printing simulation for Display NO. " + formattedDisplayNo + ")",
                    "Print Success", JOptionPane.INFORMATION_MESSAGE);
        });
        buttonPanel.add(printButton);

        panel.add(buttonPanel, BorderLayout.SOUTH);

        return panel;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(ReportSystemGUI::new);
    }
}