package ru.bell.db;

import ru.bell.config.JDBCConnect;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class ConnectionManager {

    private static final String HOST = "localhost";
    public static final String PORT = "5432";
    public static final String USER = "postgres";
    public static final String PASSWORD = "postgres";
    public static final String TARGET_DB = "autoleasing";

    private ConnectionManager() {}

    // Подключение к рабочей БД
    public static Connection getConnection() throws SQLException {
        String url = "jdbc:postgresql://" + HOST + ":" + PORT + "/" + TARGET_DB;
        return DriverManager.getConnection(url, USER, PASSWORD);
    }

    // Подключение к системной БД для проверки существования autoleasing
    public static Connection getSystemConnection() throws SQLException {
        String url = "jdbc:postgresql://" + HOST + ":" + PORT + "/postgres";
        return DriverManager.getConnection(url, USER, PASSWORD);
    }

    public static String getTargetDBName() {
        return TARGET_DB;
    }




//    //Подключение к БД postgres
//    public static Connection getSystemConnection() {
//        Connection connection = null;
//        String url = "";
//        try {
//            url = DB_URL + HOST + ":" + PORT + "/" + TARGET_DB;
//            connection = DriverManager.getConnection(url, ADMIN_USER, ADMIN_PASSWORD);
//        } catch (SQLException e) {
//            e.printStackTrace();
//        }
//        return connection;
//    }
//
//    public static String getTargetDbName() {
//        return TARGET_DB;
//    }
}
