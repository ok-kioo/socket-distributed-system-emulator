package br.upe.siga.dispatcher;

import java.util.List;

public class DispatcherApp {
    public static void main(String[] args) throws Exception {
        List<String> instances = List.of(
                "app1:12345",
                "app2:12345",
                "app3:12345"
        );

        Dispatcher dispatcher = new Dispatcher(12345, instances);
        dispatcher.start();
    }
}