package presentation;
import acquaintance.IAParcel;
import control.CActor;
import control.CInboundItem;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
/**
 * 工作人员批量入库。表格中的一行对应一件包裹，判断交给 {@code CInbound.receiveBatch}。
 */
final class PStaffBatchPanel extends JPanel implements PStaffReloadable {
    private final PShellFrame frame;
    private final CActor actor;
    private final PBatchTable model = new PBatchTable();
    private final JTable table = new JTable(model);
    private final JTextArea result = new JTextArea(4, 40);
    private final JButton addButton = new JButton("添加一行");
    private final JButton removeButton = new JButton("删除选中行");
    private final JButton submitButton = new JButton("批量入库");
    PStaffBatchPanel(PShellFrame frame, CActor actor) {
        super(new BorderLayout());
        this.frame = frame;
        this.actor = actor;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(8, 4, 4, 4));
        for (int i = 0; i < 3; i++) {
            model.addEmptyRow();
        }
        add(buildHint(), BorderLayout.NORTH);
        add(buildTable(), BorderLayout.CENTER);
        add(buildBar(), BorderLayout.SOUTH);
    }
    @Override
    public void reloadQuiet() {
        // 批量入库以当前表格为准，不需要从仓储刷新。
    }
    private JLabel buildHint() {
        JLabel hint = new JLabel("每行一件：运单号、学号、快递公司必填，重量和备注可空。全部校验通过后才入库，任一失败整批都不改状态。演示可用尚未入库的运单号，例如 YT3001 起。");
        hint.setForeground(PShellFrame.MUTED);
        hint.setFont(PShellFrame.uiFont(Font.PLAIN, 13));
        hint.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        return hint;
    }
    private JScrollPane buildTable() {
        table.setRowHeight(26);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        table.setPreferredScrollableViewportSize(new Dimension(480, 140));
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(0xD9D3C7)), "入库清单"));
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
        result.setText("填好多行后按「批量入库」。同一运单不能在本批中重复，也不能已经在库中。");
        JScrollPane message = new JScrollPane(result);
        message.setBorder(BorderFactory.createLineBorder(new Color(0xD9D3C7)));
        message.setPreferredSize(new Dimension(480, 90));
        addButton.addActionListener(new PAddRow());
        removeButton.addActionListener(new PRemoveRow());
        submitButton.addActionListener(new PSubmit());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        actions.add(addButton);
        actions.add(removeButton);
        actions.add(submitButton);
        JPanel bar = new JPanel(new BorderLayout(0, 8));
        bar.setOpaque(false);
        bar.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        bar.add(message, BorderLayout.CENTER);
        bar.add(actions, BorderLayout.SOUTH);
        return bar;
    }
    private void run(PCall.PTask<String> task) {
        setBusy(true);
        result.setForeground(PShellFrame.INK);
        new PCall<String>(task, this::showOk, this::showProblem).execute();
    }
    private void showOk(String message) {
        setBusy(false);
        result.setForeground(PShellFrame.INK);
        result.setText(message);
        result.setCaretPosition(0);
    }
    private void showProblem(String message) {
        setBusy(false);
        result.setForeground(PShellFrame.NOT_READY);
        result.setText(message);
        result.setCaretPosition(0);
    }
    private void setBusy(boolean busy) {
        addButton.setEnabled(!busy);
        removeButton.setEnabled(!busy);
        submitButton.setEnabled(!busy);
        table.setEnabled(!busy);
    }
    private List<CInboundItem> itemsFromTable() {
        if (table.isEditing()) {
            table.getCellEditor().stopCellEditing();
        }
        List<CInboundItem> items = new ArrayList<CInboundItem>();
        for (int row = 0; row < model.getRowCount(); row++) {
            String tracking = textAt(row, 0);
            String studentNo = textAt(row, 1);
            String carrier = textAt(row, 2);
            String weightText = textAt(row, 3);
            String remark = textAt(row, 4);
            if (tracking.isEmpty() && studentNo.isEmpty() && carrier.isEmpty()
                    && weightText.isEmpty() && remark.isEmpty()) {
                continue;
            }
            Integer weight = null;
            if (!weightText.isEmpty()) {
                try {
                    weight = Integer.valueOf(weightText);
                } catch (NumberFormatException ex) {
                    throw new NumberFormatException("第 " + (row + 1) + " 行的重量请填写整数克数。");
                }
            }
            items.add(new CInboundItem(tracking, studentNo, carrier, weight,
                    remark.isEmpty() ? null : remark));
        }
        return items;
    }
    private String textAt(int row, int column) {
        Object value = model.getValueAt(row, column);
        return value == null ? "" : value.toString().trim();
    }
    private final class PAddRow implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            model.addEmptyRow();
        }
    }
    private final class PRemoveRow implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            int row = table.getSelectedRow();
            if (row < 0) {
                showProblem("请先选中要删除的行。");
                return;
            }
            if (table.isEditing()) {
                table.getCellEditor().stopCellEditing();
            }
            model.removeRow(row);
        }
    }
    private final class PSubmit implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            final List<CInboundItem> items;
            try {
                items = itemsFromTable();
            } catch (NumberFormatException ex) {
                showProblem(ex.getMessage());
                return;
            }
            run(() -> {
                List<IAParcel> created = frame.session().inbound().receiveBatch(actor.id(), items);
                StringBuilder text = new StringBuilder();
                text.append("已批量入库 ").append(created.size()).append(" 件，状态均为「已入库」，还没有货架和取件码。");
                for (IAParcel parcel : created) {
                    text.append("\n").append(parcel.getTrackingNo());
                }
                return text.toString();
            });
        }
    }
    private static final class PBatchTable extends DefaultTableModel {
        private PBatchTable() {
            super(new String[] {"运单号", "学号", "快递公司", "重量（克，可空）", "备注（可空）"}, 0);
        }
        private void addEmptyRow() {
            addRow(new Object[] {"", "", "", "", ""});
        }
    }
}
