package me.rainma22.Raymond.dataop.connection;

import me.rainma22.Raymond.options.DBOptions;
import me.rainma22.Raymond.options.GlobalOptions;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

public class ConnectionManager implements AutoCloseable {
    private static ConnectionManager instance = null;
    private static ReentrantLock initLock = new ReentrantLock();

    public static ConnectionManager getInstance() throws SQLException {
        try {
            initLock.lock();
            if (instance == null) {
                instance = new ConnectionManager(GlobalOptions.getGlobalOptions().getLLM().getMemory());
            }
        } finally {
            initLock.unlock();
        }
        return instance;
    }

    private final String url;
    private final ReentrantLock poolLock = new ReentrantLock();
    private final Condition available = poolLock.newCondition();
    private final Deque<Connection> connections = new ArrayDeque<>();
    // guarded by poolLock
    private boolean isClosed = false;

    private ConnectionManager(DBOptions dbOptions) throws SQLException {
        this.url = dbOptions.getUrl();
        int nConnections = dbOptions.getNConnections();
        if (nConnections <= 0)
            throw new SQLException("the number of connections allowed cannot be less than 1, gotten " + nConnections);
        try {
            for (int i = 0; i < nConnections; i++) {
                connections.add(DriverManager.getConnection(url));
            }
        } catch (SQLException e) {
            // don't leak already-opened connections if a later one fails
            for (Connection c : connections) {
                try {
                    c.close();
                } catch (SQLException suppressed) {
                    e.addSuppressed(suppressed);
                }
            }
            connections.clear();
            throw e;
        }
    }

    public Connection getConnection() throws SQLException, InterruptedException {
        poolLock.lockInterruptibly();
        try {
            while (connections.isEmpty() && !isClosed) {
                available.await();
            }
            if (isClosed)
                throw new SQLException("ConnectionManager is closed");
            return new ManagedConnection(this, connections.removeFirst());
        } finally {
            poolLock.unlock();
        }
    }

    public void releaseConnection(Connection conn) throws SQLException {
        boolean broken;
        try {
            broken = conn.isClosed();
        } catch (SQLException e) {
            broken = true;
        }
        if (broken) {
            regenerateConnection();
            return;
        }
        poolLock.lock();
        try {
            if (!isClosed) {
                connections.addLast(conn);
                available.signal();
                return;
            }
        } finally {
            poolLock.unlock();
        }
        // manager closed while the connection was borrowed
        conn.close();
    }

    public void regenerateConnection() throws SQLException {
        poolLock.lock();
        try {
            if (isClosed)
                return;
        } finally {
            poolLock.unlock();
        }
        // open outside the lock so a slow connect doesn't block other threads
        Connection fresh = DriverManager.getConnection(url);
        poolLock.lock();
        try {
            if (!isClosed) {
                connections.addLast(fresh);
                available.signal();
                return;
            }
        } finally {
            poolLock.unlock();
        }
        fresh.close();
    }

    @Override
    public void close() throws SQLException {
        List<Connection> toClose;
        poolLock.lock();
        try {
            if (isClosed)
                return;
            isClosed = true;
            available.signalAll(); // wake every thread waiting in getConnection()
            toClose = new ArrayList<>(connections);
            connections.clear();
        } finally {
            poolLock.unlock();
        }
        SQLException failure = null;
        for (Connection conn : toClose) {
            try {
                conn.close();
            } catch (SQLException e) {
                if (failure == null)
                    failure = e;
                else
                    failure.addSuppressed(e);
            }
        }
        if (failure != null)
            throw failure;
    }
}
