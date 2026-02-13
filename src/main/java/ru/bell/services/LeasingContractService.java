package ru.bell.services;

import ru.bell.constant.CarStatus;
import ru.bell.constant.LeasingContractStatus;
import ru.bell.constant.PaymentStatus;
import ru.bell.model.Car;
import ru.bell.model.Customer;
import ru.bell.model.LeasingContract;
import ru.bell.model.Payment;
import ru.bell.ui.PaymentsMenu;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;

import static java.lang.String.format;
import static java.lang.String.valueOf;
import static ru.bell.config.AsyncExecutor.submitIo;
import static ru.bell.config.AsyncExecutor.submitWork;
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
    private List<Payment> payments;
//
    /**
     * Текущий активный договор.
     */
    private LeasingContract leasingContract;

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
        //leasingContracts = (CopyOnWriteArrayList<LeasingContract>) readJsonArray(path_to_leasing_contract_file, LeasingContract.class);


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

        if (customer == null) {
            System.out.println("Клиент не найден");
            return null;
        }
        if (duration == null || duration <= 0) {
            System.out.println("Срок договора введён некорректно");
            return null;
        }
        if (downPayment == null || downPayment.signum() < 0) {
            System.out.println("Первоначальный взнос введён некорректно");
            return null;
        }
        Car car = carService.findByVin(vin).orElse(null);
        if (car == null) {
            System.out.println("Автомобиль с таким VIN не найден");
            return null;
        }
        if (car.getStatusAboutLeasing() != CarStatus.AVAILABLE_FOR_LEASING) {
            System.out.println("Автомобиль недоступен для лизинга");
            return null;
        }
        if (downPayment.compareTo(car.getPrice()) >= 0) {
            System.out.println("Первоначальный взнос не может быть больше или равен стоимости");
            return null;
        }
        int id = generateId();

        BigDecimal monthPay = calculationRate(car, downPayment, duration);
//        listOfPayments(monthPay, duration);
//        LeasingContract newLeasingContract = new LeasingContract(id, duration, downPayment, rateConstatnt, car, customer, payments);
//        car.setStatusAboutLeasing(CarStatus.IN_LEASING);
//        carService.setLeasingStatus(car.getVin());
//        leasingContracts.add(newLeasingContract);
//        writeJsonArray(path_to_leasing_contract_file, leasingContracts);
//        return newLeasingContract;
        if (monthPay == null) {
            System.out.println("Не удалось рассчитать ежемесячный платёж");
            return null;
        }

        List<Payment> payments = new ArrayList<>();
        for (int i = 0; i < duration; i++) {
            payments.add(new Payment(i + 1, monthPay));
        }

        LeasingContract newContract = new LeasingContract(id, duration, downPayment, rateConstatnt, car, customer, payments);

        // Меняем статус автомобиля потокобезопасно
        carService.setLeasingStatus(car.getVin());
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
        if (!ensureLoadedOrMessage()) return List.of("Данные ещё грузятся, пожалуйста, подождите");
        LeasingContract contract = findByNumber(number);
//        if (contract != null) {
//
//            return getContractInfoLines(contract);
//        } else {
//           return List.of("Договор не найден");
//        }
        return contract != null ? getContractInfoLines(contract) : List.of("Договор не найден.");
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
//        int months;
//        try {
//            months = duration;
//            if (months <= 0) return null;
//        } catch (NumberFormatException e) {
//            return null;
//        }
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

//    /**
//     * Формирует список платежей для договора.
//     *
//     * @param payment  размер ежемесячного платежа
//     * @param duration срок договора в месяцах
//     */
//    public void listOfPayments (BigDecimal payment, Integer duration) {
//        for (int i = 0; i < duration; i++) {
//            payments.add(new Payment(i + 1, payment));
//        }
//    }

    public String getFirstPayment(LeasingContract contract) {
        if (contract == null || contract.getPayments().isEmpty()) return "0.00";
        df.setRoundingMode(RoundingMode.HALF_UP);
        return df.format(contract.getPayments().get(0).getAmount());
    }

