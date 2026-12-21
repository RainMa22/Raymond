package me.rainma22.Raymond.dataop.repository;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class LanguageInteractionRepository {
    private static final String H2_URL = "hdbc:h2:mem:";
    private static final String[] INIT_DB= new String[]{
        "CREATE TABLE IF NOT EXISTS botmemories (guild_id INT PRIMARY KEY, memory_json CLOB(16M));",
        "CREATE TABLE IF NOT EXISTS messages (id INT PRIMARY KEY, guild_id INT REFERENCES botmemories(guild_id), type VARCHAR(255));",
        "CREATE TABLE IF NOT EXISTS contents (id INT PRIMARY KEY, message_id INT REFERENCES messages(id), mime_type VARCHAR(255), data BLOB(8M));" 
    };
    private Connection connection;

    public LanguageInteractionRepository() throws SQLException{
        connection = DriverManager.getConnection(H2_URL);
        for(var sql : INIT_DB){
            Statement statement = connection.createStatement();
            statement.execute(sql);
        }

    }

}
