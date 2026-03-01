package ru.bell.services;

import ru.bell.constant.CarStatus;
import ru.bell.constant.LeasingContractStatus;
import ru.bell.constant.PaymentStatus;
import ru.bell.dao.PaymentDao;
import ru.bell.db.ConnectionManager;
import ru.bell.model.Car;
import ru.bell.model.Customer;
import ru.bell.model.LeasingContract;
import ru.bell.model.Payment;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;

import static java.lang.String.format;
import static java.lang.String.valueOf;
import static ru.bell.config.AsyncExecutor.submitIo;
import static ru.bell.config.AsyncExecutor.submitWork;
import static ru.bell.db.ConnectionManager.getConnection;
import static ru.bell.validate.InputValidation.customerValidation;
import static ru.bell.util.FormatUtils.formatRuble;
import static ru.bell.util.FormatUtils.formatRubleWithCents;
import static ru.bell.util.JsonFileUtils.readJsonArray;
import static ru.bell.util.JsonFileUtils.writeJsonArray;

/**
 * Сервис для работы с лизинговыми договорами.
 * <p>
 * Отвечает за:
 * <ul>
 *   <li>создание лизинговых договоров;</li>
 *   <li>расчёт ежемесячных платежей;</li>
 *   <li>формирование графика платежей;</li>
 *   <li>поиск и отображение информации по договорам;</li>
 *   <li>закрытие договоров после выполнения всех платежей;</li>
 *   <li>сохранение данных в JSON-файл.</li>
 * </ul>
 */
public class LeasingContractService {

    /**
     * Сервис для работы с автомобилями.
     */
    private final CarService carService;

    private final CopyOnWriteArrayList<LeasingContract> leasingContracts = new CopyOnWriteArrayList<>();
    private final AtomicBoolean loaded = new AtomicBoolean(false);

    /**
     * Список всех лизинговых договоров.
     */
    //private final List<LeasingContract> leasingContracts;

    /**
     * Список платежей текущего договора.
     */
    //private List<Payment> payments;
//
    /**
     * Текущий активный договор.
     */
    public LeasingContract leasingContract;

    private PaymentService paymentService;

    /**
     * Процентная ставка по договору (годовая).
     */
    private int rateConstatnt = 18;

    /**
     * Путь к JSON-файлу с договорами.
     */
    private final String path_to_leasing_contract_file = "src/main/leasing_contract.json";

    /**
     * Форматтер для отображения денежных значений.
     */
    private final DecimalFormat df = new DecimalFormat("#,##0.00");

    /**
     * Создаёт экземпляр сервиса лизинговых договоров.
     * <p>
     * Загружает список договоров из JSON-файла.
     *
     * @param carService сервис автомобилей
     */
    public LeasingContractService(CarService carService) {
        this.carService = carService;
        //leasingContracts = (CopyOnWriteArrayList<LeasingContract>)
        // readJsonArray(path_to_leasing_contract_file, LeasingContract.class);
        this.paymentService = new PaymentService(this);
        this.leasingContract = new LeasingContract();


        Thread loader = new Thread(() -> {
            try {
                List<LeasingContract> data =
                        readJsonArray(path_to_leasing_contract_file, LeasingContract.class);
                leasingContracts.addAll(data);
            } catch (Exception e) {
                System.out.println("Ошибка загрузки договоров: " + e.getMessage());
            } finally {
                loaded.set(true);
            }
        }, "contracts-loader");
        loader.start();
    }

    public boolean isLoaded() {
        return loaded.get();
    }

    private boolean ensureLoadedOrMessage() {
        if (!isLoaded() || !carService.isLoaded()) {
            System.out.println("Данные ещё грузятся, пожалуйста, подождите...");
            return false;
        }
        return true;
    }

