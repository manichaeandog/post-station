package presentation;

import acquaintance.IADailyStats;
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
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Collections;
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
 * 工作人员日报。查看交给 {@code CReport.daily}，重新汇总交给 {@code refresh}，不在界面里重算数量。
 */
final class PStaffReportPanel extends JPanel implements PStaffReloadable {
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final PShellFrame frame;
    private final JTextField dateField = new JTextField(14);
    private final JTextField fromField = new JTextField(14);
    private final JTextField toField = new JTextField(14);
    private final JTextArea result = new JTextArea(3, 40);
    private final PReportTable model = new PReportTable();
    private final JTable table = new JTable(model);
    private final JButton dailyButton = new JButton("查看日报");
    private final JButton refreshButton = new JButton("重新汇总");
    private final JButton rangeButton = new JButton("按区间查看");
    private final JButton allButton = new JButton("查看全部");

    PStaffReportPanel(PShellFrame frame, CActor actor) {
        super(new BorderLayout());
        this.frame = frame;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(8, 4, 4, 4));
        String today = DAY.format(LocalDate.now());
        dateField.setText(today);
        fromField.setText(today);
        toField.setText(today);
        add(buildForm(), BorderLayout.NORTH);
        add(buildTable(), BorderLayout.CENTER);
        add(buildBar(), BorderLayout.SOUTH);
        reloadQuiet();
    }

    @Override
    public void reloadQuiet() {
        query(() -> frame.session().report().all(), false);
    }

    private JPanel buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints grid = new GridBagConstraints();
        grid.anchor = GridBagConstraints.WEST;
        grid.insets = new Insets(4, 0, 4, 12);
        addRow(form, grid, 0, "统计日", dateField);
        addRow(form, grid, 1, "开始日期", fromField);
        addRow(form, grid, 2, "结束日期", toField);
        JLabel hint = new JLabel("日期格式 yyyy-MM-dd。当天还没有日报时，「查看日报」会先汇总并写入；「重新汇总」会覆盖已有记录。");
        hint.setForeground(PShellFrame.MUTED);
        hint.setFont(PShellFrame.uiFont(Font.PLAIN, 13));
        grid.gridx = 0;
        grid.gridy = 3;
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
                BorderFactory.createLineBorder(new Color(0xD9D3C7)), "日报"));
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
        result.setText("可查看某一天的日报、按日期区间浏览，或重新汇总后覆盖已有记录。");
        JScrollPane message = new JScrollPane(result);
        message.setBorder(BorderFactory.createLineBorder(new Color(0xD9D3C7)));
        message.setPreferredSize(new Dimension(480, 80));
        dailyButton.addActionListener(new PDaily());
        refreshButton.addActionListener(new PRefresh());
        rangeButton.addActionListener(new PRange());
        allButton.addActionListener(new PAll());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        actions.add(dailyButton);
        actions.add(refreshButton);
        actions.add(rangeButton);
        actions.add(allButton);
        JPanel bar = new JPanel(new BorderLayout(0, 8));
        bar.setOpaque(false);
        bar.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        bar.add(message, BorderLayout.CENTER);
        bar.add(actions, BorderLayout.SOUTH);
        return bar;
    }

    private void query(PCall.PTask<List<IADailyStats>> task, boolean announce) {
        setBusy(true);
        result.setForeground(PShellFrame.INK);
        new PCall<List<IADailyStats>>(task, rows -> showRows(rows, announce), this::showProblem).execute();
    }

    private void showRows(List<IADailyStats> rows, boolean announce) {
        model.setRowCount(0);
        for (IADailyStats row : rows) {
            model.addRow(new Object[] {
                row.getStatDate() == null ? "" : DAY.format(row.getStatDate()),
                Integer.valueOf(row.getInboundCount()),
                Integer.valueOf(row.getPickedCount()),
                Integer.valueOf(row.getOverdueCount()),
                Integer.valueOf(row.getExceptionCount()),
                Integer.valueOf(row.getProxyCount())
            });
        }
        setBusy(false);
        if (!announce) {
            return;
        }
        result.setForeground(PShellFrame.INK);
        result.setText(rows.isEmpty() ? "没有符合条件的日报。" : "共 " + rows.size() + " 条日报。");
        result.setCaretPosition(0);
    }

    private void showProblem(String message) {
        setBusy(false);
        result.setForeground(PShellFrame.NOT_READY);
        result.setText(message);
        result.setCaretPosition(0);
    }

    private void setBusy(boolean busy) {
        dailyButton.setEnabled(!busy);
        refreshButton.setEnabled(!busy);
        rangeButton.setEnabled(!busy);
        allButton.setEnabled(!busy);
    }

    private LocalDate parseDate(String text, String label) {
        String value = text == null ? "" : text.trim();
        if (value.isEmpty()) {
            throw new IllegalArgumentException("请填写" + label + "。");
        }
        try {
            return LocalDate.parse(value, DAY);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(label + "请按 yyyy-MM-dd 填写。");
        }
    }

    private final class PDaily implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            final LocalDate date;
            try {
                date = parseDate(dateField.getText(), "统计日");
            } catch (IllegalArgumentException ex) {
                showProblem(ex.getMessage());
                return;
            }
            query(() -> Collections.singletonList(frame.session().report().daily(date)), true);
        }
    }

    private final class PRefresh implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            final LocalDate date;
            try {
                date = parseDate(dateField.getText(), "统计日");
            } catch (IllegalArgumentException ex) {
                showProblem(ex.getMessage());
                return;
            }
            query(() -> Collections.singletonList(frame.session().report().refresh(date)), true);
        }
    }

    private final class PRange implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            final LocalDate from;
            final LocalDate to;
            try {
                from = parseDate(fromField.getText(), "开始日期");
                to = parseDate(toField.getText(), "结束日期");
            } catch (IllegalArgumentException ex) {
                showProblem(ex.getMessage());
                return;
            }
            query(() -> frame.session().report().range(from, to), true);
        }
    }

    private final class PAll implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            query(() -> frame.session().report().all(), true);
        }
    }

    private static final class PReportTable extends DefaultTableModel {
        private PReportTable() {
            super(new String[] {"日期", "入库", "取件", "超时", "异常", "代取"}, 0);
        }

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    }
}