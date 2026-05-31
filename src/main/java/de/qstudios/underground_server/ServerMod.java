package de.qstudios.underground_server;

import de.qstudios.extmgr.ModfileImplementation;

public interface ServerMod extends ModfileImplementation {
    void onPlayerJoin(String username);

    void afterPlayerLeave(String username);

    void beforePlayerLeave(String username);

    void activity();

    void afterLogin(String username);

    void onLaunch();

    void onGameStart(String username);

    void onEnable();

    void onServerQuit();
}
