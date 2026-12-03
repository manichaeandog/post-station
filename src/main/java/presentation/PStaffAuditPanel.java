package presentation;

import acquaintance.IAAuditLog;
import control.CActor;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

/**
 * 工作人员审计查询。条件组合后交给 {@code CAudit.search}，不在界面里过滤结果。
 */
final class PStaffAuditPanel extends JPanel implements PStaffReloadable {
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final PShellFrame frame;
    private final CActor actor;
    private final JTextField staffField = new JTextField(14);
    private final JTextField actionField = new JTextField(14);
    private final JTextField fromField = new JTextField(16);
    private final JTextField toField = new JTextField(16);
    private final JTextArea result = new JTextArea(3, 40);
    private final PAuditTable model = new PAuditTable();
    private final JTable table = new JTable(model);
    private final JButton searchButton = new JButton("查询");
    private final JButton recentButton = new JButton("查看最近");
    private final JButton mineButton = new JButton("我的操作");

    PStaffAuditPanel(PShellFrame frame, CActor actor) {
        super(new BorderLayout());
        this.frame = frame;
        this.actor = actor;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(8, 4, 4, 4));
        add(buildForm(), BorderLayout.NORTH);
        add(buildTable(), BorderLayout.CENTER);
        add(buildBar(), BorderLayout.SOUTH);
        reloadQuiet();
    }

    @Override
    public void reloadQuiet() {
        query(() -> frame.session().audit().recent(), false);
    }

    private JPanel buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints grid = new GridBagConstraints();
        grid.anchor = GridBagConstraints.WEST;
        grid.insets = new Insets(4, 0, 4, 12);
        addRow(form, grid, 0, "工号（可空）", staffField);
        addRow(form, grid, 1, "动作（可空）", actionField);
        addRow(form, grid, 2, "开始时间", fromField);
        addRow(form, grid, 3, "结束时间", toField);
        JLabel hint = new JLabel("时间可写 yyyy-MM-dd 或 yyyy-MM-dd HH:mm，结束日期包含当天。条件都可空。动作按包含匹配。");
        hint.setForeground(PShellFrame.MUTED);
        hint.setFont(PShellFrame.uiFont(Font.PLAIN, 13));
        grid.gridx = 0;
        grid.gridy = 4;
        grid.gridwidth = 2;
        grid.fill = GridBagConstraints.HORIZONTAL;
        form.add(hint, grid);
        return form;
    }

    private static void addRow(JPanel form, GridBagConstraints grid, int row, String label, JTextField field) {
        grid.gridx = 0;
        grid.gridy = row;
        grid.gridwidth = 1;
        grid.weightx = 0;
        grid.fill = GridBagConstraints.NONE;
        JLabel caption = new JLabel(label);
        caption.setForeground(PShellFrame.INK);
        form.add(caption, grid);
        grid.gridx = 1;
        grid.weightx = 1;
        grid.fill = GridBagConstraints.HORIZONTAL;
        form.add(field, grid);
    }

    private JScrollPane buildTable() {
        table.setRowHeight(26);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        table.setPreferredScrollableViewportSize(new Dimension(480, 140));
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(0xD9D3C7)), "审计记录"));
        return scroll;
    }

    private JPanel buildBar() {
        result.setEditable(false);
        result.setLineWrap(true);
        result.setWrapStyleWord(true);
        result.setFont(PShellFrame.uiFont(Font.PLAIN, 15));
        result.setForeground(PShellFrame.INK);
        result.setBackground(Color.WHITE);
        result.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        result.setText("可按工号、动作和起止时间查询，或查看最近记录、当前工作人员的操作。");
        JScrollPane message = new JScrollPane(result);
        message.setBorder(BorderFactory.createLineBorder(new Color(0xD9D3C7)));
        message.setPreferredSize(new Dimension(480, 80));
        searchButton.addActionListener(new PSearch());
        recentButton.addActionListener(new PRecent());
        mineButton.addActionListener(new PMine());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        actions.add(searchButton);
        actions.add(recentButton);
        actions.add(mineButton);
        JPanel bar = new JPanel(new BorderLayout(0, 8));
        bar.setOpaque(false);
        bar.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        bar.add(message, BorderLayout.CENTER);
        bar.add(actions, BorderLayout.SOUTH);
        return bar;
    }

    private void query(PCall.PTask<List<IAAuditLog>> task, boolean announce) {
        setBusy(true);
        result.setForeground(PShellFrame.INK);
        new PCall<List<IAAuditLog>>(task, logs -> showLogs(logs, announce), this::showProblem).execute();
    }

    private void showLogs(List<IAAuditLog> logs, boolean announce) {
        model.setRowCount(0);
        for (IAAuditLog log : logs) {
            model.addRow(new Object[] {
                log.getCreatedAt() == null ? "" : WHEN.format(log.getCreatedAt()),
                log.getStaffId() == null ? "系统" : String.valueOf(log.getStaffId()),
                nullToEmpty(log.getAction()),
                nullToEmpty(log.getTargetType()),
                log.getTargetId() == null ? "" : String.valueOf(log.getTargetId()),
                nullToEmpty(log.getDetail())
            });
        }
        setBusy(false);
        if (!announce) {
            return;
        }
        result.setForeground(PShellFrame.INK);
        result.setText(logs.isEmpty() ? "没有符合条件的审计记录。" : "共 " + logs.size() + " 条审计记录。");
        result.setCaretPosition(0);
    }

    private void showProblem(String message) {
        setBusy(false);
        result.setForeground(PShellFrame.NOT_READY);
        result.setText(message);
        result.setCaretPosition(0);
    }

    private void setBusy(boolean busy) {
        searchButton.setEnabled(!busy);
        recentButton.setEnabled(!busy);
        mineButton.setEnabled(!busy);
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private LocalDateTime parseTime(String text, boolean endOfDate) {
        String value = text == null ? "" : text.trim();
        if (value.isEmpty()) {
            return null;
        }
        try {
            if (value.length() <= 10) {
                LocalDate day = LocalDate.parse(value, DAY);
                return endOfDate ? day.plusDays(1).atStartOfDay() : day.atStartOfDay();
            }
            return LocalDateTime.parse(value, WHEN);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("时间请按 yyyy-MM-dd 或 yyyy-MM-dd HH:mm 填写。");
        }
    }

    private final class PSearch implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            String staffNo = staffField.getText();
            String action = actionField.getText();
            final LocalDateTime from;
            final LocalDateTime to;
            try {
                from = parseTime(fromField.getText(), false);
                to = parseTime(toField.getText(), true);
            } catch (IllegalArgumentException ex) {
                showProblem(ex.getMessage());
                return;
            }
            query(() -> frame.session().audit().search(staffNo, action, from, to), true);
        }
    }

    private final class PRecent implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            query(() -> frame.session().audit().recent(), true);
        }
    }

    private final class PMine implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            query(() -> frame.session().audit().byStaff(actor.id()), true);
        }
    }

    private static final class PAuditTable extends DefaultTableModel {
        private PAuditTable() {
            super(new String[] {"时间", "工作人员", "动作", "对象种类", "对象编号", "说明"}, 0);
        }

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    }
}