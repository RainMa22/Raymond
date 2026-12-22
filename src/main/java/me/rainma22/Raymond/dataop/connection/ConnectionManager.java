package me.rainma22.Raymond.dataop.connection;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class ConnectionManager {

    private static final String H2_URL = "jdbc:h2:mem:test_db";

    private static ConnectionManager instance = null;

    public static ConnectionManager getInstance() {
        if (instance == null) {
            instance = new ConnectionManager(H2_URL);
        }
        return instance;
    }

    private String url;
    private Connection connection = null;

    private ConnectionManager(String url) {
        this.url = url;
    }

    public Connection getConnection() throws SQLException {
        if (connection == null) {
            connection = DriverManager.getConnection(url);
        }
        return connection;
    }
}
