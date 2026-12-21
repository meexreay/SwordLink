package ru.themixray.swordlink.velocity;

import com.google.common.io.ByteArrayDataInput;
import com.google.common.io.ByteArrayDataOutput;
import com.velocitypowered.api.proxy.Player;
import ru.themixray.swordlink.util.SocketMessaging;

public class SocketMessagingImpl extends SocketMessaging {
    private SwordLinkInstance instance;

    public SocketMessagingImpl(SwordLinkInstance instance) {
        super(instance.password, instance.port);

        this.instance = instance;
    }

    @Override
    public void onRecv(int port, ByteArrayDataInput msg, ByteArrayDataOutput output) {
        String command = msg.readUTF();

        switch (command) {
            case "GetItems" -> {
                String player = msg.readUTF();

                instance.server.getPlayer(player)
                        .flatMap(Player::getCurrentServer)
                        .map(o -> o.getServerInfo().getName())
                        .ifPresent(server -> {
                            if (!instance.ports.containsKey(server)) return;

                            String data = instance.messaging.sendMessage(instance.ports.get(server), o -> {
                                o.writeUTF("GetItems");
                                o.writeUTF(player);
                            }).readUTF();

                            instance.getPlayer(player).setInventory(data);
                        });

                String data = instance.getPlayer(player).getInventory();

                if (data != null) {
                    output.writeBoolean(true);
                    output.writeUTF(data);
                } else {
                    output.writeBoolean(false);
                }
            }
            case "DepositCoins" -> {
                String player = msg.readUTF();
                int coins = msg.readInt();

                PlayerField field = instance.getPlayer(player);
                field.setCoins(field.getCoins() + coins);
            }
            case "GetCoins" -> {
                String player = msg.readUTF();

                PlayerField field = instance.getPlayer(player);

                output.writeInt(field.getCoins());
            }
        }
    }
}
