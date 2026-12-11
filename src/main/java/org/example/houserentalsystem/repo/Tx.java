package org.example.houserentalsystem.repo;
import org.example.houserentalsystem.exception.BusinessException;
import java.sql.Connection;
import java.sql.SQLException;
public final class Tx {
    private Tx() {
    }
    @FunctionalInterface
    public interface Work<T> {
        T run() throws Exception;
    }
    public static void run(Connection connection, Work<Void> work) {
        runReturning(connection, work);
    }
    public static <T> T runReturning(Connection connection, Work<T> work) {
        try {
            if (!connection.getAutoCommit()) {
                return work.run();
            }
            connection.setAutoCommit(false);
            try {
                T result = work.run();
                connection.commit();
                return result;
            } catch (Exception failure) {
                try {
                    connection.rollback();
                } catch (SQLException ignored) {
                }
                throw failure;
            } finally {
                try {
                    connection.setAutoCommit(true);
                } catch (SQLException ignored) {
                }
            }
        } catch (BusinessException failure) {
            throw failure;
        } catch (Exception failure) {
            throw SqlErrors.failure(failure);
        }
    }
}
