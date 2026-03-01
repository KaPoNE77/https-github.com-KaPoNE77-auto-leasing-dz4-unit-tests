package ru.bell.dao;

import ru.bell.db.ConnectionManager;
import ru.bell.model.Customer;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CustomersDao {

    private final Connection connection;

    public CustomersDao(Connection connection) {
        this.connection = connection;
    }

    /**
     * Метод создания клиента
     * @param customer - объект добавленного клиента
     * @return объект {@link Customer}
     *
     */
    public Customer addCustomer(Customer customer) {
        String sql = """
                INSERT INTO customers(name, passport, phone)
                VALUES (?, ?, ?)
                RETURNING id
                """;

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.setString(1, customer.getName());
            stmt.setString(2, customer.getPassport());
            stmt.setString(3, customer.getPhone());

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    //customer.setId(rs.getInt("id"));
                    //customer.setId(rs.getLong("1"));
                    customer.setId(rs.getLong("id"));
                    System.out.println("DEBUG id from DB = " + rs.getLong("id"));
                    return customer;
                }
            }
            throw new SQLException("Не удалось получить id после вставки клиента");

        } catch (SQLException e) {
            throw new RuntimeException("Клиент не добавлен в БД" + e);
        }
    }

    // Метод просмотра всех клиентов
    public List<Customer> showAllCustomers() {

        String sql = """
                SELECT * FROM customers
                """;
        List<Customer> allCustomers = new ArrayList<>();
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    allCustomers.add(mapRowToCustomer(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка при получении списка автомобилей", e);
        }
        return allCustomers;
    }

    private Customer mapRowToCustomer(ResultSet rs) throws SQLException {
        Customer customer = new Customer();
        customer.setId(rs.getInt("id"));
        customer.setName(rs.getString("name"));
        customer.setPassport(rs.getString("passport"));
        customer.setPhone(rs.getString("phone"));
        return customer;
    }

    public int countByVin(String vin) {
        String sql = """
            SELECT COUNT(*) FROM cars WHERE vin = ?
            """;
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, vin);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1); // возвращаем всегда 1 строку
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("VIN машины не найден", e);
        }
        return 0;
    }

    public Optional<Customer> findByPassportAndPhone(String value) {

        String sql = """
                SELECT id, name, passport, phone
                FROM customers
                WHERE passport = ? OR phone = ?
                """;

        try (Connection connection = ConnectionManager.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.setString(1, value);
            stmt.setString(2, value);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    Customer customer = new Customer();
                    customer.setId(rs.getInt("id"));
                    customer.setName(rs.getString("name"));
                    customer.setPassport(rs.getString("passport"));
                    customer.setPhone(rs.getString("phone"));

                    return Optional.of(customer);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка поиска клиента по одному из параметров: " +
                    "по паспорту или по номеру телефона", e);
        }
        return Optional.empty();
    }

    public List<Customer> findByFio(String value) {

        String sql = """
                SELECT id, name, passport, phone
                FROM customers
                WHERE name = ?
                """;

        try (Connection connection = ConnectionManager.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.setString(1, value);

            List<Customer> tempList = new ArrayList<>();

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Customer customer = new Customer();
                    customer.setId(rs.getInt("id"));
                    customer.setName(rs.getString("name"));
                    customer.setPassport(rs.getString("passport"));
                    customer.setPhone(rs.getString("phone"));

                    tempList.add(customer);
                }
                return tempList;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка поиска клиента по ФИО: ", e);
        }
    }

    /**
     * Метод для удаления клиента по ФИО
     * @param name - ФИО клиента
     * @return - удалён клиент или нет
     */
    public boolean deleteCustomerFrom(String name) {
        if (name == null || name.isBlank()) {
            System.out.println("Некорректные ФИО");
            return false;
        }

        name = name.trim(); // подумать о том какой ввод - все заглавные или только первые, или все прописные

        String sql = """
                DELETE FROM customers
                WHERE name = ?
                """;

        try (Connection connection = ConnectionManager.getConnection();
            PreparedStatement stmt = connection.prepareStatement(sql)) {
                stmt.setString(1, name);

                int deletedCust = stmt.executeUpdate(); // указываем, сколько строк удалили

            if (deletedCust == 0) {
                System.out.println("Клиент с таким ФИО не найден");
                return false;
            }

            System.out.println("Клиент удалён");
            return true;
        } catch (SQLException e) {
                throw new RuntimeException("Ошибка удаления клиента", e);
        }
    }

}
