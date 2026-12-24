package me.rainma22.Raymond.dataop.connection;

import java.sql.Array;
import java.sql.Blob;
import java.sql.CallableStatement;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.NClob;
import java.sql.PreparedStatement;
import java.sql.SQLClientInfoException;
import java.sql.SQLException;
import java.sql.SQLWarning;
import java.sql.SQLXML;
import java.sql.Savepoint;
import java.sql.Statement;
import java.sql.Struct;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.Executor;

class ManagedConnection implements Connection {
    private boolean isClosed = false;
    private Connection connection;
    private ConnectionManager source;

    public ManagedConnection(ConnectionManager source, Connection underlyingConnection) {
        connection = underlyingConnection;
        this.source = source;
    }

    private void assertNotClosed() throws SQLException {
        if (isClosed)
            throw new SQLException("Connection is already closed");
    }

    private void assertNotClosedForClientInfo() throws SQLClientInfoException {
        if (isClosed)
            throw new SQLClientInfoException("Connection is already closed", Map.of());
    }

    @Override
    public boolean isWrapperFor(Class<?> iface) throws SQLException {
        return false;
    }

    @Override
    public <T> T unwrap(Class<T> iface) throws SQLException {
        throw new SQLException("Not allowed");
    }

    @Override
    public void abort(Executor executor) throws SQLException {
        assertNotClosed();
        isClosed = true;
        connection.abort(executor);
        connection = null;
        source.regenerateConnection();
    }

    @Override
    public void clearWarnings() throws SQLException {
        assertNotClosed();
        connection.clearWarnings();
    }

    @Override
    public void commit() throws SQLException {
        assertNotClosed();
        connection.commit();
    }

    @Override
    public Array createArrayOf(String typeName, Object[] elements) throws SQLException {
        assertNotClosed();
        return connection.createArrayOf(typeName, elements);
    }

    @Override
    public Blob createBlob() throws SQLException {
        assertNotClosed();
        return connection.createBlob();
    }

    @Override
    public Clob createClob() throws SQLException {
        assertNotClosed();
        return connection.createClob();
    }

    @Override
    public NClob createNClob() throws SQLException {
        assertNotClosed();
        return connection.createNClob();
    }

    @Override
    public SQLXML createSQLXML() throws SQLException {
        assertNotClosed();
        return connection.createSQLXML();
    }

    @Override
    public Statement createStatement() throws SQLException {
        assertNotClosed();
        return connection.createStatement();
    }

    @Override
    public Statement createStatement(int resultSetType, int resultSetConcurrency) throws SQLException {
        assertNotClosed();
        return connection.createStatement(resultSetType, resultSetConcurrency);
    }

    @Override
    public Statement createStatement(int resultSetType, int resultSetConcurrency, int resultSetHoldability)
            throws SQLException {
        assertNotClosed();
        return connection.createStatement(resultSetType, resultSetConcurrency, resultSetHoldability);
    }

    @Override
    public Struct createStruct(String typeName, Object[] attributes) throws SQLException {
        assertNotClosed();
        return connection.createStruct(typeName, attributes);
    }

    @Override
    public boolean getAutoCommit() throws SQLException {
        assertNotClosed();
        return connection.getAutoCommit();
    }

    @Override
    public String getCatalog() throws SQLException {
        assertNotClosed();
        return connection.getCatalog();
    }

    @Override
    public Properties getClientInfo() throws SQLException {
        assertNotClosed();
        return connection.getClientInfo();
    }

    @Override
    public String getClientInfo(String name) throws SQLException {
        assertNotClosed();
        return connection.getClientInfo(name);
    }

    @Override
    public int getHoldability() throws SQLException {
        assertNotClosed();
        return connection.getHoldability();
    }

    @Override
    public DatabaseMetaData getMetaData() throws SQLException {
        assertNotClosed();
        return connection.getMetaData();
    }

    @Override
    public int getNetworkTimeout() throws SQLException {
        assertNotClosed();
        return connection.getNetworkTimeout();
    }

    @Override
    public String getSchema() throws SQLException {
        assertNotClosed();
        return connection.getSchema();
    }

    @Override
    public int getTransactionIsolation() throws SQLException {
        assertNotClosed();
        return connection.getTransactionIsolation();
    }

    @Override
    public Map<String, Class<?>> getTypeMap() throws SQLException {
        assertNotClosed();
        return connection.getTypeMap();
    }

    @Override
    public SQLWarning getWarnings() throws SQLException {
        assertNotClosed();
        return connection.getWarnings();
    }

    @Override
    public boolean isClosed() throws SQLException {
        return isClosed || connection.isClosed();
    }

    @Override
    public boolean isReadOnly() throws SQLException {
        assertNotClosed();
        return connection.isReadOnly();
    }

