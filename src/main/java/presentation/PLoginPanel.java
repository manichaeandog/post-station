package presentation;

import control.CActor;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JRadioButton;
import javax.swing.JTextField;

/** 选择工作人员或学生后进入对应页面。口令核对在控制层。 */
final class PLoginPanel extends JPanel {
    private final PShellFrame frame;
    private final String readyMessage;
    private final JRadioButton staffButton = new JRadioButton("工作人员", true);
    private final JRadioButton studentButton = new JRadioButton("学生");
    private final JTextField numberField = new JTextField(18);
    private final JPasswordField passwordField = new JPasswordField(18);
    private final JLabel feedback = new JLabel(" ");
    private final JButton enterButton = new JButton("进入");

    PLoginPanel(PShellFrame frame, String readyMessage) {
        super(new BorderLayout());
        this.frame = frame;
        this.readyMessage = readyMessage;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(20, 28, 20, 28));
        add(buildForm(), BorderLayout.NORTH);
        add(buildActions(), BorderLayout.SOUTH);
    }

    private JPanel buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints grid = new GridBagConstraints();
        grid.anchor = GridBagConstraints.WEST;
        grid.insets = new Insets(6, 0, 6, 12);
        grid.gridx = 0;
        grid.gridy = 0;

        JLabel ready = new JLabel(readyMessage);
        ready.setForeground(PShellFrame.READY);
        ready.setFont(PShellFrame.uiFont(Font.PLAIN, 14));
        grid.gridwidth = 2;
        form.add(ready, grid);

        grid.gridy = 1;
        JLabel hint = new JLabel("演示账号见 sql/seed-demo.sql：工号 S001 / staff123，学号 20210001、20210002 / student123。");
        hint.setForeground(PShellFrame.MUTED);
        hint.setFont(PShellFrame.uiFont(Font.PLAIN, 13));
        form.add(hint, grid);

        ButtonGroup group = new ButtonGroup();
        group.add(staffButton);
        group.add(studentButton);
        JPanel roles = new JPanel();
        roles.setOpaque(false);
        roles.setLayout(new BoxLayout(roles, BoxLayout.X_AXIS));
        roles.add(staffButton);
        roles.add(Box.createHorizontalStrut(16));
        roles.add(studentButton);
        grid.gridy = 2;
        form.add(roles, grid);

        grid.gridwidth = 1;
        addRow(form, grid, 3, "编号", numberField);
        addRow(form, grid, 4, "口令", passwordField);

        feedback.setForeground(PShellFrame.NOT_READY);
        grid.gridx = 1;
        grid.gridy = 5;
        form.add(feedback, grid);
        return form;
    }

    private static void addRow(JPanel form, GridBagConstraints grid, int row, String label, JTextField field) {
        grid.gridx = 0;
        grid.gridy = row;
        grid.weightx = 0;
        JLabel caption = new JLabel(label);
        caption.setForeground(PShellFrame.INK);
        form.add(caption, grid);
        grid.gridx = 1;
        grid.weightx = 1;
        grid.fill = GridBagConstraints.HORIZONTAL;
        form.add(field, grid);
        grid.fill = GridBagConstraints.NONE;
    }

    private JPanel buildActions() {
        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));
        actions.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
        enterButton.addActionListener(new PEnter());
        passwordField.addActionListener(new PEnter());
        JButton about = new JButton("关于本迭代");
        about.addActionListener(new PAbout());
        actions.add(enterButton);
        actions.add(Box.createHorizontalStrut(8));
        actions.add(about);
        actions.add(Box.createHorizontalGlue());
        return actions;
    }

    private void enter() {
        boolean asStaff = staffButton.isSelected();
        String number = numberField.getText();
        String password = new String(passwordField.getPassword());
        passwordField.setText("");
        feedback.setText(" ");
        enterButton.setEnabled(false);
        new PCall<CActor>(
                () -> asStaff
                        ? frame.session().login().loginStaff(number, password)
                        : frame.session().login().loginStudent(number, password),
                actor -> {
                    enterButton.setEnabled(true);
                    frame.showActor(actor, readyMessage);
                },
                message -> {
                    enterButton.setEnabled(true);
                    feedback.setText(message);
                }).execute();
    }

    private final class PEnter implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            enter();
        }
    }

    private final class PAbout implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            frame.tell(PAboutText.BODY);
        }
    }
}