    /**
     * Создаёт новый лизинговый договор.
     * <p>
     * В процессе:
     * <ul>
     *   <li>выполняется поиск автомобиля по VIN;</li>
     *   <li>рассчитывается ежемесячный платёж;</li>
     *   <li>формируется список платежей;</li>
     *   <li>автомобилю присваивается статус {@code IN_LEASING};</li>
     *   <li>договор сохраняется в файл.</li>
     * </ul>
     *
     * @param vin         VIN автомобиля
     * @param downPayment первоначальный взнос
     * @param duration    срок договора в месяцах
     * @param customer    клиент
     * @return созданный лизинговый договор
     */
    public LeasingContract addLeasingContract(String vin, BigDecimal downPayment, Integer duration, Customer customer) {
        if (!ensureLoadedOrMessage()) return null;

        // 1) Валидация входных данных
        if (customer == null) {
            System.out.println("Клиент не найден");
            return null;
        }
        if (vin == null || vin.isBlank()) {
            System.out.println("VIN не задан");
            return null;
        }
        vin = vin.trim().toUpperCase();

        if (duration == null || duration <= 0) {
            System.out.println("Срок договора введён некорректно");
            return null;
        }
        if (downPayment == null || downPayment.signum() < 0) {
            System.out.println("Первоначальный взнос введён некорректно");
            return null;
        }
        // 2) Ищем авто
        Car car = carService.getCarByVin(vin).orElse(null);
        if (car == null) {
            System.out.println("Автомобиль с таким VIN не найден");
            return null;
        }

        // 3) Проверяем статус (после получения маппинга с БД)
        CarStatus status = car.getStatusAboutLeasing();
        if (status == null) {
            System.out.println("Статус автомобиля не загружен (null). Проверьте маппинг из БД.");
            return null;
        }
        if (status != CarStatus.AVAILABLE_FOR_LEASING) {
            System.out.println("Автомобиль недоступен для лизинга");
            return null;
        }

        // 4) Проверка первоначального взноса
        if (car.getPrice() == null) {
            System.out.println("У автомобиля не задана цена");
            return null;
        }
        if (downPayment.compareTo(car.getPrice()) >= 0) {
            System.out.println("Первоначальный взнос не может быть больше или равен стоимости");
            return null;
        }

        // 5) Расчёт платежа
        BigDecimal monthPay = calculationRate(car, downPayment, duration);
        if (monthPay == null) {
            System.out.println("Не удалось рассчитать ежемесячный платёж");
            return null;
        }

        // 6) Создаём договор
        int id = generateId();
        LeasingContract newContract = new LeasingContract(id, duration, downPayment, rateConstatnt, car, customer);

        // 7) Создаём платежи с номером договора
        PaymentDao paymentDao = new PaymentDao(getConnection());
        for (int i = 0; i < duration; i++) {
//            paymentDao.addPayments(new Payment(i+1, monthPay), leasingContract.getNumber());
            paymentDao.addPayments(new Payment(i+1, monthPay), newContract.getNumber());
        }

        // 8) Меняем статус автомобиля потокобезопасно
        carService.setLeasingStatus(car.getVin());

        // 9) Обновляем память
        leasingContracts.add(newContract);
        saveAsync();

        return newContract;
    }

    /**
     * Возвращает информацию по активному договору.
     *
     * @param number номер договора
     * @return список строк с информацией о договоре
     * либо сообщение об отсутствии договора
     */
    public List<String> getActivesContract(String number) {
        if (!ensureLoadedOrMessage()) {
            return List.of("Данные ещё грузятся, пожалуйста, подождите");
        }
        LeasingContract contract = findByNumber(number);
        if (contract == null) {
            return List.of("Договор не найден");
        }

        // Проверка на битые договоры, например, в которых customer = null
        if (contract.getCustomer() == null) {
            return List.of("Договор найден, но в нём отсутствует клиент (данные повреждены).");
        }
        if (contract.getCar() == null) {
            return List.of("Договор найден, но в нём отсутствует автомобиль (данные повреждены).");
        }
        return getContractInfoLines(contract);
    }

    /**
     * Возвращает историю договоров по имени клиента.
     *
     * @param name ФИО клиента
     * @return список номеров договоров либо сообщение,
     * если договоры не найдены
     */
    public List<String> getHistoryOfContractsForCustomer(String name) {
        if (!ensureLoadedOrMessage()) return List.of("Данные ещё грузятся, пожалуйста, подождите");
        if (!customerValidation(name)) {
            return List.of("Клиент не найден");
        }
        List<String> numberContract = leasingContracts.stream()
                .filter(c -> c.getCustomer() != null)
                .filter(c -> c.getCustomer().getName().equals(name))
                .map(LeasingContract::getNumber)// или getId()
//                .map(x -> valueOf(x))
                .map(String::valueOf)
                .toList();
        return numberContract.isEmpty()? List.of("Договора не найдены"): numberContract;
    }

