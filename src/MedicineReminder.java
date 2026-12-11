import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * MedicineReminder - English-only demo application (no DB).
 *
 * Key changes versus previous:
 * - No language / ResourceBundle code.
 * - No login dialog on startup; provide setCurrentUser(...) to integrate with
 * your LoginPage.
 * - Home shows three blue small cards: Medicine List, Notifications, Caregiver
 * (Optional).
 * - Medicine List opens a table view.
 * - Bottom nav: Home | Add | History | Notifications
 * - Settings page is compact: Profile + Logout (with confirmation).
 * - History shows "No history yet." when empty.
 * - Reminders pop-up at scheduled time (check every 10s).
 * - Anonymous inner classes used for listeners (no lambdas).
 */
public class MedicineReminder extends JFrame {

    // ---------------- App state ----------------
    private User currentUser = null; // <-- call setCurrentUser(...) after login
    private Map<String, String> users = new HashMap<>(); // optional in-memory users map

    private java.util.List<Medicine> medicines = new ArrayList<>();
    private java.util.List<HistoryEntry> history = new ArrayList<>();

    // UI cards
    private CardLayout cardLayout = new CardLayout();
    private JPanel cards = new JPanel(cardLayout);

    // Panels
    private HomePanel homePanel;
    private AddPanel addPanel;
    private TableMedicinePanel tableMedicinePanel;
    private NotificationsPanel notificationsPanel;
    private HistoryPanel historyPanel;
    private CaregiverPanel caregiverPanel;
    private SettingsPanel settingsPanel;

    // Reminder timer
    private javax.swing.Timer reminderTimer;
    private String lastCheckedMinute = "";
    private Set<String> firedThisMinute = new HashSet<>();

    public MedicineReminder() {
        super("Medicine Reminder");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(540, 720);
        setLocationRelativeTo(null);

        // create panels
        homePanel = new HomePanel();
        addPanel = new AddPanel();
        tableMedicinePanel = new TableMedicinePanel();
        notificationsPanel = new NotificationsPanel();
        historyPanel = new HistoryPanel();
        caregiverPanel = new CaregiverPanel();
        settingsPanel = new SettingsPanel();

        cards.add(homePanel, "HOME");
        cards.add(addPanel, "ADD");
        cards.add(tableMedicinePanel, "MEDLIST");
        cards.add(notificationsPanel, "NOTIFICATIONS");
        cards.add(historyPanel, "HISTORY");
        cards.add(caregiverPanel, "CAREGIVER");
        cards.add(settingsPanel, "SETTINGS");

        add(cards);
        cardLayout.show(cards, "HOME");

        // start reminders
        startReminderTimer();

        setVisible(true);
    }

    /**
     * Call this from your LoginPage after successful login.
     * Example:
     * MedicineReminder app = new MedicineReminder();
     * app.setCurrentUser("alice", "alice@example.com");
     */
    public void setCurrentUser(String username, String email) {
        if (username == null)
            return;
        users.put(username, (email == null || email.trim().isEmpty()) ? "user@example.com" : email);
        this.currentUser = new User(username, users.get(username));
        homePanel.refreshHome();
    }

    /* ---------------- Data classes ---------------- */

    static class User {
        String username;
        String email;

        User(String username, String email) {
            this.username = username;
            this.email = email;
        }
    }

    static class Medicine {
        String name;
        String dosage;
        String time24; // "HH:mm"
        Date timeOriginal; // spinner Date
        Date expiry;
        String caregiverName;
        String caregiverNumber;

        Medicine(String name, String dosage, String time24, Date timeOriginal, Date expiry,
                String caregiverName, String caregiverNumber) {
            this.name = name;
            this.dosage = dosage;
            this.time24 = time24;
            this.timeOriginal = timeOriginal;
            this.expiry = expiry;
            this.caregiverName = caregiverName;
            this.caregiverNumber = caregiverNumber;
        }
    }

    static class HistoryEntry {
        String medName;
        String status; // Taken/Missed
        String timestamp;

