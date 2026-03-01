package ru.bell.dao;

import ru.bell.constant.LeasingContractStatus;
import ru.bell.constant.PaymentStatus;
import ru.bell.model.LeasingContract;
import ru.bell.model.Payment;
import ru.bell.services.LeasingContractService;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Класс для работы с платежами
 */
public class PaymentDao {

    private final Connection connection;
//    private final LeasingContract leasingContract;

    public PaymentDao(Connection connection) {
        this.connection = connection;
//        this.leasingContract = leasingContract;
    }

    public Payment addPayments(Payment payment, Integer contractNumber) {
        String sql = """
                INSERT INTO payments(number_contract, payment_number, amount, status)
                VALUES (?, ?, ?, ?)
                """;

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.setInt(1, contractNumber);
            stmt.setInt(2, payment.getPaymentNumber());
            stmt.setBigDecimal(3, payment.getAmount());
            stmt.setString(4, payment.getStatus().name());
            stmt.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException("Ошибка вставки платежа: " + e);
        }
        return null;
    }

    /**
     * Метод, который возвращает первый неоплаченный платёж
     * @param contractNumber - номер договора
     * @return - первый неоплаченный платёж
     */
    public Optional<Payment> findNextUnpaid(int contractNumber) {
        String sql = """
                SELECT payment_number, amount, status 
                FROM payments
                WHERE number_contract = ? AND status = ?
                ORDER BY payment_number
                LIMIT 1
                """;
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, contractNumber);
            stmt.setString(2, PaymentStatus.UNPAID.name());

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    Payment pay = new Payment();
                    pay.setPaymentNumber(rs.getInt("payment_number"));
                    pay.setAmount(rs.getBigDecimal("amount"));
                    pay.setStatus(PaymentStatus.valueOf(rs.getString("status").trim()));
                    return Optional.of(pay);
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка чтения следующего неоплаченного платежа", e);
        }
    }

    /**
     * Сумма следующего неоплаченного платежа
     * @param contractNumber - номер договора
     * @return - следующий неоплаченный платёж
     */
    public Optional<BigDecimal> findNextUnpaidAmount(int contractNumber) {
        String sql = """
                SELECT amount
                FROM payments
                WHERE number_contract = ? AND status = ?
                ORDER BY payment_number
                LIMIT 1
                """;

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, contractNumber);
            stmt.setString(2, PaymentStatus.UNPAID.name());

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(rs.getBigDecimal("amount"));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка чтения суммы следующего платежа", e);
        }
    }

    /**
     * Помечаем платёж оплаченным, если он был в статусе UNPAID
     */
    public boolean markPaid(int contractNumber, int paymentNumber) {
        String sql = """
                UPDATE payments
                SET status = ?
                WHERE number_contract = ? AND payment_number = ? AND status = ?
                """;

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, PaymentStatus.PAID.name());
            stmt.setInt(2, contractNumber);
            stmt.setInt(3, paymentNumber);
            stmt.setString(4, PaymentStatus.UNPAID.name());
            return stmt.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка обновления статуса платежа", e);
        }
    }

    /**
     * Метод проверяет - есть ли ещё неоплаченные платежи
     * @param contractNumber
     * @return
     */
    public boolean hasUnpaid(int contractNumber) {
        String sql = """
                SELECT 1 
                FROM payments 
                WHERE number_contract = ? AND status = ? LIMIT 1
                """;

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, contractNumber);
            stmt.setString(2, PaymentStatus.UNPAID.name());

            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка проверки неоплаченных платежей", e);
        }
    }

    public Optional<List<Payment>> getAllPayment(int contractNumber) {
        String sql = """
                SELECT payment_number, amount, status 
                FROM payments
                WHERE number_contract = ? AND status = ?
                ORDER BY payment_number
                """;
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, contractNumber);
            stmt.setString(2, PaymentStatus.UNPAID.name());

            List<Payment> paymentList = new ArrayList<>();
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Payment pay = new Payment();
                    pay.setPaymentNumber(rs.getInt("payment_number"));
                    pay.setAmount(rs.getBigDecimal("amount"));
                    pay.setStatus(PaymentStatus.valueOf(rs.getString("status").trim()));
                    paymentList.add(pay);
                }
            }
            return Optional.of(paymentList);
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка чтения следующего неоплаченного платежа", e);
        }
    }
}
