package presentation;
import acquaintance.IAExceptionRecord;
import acquaintance.IAParcel;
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
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.DefaultTableModel;
/**
 * 工作人员登记破损或丢失。可登记列表和规则都向 {@code CDamageLost} 询问。
 */
final class PStaffDamagePanel extends JPanel implements PStaffReloadable {
    private final PShellFrame frame;
    private final CActor actor;
    private final JTextField trackingField = new JTextField(22);
    private final JTextField descriptionField = new JTextField(22);
    private final JTextArea result = new JTextArea(4, 40);
    private final PCandidateTable model = new PCandidateTable();
    private final JTable table = new JTable(model);
    private final JButton refreshButton = new JButton("刷新可登记");
    private final JButton damagedButton = new JButton("登记破损");
    private final JButton lostButton = new JButton("登记丢失");
    PStaffDamagePanel(PShellFrame frame, CActor actor) {
        super(new BorderLayout());
        this.frame = frame;
        this.actor = actor;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(8, 4, 4, 4));
        add(buildForm(), BorderLayout.NORTH);
        add(buildTable(), BorderLayout.CENTER);
        add(buildBar(), BorderLayout.SOUTH);
        table.getSelectionModel().addListSelectionListener(new PPickRow());
        reloadQuiet();
    }
    @Override
    public void reloadQuiet() {
        refresh(false);
    }
    private JPanel buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints grid = new GridBagConstraints();
        grid.anchor = GridBagConstraints.WEST;
        grid.insets = new Insets(4, 0, 4, 12);
        addRow(form, grid, 0, "运单号", trackingField);
        addRow(form, grid, 1, "说明", descriptionField);
        JLabel hint = new JLabel("只能登记「已入库」「待取」或「超时」的包裹。成功后状态改为「异常」，并给学生发一封异常通知。演示可用 YT2102。");
        hint.setForeground(PShellFrame.MUTED);
        hint.setFont(PShellFrame.uiFont(Font.PLAIN, 13));
        grid.gridx = 0;
        grid.gridy = 2;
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
        table.setPreferredScrollableViewportSize(new Dimension(480, 120));
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(0xD9D3C7)), "可登记包裹"));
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
        result.setText("从列表中选择一件，填写说明后按「登记破损」或「登记丢失」。");
        JScrollPane message = new JScrollPane(result);
        message.setBorder(BorderFactory.createLineBorder(new Color(0xD9D3C7)));
        message.setPreferredSize(new Dimension(480, 90));
        refreshButton.addActionListener(new PRefresh());
        damagedButton.addActionListener(new PSubmit(false));
        lostButton.addActionListener(new PSubmit(true));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        actions.add(refreshButton);
        actions.add(damagedButton);
        actions.add(lostButton);
        JPanel bar = new JPanel(new BorderLayout(0, 8));
        bar.setOpaque(false);
        bar.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        bar.add(message, BorderLayout.CENTER);
        bar.add(actions, BorderLayout.SOUTH);
        return bar;
    }
    private void refresh(boolean announce) {
        setBusy(true);
        new PCall<String[][]>(
                this::loadRows,
                rows -> showRows(rows, announce),
                PStaffDamagePanel.this::showProblem).execute();
    }
    private String[][] loadRows() {
        return rowsOf(frame.session().damageLost().candidates());
    }
    private String[][] rowsOf(List<IAParcel> parcels) {
        String[][] rows = new String[parcels.size()][3];
        for (int index = 0; index < parcels.size(); index++) {
            IAParcel parcel = parcels.get(index);
            rows[index][0] = parcel.getTrackingNo();
            rows[index][1] = parcel.getState() == null ? "" : parcel.getState().label();
            rows[index][2] = frame.session().shelf().codeOf(parcel.getShelfId());
        }
        return rows;
    }
    private void showRows(String[][] rows, boolean announce) {
        model.setRowCount(0);
        for (String[] row : rows) {
            model.addRow(row);
        }
        setBusy(false);
        if (!announce) {
            return;
        }
        result.setForeground(PShellFrame.INK);
        if (rows.length == 0) {
            result.setText("当前没有可以登记破损或丢失的包裹。");
        } else {
            result.setText("当前有 " + rows.length + " 件可以登记破损或丢失。");
        }
        result.setCaretPosition(0);
    }
    private void showProblem(String message) {
        setBusy(false);
        result.setForeground(PShellFrame.NOT_READY);
        result.setText(message);
        result.setCaretPosition(0);
    }
    private void setBusy(boolean busy) {
        refreshButton.setEnabled(!busy);
        damagedButton.setEnabled(!busy);
        lostButton.setEnabled(!busy);
        trackingField.setEnabled(!busy);
        descriptionField.setEnabled(!busy);
    }
    private final class PPickRow implements ListSelectionListener {
        @Override
        public void valueChanged(ListSelectionEvent event) {
            if (event.getValueIsAdjusting()) {
                return;
            }
            int row = table.getSelectedRow();
            if (row >= 0) {
                Object tracking = model.getValueAt(row, 0);
                trackingField.setText(tracking == null ? "" : tracking.toString());
            }
        }
    }
    private final class PRefresh implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            refresh(true);
        }
    }
    private final class PSubmit implements ActionListener {
        private final boolean lost;
        private PSubmit(boolean lost) {
            this.lost = lost;
        }
        @Override
        public void actionPerformed(ActionEvent event) {
            String tracking = trackingField.getText();
            String description = descriptionField.getText();
            setBusy(true);
            result.setForeground(PShellFrame.INK);
            new PCall<String>(() -> {
                IAExceptionRecord record = lost
                        ? frame.session().damageLost().reportLost(actor.id(), tracking, description)
                        : frame.session().damageLost().reportDamaged(actor.id(), tracking, description);
                String kind = record.getKind() == null ? (lost ? "丢失" : "破损") : record.getKind().label();
                return "已登记「" + kind + "」。运单号 " + tracking + "，状态改为「异常」，已向收件学生发送异常通知。";
            }, message -> {
                result.setForeground(PShellFrame.INK);
                result.setText(message);
                result.setCaretPosition(0);
                refresh(false);
            }, PStaffDamagePanel.this::showProblem).execute();
        }
    }
    private static final class PCandidateTable extends DefaultTableModel {
        private PCandidateTable() {
            super(new String[] {"运单号", "状态", "货架"}, 0);
        }
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    }
}
