package org.example.houserentalsystem.repo;
import org.example.houserentalsystem.exception.BusinessException;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;
public final class Db implements AutoCloseable {
    private static final String DEFAULT_URL =
            "jdbc:sqlserver://127.0.0.1:1433;databaseName=HouseRentalDB;encrypt=false;trustServerCertificate=true";
    private final Connection connection;
    public Db() {
        Properties properties = new Properties();
        Path file = Path.of("db.properties");
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file)) {
                properties.load(reader);
            } catch (IOException ignored) {
            }
        }
        String url = properties.getProperty("db.url", DEFAULT_URL);
        String user = properties.getProperty("db.user", "rental_app");
        String password = properties.getProperty("db.password", "");
        if (password.isBlank()) {
            throw new BusinessException("请先复制 db.properties.example 为 db.properties，并填写数据库连接密码。");
        }
        try {
            connection = DriverManager.getConnection(url, user, password);
        } catch (SQLException e) {
            throw new BusinessException("无法连接数据库：" + e.getMessage());
        }
    }
    public Connection connection() { return connection; }
    @Override
    public void close() {
        try {
            connection.close();
        } catch (SQLException ignored) {
        }
    }
}