        HistoryEntry(String medName, String status, String timestamp) {
            this.medName = medName;
            this.status = status;
            this.timestamp = timestamp;
        }

        @Override
        public String toString() {
            return timestamp + " - " + medName + " : " + status;
        }
    }

    /* ---------------- Panels ---------------- */

    // Home with three small blue cards
    private class HomePanel extends JPanel {
        private JPanel centerPanel = new JPanel(new GridBagLayout());

        HomePanel() {
            setLayout(new BorderLayout(8, 8));
            setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

            // Top bar: profile and settings
            JPanel top = new JPanel(new BorderLayout());
            final JButton profileBtn = new JButton("\uD83D\uDC64");
            profileBtn.setMargin(new Insets(4, 6, 4, 6));
            final JButton settingsBtn = new JButton("\u2699");
            settingsBtn.setMargin(new Insets(4, 6, 4, 6));
            final JLabel title = new JLabel("Home", SwingConstants.CENTER);
            title.setFont(new Font("SansSerif", Font.BOLD, 16));
            top.add(profileBtn, BorderLayout.WEST);
            top.add(title, BorderLayout.CENTER);
            top.add(settingsBtn, BorderLayout.EAST);
            add(top, BorderLayout.NORTH);

            // Center: message or blue cards
            centerPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
            add(centerPanel, BorderLayout.CENTER);

            // Bottom nav
            JPanel nav = new JPanel(new GridLayout(1, 4, 8, 8));
            final JButton homeBtn = new JButton("\uD83C\uDFE0\nHome");
            final JButton addBtn = new JButton("\u2795\nAdd");
            final JButton histBtn = new JButton("\uD83D\uDCDC\nHistory");
            final JButton noteBtn = new JButton("\uD83D\uDD14\nNotifications");
            styleNav(homeBtn);
            styleNav(addBtn);
            styleNav(histBtn);
            styleNav(noteBtn);
            nav.add(homeBtn);
            nav.add(addBtn);
            nav.add(histBtn);
            nav.add(noteBtn);
            add(nav, BorderLayout.SOUTH);

            // actions
            profileBtn.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    showProfileDialog();
                }
            });
            settingsBtn.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    settingsPanel.refresh();
                    cardLayout.show(cards, "SETTINGS");
                }
            });
            addBtn.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    cardLayout.show(cards, "ADD");
                }
            });
            histBtn.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    historyPanel.refresh();
                    cardLayout.show(cards, "HISTORY");
                }
            });
            noteBtn.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    notificationsPanel.refresh();
                    cardLayout.show(cards, "NOTIFICATIONS");
                }
            });

            refreshHome();
        }

        private void styleNav(JButton b) {
            b.setVerticalTextPosition(SwingConstants.BOTTOM);
            b.setHorizontalTextPosition(SwingConstants.CENTER);
            b.setFont(new Font("SansSerif", Font.PLAIN, 11));
            b.setMargin(new Insets(4, 4, 4, 4));
        }

        void refreshHome() {
            centerPanel.removeAll();
            if (medicines.isEmpty()) {
                JLabel empty = new JLabel(
                        "<html><div style='text-align:center'>No medicines added.<br>Tap + to add your first medicine.</div></html>",
                        SwingConstants.CENTER);
                empty.setFont(new Font("SansSerif", Font.PLAIN, 14));
                centerPanel.add(empty);
            } else {
                // grid of 3 blue cards
                JPanel cardsGrid = new JPanel(new GridLayout(1, 3, 12, 12));
                cardsGrid.setPreferredSize(new Dimension(480, 180));

                // Medicine List card
                JPanel medCard = createBlueCard("Medicine List", "View all medicines");
                medCard.addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        tableMedicinePanel.refreshTable();
                        cardLayout.show(cards, "MEDLIST");
                    }
                });

                // Notifications card
                JPanel notCard = createBlueCard("Notifications", "Upcoming reminders");
                notCard.addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        notificationsPanel.refresh();
                        cardLayout.show(cards, "NOTIFICATIONS");
                    }
                });

                // Caregiver card
                JPanel cgCard = createBlueCard("Caregiver (Optional)", "View / Edit caregiver");
                cgCard.addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        cardLayout.show(cards, "CAREGIVER");
                    }
                });

                cardsGrid.add(medCard);
                cardsGrid.add(notCard);
                cardsGrid.add(cgCard);

                centerPanel.add(cardsGrid);
            }
            centerPanel.revalidate();
            centerPanel.repaint();
            revalidate();
            repaint();
        }

        private JPanel createBlueCard(String title, String subtitle) {
            JPanel p = new JPanel(new BorderLayout());
            p.setBackground(new Color(0xDDEEFF));
            p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0x6699CC), 1),
                    BorderFactory.createEmptyBorder(8, 8, 8, 8)));
            JLabel t = new JLabel(title, SwingConstants.CENTER);
            t.setFont(new Font("SansSerif", Font.BOLD, 14));
            JLabel s = new JLabel("<html><div style='text-align:center;color:#333333;'>" + subtitle + "</div></html>",
                    SwingConstants.CENTER);
            s.setFont(new Font("SansSerif", Font.PLAIN, 12));
            p.add(t, BorderLayout.CENTER);
            p.add(s, BorderLayout.SOUTH);
            p.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            return p;
        }
    }

    // Add panel
    private class AddPanel extends JPanel {
        private JTextField nameField = new JTextField();
        private JTextField dosageField = new JTextField();
        private JSpinner timeSpinner;
        private JSpinner expirySpinner;
        private JButton saveBtn = new JButton("Save");
        private JButton backBtn = new JButton("Back");

        AddPanel() {
            setLayout(new GridBagLayout());
            setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
            GridBagConstraints c = new GridBagConstraints();
            c.insets = new Insets(8, 8, 8, 8);
            c.fill = GridBagConstraints.HORIZONTAL;

            c.gridx = 0;
            c.gridy = 0;
            add(new JLabel("Medicine Name:"), c);
            c.gridx = 1;
            add(nameField, c);

            c.gridy++;
            c.gridx = 0;
            add(new JLabel("Dosage:"), c);
            c.gridx = 1;
            add(dosageField, c);

            c.gridy++;
            c.gridx = 0;
            add(new JLabel("Time (hh:mm AM/PM):"), c);
            Date now = new Date();
            SpinnerDateModel timeModel = new SpinnerDateModel(now, null, null, Calendar.MINUTE);
            timeSpinner = new JSpinner(timeModel);
            JSpinner.DateEditor timeEditor = new JSpinner.DateEditor(timeSpinner, "hh:mm a");
            timeSpinner.setEditor(timeEditor);
            timeSpinner.setPreferredSize(new Dimension(160, 24));
            c.gridx = 1;
            add(timeSpinner, c);

            c.gridy++;
            c.gridx = 0;
            add(new JLabel("Expiry Date:"), c);
            SpinnerDateModel dateModel = new SpinnerDateModel(new Date(), null, null, Calendar.DAY_OF_MONTH);
            expirySpinner = new JSpinner(dateModel);
            JSpinner.DateEditor dateEditor = new JSpinner.DateEditor(expirySpinner, "dd/MM/yyyy");
            expirySpinner.setEditor(dateEditor);
            expirySpinner.setPreferredSize(new Dimension(160, 24));
            c.gridx = 1;
            add(expirySpinner, c);

            c.gridy++;
            c.gridx = 0;
            add(saveBtn, c);
            c.gridx = 1;
            add(backBtn, c);

            saveBtn.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    String name = nameField.getText().trim();
                    String dosage = dosageField.getText().trim();
                    Date timeVal = (Date) timeSpinner.getValue();
                    Date expiryVal = (Date) expirySpinner.getValue();
                    if (name.isEmpty() || dosage.isEmpty() || expiryVal == null) {
                        JOptionPane.showMessageDialog(AddPanel.this, "Please fill name, dosage and expiry.");
                        return;
                    }
                    SimpleDateFormat out24 = new SimpleDateFormat("HH:mm");
                    String t24 = out24.format(timeVal);
                    // caregiver info can be set from caregiver panel later; default empty
                    Medicine m = new Medicine(name, dosage, t24, timeVal, expiryVal, "", "");
                    medicines.add(m);
                    nameField.setText("");
                    dosageField.setText("");
                    homePanel.refreshHome();
                    notificationsPanel.refresh();
                    JOptionPane.showMessageDialog(AddPanel.this, "Medicine added.");
                    cardLayout.show(cards, "HOME");
                }
            });

            backBtn.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    cardLayout.show(cards, "HOME");
                }
            });
        }
    }

    // Medicine List as table
    private class TableMedicinePanel extends JPanel {
        private JTable table;
        private DefaultTableModel tableModel;
        private JButton backBtn = new JButton("Back");

        TableMedicinePanel() {
            setLayout(new BorderLayout(8, 8));
            setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
            JLabel title = new JLabel("Medicine List", SwingConstants.CENTER);
            title.setFont(new Font("SansSerif", Font.BOLD, 16));
            add(title, BorderLayout.NORTH);

            String[] cols = { "Name", "Dosage", "Time", "Expiry", "Caregiver" };
            tableModel = new DefaultTableModel(cols, 0) {
                @Override
                public boolean isCellEditable(int row, int col) {
                    return false;
                }
            };
            table = new JTable(tableModel);
            add(new JScrollPane(table), BorderLayout.CENTER);

            JPanel bottom = new JPanel(new FlowLayout(FlowLayout.CENTER));
            bottom.add(backBtn);
            add(bottom, BorderLayout.SOUTH);

            backBtn.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    cardLayout.show(cards, "HOME");
                }
            });
        }

        void refreshTable() {
            tableModel.setRowCount(0);
            SimpleDateFormat disp = new SimpleDateFormat("hh:mm a");
            SimpleDateFormat dExp = new SimpleDateFormat("dd/MM/yyyy");
            for (Medicine m : medicines) {
                String time = (m.timeOriginal != null) ? disp.format(m.timeOriginal) : m.time24;
                String exp = (m.expiry != null) ? dExp.format(m.expiry) : "";
                String cg = (m.caregiverName != null && !m.caregiverName.trim().isEmpty())
                        ? (m.caregiverName + (m.caregiverNumber != null && !m.caregiverNumber.trim().isEmpty()
                                ? " (" + m.caregiverNumber + ")"
                                : ""))
                        : "";
                tableModel.addRow(new Object[] { m.name, m.dosage, time, exp, cg });
            }
        }
    }

    // Notifications panel (upcoming reminders)
    private class NotificationsPanel extends JPanel {
        private DefaultListModel<String> model = new DefaultListModel<>();
        private JList<String> list = new JList<>(model);
        private JButton backBtn = new JButton("Back");

        NotificationsPanel() {
            setLayout(new BorderLayout(8, 8));
            setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
            JLabel title = new JLabel("Notifications", SwingConstants.CENTER);
            title.setFont(new Font("SansSerif", Font.BOLD, 16));
            add(title, BorderLayout.NORTH);
            add(new JScrollPane(list), BorderLayout.CENTER);
            JPanel bottom = new JPanel(new FlowLayout(FlowLayout.CENTER));
            bottom.add(backBtn);
            add(bottom, BorderLayout.SOUTH);
            backBtn.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    cardLayout.show(cards, "HOME");
                }
            });
            refresh();
        }

        void refresh() {
            model.clear();
            SimpleDateFormat disp = new SimpleDateFormat("hh:mm a");
            for (Medicine m : medicines) {
                boolean takenEver = false;
                for (HistoryEntry h : history) {
                    if (h.medName.equals(m.name) && "Taken".equals(h.status)) {
                        takenEver = true;
                        break;
                    }
                }
                if (!takenEver)
                    model.addElement(disp.format(m.timeOriginal) + " - " + m.name + " (" + m.dosage + ")");
            }
            if (model.isEmpty())
                model.addElement("No upcoming notifications.");
        }
    }

    // History panel
    private class HistoryPanel extends JPanel {
        private DefaultListModel<String> model = new DefaultListModel<>();
        private JList<String> list = new JList<>(model);
        private JButton backBtn = new JButton("Back");

        HistoryPanel() {
            setLayout(new BorderLayout(8, 8));
            setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
            JLabel title = new JLabel("History", SwingConstants.CENTER);
            title.setFont(new Font("SansSerif", Font.BOLD, 16));
            add(title, BorderLayout.NORTH);
            list.setFont(new Font("SansSerif", Font.PLAIN, 13));
            add(new JScrollPane(list), BorderLayout.CENTER);
            JPanel bottom = new JPanel(new FlowLayout(FlowLayout.CENTER));
            bottom.add(backBtn);
            add(bottom, BorderLayout.SOUTH);
            backBtn.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    cardLayout.show(cards, "HOME");
                }
            });
        }

        void refresh() {
            model.clear();
            if (history.isEmpty()) {
                model.addElement("No history yet.");
            } else {
                for (HistoryEntry h : history)
                    model.addElement(h.toString());
            }
        }
    }

    // Caregiver panel (name + phone)
    private class CaregiverPanel extends JPanel {
        private JTextField cgName = new JTextField();
        private JTextField cgPhone = new JTextField();
        private JButton saveBtn = new JButton("Save");
        private JButton backBtn = new JButton("Back");

        CaregiverPanel() {
            setLayout(new GridBagLayout());
            setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
            GridBagConstraints c = new GridBagConstraints();
            c.insets = new Insets(8, 8, 8, 8);
            c.fill = GridBagConstraints.HORIZONTAL;

            c.gridx = 0;
            c.gridy = 0;
            add(new JLabel("Caregiver Name:"), c);
            c.gridx = 1;
            add(cgName, c);
            c.gridy++;
            c.gridx = 0;
            add(new JLabel("Caregiver Phone:"), c);
            c.gridx = 1;
            add(cgPhone, c);

            c.gridy++;
            c.gridx = 0;
            add(saveBtn, c);
            c.gridx = 1;
            add(backBtn, c);

            saveBtn.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    String name = cgName.getText().trim();
                    String phone = cgPhone.getText().trim();
                    if (name.isEmpty() && phone.isEmpty()) {
                        JOptionPane.showMessageDialog(CaregiverPanel.this, "Please enter caregiver name or phone.");
                        return;
                    }
                    // assign to all medicines (simple demo)
                    for (Medicine m : medicines) {
                        m.caregiverName = name;
                        m.caregiverNumber = phone;
                    }
                    JOptionPane.showMessageDialog(CaregiverPanel.this, "Caregiver saved.");
                    cgName.setText("");
                    cgPhone.setText("");
                    homePanel.refreshHome();
                    cardLayout.show(cards, "HOME");
                }
            });

            backBtn.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    cardLayout.show(cards, "HOME");
                }
            });
        }
    }

    // Settings (compact)
    private class SettingsPanel extends JPanel {
        private JButton profileBtn = new JButton("Profile");
        private JButton logoutBtn = new JButton("Logout");
        private JButton backBtn = new JButton("Back");

        SettingsPanel() {
            setLayout(new GridLayout(4, 1, 6, 6));
            setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
            add(new JLabel("Settings", SwingConstants.CENTER));
            add(profileBtn);
            add(logoutBtn);
            add(backBtn);

            profileBtn.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    showProfileDialog();
                }
            });
            logoutBtn.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    int c = JOptionPane.showConfirmDialog(SettingsPanel.this, "Are you sure you want to logout?",
                            "Logout", JOptionPane.YES_NO_OPTION);
                    if (c == JOptionPane.YES_OPTION) {
                        currentUser = null;
                        medicines.clear();
                        history.clear();
                        JOptionPane.showMessageDialog(SettingsPanel.this, "Logged out.");
                        // do not auto show login dialog; caller should call setCurrentUser after their
                        // login
                        homePanel.refreshHome();
                        cardLayout.show(cards, "HOME");
                    }
                }
            });
            backBtn.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    cardLayout.show(cards, "HOME");
                }
            });
        }

        void refresh() {
            // nothing extra needed now
        }
    }

    /* ---------------- Reminders logic ---------------- */

    private void startReminderTimer() {
        if (reminderTimer != null && reminderTimer.isRunning())
            return;
        reminderTimer = new javax.swing.Timer(10000, new ActionListener() { // check every 10s
            public void actionPerformed(ActionEvent e) {
                checkReminders();
            }
        });
        reminderTimer.setInitialDelay(0);
        reminderTimer.start();
    }

    private void checkReminders() {
        String nowHM = new SimpleDateFormat("HH:mm").format(new Date());
        if (!nowHM.equals(lastCheckedMinute)) {
            lastCheckedMinute = nowHM;
            firedThisMinute.clear();
        }
        SimpleDateFormat disp = new SimpleDateFormat("hh:mm a");
        for (final Medicine m : medicines) {
            if (m.time24 != null && m.time24.equals(nowHM)) {
                final String key = m.name + "@" + nowHM;
                if (firedThisMinute.contains(key))
                    continue;
                int opt = JOptionPane.showConfirmDialog(this,
                        "Time to take medicine:\n" + m.name + " (" + m.dosage + ") at " + disp.format(m.timeOriginal)
                                + "\nMark as TAKEN?",
                        "Medicine Reminder",
                        JOptionPane.YES_NO_OPTION);
                String status = (opt == JOptionPane.YES_OPTION) ? "Taken" : "Missed";
                String timestamp = new SimpleDateFormat("dd/MM/yyyy hh:mm:ss a").format(new Date());
                history.add(new HistoryEntry(m.name, status, timestamp));
                notificationsPanel.refresh();
                historyPanel.refresh();
                homePanel.refreshHome();
                if ("Missed".equals(status)) {
                    JOptionPane.showMessageDialog(this, "Dose missed for " + m.name, "Missed Dose",
                            JOptionPane.WARNING_MESSAGE);
                }
                firedThisMinute.add(key);
            }
        }
    }

    /* ---------------- Utilities ---------------- */

    private void showProfileDialog() {
        JPanel p = new JPanel(new GridLayout(3, 1, 6, 6));
        String uname = (currentUser != null && currentUser.username != null && !currentUser.username.isEmpty())
                ? currentUser.username
                : "";
        String uemail = (currentUser != null && currentUser.email != null && !currentUser.email.isEmpty())
                ? currentUser.email
                : "";
        p.add(new JLabel("Username: " + uname));
        p.add(new JLabel("Email: " + uemail));
        final JButton edit = new JButton("Edit");
        p.add(edit);
        final JDialog d = new JDialog(this, "Profile", true);
        d.getContentPane().add(p);
        d.pack();
        d.setLocationRelativeTo(this);

        edit.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                JTextField u = new JTextField(uname);
                JTextField em = new JTextField(uemail);
                Object[] fields = { "Username:", u, "Email:", em };
                int ok = JOptionPane.showConfirmDialog(MedicineReminder.this, fields, "Edit profile",
                        JOptionPane.OK_CANCEL_OPTION);
                if (ok == JOptionPane.OK_OPTION) {
                    String newName = u.getText().trim();
                    String newEmail = em.getText().trim();
                    if (!newName.isEmpty()) {
                        if (currentUser != null) {
                            users.remove(currentUser.username);
                            currentUser.username = newName;
                            currentUser.email = newEmail;
                            users.put(newName, newEmail);
                            JOptionPane.showMessageDialog(MedicineReminder.this, "Profile updated.");
                            homePanel.refreshHome();
                        }
                    }
                }
                d.dispose();
            }
        });

        d.setVisible(true);
    }

    /* ---------------- Main ---------------- */

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                // Example: start app without login. Caller should call setCurrentUser(...)
                // after login from LoginPage.
                new MedicineReminder();

                // For quick manual testing, you can set a user programmatically:
                // app.setCurrentUser("demoUser", "demo@example.com");
            }
        });
    }
}
