package br.upe.siga.app.response;

import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import java.util.Map;

public class Messages {
    private static final JedisPool jedisPool = new JedisPool("redis", 6379);

    public static void addMessage(String ip, String message) {
        try (Jedis jedis = jedisPool.getResource()) {
            jedis.hset("chat_messages", ip, message);
        }
    }

    public static Map<String, String> getMessages() {
        try (Jedis jedis = jedisPool.getResource()) {
            return jedis.hgetAll("chat_messages");
        }
    }
}