package com.example.sign_language.neural_network;

public class NetworkConfig {

    public static final String SERVER_IP = "192.168.0.102";
    public static final int SERVER_PORT = 8000;

    public static final String WS_URL =
            "ws://" + SERVER_IP + ":" + SERVER_PORT + "/ws";
}
