package ru.themixray.swordlink.velocity;

import com.google.inject.Inject;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.player.KickedFromServerEvent;
import com.velocitypowered.api.event.player.ServerConnectedEvent;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;
import org.slf4j.Logger;
import ru.themixray.swordlink.util.SocketMessaging;
import ru.themixray.swordlink.util.UnrealConfig;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Plugin(
    id = "swordlink",
    name = "SwordLink"
)
public class SwordLinkInstance {
    public final ProxyServer server;
    public final Logger logger;

    public SocketMessaging messaging;
    public Connection connection;
    public Map<String, PlayerField> players;

    public String password;
    public int port;
    public Map<String,Integer> ports;

    @Inject
    @DataDirectory
    private Path dataDirectory;

    @Inject
    public SwordLinkInstance(ProxyServer server, Logger logger) {
        this.server = server;
        this.logger = logger;

        logger.info("SwordLink started");
    }

    @Subscribe
    public void onProxyInit(ProxyInitializeEvent event) {
        UnrealConfig config = new UnrealConfig(this, dataDirectory, "config.yml");

        port = ((Number)config.get("port")).intValue();
        password = (String) config.get("password");
        ports = ((Map<String,Integer>)config.get("ports"));

        messaging = new SocketMessagingImpl(this);

        try {
            createDatabase(Path.of(dataDirectory.toString(), "database.db"));
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public void createDatabase(Path path) throws SQLException {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException(e);
        }

        connection = DriverManager.getConnection("jdbc:sqlite:"+path.toAbsolutePath());

        {
            Statement statement = connection.createStatement();

            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS players (
                        name TEXT(16),
                        inventory TEXT,
                        coins INTEGER,
                        class TEXT
                    );
                    """);

            statement.close();
        }

        players = new HashMap<>();

        try (Statement statement = connection.createStatement()) {
            try (ResultSet result = statement.executeQuery("SELECT name, inventory, coins, class FROM players")) {
                while (result.next()) {
                    players.put(
                        result.getString("name"),
                        new PlayerField(
                            connection,
                            result.getString("name"),
                            result.getString("inventory"),
                            result.getInt("coins"),
                            result.getString("class")
                        )
                    );
                }
            }
        }
    }

    @Subscribe
    public void onServerDisconnect(DisconnectEvent event) {
        String player = event.getPlayer().getUsername();

        event.getPlayer().getCurrentServer()
                .map(o -> o.getServerInfo().getName())
                .filter(o -> ports.containsKey(o))
                .map(o -> ports.get(o))
                .ifPresent(server -> {
                    var st = messaging.sendMessage(server, o -> {
                        o.writeUTF("GetItems");
                        o.writeUTF(player);
                    });
                    String data = st.readUTF();
                    String class_name = st.readUTF();

                    PlayerField f = getPlayer(player);
                    f.setInventory(data);
                    if (class_name.isEmpty()) {
                        f.setClass(null);
                    } else {
                        f.setClass(class_name);
                    }
                });
    }

    @Subscribe
    public void onServerKicked(KickedFromServerEvent event) {
        String player = event.getPlayer().getUsername();

        event.getPlayer().getCurrentServer()
                .map(o -> o.getServerInfo().getName())
                .filter(o -> ports.containsKey(o))
                .map(o -> ports.get(o))
                .ifPresent(server -> {
                    var st = messaging.sendMessage(server, o -> {
                        o.writeUTF("GetItems");
                        o.writeUTF(player);
                    });
                    String data = st.readUTF();
                    String class_name = st.readUTF();

                    PlayerField f = getPlayer(player);
                    f.setInventory(data);
                    if (class_name.isEmpty()) {
                        f.setClass(null);
                    } else {
                        f.setClass(class_name);
                    }
                });
    }

    @Subscribe
    public void onServerConnect(ServerConnectedEvent event) {
        String player = event.getPlayer().getUsername();

        event.getPreviousServer()
                .map(o -> o.getServerInfo().getName())
                .filter(o -> ports.containsKey(o))
                .map(o -> ports.get(o))
                .ifPresent(server -> {
                    var st = messaging.sendMessage(server, o -> {
                        o.writeUTF("GetItems");
                        o.writeUTF(player);
                    });
                    String data = st.readUTF();
                    String class_name = st.readUTF();

                    PlayerField f = getPlayer(player);
                    f.setInventory(data);
                    if (class_name.isEmpty()) {
                        f.setClass(null);
                    } else {
                        f.setClass(class_name);
                    }
                });

        Optional.of(event.getServer())
                .map(o -> o.getServerInfo().getName())
                .filter(o -> ports.containsKey(o))
                .map(o -> ports.get(o))
                .ifPresent(server -> {
                    messaging.sendMessage(server, o -> {
                        o.writeUTF("SetItems");
                        o.writeUTF(player);
                        PlayerField f = getPlayer(player);
                        if (f.getInventory() == null) {
                            o.writeUTF("");
                        } else {
                            o.writeUTF(f.getInventory());
                        }
                        if (f.getClass_name() == null) {
                            o.writeUTF("");
                        } else {
                            o.writeUTF(f.getClass_name());
                        }
                    });
                });
    }

    public PlayerField getPlayer(String name) {
        if (!players.containsKey(name))
            return insertPlayer(name, null, 0, null);
        return players.get(name);
    }

    public PlayerField insertPlayer(String name, String inventory, int coins, String class_name) {
        PlayerField field = new PlayerField(connection, name, inventory, coins, class_name);

        try (PreparedStatement statement = connection.prepareStatement("INSERT INTO players VALUES (?, ?, ?, ?)")) {
            statement.setString(1, name);
            statement.setString(2, inventory);
            statement.setInt(3, coins);
            statement.setString(4, class_name);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }

        players.put(name, field);

        return field;
    }
}