package ru.bell.model;

import ru.bell.constant.LeasingContractStatus;
import ru.bell.constant.PaymentStatus;

import java.math.BigDecimal;
import java.util.List;

/**
 * Модель договора лизинга.
 *
 * <p>Содержит информацию о параметрах договора, автомобиле, клиенте,
 * списке платежей и текущем статусе договора.</p>
 */
public class LeasingContract {

    /**
     * Номер договора лизинга.
     */
    private Integer number;

    /**
     * Срок действия договора (обычно в месяцах).
     */
    private Integer duration;

    /**
     * Первоначальный взнос по договору.
     */
    private BigDecimal downPayment;

    /**
     * Процентная ставка по договору.
     */
    private Integer rate;

    /**
     * Текущий статус договора лизинга.
     */
    private LeasingContractStatus leasingContractStatus;

    /**
     * Автомобиль, переданный в лизинг.
     */
    private Car car;

    /**
     * Клиент, оформивший договор лизинга.
     */
    private Customer customer;

    /**
     * Список платежей по договору.
     */
    private List<Payment> payments;

    /**
     * Конструктор по умолчанию.
     */
    public LeasingContract() {

    }

    /**
     * Создаёт договор лизинга с указанными параметрами.
     *
     * <p>Статус договора по умолчанию устанавливается как
     * {@link LeasingContractStatus#ACTIVE}.</p>
     *
     * @param number       номер договора
     * @param duration     срок действия договора
     * @param downPayment первоначальный взнос
     * @param rate         процентная ставка
     * @param car          автомобиль
     * @param customer     клиент
     */
    public LeasingContract(Integer number, Integer duration, BigDecimal downPayment, Integer rate, Car car, Customer customer) {
        this.number = number;
        this.duration = duration;
        this.downPayment = downPayment;
        this.rate = rate;
        this.leasingContractStatus = LeasingContractStatus.ACTIVE;
        this.car = car;
        this.customer = customer;
    }

    /**
     * Возвращает номер договора.
     *
     * @return the number
     */
    public Integer getNumber() {
        return number;
    }

    /**
     * Устанавливает номер договора.
     *
     * @param number the number
     */
    public void setNumber(Integer number) {
        this.number = number;
    }

    /**
     * Возвращает срок действия договора.
     *
     * @return the duration
     */
    public Integer getDuration() {
        return duration;
    }

    /**
     * Устанавливает срок действия договора.
     *
     * @param duration the duration
     */
    public void setDuration(Integer duration) {
        this.duration = duration;
    }

    /**
     * Возвращает первоначальный взнос.
     *
     * @return the down payment
     */
    public BigDecimal getDownPayment() {
        return downPayment;
    }

    /**
     * Устанавливает первоначальный взнос.
     *
     * @param downPayment the down payment
     */
    public void setDownPayment(BigDecimal downPayment) {
        this.downPayment = downPayment;
    }

    /**
     * Возвращает процентную ставку.
     *
     * @return the rate
     */
    public Integer getRate() {
        return rate;
    }

    /**
     * Устанавливает процентную ставку.
     *
     * @param rate the rate
     */
    public void setRate(Integer rate) {
        this.rate = rate;
    }

    /**
     * Возвращает текущий статус договора.
     *
     * @return the leasing contract status
     */
    public LeasingContractStatus getLeasingContractStatus() {
        return leasingContractStatus;
    }

    /**
     * Устанавливает статус договора.
     *
     * @param leasingContractStatus the leasing contract status
     */
    public void setLeasingContractStatus(LeasingContractStatus leasingContractStatus) {
        this.leasingContractStatus = leasingContractStatus;
    }

    /**
     * Возвращает автомобиль по договору.
     *
     * @return the car
     */
    public Car getCar() {
        return car;
    }

    /**
     * Устанавливает автомобиль по договору.
     *
     * @param car the car
     */
    public void setCar(Car car) {
        this.car = car;
    }

    /**
     * Возвращает клиента договора.
     *
     * @return the customer
     */
    public Customer getCustomer() {
        return customer;
    }

    /**
     * Устанавливает клиента договора.
     *
     * @param customer the customer
     */
    public void setCustomer(Customer customer) {
        this.customer = customer;
    }

    /**
     * Возвращает список платежей.
     *
     * @return the payments
     */
    public List<Payment> getPayments() {
        return payments;
    }

    /**
     * Устанавливает список платежей.
     *
     * @param payments the payments
     */
    public void setPayments(List<Payment> payments) {
        this.payments = payments;
    }

    /**
     * Метод peekNextPayment() без изменения статуса платежа
     * @return возвращаем первый неоплаченный платёж
     */
//    public Payment peekNextPayment() {
////        if (payments == null) return null;
////
////        return payments.stream()
////                .filter(p -> p.getStatus() == PaymentStatus.UNPAID)
////                .findFirst()
////                .orElse(null);
//
//    }

    /**
     * Оплачивает следующий неоплаченный платёж.
     *
     * <p>Метод находит первый платёж со статусом {@link PaymentStatus#UNPAID},
     * переводит его в статус {@link PaymentStatus#PAID} и возвращает его.</p>
     *
     * @return оплаченный платёж
     * @throws IllegalStateException если все платежи уже оплачены
     */
    public Payment payNextPayment(Payment payment) {

//        Payment payment = peekNextPayment();
//        Payment payment = pa;
        if (payment == null) return null;
        payment.setStatus(PaymentStatus.PAID);
        return payment;

    }
}
