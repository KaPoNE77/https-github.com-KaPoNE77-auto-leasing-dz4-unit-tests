package ru.bell.config;

import java.sql.*;

/**
 * Конфиг соединения
 */
public class JDBCConnect {

    // Параметры подключения к серверу PostgreSQL
    public static final String DB_URL = "jdbc:postgresql://";
    public static final String HOST = "localhost";
    public static final int PORT = 5432;
    public static final String DB_NAME = "autoleasing_project";
    public static final String ADMIN_USER = "postgres";
    public static final String ADMIN_PASSWORD = "postgres"; // замените на ваш пароль
    public static Statement statement;

    public static String urlToDb(String dbName) {
        return DB_URL + HOST + ":" + PORT + "/" + DB_NAME;
    }

    public static void main(String[] args) {
        // имя новой БД
        String autoleasing_project = "autoleasing_project";

        String url = "jdbc:postgresql://localhost:5432/postgres";
        String user = "postgres";        // или другой суперпользователь
        String password = "postgres";    // его пароль
        try (Connection conn = DriverManager.getConnection(url, user, password);
             Statement stmt = conn.createStatement()) {
            String sql = "CREATE DATABASE mydb";
            stmt.executeUpdate(sql);
            System.out.println("База данных создана");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