//    /**
//     * Возвращает сумму первого платежа в отформатированном виде.
//     *
//     * @return сумма первого платежа
//     */
//    public String getFirstPayment() {
//        df.setRoundingMode(RoundingMode.HALF_UP);
//        return df.format(payments.get(0).getAmount());
//    }

    /**
     * Генерирует номер договора.
     *
     * @return новый номер договора
     */
    private Integer generateId() {
        if (leasingContracts.isEmpty()) {
            return 1;
        }
//        return leasingContracts.getLast().getNumber() + 1;
        return leasingContracts.stream()
                .mapToInt(LeasingContract::getNumber)
                .max()
                .orElse(0) + 1;
    }

    public List<Payment> getPaymentsByContractNumber (String contractNumber) {
        if (!ensureLoadedOrMessage()) return List.of();
        LeasingContract contract = findByNumber(contractNumber);
        if (contract == null) {
            System.out.println("Договор не найден");
            return List.of();
        }
        return List.copyOf(contract.getPayments());
    }

    /**
     * Асинхронная обработка платежа:
     * - проверка суммы
     * - оплата следующего платежа
     * - закрытие договора при последнем платеже
     * - возврат автомобиля в статус "доступен"
     */
    public Future<String> processPaymentAsync(String contractNumber, BigDecimal inputAmount) {
//        if (!ensureLoadedOrMessage()) return;
        return submitWork(() -> {
            LeasingContract contract = findByNumber(contractNumber);
            if (contract == null) {
                return "Договор не найден";
            }
            synchronized (contract) {
                if (contract.getLeasingContractStatus() == LeasingContractStatus.CLOSED) {
                    return "Все платежи выполнены. Договор закрыт.";
                }

                Payment next = contract.getPayments().stream()
                        .filter(p -> p.getStatus() == PaymentStatus.UNPAID)
                        .findFirst()
                        .orElse(null);

                if (next == null) {
                    contract.setLeasingContractStatus(LeasingContractStatus.CLOSED);
                    carService.returnToAvailable(contract.getCar().getVin());
                    saveAsync();
                    return "Все платежи выполнены. Договор закрыт.";
                }

                if (inputAmount == null || next.getAmount().compareTo(inputAmount) != 0) {
                    return "Платёж НЕ зачислен: неверная сумма";
                }

                Payment paid = contract.payNextPayment();
                if (paid == null) {
                    return "Нет неоплаченных платежей";
                }

                saveAsync();

                String paidMonth = String.format("Платёж зачислен! (%s ₽, месяц %s)%n",
                        df.format(paid.getAmount()), paid.getPaymentNumber());

                boolean hasUnpaid = contract.getPayments().stream()
                        .anyMatch(p -> p.getStatus() == PaymentStatus.UNPAID);

                if (!hasUnpaid) {
                    contract.setLeasingContractStatus(LeasingContractStatus.CLOSED);
                    carService.returnToAvailable(contract.getCar().getVin());
                    saveAsync();
                    return paidMonth + System.lineSeparator() + "Все платежи выполнены, договор закрыт. Автомобиль снова доступен.";
                }
                return paidMonth;
            }
        });
    }

    // переписать верхний метод - public Future<String> processPaymentAsync(String contractNumber, BigDecimal inputAmount) {
    //
    //    return submitWork(() -> {
    //        LeasingContract contract = findByNumber(contractNumber);
    //        if (contract == null) {
    //            return "Договор не найден";
    //        }
    //
    //        synchronized (contract) {
    //
    //            if (contract.getLeasingContractStatus() == LeasingContractStatus.CLOSED) {
    //                return "Все платежи выполнены. Договор закрыт.";
    //            }
    //
    //            Payment next = contract.getPayments().stream()
    //                    .filter(p -> p.getStatus() == PaymentStatus.UNPAID)
    //                    .findFirst()
    //                    .orElse(null);
    //
    //            if (next == null) {
    //                contract.setLeasingContractStatus(LeasingContractStatus.CLOSED);
    //                carService.returnToAvailale(contract.getCar().getVin());
    //                saveAsync();
    //                return "Все платежи выполнены. Договор закрыт.";
    //            }
    //
    //            if (inputAmount == null || next.getAmount().compareTo(inputAmount) != 0) {
    //                return "Платёж НЕ зачислен: неверная сумма";
    //            }
    //
    //            Payment paid = contract.payNextPayment();
    //            if (paid == null) {
    //                return "Нет неоплаченных платежей";
    //            }
    //
    //            // 1 раз сохраним после оплаты (дальше может быть закрытие)
    //            saveAsync();
    //
    //            String paidMsg = String.format("Платёж зачислен! (%s ₽, месяц %s)",
    //                    df.format(paid.getAmount()),
    //                    paid.getPaymentNumber());
    //
    //            boolean hasUnpaid = contract.getPayments().stream()
    //                    .anyMatch(p -> p.getStatus() == PaymentStatus.UNPAID);
    //
    //            if (!hasUnpaid) {
    //                contract.setLeasingContractStatus(LeasingContractStatus.CLOSED);
    //                carService.returnToAvailale(contract.getCar().getVin());
    //                saveAsync();
    //                return paidMsg + System.lineSeparator()
    //                        + "Все платежи выполнены, договор закрыт. Автомобиль снова доступен.";
    //            }
    //
    //            return paidMsg;
    //        }
    //    });
    //}

    public boolean isContractClosed (String numberContract) {
        if (!ensureLoadedOrMessage()) return false;
        LeasingContract contract = findByNumber(numberContract);
        return contract != null && contract.getLeasingContractStatus() == LeasingContractStatus.CLOSED;
    }

