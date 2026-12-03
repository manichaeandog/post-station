package presentation;

import acquaintance.IANotice;
import acquaintance.IAParcel;
import acquaintance.IAProxyRequest;
import control.CActor;
import java.util.ArrayList;
import java.util.List;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * 工作人员页。办理页保留入库、上架、取件码、到件通知、超时和代取审核；
 * 另设批量入库、拦截退回、破损丢失、审计查询和日报页签。每一步都把判断交给控制层。
 */
final class PStaffPanel extends JPanel {
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final PShellFrame frame;
    private final CActor actor;
    private final String readyMessage;
    private final JTextField trackingField = new JTextField(22);
    private final JTextField studentField = new JTextField(22);
    private final JTextField carrierField = new JTextField(22);
    private final JTextField shelfField = new JTextField(22);
    private final JTextField weightField = new JTextField(22);
    private final JTextArea result = new JTextArea(5, 40);
    private final POverdueTable overdueModel = new POverdueTable();
    private final JTable overdueTable = new JTable(overdueModel);
    private final PProxyTable proxyModel = new PProxyTable();
    private final JTable proxyTable = new JTable(proxyModel);
    private final List<Long> proxyIds = new ArrayList<Long>();
    private boolean proxyArmed;
    private final JButton inboundButton = new JButton("入库");
    private final JButton shelfButton = new JButton("上架");
    private final JButton codeButton = new JButton("生成取件码");
    private final JButton noticeButton = new JButton("发送到件通知");
    private final JButton overdueButton = new JButton("检查超时");
    private final JButton listOverdueButton = new JButton("查看已超时");
    private final JButton approveProxyButton = new JButton("通过代取");
    private final JButton rejectProxyButton = new JButton("拒绝代取");
    private final JButton refreshProxyButton = new JButton("刷新待审");
    private final JButton leaveButton = new JButton("退出");

