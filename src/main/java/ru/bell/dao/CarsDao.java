package ru.bell.dao;

import ru.bell.constant.CarStatus;
import ru.bell.db.ConnectionManager;
import ru.bell.model.Car;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CarsDao {

    private final Connection connection;

    public CarsDao(Connection connection) {
        this.connection = connection;
    }

    /**
     * Класс создания машины
     *
     * @param car - объект создаваемой машины
     * @return объект {@link Car}
     *
     */
    public Car addCar(Car car) {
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
        } catch (SQLException e) {
            throw new RuntimeException("Автомобиль не добавлен в БД" + e);
        }
    }

    /**
     * Метод обновления статуса автомобиля
     * @param vin - VIN автомобиля
     * @param status - статус автомобиля
     */
    public void updateStatusLeasing(String vin, String status) {
        String sql = """
                UPDATE cars
                SET statusAboutLeasing = ?
                WHERE vin = ?
                """;
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, status);
            stmt.setString(2, vin);

            int updatedRows = stmt.executeUpdate();

            if (updatedRows == 0) {
                throw new SQLException("Автомобиль с VIN " + vin + " не найден");
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка в обновлении статуса", e);
        }
    }

    /**
     * Метод просмотра всех доступных автомобилей
     * @return список автомобилей
     */
    public List<Car> returnAllCars() {

                String sql = """
                SELECT vin, brand, model, year, price, statusaboutleasing
                FROM cars
                """;

        List<Car> allCars = new ArrayList<>();

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    allCars.add(mapRowToCar(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка при получении списка автомобилей", e);
        }
        return allCars;
    }

    /**
     * Метод поиска автомобиля по 1 или 3 параметрам
     * @param parameter - параметр(ы) поиска
     * @return - список автомобилей
     */
    public List<Car> searchCars(String parameter) {
        if (parameter == null || parameter.isBlank()) return List.of();

        String[] p = parameter.trim().split("\\s+");

        StringBuilder sql = new StringBuilder("""
                SELECT vin, brand, model, year, price, statusAboutLeasing
                FROM cars
                WHERE 1=1
                """);

        List<Object> params = new ArrayList<>();

        if (p.length == 1) {
            sql.append(" AND (LOWER(brand) = ? OR LOWER(model) = ? OR year = ?)");
            String token = p[0].toLowerCase();

            params.add(token);
            params.add(token);
            //year - параметр: если не число - ставим -1 (когда не находим по году)
            try {
                params.add(Integer.parseInt(p[0]));
            } catch (NumberFormatException e) {
                params.add(-1); // если не число, то добавим заведомо несуществующее значение
            }

        } else if (p.length == 3) {
            sql.append(" AND LOWER(brand) = ? AND LOWER(model) = ? AND year = ?");
            params.add(p[0].toLowerCase());
            params.add(p[1].toLowerCase());

            try{
                params.add(Integer.parseInt(p[2]));
            } catch (NumberFormatException e) {
                return List.of(); // год - не число, считаем, что не нашли
            }
        } else {
            return List.of();
        }
        // стабильный порядок вывода (удобно пользователю)
        sql.append(" ORDER BY brand, model, year, vin");

        List<Car> result = new ArrayList<>();

        try (PreparedStatement stmt = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                stmt.setObject(i + 1, params.get(i));
            }

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    result.add(mapRowToCar(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка поиска автомобиля", e);
        }
        return result;
    }

    private Car mapRowToCar(ResultSet rs) throws SQLException {
        Car car = new Car();
        car.setVin(rs.getString("vin"));
        car.setBrand(rs.getString("brand"));
        car.setModel(rs.getString("model"));
        car.setYear(Integer.parseInt(rs.getString("year"))); // корректно обрабатывается null
        car.setPrice(rs.getBigDecimal("price"));
        car.setStatusAboutLeasing(rs.getString("statusaboutleasing").equals("AVAILABLE_FOR_LEASING") ? CarStatus.AVAILABLE_FOR_LEASING : CarStatus.IN_LEASING);
        return car;
    }

    /**
     * Метод возращает true, если авто было свободно и его "забронировали" (перевели в IN_LEASING)
     * @param vin - VIN искомого автомобиля
     * @return true/false
     */
    public boolean reserveForLeasing(String vin) {
        String sql = """
                UPDATE cars
                SET statusAboutLeasing = ?
                WHERE vin = ? AND statusAboutLeasing = ?
                """;

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, CarStatus.IN_LEASING.name());
            stmt.setString(2, vin);
            stmt.setString(3, CarStatus.AVAILABLE_FOR_LEASING.name());
            int update = stmt.executeUpdate();
            return update == 1;
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка резервирования авто", e);
        }
    }

    /**
     * Выполняет поиск машины по VIN
     *
     * @param vin - VIN автомобиля
     * @return - автомобиль
     */
    public Optional<Car> findByVin(String vin) {

        String sql = """
                SELECT vin, brand, model, year, price, statusAboutLeasing
                FROM cars
                WHERE vin = ?
                """;

//        try (Connection connection = ConnectionManager.getConnection();
//             PreparedStatement stmt = connection.prepareStatement(sql)) {
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.setString(1, vin);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    Car car = new Car();
                    car.setVin(rs.getString("vin"));
                    car.setBrand((rs.getString("brand")));
                    car.setModel(rs.getString("model"));
                    car.setYear(rs.getInt("year"));
                    car.setPrice(rs.getBigDecimal("price"));

                    String statusStr = rs.getString("statusAboutLeasing");
//                    car.setStatusAboutLeasing(
//                            statusStr == null ? CarStatus.AVAILABLE_FOR_LEASING : CarStatus.valueOf(statusStr.trim())
                    car.setStatusAboutLeasing(statusStr == null ? null : CarStatus.valueOf(statusStr.trim()));

                    return Optional.of(car);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка поиска машины по VIN", e);
        }
        return Optional.empty();
    }


    public void setLeasingStatus(String vin) {
        if (vin == null || vin.isBlank()) {
            System.out.println("Некорректный VIN");
            return;
        }

        String sql = """
                UPDATE cars
                SET statusAboutLeasing = ?
                WHERE vin = ?
                """;

        try (Connection connection = ConnectionManager.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.setString(1, CarStatus.IN_LEASING.name());
            stmt.setString(2, vin);

            int updatedRows = stmt.executeUpdate();

            if (updatedRows == 0) {
                System.out.println("Автомобиль с таким VIN не найден");
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка обновления статуса автомобиля", e);
        }
    }

    public void returnToAvailable(String vin) {

        if (vin == null || vin.isBlank()) {
            System.out.println("Некорректный VIN");
            return;
        }

        String sql = """
                UPDATE cars
                SET statusAboutLeasing = ?
                WHERE vin = ?
                """;

        try (Connection connection = ConnectionManager.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.setString(1, CarStatus.AVAILABLE_FOR_LEASING.name());
            stmt.setString(2, vin);

            int updated = stmt.executeUpdate();

            if (updated == 0) {
                System.out.println("Автомобиль с таким VIN не найден");
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка возврата автомобиля в статус AVAILABLE_FOR_LEASING", e);
        }
    }

    // Метод просмотра всех доступных автомобилей

    /**
     * Метод просмотра всех доступных автомобилей
     * @return список автомобилей
     */
    public List<Car> getAvailableCars() {

        String sql = """
                SELECT vin, brand, model, year, price, statusAboutLeasing
                FROM cars 
                WHERE statusAboutLeasing = 'AVAILABLE_FOR_LEASING'
                """;
        //List<Car> availableCars = new ArrayList<>();
        List<Car> cars = new ArrayList<>();
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    cars.add(mapRowToCar(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка при получении списка автомобилей", e);
        }
        return cars;
    }

    /**
     * Метод удаления автомобиля по VIN и который не находится в лизинге
     * @param vin - VIN автомобиля, который удаляем
     * @return удалён автомобиль или нет
     */
    public boolean deleteCarFromBD(String vin) {
        if (vin == null || vin.isBlank()) {
            System.out.println("Некорректный VIN");
            return false;
        }

        vin = vin.trim().toUpperCase();

        String sql = """
                DELETE FROM cars
                WHERE vin = ?
                  AND statusAboutLeasing = ?
                """;

        try (Connection connection = ConnectionManager.getConnection();
            PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.setString(1, vin);
            stmt.setString(2, CarStatus.AVAILABLE_FOR_LEASING.name());

            int deleted = stmt.executeUpdate(); // указываем, сколько срок удалили

            if (deleted == 0) { // тут 2 варианта: либо нет VIN, либо авто в лизинге
                // Чтобы выводить более точно - надо писать отдельный SELECT
                System.out.println("Автомобиль с таким VIN не найден");
                return false;
            }

            System.out.println("Автомобиль удалён");
            return true;
        } catch (SQLException e) {
            throw new RuntimeException ("Ошибка удаления автомобиля из БД", e);
        }
    }
}