    /**
     * Метод считает ежемесячный платёж
     * @param car - объект автомобиль
     * @param downPayment - первоначальный взнос
     * @param duration - срок в месяцах
     * @return - возвращает расчитанный ежемесячный платёж в {@link BigDecimal}
     */

    private BigDecimal calculationRate(Car car, BigDecimal downPayment, Integer duration) {

        int months = duration;
        if (months <= 0) return null;

        BigDecimal credit = car.getPrice().subtract(downPayment);
        if (credit.signum() <= 0) return null;
        BigDecimal r = BigDecimal.valueOf(rateConstatnt)
                .divide(BigDecimal.valueOf(100), 10, RoundingMode.HALF_UP)
                .divide(BigDecimal.valueOf(12), 10, RoundingMode.HALF_UP);
        BigDecimal factor = BigDecimal.ONE.add(r).pow(months);
        return credit.multiply(
                        r.divide(
                                BigDecimal.ONE.subtract(BigDecimal.ONE.divide(factor, 10, RoundingMode.HALF_UP)),
                                10,
                                RoundingMode.HALF_UP
                        )
                )
                .setScale(2, RoundingMode.HALF_UP);
    }

    public String getFirstPayment(LeasingContract contract) {
        if (contract == null) return "0.00";

        BigDecimal amount;
        try (Connection conn = ConnectionManager.getConnection()) {
            PaymentDao paymentDao = new PaymentDao(conn);
            amount = paymentDao.findNextUnpaidAmount(contract.getNumber()).orElse(BigDecimal.ZERO);
        } catch (SQLException e) {
            // если ConnectionManager.getConnection() кидает SQLException
            throw new RuntimeException("Ошибка получения первого платежа из БД", e);
        }
        df.setRoundingMode(RoundingMode.HALF_UP);
        return df.format(amount);
    }

    /**
     * Генерирует номер договора.
     *
     * @return новый номер договора
     */
    public Integer generateId() {
        if (leasingContracts.isEmpty()) {
            return 1;
        }
        return leasingContracts.stream()
                .mapToInt(LeasingContract::getNumber)
                .max()
                .orElse(0) + 1;
    }

    public List<Payment> getPaymentsByContractNumber (String contractNumber) {
        if (!ensureLoadedOrMessage()) return List.of();
        LeasingContract contract = findByNumber(contractNumber);
        paymentService.getPaymentsList(Integer.parseInt(contractNumber));
        if (contract == null) {
            System.out.println("Договор не найден");
            return List.of();
        }
//        return List.copyOf(contract.getPayments());
        return List.copyOf(leasingContract.getPayments());
    }

