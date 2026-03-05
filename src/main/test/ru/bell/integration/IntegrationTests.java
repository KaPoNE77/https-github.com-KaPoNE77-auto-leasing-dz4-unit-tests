package ru.bell.integration;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ru.bell.constant.PaymentStatus;
import ru.bell.dao.PaymentDao;
import ru.bell.model.Payment;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Интеграционные тесты для PaymentDao.findNextUnpaid")
public class IntegrationTests {

    private Connection connection;

    @BeforeEach
    void init() throws Exception {
        connection = DriverManager.getConnection(
//                "jdbc:h2:mem:test;DB_CLOSE_DELAY=-1"
                "jdbc:h2:mem:" + UUID.randomUUID()
        );

        try (Statement stmt = connection.createStatement()) {
            stmt.execute("DROP TABLE IF EXISTS payments");
            stmt.execute("""
                    CREATE TABLE payments (
                        number_contract INT NOT NULL,
                        payment_number INTEGER NOT NULL,
                        amount DECIMAL(12,2) NOT NULL,
                        status VARCHAR(8) NOT NULL
                    )
            """);
        }
    }

    @AfterEach
    void close() throws Exception {
        connection.close();
    }

    private void insert(int contract, int number, BigDecimal amount, String status) throws Exception {

        try (PreparedStatement ps = connection.prepareStatement("""
            INSERT INTO payments(number_contract, payment_number, amount, status)
            VALUES (?, ?, ?, ?)
        """)) {
            ps.setInt(1, contract);
            ps.setInt(2, number);
            ps.setBigDecimal(3, amount.setScale(2));
            ps.setString(4, status);

            ps.executeUpdate();
        }
    }

    @Test
    @DisplayName("Должны возвращать пустой Optional, когда нет платежей для контракта")
    void noPayments_returnsEmpty() {

        PaymentDao dao = new PaymentDao(connection);
        Optional<Payment> result = dao.findNextUnpaid(1);
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("Должны возвращать пустой Optional, когда все платежи в контракте нет неоплаченных платежей")
    void allPaid_returnsEmpty() throws Exception {
        insert(1, 1, BigDecimal.valueOf(1000), PaymentStatus.PAID.name());
        insert(1, 2, BigDecimal.valueOf(1000), PaymentStatus.PAID.name());

        PaymentDao dao = new PaymentDao((connection));
        Optional<Payment> result = dao.findNextUnpaid(1);
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("Должы возвращать платёж с наименьшим номером платежа")
    void returnsFirstUnpaid() throws Exception {
        insert(1, 5, BigDecimal.valueOf(5000), PaymentStatus.UNPAID.name());
        insert(1, 2, BigDecimal.valueOf(2000), PaymentStatus.UNPAID.name());
        insert(1, 7, BigDecimal.valueOf(7000), PaymentStatus.UNPAID.name());
        insert(1, 1, BigDecimal.valueOf(1000), PaymentStatus.PAID.name()); // не должен мешать

        PaymentDao dao = new PaymentDao((connection));

        Payment payment = dao.findNextUnpaid(1).orElseThrow();

        assertEquals(2, payment.getPaymentNumber());
        assertEquals(0, payment.getAmount().compareTo(new BigDecimal("2000.00")));
        assertEquals(PaymentStatus.UNPAID, payment.getStatus());
    }

    @Test
    @DisplayName("Должны игнорировать платежи, относящиеся к другому договору")
    void ignoreOtherContracts() throws Exception {
        insert(2, 1, BigDecimal.valueOf(1000), PaymentStatus.UNPAID.name());
        insert(1, 3, BigDecimal.valueOf(3000), PaymentStatus.UNPAID.name());

        PaymentDao dao = new PaymentDao((connection));
        Payment payment = dao.findNextUnpaid(1).orElseThrow();
        assertEquals(3, payment.getPaymentNumber());

    }
}
