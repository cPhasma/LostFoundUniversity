/*
 * Современное клиентское приложение для учёта найденных вещей в университете.
 * Приложение работает с PostgreSQL и SQL Server через JDBC.
 *
 * Возможности:
 * - просмотр найденных вещей и обращений;
 * - поиск вещей;
 * - добавление и редактирование найденных вещей;
 * - добавление и редактирование обращений;
 * - двойной клик по строке открывает окно редактирования;
 * - выбор категорий, мест и сотрудников из списков;
 * - добавление новых категорий и мест;
 * - удобный ввод даты: 4 мая, 04.05.2026, 2026-05-04;
 * - проверки ввода, чтобы приложение не ломалось от некорректных данных;
 * - бизнес-правило: по одной вещи может быть только одно APPROVED-обращение.
 */
package ru.lostfound;

import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.InputStream;
import java.sql.*;
import java.time.LocalDate;
import java.time.Year;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Properties;

public class MainApp extends JFrame {

    private static final int MAX_NAME = 120;
    private static final int MAX_DESCRIPTION = 500;
    private static final int MAX_FULL_NAME = 100;
    private static final int MAX_GROUP = 30;
    private static final int MAX_CONTACT = 100;
    private static final int MAX_BUILDING = 80;
    private static final int MAX_ROOM = 30;
    private static final int MAX_PLACE_DESCRIPTION = 200;
    private static final int MAX_CATEGORY = 80;

    private final JTable itemsTable = new JTable();
    private final JTable claimsTable = new JTable();

    private final JTextField searchField = new JTextField(25);
    private final JLabel connectionLabel = new JLabel("БД: не подключено");

    private Connection connection;

    public MainApp() {
        super("Учёт найденных вещей в университете");

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1250, 780);
        setLocationRelativeTo(null);

