package presentation;

import acquaintance.IADatabaseStatus;
import control.CActor;
import control.CRole;
import control.CSession;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import javax.swing.WindowConstants;

/**
 * 系统外壳。数据库未就绪时停在检查页；就绪后进入工作人员或学生的闭环操作。
 */
public final class PShellFrame extends JFrame {
    static final Color HEADER = new Color(0x1F3A34);
    static final Color PAPER = new Color(0xF3F0E8);
    static final Color INK = new Color(0x1C2421);
    static final Color MUTED = new Color(0x5E6A64);
    static final Color READY = new Color(0x1B6B3A);
    static final Color NOT_READY = new Color(0x8C3A2F);

    private final CSession session;
    private final JLabel subtitle = new JLabel("正在检查数据库配置");
    private final JPanel stage = new JPanel(new BorderLayout());

    public PShellFrame(CSession session) {
        super("校园快递驿站管理系统");
        this.session = session;
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new PClose());
        setContentPane(buildContent());
        setMinimumSize(new Dimension(800, 680));
        setSize(980, 800);
        setLocationRelativeTo(null);
        recheck();
    }

    CSession session() {
        return session;
    }

    void recheck() {
        subtitle.setText("正在检查数据库配置");
        stage.removeAll();
        stage.add(new PStatusPanel(this, null, true), BorderLayout.CENTER);
        stage.revalidate();
        stage.repaint();
        new PDatabaseCheck().execute();
    }

    void showStatus(IADatabaseStatus status) {
        subtitle.setText("数据库还没就绪，闭环操作先停在这里");
        showCenter(new PStatusPanel(this, status, false));
    }

    void showLogin(String readyMessage) {
        subtitle.setText("请选择工作人员或学生进入");
        showCenter(new PLoginPanel(this, readyMessage));
    }

    void showActor(CActor actor, String readyMessage) {
        if (actor.role() == CRole.STAFF) {
            subtitle.setText("工作人员 " + actor.name() + "（" + actor.number() + "）");
            showCenter(new PStaffPanel(this, actor, readyMessage));
            return;
        }
        subtitle.setText("学生 " + actor.name() + "（" + actor.number() + "）");
        showCenter(new PStudentPanel(this, actor, readyMessage));
    }

    void tell(String message) {
        JOptionPane.showMessageDialog(this, message, "关于本迭代", JOptionPane.INFORMATION_MESSAGE);
    }

    static Font uiFont(int style, int size) {
        String[] names = {
            "Microsoft YaHei",
            "PingFang SC",
            "Noto Sans CJK SC",
            "WenQuanYi Micro Hei",
            "Dialog"
        };
        String[] available = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        for (String name : names) {
            if (hasFont(available, name)) {
                Font font = new Font(name, style, size);
                if (font.canDisplay('驿')) {
                    return font;
                }
            }
        }
        return new Font(Font.SANS_SERIF, style, size);
    }

    private JPanel buildContent() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(PAPER);
        root.add(buildHeader(), BorderLayout.NORTH);
        stage.setOpaque(false);
        root.add(stage, BorderLayout.CENTER);
        return root;
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBackground(HEADER);
        header.setBorder(BorderFactory.createEmptyBorder(18, 28, 16, 28));

        JLabel title = new JLabel("校园快递驿站管理系统");
        title.setForeground(Color.WHITE);
        title.setFont(uiFont(Font.BOLD, 26));
        title.setAlignmentX(LEFT_ALIGNMENT);

        subtitle.setForeground(new Color(0xD5E4DC));
        subtitle.setFont(uiFont(Font.PLAIN, 14));
        subtitle.setAlignmentX(LEFT_ALIGNMENT);

        header.add(title);
        header.add(Box.createVerticalStrut(6));
        header.add(subtitle);
        return header;
    }

    private void showCenter(JPanel panel) {
        stage.removeAll();
        stage.add(panel, BorderLayout.CENTER);
        stage.revalidate();
        stage.repaint();
    }

    private void shutdownAndExit() {
        session.shutdown();
        dispose();
        System.exit(0);
    }

    private static boolean hasFont(String[] available, String name) {
        for (String candidate : available) {
            if (candidate.equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }

    private final class PDatabaseCheck extends SwingWorker<IADatabaseStatus, Void> {
        @Override
        protected IADatabaseStatus doInBackground() {
            return session.databaseStatus();
        }

        @Override
        protected void done() {
            try {
                IADatabaseStatus status = get();
                if (status.ready()) {
                    showLogin(status.message());
                } else {
                    showStatus(status);
                }
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                showStatus(POffline.interrupted());
            } catch (ExecutionException ex) {
                Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                showStatus(POffline.failed(PMessages.text(cause)));
            }
        }
    }

    private final class PClose extends WindowAdapter {
        @Override
        public void windowClosing(WindowEvent event) {
            shutdownAndExit();
        }
    }
}
