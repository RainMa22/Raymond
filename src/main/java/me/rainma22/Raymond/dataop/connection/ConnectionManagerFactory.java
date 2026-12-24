package me.rainma22.Raymond.dataop.connection;

import java.sql.SQLException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

import me.rainma22.Raymond.Debug.Debugger;
import me.rainma22.Raymond.options.DBOptions;

public class ConnectionManagerFactory {
    private static ConcurrentHashMap<String, ConnectionManager> urlToManagerMap = new ConcurrentHashMap<>();
    private static ReentrantLock initLock = new ReentrantLock();
    private static Debugger debug = Debugger.getInstance();

    public static ConnectionManager fromDBOptions(DBOptions dbOptions) throws SQLException {
        ConnectionManager instance;
        try {
            initLock.lock();
            mapCleanup();
            instance = urlToManagerMap.get(dbOptions.getUrl());
            if (instance == null) {
                instance = new ConnectionManager(dbOptions);
            } else if (instance.getNConnections() != dbOptions.getNConnections()){
                debug.log(String.format("Already existing ConnectionManager, the original nConnection limit will be used. (original %d, requested %d)", 
                    instance.getNConnections(),
                    dbOptions.getNConnections()));
            }
            urlToManagerMap.put(dbOptions.getUrl(), instance);
        } finally {
            initLock.unlock();
        }
        return instance;
    }

    private static void mapCleanup() {
        for (var item : urlToManagerMap.entrySet()) {
            if (item.getValue().isClosed()) {
                urlToManagerMap.remove(item.getKey());
            }
        }
    }

}