        buildInterface();
        tryConnect();
        loadAllData();
    }

    private void buildInterface() {
        setLayout(new BorderLayout());

        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBorder(new EmptyBorder(10, 12, 10, 12));

        JLabel titleLabel = new JLabel("Система учёта найденных вещей");
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 22));

        JPanel leftTop = new JPanel(new BorderLayout(0, 6));
        leftTop.setOpaque(false);
        leftTop.add(titleLabel, BorderLayout.NORTH);
        leftTop.add(connectionLabel, BorderLayout.SOUTH);

        JPanel rightTop = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightTop.setOpaque(false);

        JButton reconnectButton = new JButton("Переподключиться");
        reconnectButton.addActionListener(e -> {
            tryConnect();
            loadAllData();
        });

        JButton addItemButton = new JButton("Добавить найденную вещь");
        addItemButton.addActionListener(e -> openAddItemDialog());

        JButton addClaimButton = new JButton("Добавить обращение");
        addClaimButton.addActionListener(e -> openAddClaimDialog());

        rightTop.add(addItemButton);
        rightTop.add(addClaimButton);
        rightTop.add(reconnectButton);

        topPanel.add(leftTop, BorderLayout.WEST);
        topPanel.add(rightTop, BorderLayout.EAST);

        add(topPanel, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Найденные вещи", buildItemsPanel());
        tabs.addTab("Обращения", buildClaimsPanel());
        tabs.addTab("Справочники", buildReferencePanel());

        add(tabs, BorderLayout.CENTER);
    }

    private JPanel buildItemsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(10, 12, 12, 12));

        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));

        JButton searchButton = new JButton("Найти");
        JButton resetButton = new JButton("Показать всё");
        JButton refreshButton = new JButton("Обновить");
        JButton addItemButton = new JButton("Добавить вещь");
        JButton editItemButton = new JButton("Редактировать выбранную");

        searchButton.addActionListener(e -> searchItems());
        resetButton.addActionListener(e -> loadItems());
        refreshButton.addActionListener(e -> loadAllData());
        addItemButton.addActionListener(e -> openAddItemDialog());
        editItemButton.addActionListener(e -> openEditSelectedItemDialog());

        searchPanel.add(new JLabel("Поиск:"));
        searchPanel.add(searchField);
        searchPanel.add(searchButton);
        searchPanel.add(resetButton);
        searchPanel.add(refreshButton);
        searchPanel.add(addItemButton);
        searchPanel.add(editItemButton);

        panel.add(searchPanel, BorderLayout.NORTH);

        configureTable(itemsTable);

        itemsTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (event.getClickCount() == 2 && itemsTable.getSelectedRow() >= 0) {
                    openEditSelectedItemDialog();
                }
            }
        });

        panel.add(new JScrollPane(itemsTable), BorderLayout.CENTER);

        return panel;
    }

    private JPanel buildClaimsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(10, 12, 12, 12));

        JPanel controlsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));

        JButton refreshButton = new JButton("Обновить обращения");
        JButton addClaimButton = new JButton("Добавить обращение");
        JButton editClaimButton = new JButton("Редактировать выбранное");
        JButton approveButton = new JButton("Одобрить выбранное обращение");

        refreshButton.addActionListener(e -> loadClaims());
        addClaimButton.addActionListener(e -> openAddClaimDialog());
        editClaimButton.addActionListener(e -> openEditSelectedClaimDialog());
        approveButton.addActionListener(e -> approveSelectedClaim());

        controlsPanel.add(refreshButton);
        controlsPanel.add(addClaimButton);
        controlsPanel.add(editClaimButton);
        controlsPanel.add(approveButton);

        panel.add(controlsPanel, BorderLayout.NORTH);

        configureTable(claimsTable);

        claimsTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (event.getClickCount() == 2 && claimsTable.getSelectedRow() >= 0) {
                    openEditSelectedClaimDialog();
                }
            }
        });

        panel.add(new JScrollPane(claimsTable), BorderLayout.CENTER);

        return panel;
    }

    private JPanel buildReferencePanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(new EmptyBorder(10, 12, 12, 12));

        JTextArea textArea = new JTextArea();
        textArea.setEditable(false);
        textArea.setFont(new Font("SansSerif", Font.PLAIN, 14));
        textArea.setLineWrap(true);
        textArea.setWrapStyleWord(true);

        textArea.setText("""
                Справочная информация по проекту

                Основные таблицы:
                - employees
                - locations
                - categories
                - found_items
                - claims

                Основные правила:
                1. Найденная вещь относится к одной категории.
                2. Найденная вещь фиксируется в одном месте находки.
                3. По одной вещи может быть несколько обращений.
                4. Но только одно обращение по одной вещи может быть одобрено.
                5. После возврата вещи её статус меняется на RETURNED.

                Удобные функции интерфейса:
                - двойной клик по найденной вещи открывает окно редактирования;
                - двойной клик по обращению открывает окно редактирования;
                - категории и места выбираются из выпадающих списков;
                - новые категории и места можно добавить прямо из формы;
                - дата может вводиться в форматах: 4 мая, 04.05.2026, 2026-05-04.

                Приложение работает с PostgreSQL и Microsoft SQL Server через JDBC.
                """);

        panel.add(new JScrollPane(textArea), BorderLayout.CENTER);
        return panel;
    }

    private void configureTable(JTable table) {
        table.setRowHeight(28);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        table.setFont(new Font("SansSerif", Font.PLAIN, 13));
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 13));
    }

    private void tryConnect() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }

            Properties properties = loadProperties();
            String activeDb = properties.getProperty("activeDb", "postgres").trim();

            String url = properties.getProperty(activeDb + ".url");
            String user = properties.getProperty(activeDb + ".user");
            String password = properties.getProperty(activeDb + ".password");

            connection = DriverManager.getConnection(url, user, password);

            connectionLabel.setText("БД подключена: " + activeDb);
            JOptionPane.showMessageDialog(this, "Подключение к БД выполнено: " + activeDb);

        } catch (Exception ex) {
            connectionLabel.setText("Ошибка подключения к БД");
            showError("Не удалось подключиться к базе данных", ex);
        }
    }

    private Properties loadProperties() throws Exception {
        Properties properties = new Properties();

        try (InputStream inputStream = MainApp.class.getClassLoader().getResourceAsStream("config.properties")) {
            if (inputStream == null) {
                throw new IllegalStateException("Файл config.properties не найден.");
            }
            properties.load(inputStream);
        }

        return properties;
    }

    private void loadAllData() {
        loadItems();
        loadClaims();
    }

    private void loadItems() {
        String sql = """
                SELECT
                    fi.item_id,
                    fi.item_name,
                    c.category_name,
                    l.building,
                    l.room,
                    l.place_description,
                    fi.found_date,
                    fi.status,
                    e.full_name AS registered_by,
                    fi.description
                FROM lost_found.found_items fi
                JOIN lost_found.categories c ON fi.category_id = c.category_id
                JOIN lost_found.locations l ON fi.location_id = l.location_id
                JOIN lost_found.employees e ON fi.registered_by = e.employee_id
                ORDER BY fi.item_id
                """;

        fillTable(itemsTable, sql);
    }

    private void searchItems() {
        String rawText = searchField.getText().trim();

        if (rawText.length() > 100) {
            JOptionPane.showMessageDialog(this, "Поисковая строка слишком длинная.");
            return;
        }

        String text = "%" + rawText.toLowerCase(Locale.ROOT) + "%";

        String sql = """
                SELECT
                    fi.item_id,
                    fi.item_name,
                    c.category_name,
                    l.building,
                    l.room,
                    l.place_description,
                    fi.found_date,
                    fi.status,
                    e.full_name AS registered_by,
                    fi.description
                FROM lost_found.found_items fi
                JOIN lost_found.categories c ON fi.category_id = c.category_id
                JOIN lost_found.locations l ON fi.location_id = l.location_id
                JOIN lost_found.employees e ON fi.registered_by = e.employee_id
                WHERE LOWER(fi.item_name) LIKE ?
                   OR LOWER(COALESCE(fi.description, '')) LIKE ?
                   OR LOWER(c.category_name) LIKE ?
                   OR LOWER(l.building) LIKE ?
                   OR LOWER(COALESCE(l.room, '')) LIKE ?
                   OR LOWER(l.place_description) LIKE ?
                ORDER BY fi.item_id
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 1; i <= 6; i++) {
                statement.setString(i, text);
            }

            try (ResultSet resultSet = statement.executeQuery()) {
                itemsTable.setModel(buildTableModel(resultSet));
            }

        } catch (Exception ex) {
            showError("Ошибка поиска вещей", ex);
        }
    }

    private void loadClaims() {
        String sql = """
                SELECT
                    cl.claim_id,
                    cl.item_id,
                    fi.item_name,
                    cl.claimant_name,
                    cl.student_group,
                    cl.contact_info,
                    cl.claim_date,
                    cl.claim_status,
                    cl.comment_text
                FROM lost_found.claims cl
                JOIN lost_found.found_items fi ON cl.item_id = fi.item_id
                ORDER BY cl.claim_id
                """;

        fillTable(claimsTable, sql);
    }

    private void openAddItemDialog() {
        showItemDialog(null);
    }

    private void openEditSelectedItemDialog() {
        int row = itemsTable.getSelectedRow();

        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Сначала выбери вещь в таблице.");
            return;
        }

        int itemId = Integer.parseInt(String.valueOf(itemsTable.getValueAt(row, 0)));
        showItemDialog(itemId);
    }

    private void showItemDialog(Integer itemId) {
        boolean editMode = itemId != null;

        JDialog dialog = new JDialog(this, editMode ? "Редактирование найденной вещи" : "Добавление найденной вещи", true);
        dialog.setSize(680, 520);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(new EmptyBorder(15, 15, 15, 15));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField itemNameField = new JTextField(25);
        JTextField foundDateField = new JTextField("4 мая", 12);
        JTextArea descriptionArea = new JTextArea(4, 25);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);

        JComboBox<IdName> categoryBox = new JComboBox<>();
        JComboBox<IdName> locationBox = new JComboBox<>();
        JComboBox<IdName> employeeBox = new JComboBox<>();
        JComboBox<String> statusBox = new JComboBox<>(new String[]{"FOUND", "RETURNED", "WRITTEN_OFF"});

        loadCategoriesIntoCombo(categoryBox);
        loadLocationsIntoCombo(locationBox);
        loadEmployeesIntoCombo(employeeBox);

        JButton addCategoryButton = new JButton("Новая категория");
        addCategoryButton.addActionListener(e -> {
            Integer newId = addCategoryDialog();
            if (newId != null) {
                loadCategoriesIntoCombo(categoryBox);
                selectComboItemById(categoryBox, newId);
            }
        });

        JButton addLocationButton = new JButton("Новое место");
        addLocationButton.addActionListener(e -> {
            Integer newId = addLocationDialog();
            if (newId != null) {
                loadLocationsIntoCombo(locationBox);
                selectComboItemById(locationBox, newId);
            }
        });

        if (editMode) {
            loadItemForEdit(itemId, itemNameField, foundDateField, categoryBox, locationBox, employeeBox, statusBox, descriptionArea);
        }

        int row = 0;

        addFormRow(form, gbc, row++, "Название вещи:", itemNameField);
        addFormRow(form, gbc, row++, "Дата находки:", foundDateField);
        addFormRowWithButton(form, gbc, row++, "Категория:", categoryBox, addCategoryButton);
        addFormRowWithButton(form, gbc, row++, "Место:", locationBox, addLocationButton);
        addFormRow(form, gbc, row++, "Сотрудник:", employeeBox);
        addFormRow(form, gbc, row++, "Статус:", statusBox);

        JLabel dateHint = new JLabel("Дата: можно вводить 4 мая, 04.05.2026 или 2026-05-04");
        dateHint.setFont(new Font("SansSerif", Font.PLAIN, 12));
        dateHint.setForeground(Color.GRAY);

        gbc.gridx = 1;
        gbc.gridy = row++;
        gbc.weightx = 1.0;
        form.add(dateHint, gbc);

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        form.add(new JLabel("Описание:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        form.add(new JScrollPane(descriptionArea), gbc);

        dialog.add(form, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton saveButton = new JButton(editMode ? "Сохранить изменения" : "Сохранить");
        JButton cancelButton = new JButton("Отмена");

        saveButton.addActionListener(e -> {
            try {
                String itemName = requireText(itemNameField.getText(), "Название вещи", MAX_NAME);
                String description = optionalText(descriptionArea.getText(), "Описание", MAX_DESCRIPTION);

                IdName category = requireSelected(categoryBox, "Категория");
                IdName location = requireSelected(locationBox, "Место");
                IdName employee = requireSelected(employeeBox, "Сотрудник");

                LocalDate parsedDate = parseFlexibleDate(foundDateField.getText().trim());
                String status = String.valueOf(statusBox.getSelectedItem());

                if (!status.equals("FOUND") && !status.equals("RETURNED") && !status.equals("WRITTEN_OFF")) {
                    throw new IllegalArgumentException("Некорректный статус вещи.");
                }

                if (editMode) {
                    updateItem(itemId, itemName, category.id(), location.id(), parsedDate, description, status, employee.id());
                } else {
                    insertItem(itemName, category.id(), location.id(), parsedDate, description, employee.id());
                }

                JOptionPane.showMessageDialog(dialog, editMode ? "Вещь обновлена." : "Найденная вещь добавлена.");
                dialog.dispose();
                loadItems();
                loadClaims();

            } catch (Exception ex) {
                showError(editMode ? "Ошибка редактирования найденной вещи" : "Ошибка добавления найденной вещи", ex);
            }
        });

        cancelButton.addActionListener(e -> dialog.dispose());

        buttons.add(saveButton);
        buttons.add(cancelButton);

        dialog.add(buttons, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private void loadItemForEdit(
            int itemId,
            JTextField itemNameField,
            JTextField foundDateField,
            JComboBox<IdName> categoryBox,
            JComboBox<IdName> locationBox,
            JComboBox<IdName> employeeBox,
            JComboBox<String> statusBox,
            JTextArea descriptionArea
    ) {
        String sql = """
                SELECT item_name, category_id, location_id, found_date, description, status, registered_by
                FROM lost_found.found_items
                WHERE item_id = ?
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, itemId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    throw new IllegalArgumentException("Вещь не найдена.");
                }

                itemNameField.setText(resultSet.getString("item_name"));
                foundDateField.setText(formatDateForUser(resultSet.getDate("found_date").toLocalDate()));
                descriptionArea.setText(resultSet.getString("description") == null ? "" : resultSet.getString("description"));
                statusBox.setSelectedItem(resultSet.getString("status"));

                selectComboItemById(categoryBox, resultSet.getInt("category_id"));
                selectComboItemById(locationBox, resultSet.getInt("location_id"));
                selectComboItemById(employeeBox, resultSet.getInt("registered_by"));
            }

        } catch (Exception ex) {
            showError("Ошибка загрузки вещи для редактирования", ex);
        }
    }

    private void insertItem(String itemName, int categoryId, int locationId, LocalDate foundDate, String description, int employeeId) throws SQLException {
        String sql = """
                INSERT INTO lost_found.found_items
                (item_name, category_id, location_id, found_date, description, status, registered_by)
                VALUES (?, ?, ?, ?, ?, 'FOUND', ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, itemName);
            statement.setInt(2, categoryId);
            statement.setInt(3, locationId);
            statement.setDate(4, Date.valueOf(foundDate));
            statement.setString(5, description);
            statement.setInt(6, employeeId);
            statement.executeUpdate();
        }
    }

    private void updateItem(
            int itemId,
            String itemName,
            int categoryId,
            int locationId,
            LocalDate foundDate,
            String description,
            String status,
            int employeeId
    ) throws SQLException {
        String sql = """
                UPDATE lost_found.found_items
                SET item_name = ?,
                    category_id = ?,
                    location_id = ?,
                    found_date = ?,
                    description = ?,
                    status = ?,
                    registered_by = ?
                WHERE item_id = ?
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, itemName);
            statement.setInt(2, categoryId);
            statement.setInt(3, locationId);
            statement.setDate(4, Date.valueOf(foundDate));
            statement.setString(5, description);
            statement.setString(6, status);
            statement.setInt(7, employeeId);
            statement.setInt(8, itemId);
            statement.executeUpdate();
        }
    }

    private void openAddClaimDialog() {
        showClaimDialog(null);
    }

    private void openEditSelectedClaimDialog() {
        int row = claimsTable.getSelectedRow();

        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Сначала выбери обращение в таблице.");
            return;
        }

        int claimId = Integer.parseInt(String.valueOf(claimsTable.getValueAt(row, 0)));
        showClaimDialog(claimId);
    }

    private void showClaimDialog(Integer claimId) {
        boolean editMode = claimId != null;

        JDialog dialog = new JDialog(this, editMode ? "Редактирование обращения" : "Добавление обращения", true);
        dialog.setSize(680, 520);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(new EmptyBorder(15, 15, 15, 15));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JComboBox<IdName> itemBox = new JComboBox<>();
        JComboBox<String> statusBox = new JComboBox<>(new String[]{"NEW", "APPROVED", "REJECTED"});
        JComboBox<IdName> processedByBox = new JComboBox<>();

        loadFoundItemsIntoCombo(itemBox);
        loadEmployeesIntoComboWithEmpty(processedByBox);

        JTextField claimantNameField = new JTextField(25);
        JTextField groupField = new JTextField(20);
        JTextField contactField = new JTextField(25);
        JTextField claimDateField = new JTextField("4 мая", 12);
        JTextArea commentArea = new JTextArea(4, 25);
        commentArea.setLineWrap(true);
        commentArea.setWrapStyleWord(true);

        if (editMode) {
            loadClaimForEdit(claimId, itemBox, claimantNameField, groupField, contactField, claimDateField, statusBox, processedByBox, commentArea);
        }

        int row = 0;

        addFormRow(form, gbc, row++, "Вещь:", itemBox);
        addFormRow(form, gbc, row++, "ФИО заявителя:", claimantNameField);
        addFormRow(form, gbc, row++, "Группа:", groupField);
        addFormRow(form, gbc, row++, "Контакт:", contactField);
        addFormRow(form, gbc, row++, "Дата обращения:", claimDateField);
        addFormRow(form, gbc, row++, "Статус обращения:", statusBox);
        addFormRow(form, gbc, row++, "Обработал сотрудник:", processedByBox);

        JLabel dateHint = new JLabel("Дата: можно вводить 4 мая, 04.05.2026 или 2026-05-04");
        dateHint.setFont(new Font("SansSerif", Font.PLAIN, 12));
        dateHint.setForeground(Color.GRAY);

        gbc.gridx = 1;
        gbc.gridy = row++;
        gbc.weightx = 1.0;
        form.add(dateHint, gbc);

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        form.add(new JLabel("Комментарий:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        form.add(new JScrollPane(commentArea), gbc);

        dialog.add(form, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton saveButton = new JButton(editMode ? "Сохранить изменения" : "Сохранить");
        JButton cancelButton = new JButton("Отмена");

        saveButton.addActionListener(e -> {
            try {
                IdName item = requireSelected(itemBox, "Вещь");
                String claimantName = requireText(claimantNameField.getText(), "ФИО заявителя", MAX_FULL_NAME);
                String group = optionalText(groupField.getText(), "Группа", MAX_GROUP);
                String contact = optionalText(contactField.getText(), "Контакт", MAX_CONTACT);
                String comment = optionalText(commentArea.getText(), "Комментарий", MAX_DESCRIPTION);
                LocalDate claimDate = parseFlexibleDate(claimDateField.getText().trim());

                String status = String.valueOf(statusBox.getSelectedItem());
                if (!status.equals("NEW") && !status.equals("APPROVED") && !status.equals("REJECTED")) {
                    throw new IllegalArgumentException("Некорректный статус обращения.");
                }

                IdName employee = (IdName) processedByBox.getSelectedItem();
                Integer processedBy = employee == null || employee.id() == 0 ? null : employee.id();

                if (status.equals("APPROVED") && processedBy == null) {
                    processedBy = 1;
                }

                if (editMode) {
                    updateClaim(claimId, item.id(), claimantName, group, contact, claimDate, status, processedBy, comment);
                } else {
                    insertClaim(item.id(), claimantName, group, contact, claimDate, status, processedBy, comment);
                }

                if (status.equals("APPROVED")) {
                    markItemReturned(item.id());
                }

                JOptionPane.showMessageDialog(dialog, editMode ? "Обращение обновлено." : "Обращение добавлено.");
                dialog.dispose();
                loadItems();
                loadClaims();

            } catch (Exception ex) {
                showError(editMode ? "Ошибка редактирования обращения" : "Ошибка добавления обращения", ex);
            }
        });

        cancelButton.addActionListener(e -> dialog.dispose());

        buttons.add(saveButton);
        buttons.add(cancelButton);

        dialog.add(buttons, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private void loadClaimForEdit(
            int claimId,
            JComboBox<IdName> itemBox,
            JTextField claimantNameField,
            JTextField groupField,
            JTextField contactField,
            JTextField claimDateField,
            JComboBox<String> statusBox,
            JComboBox<IdName> processedByBox,
            JTextArea commentArea
    ) {
        String sql = """
                SELECT item_id, claimant_name, student_group, contact_info, claim_date,
                       claim_status, processed_by, comment_text
                FROM lost_found.claims
                WHERE claim_id = ?
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, claimId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    throw new IllegalArgumentException("Обращение не найдено.");
                }

                selectComboItemById(itemBox, resultSet.getInt("item_id"));
                claimantNameField.setText(resultSet.getString("claimant_name"));
                groupField.setText(resultSet.getString("student_group") == null ? "" : resultSet.getString("student_group"));
                contactField.setText(resultSet.getString("contact_info") == null ? "" : resultSet.getString("contact_info"));
                claimDateField.setText(formatDateForUser(resultSet.getDate("claim_date").toLocalDate()));
                statusBox.setSelectedItem(resultSet.getString("claim_status"));
                commentArea.setText(resultSet.getString("comment_text") == null ? "" : resultSet.getString("comment_text"));

                int processedBy = resultSet.getInt("processed_by");
                if (resultSet.wasNull()) {
                    selectComboItemById(processedByBox, 0);
                } else {
                    selectComboItemById(processedByBox, processedBy);
                }
            }

        } catch (Exception ex) {
            showError("Ошибка загрузки обращения для редактирования", ex);
        }
    }

    private void insertClaim(
            int itemId,
            String claimantName,
            String group,
            String contact,
            LocalDate claimDate,
            String status,
            Integer processedBy,
            String comment
    ) throws SQLException {
        String sql = """
                INSERT INTO lost_found.claims
                (item_id, claimant_name, student_group, contact_info, claim_date, claim_status, processed_by, comment_text)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, itemId);
            statement.setString(2, claimantName);
            statement.setString(3, group);
            statement.setString(4, contact);
            statement.setDate(5, Date.valueOf(claimDate));
            statement.setString(6, status);

            if (processedBy == null) {
                statement.setNull(7, Types.INTEGER);
            } else {
                statement.setInt(7, processedBy);
            }

            statement.setString(8, comment);
            statement.executeUpdate();
        }
    }

    private void updateClaim(
            int claimId,
            int itemId,
            String claimantName,
            String group,
            String contact,
            LocalDate claimDate,
            String status,
            Integer processedBy,
            String comment
    ) throws SQLException {
        String sql = """
                UPDATE lost_found.claims
                SET item_id = ?,
                    claimant_name = ?,
                    student_group = ?,
                    contact_info = ?,
                    claim_date = ?,
                    claim_status = ?,
                    processed_by = ?,
                    comment_text = ?
                WHERE claim_id = ?
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, itemId);
            statement.setString(2, claimantName);
            statement.setString(3, group);
            statement.setString(4, contact);
            statement.setDate(5, Date.valueOf(claimDate));
            statement.setString(6, status);

            if (processedBy == null) {
                statement.setNull(7, Types.INTEGER);
            } else {
                statement.setInt(7, processedBy);
            }

            statement.setString(8, comment);
            statement.setInt(9, claimId);
            statement.executeUpdate();
        }
    }

    private void approveSelectedClaim() {
        int row = claimsTable.getSelectedRow();

        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Сначала выбери обращение в таблице.");
            return;
        }

        int claimId = Integer.parseInt(String.valueOf(claimsTable.getValueAt(row, 0)));
        int itemId = Integer.parseInt(String.valueOf(claimsTable.getValueAt(row, 1)));

        int answer = JOptionPane.showConfirmDialog(
                this,
                "Одобрить обращение №" + claimId + " и отметить вещь как возвращённую?",
                "Подтверждение",
                JOptionPane.YES_NO_OPTION
        );

        if (answer != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            connection.setAutoCommit(false);

            try (PreparedStatement approveStatement = connection.prepareStatement("""
                    UPDATE lost_found.claims
                    SET claim_status = 'APPROVED',
                        processed_by = 1,
                        comment_text = 'Обращение одобрено сотрудником'
                    WHERE claim_id = ?
                    """)) {
                approveStatement.setInt(1, claimId);
                approveStatement.executeUpdate();
            }

            markItemReturned(itemId);

            connection.commit();
            connection.setAutoCommit(true);

            JOptionPane.showMessageDialog(this, "Обращение одобрено.");
            loadItems();
            loadClaims();

        } catch (Exception ex) {
            rollbackQuietly();
            showError("Не удалось одобрить обращение. Возможно, по этой вещи уже есть одобренное обращение.", ex);
        } finally {
            try {
                connection.setAutoCommit(true);
            } catch (SQLException ignored) {
            }
        }
    }

    private void markItemReturned(int itemId) throws SQLException {
        String sql = """
                UPDATE lost_found.found_items
                SET status = 'RETURNED'
                WHERE item_id = ?
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, itemId);
            statement.executeUpdate();
        }
    }

    private Integer addCategoryDialog() {
        JTextField categoryField = new JTextField(20);

        int result = JOptionPane.showConfirmDialog(
                this,
                new Object[]{"Название категории:", categoryField},
                "Добавление категории",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );

        if (result != JOptionPane.OK_OPTION) {
            return null;
        }

        try {
            String categoryName = requireText(categoryField.getText(), "Название категории", MAX_CATEGORY);

            String sql = """
                    INSERT INTO lost_found.categories (category_name)
                    VALUES (?)
                    """;

            try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, categoryName);
                statement.executeUpdate();

                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (keys.next()) {
                        return keys.getInt(1);
                    }
                }
            }

            loadAllData();
            return null;

        } catch (Exception ex) {
            showError("Ошибка добавления категории", ex);
            return null;
        }
    }

    private Integer addLocationDialog() {
        JTextField buildingField = new JTextField(20);
        JTextField roomField = new JTextField(20);
        JTextField descriptionField = new JTextField(25);

        JPanel panel = new JPanel(new GridLayout(0, 1, 5, 5));
        panel.add(new JLabel("Корпус / здание:"));
        panel.add(buildingField);
        panel.add(new JLabel("Аудитория / помещение:"));
        panel.add(roomField);
        panel.add(new JLabel("Описание места:"));
        panel.add(descriptionField);

        int result = JOptionPane.showConfirmDialog(
                this,
                panel,
                "Добавление места находки",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );

        if (result != JOptionPane.OK_OPTION) {
            return null;
        }

        try {
            String building = requireText(buildingField.getText(), "Корпус / здание", MAX_BUILDING);
            String room = optionalText(roomField.getText(), "Аудитория / помещение", MAX_ROOM);
            String description = requireText(descriptionField.getText(), "Описание места", MAX_PLACE_DESCRIPTION);

            String sql = """
                    INSERT INTO lost_found.locations (building, room, place_description)
                    VALUES (?, ?, ?)
                    """;

            try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, building);
                statement.setString(2, room);
                statement.setString(3, description);
                statement.executeUpdate();

                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (keys.next()) {
                        return keys.getInt(1);
                    }
                }
            }

            loadAllData();
            return null;

        } catch (Exception ex) {
            showError("Ошибка добавления места", ex);
            return null;
        }
    }

    private void loadCategoriesIntoCombo(JComboBox<IdName> comboBox) {
        comboBox.removeAllItems();
        String sql = "SELECT category_id, category_name FROM lost_found.categories ORDER BY category_name";

        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                comboBox.addItem(new IdName(
                        resultSet.getInt("category_id"),
                        resultSet.getString("category_name")
                ));
            }

        } catch (Exception ex) {
            showError("Ошибка загрузки категорий", ex);
        }
    }

    private void loadLocationsIntoCombo(JComboBox<IdName> comboBox) {
        comboBox.removeAllItems();
        String sql = """
                SELECT location_id, building, room, place_description
                FROM lost_found.locations
                ORDER BY building, room
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                String building = resultSet.getString("building");
                String room = resultSet.getString("room");
                String place = resultSet.getString("place_description");

                String text = building
                        + (room != null && !room.isBlank() ? ", " + room : "")
                        + " — " + place;

                comboBox.addItem(new IdName(
                        resultSet.getInt("location_id"),
                        text
                ));
            }

        } catch (Exception ex) {
            showError("Ошибка загрузки мест", ex);
        }
    }

    private void loadEmployeesIntoCombo(JComboBox<IdName> comboBox) {
        comboBox.removeAllItems();
        String sql = """
                SELECT employee_id, full_name
                FROM lost_found.employees
                ORDER BY full_name
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                comboBox.addItem(new IdName(
                        resultSet.getInt("employee_id"),
                        resultSet.getString("full_name")
                ));
            }

        } catch (Exception ex) {
            showError("Ошибка загрузки сотрудников", ex);
        }
    }

    private void loadEmployeesIntoComboWithEmpty(JComboBox<IdName> comboBox) {
        comboBox.removeAllItems();
        comboBox.addItem(new IdName(0, "Не выбран"));

        String sql = """
                SELECT employee_id, full_name
                FROM lost_found.employees
                ORDER BY full_name
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                comboBox.addItem(new IdName(
                        resultSet.getInt("employee_id"),
                        resultSet.getString("full_name")
                ));
            }

        } catch (Exception ex) {
            showError("Ошибка загрузки сотрудников", ex);
        }
    }

    private void loadFoundItemsIntoCombo(JComboBox<IdName> comboBox) {
        comboBox.removeAllItems();
        String sql = """
                SELECT item_id, item_name
                FROM lost_found.found_items
                ORDER BY item_id
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                comboBox.addItem(new IdName(
                        resultSet.getInt("item_id"),
                        resultSet.getInt("item_id") + " — " + resultSet.getString("item_name")
                ));
            }

        } catch (Exception ex) {
            showError("Ошибка загрузки найденных вещей", ex);
        }
    }

    private void selectComboItemById(JComboBox<IdName> comboBox, int id) {
        for (int i = 0; i < comboBox.getItemCount(); i++) {
            IdName item = comboBox.getItemAt(i);
            if (item != null && item.id() == id) {
                comboBox.setSelectedIndex(i);
                return;
            }
        }
    }

    private void addFormRow(JPanel panel, GridBagConstraints gbc, int row, String label, Component component) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        panel.add(new JLabel(label), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        panel.add(component, gbc);
    }

    private void addFormRowWithButton(JPanel panel, GridBagConstraints gbc, int row, String label, Component component, JButton button) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        panel.add(new JLabel(label), gbc);

        JPanel wrap = new JPanel(new BorderLayout(8, 0));
        wrap.add(component, BorderLayout.CENTER);
        wrap.add(button, BorderLayout.EAST);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        panel.add(wrap, gbc);
    }

    private void fillTable(JTable table, String sql) {
        if (connection == null) {
            return;
        }

        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            table.setModel(buildTableModel(resultSet));

        } catch (Exception ex) {
            showError("Ошибка загрузки данных", ex);
        }
    }

    private DefaultTableModel buildTableModel(ResultSet resultSet) throws SQLException {
        ResultSetMetaData metaData = resultSet.getMetaData();
        int columnCount = metaData.getColumnCount();

        DefaultTableModel model = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        for (int i = 1; i <= columnCount; i++) {
            model.addColumn(metaData.getColumnLabel(i));
        }

        while (resultSet.next()) {
            Object[] row = new Object[columnCount];

            for (int i = 1; i <= columnCount; i++) {
                row[i - 1] = resultSet.getObject(i);
            }

            model.addRow(row);
        }

        return model;
    }

    private <T> T requireSelected(JComboBox<T> comboBox, String fieldName) {
        T selected = (T) comboBox.getSelectedItem();

        if (selected == null) {
            throw new IllegalArgumentException("Поле \"" + fieldName + "\" не выбрано.");
        }

        return selected;
    }

    private String requireText(String value, String fieldName, int maxLength) {
        String text = value == null ? "" : value.trim();

        if (text.isEmpty()) {
            throw new IllegalArgumentException("Поле \"" + fieldName + "\" не должно быть пустым.");
        }

        if (text.length() > maxLength) {
            throw new IllegalArgumentException(
                    "Поле \"" + fieldName + "\" слишком длинное. Максимум символов: " + maxLength + "."
            );
        }

        if (containsControlCharacters(text)) {
            throw new IllegalArgumentException("Поле \"" + fieldName + "\" содержит недопустимые управляющие символы.");
        }

        return text;
    }

    private String optionalText(String value, String fieldName, int maxLength) {
        String text = value == null ? "" : value.trim();

        if (text.isEmpty()) {
            return null;
        }

        if (text.length() > maxLength) {
            throw new IllegalArgumentException(
                    "Поле \"" + fieldName + "\" слишком длинное. Максимум символов: " + maxLength + "."
            );
        }

        if (containsControlCharacters(text)) {
            throw new IllegalArgumentException("Поле \"" + fieldName + "\" содержит недопустимые управляющие символы.");
        }

        return text;
    }

    private boolean containsControlCharacters(String text) {
        for (char ch : text.toCharArray()) {
            if (Character.isISOControl(ch) && ch != '\n' && ch != '\t') {
                return true;
            }
        }
        return false;
    }

    private LocalDate parseFlexibleDate(String input) {
        if (input == null || input.isBlank()) {
            throw new IllegalArgumentException("Дата не указана.");
        }

        String text = input.trim().toLowerCase(Locale.ROOT);
        text = text.replace(",", " ");
        text = text.replaceAll("\\s+", " ");

        DateTimeFormatter[] numericFormats = new DateTimeFormatter[]{
                DateTimeFormatter.ofPattern("dd.MM.yyyy"),
                DateTimeFormatter.ofPattern("d.MM.yyyy"),
                DateTimeFormatter.ofPattern("dd.M.yyyy"),
                DateTimeFormatter.ofPattern("d.M.yyyy"),
                DateTimeFormatter.ofPattern("yyyy-MM-dd"),
                DateTimeFormatter.ofPattern("dd/MM/yyyy"),
                DateTimeFormatter.ofPattern("d/M/yyyy")
        };

        for (DateTimeFormatter formatter : numericFormats) {
            try {
                return LocalDate.parse(text, formatter);
            } catch (DateTimeParseException ignored) {
            }
        }

        String[] parts = text.split(" ");

        if (parts.length == 2 || parts.length == 3) {
            try {
                int day = Integer.parseInt(parts[0]);
                int month = russianMonthToNumber(parts[1]);
                int year = parts.length == 3 ? Integer.parseInt(parts[2]) : Year.now().getValue();

                return LocalDate.of(year, month, day);
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("День и год должны быть числами.");
            }
        }

        throw new IllegalArgumentException(
                "Неверный формат даты. Можно ввести: 4 мая, 04.05.2026 или 2026-05-04."
        );
    }

    private int russianMonthToNumber(String monthText) {
        return switch (monthText.toLowerCase(Locale.ROOT)) {
            case "января", "январь" -> 1;
            case "февраля", "февраль" -> 2;
            case "марта", "март" -> 3;
            case "апреля", "апрель" -> 4;
            case "мая", "май" -> 5;
            case "июня", "июнь" -> 6;
            case "июля", "июль" -> 7;
            case "августа", "август" -> 8;
            case "сентября", "сентябрь" -> 9;
            case "октября", "октябрь" -> 10;
            case "ноября", "ноябрь" -> 11;
            case "декабря", "декабрь" -> 12;
            default -> throw new IllegalArgumentException("Неизвестный месяц: " + monthText);
        };
    }

    private String formatDateForUser(LocalDate date) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");
        return date.format(formatter);
    }

    private void rollbackQuietly() {
        try {
            if (connection != null) {
                connection.rollback();
            }
        } catch (SQLException ignored) {
        }
    }

    private void showError(String message, Exception ex) {
        String errorText = ex.getMessage();

        if (errorText == null || errorText.isBlank()) {
            errorText = ex.getClass().getSimpleName();
        }

        JOptionPane.showMessageDialog(
                this,
                message + "\n\n" + errorText,
                "Ошибка",
                JOptionPane.ERROR_MESSAGE
        );
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(new FlatLightLaf());
        } catch (Exception ignored) {
        }

        SwingUtilities.invokeLater(() -> new MainApp().setVisible(true));
    }

    private record IdName(int id, String name) {
        @Override
        public String toString() {
            return name;
        }
    }
}