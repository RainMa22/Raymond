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

import dev.langchain4j.data.message.ChatMessageDeserializer;
import dev.langchain4j.data.message.ChatMessageSerializer;
import me.rainma22.Raymond.Utils.GzipUtils;
import me.rainma22.Raymond.dataop.connection.ConnectionManager;
import me.rainma22.Raymond.dataop.model.MemoryModel;
import me.rainma22.Raymond.dataop.model.MessageModel;
import me.rainma22.Raymond.llm.memory.BotMemory;

public class LanguageInteractionRepository {
    private static final String[] INIT_DB = new String[] {
            "CREATE TABLE IF NOT EXISTS botmemories (guild_id INT PRIMARY KEY, gzipped_memory_json BLOB(16M));",
            "CREATE TABLE IF NOT EXISTS messages (id INT PRIMARY KEY, guild_id INT REFERENCES botmemories(guild_id), gzipped_json BLOB(16M));",
    };

    public LanguageInteractionRepository() throws SQLException {
        Connection connection = ConnectionManager.getInstance().getConnection();

        for (var sql : INIT_DB) {
            Statement statement = connection.createStatement();
            statement.execute(sql);
        }
    }

    public Optional<MemoryModel> fromGuildId(long guildId, int maxMessages) throws SQLException {
        String sql = "SELECT * FROM botmemories WHERE guild_id=?;";
        Connection connection = ConnectionManager.getInstance().getConnection();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, guildId);
            ResultSet rs = ps.executeQuery();
            if (rs.getFetchSize() == 0)
                return Optional.empty();
            Map<String, String> memories = new HashMap<>();
            try (var stream = new GZIPInputStream(rs.getBinaryStream("gzipped_memory_json"))) {
                new JSONObject(stream).toMap()
                        .forEach((k, v) -> memories.put(k, v.toString()));
            } catch (JSONException je) {
                // ignored
            } catch (IOException ie) {
                // ignored
            }
            return Optional.of(new MemoryModel(guildId, memories));
        }
    }

    public void saveBotMemory(long guildId, BotMemory mem) throws SQLException {
        String sql = "INSERT INTO botmemories VALUES (?, ?);";
        var memories = mem.getMemories();
        InputStream memoriesStream = new ByteArrayInputStream(new byte[0]);
        try {
            memoriesStream = new ByteArrayInputStream(GzipUtils.encode(new JSONObject(memories).toString()));
        } catch (IOException e) {
            // ignored
        }
        Connection connection = ConnectionManager.getInstance().getConnection();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, guildId);
            ps.setBinaryStream(2, memoriesStream);
            ps.executeUpdate();
        }
    }

    public void addMessages(long guildId, List<MessageModel> messages) throws SQLException {
        String sqlMsg = "INSERT INTO messages VALUES (?, ?, ?);";
        Connection connection = ConnectionManager.getInstance().getConnection();

        List<ByteArrayInputStream> messageStreams = new ArrayList<>();
        byte[] data;
        for (var msg : messages) {
            try {
                data = GzipUtils.encode(ChatMessageSerializer.messageToJson(msg.chatMessage()));
            } catch (IOException e) {
                // ignored
                data = new byte[0];
            }
            messageStreams.add(new ByteArrayInputStream(data));
        }
        try (PreparedStatement ps = connection.prepareStatement(sqlMsg)) {
            for (int i = 0; i < messageStreams.size(); i++) {
                var msgStream = messageStreams.get(i);
                ps.setLong(1, messages.get(i).id());
                ps.setLong(2, guildId);
                try {
                    ps.setBinaryStream(3, new GZIPInputStream(msgStream));
                } catch (IOException e) {
                    e.printStackTrace();
                }
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private List<MessageModel> getMessagesfromGuildId(String guildId, int maxMessages) throws SQLException {
        String sql = "SELECT * FROM messages WHERE guild_id=? ORDER BY id ASC LIMIT ?;";
        Connection connection = ConnectionManager.getInstance().getConnection();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, guildId);
            ps.setInt(2, maxMessages);
            ResultSet rs = ps.executeQuery();
            List<MessageModel> messages = new ArrayList<>();
            while (rs.next()) {
                long thisMsgId = rs.getLong("id");
                try (var stream = new GZIPInputStream(rs.getBinaryStream("gzipped_json"))) {
                    var chatMsg = ChatMessageDeserializer
                            .messageFromJson(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
                    messages.add(new MessageModel(thisMsgId, chatMsg));
                } catch (JSONException je) {
                    // ignored
                } catch (IOException ie) {
                    // ignored
                }
            }
            return messages;
        }
    }

    public int cleanupMessages(int maxMessages) throws SQLException {
        if (maxMessages < 0) {
            throw new IllegalArgumentException("maxMessages must be non-negative: " + maxMessages);
        }
        Connection connection = ConnectionManager.getInstance().getConnection();
        if (maxMessages == 0) {
            try (Statement statement = connection.createStatement()) {
                return statement.executeUpdate("DELETE FROM messages;");
            }
        }
        String sql = "DELETE FROM messages WHERE id IN ("
                + "SELECT id FROM ("
                + "SELECT id, ROW_NUMBER() OVER (PARTITION BY guild_id ORDER BY id DESC) AS rn "
                + "FROM messages"
                + ") ranked WHERE ranked.rn > ?"
                + ");";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, maxMessages);
            return ps.executeUpdate();
        }
    }

}