    /**
     * Асинхронная обработка платежа:
     * - проверка суммы
     * - оплата следующего платежа
     * - закрытие договора при последнем платеже
     * - возврат автомобиля в статус "доступен"
     */
    public Future<String> processPaymentAsync(String contractNumber, BigDecimal inputAmount) {
        return submitWork(() -> {
                    LeasingContract contract = findByNumber(contractNumber);
                    if (contract == null) {
                        return "Договор не найден";
                    }
                    synchronized (contract) {
                        if (contract.getLeasingContractStatus() == LeasingContractStatus.CLOSED) {
                            return "Все платежи выполнены. Договор закрыт.";
                        }

                        final int number = contract.getNumber();

                        try (Connection conn = ConnectionManager.getConnection()) {
                            conn.setAutoCommit(false);

                            PaymentDao paymentDao = new PaymentDao(conn);

                            // Берём следующий неоплаченный платёж из БД
                            Payment next = paymentDao.findNextUnpaid(number).orElse(null);

                            // Если неоплаченных нет - закрываем договор и возвращаем авто
                            if (next == null) {
                                contract.setLeasingContractStatus(LeasingContractStatus.CLOSED);
                                conn.commit(); // фиксация изменений по платежам тут не нужна

                                // статус авто лучше тоже менять через БД
                                carService.returnToAvailable(contract.getCar().getVin());
                                saveAsync();
                                return "Все платежи выполнены. Договор закрыт.";
                            }
                            // Проверяем сумму
                            if (inputAmount == null || next.getAmount().compareTo(inputAmount) != 0) {
                                conn.rollback();
                                return "Платёж не зачислен, неверная сумма";
                            }

                            // Отмечаем платёж как оплаченный (условно, чтобы не было гонок)
                            boolean paidNow = paymentDao.markPaid(number, next.getPaymentNumber());
                            if (!paidNow) {
                                conn.rollback();
                                return "Платёж не зачислен: платеж уже оплачен или был изменён. Обновите данные и попробуйте снова.";
                            }

                            conn.commit();

                            String paidMonth = String.format(
                                    "Платёж зачислен! (%s ₽, месяц %s)%n",
                                    df.format(next.getAmount()),
                                    next.getPaymentNumber()
                            );

                            // Проверяем, остались ли неоплаченные (в БД)
                            boolean hasUnpaid = paymentDao.hasUnpaid(number);

                            if (!hasUnpaid) {
                                contract.setLeasingContractStatus(LeasingContractStatus.CLOSED);
                                carService.returnToAvailable(contract.getCar().getVin());
                                saveAsync();
                                return paidMonth + System.lineSeparator()
                                        + "Все платежи выполнены, договор закрыт. Автомобиль снова доступен.";
                            }

                            saveAsync();
                            return paidMonth;
                        } catch (SQLException e) {
                            throw new RuntimeException("Ошибка обработки платежа", e);
                        }
                    }
                });


//                Payment next = contract.getPayments().stream()
//                        .filter(p -> p.getStatus() == PaymentStatus.UNPAID)
//                        .findFirst()
//                        .orElse(null);
////                Payment next = paymentService.payNextDao(Integer.parseInt(contractNumber));
//
//                if (next == null) {
//                    contract.setLeasingContractStatus(LeasingContractStatus.CLOSED);
//                    carService.returnToAvailable(contract.getCar().getVin());
//                    saveAsync();
//                    return "Все платежи выполнены. Договор закрыт.";
//                }
//
//                if (inputAmount == null || next.getAmount().compareTo(inputAmount) != 0) {
//                    return "Платёж НЕ зачислен: неверная сумма";
//                }
//
////                Payment paid = contract.payNextPayment(paymentService.payNextDao(leasingContract.getNumber()));
//                Payment paid = contract.payNextPayment(paymentService.payNextDao(leasingContract.getNumber()));
//                if (paid == null) {
//                    return "Нет неоплаченных платежей";
//                }
//
//                saveAsync();
//
//                String paidMonth = String.format("Платёж зачислен! (%s ₽, месяц %s)%n",
//                        df.format(paid.getAmount()), paid.getPaymentNumber());
//
//                boolean hasUnpaid = contract.getPayments().stream()
//                        .anyMatch(p -> p.getStatus() == PaymentStatus.UNPAID);
//
//                if (!hasUnpaid) {
//                    contract.setLeasingContractStatus(LeasingContractStatus.CLOSED);
//                    carService.returnToAvailable(contract.getCar().getVin());
//                    saveAsync();
//                    return paidMonth + System.lineSeparator() + "Все платежи выполнены, договор закрыт. Автомобиль снова доступен.";
//                }
//                return paidMonth;
//            }
//        });
    }



    public boolean isContractClosed (String numberContract) {
        if (!ensureLoadedOrMessage()) return false;
        LeasingContract contract = findByNumber(numberContract);
        return contract != null && contract.getLeasingContractStatus() == LeasingContractStatus.CLOSED;
    }

    /**
     * Возвращает список всех договоров.
     *
     * @return список договоров
     */
    public List<LeasingContract> getLeasingContracts() {
        return leasingContracts;
    }

    /**
     * Проверяет статус договора.
     *
     * @param numberContract номер договора
     * @return {@code true}, если договор закрыт
     */
    public boolean checkContractStatus(String numberContract) {
        leasingContract = findByNumber(numberContract);

        if (leasingContract == null) {
            System.out.println("Договор не найден");
            return false;
        }

        return leasingContract.getLeasingContractStatus().equals(LeasingContractStatus.CLOSED);
    }