    PStaffPanel(PShellFrame frame, CActor actor, String readyMessage) {
        super(new BorderLayout());
        this.frame = frame;
        this.actor = actor;
        this.readyMessage = readyMessage;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(16, 28, 16, 28));
        JPanel handle = new JPanel(new BorderLayout());
        handle.setOpaque(false);
        handle.add(buildForm(), BorderLayout.NORTH);
        handle.add(buildResult(), BorderLayout.CENTER);
        handle.add(buildActions(), BorderLayout.SOUTH);
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("办理", handle);
        tabs.addTab("批量入库", new PStaffBatchPanel(frame, actor));
        tabs.addTab("拦截退回", new PStaffInterceptPanel(frame, actor));
        tabs.addTab("破损丢失", new PStaffDamagePanel(frame, actor));
        tabs.addTab("审计查询", new PStaffAuditPanel(frame, actor));
        tabs.addTab("日报报表", new PStaffReportPanel(frame, actor));
        tabs.addChangeListener(event -> {
            Component selected = tabs.getSelectedComponent();
            if (selected instanceof PStaffReloadable) {
                ((PStaffReloadable) selected).reloadQuiet();
            }
        });
        add(tabs, BorderLayout.CENTER);
        refreshOverdue(false);
    }

    private JPanel buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints grid = new GridBagConstraints();
        grid.anchor = GridBagConstraints.WEST;
        grid.insets = new Insets(4, 0, 4, 12);
        addRow(form, grid, 0, "运单号", trackingField);
        addRow(form, grid, 1, "学号", studentField);
        addRow(form, grid, 2, "快递公司", carrierField);
        addRow(form, grid, 3, "货架编号", shelfField);
        addRow(form, grid, 4, "重量（克，可空）", weightField);

        JLabel hint = new JLabel("顺序：入库 → 上架 → 生成取件码 → 发送到件通知。示例运单 YT1001，学号 20210001，快递公司 顺丰，货架 A-01。检查超时不改未到期的包裹。");
        hint.setForeground(PShellFrame.MUTED);
        hint.setFont(PShellFrame.uiFont(Font.PLAIN, 13));
        grid.gridx = 0;
        grid.gridy = 5;
        grid.gridwidth = 2;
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

    private JPanel buildResult() {
        result.setEditable(false);
        result.setLineWrap(true);
        result.setWrapStyleWord(true);
        result.setFont(PShellFrame.uiFont(Font.PLAIN, 15));
        result.setForeground(PShellFrame.INK);
        result.setBackground(Color.WHITE);
        result.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        result.setText("填写运单号后按顺序操作。上架、取件码和通知只使用运单号和货架编号，会重新读取这件包裹。");
        JScrollPane message = new JScrollPane(result);
        message.setBorder(BorderFactory.createLineBorder(new Color(0xD9D3C7)));

        overdueTable.setRowHeight(26);
        overdueTable.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        overdueTable.getTableHeader().setReorderingAllowed(false);
        overdueTable.setPreferredScrollableViewportSize(new java.awt.Dimension(480, 72));
        JScrollPane listed = new JScrollPane(overdueTable);
        listed.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(0xD9D3C7)), "已超时包裹"));

        proxyTable.setRowHeight(26);
        proxyTable.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        proxyTable.getTableHeader().setReorderingAllowed(false);
        proxyTable.setPreferredScrollableViewportSize(new java.awt.Dimension(480, 72));
        JScrollPane proxyScroll = new JScrollPane(proxyTable);
        proxyScroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(0xD9D3C7)), "待审代取"));
        approveProxyButton.addActionListener(new PApproveProxy());
        rejectProxyButton.addActionListener(new PRejectProxy());
        refreshProxyButton.addActionListener(new PRefreshProxy());
        JPanel proxyActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        proxyActions.setOpaque(false);
        proxyActions.add(approveProxyButton);
        proxyActions.add(rejectProxyButton);
        proxyActions.add(refreshProxyButton);
        Dimension proxyButtons = proxyActions.getPreferredSize();
        proxyActions.setMaximumSize(new Dimension(Integer.MAX_VALUE, proxyButtons.height + 4));

        JPanel lists = new JPanel();
        lists.setOpaque(false);
        lists.setLayout(new BoxLayout(lists, BoxLayout.Y_AXIS));
        listed.setAlignmentX(Component.LEFT_ALIGNMENT);
        proxyScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        proxyActions.setAlignmentX(Component.LEFT_ALIGNMENT);
        lists.add(listed);
        lists.add(Box.createVerticalStrut(8));
        lists.add(proxyScroll);
        lists.add(Box.createVerticalStrut(4));
        lists.add(proxyActions);

        JPanel center = new JPanel(new BorderLayout(0, 8));
        center.setOpaque(false);
        center.setBorder(BorderFactory.createEmptyBorder(12, 0, 8, 0));
        center.add(message, BorderLayout.CENTER);
        center.add(lists, BorderLayout.SOUTH);
        return center;
    }

    private JPanel buildActions() {
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        inboundButton.addActionListener(new PInbound());
        shelfButton.addActionListener(new PShelf());
        codeButton.addActionListener(new PCode());
        noticeButton.addActionListener(new PNotice());
        overdueButton.addActionListener(new POverdue());
        listOverdueButton.addActionListener(new PListOverdue());
        leaveButton.addActionListener(new PLeave());
        actions.add(inboundButton);
        actions.add(shelfButton);
        actions.add(codeButton);
        actions.add(noticeButton);
        actions.add(overdueButton);
        actions.add(listOverdueButton);
        actions.add(leaveButton);
        return actions;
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
        inboundButton.setEnabled(!busy);
        shelfButton.setEnabled(!busy);
        codeButton.setEnabled(!busy);
        noticeButton.setEnabled(!busy);
        overdueButton.setEnabled(!busy);
        listOverdueButton.setEnabled(!busy);
        approveProxyButton.setEnabled(!busy);
        rejectProxyButton.setEnabled(!busy);
        refreshProxyButton.setEnabled(!busy);
        leaveButton.setEnabled(!busy);
    }

    private final class PInbound implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            String tracking = trackingField.getText();
            String studentNo = studentField.getText();
            String carrier = carrierField.getText();
            String weightText = weightField.getText().trim();
            final Integer weight;
            if (weightText.isEmpty()) {
                weight = null;
            } else {
                try {
                    weight = Integer.valueOf(weightText);
                } catch (NumberFormatException ex) {
                    showProblem("重量请填写整数克数。");
                    return;
                }
            }
            run(() -> {
                IAParcel parcel = frame.session().inbound()
                        .receive(actor.id(), tracking, studentNo, carrier, weight, null);
                return "已入库。运单号 " + parcel.getTrackingNo()
                        + "，状态「" + parcel.getState().label() + "」。还没有货架和取件码。";
            });
        }
    }

    private final class PShelf implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            String tracking = trackingField.getText();
            String shelfCode = shelfField.getText();
            run(() -> {
                IAParcel parcel = frame.session().shelf().assign(tracking, shelfCode);
                return "已上架。运单号 " + parcel.getTrackingNo()
                        + "，货架 " + frame.session().shelf().codeOf(parcel.getShelfId())
                        + "，状态仍为「" + parcel.getState().label() + "」。";
            });
        }
    }

    private final class PCode implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            String tracking = trackingField.getText();
            run(() -> {
                IAParcel parcel = frame.session().pickupCode().issue(tracking);
                String due = parcel.getDueAt() == null ? "尽快" : WHEN.format(parcel.getDueAt());
                return "已生成取件码 " + parcel.getPickupCode()
                        + "。状态「" + parcel.getState().label() + "」，请在 " + due + " 前领取。";
            });
        }
    }

    private final class PNotice implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            String tracking = trackingField.getText();
            run(() -> {
                IANotice notice = frame.session().notice().sendArrival(tracking);
                return "已发送到件通知。\n\n" + notice.getBody();
            });
        }
    }

    private void refreshOverdue(boolean announce) {
        setBusy(true);
        new PCall<POverdueRows>(
                this::loadOverdueRows,
                rows -> showOverdue(rows, announce),
                this::showProblem).execute();
    }

    private POverdueRows loadOverdueRows() {
        return rowsOf(frame.session().overdue().overdueParcels());
    }

    private POverdueRows rowsOf(List<IAParcel> parcels) {
        String[][] rows = new String[parcels.size()][4];
        for (int index = 0; index < parcels.size(); index++) {
            IAParcel parcel = parcels.get(index);
            rows[index][0] = parcel.getTrackingNo();
            rows[index][1] = parcel.getState() == null ? "" : parcel.getState().label();
            rows[index][2] = frame.session().shelf().codeOf(parcel.getShelfId());
            rows[index][3] = parcel.getDueAt() == null ? "" : WHEN.format(parcel.getDueAt());
        }
        return new POverdueRows(rows);
    }

    private void showOverdue(POverdueRows loaded, boolean announce) {
        fillOverdue(loaded);
        if (!proxyArmed) {
            proxyArmed = true;
            refreshProxy(false);
            return;
        }
        setBusy(false);
        if (!announce) {
            return;
        }
        result.setForeground(PShellFrame.INK);
        if (loaded.rows.length == 0) {
            result.setText("当前没有状态为「超时」的包裹。");
        } else {
            result.setText("当前有 " + loaded.rows.length + " 件状态为「超时」的包裹，见下方列表。");
        }
        result.setCaretPosition(0);
    }

    private void fillOverdue(POverdueRows loaded) {
        overdueModel.setRowCount(0);
        for (String[] row : loaded.rows) {
            overdueModel.addRow(row);
        }
    }

    private final class POverdue implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            String tracking = trackingField.getText();
            setBusy(true);
            result.setForeground(PShellFrame.INK);
            new PCall<POverdueResult>(
                    () -> checkOverdue(tracking),
                    PStaffPanel.this::showChecked,
                    PStaffPanel.this::showProblem).execute();
        }

        private POverdueResult checkOverdue(String tracking) {
            String message;
            if (tracking == null || tracking.trim().isEmpty()) {
                message = describe(frame.session().overdue().remindDue());
            } else {
                IAParcel parcel = frame.session().overdue().remind(tracking);
                message = "已标为超时。运单号 " + parcel.getTrackingNo() + "，已发送超时通知。";
            }
            return new POverdueResult(message, rowsOf(frame.session().overdue().overdueParcels()));
        }

        private String describe(List<IAParcel> reminded) {
            if (reminded.isEmpty()) {
                return "没有已过应取时间的待取包裹。没有改状态，也没有发新通知。";
            }
            StringBuilder text = new StringBuilder("已把 " + reminded.size() + " 件包裹标为「超时」，并各发一封超时通知。");
            for (IAParcel parcel : reminded) {
                text.append('\n').append(parcel.getTrackingNo());
            }
            return text.toString();
        }
    }

    private void showChecked(POverdueResult checked) {
        fillOverdue(checked.rows);
        showOk(checked.message);
    }

    private final class PListOverdue implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            refreshOverdue(true);
        }
    }

    private void refreshProxy(boolean announce) {
        setBusy(true);
        new PCall<PProxyRows>(
                this::loadProxyRows,
                rows -> showProxy(rows, announce),
                this::showProblem).execute();
    }

    private PProxyRows loadProxyRows() {
        List<IAProxyRequest> pending = frame.session().proxy().pendingReviews();
        String[][] rows = new String[pending.size()][4];
        long[] ids = new long[pending.size()];
        int count = 0;
        for (IAProxyRequest request : pending) {
            if (request.getId() == null) {
                continue;
            }
            ids[count] = request.getId().longValue();
            rows[count][0] = String.valueOf(request.getId().longValue());
            rows[count][1] = request.getReason() == null ? "" : request.getReason();
            rows[count][2] = request.getStatus() == null ? "" : request.getStatus().label();
            rows[count][3] = request.getRequestedAt() == null ? "" : WHEN.format(request.getRequestedAt());
            count++;
        }
        if (count != rows.length) {
            String[][] trimmed = new String[count][4];
            long[] trimmedIds = new long[count];
            System.arraycopy(rows, 0, trimmed, 0, count);
            System.arraycopy(ids, 0, trimmedIds, 0, count);
            rows = trimmed;
            ids = trimmedIds;
        }
        return new PProxyRows(rows, ids);
    }

    private void showProxy(PProxyRows loaded, boolean announce) {
        fillProxy(loaded);
        setBusy(false);
        if (!announce) {
            return;
        }
        result.setForeground(PShellFrame.INK);
        if (loaded.rows.length == 0) {
            result.setText("当前没有状态为「待审」的代取申请。");
        } else {
            result.setText("当前有 " + loaded.rows.length + " 份状态为「待审」的代取申请，见下方列表。");
        }
        result.setCaretPosition(0);
    }

    private void fillProxy(PProxyRows loaded) {
        proxyModel.setRowCount(0);
        proxyIds.clear();
        for (int index = 0; index < loaded.rows.length; index++) {
            proxyModel.addRow(loaded.rows[index]);
            proxyIds.add(Long.valueOf(loaded.ids[index]));
        }
    }

    private void reviewProxy(boolean approve) {
        int row = proxyTable.getSelectedRow();
        if (row < 0 || row >= proxyIds.size()) {
            showProblem("请先在待审代取列表里选择一份申请。");
            return;
        }
        long requestId = proxyIds.get(row).longValue();
        setBusy(true);
        result.setForeground(PShellFrame.INK);
        new PCall<PProxyResult>(
                () -> decideProxy(approve, requestId),
                this::showProxyDecision,
                this::showProblem).execute();
    }

    private PProxyResult decideProxy(boolean approve, long requestId) {
        IAProxyRequest request = approve
                ? frame.session().proxy().approve(actor.id(), requestId)
                : frame.session().proxy().reject(actor.id(), requestId);
        String state = request.getStatus() == null ? "" : request.getStatus().label();
        String message = approve
                ? "已通过代取申请。状态「" + state + "」。已给代取学生发送系统通知。"
                : "已拒绝代取申请。状态「" + state + "」。";
        return new PProxyResult(message, loadProxyRows());
    }

    private void showProxyDecision(PProxyResult decided) {
        fillProxy(decided.rows);
        showOk(decided.message);
    }

    private final class PApproveProxy implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            reviewProxy(true);
        }
    }

    private final class PRejectProxy implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            reviewProxy(false);
        }
    }

    private final class PRefreshProxy implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            refreshProxy(true);
        }
    }

    private final class PLeave implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            frame.showLogin(readyMessage);
        }
    }

    private static final class POverdueTable extends DefaultTableModel {
        private POverdueTable() {
            super(new String[] {"运单号", "状态", "货架", "应取时间"}, 0);
        }

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    }

    private static final class POverdueRows {
        private final String[][] rows;

        private POverdueRows(String[][] rows) {
            this.rows = rows;
        }
    }

    private static final class POverdueResult {
        private final String message;
        private final POverdueRows rows;

        private POverdueResult(String message, POverdueRows rows) {
            this.message = message;
            this.rows = rows;
        }
    }

    private static final class PProxyTable extends DefaultTableModel {
        private PProxyTable() {
            super(new String[] {"编号", "说明", "状态", "申请时间"}, 0);
        }

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    }

    private static final class PProxyRows {
        private final String[][] rows;
        private final long[] ids;

        private PProxyRows(String[][] rows, long[] ids) {
            this.rows = rows;
            this.ids = ids;
        }
    }

    private static final class PProxyResult {
        private final String message;
        private final PProxyRows rows;

        private PProxyResult(String message, PProxyRows rows) {
            this.message = message;
            this.rows = rows;
        }
    }
}
