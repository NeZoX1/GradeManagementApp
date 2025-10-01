import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

public class GradeManagementApp {
    private static final String URL = "jdbc:postgresql://127.0.0.1:5432/grade_management";
    private static String username;
    private static String password;
    private static Connection connection;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(GradeManagementApp::createLoginUI);
    }

    private static void createLoginUI() {
        JFrame frame = new JFrame("Login");
        frame.setSize(300, 150);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new GridLayout(3, 2));

        JLabel userLabel = new JLabel("Username:");
        JTextField userField = new JTextField();
        JLabel passLabel = new JLabel("Password:");
        JPasswordField passField = new JPasswordField();
        JButton loginButton = new JButton("Login");

        loginButton.addActionListener(e -> {
            username = userField.getText();
            password = new String(passField.getPassword());
            if (connectToDatabase()) {
                frame.dispose();
                createMainUI();
            } else {
                JOptionPane.showMessageDialog(frame, "Login failed!", "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        frame.add(userLabel);
        frame.add(userField);
        frame.add(passLabel);
        frame.add(passField);
        frame.add(loginButton);

        frame.setVisible(true);
    }

    private static boolean connectToDatabase() {
        try {
            connection = DriverManager.getConnection(URL, username, password);
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }


    private static void createMainUI() {
        JFrame frame = new JFrame("Grade Management");
        frame.setSize(600, 400);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JButton createDBButton = new JButton("Create Database");
        createDBButton.addActionListener(e -> createDatabase());

        JButton deleteDBButton = new JButton("Delete Database");
        deleteDBButton.addActionListener(e -> deleteDatabase());

        JButton createTableButton = new JButton("Create Table");
        createTableButton.addActionListener(e -> createTable());

        JButton deleteTableButton = new JButton("Delete Table");
        deleteTableButton.addActionListener(e -> deleteTable());

        JButton clearTableButton = new JButton("Clear Table");
        clearTableButton.addActionListener(e -> clearTable());

        JButton viewButton = new JButton("View Grades");
        viewButton.addActionListener(e -> fetchGrades());

        JButton insertButton = new JButton("Insert Grade");
        insertButton.addActionListener(e -> insertGrade());

        JButton updateButton = new JButton("Update Grade");
        updateButton.addActionListener(e -> updateGrade());

        JButton deleteButton = new JButton("Delete Grade");
        deleteButton.addActionListener(e -> deleteGrade());

        JButton createUserButton = new JButton("Create User");
        createUserButton.addActionListener(e -> createUser());

        JButton viewTableButton = new JButton("View Table");
        viewTableButton.addActionListener(e -> openGradesTable());

        tableSelector = new JComboBox<>();
        refreshTableList();

        tableSelector.addActionListener(e -> selectedTable = (String) tableSelector.getSelectedItem());


        frame.setLayout(new FlowLayout());
        frame.add(createDBButton);
        frame.add(deleteDBButton);
        frame.add(clearTableButton);
        frame.add(viewButton);
        frame.add(insertButton);
        frame.add(updateButton);
        frame.add(deleteButton);
        frame.add(createUserButton);
        frame.add(viewTableButton);
        JPanel panel = new JPanel();
        panel.add(new JLabel("Select Table:"));
        panel.add(tableSelector);
        panel.add(createTableButton);
        panel.add(new JLabel("Select Table:"));
        panel.add(tableSelector);
        panel.add(deleteTableButton);
        frame.add(panel, BorderLayout.NORTH);
        frame.add(panel, BorderLayout.NORTH);
        frame.setVisible(true);
    }

    private static JComboBox<String> tableSelector;
    private static String selectedTable = "grades"; 


    private static void createDatabase() {

    }

    private static void deleteDatabase() {

    }

    private static void openGradesTable() {
        JFrame tableFrame = new JFrame("Grades Table");
        tableFrame.setSize(600, 400);

        JTable table = new JTable();
        DefaultTableModel model = new DefaultTableModel();
        table.setModel(model);

        JScrollPane scrollPane = new JScrollPane(table);
        tableFrame.add(scrollPane, BorderLayout.CENTER);

        loadTableData(model);

        tableFrame.setVisible(true);
    }

    private static void loadTableData(DefaultTableModel model) {
        if (selectedTable == null || selectedTable.trim().isEmpty()) {
            JOptionPane.showMessageDialog(null, "No table selected!", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String query = "SELECT * FROM fetch_list(?)"; 

        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setString(1, selectedTable); 

            try (ResultSet rs = stmt.executeQuery()) {
                ResultSetMetaData metaData = rs.getMetaData();
                int columnCount = metaData.getColumnCount();

                model.setColumnCount(0);
                model.setRowCount(0);

                for (int i = 1; i <= columnCount; i++) {
                    model.addColumn(metaData.getColumnName(i));
                }

                while (rs.next()) {
                    Object[] rowData = new Object[columnCount];
                    for (int i = 1; i <= columnCount; i++) {
                        rowData[i - 1] = rs.getObject(i);
                    }
                    model.addRow(rowData);
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(null, "Error loading data: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static void createTable() {
        String tableName = JOptionPane.showInputDialog(null, "Enter table name:", "Create Table", JOptionPane.QUESTION_MESSAGE);
        if (tableName == null || tableName.trim().isEmpty()) {
            return;
        }

        try (PreparedStatement stmt = connection.prepareStatement("CALL create_table(?)")) {
            stmt.setString(1, tableName);
            stmt.execute();
            JOptionPane.showMessageDialog(null, "Table '" + tableName + "' created successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
            refreshTableList();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(null, "Error creating table: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static void deleteTable() {
        String tableName = (String) tableSelector.getSelectedItem();
        if (tableName == null || tableName.trim().isEmpty()) {
            JOptionPane.showMessageDialog(null, "No table selected!", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(null, "Are you sure you want to delete table '" + tableName + "'?",
                "Confirm Deletion", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        try (PreparedStatement stmt = connection.prepareStatement("CALL drop_table(?)")) {
            stmt.setString(1, tableName);
            stmt.execute();
            JOptionPane.showMessageDialog(null, "Table '" + tableName + "' deleted successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
            refreshTableList(); 
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(null, "Error deleting table: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }


    private static void refreshTableList() {
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT tablename FROM pg_tables WHERE schemaname = 'public'")) {

            tableSelector.removeAllItems();
            while (rs.next()) {
                tableSelector.addItem(rs.getString("tablename"));
            }
            tableSelector.setSelectedItem(selectedTable);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(null, "Error fetching table list: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }



    private static void createUser() {
        JTextField usernameField = new JTextField();
        JPasswordField passwordField = new JPasswordField();
        String[] roles = {"admin", "guest"};
        JComboBox<String> roleBox = new JComboBox<>(roles);

        Object[] message = {
                "Username:", usernameField,
                "Password:", passwordField,
                "Role:", roleBox
        };

        int option = JOptionPane.showConfirmDialog(null, message, "Create New User", JOptionPane.OK_CANCEL_OPTION);
        if (option != JOptionPane.OK_OPTION) {
            return;
        }

        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        String role = (String) roleBox.getSelectedItem();

        if (username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(null, "Username and password cannot be empty!", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        try (PreparedStatement stmt = connection.prepareStatement("CALL create_user(?, ?, ?)")) {
            stmt.setString(1, username);
            stmt.setString(2, password);
            stmt.setString(3, role);
            stmt.execute();
            JOptionPane.showMessageDialog(null, "User created successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException e) {
            if (e.getSQLState().equals("42501")) {
                JOptionPane.showMessageDialog(null, "Access denied! Only an admin can create users.", "Error", JOptionPane.ERROR_MESSAGE);
            } else {
                e.printStackTrace();
                JOptionPane.showMessageDialog(null, "Database error: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private static void clearTable() {
        if (selectedTable == null || selectedTable.trim().isEmpty()) {
            JOptionPane.showMessageDialog(null, "No table selected!", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(
                null,
                "Are you sure you want to clear all records from " + selectedTable + "?",
                "Confirm Table Clear",
                JOptionPane.YES_NO_OPTION
        );

        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        String query = "CALL clear_grades(?)"; 

        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setString(1, selectedTable); 
            stmt.execute();
            JOptionPane.showMessageDialog(null, "All records in " + selectedTable + " have been cleared!", "Success", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException e) {
            if ("42501".equals(e.getSQLState())) { 
                JOptionPane.showMessageDialog(null, "Access denied! You don't have permission to clear this table.", "Error", JOptionPane.ERROR_MESSAGE);
            } else {
                e.printStackTrace();
                JOptionPane.showMessageDialog(null, "Database error: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private static void fetchGrades() {
        String searchValue = JOptionPane.showInputDialog(null, "Enter student name:", "Search Grades", JOptionPane.QUESTION_MESSAGE);
        if (searchValue == null || searchValue.trim().isEmpty()) {
            return;
        }

        if (selectedTable == null || selectedTable.trim().isEmpty()) {
            JOptionPane.showMessageDialog(null, "No table selected.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String query = "{ call fetch_grades(?, ?) }";

        try (CallableStatement stmt = connection.prepareCall(query)) {
            stmt.setString(1, selectedTable);
            stmt.setString(2, searchValue);
            ResultSet rs = stmt.executeQuery();

            StringBuilder result = new StringBuilder("Grades:\n");
            while (rs.next()) {
                result.append("ID: ").append(rs.getInt("id"))
                        .append(", Student: ").append(rs.getString("student_name"))
                        .append(", Subject: ").append(rs.getString("subject"))
                        .append(", Grade: ").append(rs.getInt("grade"))
                        .append(", Comments: ").append(rs.getString("comments"))
                        .append("\n");
            }

            if (result.toString().equals("Grades:\n")) {
                JOptionPane.showMessageDialog(null, "No records found.", "Results", JOptionPane.INFORMATION_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(null, result.toString(), "Results", JOptionPane.INFORMATION_MESSAGE);
            }

        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, "Database error: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }



    private static void insertGrade() {
        if (selectedTable == null || selectedTable.trim().isEmpty()) {
            JOptionPane.showMessageDialog(null, "No table selected.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        JTextField studentField = new JTextField();
        JTextField subjectField = new JTextField();
        JTextField gradeField = new JTextField();
        JTextField commentsField = new JTextField();

        Object[] message = {
                "Student Name:", studentField,
                "Subject:", subjectField,
                "Grade:", gradeField,
                "Comments:", commentsField
        };

        int option = JOptionPane.showConfirmDialog(null, message, "Insert Grade", JOptionPane.OK_CANCEL_OPTION);
        if (option != JOptionPane.OK_OPTION) {
            return;
        }

        String query = "CALL insert_grade(?, ?, ?, ?, ?)"; 

        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setString(1, selectedTable);
            stmt.setString(2, studentField.getText());
            stmt.setString(3, subjectField.getText());
            stmt.setInt(4, Integer.parseInt(gradeField.getText()));
            stmt.setString(5, commentsField.getText());

            stmt.execute();
            JOptionPane.showMessageDialog(null, "Grade inserted successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);

        } catch (SQLException e) {
            if ("42501".equals(e.getSQLState())) {
                JOptionPane.showMessageDialog(null, "Access denied! You don't have permission to insert grades.", "Error", JOptionPane.ERROR_MESSAGE);
            } else {
                e.printStackTrace();
                JOptionPane.showMessageDialog(null, "Database error: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(null, "Invalid grade format!", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }




    private static void updateGrade() {
        if (selectedTable == null || selectedTable.trim().isEmpty()) {
            JOptionPane.showMessageDialog(null, "No table selected!", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        JTextField idField = new JTextField();
        JTextField gradeField = new JTextField();
        JTextField commentsField = new JTextField();

        Object[] message = {
                "Grade ID:", idField,
                "New Grade:", gradeField,
                "New Comments:", commentsField
        };

        int option = JOptionPane.showConfirmDialog(null, message, "Update Grade", JOptionPane.OK_CANCEL_OPTION);
        if (option != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            int id = Integer.parseInt(idField.getText().trim());
            int grade = Integer.parseInt(gradeField.getText().trim());
            String comments = commentsField.getText().trim();

            String query = "CALL update_grade(?, ?, ?, ?)"; 

            try (PreparedStatement stmt = connection.prepareStatement(query)) {
                stmt.setString(1, selectedTable);
                stmt.setInt(2, id);
                stmt.setInt(3, grade);
                stmt.setString(4, comments);
                stmt.execute();
                JOptionPane.showMessageDialog(null, "Grade updated successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(null, "Invalid input! Please enter numeric values for ID and Grade.", "Error", JOptionPane.ERROR_MESSAGE);
        } catch (SQLException e) {
            if ("42501".equals(e.getSQLState())) { 
                JOptionPane.showMessageDialog(null, "Access denied! Only an admin can update grades.", "Error", JOptionPane.ERROR_MESSAGE);
            } else {
                e.printStackTrace();
                JOptionPane.showMessageDialog(null, "Database error: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private static void deleteGrade() {
        JTextField studentField = new JTextField();

        Object[] message = {
                "Student Name:", studentField
        };

        int option = JOptionPane.showConfirmDialog(null, message, "Delete Grade", JOptionPane.OK_CANCEL_OPTION);
        if (option != JOptionPane.OK_OPTION) {
            return;
        }

        String query = "CALL delete_grade(?, ?)"; 

        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setString(1, selectedTable); 
            stmt.setString(2, studentField.getText().trim()); 
            stmt.execute();
            JOptionPane.showMessageDialog(null, "Grade deleted successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException e) {
            if ("42501".equals(e.getSQLState())) { 
                JOptionPane.showMessageDialog(null, "Access denied! You don't have permission to delete grades.", "Error", JOptionPane.ERROR_MESSAGE);
            } else {
                e.printStackTrace();
                JOptionPane.showMessageDialog(null, "Database error: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}