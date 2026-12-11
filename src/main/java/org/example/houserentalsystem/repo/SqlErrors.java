package org.example.houserentalsystem.repo;
import org.example.houserentalsystem.exception.BusinessException;
public final class SqlErrors {
    private SqlErrors() {
    }
    public static BusinessException failure(Exception error) {
        if (error instanceof BusinessException business) {
            return business;
        }
        String message = error.getMessage() == null ? "数据库操作失败" : error.getMessage().strip();
        return new BusinessException(message.isBlank() ? "数据库操作失败" : message);
    }
}
