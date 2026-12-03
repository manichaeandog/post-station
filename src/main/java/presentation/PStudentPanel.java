package presentation;

import acquaintance.IANotice;
import acquaintance.IANoticeKind;
import acquaintance.IAParcel;
import acquaintance.IAProxyRequest;
import control.CActor;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * 学生核销自己的待取包裹，并办理代取。
 * 可核销列表只来自控制层的待取查询。别人的包裹、超时包裹和待我代取的申请都不进这张表。
 */
final class PStudentPanel extends JPanel {
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final PShellFrame frame;
    private final CActor actor;
    private final String readyMessage;
    private final PPendingTable tableModel = new PPendingTable();
    private final JTable table = new JTable(tableModel);
    private final JTextArea notices = new JTextArea();
    private final JTextField codeField = new JTextField(10);
    private final JLabel feedback = new JLabel(" ");
    private final JButton refreshButton = new JButton("刷新");
    private final JButton checkoutButton = new JButton("核销");
    private final JButton leaveButton = new JButton("退出");

    private final JTextField proxyTrackingField = new JTextField(16);
    private final JTextField proxyStudentField = new JTextField(16);
    private final JTextField proxyReasonField = new JTextField(16);
    private final JTextField proxyCodeField = new JTextField(10);
    private final PRequestTable mineModel = new PRequestTable(new String[] {"运单号", "状态", "说明", "申请时间"});
    private final PRequestTable assignModel = new PRequestTable(new String[] {"运单号", "状态", "说明", "申请时间"});
    private final JTable mineTable = new JTable(mineModel);
    private final JTable assignTable = new JTable(assignModel);
    private final List<Long> mineIds = new ArrayList<Long>();
    private final List<Long> assignIds = new ArrayList<Long>();
    private final JLabel proxyFeedback = new JLabel(" ");
    private final JButton applyButton = new JButton("提交代取");
    private final JButton cancelButton = new JButton("取消所选申请");
    private final JButton completeButton = new JButton("完成代取");
    private final JButton proxyRefreshButton = new JButton("刷新");
    private final JButton proxyLeaveButton = new JButton("退出");

