package presentation;

import control.CSession;

/** 在 Swing 事件线程上打开主窗口。 */
final class POpenShell implements Runnable {
    @Override
    public void run() {
        new PShellFrame(new CSession()).setVisible(true);
    }
}