    @Override
    public boolean isValid(int timeout) throws SQLException {
        if (isClosed)
            return false;
        return connection.isValid(timeout);
    }

    @Override
    public String nativeSQL(String sql) throws SQLException {
        assertNotClosed();
        return connection.nativeSQL(sql);
    }

    @Override
    public CallableStatement prepareCall(String sql) throws SQLException {
        assertNotClosed();
        return connection.prepareCall(sql);
    }

    @Override
    public CallableStatement prepareCall(String sql, int resultSetType, int resultSetConcurrency) throws SQLException {
        assertNotClosed();
        return connection.prepareCall(sql, resultSetType, resultSetConcurrency);
    }

    @Override
    public CallableStatement prepareCall(String sql, int resultSetType, int resultSetConcurrency,
            int resultSetHoldability) throws SQLException {
        assertNotClosed();
        return connection.prepareCall(sql, resultSetType, resultSetConcurrency, resultSetHoldability);
    }

    @Override
    public PreparedStatement prepareStatement(String sql) throws SQLException {
        assertNotClosed();
        return connection.prepareStatement(sql);
    }

    @Override
    public PreparedStatement prepareStatement(String sql, int autoGeneratedKeys) throws SQLException {
        assertNotClosed();
        return connection.prepareStatement(sql, autoGeneratedKeys);
    }

    @Override
    public PreparedStatement prepareStatement(String sql, int[] columnIndexes) throws SQLException {
        assertNotClosed();
        return connection.prepareStatement(sql, columnIndexes);
    }

    @Override
    public PreparedStatement prepareStatement(String sql, String[] columnNames) throws SQLException {
        assertNotClosed();
        return connection.prepareStatement(sql, columnNames);
    }

    @Override
    public PreparedStatement prepareStatement(String sql, int resultSetType, int resultSetConcurrency)
            throws SQLException {
        assertNotClosed();
        return connection.prepareStatement(sql, resultSetType, resultSetConcurrency);
    }

    @Override
    public PreparedStatement prepareStatement(String sql, int resultSetType, int resultSetConcurrency,
            int resultSetHoldability) throws SQLException {
        assertNotClosed();
        return connection.prepareStatement(sql, resultSetType, resultSetConcurrency, resultSetHoldability);
    }

    @Override
    public void releaseSavepoint(Savepoint savepoint) throws SQLException {
        assertNotClosed();
        connection.releaseSavepoint(savepoint);
    }

    @Override
    public void rollback() throws SQLException {
        assertNotClosed();
        connection.rollback();
    }

    @Override
    public void rollback(Savepoint savepoint) throws SQLException {
        assertNotClosed();
        connection.rollback(savepoint);
    }

    @Override
    public void setAutoCommit(boolean autoCommit) throws SQLException {
        assertNotClosed();
        connection.setAutoCommit(autoCommit);
    }

    @Override
    public void setCatalog(String catalog) throws SQLException {
        assertNotClosed();
        connection.setCatalog(catalog);
    }

    @Override
    public void setClientInfo(Properties properties) throws SQLClientInfoException {
        assertNotClosedForClientInfo();
        connection.setClientInfo(properties);
    }

    @Override
    public void setClientInfo(String name, String value) throws SQLClientInfoException {
        assertNotClosedForClientInfo();
        connection.setClientInfo(name, value);
    }

    @Override
    public void setHoldability(int holdability) throws SQLException {
        assertNotClosed();
        connection.setHoldability(holdability);
    }

    @Override
    public void setNetworkTimeout(Executor executor, int milliseconds) throws SQLException {
        assertNotClosed();
        connection.setNetworkTimeout(executor, milliseconds);
    }

    @Override
    public void setReadOnly(boolean readOnly) throws SQLException {
        assertNotClosed();
        connection.setReadOnly(readOnly);
    }

    @Override
    public Savepoint setSavepoint() throws SQLException {
        assertNotClosed();
        return connection.setSavepoint();
    }

    @Override
    public Savepoint setSavepoint(String name) throws SQLException {
        assertNotClosed();
        return connection.setSavepoint(name);
    }

    @Override
    public void setSchema(String schema) throws SQLException {
        assertNotClosed();
        connection.setSchema(schema);
    }

    @Override
    public void setTransactionIsolation(int level) throws SQLException {
        assertNotClosed();
        connection.setTransactionIsolation(level);
    }

    @Override
    public void setTypeMap(Map<String, Class<?>> map) throws SQLException {
        assertNotClosed();
        connection.setTypeMap(map);
    }

    @Override
    public void close() throws SQLException {
        if (isClosed) {
            return;
        }
        isClosed = true;
        source.releaseConnection(connection);
        connection = null;
    }

}