package presentation;

import java.util.concurrent.ExecutionException;
import javax.swing.SwingWorker;

/**
 * 把数据库操作放到事件线程之外。成功和失败都回到事件线程再改界面。
 */
final class PCall<T> extends SwingWorker<T, Void> {
    private final PTask<T> task;
    private final PSuccess<T> success;
    private final PFailure failure;

    PCall(PTask<T> task, PSuccess<T> success, PFailure failure) {
        this.task = task;
        this.success = success;
        this.failure = failure;
    }

    @Override
    protected T doInBackground() {
        return task.run();
    }

    @Override
    protected void done() {
        try {
            success.accept(get());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            failure.accept("操作被中断。");
        } catch (ExecutionException ex) {
            Throwable cause = ex.getCause() == null ? ex : ex.getCause();
            failure.accept(PMessages.text(cause));
        }
    }

    interface PTask<T> {
        T run();
    }

    interface PSuccess<T> {
        void accept(T value);
    }

    interface PFailure {
        void accept(String message);
    }
}