    PStudentPanel(PShellFrame frame, CActor actor, String readyMessage) {
        super(new BorderLayout());
        this.frame = frame;
        this.actor = actor;
        this.readyMessage = readyMessage;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(12, 28, 12, 28));
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("取件核销", buildPickup());
        tabs.addTab("代取", buildProxy());
        add(tabs, BorderLayout.CENTER);
        reload(true, true);
    }

    private JPanel buildPickup() {
        table.setRowHeight(28);
        table.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        table.setPreferredScrollableViewportSize(new java.awt.Dimension(480, 120));
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(0xD9D3C7)), "待取包裹（可核销）"));

        notices.setEditable(false);
        notices.setLineWrap(true);
        notices.setWrapStyleWord(true);
        notices.setFont(PShellFrame.uiFont(Font.PLAIN, 15));
        notices.setForeground(PShellFrame.INK);
        notices.setBackground(Color.WHITE);
        notices.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        notices.setRows(8);
        JScrollPane noticeScroll = new JScrollPane(notices);
        noticeScroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(0xD9D3C7)), "通知（到件 / 超时 / 系统）"));
        noticeScroll.setPreferredSize(new java.awt.Dimension(480, 220));
        noticeScroll.setMinimumSize(new java.awt.Dimension(200, 140));

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tableScroll, noticeScroll);
        split.setResizeWeight(0.32);
        split.setDividerLocation(0.32);
        split.setOpaque(false);
        split.setBorder(BorderFactory.createEmptyBorder());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setOpaque(false);
        JLabel caption = new JLabel("取件码");
        caption.setForeground(PShellFrame.INK);
        feedback.setForeground(PShellFrame.NOT_READY);
        refreshButton.addActionListener(new PRefresh());
        checkoutButton.addActionListener(new PCheckout());
        leaveButton.addActionListener(new PLeave());
        codeField.addActionListener(new PCheckout());
        buttons.add(refreshButton);
        buttons.add(caption);
        buttons.add(codeField);
        buttons.add(checkoutButton);
        buttons.add(leaveButton);

        JPanel bar = new JPanel(new BorderLayout(0, 6));
        bar.setOpaque(false);
        bar.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        bar.add(feedback, BorderLayout.NORTH);
        bar.add(buttons, BorderLayout.SOUTH);

        JPanel page = new JPanel(new BorderLayout());
        page.setOpaque(false);
        page.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        page.add(split, BorderLayout.CENTER);
        page.add(bar, BorderLayout.SOUTH);
        return page;
    }

    private JPanel buildProxy() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints grid = new GridBagConstraints();
        grid.anchor = GridBagConstraints.WEST;
        grid.insets = new Insets(4, 0, 4, 12);
        addRow(form, grid, 0, "运单号", proxyTrackingField);
        addRow(form, grid, 1, "代取学号", proxyStudentField);
        addRow(form, grid, 2, "说明", proxyReasonField);
        JLabel hint = new JLabel("只能为自己的待取包裹申请。是否接受、能否取消，都由系统判断。");
        hint.setForeground(PShellFrame.MUTED);
        hint.setFont(PShellFrame.uiFont(Font.PLAIN, 13));
        grid.gridx = 0;
        grid.gridy = 3;
        grid.gridwidth = 2;
        form.add(hint, grid);

        prepare(mineTable);
        prepare(assignTable);
        JScrollPane mineScroll = new JScrollPane(mineTable);
        mineScroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(0xD9D3C7)), "我提交的申请"));
        JScrollPane assignScroll = new JScrollPane(assignTable);
        assignScroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(0xD9D3C7)), "待我代取（已通过）"));
        JSplitPane lists = new JSplitPane(JSplitPane.VERTICAL_SPLIT, mineScroll, assignScroll);
        lists.setResizeWeight(0.5);
        lists.setOpaque(false);
        lists.setBorder(BorderFactory.createEmptyBorder());

        proxyFeedback.setForeground(PShellFrame.MUTED);
        applyButton.addActionListener(new PApply());
        cancelButton.addActionListener(new PCancel());
        completeButton.addActionListener(new PComplete());
        proxyRefreshButton.addActionListener(new PProxyRefresh());
        proxyLeaveButton.addActionListener(new PLeave());
        JLabel codeCaption = new JLabel("取件码");
        codeCaption.setForeground(PShellFrame.INK);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(applyButton);
        buttons.add(cancelButton);
        buttons.add(proxyRefreshButton);
        buttons.add(proxyLeaveButton);
        buttons.add(codeCaption);
        buttons.add(proxyCodeField);
        buttons.add(completeButton);
        JLabel codeHint = new JLabel("完成代取前，先在「待我代取」里选中申请。取件码见系统通知。");
        codeHint.setForeground(PShellFrame.MUTED);
        codeHint.setFont(PShellFrame.uiFont(Font.PLAIN, 13));

        JPanel bar = new JPanel(new BorderLayout(0, 4));
        bar.setOpaque(false);
        bar.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        bar.add(proxyFeedback, BorderLayout.NORTH);
        bar.add(codeHint, BorderLayout.CENTER);
        bar.add(buttons, BorderLayout.SOUTH);

        JPanel page = new JPanel(new BorderLayout(0, 8));
        page.setOpaque(false);
        page.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        page.add(form, BorderLayout.NORTH);
        page.add(lists, BorderLayout.CENTER);
        page.add(bar, BorderLayout.SOUTH);
        return page;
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

    private static void prepare(JTable requests) {
        requests.setRowHeight(26);
        requests.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        requests.getTableHeader().setReorderingAllowed(false);
        requests.setPreferredScrollableViewportSize(new java.awt.Dimension(480, 90));
    }

    private void reload(boolean replaceFeedback, boolean thenProxy) {
        String keep = selectedTracking();
        setBusy(true);
        if (replaceFeedback) {
            feedback.setForeground(PShellFrame.MUTED);
            feedback.setText(" ");
        }
        new PCall<PDesk>(
                this::loadDesk,
                desk -> {
                    applyDesk(desk, keep, replaceFeedback);
                    if (thenProxy) {
                        refreshProxy(false);
                    }
                },
                message -> {
                    setBusy(false);
                    feedback.setForeground(PShellFrame.NOT_READY);
                    feedback.setText(message);
                }).execute();
    }

    private PDesk loadDesk() {
        List<IAParcel> pending = frame.session().checkout().pending(actor.id());
        String[][] rows = new String[pending.size()][3];
        for (int index = 0; index < pending.size(); index++) {
            IAParcel parcel = pending.get(index);
            rows[index][0] = parcel.getTrackingNo();
            rows[index][1] = parcel.getState() == null ? "" : parcel.getState().label();
            rows[index][2] = frame.session().shelf().codeOf(parcel.getShelfId());
        }
        StringBuilder body = new StringBuilder();
        boolean overdueNotice = false;
        for (IANotice notice : frame.session().notice().forStudent(actor.id())) {
            if (notice.getKind() == IANoticeKind.OVERDUE) {
                overdueNotice = true;
            }
            if (body.length() > 0) {
                body.append("\n\n");
            }
            String kind = notice.getKind() == null ? "通知" : notice.getKind().label();
            body.append("【").append(kind).append("】").append(notice.getTitle()).append('\n').append(notice.getBody());
        }
        if (body.length() == 0) {
            body.append("还没有通知。");
        }
        return new PDesk(rows, body.toString(), overdueNotice);
    }

    private void applyDesk(PDesk desk, String keep, boolean replaceFeedback) {
        setBusy(false);
        tableModel.setRowCount(0);
        for (String[] row : desk.rows) {
            tableModel.addRow(row);
        }
        notices.setText(desk.notices);
        notices.setCaretPosition(0);
        if (replaceFeedback && desk.rows.length == 0) {
            feedback.setForeground(PShellFrame.MUTED);
            if (desk.overdueNotice) {
                feedback.setText("没有可核销的待取包裹。超时包裹不能在这里核销，请看下方通知。");
            } else {
                feedback.setText("没有待取包裹。");
            }
        }
        if (tableModel.getRowCount() == 0) {
            return;
        }
        for (int row = 0; row < tableModel.getRowCount(); row++) {
            if (tableModel.getValueAt(row, 0).equals(keep)) {
                table.setRowSelectionInterval(row, row);
                return;
            }
        }
        table.setRowSelectionInterval(0, 0);
    }

    private void checkout() {
        int row = table.getSelectedRow();
        if (row < 0) {
            feedback.setForeground(PShellFrame.NOT_READY);
            feedback.setText("请先在待取列表里选择一件包裹。");
            return;
        }
        String tracking = String.valueOf(tableModel.getValueAt(row, 0));
        String code = codeField.getText();
        setBusy(true);
        new PCall<String>(
                () -> {
                    IAParcel parcel = frame.session().checkout().checkout(actor.id(), tracking, code);
                    return "已取走。运单号 " + parcel.getTrackingNo()
                            + "，状态「" + parcel.getState().label() + "」。";
                },
                message -> {
                    codeField.setText("");
                    feedback.setForeground(PShellFrame.READY);
                    feedback.setText(message);
                    reload(false, true);
                },
                message -> {
                    setBusy(false);
                    feedback.setForeground(PShellFrame.NOT_READY);
                    feedback.setText(message);
                }).execute();
    }

    private void refreshProxy(boolean announce) {
        setBusy(true);
        new PCall<PProxyDesk>(
                this::loadProxy,
                desk -> showProxy(desk, announce),
                message -> {
                    setBusy(false);
                    proxyFeedback.setForeground(PShellFrame.NOT_READY);
                    proxyFeedback.setText(message);
                }).execute();
    }

    private PProxyDesk loadProxy() {
        List<IAParcel> pending = frame.session().checkout().pending(actor.id());
        List<IANotice> notes = frame.session().notice().forStudent(actor.id());
        List<Long> submitted = new ArrayList<Long>();
        List<Long> assigned = new ArrayList<Long>();
        String[][] mineRows = rowsOf(frame.session().proxy().forRequester(actor.id()), pending, notes, submitted);
        String[][] assignRows = rowsOf(frame.session().proxy().approvedForProxy(actor.id()), pending, notes, assigned);
        return new PProxyDesk(mineRows, assignRows, submitted, assigned);
    }

    private String[][] rowsOf(List<IAProxyRequest> requests, List<IAParcel> pending, List<IANotice> notes,
            List<Long> ids) {
        String[][] rows = new String[requests.size()][4];
        ids.clear();
        int count = 0;
        for (IAProxyRequest request : requests) {
            if (request.getId() == null || request.getParcelId() == null) {
                continue;
            }
            rows[count][0] = trackingFor(request.getParcelId().longValue(), pending, notes);
            rows[count][1] = request.getStatus() == null ? "" : request.getStatus().label();
            rows[count][2] = request.getReason() == null ? "" : request.getReason();
            rows[count][3] = request.getRequestedAt() == null ? "" : WHEN.format(request.getRequestedAt());
            ids.add(request.getId());
            count++;
        }
        if (count == rows.length) {
            return rows;
        }
        String[][] trimmed = new String[count][4];
        System.arraycopy(rows, 0, trimmed, 0, count);
        return trimmed;
    }

    private void showProxy(PProxyDesk desk, boolean announce) {
        fill(mineModel, mineIds, desk.mine, desk.mineIds);
        fill(assignModel, assignIds, desk.assigned, desk.assignIds);
        setBusy(false);
        if (!announce) {
            return;
        }
        proxyFeedback.setForeground(PShellFrame.MUTED);
        proxyFeedback.setText("我提交 " + desk.mine.length + " 份，待我代取 " + desk.assigned.length + " 份。");
    }

    private static void fill(PRequestTable model, List<Long> ids, String[][] rows, List<Long> loaded) {
        model.setRowCount(0);
        ids.clear();
        ids.addAll(loaded);
        for (String[] row : rows) {
            model.addRow(row);
        }
    }

    private void applyForProxy() {
        String tracking = proxyTrackingField.getText();
        String studentNo = proxyStudentField.getText();
        String reason = proxyReasonField.getText();
        setBusy(true);
        new PCall<String>(
                () -> {
                    IAProxyRequest request = frame.session().proxy()
                            .apply(actor.id(), tracking, studentNo, reason);
                    String state = request.getStatus() == null ? "" : request.getStatus().label();
                    return "已提交代取申请。状态「" + state + "」。";
                },
                message -> {
                    proxyFeedback.setForeground(PShellFrame.READY);
                    proxyFeedback.setText(message);
                    refreshProxy(false);
                },
                this::proxyProblem).execute();
    }

    private void cancelSelected() {
        Long requestId = selectedId(mineTable, mineIds);
        if (requestId == null) {
            proxyFeedback.setForeground(PShellFrame.NOT_READY);
            proxyFeedback.setText("请先在「我提交的申请」里选择一份申请。");
            return;
        }
        setBusy(true);
        new PCall<String>(
                () -> {
                    IAProxyRequest request = frame.session().proxy().cancel(actor.id(), requestId.longValue());
                    String state = request.getStatus() == null ? "" : request.getStatus().label();
                    return "已取消代取申请。状态「" + state + "」。";
                },
                message -> {
                    proxyFeedback.setForeground(PShellFrame.READY);
                    proxyFeedback.setText(message);
                    refreshProxy(false);
                },
                this::proxyProblem).execute();
    }

    private void completeSelected() {
        Long requestId = selectedId(assignTable, assignIds);
        if (requestId == null) {
            proxyFeedback.setForeground(PShellFrame.NOT_READY);
            proxyFeedback.setText("请先在「待我代取（已通过）」里选择一份申请。");
            return;
        }
        String code = proxyCodeField.getText();
        setBusy(true);
        new PCall<String>(
                () -> {
                    IAProxyRequest request = frame.session().proxy()
                            .complete(actor.id(), requestId.longValue(), code);
                    String state = request.getStatus() == null ? "" : request.getStatus().label();
                    return "代取已完成。状态「" + state + "」。";
                },
                message -> {
                    proxyCodeField.setText("");
                    proxyFeedback.setForeground(PShellFrame.READY);
                    proxyFeedback.setText(message);
                    reload(false, true);
                },
                this::proxyProblem).execute();
    }

    private void proxyProblem(String message) {
        setBusy(false);
        proxyFeedback.setForeground(PShellFrame.NOT_READY);
        proxyFeedback.setText(message);
    }

    private static Long selectedId(JTable requests, List<Long> ids) {
        int row = requests.getSelectedRow();
        if (row < 0 || row >= ids.size()) {
            return null;
        }
        return ids.get(row);
    }

    private static String trackingFor(long parcelId, List<IAParcel> pending, List<IANotice> notes) {
        for (IAParcel parcel : pending) {
            if (parcel.getId() != null && parcel.getId().longValue() == parcelId && parcel.getTrackingNo() != null) {
                return parcel.getTrackingNo();
            }
        }
        for (IANotice notice : notes) {
            if (notice.getParcelId() == null || notice.getParcelId().longValue() != parcelId) {
                continue;
            }
            String tracking = trackingInTitle(notice.getTitle());
            if (tracking != null) {
                return tracking;
            }
        }
        return "包裹#" + parcelId;
    }

    private static String trackingInTitle(String title) {
        if (title == null) {
            return null;
        }
        String[] prefixes = {"代取通过 ", "包裹待取 ", "包裹超时 "};
        for (String prefix : prefixes) {
            if (title.startsWith(prefix) && title.length() > prefix.length()) {
                return title.substring(prefix.length()).trim();
            }
        }
        return null;
    }

    private String selectedTracking() {
        int row = table.getSelectedRow();
        if (row < 0) {
            return "";
        }
        return String.valueOf(tableModel.getValueAt(row, 0));
    }

    private void setBusy(boolean busy) {
        refreshButton.setEnabled(!busy);
        checkoutButton.setEnabled(!busy);
        leaveButton.setEnabled(!busy);
        codeField.setEnabled(!busy);
        applyButton.setEnabled(!busy);
        cancelButton.setEnabled(!busy);
        completeButton.setEnabled(!busy);
        proxyRefreshButton.setEnabled(!busy);
        proxyLeaveButton.setEnabled(!busy);
        proxyTrackingField.setEnabled(!busy);
        proxyStudentField.setEnabled(!busy);
        proxyReasonField.setEnabled(!busy);
        proxyCodeField.setEnabled(!busy);
    }

    private final class PRefresh implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            reload(true, true);
        }
    }

    private final class PCheckout implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            checkout();
        }
    }

    private final class PLeave implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            frame.showLogin(readyMessage);
        }
    }

    private final class PApply implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            applyForProxy();
        }
    }

    private final class PCancel implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            cancelSelected();
        }
    }

    private final class PComplete implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            completeSelected();
        }
    }

    private final class PProxyRefresh implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            refreshProxy(true);
        }
    }

    private static final class PPendingTable extends DefaultTableModel {
        private PPendingTable() {
            super(new String[] {"运单号", "状态", "货架"}, 0);
        }

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    }

    private static final class PRequestTable extends DefaultTableModel {
        private PRequestTable(String[] columns) {
            super(columns, 0);
        }

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    }

    private static final class PDesk {
        private final String[][] rows;
        private final String notices;
        private final boolean overdueNotice;

        private PDesk(String[][] rows, String notices, boolean overdueNotice) {
            this.rows = rows;
            this.notices = notices;
            this.overdueNotice = overdueNotice;
        }
    }

    private static final class PProxyDesk {
        private final String[][] mine;
        private final String[][] assigned;
        private final List<Long> mineIds;
        private final List<Long> assignIds;

        private PProxyDesk(String[][] mine, String[][] assigned, List<Long> mineIds, List<Long> assignIds) {
            this.mine = mine;
            this.assigned = assigned;
            this.mineIds = mineIds;
            this.assignIds = assignIds;
        }
    }
}
