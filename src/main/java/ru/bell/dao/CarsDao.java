package ru.bell.dao;

import ru.bell.model.Car;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;

public class CarsDao {

    private final Connection connection;

    public CarsDao(Connection connection) {
        this.connection = connection;
    }

    // Метод создания записи в таблице
    public Car createColumn (Car car) throws SQLException {
        String sql = """
                INSERT INTO cars(vin, brand, model, year, price, statusAboutLeasing)
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, car.getVin());
            stmt.setString(2, car.getBrand());
            stmt.setString(3, car.getModel());
            if (car.getYear() != null) {
                stmt.setInt(4, car.getYear());
            } else {
                stmt.setNull(4, Types.INTEGER);
            }
            stmt.setBigDecimal(5, car.getPrice());
            stmt.setString(6, car.getStatusAboutLeasing().name());


            if (stmt.executeUpdate() == 0) {
                throw new SQLException("Не удалось создать автомобиль, нет изменённых строк");
            }
            return car;
        }
    }


    // Метод обновления записи в таблице

    // Метод просмотра записи в таблице

    // Метод удления записи в таблице
}
