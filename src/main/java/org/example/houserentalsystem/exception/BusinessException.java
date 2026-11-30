package org.example.houserentalsystem.exception;

/** 业务校验失败。界面捕获后直接展示中文提示，不暴露底层异常。 */
public class BusinessException extends Exception {

    public BusinessException(String message) {
        super(message);
    }

    public BusinessException(String message, Throwable cause) {
        super(message, cause);
    }
}