//    /**
//     * Метод изменяет статус договора на "Закрыт"
//     */
//    public void setClosedContractAfterLastPayment() {
//        if (leasingContract.getPayments().stream()
//                .filter(x -> x.getStatus() == PaymentStatus.UNPAID)
//                .toList().isEmpty()) {
//            leasingContract.setLeasingContractStatus(LeasingContractStatus.CLOSED);
//            leasingContracts.add(leasingContract);
//            save();
//            System.out.println("Все платежи выполнены, договор закрыт.");
//        }
//    }

//    /**
//     * Возвращает список платежей по номеру договора.
//     *
//     * @param contractNumber номер договора
//     * @return неизменяемый список платежей
//     */
//    public List<Payment> getPaymentsByContractNumber(String contractNumber) {
//        LeasingContract contract = findByNumber(contractNumber);
//        return List.copyOf(contract.getPayments());
//    }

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
        return leasingContract.peekNextPayment();
    }

    public Payment payNextPayment() {
        if (leasingContract == null) {
            System.out.println("Сначала выберите договор");
            return null;
        }

        Payment paid = leasingContract.payNextPayment();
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
        return leasingContracts.stream()
                .filter(c -> valueOf(c.getNumber()).equals(number))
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

        List<String> lines = new ArrayList<>();
        lines.add("=== ДОГОВОР %s ===".formatted(contract.getNumber()));
        lines.add("Клиент:");
        lines.add("ФИО: " + contract.getCustomer().getName());
        lines.add("ID: " + contract.getCustomer().getId());
        lines.add("Телефон: " + contract.getCustomer().getPhone());
        lines.add("Паспорт: " + contract.getCustomer().getPassport().replaceFirst("(\\d{4})(\\d+)", "$1 $2"));
        lines.add("Автомобиль:");
        lines.add("Марка: " + contract.getCar().getBrand());
        lines.add("Модель: " + contract.getCar().getModel());
        lines.add("VIN: " + contract.getCar().getVin());
        lines.add("Стоимость: " + formatRuble(contract.getCar().getPrice()));
        lines.add("Взнос: " + formatRuble(contract.getDownPayment()));
        lines.add("Ставка: " + contract.getRate() + "% годовых");
        lines.add("Срок: " + contract.getDuration() + " мес.");
        lines.add("Платежи:");
        lines.addAll(getPaymentInfoLines(contract.getPayments()));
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