    /**
     * Выполняет оплату следующего платежа по текущему договору.
     *
     * @return оплаченный платёж
     */
    public Payment peekNextPayment() {
        if (leasingContract == null) {
            System.out.println("Сначала выберите договор");
            return null;
        }
//        return leasingContract.peekNextPayment();
//        return paymentService.payNextDao(leasingContract.getNumber());
        return paymentService.getNextUnpaid(leasingContract.getNumber());
    }

    public Payment payNextPayment() {
        if (leasingContract == null) {
            System.out.println("Сначала выберите договор");
            return null;
        }

//        Payment paid = leasingContract.payNextPayment(paymentService.payNextDao(leasingContract.getNumber()));
        Payment paid = leasingContract.payNextPayment(paymentService.getNextUnpaid(leasingContract.getNumber()));
        if (paid == null) {
            System.out.println("Неоплаченных платежей нет");
            return null;
        }
        return paid;
    }

    /**
     * Ищет договор по номеру.
     *
     * @param number номер договора
     * @return найденный договор или {@code null}
     */
    private LeasingContract findByNumber(String number) {
        if (number == null) return null;

        String s = number.trim();
        if (s.isEmpty()) return null;

        int num;
        try {
            num = Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return null;
        }

        return leasingContracts.stream()
                .filter(c -> c != null && c.getNumber() != null)
                .filter(c -> c.getNumber() == num)
                .findFirst()
                .orElse(null);
    }

     /**
     * Сохраняет список договоров в JSON-файл.
     */
    public void saveAsync() {
        submitIo(() -> writeJsonArray(path_to_leasing_contract_file, List.copyOf(leasingContracts)));
    }

    public boolean hasSelectedContract() {
        return leasingContract != null;
    }

    /**
     * Формирует текстовое представление информации о договоре.
     *
     * @param contract договор
     * @return список строк с информацией
     */
    public List<String> getContractInfoLines(LeasingContract contract) {
        if (contract == null) return List.of("Договор не найден");

        Customer cust = contract.getCustomer();
        Car car = contract.getCar();

        List<String> lines = new ArrayList<>();
        lines.add("=== ДОГОВОР %s ===".formatted(contract.getNumber()));
        lines.add("Клиент:");

        if (cust == null) {
            lines.add("<клиент отсутствует>");
        } else {
            lines.add("ФИО: " + cust.getName());
            lines.add("ID: " + cust.getId());
            lines.add("Телефон: " + cust.getPhone());
            String passport = cust.getPassport();
            lines.add("Паспорт: " + (passport == null ? "<нет>" : passport.replaceFirst("(\\d{4})(\\d+)", "$1 $2")));
        }

        lines.add("Автомобиль:");
        if (car == null) {
            lines.add("<автомобиль отсутствует>");
        } else {
            lines.add("Марка: " + car.getBrand());
            lines.add("Модель: " + car.getModel());
            lines.add("VIN: " + car.getVin());
            lines.add("Стоимость: " + formatRuble(car.getPrice()));
        }

        lines.add("Взнос: " + formatRuble(contract.getDownPayment()));
        lines.add("Ставка: " + contract.getRate() + "% годовых");
        lines.add("Срок: " + contract.getDuration() + " мес.");

        lines.add("Платежи:");
        // платежи у вас теперь в БД, так что contract.getPayments() может быть null
        List<Payment> payments = contract.getPayments();
        lines.addAll(getPaymentInfoLines(payments == null ? List.of() : payments));

        return lines;
    }

    /**
     * Формирует список строк с информацией о платежах.
     *
     * @param payments список платежей
     * @return список строк
     */
    public List<String> getPaymentInfoLines(List<Payment> payments) {
        List<String> lines = new ArrayList<>();
        for (Payment p : payments) {
            lines.add(formatPayment(p));
        }
        return lines;
    }

    /**
     * Форматирует информацию о платеже.
     *
     * @param payment платёж
     * @return строковое представление платежа
     */
    private String formatPayment(Payment payment) {
        return format("%s. %s [%s]",
                payment.getPaymentNumber(),
                formatRubleWithCents(payment.getAmount()),
                payment.getStatus() == PaymentStatus.UNPAID
                        ? "не оплачен"
                        : "оплачен");
    }
}
