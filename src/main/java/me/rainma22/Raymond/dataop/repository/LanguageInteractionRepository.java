package me.rainma22.Raymond.dataop.repository;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.zip.GZIPInputStream;

import org.json.JSONException;
import org.json.JSONObject;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.ChatMessageDeserializer;
import dev.langchain4j.data.message.ChatMessageSerializer;
import me.rainma22.Raymond.dataop.connection.ConnectionManager;
import me.rainma22.Raymond.llm.memory.BotMemory;

public class LanguageInteractionRepository {
    private static final String[] INIT_DB = new String[] {
            "CREATE TABLE IF NOT EXISTS botmemories (guild_id INT PRIMARY KEY, gzipped_memory_json BLOB(16M));",
            "CREATE TABLE IF NOT EXISTS messages (id INT PRIMARY KEY AUTO_INCREMENT, guild_id INT REFERENCES botmemories(guild_id), gzipped_json BLOB(16M));",
    };

    public LanguageInteractionRepository() throws SQLException {
        Connection connection = ConnectionManager.getInstance().getConnection();

        for (var sql : INIT_DB) {
            Statement statement = connection.createStatement();
            statement.execute(sql);
        }
    }

    public Optional<BotMemory> fromGuildId(String guildId) throws SQLException {
        String sql = "SELECT * FROM botmemories WHERE guild_id=?;";
        Connection connection = ConnectionManager.getInstance().getConnection();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ResultSet rs = ps.executeQuery();
            if (rs.getFetchSize() == 0)
                return Optional.empty();
            BotMemory result = new BotMemory();
            Map<String, String> memories = new HashMap<>();
            try (var stream = new GZIPInputStream(rs.getBinaryStream("gzipped_memory_json"))) {
                new JSONObject(stream).toMap()
                        .forEach((k, v) -> memories.put(k, v.toString()));
                result.setMemories(memories);
            } catch (JSONException je) {
                // ignored
            } catch (IOException ie) {
                // ignored
            }
            getMessagesfromGuildId(guildId).forEach(result::addMessage);
            return Optional.of(result);
        }
    }

    public void saveBotMemory(long guildId, BotMemory mem) throws SQLException {
        String sql = "INSERT INTO botmemories VALUES (?, ?);";
        String sqlMsg = "INSERT INTO messages (guild_id, gzipped_json) VALUES (?, ?);";
        var memories = mem.getMemories();
        InputStream memoriesStream = new ByteArrayInputStream(
                new JSONObject(memories).toString().getBytes(StandardCharsets.UTF_8));
        Connection connection = ConnectionManager.getInstance().getConnection();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(0, guildId);
            try {
                ps.setBinaryStream(1, new GZIPInputStream(memoriesStream));
            } catch (IOException e) {
                e.printStackTrace();
            }
            ps.executeUpdate();
        }
        var messageStreams = mem.getPastNMessages().stream()
                .map(ChatMessageSerializer::messageToJson)
                .map(x -> x.getBytes(StandardCharsets.UTF_8))
                .map(ByteArrayInputStream::new)
                .toList();
        try (PreparedStatement ps = connection.prepareStatement(sqlMsg)) {
            for (var msgStream : messageStreams) {
                ps.setLong(0, guildId);
                try {
                    ps.setBinaryStream(1, new GZIPInputStream(msgStream));
                } catch (IOException e) {
                    e.printStackTrace();
                }
                ps.addBatch();
            }
            ps.executeUpdate();
        }
    }

    private List<ChatMessage> getMessagesfromGuildId(String guildId) throws SQLException {
        String sql = "SELECT * FROM messages WHERE guild_id=? ORDER BY messages.id ASC;";
        Connection connection = ConnectionManager.getInstance().getConnection();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ResultSet rs = ps.executeQuery();
            List<ChatMessage> messages = new ArrayList<>();
            while (rs.next()) {
                // long thisMsgId = rs.getLong("id");
                try (var stream = new GZIPInputStream(rs.getBinaryStream("gzipped_json"))) {
                    ChatMessageDeserializer.messageFromJson(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
                } catch (JSONException je) {
                    // ignored
                } catch (IOException ie) {
                    // ignored
                }
            }
            return messages;
        }
    }

}
