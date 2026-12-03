package presentation;

import acquaintance.IAConstants;
import acquaintance.IADatabaseStatus;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

/** 数据库未就绪时的说明。配置仍是占位符时不会去连 MySQL。 */
final class PStatusPanel extends JPanel {
    private final PShellFrame frame;

    PStatusPanel(PShellFrame frame, IADatabaseStatus status, boolean checking) {
        super(new BorderLayout());
        this.frame = frame;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(20, 28, 20, 28));
        add(buildBody(status, checking), BorderLayout.CENTER);
        add(buildActions(), BorderLayout.SOUTH);
    }

    private JPanel buildBody(IADatabaseStatus status, boolean checking) {
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);

        JLabel caption = new JLabel("数据库");
        caption.setFont(PShellFrame.uiFont(Font.PLAIN, 13));
        caption.setForeground(PShellFrame.MUTED);
        caption.setAlignmentX(LEFT_ALIGNMENT);

        JLabel state = new JLabel(checking ? "正在检查" : "未就绪");
        state.setFont(PShellFrame.uiFont(Font.BOLD, 22));
        state.setForeground(checking ? PShellFrame.MUTED : PShellFrame.NOT_READY);
        state.setAlignmentX(LEFT_ALIGNMENT);

        JTextArea detail = new JTextArea(checking
                ? "正在读取数据库配置。账号和口令仍是占位符时，不会尝试连接 MySQL。"
                : status.message());
        detail.setEditable(false);
        detail.setLineWrap(true);
        detail.setWrapStyleWord(true);
        detail.setRows(5);
        detail.setFont(PShellFrame.uiFont(Font.PLAIN, 15));
        detail.setForeground(PShellFrame.INK);
        detail.setBackground(Color.WHITE);
        detail.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JScrollPane scroll = new JScrollPane(detail);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(0xD9D3C7)));
        scroll.setAlignmentX(LEFT_ALIGNMENT);
        scroll.setMaximumSize(new Dimension(Short.MAX_VALUE, 180));

        JLabel hint = new JLabel("配置文件：" + IAConstants.CONFIG_PATH
                + "    数据库：" + IAConstants.DATABASE_NAME);
        hint.setFont(PShellFrame.uiFont(Font.PLAIN, 13));
        hint.setForeground(PShellFrame.MUTED);
        hint.setAlignmentX(LEFT_ALIGNMENT);

        body.add(caption);
        body.add(Box.createVerticalStrut(4));
        body.add(state);
        body.add(Box.createVerticalStrut(12));
        body.add(scroll);
        body.add(Box.createVerticalStrut(10));
        body.add(hint);
        return body;
    }

    private JPanel buildActions() {
        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));
        actions.setBorder(BorderFactory.createEmptyBorder(16, 0, 0, 0));

        JButton recheck = new JButton("重新检查");
        recheck.addActionListener(new PRecheck());
        JButton about = new JButton("关于本迭代");
        about.addActionListener(new PAbout());

        actions.add(recheck);
        actions.add(Box.createHorizontalStrut(8));
        actions.add(about);
        actions.add(Box.createHorizontalGlue());
        return actions;
    }

    private final class PRecheck implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            frame.recheck();
        }
    }

    private final class PAbout implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            frame.tell(PAboutText.BODY);
        }
    }
}
