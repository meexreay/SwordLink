package ru.themixray.swordlink.velocity;

import lombok.Getter;
import lombok.Setter;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

@Getter
public class PlayerField {
    private final Connection connection;

    private final String name;
    private String inventory;
    private int coins;
    private String class_name;

    public PlayerField(Connection connection, String name, String inventory, int coins, String class_name) {
        this.connection = connection;

        this.name = name;
        this.inventory = inventory;
        this.coins = coins;
        this.class_name = class_name;
    }

    public void setInventory(String inventory) {
        try (PreparedStatement statement = connection.prepareStatement("UPDATE players SET inventory = ? WHERE name = ?")) {
            statement.setString(1, inventory);
            statement.setString(2, getName());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        this.inventory = inventory;
    }

    public void setCoins(int coins) {
        try (PreparedStatement statement = connection.prepareStatement("UPDATE players SET coins = ? WHERE name = ?")) {
            statement.setInt(1, coins);
            statement.setString(2, getName());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        this.coins = coins;
    }

    public void setClass(String class_name) {
        try (PreparedStatement statement = connection.prepareStatement("UPDATE players SET class = ? WHERE name = ?")) {
            statement.setString(1, class_name);
            statement.setString(2, getName());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        this.class_name = class_name;
    }
}
