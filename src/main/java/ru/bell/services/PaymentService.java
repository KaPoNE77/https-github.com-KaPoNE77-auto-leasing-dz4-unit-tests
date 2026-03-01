package ru.bell.services;

import ru.bell.dao.PaymentDao;
import ru.bell.model.Payment;

import java.util.List;

import static ru.bell.db.ConnectionManager.getConnection;

/**
 * Класс для работы с платежами из БД
 */
public class PaymentService {

    private final PaymentDao paymentDao;
    private final LeasingContractService leasingContractService;

    public PaymentService(LeasingContractService leasingContractService) {
        this.paymentDao = new PaymentDao(getConnection());
        this.leasingContractService = leasingContractService;
    }

    /**
     * Метод получает следующий неоплаченный платёж
     *
     * @param contractNumber - номер договора
     * @return - возвращает платёж
     */
    public Payment getNextUnpaid(int contractNumber) {

        return paymentDao.findNextUnpaid(contractNumber).orElse(null);
    }

    /**
     * Метод оплачивает сумму по платежу
     *
     * @param contractNumber - номер договора
     * @param paymentNumber  - номер платежа
     * @return - платёж
     */
    public boolean markPaid(int contractNumber, int paymentNumber) {
        return paymentDao.markPaid(contractNumber, paymentNumber);
    }

    public List<Payment> getPaymentsList(int contractNumber) {
        List<Payment> paymentList = paymentDao.getAllPayment(contractNumber).orElse(List.of());
        leasingContractService.leasingContract.setPayments(paymentList);
        return paymentList;
    }

}
