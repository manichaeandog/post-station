package presentation;

import java.awt.Font;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;

/**
 * 程序入口。按 PCMEF+ 的要求，main 放在表示层。
 * 表示层只创建控制对象，不创建中介层、实体或基础层对象。
 */
public final class PMain {
    private PMain() {
    }

    public static void main(String[] args) {
        installLookAndFeel();
        SwingUtilities.invokeLater(new POpenShell());
    }

    private static void installLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (ReflectiveOperationException ex) {
            // 系统外观不可用时保留 Swing 默认外观。
        } catch (UnsupportedLookAndFeelException ex) {
            // 系统外观不可用时保留 Swing 默认外观。
        }
        Font font = PShellFrame.uiFont(Font.PLAIN, 15);
        UIManager.put("Button.font", font);
        UIManager.put("Label.font", font);
        UIManager.put("TextArea.font", font);
        UIManager.put("TextField.font", font);
        UIManager.put("PasswordField.font", font);
        UIManager.put("RadioButton.font", font);
        UIManager.put("Table.font", font);
        UIManager.put("TableHeader.font", font);
        UIManager.put("TabbedPane.font", font);
        UIManager.put("TitledBorder.font", font);
        UIManager.put("OptionPane.messageFont", font);
    }
}
