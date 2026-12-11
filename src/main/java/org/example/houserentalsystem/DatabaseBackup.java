package org.example.houserentalsystem;
import org.example.houserentalsystem.exception.BusinessException;
import org.example.houserentalsystem.repo.SqlErrors;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
public final class DatabaseBackup {
    private DatabaseBackup() {
    }
    public static String run(AppSession session) {
        if (!session.isAdmin()) {
            throw new BusinessException("只有管理员可以备份数据库");
        }
        String directory;
        try (Statement statement = session.connection().createStatement();
             ResultSet rs = statement.executeQuery(
                     "select cast(serverproperty('InstanceDefaultBackupPath') as nvarchar(4000))")) {
            directory = rs.next() ? rs.getString(1) : null;
        } catch (SQLException error) {
            throw SqlErrors.failure(error);
        }
        if (directory == null || directory.isBlank()) {
            directory = "C:\\ProgramData\\";
        }
        if (!directory.endsWith("\\")) {
            directory = directory + "\\";
        }
        String file = directory + "HouseRentalDB.bak";
        String database;
        try {
            database = session.connection().getCatalog();
        } catch (SQLException error) {
            throw SqlErrors.failure(error);
        }
        String sql = "backup database [" + database.replace("]", "]]") + "] to disk = N'"
                + file.replace("'", "''") + "' with init";
        try (Statement backup = session.connection().createStatement()) {
            backup.execute(sql);
        } catch (SQLException error) {
            throw SqlErrors.failure(error);
        }
        return file;
    }
}
