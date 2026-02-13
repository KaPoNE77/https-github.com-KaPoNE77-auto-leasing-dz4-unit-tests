package ru.bell.config;

import ru.bell.db.ConnectionManager;

import java.sql.*;

import static ru.bell.config.JDBCConnect.statement;

public class DatabaseInitializer implements Runnable {

    @Override
    public void run() {
        System.out.println("Проверяем таблицы БД");

        try {
            // Проверка и создание базы данных
            createDatabaseIfNotExists();

            // Проверка и создание таблиц
            createTablesIfNotExists();

            System.out.println("БД готова");
        } catch (SQLException e) {
            System.err.println("Ошибка инициализации БД");
            e.printStackTrace();
        }
    }

    // Проверяем существует ли БД. Если нет - то создаём её
    private void createDatabaseIfNotExists() throws SQLException {
        try (Connection sysConn = ConnectionManager.getSystemConnection();
             PreparedStatement stmt = sysConn.prepareStatement(
                     //"SELECT 1 FROM pg_database WHERE datname = autoleasing")) {
                     "SELECT 1 FROM pg_database WHERE datname = ?")) {

            stmt.setString(1, ConnectionManager.getTargetDBName());
            ResultSet rs = stmt.executeQuery();

            if (!rs.next()) {
                System.out.println("БД не найдена. Создаём БД.");

                try (Statement createStmt = sysConn.createStatement()) {
                    createStmt.executeUpdate(
                            "CREATE DATABASE " + ConnectionManager.getTargetDBName());
                }

                System.out.println("БД успешно создана.");
            } else {
                System.out.println("БД уже создана ранее");
            }
        }
    }

    // Проверка и создание таблиц
    private void createTablesIfNotExists() throws SQLException {

        try (Connection conn = ConnectionManager.getConnection();
             Statement stmt = conn.createStatement()) {

            //customer
            stmt.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS customers (
                        id SERIAL PRIMARY KEY,
                        name VARCHAR(50) NOT NULL,
                        passport VARCHAR(15) UNIQUE NOT NULL,
                        phone VARCHAR(15)
                    );
                    """);

            //cars
            stmt.executeUpdate("""
                                    CREATE TABLE IF NOT EXISTS cars (
                                        id SERIAL PRIMARY KEY,
                                        vin VARCHAR(20) UNIQUE NOT NULL,
                                        brand VARCHAR(20) NOT NULL,
                                        model VARCHAR(20) NOT NULL,
                                        year INT NOT NULL,
                                        price DECIMAL(12,2) NOT NULL,
                                        statusAboutLeasing VARCHAR(50) DEFAULT 'AVAILABLE'
                                    );
                    """);
            //payments
            stmt.executeUpdate("""
                                    CREATE TABLE IF NOT EXISTS payments (
                                        id SERIAL PRIMARY KEY,
                                        number_contract INT NOT NULL,
                                        payment_number INTEGER NOT NULL,
                                        amount DECIMAL(12,2) NOT NULL,
                                        status VARCHAR(8) NOT NULL
                                    );
                    """);
            System.out.println("Таблицы проверены и созданы");
        }
    }
}
