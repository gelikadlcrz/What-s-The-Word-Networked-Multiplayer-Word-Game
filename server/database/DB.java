package database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import static java.sql.DriverManager.getConnection;

public class DB {

    private static final Connection con;

    static {
        try {
            con = establishConnection();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private static Connection establishConnection() throws SQLException {
        return DriverManager.getConnection("jdbc");
    }

    // sql statements

}
